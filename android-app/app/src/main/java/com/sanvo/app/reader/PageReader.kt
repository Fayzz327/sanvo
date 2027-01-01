package com.sanvo.app.reader

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import kotlinx.coroutines.tasks.await

internal data class Page(val width: Int, val height: Int, val lines: List<Region>, val bubbles: List<Bubble>)

// Use the central part of the balloon. Its sides often curve up before its base.
private fun Bitmap.bottomEdge(r: Region) = findBalloonBottom(r, width, height) { x, y ->
    val pixel = getPixel(x, y)
    (Color.red(pixel) + 2 * Color.green(pixel) + Color.blue(pixel)) / 4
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
