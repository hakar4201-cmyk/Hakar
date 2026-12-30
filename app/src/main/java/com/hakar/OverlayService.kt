package com.hakar

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlay: LinearLayout
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val rectangle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                setStroke(4, Color.CYAN)
                cornerRadius = 8f
            }
        }

        val result = TextView(this).apply {
            text = "?"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        rectangle.addView(
            result,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val resize = TextView(this).apply {
            text = "◢"
            textSize = 22f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        rectangle.addView(
            resize,
            FrameLayout.LayoutParams(40, 40, Gravity.BOTTOM or Gravity.END)
        )

        val scan = Button(this).apply {
            text = "SCAN"
            setOnClickListener {
                result.text = "..."
            }
        }

        overlay = LinearLayout(this).apply {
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

        windowManager.addView(overlay, params)

        rectangle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> true
                MotionEvent.ACTION_MOVE -> {
                    params.x += event.rawX.toInt() - lastX
                    params.y += event.rawY.toInt() - lastY
                    windowManager.updateViewLayout(overlay, params)
                    lastX = event.rawX.toInt()
                    lastY = event.rawY.toInt()
                    true
                }
                else -> false
            }
        }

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
                    windowManager.updateViewLayout(overlay, params)
                    true
                }
                else -> false
            }
        }

        resize.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.rawX.toInt()
                    lastY = event.rawY.toInt()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val width = (rectangle.width + event.rawX.toInt() - lastX).coerceAtLeast(100)
                    val height = (rectangle.height + event.rawY.toInt() - lastY).coerceAtLeast(60)
                    rectangle.layoutParams.width = width
                    rectangle.layoutParams.height = height
                    rectangle.requestLayout()
                    lastX = event.rawX.toInt()
                    lastY = event.rawY.toInt()
                    true
                }
                else -> false
            }
        }
    }

    private var lastX = 0
    private var lastY = 0

    override fun onDestroy() {
        if (::overlay.isInitialized) {
            windowManager.removeView(overlay)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
