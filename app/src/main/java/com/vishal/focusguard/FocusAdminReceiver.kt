package com.vishal.focusguard

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class FocusAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "FocusGuard protection is active. Enter the Master Admin Password inside the app to disable."
    }
}
