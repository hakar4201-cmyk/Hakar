package com.hakar

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 50, 30, 30)
        }

        val title = TextView(this).apply {
            text = "HAKAR NUMBER SCANNER"
            textSize = 22f
        }

        val permissionButton = Button(this).apply {
            text = "ALLOW OVERLAY"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val startButton = Button(this).apply {
            text = "START SCANNER"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(
                        Intent(this@MainActivity, OverlayService::class.java)
                    )
                } else {
                    permissionButton.performClick()
                }
            }
        }

        layout.addView(title)
        layout.addView(permissionButton)
        layout.addView(startButton)

        setContentView(layout)
    }
}
