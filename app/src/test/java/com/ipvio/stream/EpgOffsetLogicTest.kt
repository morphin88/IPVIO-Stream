package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** T-728 (#555): own time offset of the guide per channel. */
class EpgOffsetLogicTest {
    private val shows = listOf(EpgEntry("A", "", 0, 3600), EpgEntry("B", "", 3600, 7200))

    @Test fun showsMoveByTheOffset() {
        assertEquals(listOf(900L to 4500L, 4500L to 8100L), EpgOffsetLogic.shift(shows, 15).map { it.start to it.end })
        assertEquals(-300L, EpgOffsetLogic.shift(shows, -5)[0].start)
        assertSame(shows, EpgOffsetLogic.shift(shows, 0))
    }

    @Test fun thePreviewIsWhatTheMovedGuideShows() {
        for (min in EpgOffsetLogic.STEPS) {
            val now = 3700L
            assertEquals("$min", EpgOffsetLogic.shift(shows, min).firstOrNull { now >= it.start && now < it.end }?.title, EpgOffsetLogic.runningAt(shows, min, now)?.title)
        }
        assertNull(EpgOffsetLogic.runningAt(shows, 0, 7200))
    }

    @Test fun storedAndReadBack_brokenValuesAreDropped() {
        val m = EpgOffsetLogic.with(EpgOffsetLogic.with(emptyMap(), listOf("a", "b"), -15), listOf("c"), 500)
        assertEquals(mapOf("a" to -15, "b" to -15, "c" to 180), EpgOffsetLogic.decode(EpgOffsetLogic.encode(m)))
        assertEquals(mapOf("b" to -15, "c" to 180), EpgOffsetLogic.with(m, listOf("a"), 0))
        assertEquals(mapOf("x" to 5), EpgOffsetLogic.decode("x\t5\ny\tabc\nz\t9999\nw\t0"))
        assertEquals(emptyMap<String, Int>(), EpgOffsetLogic.decode(null))
    }

    @Test fun stepsAreInOrderAndHoldZeroOnce() {
        assertEquals(EpgOffsetLogic.STEPS.distinct().sorted(), EpgOffsetLogic.STEPS)
        assertEquals(1, EpgOffsetLogic.STEPS.count { it == 0 })
        assertEquals("+5 min", EpgOffsetLogic.label(5)); assertEquals("-5 min", EpgOffsetLogic.label(-5))
    }
}
