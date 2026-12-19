package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-262: window counting of the frame time log. */
class FrameStatsLogicTest {
    private fun ms(v: Long) = v * 1_000_000L

    @Test fun windowStaysOpenBeforeTenSeconds() {
        val s = FrameStats()
        assertNull(s.add(ms(10), 0))
        assertNull(s.add(ms(10), 9_999))
    }

    @Test fun countsFramesOverSixteenAndFifty() {
        val s = FrameStats()
        s.add(ms(10), 0)
        s.add(ms(17), 100)
        s.add(ms(16), 200)   // exactly 16 ms is not over
        s.add(ms(60), 300)
        val w = s.add(ms(5), 10_000)!!
        assertEquals(4, w.frames)
        assertEquals(2, w.over16)
        assertEquals(1, w.over50)
        assertEquals(60, w.maxMs)
    }

    @Test fun closingFrameOpensTheNextWindow() {
        val s = FrameStats()
        s.add(ms(10), 0)
        s.add(ms(70), 10_000)   // closes window 1, counted in window 2
        val w = s.add(ms(5), 20_000)!!
        assertEquals(1, w.frames)
        assertEquals(1, w.over50)
        assertEquals(70, w.maxMs)
    }

    @Test fun smoothWindowIsNotJanky() {
        val s = FrameStats()
        repeat(100) { s.add(ms(8), it * 50L) }
        val w = s.add(ms(8), 10_000)!!
        assertFalse(w.janky)
    }

    @Test fun fewSlowFramesAreNotJankyButOneVerySlowIs() {
        val a = FrameStats()
        repeat(4) { a.add(ms(20), it * 10L) }
        assertFalse(a.add(ms(8), 10_000)!!.janky)
        val b = FrameStats()
        repeat(5) { b.add(ms(20), it * 10L) }
        assertTrue(b.add(ms(8), 10_000)!!.janky)
        val c = FrameStats()
        c.add(ms(51), 0)
        assertTrue(c.add(ms(8), 10_000)!!.janky)
    }

    @Test fun resetDropsTheOpenWindow() {
        val s = FrameStats()
        s.add(ms(90), 0)
        s.reset()
        s.add(ms(8), 50_000)
        val w = s.add(ms(8), 60_000)!!
        assertEquals(1, w.frames)
        assertEquals(0, w.over50)
    }

    @Test fun lineTextHasTheCounts() {
        val s = FrameStats()
        s.add(ms(60), 0)
        assertEquals("Frames: n=1 >16ms=1 >50ms=1 max=60ms", s.add(ms(1), 10_000)!!.text)
    }
}

/** T-311: the gate that limits `Frames:` lines in the log. */
class FrameLogGateTest {
    private fun janky(max: Long = 60) = FrameStats.Window(100, 6, 1, max)
    private fun smooth() = FrameStats.Window(100, 0, 0, 10)

    @Test fun firstJankyWindowIsWrittenAtOnceWithOldText() {
        val g = FrameLogGate()
        assertEquals("Frames: n=100 >16ms=6 >50ms=1 max=60ms", g.offer(janky(), 1_000, false))
    }

    @Test fun nextWindowsWithinAMinuteAreSummedNotWritten() {
        val g = FrameLogGate()
        g.offer(janky(), 0, false)
        assertNull(g.offer(janky(80), 10_000, false))
        assertNull(g.offer(janky(70), 20_000, false))
        assertEquals("Frames: n=200 >16ms=12 >50ms=2 max=80ms windows=2", g.offer(smooth(), 60_000, false))
    }

    @Test fun smoothWindowWithoutPendingWritesNothing() {
        val g = FrameLogGate()
        assertNull(g.offer(smooth(), 0, false))
    }

    @Test fun nothingIsWrittenWhileLoadingAndTheSumComesAfter() {
        val g = FrameLogGate()
        for (i in 0 until 270) assertNull(g.offer(janky(), i * 10_000L, true))   // 45 minutes
        val line = g.offer(smooth(), 2_700_000, false)!!
        assertEquals("Frames: n=27000 >16ms=1620 >50ms=270 max=60ms windows=270", line)
        assertNull(g.offer(smooth(), 2_710_000, false))
    }

    @Test fun lineCountOverAnHourIsBounded() {
        val g = FrameLogGate()
        var lines = 0
        for (i in 0 until 360) if (g.offer(janky(), i * 10_000L, false) != null) lines++
        assertTrue(lines <= 60)
    }
}
