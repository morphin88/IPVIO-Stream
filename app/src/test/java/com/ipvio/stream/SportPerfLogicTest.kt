package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportPerfLogicTest {
    @Test fun sinceShowsMillisecondsAfterTheStart() {
        assertEquals("350", SportPerfLogic.since(1_000, 1_350))
        assertEquals("0", SportPerfLogic.since(1_000, 1_000))
    }

    @Test fun sinceNeverShowsAWrongNumber() {
        assertEquals("?", SportPerfLogic.since(0, 1_350))
        assertEquals("?", SportPerfLogic.since(2_000, 1_350))
    }

    @Test fun lineHoldsEventTimeAndFields() {
        assertEquals(
            "SportPerf build#2 +420ms ms=380 games=55 sportCh=false",
            SportPerfLogic.line("build#2", 1_000, 1_420, listOf("ms" to 380L, "games" to 55, "sportCh" to false))
        )
        assertEquals("SportPerf shown +?ms", SportPerfLogic.line("shown", 0, 5))
        assertEquals("SportPerf x +1ms k=?", SportPerfLogic.line("x", 1, 2, listOf("k" to null)))
    }

    @Test fun lineFitsTheDiagnosticsLog() {
        val l = SportPerfLogic.line("e", 1, 2, List(40) { "key$it" to "value$it" })
        assertEquals(160, l.length)
        assertTrue(l.startsWith("SportPerf e +1ms"))
    }

    @Test fun slowestLeague() {
        assertEquals("soccer/eng.1" to 900L, SportPerfLogic.slowest(mapOf("soccer/ger.1" to 300L, "soccer/eng.1" to 900L)))
        assertNull(SportPerfLogic.slowest(emptyMap()))
    }
}
