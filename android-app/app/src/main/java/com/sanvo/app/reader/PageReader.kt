package com.sanvo.app.reader

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

internal data class Page(val width: Int, val height: Int, val lines: List<Region>, val bubbles: List<Bubble>)

private fun Bitmap.grey(x: Int, y: Int): Int {
    val c = getPixel(x, y)
    return (Color.red(c) + 2 * Color.green(c) + Color.blue(c)) / 4
}

// A line of dark pixels across the gutter often separates two nearby speech balloons.
private fun Bitmap.divider(above: Region, below: Region): Boolean {
    val left = maxOf(above.left, below.left)
    val right = minOf(above.right, below.right)
    if (right - left < 8 || below.top - above.bottom < 4) return false
    for (y in above.bottom + 1 until below.top - 1) {
        if ((1..9).count { grey(left + (right - left) * it / 10, y) < 145 } >= 8) return true
    }
    return false
}

// The owner must keep the input alive until ML Kit finishes, even after cancellation.
internal suspend fun readPage(
    bitmap: Bitmap, ocr: TextRecognizer, code: String,
    area: ReadingArea = ReadingArea.full, focus: Boolean = true, video: Boolean = false
): Page {
    val w = bitmap.width
    val h = bitmap.height
    val rect = area.pixels(w, h)
    val clipped = Bitmap.createBitmap(bitmap, rect.left, rect.top, rect.width, rect.height)
    if (clipped !== bitmap) bitmap.recycle()
    // Small manga lettering is often just 8–12 pixels high on a phone.
    val scale = minOf(2f, 1480f / rect.width, 2560f / rect.height)
    val input = if (scale < 1.15f || video) clipped else Bitmap.createScaledBitmap(
        clipped, (rect.width * scale).roundToInt(), (rect.height * scale).roundToInt(), true
    )
    if (input !== clipped) clipped.recycle()
    val task = try {
        ocr.process(InputImage.fromBitmap(input, 0))
    } catch (error: Exception) {
        input.recycle()
        throw error
    }
    try {
        val rows = task.await().textBlocks.flatMap { it.lines }
        val obstacles = mutableListOf<Region>()
        val lines = mutableListOf<Bubble>()
        for (row in rows) {
            val box = row.boundingBox ?: continue
            if (!box.intersect(0, 0, input.width, input.height)) continue
            val region = Region(box.left, box.top, box.right, box.bottom)
            if (region.width <= 0 || region.height <= 0) continue
            obstacles.add(region)
            if (area == ReadingArea.full && !video &&
                (region.top < input.height / 35 || region.bottom > input.height - input.height / 35)) continue
            if (focus && (code == "id" || code == "en") &&
                (kotlin.math.abs(row.angle) > 32f || region.height > region.width * 3)) continue
            // ML Kit sometimes puts text from neighbouring panels on a single line.
            val words = row.elements
            val breaks = (1 until words.size).filter { i ->
                val end = words[i - 1].boundingBox ?: return@filter false
                val start = words[i].boundingBox ?: return@filter false
                start.left - end.right > maxOf(end.height(), start.height()) * 1.55f
            }
            if (breaks.isEmpty() || video) {
                lines.add(Bubble(row.text, region))
            } else {
                var start = 0
                for (end in breaks + words.size) {
                    val part = words.subList(start, end)
                    val bounds = part.mapNotNull { it.boundingBox }.map {
                        Region(it.left, it.top, it.right, it.bottom)
                    }.reduceOrNull(Region::union)
                    if (bounds != null) lines.add(Bubble(part.joinToString(" ") { it.text }, bounds))
                    start = end
                }
            }
        }
        fun x(n: Int) = rect.left + (n * rect.width.toFloat() / input.width).roundToInt()
        fun y(n: Int) = rect.top + (n * rect.height.toFloat() / input.height).roundToInt()
        fun original(r: Region) = Region(x(r.left), y(r.top), x(r.right), y(r.bottom))
        val groups = if (video) lines else bubbles(lines, code, focus, input::divider)
        val output = groups.map { item ->
            val tail = if (video) item.bounds.bottom else findBalloonBottom(
                item.bounds, input.width, input.height, input::grey
            )
            Bubble(item.text, original(item.bounds), y(tail))
        }
        return Page(w, h, obstacles.map(::original), output)
    } finally {
        task.addOnCompleteListener { input.recycle() }
    }
}
