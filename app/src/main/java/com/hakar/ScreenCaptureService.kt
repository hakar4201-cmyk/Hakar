package com.hakar

import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import java.nio.ByteBuffer

class ScreenCaptureService : Service() {

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var callback: ((Bitmap) -> Unit)? = null

    private val handlerThread = HandlerThread("HakarCapture").apply {
        start()
    }
    private val handler by lazy { Handler(handlerThread.looper) }

    companion object {
        @Volatile
        private var instance: ScreenCaptureService? = null

        fun captureNext(callback: (Bitmap) -> Unit) {
            instance?.requestCapture(callback)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        val resultCode = intent?.getIntExtra("resultCode", 0) ?: 0
        val data = intent?.getParcelableExtra<Intent>("data")
            ?: return START_NOT_STICKY

        startForeground(1, createNotification())

        val manager = getSystemService(MEDIA_PROJECTION_SERVICE)
            as MediaProjectionManager

        projection = manager.getMediaProjection(resultCode, data)

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        reader = ImageReader.newInstance(
            width, height, PixelFormat.RGBA_8888, 3
        )

        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener

            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * image.width

                val fullBitmap = Bitmap.createBitmap(
                    image.width + rowPadding / pixelStride,
                    image.height,
                    Bitmap.Config.ARGB_8888
                )

                fullBitmap.copyPixelsFromBuffer(buffer)

                val bitmap = Bitmap.createBitmap(
                    fullBitmap, 0, 0, image.width, image.height
                )
                fullBitmap.recycle()

                callback?.let {
                    callback = null
                    it(bitmap)
                }
            } finally {
                image.close()
            }
        }, handler)

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    display?.release()
                    display = null
                }
            },
            handler
        )

        display = projection?.createVirtualDisplay(
            "HakarCapture",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface,
            null,
            handler
        )

        return START_NOT_STICKY
    }

    private fun requestCapture(onCaptured: (Bitmap) -> Unit) {
        callback = onCaptured
    }

    private fun createNotification(): Notification {
        val channelId = "hakar_capture"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "Hakar Screen Capture",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        return Notification.Builder(this, channelId)
            .setContentTitle("Hakar")
            .setContentText("Screen scanning is active")
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .build()
    }

    override fun onDestroy() {
        instance = null
        display?.release()
        reader?.close()
        projection?.stop()
        handlerThread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
