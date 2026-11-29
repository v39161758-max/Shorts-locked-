package com.vishal.focusguard

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FocusBlockerService : AccessibilityService() {

    private var lastBackTime = 0L

    private val pureShortApps = setOf(
        "in.mohalla.sharechat",
        "in.mohalla.video",        // Moj
        "com.eterno.shortvideos",  // Josh
        "com.roposo.android",
        "io.chingari.app",
        "com.zhiliaoapp.musically" // TikTok
    )

    private val monitoredApps = setOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.instagram.android",
        "com.snapchat.android",
        "com.spotify.music",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.nemo.vidmate"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return

        val prefs = getSharedPreferences("FocusGuardPrefs", Context.MODE_PRIVATE)
        val isLocked = prefs.getBoolean("strict_lock", false)
        if (!isLocked) return

        // Anti-tamper protection on system Settings
        if (pkg == "com.android.settings") {
            val root = rootInActiveWindow ?: return
            if (containsSettingsTamper(root)) {
                triggerBack()
            }
            return
        }

        // Immediately block dedicated short-video apps
        if (pkg in pureShortApps) {
            triggerBack()
            return
        }

        // Ignore all other apps (Gallery, Video Editors, File Managers stay untouched)
        if (pkg !in monitoredApps) return

        val root = rootInActiveWindow ?: return
        val detected = when (pkg) {
            "com.google.android.youtube" -> detectYouTubeShorts(root)
            "com.google.android.apps.youtube.music" -> detectYouTubeMusicShorts(root)
            "com.instagram.android" -> detectInstagramReels(root)
            "com.snapchat.android" -> detectSnapchatSpotlight(root)
            "com.spotify.music" -> detectSpotifyClips(root)
            "com.facebook.katana", "com.facebook.lite" -> detectFacebookReels(root)
            "com.nemo.vidmate" -> detectVidmateShorts(root)
            else -> false
        }

        if (detected) {
            triggerBack()
        }
    }

    private fun triggerBack() {
        val now = System.currentTimeMillis()
        if (now - lastBackTime > 350) {
            lastBackTime = now
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun detectYouTubeShorts(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player_container"
        )
        return hasAnyViewId(root, ids)
    }

    private fun detectYouTubeMusicShorts(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.google.android.apps.youtube.music:id/samples_player_container",
            "com.google.android.apps.youtube.music:id/reel_recycler"
        )
        return hasAnyViewId(root, ids) || hasSelectedTabText(root, listOf("Samples", "Shorts"))
    }

    private fun detectInstagramReels(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container"
        )
        return hasAnyViewId(root, ids)
    }

    private fun detectSnapchatSpotlight(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.snapchat.android:id/spotlight_feed_container",
            "com.snapchat.android:id/opera_page_view"
        )
        return hasAnyViewId(root, ids) && hasAnyText(root, listOf("Spotlight"))
    }

    private fun detectSpotifyClips(root: AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.spotify.music:id/clips_container",
            "com.spotify.music:id/short_form_video_container"
        )
        return hasAnyViewId(root, ids) || hasAnyText(root, listOf("Watch feed", "Clips"))
    }

    private fun detectFacebookReels(root: AccessibilityNodeInfo): Boolean {
        return hasAnyText(root, listOf("Reels", "Create reel")) &&
                hasAnyViewId(root, listOf("com.facebook.katana:id/reels_viewer_container"))
    }

    private fun detectVidmateShorts(root: AccessibilityNodeInfo): Boolean {
        return hasAnyText(root, listOf("Shorts", "Status", "Funny Video"))
    }

    private fun containsSettingsTamper(root: AccessibilityNodeInfo): Boolean {
        return hasAnyText(root, listOf("FocusGuard", "FocusBlockerService", "Device admin apps"))
    }

    private fun hasAnyViewId(node: AccessibilityNodeInfo?, targetIds: List<String>): Boolean {
        if (node == null) return false
        val id = node.viewIdResourceName
        if (id != null && targetIds.any { id.contains(it, ignoreCase = true) }) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (hasAnyViewId(node.getChild(i), targetIds)) return true
        }
        return false
    }

    private fun hasSelectedTabText(node: AccessibilityNodeInfo?, labels: List<String>): Boolean {
        if (node == null) return false
        val txt = node.text?.toString() ?: node.contentDescription?.toString()
        if (node.isSelected && txt != null && labels.any { txt.equals(it, ignoreCase = true) }) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (hasSelectedTabText(node.getChild(i), labels)) return true
        }
        return false
    }

    private fun hasAnyText(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val txt = node.text?.toString() ?: node.contentDescription?.toString()
        if (txt != null && keywords.any { txt.equals(it, ignoreCase = true) }) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (hasAnyText(node.getChild(i), keywords)) return true
        }
        return false
    }

    override fun onInterrupt() {}
}
