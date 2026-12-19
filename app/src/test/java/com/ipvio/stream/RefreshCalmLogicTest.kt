package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshCalmLogicTest {
    private val home = 100_000L

    @Test fun onlyTheLoadAtAStartWithAStoredListIsSilent() {
        assertTrue(RefreshCalmLogic.isSilent(usedCache = true, startup = true))
        assertFalse(RefreshCalmLogic.isSilent(usedCache = false, startup = true))   // nothing on screen: load at once
        assertFalse(RefreshCalmLogic.isSilent(usedCache = true, startup = false))   // reload, add, switch: full speed
    }

    @Test fun waitsForHomeAndSixtySeconds() {
        assertFalse(RefreshCalmLogic.mayStart(home + 59_000, home, 0L, 59_000, false))
        assertTrue(RefreshCalmLogic.mayStart(home + 60_000, home, 0L, 60_000, false))
    }

    @Test fun waitsWhileHomeDidNotShow() {
        assertFalse(RefreshCalmLogic.mayStart(500_000, 0L, 0L, 300_000, false))
    }

    @Test fun waitsForTwentySecondsWithoutKeys() {
        val now = home + 120_000
        assertFalse(RefreshCalmLogic.mayStart(now, home, now - 19_000, 120_000, false))
        assertTrue(RefreshCalmLogic.mayStart(now, home, now - 20_000, 120_000, false))
    }

    @Test fun startsAnywayAfterTenMinutesButNotWhilePlaying() {
        val now = home + 700_000
        assertTrue(RefreshCalmLogic.mayStart(now, 0L, now - 1_000, RefreshCalmLogic.MAX_WAIT_MS, false))   // Home never showed, keys pressed
        assertFalse(RefreshCalmLogic.mayStart(now, home, now - 60_000, RefreshCalmLogic.MAX_WAIT_MS, true))   // playing: no cap
        assertFalse(RefreshCalmLogic.mayStart(now, home, now - 60_000, 1_000, true))
    }

    @Test fun pausesWhileAKeyIsFresh() {
        assertEquals(RefreshCalmLogic.STEP_MS, RefreshCalmLogic.pauseStepMs(10_000, 9_000, 0, 0))
        assertEquals(0L, RefreshCalmLogic.pauseStepMs(10_000, 8_000, 0, 0))   // 2 s ago: go on
        assertEquals(0L, RefreshCalmLogic.pauseStepMs(10_000, 0L, 0, 0))   // no key yet
    }

    @Test fun onePauseIsCapped() {
        assertEquals(RefreshCalmLogic.STEP_MS, RefreshCalmLogic.pauseStepMs(10_000, 9_900, RefreshCalmLogic.PAUSE_MAX_MS - 250, 0))
        assertEquals(0L, RefreshCalmLogic.pauseStepMs(10_000, 9_900, RefreshCalmLogic.PAUSE_MAX_MS, 0))
    }

    @Test fun allPausesTogetherAreCapped() {
        assertEquals(0L, RefreshCalmLogic.pauseStepMs(10_000, 9_900, 0, RefreshCalmLogic.PAUSE_TOTAL_MS))
        assertEquals(0L, RefreshCalmLogic.pauseStepMs(10_000, 9_900, 1_000, RefreshCalmLogic.PAUSE_TOTAL_MS - 1_000))
        assertEquals(RefreshCalmLogic.STEP_MS, RefreshCalmLogic.pauseStepMs(10_000, 9_900, 0, RefreshCalmLogic.PAUSE_TOTAL_MS - 1))
    }

    @Test fun diagnosticsLinesHaveNumbersOnly() {
        assertEquals("Refresh: silent update started after 75 s", RefreshCalmLogic.startLine(75_400))
        assertEquals("Refresh: silent update paused 3 times for keys, 4.5 s in total", RefreshCalmLogic.endLine(4_500, 3))
    }
}
