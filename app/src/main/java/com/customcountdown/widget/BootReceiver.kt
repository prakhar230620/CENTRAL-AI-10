package com.customcountdown.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean("running", false)) {
                CountdownService.start(context)
            }
            CountdownWidgetProvider.updateAll(context)
        }
    }
}
