package com.sanvo.app.reader

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// All coordinates are physical pixels in one capture (or one overlay) at a time.
internal data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
    val center get() = (left + right) / 2
    fun move(dy: Int) = copy(top = top + dy, bottom = bottom + dy)
    fun pad(d: Int) = Region(left - d, top - d, right + d, bottom + d)
    fun touches(b: Region) =
        left < b.right && b.left < right && top < b.bottom && b.top < bottom
    fun union(b: Region) = Region(min(left, b.left), min(top, b.top), max(right, b.right), max(bottom, b.bottom))
}

internal data class Bubble(val text: String, val bounds: Region, val tail: Int = bounds.bottom)

// A large ML Kit block can include speech from two panels. Group only adjacent, aligned lines.
internal fun bubbles(
    lines: List<Bubble>, code: String, focus: Boolean = true,
    divider: (Region, Region) -> Boolean = { _, _ -> false }
): List<Bubble> {
    data class Group(var whole: Bubble, var last: Region)
    val groups = mutableListOf<Group>()
    val links = if (focus) lines.filter { url.containsMatchIn(it.text) } else emptyList()
    val sorted = lines.sortedWith(compareBy<Bubble> { it.bounds.top }
        .thenBy { if (code == "ja") -it.bounds.left else it.bounds.left })
    for (line in sorted) {
        val b = line.bounds
        if (focus && readerNoise(line.text)) continue
        if (links.any {
            val ad = it.bounds
            ad.top - b.bottom in 0..ad.height * 2 && b.height <= ad.height * 3 / 2 &&
                b.left < ad.right && b.right > ad.left
        }) continue
        val candidate = groups.filter {
            val a = it.last
            val overlap = min(a.right, b.right) - max(a.left, b.left)
            val gap = b.top - a.bottom
            val height = max(a.height, b.height)
            val width = max(a.width, b.width)
            val continuation = gap <= height * 4 / 5 && it.whole.text.trimEnd().endsWith('-')
            val aligned = continuation ||
                abs(it.whole.bounds.center - b.center) <= max(height / 2, it.whole.bounds.width / 5) ||
                abs(a.center - b.center) <= max(height, width / 3) ||
                abs(a.left - b.left) <= height / 2 || abs(a.right - b.right) <= height / 2
            val tight = abs(a.center - b.center) <= max(height / 2, width / 5)
            val maxGap = if (tight && height < 2 * min(a.height, b.height))
                height * 3 / 2 else height * 4 / 5
            gap in -height / 3..maxGap && height <= min(a.height, b.height) * 2 &&
                overlap * (if (continuation) 3 else 2) >= min(a.width, b.width) && aligned && !divider(a, b)
        }.minByOrNull {
            abs(it.last.center - b.center) + 2 * abs(b.top - it.last.bottom)
        }
        if (candidate == null) groups.add(Group(line, b)) else {
            val above = candidate.whole
            candidate.whole = Bubble(above.text + "\n" + line.text, above.bounds.union(b))
            candidate.last = b
        }
    }
    return groups.mapNotNull { (item, _) ->
        val source = ComicBlock(item.text, item.bounds.top, item.bounds.left)
        val text = dialogueBlocks(listOf(source), code).firstOrNull() ?: return@mapNotNull null
        if (focus && (code == "en" || code == "id") && unlikelySpeech(text)) null else item.copy(text = text)
    }
}

private val url = Regex("""(?i)(https?\s*[:;/]|www\.|\.(com|net|org|id)/|t\.me/)""")
private val junk = Regex(
    """(?i)(https?[:/]|www\.|\.com\b|\.net\b|\.org\b|t\.me/|@\w{3,}|^chapter\s*\d|^episode\s*\d|^page\s*\d|^scanlated by\b|^translated by\b)"""
)

private fun readerNoise(text: String): Boolean {
    val value = text.trim()
    return url.containsMatchIn(value) || junk.containsMatchIn(value) ||
        value.lowercase() in setOf("subscribe", "comments", "next chapter", "previous chapter",
            "report abuse", "download app", "add to favorites", "next episode", "share chapter")
}

private fun unlikelySpeech(text: String): Boolean {
    val letters = text.filter(Char::isLetter)
    if (letters.length >= 6 && letters.lowercase().toSet().size <= 2) return true
    if (letters.length == 1 && letters.lowercase() !in setOf("i", "a")) return true
    if (letters.length * 3 < text.count { !it.isWhitespace() } && letters.length < 3) return true
    return letters.uppercase() in setOf("BAM", "BANG", "BOOM", "CRASH", "THUD", "WHOOSH", "WHAM", "KABOOM")
}

// The user selects the subtitle strip. Keep up to three aligned lines and skip player controls.
internal fun subtitleText(lines: List<Bubble>, width: Int): String {
    val candidates = lines.filter {
        !readerNoise(it.text) && it.text.any(Char::isLetter) &&
            abs(it.bounds.center - width / 2) <= width * .36f
    }
    val largest = candidates.maxOfOrNull { it.bounds.height } ?: return ""
    return candidates.filter { it.bounds.height >= largest * .55f }.sortedBy { it.bounds.top }
        .takeLast(3).joinToString(" ") { it.text.trim() }
}

internal fun findBalloonBottom(r: Region, width: Int, height: Int, luma: (Int, Int) -> Int): Int {
    if (r.width < 8 || r.bottom !in 0 until height) return r.bottom
    val start = r.bottom + max(1, width / 300)
    val limit = min(height - 1, r.bottom + min(width / 5, max(width / 8, r.height * 3)))
    if (start >= limit) return r.bottom
    val boundaries = mutableListOf<Int>()
    for (i in -3..3) {
        val x = (r.center + i * r.width / 16).coerceIn(0, width - 1)
        if (luma(x, start) < 190) continue
        for (y in start + 1..limit) {
            if (luma(x, y) < 165) {
                boundaries.add(y)
                break
            }
        }
    }
    if (boundaries.size < 4) return r.bottom
    boundaries.sort()
    return boundaries[boundaries.size / 2] + max(1, width / 160)
}

/** Prefer a centered caption. Never cover a detected line to force a fit. */
internal fun below(
    anchor: Region, tail: Int, width: Int, height: Int,
    viewport: Region, obstacles: List<Region>, spacing: Int
): Region? {
    if (width > viewport.width || height > viewport.height || !anchor.touches(viewport)) return null
    val top = max(anchor.bottom, tail) + spacing
    val ideal = anchor.center - width / 2
    val step = max(1, spacing)
    for (down in 0..3) {
        val y = top + down * step
        if (y + height > viewport.bottom) return null
        for (n in 0..(width / (2 * step))) {
            val dx = ((n + 1) / 2) * step * (if (n % 2 == 1) -1 else 1)
            val x = (ideal + dx).coerceIn(viewport.left, viewport.right - width)
            val box = Region(x, y, x + width, y + height)
            if (y >= viewport.top && obstacles.none { box.touches(it) }) return box
        }
    }
    return null
}

// A row contains luminance samples at fixed x positions. The top and bottom
// system bars are excluded by the caller. Null means an unrelated frame.
internal class ScrollGrid(val cells: IntArray, val columns: Int, val stride: Int) {
    // A protected window and a genuinely dark panel can look identical.
    // Only skip OCR on a near-solid black frame, not ordinary dark artwork.
    val blackFrame = cells.isNotEmpty() && cells.count { it < 0 } * 1000 >= cells.size * 999

    fun displacement(next: ScrollGrid): Int? {
        if (next.cells.size != cells.size || next.columns != columns || next.stride != stride) return null
        val rows = cells.size / columns
        if (rows < 18) return null
        // A blank protected page must clear previous text, even when every sample is masked.
        if (next.blackFrame != blackFrame) return null
        if (blackFrame) return 0
        val limit = rows / 3
        var changes = 0
        for (i in cells.indices) {
            if (cells[i] >= 0 && next.cells[i] >= 0 && abs(cells[i] - next.cells[i]) > 24) changes++
        }
        if (changes * 250 < cells.size) return 0
        // Compare only textured points. Blank gutters should not outweigh the dialogue.
        val points = IntArray(cells.size)
        var textured = 0
        for (i in columns until cells.size - columns) {
            if (cells[i] < 0 || cells[i - columns] < 0 || cells[i + columns] < 0) continue
            if (abs(cells[i] - cells[i - columns]) + abs(cells[i] - cells[i + columns]) < 22) continue
            points[textured++] = i
        }
        // Distribute samples over the page. The first rows can leave the viewport together.
        val count = min(700, textured)
        if (count < 8) return null
        for (i in 0 until count) points[i] = points[i * textured / count]
        var best = Int.MAX_VALUE
        var offset = 0
        var stationary = Int.MAX_VALUE
        for (dy in -limit..limit) {
            var total = 0
            var valid = 0
            val delta = dy * columns
            for (index in 0 until count) {
                val i = points[index]
                val j = i + delta
                if (j !in cells.indices || next.cells[j] < 0) continue
                total += min(72, abs(cells[i] - next.cells[j]))
                valid++
            }
            if (valid * 2 < count) continue
            val score = total * 100 / valid + abs(dy)
            if (dy == 0) stationary = score
            if (score < best) {
                best = score
                offset = dy
            }
        }
        // A sub-stride nudge falls between two samples. Keep the previous reference
        // so that successive small movements accumulate instead of erasing captions.
        if (abs(offset) <= 1 && stationary < 3000 && changes < cells.size / 10 &&
            (offset == 0 || best > stationary * 0.82)) return 0
        if (best > 3000 || offset == 0 || best > stationary * 0.87) return null
        return offset * stride
    }
}
