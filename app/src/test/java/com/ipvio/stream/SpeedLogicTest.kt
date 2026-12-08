package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedLogicTest {
    @Test
    fun lineWithCount() {
        assertEquals("Speed S7: list read and parsed 4210 ms, 182000 titles", SpeedLogic.line("S7", "list read and parsed", 4210, 182000))
    }

    @Test
    fun lineWithoutCountAndOtherUnit() {
        assertEquals("Speed S8: language choice applied 900 ms", SpeedLogic.line("S8", "language choice applied", 900))
        assertEquals("Speed S4: search 12 ms, 3 hits", SpeedLogic.line("S4", "search", 12, 3, "hits"))
    }

    @Test
    fun negativeTimeIsZero() {
        assertEquals("Speed S2: x 0 ms", SpeedLogic.line("S2", "x", -5))
    }

    @Test
    fun linesFitTheDiagnosticsLog() {
        val l = SpeedLogic.line("S1", "app start to first titles", Long.MAX_VALUE, Int.MAX_VALUE)
        assertTrue(l.length <= 160)
        assertTrue(l.startsWith(SpeedLogic.PREFIX))
    }
}
