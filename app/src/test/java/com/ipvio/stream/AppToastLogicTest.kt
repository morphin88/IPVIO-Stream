package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class AppToastLogicTest {
    @Test fun long_toast_stays_longer_than_short() {
        assertEquals(2000L, AppToastLogic.durationMs(false))
        assertEquals(3500L, AppToastLogic.durationMs(true))
    }

    @Test fun clean_makes_one_line_and_cuts_long_text() {
        assertEquals("a b", AppToastLogic.clean("a\nb"))
        assertEquals("", AppToastLogic.clean("  \n "))
        val t = AppToastLogic.clean("x".repeat(300))
        assertEquals(160, t.length)
        assertEquals('…', t.last())
    }
}
