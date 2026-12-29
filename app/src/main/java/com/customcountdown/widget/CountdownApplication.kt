package com.customcountdown.widget

import android.app.Application
import android.util.Log

class CountdownApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val report = buildString {
                    append("Thread: ").append(thread.name).append('\n')
                    append(Log.getStackTraceString(error))
                }
                getSharedPreferences("diagnostics", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash", report)
                    .commit()
            } catch (loggingError: Throwable) {
                Log.e("CustomCountdown", "Could not save crash report", loggingError)
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }
}
