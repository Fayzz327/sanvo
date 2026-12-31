package com.sanvo.app.reader

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ReadingGeometryTest {
    private val view = Region(0, 0, 400, 800)
    private val anchor = Region(100, 150, 230, 180)

    @Test fun wideBalloonHasSpaceBetweenLastLetterAndOutline() {
        val bottom = findBalloonBottom(anchor, 720, 1600) { _, y ->
            if (y in 250..253) 40 else 255
        }
        assertTrue(bottom > 250)
        val caption = below(anchor, bottom, 190, 56, view, listOf(anchor), 6)!!
        assertTrue(caption.top > 253)
        assertEquals(anchor.bottom, findBalloonBottom(anchor, 720, 1600) { _, _ -> 255 })
    }

    @Test fun centeredBelowBubbleBorder() {
        val box = below(anchor, 215, 160, 50, view, listOf(anchor), 6)!!
        assertEquals(anchor.center, box.center)
        assertEquals(221, box.top)
        assertFalse(box.touches(anchor))
    }

    @Test fun skipsCrowdedAndClippedCaptions() {
        assertNull(below(anchor, 181, 160, 50, view, listOf(Region(1, 200, 399, 285)), 6))
        assertNull(below(anchor.move(590), 780, 160, 50, view, emptyList(), 6))
        assertNull(below(anchor, 190, 401, 20, view, emptyList(), 6))
    }

    @Test fun nearbyLabelsAndForeignTextAreProtected() {
        val obstacles = listOf(Region(70, 182, 102, 250), Region(310, 182, 380, 276))
        val box = below(anchor, 181, 160, 50, view, obstacles, 6)!!
        assertTrue(obstacles.none { box.touches(it) })
        assertTrue(box.left > anchor.center - 80)
    }

    @Test fun splitLinesJoinButSideBySideSpeechStaysSeparate() {
        val lines = listOf(Bubble("Wait", Region(10, 10, 80, 30)),
            Bubble("Really?", Region(165, 9, 245, 30)), Bubble("for me!", Region(5, 33, 85, 53)))
        val result = bubbles(lines, "en")
        assertEquals(listOf("Really?", "Wait for me!"), result.map { it.text })
        assertEquals(Region(5, 10, 85, 53), result.last().bounds)
    }

    @Test fun blackFramesClearLabelsAndResumeOnDarkPagesWithText() {
        val blocked = ScrollGrid(IntArray(4200) { -1 }, 42, 2)
        val night = ScrollGrid(IntArray(4200) { if (it in 1400..1480) 245 else -1 }, 42, 2)
        assertTrue(blocked.blackFrame)
        assertFalse(night.blackFrame)
        assertNull(night.displacement(blocked))
        assertEquals(0, blocked.displacement(blocked))
        assertNull(blocked.displacement(night))
    }

    @Test fun followsVerticalScrollInBothDirections() {
        val columns = 42
        val rng = Random(12)
        val comic = IntArray(300 * columns) { rng.nextInt(4, 256) }
        fun frame(top: Int) = ScrollGrid(comic.copyOfRange(top * columns, (top + 180) * columns), columns, 3)
        assertEquals(-48, frame(10).displacement(frame(26)))
        assertEquals(48, frame(26).displacement(frame(10)))
        assertEquals(0, frame(10).displacement(frame(10)))
        assertNull(frame(10).displacement(frame(110)))
        assertNull(frame(10).displacement(ScrollGrid(IntArray(180 * columns) { -1 }, columns, 3)))
    }

    @Test fun smallNudgesKeepTheReferenceUntilMotionIsMeasurable() {
        val cols = 42
        val source = IntArray(cols * 180) { if ((it / cols) % 21 == 8) 75 else 220 }
        val halfStep = source.mapIndexed { index, value ->
            if (index / cols % 21 == 8) value + 32 else value
        }.toIntArray()
        val initial = ScrollGrid(source, cols, 2)
        assertEquals(0, initial.displacement(ScrollGrid(halfStep, cols, 2)))
        val moved = IntArray(source.size) { i -> if (i >= cols) source[i - cols] else 220 }
        assertEquals(2, initial.displacement(ScrollGrid(moved, cols, 2)))
    }

    @Test fun noOverlapAcrossManyNarrowScreens() {
        val rng = Random(681)
        var placed = 0
        repeat(300) {
            val w = rng.nextInt(150, 600)
            val viewport = Region(0, 0, w, 700)
            val obstacles = List(6) {
                val x = rng.nextInt(0, w - 65)
                val y = rng.nextInt(0, 670)
                Region(x, y, x + 65, y + 30)
            }
            val source = obstacles.first()
            val box = below(source, source.bottom, 140, 58, viewport, obstacles, 5) ?: return@repeat
            assertTrue(box.left >= 0 && box.right <= w && box.top > source.bottom && box.bottom <= 700)
            assertTrue(obstacles.none { item -> item.touches(box) })
            placed++
        }
        assertTrue(placed > 50)
    }
}
