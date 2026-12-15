package com.sanvo.app.reader

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.coroutines.runBlocking

class ComicTextTest {
    private fun block(text: String, top: Int = 0, left: Int = 0) = ComicBlock(text, top, left)

    @Test fun koreanKeepsSpacesAndSkipsReaderControls() {
        val ocr = listOf(block("  안녕\n  친구! "), block("12:30"), block("Share"), block("?!"))
        assertEquals(listOf("안녕 친구!"), dialogueBlocks(ocr, "ko"))
    }

    @Test fun japaneseKeepsKanjiAndReadsTiedBubblesFromRight() {
        val ocr = listOf(block("明日", 40), block("学校", 10, 30), block("行こ\nう！", 10, 180))
        assertEquals(listOf("行こう！", "学校", "明日"), dialogueBlocks(ocr, "ja"))
    }

    @Test fun chineseJoinsBrokenGlyphLines() {
        assertEquals(listOf("你好世界"), dialogueBlocks(listOf(block("你好\n 世界"), block("...")), "zh"))
    }

    @Test fun englishRetainsSeparateRepeatedSpeech() {
        val ocr = listOf(block("Hi!", 20), block("I\n see.", 10), block("Hi!", 30))
        assertEquals(listOf("I see.", "Hi!", "Hi!"), dialogueBlocks(ocr, "en"))
    }

    @Test fun emptyOrMismatchedScreenIsNotTranslated() {
        assertEquals(emptyList<String>(), dialogueBlocks(listOf(block("123!"), block("한글")), "en"))
        assertEquals(emptyList<String>(), dialogueBlocks(emptyList(), "ja"))
    }

    @Test fun englishSourceStaysVerbatimWithoutDuplicateLine() = runBlocking {
        val result = studyDialogue("Don't go!", null) { text ->
            assertEquals("Don't go!", text)
            "Jangan pergi!"
        }
        assertEquals(Dialogue(null, "Don't go!", "Jangan pergi!"), result)
    }

    @Test fun meaningComesFromTheExactEnglishLineTheReaderSees() = runBlocking {
        for (source in listOf("기다려 줘!", "待って！", "等等我！")) {
            val result = studyDialogue(source, { text ->
                assertEquals(source, text)
                "Wait for me!"
            }) { english ->
                assertEquals("Wait for me!", english)
                "Tunggu aku!"
            }
            assertEquals(Dialogue(source, "Wait for me!", "Tunggu aku!"), result)
        }
    }
}
