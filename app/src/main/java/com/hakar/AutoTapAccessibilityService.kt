
package com.hakar

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent

class AutoTapAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AutoTapAccessibilityService? = null

        fun tapTogether(points: List<Pair<Int, Int>>): Boolean {
            return instance?.performTaps(points) ?: false
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    private fun performTaps(points: List<Pair<Int, Int>>): Boolean {
        if (Build.VERSION.SDK_INT < 24 || points.isEmpty()) return false

        val builder = GestureDescription.Builder()

        points.forEach { (x, y) ->
            val path = Path().apply {
                moveTo(x.toFloat(), y.toFloat())
            }

            builder.addStroke(
                GestureDescription.StrokeDescription(path, 0, 100)
            )
        }

        return dispatchGesture(builder.build(), null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
