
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
    private val targets = mutableListOf<TapTarget>()

    private var running = false
    private var lastX = 0
    private var lastY = 0

    private val rectWidth = 240
    private val rectHeight = 120

    private data class TapTarget(
        val view: TextView,
        val params: WindowManager.LayoutParams
    )

    private val scanRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            scanNow()
            handler.postDelayed(this, 49000)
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
        createTapTargets()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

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

    private fun createTapTargets() {
        addTarget("تاپ١", Color.BLACK, false, 20, 450, 85, 48)
        addTarget("تاپ٢", Color.BLACK, false, 120, 450, 85, 48)

        addTarget("1", Color.YELLOW, true, 20, 530, 58, 58)
        addTarget("2", Color.YELLOW, true, 90, 530, 58, 58)
        addTarget("3", Color.YELLOW, true, 160, 530, 58, 58)
    }

    private fun addTarget(
        label: String,
        color: Int,
        circle: Boolean,
        x: Int,
        y: Int,
        width: Int,
        height: Int
    ) {
        val view = TextView(this).apply {
            text = label
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(if (color == Color.BLACK) Color.WHITE else Color.BLACK)
            background = GradientDrawable().apply {
                setColor(color)
                if (circle) shape = GradientDrawable.OVAL
                else cornerRadius = dp(5).toFloat()
            }
        }

        val targetParams = WindowManager.LayoutParams(
            dp(width),
            dp(height),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = dp(x)
            this.y = dp(y)
        }

        wm.addView(view, targetParams)

        val target = TapTarget(view, targetParams)
        targets.add(target)

        var startX = 0
        var startY = 0

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX.toInt()
                    startY = event.rawY.toInt()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    targetParams.x += event.rawX.toInt() - startX
                    targetParams.y += event.rawY.toInt() - startY
                    startX = event.rawX.toInt()
                    startY = event.rawY.toInt()
                    wm.updateViewLayout(view, targetParams)
                    true
                }
                else -> true
            }
        }
    }

    private fun updateHak(): Int? {
        val list = noteWindow.tag as TextView

        if (hak.size < 4) {
            list.text = "Hak = [${hak.joinToString(", ")}]\n\nA = WAITING FOR 4 NUMBERS"
            return null
        }

        val a = hak.map { it.toDouble() }

        if (a[2] == 0.0) {
            list.text = "Hak = [${hak.joinToString(", ")}]\n\nA = DIVISION BY ZERO"
            return null
        }

        val answer = abs(
            (a[0] + a[1] / a[2] - a[3]).toInt()
        )

        list.text = "Hak = [${hak.joinToString(", ")}]\n\nA = $answer"
        return answer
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

                        val answer = updateHak()

                        if (answer != null) {
                            handler.postDelayed({
                                performAutoTaps(answer)
                            }, 3000)
                        }
                    }
                }
            }
        }
    }

    private fun performAutoTaps(answer: Int) {
        val selected = mutableListOf<TapTarget>()

        // Group 1: black rectangles
        if (answer in 1..18) {
            selected.add(targets[0])
        } else if (answer >= 19) {
            selected.add(targets[1])
        }

        // Group 2: yellow circles
        when {
            answer in 0..12 -> selected.add(targets[2])
            answer in 13..24 -> selected.add(targets[3])
            answer >= 25 -> selected.add(targets[4])
        }

        if (selected.isEmpty()) return

        val points = selected.map { target ->
            val location = IntArray(2)
            target.view.getLocationOnScreen(location)

            Pair(
                location[0] + target.view.width / 2,
                location[1] + target.view.height / 2
            )
        }

        // Temporarily make tap overlays transparent to touch
        targets.forEach { target ->
            target.params.flags =
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            wm.updateViewLayout(target.view, target.params)
        }

        AutoTapAccessibilityService.tapTogether(points)

        handler.postDelayed({
            targets.forEach { target ->
                target.params.flags =
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                wm.updateViewLayout(target.view, target.params)
            }
        }, 500)
    }

    override fun onDestroy() {
        stopScanning()

        if (::panel.isInitialized) wm.removeView(panel)
        if (::noteWindow.isInitialized) wm.removeView(noteWindow)

        targets.forEach {
            wm.removeView(it.view)
        }

        detector.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
