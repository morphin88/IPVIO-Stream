package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-672 (#585), TESTING T570: back buffer per memory tier, none for live, extra picture silent without audio focus. */
class PlayerFocusBufferLogicTest {
    private val back = 15_000_000L

    @Test fun backBuffer_offOnLowRam_biggerWithMoreMemory() {
        assertEquals(0, PlayerFocusBufferLogic.backBufferMs(0))
        assertEquals(15_000, PlayerFocusBufferLogic.backBufferMs(1))
        assertEquals(30_000, PlayerFocusBufferLogic.backBufferMs(2))
    }

    @Test fun heldBack_onlyOnDemand_andNotMoreThanPlayed() {
        assertEquals(0L, PlayerFocusBufferLogic.heldBackUs(false, back, 60_000_000L))
        assertEquals(back, PlayerFocusBufferLogic.heldBackUs(true, back, 60_000_000L))
        assertEquals(4_000_000L, PlayerFocusBufferLogic.heldBackUs(true, back, 4_000_000L))
        assertEquals(0L, PlayerFocusBufferLogic.heldBackUs(true, back, -1L))
    }

    @Test fun discard_liveDropsPlayedVideoAsWithoutBackBuffer() {
        val position = 60_000_000L
        // the player passes position - back buffer
        assertEquals(position, PlayerFocusBufferLogic.discardUpToUs(false, position - back, back))
        assertEquals(position - back, PlayerFocusBufferLogic.discardUpToUs(true, position - back, back))
    }

    @Test fun secondStream_silentWhileFocusIsAway() {
        assertTrue(PlayerFocusBufferLogic.secondStreamAudible(true, focusPaused = false, focusTaken = false))
        assertFalse(PlayerFocusBufferLogic.secondStreamAudible(true, focusPaused = true, focusTaken = false))
        assertFalse(PlayerFocusBufferLogic.secondStreamAudible(true, focusPaused = false, focusTaken = true))
        assertFalse(PlayerFocusBufferLogic.secondStreamAudible(false, focusPaused = false, focusTaken = false))
    }
}
