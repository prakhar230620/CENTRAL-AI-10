package com.customcountdown.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

class CountdownWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context)
    }

    companion object {
        private const val DEFAULT_DURATION = 300L * 3_600_000L

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, CountdownWidgetProvider::class.java)
            )
            val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            val running = prefs.getBoolean("running", false)
            val endAt = prefs.getLong("end_at", 0L)
            val remaining = if (running)
                (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
            else prefs.getLong("remaining", DEFAULT_DURATION)

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.countdown_widget)
                val openIntent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(
                    context, 0, openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_title, pi)
                views.setOnClickPendingIntent(R.id.widget_timer, pi)
                views.setOnClickPendingIntent(R.id.widget_hint, pi)

                if (running && remaining > 0L) {
                    val base = SystemClock.elapsedRealtime() + remaining
                    views.setChronometerCountDown(R.id.widget_timer, true)
                    views.setChronometer(R.id.widget_timer, base, "%s", true)
                    views.setTextViewText(R.id.widget_hint, "Running • tap to edit")
                } else {
                    views.setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime(), "%s", false)
                    views.setTextViewText(R.id.widget_timer, formatDuration(remaining))
                    views.setTextViewText(
                        R.id.widget_hint,
                        if (remaining == 0L) "Finished • tap to restart" else "Paused • tap to edit"
                    )
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return "%02d:%02d:%02d".format(hours, minutes, seconds)
        }
    }
}
