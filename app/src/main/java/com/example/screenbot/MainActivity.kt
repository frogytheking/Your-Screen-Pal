package com.example.screenbot

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var task: EditText
    private lateinit var status: TextView
    private lateinit var start: Button

    private fun listen() {
        try {
            startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Screen Pal"), 1)
        } catch (e: ActivityNotFoundException) {
            status.text = "No voice input found. Install or enable the Google app."
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val heard = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (requestCode == 1 && resultCode == RESULT_OK && heard != null) {
            task.setText(heard)
            start.performClick()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("talk", false)) listen()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("bot", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 160, 48, 48)
        }
        val key = EditText(this).apply {
            hint = "Gemini API key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs.getString("gemini_key", ""))
        }
        task = EditText(this).apply { hint = "What should I do?" }
        val enable = Button(this).apply {
            text = "1. Turn on screen permission"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        start = Button(this).apply { text = "2. Start" }
        val talk = Button(this).apply {
            text = "\uD83C\uDFA4 Talk"
            setOnClickListener { listen() }
        }
        status = TextView(this)

        start.setOnClickListener {
            val service = BotService.instance
            if (service == null) {
                status.text = "Turn on the screen permission first."
            } else if (key.text.isBlank() || task.text.isBlank()) {
                status.text = "Enter your API key and a task."
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Share your screen?")
                    .setMessage("Your words and screenshots go to Google Gemini. On the free tier Google may " +
                        "use them to improve its products. Close anything private first.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Continue") { _, _ ->
                        prefs.edit().putString("gemini_key", key.text.toString().trim()).apply()
                        moveTaskToBack(true)
                        service.start(key.text.toString().trim(), task.text.toString())
                    }
                    .show()
            }
        }
        val pet = Button(this).apply {
            text = "Wake / sleep Buddy"
            setOnClickListener {
                val service = BotService.instance
                val apiKey = key.text.toString().trim()
                if (service == null) {
                    status.text = "Turn on the screen permission first."
                } else if (service.buddyAwake()) {
                    service.sleepBuddy()
                    status.text = "Buddy is asleep."
                } else if (apiKey.isEmpty()) {
                    status.text = "Enter your Gemini API key first."
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Let Buddy look at your screen?")
                        .setMessage("While awake, he sends a screenshot to Google Gemini about once a minute " +
                            "and when you tap him. On the free tier Google may use it to improve its " +
                            "products. Put him to sleep before banking or private chats: long-press him.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Wake him") { _, _ ->
                            prefs.edit().putString("gemini_key", apiKey).apply()
                            service.wakeBuddy(apiKey)
                            moveTaskToBack(true)
                        }
                        .show()
                }
            }
        }
        listOf(key, pet, task, talk, enable, start, status).forEach { layout.addView(it) }
        setContentView(layout)
    }
}
