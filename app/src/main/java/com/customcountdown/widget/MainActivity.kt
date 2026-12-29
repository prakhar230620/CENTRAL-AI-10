package com.customcountdown.widget

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    companion object {
        const val PREFS = "countdown_prefs"
        private const val DEFAULT_DURATION = 300L * 3_600_000L
        private const val REQUEST_NOTIFICATIONS = 42
    }

    private lateinit var hoursInput: EditText
    private lateinit var timerText: TextView
    private lateinit var stateText: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var screenReady = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!screenReady || isFinishing) return
            try {
                renderTimer()
            } catch (t: Throwable) {
                android.util.Log.e("CustomCountdown", "Timer UI refresh failed", t)
            }
            if (screenReady && !isFinishing) handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            window.statusBarColor = Color.rgb(13, 18, 38)
            window.navigationBarColor = Color.rgb(13, 18, 38)
            val root = createScreen()
            setContentView(root)
            screenReady = true

            val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
            val running = prefs.getBoolean("running", false)
            val remaining = if (running) {
                (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
            } else {
                prefs.getLong("remaining", DEFAULT_DURATION).coerceAtLeast(0L)
            }
            hoursInput.setText((remaining / 3_600_000L).coerceAtLeast(1L).toString())
            renderTimer()
            showPreviousCrashIfAny()
        } catch (t: Throwable) {
            screenReady = false
            android.util.Log.e("CustomCountdown", "Activity onCreate failed", t)
            showFatalError(t)
        }
    }

    private fun createScreen(): ScrollView {
        val background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(10, 17, 38), Color.rgb(29, 34, 68), Color.rgb(49, 28, 76))
        )
        val root = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(13, 18, 38))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(28), dp(22), dp(24))
            this.background = background
        }

        content.addView(text("TIME  •  FOCUS  •  CONTROL", 11f, Color.rgb(185, 198, 235), true), lp(-1, 30))
        content.addView(text("Custom Countdown", 27f, Color.WHITE, true), lp(-1, 48))
        content.addView(text("A little more control over your time.", 13f, Color.rgb(185, 195, 225), false), lp(-1, 36))

        val timerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(22), dp(12), dp(22))
            this.background = rounded(intArrayOf(Color.rgb(65, 83, 153), Color.rgb(94, 54, 137)), 26)
        }
        timerCard.addView(text("TIME REMAINING", 11f, Color.rgb(221, 227, 255), true), lp(-1, 28))
        timerText = text("300:00:00", 40f, Color.WHITE, true).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        timerCard.addView(timerText, lp(-1, 68))
        stateText = text("PAUSED", 12f, Color.rgb(220, 225, 250), true)
        timerCard.addView(stateText, lp(-1, 28))
        content.addView(timerCard, LinearLayout.LayoutParams(-1, dp(172)).apply {
            topMargin = dp(18)
            bottomMargin = dp(22)
        })

        val inputCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            this.background = rounded(intArrayOf(Color.rgb(43, 49, 82), Color.rgb(36, 38, 69)), 20)
        }
        inputCard.addView(text("Countdown duration", 16f, Color.WHITE, true), lp(-1, 30))
        inputCard.addView(text("Enter total hours", 12f, Color.rgb(183, 192, 220), false), lp(-1, 25))
        hoursInput = EditText(this).apply {
            hint = "300"
            setHintTextColor(Color.rgb(150, 160, 190))
            setTextColor(Color.WHITE)
            textSize = 17f
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            isSingleLine = true
            setPadding(dp(14), 0, dp(14), 0)
            this.background = rounded(intArrayOf(Color.rgb(57, 63, 96)), 12)
        }
        inputCard.addView(hoursInput, lp(-1, 52))
        content.addView(inputCard, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(18)
        })

        val start = action("Start / Resume", intArrayOf(Color.rgb(103, 126, 248), Color.rgb(139, 91, 222)))
        val pause = action("Pause", intArrayOf(Color.rgb(64, 73, 112), Color.rgb(76, 60, 112)))
        val reset = action("Reset", intArrayOf(Color.rgb(47, 56, 83), Color.rgb(61, 48, 83)))
        content.addView(start, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(10) })
        content.addView(pause, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) })
        content.addView(reset, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(16) })
        content.addView(
            text("Keep the notification visible while the countdown is running.", 12f, Color.rgb(167, 180, 214), false),
            lp(-1, 42)
        )

        start.setOnClickListener {
            try {
                val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
                val wasRunning = prefs.getBoolean("running", false)
                val left = if (wasRunning) {
                    (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
                } else {
                    prefs.getLong("remaining", DEFAULT_DURATION).coerceAtLeast(0L)
                }
                val duration = if (left > 0L) left else parseHours() * 3_600_000L
                prefs.edit()
                    .putBoolean("running", true)
                    .putLong("end_at", System.currentTimeMillis() + duration)
                    .putLong("remaining", duration)
                    .apply()
                safeStartService()
                updateHomeWidget()
                renderTimer()
                askNotificationPermission()
            } catch (t: Throwable) {
                android.util.Log.e("CustomCountdown", "Start button failed", t)
                stateText.text = "Could not start timer"
            }
        }

        pause.setOnClickListener {
            try {
                val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
                val left = if (prefs.getBoolean("running", false)) {
                    (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
                } else {
                    prefs.getLong("remaining", DEFAULT_DURATION).coerceAtLeast(0L)
                }
                prefs.edit().putBoolean("running", false).putLong("remaining", left).apply()
                CountdownService.stop(this)
                updateHomeWidget()
                renderTimer()
            } catch (t: Throwable) {
                android.util.Log.e("CustomCountdown", "Pause button failed", t)
                stateText.text = "Could not pause timer"
            }
        }

        reset.setOnClickListener {
            try {
                val duration = parseHours() * 3_600_000L
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("running", false)
                    .putLong("remaining", duration)
                    .putLong("end_at", 0L)
                    .apply()
                CountdownService.stop(this)
                updateHomeWidget()
                renderTimer()
            } catch (t: Throwable) {
                android.util.Log.e("CustomCountdown", "Reset button failed", t)
                stateText.text = "Could not reset timer"
            }
        }

        root.addView(content)
        return root
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    private fun safeStartService() {
        try {
            CountdownService.start(this)
        } catch (t: Throwable) {
            android.util.Log.e("CustomCountdown", "Foreground service start failed", t)
            stateText.text = "Timer active • notification unavailable"
        }
    }

    private fun renderTimer() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val running = prefs.getBoolean("running", false)
        val remaining = if (running) {
            (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
        } else {
            prefs.getLong("remaining", DEFAULT_DURATION).coerceAtLeast(0L)
        }
        val totalSeconds = remaining / 1000L
        timerText.text = "%02d:%02d:%02d".format(
            totalSeconds / 3600L,
            (totalSeconds % 3600L) / 60L,
            totalSeconds % 60L
        )
        stateText.text = when {
            running && remaining > 0L -> "COUNTDOWN RUNNING"
            remaining == 0L -> "COMPLETED"
            else -> "PAUSED"
        }
        if (running && remaining == 0L) {
            prefs.edit().putBoolean("running", false).putLong("remaining", 0L).apply()
            CountdownService.stop(this)
            updateHomeWidget()
        }
    }

    private fun updateHomeWidget() {
        try {
            CountdownWidgetProvider.updateAll(this)
        } catch (t: Throwable) {
            android.util.Log.e("CustomCountdown", "Home widget update failed", t)
        }
    }

    private fun parseHours(): Long =
        hoursInput.text.toString().toLongOrNull()?.coerceIn(1L, 876000L) ?: 300L

    private fun text(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun action(value: String, colors: IntArray) = Button(this).apply {
        text = value
        textSize = 15f
        setTextColor(Color.WHITE)
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(colors, 16)
        stateListAnimator = null
    }

    private fun rounded(colors: IntArray, radiusDp: Int) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun lp(width: Int, heightDp: Int) =
        LinearLayout.LayoutParams(width, dp(heightDp))

    private fun dp(value: Int) =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showPreviousCrashIfAny() {
        val prefs = getSharedPreferences("diagnostics", MODE_PRIVATE)
        val report = prefs.getString("last_crash", null) ?: return
        prefs.edit().remove("last_crash").apply()
        android.app.AlertDialog.Builder(this)
            .setTitle("Previous app error captured")
            .setMessage(report.take(3500))
            .setPositiveButton("Copy error") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Countdown error", report))
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showFatalError(error: Throwable) {
        val report = android.util.Log.getStackTraceString(error)
        val message = TextView(this).apply {
            text = "Custom Countdown\n\nThe screen could not open. Error details:\n\n${error.javaClass.name}\n${error.message ?: "No message"}"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.rgb(16, 22, 44))
        }
        setContentView(message)
        android.app.AlertDialog.Builder(this)
            .setTitle("App startup error")
            .setMessage(report.take(3500))
            .setPositiveButton("Copy error") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Countdown error", report))
            }
            .setNegativeButton("Close", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (screenReady) {
            handler.removeCallbacks(ticker)
            handler.post(ticker)
        }
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        screenReady = false
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }
}
