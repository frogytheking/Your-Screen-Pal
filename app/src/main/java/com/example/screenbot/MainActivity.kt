package com.example.screenbot

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("bot", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 160, 48, 48)
        }
        val key = EditText(this).apply {
            hint = "Anthropic API key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("key", ""))
        }
        val task = EditText(this).apply { hint = "What should I do?" }
        val enable = Button(this).apply {
            text = "1. Turn on screen permission"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val start = Button(this).apply { text = "2. Start" }
        val status = TextView(this)

        start.setOnClickListener {
            val service = BotService.instance
            if (service == null) {
                status.text = "Turn on the screen permission first."
            } else if (key.text.isBlank() || task.text.isBlank()) {
                status.text = "Enter your API key and a task."
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Share your screen?")
                    .setMessage("Screenshots will be sent to Anthropic while this task runs. " +
                        "Close anything private first.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Continue") { _, _ ->
                        prefs.edit().putString("key", key.text.toString().trim()).apply()
                        moveTaskToBack(true)
                        service.start(key.text.toString().trim(), task.text.toString())
                    }
                    .show()
            }
        }
        listOf(key, task, enable, start, status).forEach { layout.addView(it) }
        setContentView(layout)
    }
}
