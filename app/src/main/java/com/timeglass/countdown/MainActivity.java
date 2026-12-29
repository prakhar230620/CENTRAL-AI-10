package com.timeglass.countdown;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.View;

public class MainActivity extends Activity {
    private static final long DEFAULT_HOURS = 300L;
    private static final int REQUEST_NOTIFICATIONS = 701;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private EditText hoursInput;
    private TextView timerView;
    private TextView stateView;
    private boolean visible = false;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!visible || isFinishing()) return;
            updateTimerText();
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            getWindow().setStatusBarColor(Color.rgb(17, 23, 48));
            getWindow().setNavigationBarColor(Color.rgb(17, 23, 48));
            setContentView(createContent());

            visible = true;
            long remaining = getRemainingMillis();
            hoursInput.setText(String.valueOf(Math.max(1L, remaining / 3600000L)));
            updateTimerText();

            if (isRunning() && getEndAt() > System.currentTimeMillis()) {
                if (CountdownNotification.hasPermission(this)) {
                    CountdownNotification.show(this, getEndAt());
                }
                CountdownWidgetProvider.updateAll(this);
            }
        } catch (Throwable error) {
            android.util.Log.e("Timeglass", "Unable to open countdown screen", error);
            showBasicError(error);
        }
    }

    private View createContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[] { Color.rgb(13, 19, 42), Color.rgb(31, 37, 76), Color.rgb(54, 31, 78) }
        ));

        TextView eyebrow = text("TIME  •  FOCUS  •  CONTROL", 11, Color.rgb(190, 203, 240), true);
        root.addView(eyebrow, params(-1, 30));

        TextView title = text("Timeglass", 30, Color.WHITE, true);
        root.addView(title, params(-1, 46));

        TextView subtitle = text("A calm place to keep track of time.", 13, Color.rgb(188, 199, 228), false);
        root.addView(subtitle, params(-1, 34));

        LinearLayout timerCard = new LinearLayout(this);
        timerCard.setOrientation(LinearLayout.VERTICAL);
        timerCard.setGravity(Gravity.CENTER);
        timerCard.setPadding(dp(10), dp(22), dp(10), dp(22));
        timerCard.setBackground(rounded(
            new int[] { Color.rgb(66, 87, 160), Color.rgb(103, 59, 145) }, 26
        ));
        timerCard.addView(text("TIME REMAINING", 11, Color.rgb(222, 229, 255), true),
            params(-1, 28));

        timerView = text("300:00:00", 41, Color.WHITE, true);
        timerView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        timerCard.addView(timerView, params(-1, 68));

        stateView = text("READY", 12, Color.rgb(225, 230, 255), true);
        timerCard.addView(stateView, params(-1, 28));
        LinearLayout.LayoutParams cardParams = params(-1, 170);
        cardParams.topMargin = dp(18);
        cardParams.bottomMargin = dp(22);
        root.addView(timerCard, cardParams);

        LinearLayout inputCard = new LinearLayout(this);
        inputCard.setOrientation(LinearLayout.VERTICAL);
        inputCard.setPadding(dp(16), dp(15), dp(16), dp(15));
        inputCard.setBackground(rounded(
            new int[] { Color.rgb(42, 49, 83), Color.rgb(35, 39, 72) }, 20
        ));
        inputCard.addView(text("Countdown duration", 16, Color.WHITE, true), params(-1, 30));
        inputCard.addView(text("Enter total hours", 12, Color.rgb(189, 198, 226), false),
            params(-1, 24));

        hoursInput = new EditText(this);
        hoursInput.setSingleLine(true);
        hoursInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        hoursInput.setTextColor(Color.WHITE);
        hoursInput.setHintTextColor(Color.rgb(155, 166, 196));
        hoursInput.setTextSize(17);
        hoursInput.setHint("300");
        hoursInput.setPadding(dp(14), 0, dp(14), 0);
        hoursInput.setBackground(rounded(new int[] { Color.rgb(58, 65, 101) }, 12));
        inputCard.addView(hoursInput, params(-1, 52));

        LinearLayout.LayoutParams inputParams = params(-1, -2);
        inputParams.bottomMargin = dp(18);
        root.addView(inputCard, inputParams);

        Button start = button("Start / Resume",
            new int[] { Color.rgb(103, 128, 248), Color.rgb(143, 91, 224) });
        Button pause = button("Pause",
            new int[] { Color.rgb(66, 77, 117), Color.rgb(80, 62, 117) });
        Button reset = button("Reset",
            new int[] { Color.rgb(48, 57, 85), Color.rgb(62, 49, 85) });

        LinearLayout.LayoutParams startParams = params(-1, 56);
        startParams.bottomMargin = dp(10);
        root.addView(start, startParams);

        LinearLayout.LayoutParams pauseParams = params(-1, 52);
        pauseParams.bottomMargin = dp(10);
        root.addView(pause, pauseParams);

        LinearLayout.LayoutParams resetParams = params(-1, 52);
        resetParams.bottomMargin = dp(16);
        root.addView(reset, resetParams);

        TextView footer = text("Your timer is saved on this device.", 12,
            Color.rgb(174, 186, 218), false);
        root.addView(footer, params(-1, 36));

        start.setOnClickListener(v -> startTimer());
        pause.setOnClickListener(v -> pauseTimer());
        reset.setOnClickListener(v -> resetTimer());

        scroll.addView(root);
        return scroll;
    }

    private void startTimer() {
        try {
            hideKeyboard();
            android.content.SharedPreferences prefs =
                getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE);
            boolean wasRunning = prefs.getBoolean("running", false);
            long left;
            if (wasRunning) {
                left = Math.max(0L, prefs.getLong("end_at", 0L) - System.currentTimeMillis());
            } else if (prefs.contains("remaining")) {
                left = Math.max(0L, prefs.getLong("remaining", 0L));
            } else {
                left = parseHours() * 3600000L;
            }
            if (left <= 0L) left = parseHours() * 3600000L;

            long endAt = System.currentTimeMillis() + left;
            getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE).edit()
                .putBoolean("running", true)
                .putLong("remaining", left)
                .putLong("end_at", endAt)
                .apply();

            updateTimerText();
            updateWidget();

            if (Build.VERSION.SDK_INT >= 33 && !CountdownNotification.hasPermission(this)) {
                requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS },
                    REQUEST_NOTIFICATIONS);
            } else {
                CountdownNotification.show(this, endAt);
            }
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Could not start timer", error);
            stateView.setText("Could not start timer");
        }
    }

    private void pauseTimer() {
        try {
            long left = getRemainingMillis();
            getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE).edit()
                .putBoolean("running", false)
                .putLong("remaining", left)
                .apply();
            CountdownNotification.cancel(this);
            updateWidget();
            updateTimerText();
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Could not pause timer", error);
        }
    }

    private void resetTimer() {
        try {
            hideKeyboard();
            long duration = parseHours() * 3600000L;
            getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE).edit()
                .putBoolean("running", false)
                .putLong("remaining", duration)
                .putLong("end_at", 0L)
                .apply();
            CountdownNotification.cancel(this);
            updateWidget();
            updateTimerText();
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Could not reset timer", error);
        }
    }

    private void updateTimerText() {
        if (timerView == null || stateView == null) return;

        boolean running = isRunning();
        long left = getRemainingMillis();
        if (running && left <= 0L) {
            getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE).edit()
                .putBoolean("running", false)
                .putLong("remaining", 0L)
                .apply();
            CountdownNotification.cancel(this);
            updateWidget();
            running = false;
        }

        long seconds = left / 1000L;
        timerView.setText(String.format(java.util.Locale.getDefault(),
            "%02d:%02d:%02d", seconds / 3600L, (seconds % 3600L) / 60L, seconds % 60L));
        stateView.setText(running ? "COUNTDOWN RUNNING" : (left == 0L ? "COMPLETED" : "PAUSED"));
    }

    private long getRemainingMillis() {
        android.content.SharedPreferences prefs =
            getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE);
        if (prefs.getBoolean("running", false)) {
            return Math.max(0L, prefs.getLong("end_at", 0L) - System.currentTimeMillis());
        }
        return Math.max(0L, prefs.getLong("remaining", DEFAULT_HOURS * 3600000L));
    }

    private boolean isRunning() {
        return getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE)
            .getBoolean("running", false);
    }

    private long getEndAt() {
        return getSharedPreferences(CountdownNotification.PREFS, MODE_PRIVATE)
            .getLong("end_at", 0L);
    }

    private long parseHours() {
        try {
            long value = Long.parseLong(hoursInput.getText().toString().trim());
            return Math.max(1L, Math.min(value, 876000L));
        } catch (Exception ignored) {
            return DEFAULT_HOURS;
        }
    }

    private void updateWidget() {
        try {
            CountdownWidgetProvider.updateAll(this);
        } catch (RuntimeException error) {
            android.util.Log.e("Timeglass", "Widget update failed", error);
        }
    }

    private void askNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && !CountdownNotification.hasPermission(this)) {
            requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS },
                REQUEST_NOTIFICATIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS && grantResults.length > 0
            && grantResults[0] == PackageManager.PERMISSION_GRANTED && isRunning()) {
            CountdownNotification.show(this, getEndAt());
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(hoursInput.getWindowToken(), 0);
            hoursInput.clearFocus();
        } catch (RuntimeException ignored) {}
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String label, int[] colors) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(rounded(colors, 16));
        button.setStateListAnimator(null);
        return button;
    }

    private GradientDrawable rounded(int[] colors, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, colors);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int heightDp) {
        return new LinearLayout.LayoutParams(width, heightDp < 0 ? heightDp : dp(heightDp));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void showBasicError(Throwable error) {
        TextView fallback = new TextView(this);
        fallback.setText("Timeglass could not open.\n\n" + error.getClass().getSimpleName()
            + ": " + String.valueOf(error.getMessage()));
        fallback.setTextColor(Color.WHITE);
        fallback.setTextSize(17);
        fallback.setGravity(Gravity.CENTER);
        fallback.setPadding(dp(24), dp(24), dp(24), dp(24));
        fallback.setBackgroundColor(Color.rgb(17, 23, 48));
        setContentView(fallback);
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        visible = false;
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        visible = false;
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }
}
