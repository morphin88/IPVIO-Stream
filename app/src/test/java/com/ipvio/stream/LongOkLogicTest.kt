package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LongOkLogicTest {
    private fun armed(live: Boolean = true, archive: Boolean = false, controls: Boolean = false, panel: Boolean = false,
                      list: Boolean = false, guide: Boolean = false, digits: Boolean = false, boomer: Boolean = false) =
        LongOkLogic.armed(live, archive, controls, panel, list, guide, digits, boomer)

    @Test fun armedOnPlainLiveChannel() = assertTrue(armed())
    @Test fun notArmedOnMoviesOrArchive() {
        assertFalse(armed(live = false))
        assertFalse(armed(archive = true))
    }
    @Test fun notArmedWhileSomethingIsOpen() {
        assertFalse(armed(controls = true))
        assertFalse(armed(panel = true))
        assertFalse(armed(list = true))
        assertFalse(armed(guide = true))
        assertFalse(armed(digits = true))
    }
    @Test fun notArmedInBoomerMode() = assertFalse(armed(boomer = true))
    @Test fun firstRepeatIsALongPress() {
        assertFalse(LongOkLogic.isLongPress(0))
        assertTrue(LongOkLogic.isLongPress(1))
        assertTrue(LongOkLogic.isLongPress(5))
    }
    @Test fun jumpsOnlyOnReleaseOfAnArmedLongPress() {
        assertTrue(LongOkLogic.jumpOnRelease(armed = true, longSeen = true))
        assertFalse(LongOkLogic.jumpOnRelease(armed = true, longSeen = false))
        assertFalse(LongOkLogic.jumpOnRelease(armed = false, longSeen = true))
    }
}
