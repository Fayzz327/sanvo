package com.sanvo.app.reader

import kotlin.math.roundToInt

/** Fractions of the shared app, not of the phone. Never persist screen contents. */
internal data class ReadingArea(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun pixels(w: Int, h: Int): Region {
        val x = (left * w).roundToInt().coerceIn(0, w - 1)
        val y = (top * h).roundToInt().coerceIn(0, h - 1)
        return Region(x, y, (right * w).roundToInt().coerceIn(x + 1, w),
            (bottom * h).roundToInt().coerceIn(y + 1, h))
    }

    companion object {
        val full = ReadingArea(0f, 0f, 1f, 1f)
        val subtitles = ReadingArea(.06f, .63f, .94f, .94f)
        fun from(box: Region, app: Region) = ReadingArea(
            (box.left - app.left).toFloat() / app.width, (box.top - app.top).toFloat() / app.height,
            (box.right - app.left).toFloat() / app.width, (box.bottom - app.top).toFloat() / app.height
        )
    }
}

internal fun sharedFrame(sw: Int, sh: Int, w: Int, h: Int): Region {
    val scale = minOf(sw.toFloat() / w, sh.toFloat() / h)
    val width = (w * scale).roundToInt().coerceAtLeast(1)
    val height = (h * scale).roundToInt().coerceAtLeast(1)
    val left = (sw - width) / 2
    val top = (sh - height) / 2
    return Region(left, top, left + width, top + height)
}

internal fun Region.translate(dx: Int, dy: Int) = Region(left + dx, top + dy, right + dx, bottom + dy)

internal fun Region.adjust(frame: Region, edgeX: Int, edgeY: Int, dx: Int, dy: Int, minSize: Int): Region {
    if (edgeX == 0 && edgeY == 0) return translate(dx.coerceIn(frame.left - left, frame.right - right),
        dy.coerceIn(frame.top - top, frame.bottom - bottom))
    val w = minOf(width, minSize)
    val h = minOf(height, minSize)
    return Region(
        if (edgeX < 0) (left + dx).coerceIn(frame.left, right - w) else left,
        if (edgeY < 0) (top + dy).coerceIn(frame.top, bottom - h) else top,
        if (edgeX > 0) (right + dx).coerceIn(left + w, frame.right) else right,
        if (edgeY > 0) (bottom + dy).coerceIn(top + h, frame.bottom) else bottom
    )
}
