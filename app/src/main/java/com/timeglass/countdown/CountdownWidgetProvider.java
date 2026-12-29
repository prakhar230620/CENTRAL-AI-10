package com.timeglass.countdown;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.RemoteViews;

public class CountdownWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    public static void updateAll(Context context) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(
                new ComponentName(context, CountdownWidgetProvider.class));
            android.content.SharedPreferences prefs =
                context.getSharedPreferences(CountdownNotification.PREFS, Context.MODE_PRIVATE);
            boolean running = prefs.getBoolean("running", false);
            long remaining = running
                ? Math.max(0L, prefs.getLong("end_at", 0L) - System.currentTimeMillis())
                : Math.max(0L, prefs.getLong("remaining", 300L * 3600000L));

            for (int id : ids) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.countdown_widget);
                Intent open = new Intent(context, MainActivity.class);
                PendingIntent pi = PendingIntent.getActivity(context, 7102, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                views.setOnClickPendingIntent(R.id.widget_title, pi);
                views.setOnClickPendingIntent(R.id.widget_timer, pi);
                views.setOnClickPendingIntent(R.id.widget_hint, pi);

                if (running && remaining > 0L) {
                    long base = SystemClock.elapsedRealtime() + remaining;
                    views.setChronometerCountDown(R.id.widget_timer, true);
                    views.setChronometer(R.id.widget_timer, base, "%s", true);
                    views.setTextViewText(R.id.widget_hint, "Running • tap to open");
                } else {
                    long seconds = remaining / 1000L;
                    String value = String.format(java.util.Locale.getDefault(), "%02d:%02d:%02d",
                        seconds / 3600L, (seconds % 3600L) / 60L, seconds % 60L);
                    views.setTextViewText(R.id.widget_timer, value);
                    views.setTextViewText(R.id.widget_hint,
                        remaining == 0L ? "Finished • tap to restart" : "Paused • tap to open");
                }
                manager.updateAppWidget(id, views);
            }
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Could not update home widget", error);
        }
    }
}
