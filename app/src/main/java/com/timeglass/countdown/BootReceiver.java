package com.timeglass.countdown;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        android.content.SharedPreferences prefs =
            context.getSharedPreferences(CountdownNotification.PREFS, Context.MODE_PRIVATE);
        boolean running = prefs.getBoolean("running", false);
        long endAt = prefs.getLong("end_at", 0L);
        if (running && endAt > System.currentTimeMillis()) {
            if (CountdownNotification.hasPermission(context)) {
                CountdownNotification.show(context, endAt);
            }
        } else if (running) {
            prefs.edit().putBoolean("running", false).putLong("remaining", 0L).apply();
        }
        CountdownWidgetProvider.updateAll(context);
    }
}
