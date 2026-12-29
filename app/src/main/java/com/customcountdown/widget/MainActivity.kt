package com.customcountdown.widget

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    companion object {
        const val PREFS = "countdown_prefs"
        private const val DEFAULT_DURATION = 300L * 3_600_000L
    }

    private lateinit var hoursInput: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val running = prefs.getBoolean("running", false)
        val endAt = prefs.getLong("end_at", 0L)
        val remaining = if (running) (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
            else prefs.getLong("remaining", DEFAULT_DURATION)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
        }
        layout.addView(TextView(this).apply {
            text = "Custom Countdown"
            textSize = 24f
        })
        layout.addView(TextView(this).apply {
            text = "Set total hours. Default is 300 hours."
            textSize = 14f
            setPadding(0, 12, 0, 16)
        })
        hoursInput = EditText(this).apply {
            hint = "Total hours (e.g. 300)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((remaining / 3_600_000L).coerceAtLeast(1L).toString())
        }
        status = TextView(this).apply {
            textSize = 14f
            setPadding(0, 16, 0, 16)
        }
        val start = Button(this).apply { text = "Start / Resume" }
        val pause = Button(this).apply { text = "Pause" }
        val reset = Button(this).apply { text = "Reset to entered hours" }
        layout.addView(hoursInput)
        layout.addView(start)
        layout.addView(pause)
        layout.addView(reset)
        layout.addView(status)
        setContentView(layout)

        start.setOnClickListener {
            val p = getSharedPreferences(PREFS, MODE_PRIVATE)
            val wasRunning = p.getBoolean("running", false)
            val rem = if (wasRunning)
                (p.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
            else p.getLong("remaining", DEFAULT_DURATION)
            val duration = if (rem > 0L) rem else parseHours() * 3_600_000L
            p.edit().putBoolean("running", true)
                .putLong("end_at", System.currentTimeMillis() + duration)
                .putLong("remaining", duration).apply()
            CountdownService.start(this)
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
            prefs.edit().putBoolean("running", false).putLong("remaining", duration)
                .putLong("end_at", 0L).apply()
            CountdownService.stop(this)
            refresh()
        }
        if (running && remaining > 0L) CountdownService.start(this)
        refresh()
    }

    private fun parseHours(): Long =
        hoursInput.text.toString().toLongOrNull()?.coerceIn(1L, 876000L) ?: 300L

    private fun refresh() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val running = prefs.getBoolean("running", false)
        val rem = if (running)
            (prefs.getLong("end_at", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)
        else prefs.getLong("remaining", DEFAULT_DURATION)
        val seconds = rem / 1000L
        status.text = "Current: %02d:%02d:%02d  •  %s".format(
            seconds / 3600L, (seconds % 3600L) / 60L, seconds % 60L,
            if (running) "Running" else "Paused"
        )
        CountdownWidgetProvider.updateAll(this)
    }
}
