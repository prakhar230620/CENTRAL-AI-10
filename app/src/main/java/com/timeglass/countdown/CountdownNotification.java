package com.timeglass.countdown;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public final class CountdownNotification {
    public static final String PREFS = "timeglass_prefs";
    private static final String CHANNEL_ID = "timeglass_countdown";
    private static final int NOTIFICATION_ID = 7101;

    private CountdownNotification() {}

    public static void show(Context context, long endAtMillis) {
        try {
            NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Countdown timer",
                    NotificationManager.IMPORTANCE_LOW
                );
                channel.setDescription("Shows the remaining Timeglass countdown");
                channel.setShowBadge(false);
                manager.createNotificationChannel(channel);
            }

            Intent openIntent = new Intent(context, MainActivity.class);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                7101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);

            Notification notification = builder
                .setSmallIcon(R.drawable.ic_timeglass_notification)
                .setContentTitle("Timeglass Countdown")
                .setContentText("Countdown in progress")
                .setWhen(endAtMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setContentIntent(contentIntent)
                .build();

            manager.notify(NOTIFICATION_ID, notification);
        } catch (SecurityException ignored) {
            // The in-app countdown remains usable if notification permission is denied.
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Notification could not be shown", error);
        }
    }

    public static void cancel(Context context) {
        try {
            NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(NOTIFICATION_ID);
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Notification could not be cancelled", error);
        }
    }

    public static boolean hasPermission(Context context) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }
}
