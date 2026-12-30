package com.hakar

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val requestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 50, 30, 30)
        }

        layout.addView(TextView(this).apply {
            text = "HAKAR NUMBER SCANNER"
            textSize = 22f
        })

        layout.addView(Button(this).apply {
            text = "ALLOW OVERLAY"
            setOnClickListener {
                val i = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(i)
            }
        })

        layout.addView(Button(this).apply {
            text = "START SCANNER"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    val manager =
                        getSystemService(MEDIA_PROJECTION_SERVICE)
                            as MediaProjectionManager

                    startActivityForResult(
                        manager.createScreenCaptureIntent(),
                        requestCode
                    )
                }
            }
        })

        setContentView(layout)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == this.requestCode &&
            resultCode == RESULT_OK && data != null
        ) {
            val serviceIntent = Intent(
                this,
                ScreenCaptureService::class.java
            ).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }

            startForegroundService(serviceIntent)

            startService(
                Intent(this, OverlayService::class.java)
            )
        }
    }
}
