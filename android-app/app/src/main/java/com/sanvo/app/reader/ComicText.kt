package com.sanvo.app.reader

internal data class ComicBlock(val text: String, val top: Int, val left: Int)
// Only show an extra source line when the original isn't already English.
internal data class Dialogue(val original: String?, val english: String, val indonesian: String)

internal suspend fun studyDialogue(
    source: String,
    toEnglish: (suspend (String) -> String)?,
    toIndonesian: suspend (String) -> String
): Dialogue {
    val english = toEnglish?.invoke(source) ?: source
    return Dialogue(source.takeIf { toEnglish != null }, english, toIndonesian(english))
}

internal const val MAX_BLOCKS = 20

// Join OCR line breaks inside a speech bubble. Retain spacing for Latin and Hangul words.
internal fun dialogueBlocks(blocks: List<ComicBlock>, language: String): List<String> {
    val join = if (language == "ja" || language == "zh") "" else " "
    return blocks.sortedWith(compareBy<ComicBlock> { it.top }.thenBy {
        if (language == "ja") -it.left else it.left
    }).mapNotNull { block ->
        val rows = block.text.lineSequence().map(String::trim).filter(String::isNotEmpty)
        val text = buildString {
            for (row in rows) {
                if (isNotEmpty()) {
                    if (language in listOf("en", "id") && length >= 2 &&
                        last() in "-\u00ad" && get(length - 2).isLetter() && row.first().isLetter()) {
                        deleteCharAt(lastIndex)
                    } else append(join)
                }
                append(row)
            }
        }
        text.takeIf { value -> value.any { ch ->
            when (language) {
                "ko" -> ch in '\uAC00'..'\uD7A3' || ch in '\u3130'..'\u318F'
                "ja" -> ch in '\u3040'..'\u30FF' || ch in '\u3400'..'\u9FFF'
                "zh" -> ch in '\u3400'..'\u9FFF'
                "en", "id" -> ch in 'a'..'z' || ch in 'A'..'Z'
                else -> false
            }
        } }
    }
}
