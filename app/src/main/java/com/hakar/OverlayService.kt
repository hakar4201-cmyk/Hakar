
package com.hakar

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*
import kotlin.math.abs

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var rectangle: FrameLayout
    private lateinit var result: TextView
    private lateinit var scanButton: Button
    private lateinit var noteWindow: LinearLayout
    private lateinit var params: WindowManager.LayoutParams

    private val handler = Handler(Looper.getMainLooper())
    private val hak = mutableListOf<String>()
    private val detector = NumberDetector()

    private var running = false
    private var lastX = 0
    private var lastY = 0

    private val rectWidth = 240
    private val rectHeight = 120

    private val scanRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            scanNow()
            handler.postDelayed(this, 45000)
        }
    }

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

        scanButton = Button(this).apply {
            text = "START"
            setOnClickListener {
                if (running) stopScanning()
                else startScanning()
            }
        }

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(rectangle, LinearLayout.LayoutParams(rectWidth, rectHeight))
            addView(scanButton)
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

        createNoteWindow()
    }

    private fun createNoteWindow() {
        val title = TextView(this).apply {
            text = "Hak"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(12, 10, 12, 10)
        }

        val list = TextView(this).apply {
            text = "Hak = []\nA = ..."
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(12, 8, 12, 12)
        }

        noteWindow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5, 5, 5, 5)
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                setStroke(2, Color.GRAY)
            }
            addView(title)
            addView(ScrollView(this@OverlayService).apply {
                addView(list)
            })
        }

        val noteParams = WindowManager.LayoutParams(
            260,
            300,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 350
        }

        wm.addView(noteWindow, noteParams)
        noteWindow.tag = list
    }

    private fun updateHak() {
        val list = noteWindow.tag as TextView

        val answer = if (hak.size >= 4) {
            val a = hak.map { it.toDouble() }
            if (a[2] == 0.0) {
                "DIVISION BY ZERO"
            } else {
                abs((a[0] + a[1] / a[2] - a[3]).toInt()).toString()
            }
        } else {
            "WAITING FOR 4 NUMBERS"
        }

        list.text = "Hak = [${hak.joinToString(", ")}]\n\nA = $answer"
    }

    private fun startScanning() {
        running = true
        scanButton.text = "STOP"
        scanRunnable.run()
    }

    private fun stopScanning() {
        running = false
        handler.removeCallbacks(scanRunnable)
        scanButton.text = "START"
    }

    private fun scanNow() {
        result.text = "SCANNING..."

        ScreenCaptureService.captureNext { bitmap ->
            val x = params.x.coerceIn(0, bitmap.width - 1)
            val y = params.y.coerceIn(0, bitmap.height - 1)

            val width = rectWidth.coerceAtMost(bitmap.width - x)
            val height = rectHeight.coerceAtMost(bitmap.height - y)

            val crop = Bitmap.createBitmap(bitmap, x, y, width, height)
            bitmap.recycle()

            detector.scan(crop) { number ->
                crop.recycle()

                result.post {
                    result.text = number

                    if (number != "NOT FOUND" && number != "ERROR") {
                        hak.add(0, number)

                        if (hak.size > 5) {
                            hak.removeAt(hak.lastIndex)
                        }

                        updateHak()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        stopScanning()
        if (::panel.isInitialized) wm.removeView(panel)
        if (::noteWindow.isInitialized) wm.removeView(noteWindow)
        detector.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
