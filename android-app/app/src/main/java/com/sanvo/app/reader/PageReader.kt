package com.sanvo.app.reader

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.math.min

internal data class Page(val width: Int, val height: Int, val lines: List<Region>, val bubbles: List<Bubble>)

// Look for a dark outline across a light bubble, just below the last text line.
// Fall back to the OCR boundary for borderless balloons and drawn lettering.
private fun Bitmap.bottomEdge(r: Region): Int {
    val limit = min(height - 1, r.bottom + min(width / 10, max(width / 40, r.height)))
    val start = r.bottom + max(1, width / 300)
    if (start >= limit || r.width < 8) return r.bottom
    fun bright(y: Int): Int {
        var count = 0
        for (i in 1..7) {
            val point = (r.left + i * r.width / 8).coerceIn(0, width - 1)
            if (Color.green(getPixel(point, y)) > 185) count++
        }
        return count
    }
    if (bright(start) < 5) return r.bottom
    for (row in start + 1..limit) if (bright(row) <= 3) return row
    return r.bottom
}

// Ownership of bitmap transfers here, including when a newer page cancels the coroutine.
internal suspend fun readPage(bitmap: Bitmap, ocr: TextRecognizer, code: String): Page {
    val task = try {
        ocr.process(InputImage.fromBitmap(bitmap, 0))
    } catch (error: Exception) {
        bitmap.recycle()
        throw error
    }
    try {
        val w = bitmap.width
        val h = bitmap.height
        val lines = task.await().textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val r = line.boundingBox ?: return@mapNotNull null
            if (r.width() <= 0 || r.height() <= 0) return@mapNotNull null
            Bubble(line.text, Region(r.left, r.top, r.right, r.bottom))
        }
        val visible = lines.filter { it.bounds.top >= h / 35 && it.bounds.bottom < h - h / 35 }
        val candidates = bubbles(visible, code).take(MAX_BLOCKS).map {
            it.copy(tail = bitmap.bottomEdge(it.bounds))
        }
        return Page(w, h, lines.map { it.bounds }, candidates)
    } finally {
        task.addOnCompleteListener { bitmap.recycle() }
    }
}
