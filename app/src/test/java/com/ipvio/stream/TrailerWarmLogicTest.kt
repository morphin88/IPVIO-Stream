package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-636: the browser engine for trailers starts at a quiet moment, not while the viewer moves through Home. */
class TrailerWarmLogicTest {
    private fun may(now: Long = 20_000, home: Long = 10_000, key: Long = 0, front: Boolean = true, playing: Boolean = false) =
        TrailerWarmLogic.mayRun(now, home, key, front, playing)

    @Test
    fun waitsForHomeAndAShortWhileAfterIt() {
        assertFalse(may(home = 0))
        assertFalse(may(now = 10_000 + TrailerWarmLogic.AFTER_HOME_MS - 1))
        assertTrue(may(now = 10_000 + TrailerWarmLogic.AFTER_HOME_MS))
    }

    @Test
    fun waitsUntilNoKeyIsPressed() {
        assertFalse(may(key = 20_000 - TrailerWarmLogic.QUIET_MS + 1))
        assertTrue(may(key = 20_000 - TrailerWarmLogic.QUIET_MS))
    }

    @Test
    fun neverDuringPlaybackOrInTheBackground() {
        assertFalse(may(playing = true))
        assertFalse(may(front = false))
    }

    @Test
    fun onlyWhenATrailerCanStartByItself() {
        assertTrue(TrailerWarmLogic.wanted(home = true, detail = false, source = true, weak = false))
        assertTrue(TrailerWarmLogic.wanted(home = false, detail = true, source = true, weak = false))
        assertFalse(TrailerWarmLogic.wanted(home = false, detail = false, source = true, weak = false))
        assertFalse(TrailerWarmLogic.wanted(home = true, detail = true, source = false, weak = false))
        assertFalse(TrailerWarmLogic.wanted(home = true, detail = true, source = true, weak = true))
    }

    @Test
    fun theDiagnosticsLineHoldsOnlyNumbers() {
        assertEquals("Trailer: web player prepared, 300 ms in the background, 40 ms on the main thread", TrailerWarmLogic.line(300, 40))
    }
}
