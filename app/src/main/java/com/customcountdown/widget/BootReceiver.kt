package com.customcountdown.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Keep saved end time. The app resumes the countdown view when the user opens it.
            // Do not launch a foreground service from boot; this avoids startup restrictions
            // and OEM-specific force-stop loops.
            CountdownWidgetProvider.updateAll(context)
        }
    }
}
