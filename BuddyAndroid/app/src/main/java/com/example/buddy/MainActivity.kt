package com.example.buddy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

/** Tap the app icon: wake Buddy. Tap it again: put him away. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val service = Intent(this, BuddyService::class.java)
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow Buddy to show over other apps, then tap the icon again", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else if (BuddyService.running) {
            stopService(service)
        } else {
            startForegroundService(service)
        }
        finish()
    }
}
