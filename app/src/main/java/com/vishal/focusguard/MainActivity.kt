package com.vishal.focusguard

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val MASTER_PASSWORD = "Vishal@98#34#-12"

    private lateinit var statusPill: TextView
    private lateinit var accChip: TextView
    private lateinit var adminChip: TextView
    private lateinit var setupCard: LinearLayout
    private lateinit var lockedCard: LinearLayout
    private lateinit var passwordInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070B14"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(44, 64, 44, 48)
        }

        // Top Shield Logo Badge
        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            layoutParams = LinearLayout.LayoutParams(156, 156).apply {
                bottomMargin = 20
            }
        }

        val title = TextView(this).apply {
            text = "FocusGuard"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            letterSpacing = 0.03f
        }

        val tagline = TextView(this).apply {
            text = "Zero-Distraction Short-Video Shield"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 6, 0, 28)
        }

        // Status Pill
        statusPill = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(36, 18, 36, 18)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 28 }
        }

        // Protected Platforms Card
        val coverageCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
            background = cardBackground("#0F172A", "#1E293B")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }

            val cardHeader = TextView(this@MainActivity).apply {
                text = "ACTIVE BLOCKING COVERAGE"
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#10B981"))
                letterSpacing = 0.08f
                setPadding(0, 0, 0, 12)
            }

            val platformsList = TextView(this@MainActivity).apply {
                text = "• YouTube Shorts & YouTube Music Samples\n" +
                       "• Instagram Reels & Facebook Reels\n" +
                       "• Snapchat Spotlight & Spotify Video Clips\n" +
                       "• Vidmate, Moj, Josh, ShareChat & TikTok\n\n" +
                       "✓ Local Gallery, Video Editors & Standard Videos stay 100% unaffected."
                textSize = 13f
                setLineSpacing(6f, 1f)
                setTextColor(Color.parseColor("#CBD5E1"))
            }

            addView(cardHeader)
            addView(platformsList)
        }

        // --- SETUP CARD (Unlocked State) ---
        setupCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 20)
            background = cardBackground("#0F172A", "#1E293B")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val permissionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
        }

        accChip = createStatusChip()
        adminChip = createStatusChip()
        permissionRow.addView(accChip)
        permissionRow.addView(adminChip)

        val step1Btn = createActionButton("1. Enable Accessibility Service", "#2563EB") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val step2Btn = createActionButton("2. Enable Uninstall Protection", "#0284C7") {
            val compName = ComponentName(this, FocusAdminReceiver::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, compName)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Prevents uninstalling FocusGuard unless unlocked with the Master Admin Password."
                )
            }
            startActivity(intent)
        }

        val lockBtn = createActionButton("🔒 3. Activate Strict Lock", "#DC2626") {
            if (!isAccessibilityEnabled()) {
                Toast.makeText(this, "Enable Step 1 (Accessibility Service) first.", Toast.LENGTH_LONG).show()
                return@createActionButton
            }
            getSharedPreferences("FocusGuardPrefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("strict_lock", true)
                .apply()
            Toast.makeText(this, "Strict Lock Activated. Short-form feeds are now blocked.", Toast.LENGTH_LONG).show()
            refreshUI()
        }

        setupCard.addView(permissionRow)
        setupCard.addView(step1Btn)
        setupCard.addView(step2Btn)
        setupCard.addView(lockBtn)

        // --- LOCKED CARD (Strict Lock Active State) ---
        lockedCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 24)
            background = cardBackground("#111827", "#374151")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val lockTitle = TextView(this).apply {
            text = "ADMIN OVERRIDE REQUIRED"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F87171"))
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }

        val lockDesc = TextView(this).apply {
            text = "Strict Lock is enforcing zero-distraction mode. Enter the Master Admin Password to pause blocking or uninstall."
            textSize = 13f
            setTextColor(Color.parseColor("#9CA3AF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        passwordInput = EditText(this).apply {
            hint = "Enter Master Password"
            setHintTextColor(Color.parseColor("#6B7280"))
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(32, 26, 32, 26)
            background = cardBackground("#070B14", "#374151")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }

        val unlockBtn = createActionButton("🔓 Unlock FocusGuard", "#10B981") {
            val entered = passwordInput.text.toString()
            if (entered == MASTER_PASSWORD) {
                getSharedPreferences("FocusGuardPrefs", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("strict_lock", false)
                    .apply()
                passwordInput.setText("")

                val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val compName = ComponentName(this, FocusAdminReceiver::class.java)
                if (dpm.isAdminActive(compName)) {
                    dpm.removeActiveAdmin(compName)
                }

                Toast.makeText(this, "Unlocked successfully. Protection paused.", Toast.LENGTH_LONG).show()
                refreshUI()
            } else {
                Toast.makeText(this, "Incorrect Admin Password.", Toast.LENGTH_SHORT).show()
            }
        }

        lockedCard.addView(lockTitle)
        lockedCard.addView(lockDesc)
        lockedCard.addView(passwordInput)
        lockedCard.addView(unlockBtn)

        root.addView(logoView)
        root.addView(title)
        root.addView(tagline)
        root.addView(statusPill)
        root.addView(coverageCard)
        root.addView(setupCard)
        root.addView(lockedCard)

        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
    }

    private fun refreshUI() {
        val prefs = getSharedPreferences("FocusGuardPrefs", Context.MODE_PRIVATE)
        val isLocked = prefs.getBoolean("strict_lock", false)
        val accActive = isAccessibilityEnabled()
        val adminActive = isDeviceAdminEnabled()

        if (isLocked) {
            statusPill.text = "● SHIELD ACTIVE — STRICT LOCK ENFORCED"
            statusPill.setTextColor(Color.parseColor("#FCA5A5"))
            statusPill.background = cardBackground("#3B0D11", "#7F1D1D")
            setupCard.visibility = View.GONE
            lockedCard.visibility = View.VISIBLE
        } else {
            statusPill.text = "● UNLOCKED — READY TO CONFIGURE"
            statusPill.setTextColor(Color.parseColor("#6EE7B7"))
            statusPill.background = cardBackground("#062E24", "#065F46")
            accChip.text = if (accActive) "Accessibility: ON" else "Accessibility: OFF"
            accChip.setTextColor(if (accActive) Color.parseColor("#34D399") else Color.parseColor("#FBBF24"))
            adminChip.text = if (adminActive) "Admin Lock: ON" else "Admin Lock: OFF"
            adminChip.setTextColor(if (adminActive) Color.parseColor("#34D399") else Color.parseColor("#94A3B8"))
            setupCard.visibility = View.VISIBLE
            lockedCard.visibility = View.GONE
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expectedComponent = ComponentName(this, FocusBlockerService::class.java).flattenToString()
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun isDeviceAdminEnabled(): Boolean {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val compName = ComponentName(this, FocusAdminReceiver::class.java)
        return dpm.isAdminActive(compName)
    }

    private fun cardBackground(fillHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = 24f
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun createStatusChip(): TextView {
        return TextView(this).apply {
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(16, 12, 16, 12)
            background = cardBackground("#070B14", "#1E293B")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(6, 0, 6, 0)
            }
        }
    }

    private fun createActionButton(label: String, hexColor: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            isAllCaps = false
            setPadding(32, 26, 32, 26)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(hexColor))
                cornerRadius = 20f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 16 }
            setOnClickListener { onClick() }
        }
    }
}
