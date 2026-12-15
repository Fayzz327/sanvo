package com.sanvo.app.reader

import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import kotlin.math.roundToInt

/** Main-thread only. One projection, one virtual display, a fresh surface per tap. */
internal class TapCapture(
    private val projection: MediaProjection,
    private val density: Int,
    private val onStop: () -> Unit
) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private var display: VirtualDisplay? = null
    private var width = 0
    private var height = 0
    private val callback = object : MediaProjection.Callback() {
        override fun onStop() = this@TapCapture.onStop()

        override fun onCapturedContentResize(width: Int, height: Int) {
            resize(width, height)
        }
    }

    fun start(w: Int, h: Int) {
        projection.registerCallback(callback, main)
        resize(w, h)
        display = checkNotNull(projection.createVirtualDisplay(
            "Sanvo", width, height, density, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            null, null, main
        ))
    }

    fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val scale = minOf(1f, 2400f / maxOf(w, h), 1440f / minOf(w, h))
        width = (w * scale).roundToInt().coerceAtLeast(1)
        height = (h * scale).roundToInt().coerceAtLeast(1)
    }

    suspend fun frame(): Bitmap {
        val output = checkNotNull(display)
        output.resize(width, height, density)
        val result = CompletableDeferred<Bitmap>()
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        try {
            reader.setOnImageAvailableListener({ source ->
                if (!result.isCompleted) {
                    try {
                        source.acquireLatestImage()?.use { result.complete(it.copyPixels()) }
                    } catch (e: Exception) {
                        result.completeExceptionally(e)
                    }
                }
            }, main)
            output.setSurface(reader.surface)
            return withTimeout(4000) { result.await() }
        } finally {
            reader.setOnImageAvailableListener(null, null)
            runCatching { output.setSurface(null) }
            reader.close()
        }
    }

    private fun Image.copyPixels(): Bitmap {
        val plane = planes.first()
        check(plane.pixelStride == 4)
        val buffer = plane.buffer
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (plane.rowStride == width * 4) {
            bitmap.copyPixelsFromBuffer(buffer)
        } else {
            // The last row may have no padding. Only copy the visible pixels.
            val packed = java.nio.ByteBuffer.allocate(width * height * 4)
            for (row in 0 until height) {
                val start = row * plane.rowStride
                buffer.position(start)
                buffer.limit(start + width * 4)
                packed.put(buffer)
                buffer.limit(buffer.capacity())
            }
            packed.rewind()
            bitmap.copyPixelsFromBuffer(packed)
        }
        return bitmap
    }

    override fun close() {
        projection.unregisterCallback(callback)
        display?.release()
        display = null
        projection.stop()
    }
}
