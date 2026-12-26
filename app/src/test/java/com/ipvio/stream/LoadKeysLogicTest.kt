package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-391: loading sign of four keys. */
class LoadKeysLogicTest {
    private fun lit(step: Int, moving: Boolean, f: Float?) = (0 until LoadKeysLogic.KEYS).count { LoadKeysLogic.lit(it, step, moving, f) }

    @Test fun oneKeyAtATimeWhileItRuns() {
        for (s in 0..9) { assertEquals(1, lit(s, true, null)); assertTrue(LoadKeysLogic.lit(s % 4, s, true, 0.9f)) }
    }

    @Test fun standsStillWithoutMotionAndMovesSlowlyWithLittleMemory() {
        assertNull(LoadKeysLogic.stepMs(LoopAnimLogic.Mode.OFF))
        assertTrue(LoadKeysLogic.stepMs(LoopAnimLogic.Mode.STEPPED)!! > LoadKeysLogic.stepMs(LoopAnimLogic.Mode.SMOOTH)!!)
        assertTrue("at most 4 frames per second", LoadKeysLogic.STEP_MS >= 250)
    }

    @Test fun fillsUpWhenItStandsStillAndTheSizeIsKnown() {
        assertEquals(listOf(1, 1, 1, 2, 3, 4), listOf(null, 0f, 0.3f, 0.5f, 0.75f, 1f).map { lit(0, false, it) })
    }

    @Test fun percentIsHiddenWithoutASizeAndNeverReadsHundredTooEarly() {
        assertNull(LoadKeysLogic.percent(null, false))
        assertEquals("42 %", LoadKeysLogic.percent(0.42f, false))
        assertEquals("99 %", LoadKeysLogic.percent(1f, false))
        assertEquals("100 %", LoadKeysLogic.percent(1f, true))
    }
}
