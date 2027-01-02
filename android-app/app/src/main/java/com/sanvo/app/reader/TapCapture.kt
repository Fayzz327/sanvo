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
import android.os.SystemClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import kotlin.math.roundToInt

/** One user grant and one virtual display. Manual and live readers are mutually exclusive. */
internal class TapCapture(
    private val projection: MediaProjection,
    private val density: Int,
    private val onVisibility: (Boolean) -> Unit,
    private val onResize: () -> Unit,
    private val onStop: () -> Unit
) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private var display: VirtualDisplay? = null
    var width = 0
        private set
    var height = 0
        private set
    private var stream: ImageReader? = null
    private var held: Image? = null
    private var cancelStream: (() -> Unit)? = null
    private var closed = false
    private val callback = object : MediaProjection.Callback() {
        override fun onStop() = this@TapCapture.onStop()

        override fun onCapturedContentResize(width: Int, height: Int) {
            resize(width, height)
        }

        override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
            if (!closed) onVisibility(isVisible)
        }
    }

    fun start(w: Int, h: Int, audioOnly: Boolean = false) {
        projection.registerCallback(callback, main)
        resize(w, h)
        if (audioOnly) return
        display = checkNotNull(projection.createVirtualDisplay(
            "Sanvo", width, height, density, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            null, null, main
        ))
    }

    fun resize(w: Int, h: Int) {
        if (closed || w <= 0 || h <= 0) return
        val scale = minOf(1f, 2160f / maxOf(w, h), 1080f / minOf(w, h))
        val oldWidth = width
        val oldHeight = height
        width = (w * scale).roundToInt().coerceAtLeast(1)
        height = (h * scale).roundToInt().coerceAtLeast(1)
        if (display != null && (oldWidth != width || oldHeight != height)) onResize()
    }

    fun pause() {
        cancelStream?.invoke()
        cancelStream = null
        held?.close()
        held = null
        stream?.let {
            stream = null
            it.setOnImageAvailableListener(null, null)
            runCatching { display?.setSurface(null) }
            it.close()
        }
    }

    private fun Image.sample(area: ReadingArea): ScrollGrid {
        val plane = planes.first()
        val bytes = plane.buffer
        val columns = 42
        val box = area.pixels(width, height)
        val stride = (box.height / 600).coerceAtLeast(2)
        val margin = if (area == ReadingArea.full) height / 16 else 0
        val rows = (box.height - 2 * margin) / stride
        val data = IntArray(rows * columns)
        for (row in 0 until rows) {
            val base = (box.top + margin + row * stride) * plane.rowStride
            for (col in 0 until columns) {
                val x = box.left + (col + 1) * box.width / (columns + 1)
                val i = base + x * plane.pixelStride
                val luminance = ((bytes[i].toInt() and 255) + 2 * (bytes[i + 1].toInt() and 255) +
                    (bytes[i + 2].toInt() and 255)) / 4
                // Secure overlay rectangles are black in a full-display capture.
                data[row * columns + col] = if (luminance <= 2 && (margin <= 8 ||
                    bytes[i - 8 * plane.rowStride].toInt() == 0 ||
                    bytes[i + 8 * plane.rowStride].toInt() == 0)) -1 else luminance
            }
        }
        return ScrollGrid(data, columns, stride)
    }

    fun follow(area: ReadingArea, moved: (Int?) -> Unit, blank: () -> Unit, settled: (Bitmap) -> Unit) {
        pause()
        val output = checkNotNull(display)
        output.resize(width, height, density)
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        stream = reader
        var previous: ScrollGrid? = null
        var last = 0L
        var dirty = false
        val warn = Runnable {
            if (stream === reader && previous?.blackFrame == true) blank()
        }
        val deliver = Runnable {
            val image = held ?: return@Runnable
            held = null
            dirty = false
            if (stream !== reader) { image.close(); return@Runnable }
            try {
                settled(image.use { it.copyPixels() })
            } catch (_: Exception) { onStop() }
        }
        val checkFrame = Runnable {
            if (stream !== reader) return@Runnable
            val image = held ?: return@Runnable
            try {
                last = SystemClock.uptimeMillis()
                val grid = image.sample(area)
                val dy = previous?.displacement(grid)
                if (grid.blackFrame) {
                    if (previous?.blackFrame != true) {
                        previous = grid
                        moved(null)
                        main.removeCallbacks(deliver)
                        main.postDelayed(warn, 1200)
                    }
                    dirty = false
                    held = null
                    image.close()
                    return@Runnable
                }
                main.removeCallbacks(warn)
                if (dy != 0) {
                    previous = grid
                    moved(dy)
                    dirty = true
                    main.removeCallbacks(deliver)
                    main.postDelayed(deliver, 180)
                }
                if (!dirty) {
                    held = null
                    image.close()
                }
            } catch (_: Exception) { onStop() }
        }
        cancelStream = {
            main.removeCallbacks(warn)
            main.removeCallbacks(checkFrame)
            main.removeCallbacks(deliver)
        }
        reader.setOnImageAvailableListener({ source ->
            if (source !== stream) return@setOnImageAvailableListener
            try {
                val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
                held?.close()
                held = image
                // Check at most every 46 ms, including the last frame of a flick.
                main.removeCallbacks(checkFrame)
                main.postAtTime(checkFrame, last + 46L)
            } catch (_: Exception) { onStop() }
        }, main)
        output.setSurface(reader.surface)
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

    // Film frames never settle. Read only the chosen strip at most three times a second.
    fun watchSubtitles(area: ReadingArea, ready: () -> Boolean, read: (Bitmap) -> Unit) {
        pause()
        val output = checkNotNull(display)
        output.resize(width, height, density)
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        stream = reader
        var next = 0L
        reader.setOnImageAvailableListener({ source ->
            if (source !== stream) return@setOnImageAvailableListener
            try {
                source.acquireLatestImage()?.use { image ->
                    val now = SystemClock.uptimeMillis()
                    if (now >= next && ready()) {
                        next = now + 335
                        read(image.copyPixels(area.pixels(image.width, image.height)))
                    }
                }
            } catch (_: Exception) { onStop() }
        }, main)
        output.setSurface(reader.surface)
    }

    private fun Image.copyPixels(box: Region = Region(0, 0, width, height)): Bitmap {
        val plane = planes.first()
        check(plane.pixelStride == 4)
        val buffer = plane.buffer
        val bitmap = Bitmap.createBitmap(box.width, box.height, Bitmap.Config.ARGB_8888)
        if (box.width == width && box.height == height && plane.rowStride == width * 4) {
            bitmap.copyPixelsFromBuffer(buffer)
        } else {
            // The last row may have no padding. Only copy the visible pixels.
            val packed = java.nio.ByteBuffer.allocate(box.width * box.height * 4)
            for (row in box.top until box.bottom) {
                val start = row * plane.rowStride + box.left * 4
                buffer.position(start)
                buffer.limit(start + box.width * 4)
                packed.put(buffer)
                buffer.limit(buffer.capacity())
            }
            packed.rewind()
            bitmap.copyPixelsFromBuffer(packed)
        }
        return bitmap
    }

    override fun close() {
        closed = true
        pause()
        projection.unregisterCallback(callback)
        display?.release()
        display = null
        projection.stop()
    }
}
