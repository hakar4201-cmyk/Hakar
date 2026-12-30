package com.hakar

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.*
import android.widget.*

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var rectangle: FrameLayout
    private lateinit var result: TextView
    private lateinit var params: WindowManager.LayoutParams

    private var lastX = 0
    private var lastY = 0

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        result = TextView(this).apply {
            text = "?"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        rectangle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke(4, Color.CYAN)
            }
            addView(result)
        }

        val scan = Button(this).apply {
            text = "SCAN"
            setOnClickListener {
                result.text = "SCANNING..."
                ScreenCaptureService.captureNext { bitmap ->
                    NumberDetector().scan(bitmap) { number ->
                        result.post {
                            result.text = number
                        }
                    }
                }
            }
        }

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(rectangle, LinearLayout.LayoutParams(240, 120))
            addView(scan)
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 200
        }

        wm.addView(panel, params)

        rectangle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.rawX.toInt()
                    lastY = event.rawY.toInt()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x += event.rawX.toInt() - lastX
                    params.y += event.rawY.toInt() - lastY
                    lastX = event.rawX.toInt()
                    lastY = event.rawY.toInt()
                    wm.updateViewLayout(panel, params)
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        if (::panel.isInitialized) wm.removeView(panel)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
