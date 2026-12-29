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
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    companion object {
        const val PREFS = "countdown_prefs"
        private const val DEFAULT_DURATION = 300L * 3_600_000L
        private const val NOTIFICATION_PERMISSION_REQUEST = 42
    }

    private lateinit var hoursInput: EditText
    private lateinit var timerText: TextView
    private lateinit var statusText: TextView
    private var uiReady = false
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!uiReady) return
            try {
                refresh()
            } catch (error: Exception) {
                android.util.Log.e("CustomCountdown", "Timer display refresh failed", error)
            }
            if (uiReady) handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            window.statusBarColor = Color.rgb(12, 17, 35)
            window.navigationBarColor = Color.rgb(12, 17, 35)
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            buildInterface()
            uiReady = true
            val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
            val running = prefs.getBoolean("running", false)
            val endAt = prefs.getLong("end_at", 0L)
            val remaining = if (running) (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
                else prefs.getLong("remaining", DEFAULT_DURATION)
            hoursInput.setText((remaining / 3_600_000L).coerceAtLeast(1L).toString())
            refresh()
        } catch (error: Exception) {
            uiReady = false
            android.util.Log.e("CustomCountdown", "Activity launch failed", error)
            val fallback = TextView(this).apply {
                text = "Custom Countdown\n\nThe timer screen could not load. Please reopen the app.\n\nError: ${error.javaClass.simpleName}"
                textSize = 17f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(32, 32, 32, 32)
                setBackgroundColor(Color.rgb(18, 24, 45))
            }
            setContentView(fallback)
        }
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(12, 17, 35), Color.rgb(25, 31, 61), Color.rgb(39, 24, 66))
            )
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val eyebrow = label("TIME • FOCUS • CONTROL", 11f, Color.rgb(163, 177, 220), true)
        eyebrow.letterSpacing = 0.18f
        content.addView(eyebrow, fullWidth(28))

        val heading = label("Custom Countdown", 27f, Color.WHITE, true)
        content.addView(heading, fullWidth(42))

        val subtitle = label("Your time, beautifully in view.", 14f, Color.rgb(184, 194, 224), false)
        content.addView(subtitle, fullWidth(44))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(26), dp(18), dp(24))
            background = rounded(
                intArrayOf(Color.rgb(75, 91, 159), Color.rgb(92, 57, 143)),
                30f, Color.argb(75, 255, 255, 255)
            )
        }
        hero.addView(label("TIME REMAINING", 11f, Color.rgb(220, 225, 255), true))
        timerText = label("300:00:00", 43f, Color.WHITE, true).apply {
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = -0.04f
            setPadding(0, dp(14), 0, dp(12))
        }
        hero.addView(timerText)
        statusText = label("●  READY TO START", 12f, Color.rgb(213, 224, 255), true)
        hero.addView(statusText)
        content.addView(hero, LinearLayout.LayoutParams(-1, dp(190)).apply {
            topMargin = dp(18)
            bottomMargin = dp(22)
        })

        val settings = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(
                intArrayOf(Color.argb(100, 255, 255, 255), Color.argb(45, 255, 255, 255)),
                24f, Color.argb(65, 255, 255, 255)
            )
        }
        settings.addView(label("Set countdown duration", 17f, Color.WHITE, true))
        settings.addView(label("Enter total hours (1 to 876000)", 12f, Color.rgb(187, 197, 222), false).apply {
            setPadding(0, dp(5), 0, dp(12))
        })
        hoursInput = EditText(this).apply {
            hint = "e.g. 300"
            setHintTextColor(Color.rgb(150, 160, 190))
            setTextColor(Color.WHITE)
            textSize = 17f
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            isSingleLine = true
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(intArrayOf(Color.argb(90, 255, 255, 255)), 15f, Color.argb(85, 255, 255, 255))
        }
        settings.addView(hoursInput, LinearLayout.LayoutParams(-1, dp(54)))
        content.addView(settings, fullWidth(0).apply {
            topMargin = dp(2)
            bottomMargin = dp(18)
        })

        val start = actionButton("Start / Resume", intArrayOf(Color.rgb(111, 133, 255), Color.rgb(146, 105, 236)))
        val pause = actionButton("Pause", intArrayOf(Color.rgb(64, 77, 112), Color.rgb(75, 65, 111)))
        val reset = actionButton("Reset timer", intArrayOf(Color.rgb(48, 58, 82), Color.rgb(58, 48, 83)))
        content.addView(start, fullWidth(58).apply { bottomMargin = dp(10) })
        content.addView(pause, fullWidth(54).apply { bottomMargin = dp(10) })
        content.addView(reset, fullWidth(54).apply { bottomMargin = dp(18) })

        start.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_PERMISSION_REQUEST)
            }
            val p = getSharedPreferences(PREFS, MODE_PRIVATE)
            val wasRunning = p.getBoolean("running", false)
            val rem = if (wasRunning)
                (p.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
            else p.getLong("remaining", DEFAULT_DURATION)
            val duration = if (rem > 0L) rem else parseHours() * 3_600_000L
            p.edit().putBoolean("running", true)
                .putLong("end_at", System.currentTimeMillis() + duration)
                .putLong("remaining", duration).apply()
            startServiceSafely()
            refresh()
        }

        pause.setOnClickListener {
            val p = getSharedPreferences(PREFS, MODE_PRIVATE)
            val rem = if (p.getBoolean("running", false))
                (p.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
            else p.getLong("remaining", DEFAULT_DURATION)
            p.edit().putBoolean("running", false).putLong("remaining", rem).apply()
            CountdownService.stop(this)
            refresh()
        }

        reset.setOnClickListener {
            val duration = parseHours() * 3_600_000L
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("running", false).putLong("remaining", duration)
                .putLong("end_at", 0L).apply()
            CountdownService.stop(this)
            refresh()
        }

        content.addView(label("The countdown stays active in your notification while running.", 12f,
            Color.rgb(166, 178, 210), false).apply { gravity = Gravity.CENTER; setPadding(dp(8), 0, dp(8), 0) },
            fullWidth(48))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFICATION_PERMISSION_REQUEST)
        }
    }

    private fun refresh() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val running = prefs.getBoolean("running", false)
        val rem = if (running)
            (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
        else prefs.getLong("remaining", DEFAULT_DURATION)
        val seconds = rem / 1000L
        timerText.text = "%02d:%02d:%02d".format(seconds / 3600L, (seconds % 3600L) / 60L, seconds % 60L)
        statusText.text = if (running) "●  COUNTDOWN RUNNING" else if (rem == 0L) "●  COMPLETED" else "●  PAUSED"
        try {
            CountdownWidgetProvider.updateAll(this)
        } catch (error: Exception) {
            android.util.Log.e("CustomCountdown", "Home widget refresh failed", error)
        }
    }

    private fun startServiceSafely() {
        try {
            CountdownService.start(this)
        } catch (error: Exception) {
            android.util.Log.e("CustomCountdown", "Countdown service unavailable", error)
            statusText.text = "●  TIMER RUNNING IN APP"
        }
    }

    private fun parseHours(): Long =
        hoursInput.text.toString().toLongOrNull()?.coerceIn(1L, 876000L) ?: 300L

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

    private fun actionButton(value: String, colors: IntArray) = Button(this).apply {
        text = value
        textSize = 15f
        setTextColor(Color.WHITE)
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(colors, 17f, Color.argb(65, 255, 255, 255))
        stateListAnimator = null
    }

    private fun rounded(colors: IntArray, radius: Float, stroke: Int) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun fullWidth(height: Int) = LinearLayout.LayoutParams(-1, if (height == 0) -2 else dp(height))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float) = (value * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        if (uiReady) handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }
}
