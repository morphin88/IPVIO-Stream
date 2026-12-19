package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StallPerfLogicTest {
    @Test fun looperLinesAreRecognised() {
        assertTrue(StallPerfLogic.isStart(">>>>> Dispatching to Handler (android.os.Handler) {1a2b} a.B\$c@1: 0"))
        assertFalse(StallPerfLogic.isStart("<<<<< Finished to Handler (android.os.Handler) {1a2b} a.B\$c@1"))
        assertTrue(StallPerfLogic.isEnd("<<<<< Finished to Handler (android.os.Handler) {1a2b} a.B\$c@1"))
        assertFalse(StallPerfLogic.isStart(null))
        assertFalse(StallPerfLogic.isEnd(null))
    }

    @Test fun whatKeepsHandlerAndCallbackAndIsCut() {
        assertEquals("Handler (a.H) {1} cb@2: 0", StallPerfLogic.what(">>>>> Dispatching to Handler (a.H) {1} cb@2: 0"))
        assertEquals("?", StallPerfLogic.what("something else"))
        assertEquals("?", StallPerfLogic.what(null))
        assertEquals(120, StallPerfLogic.what(">>>>> Dispatching to " + "x".repeat(500)).length)
    }

    @Test fun stallThresholdIsInclusive() {
        assertFalse(StallPerfLogic.isStall(99))
        assertTrue(StallPerfLogic.isStall(100))
        assertTrue(StallPerfLogic.isStall(50, 50))
    }

    @Test fun stallLineHasStartOffsetDurationAndText() {
        assertEquals("stall at=1500 dur=230 H cb", StallPerfLogic.stallLine(1000, 2500, 230, "H cb"))
        assertEquals("stall at=? dur=230 H cb", StallPerfLogic.stallLine(0, 2500, 230, "H cb"))
    }

    @Test fun framesCountSlowAndFrozen() {
        val f = StallPerfLogic.Frames()
        listOf(16L, 17L, 26L, 100L, 400L, -5L).forEach { f.add(it) }
        assertEquals(5, f.total)
        assertEquals(3, f.slow)
        assertEquals(2, f.frozen)
        assertEquals(400L, f.maxMs)
        assertEquals("60.0", f.slowPercent())
    }

    @Test fun framesWithoutDataAreSafe() {
        val f = StallPerfLogic.Frames()
        assertEquals("0.0", f.slowPercent())
        assertEquals(-1L, f.percentile(90))
        assertEquals("frames first 30 s: total=0 slow=0 (0.0%) frozen=0 max=0 ms p90=-1 p99=-1", f.summary(30))
    }

    @Test fun percentileUsesNearestRank() {
        val f = StallPerfLogic.Frames()
        (1..100).forEach { f.add(it.toLong()) }
        assertEquals(90L, f.percentile(90))
        assertEquals(99L, f.percentile(99))
        assertEquals(100L, f.percentile(100))
    }
}
