package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-299: Diagnostics lines about device memory, earlier process ends and an unfinished playlist load. */
class ExitInfoLogicTest {
    @Test
    fun lowMemoryEndInFrontIsReadable() {
        assertEquals(
            "Previous end: low memory, in front, 212 MB in use, 35 min ago",
            ExitInfoLogic.exitLine(3, 0, 100, 212L * 1024, 35L * 60_000)
        )
    }

    @Test
    fun signalNineIsNamedAKill() {
        assertEquals("Previous end: signal 9 (killed), cached, 3 h ago", ExitInfoLogic.exitLine(2, 9, 400, 0, 3L * 3_600_000))
        assertEquals("Previous end: signal 6, in background, 2 days ago", ExitInfoLogic.exitLine(2, 6, 350, -1, 49L * 3_600_000))
    }

    @Test
    fun unknownReasonStaysVisible() {
        assertEquals("reason 99", ExitInfoLogic.reasonName(99))
        assertEquals("crash", ExitInfoLogic.reasonName(4))
        assertEquals("not responding", ExitInfoLogic.reasonName(6))
    }

    @Test
    fun importanceClasses() {
        assertEquals("in front", ExitInfoLogic.importanceName(100))
        assertEquals("foreground service", ExitInfoLogic.importanceName(125))
        assertEquals("visible", ExitInfoLogic.importanceName(200))
        assertEquals("cached", ExitInfoLogic.importanceName(400))
        assertEquals("unknown state", ExitInfoLogic.importanceName(0))
    }

    @Test
    fun onlyEndsOfTheLastWeekAreReported() {
        val now = 10L * ExitInfoLogic.MAX_AGE_MS
        assertTrue(ExitInfoLogic.recent(now - 1_000, now))
        assertTrue(ExitInfoLogic.recent(now - ExitInfoLogic.MAX_AGE_MS, now))
        assertFalse(ExitInfoLogic.recent(now - ExitInfoLogic.MAX_AGE_MS - 1, now))
        assertTrue("a clock change must not hide an end", ExitInfoLogic.recent(now + 60_000, now))
    }

    @Test
    fun memoryLineWithUnknownValues() {
        assertEquals(
            "Device memory: 1,024 MB RAM, 180 MB free, low-RAM device yes, system low no, app heap 192 MB, playlist budget 118 MB",
            ExitInfoLogic.memoryLine(1024, 180, true, false, 192, 118)
        )
        assertTrue(ExitInfoLogic.memoryLine(-1, -1, false, false, 256, 157).startsWith("Device memory: unknown RAM, unknown free"))
    }

    @Test
    fun interruptedLoadLineNamesTheAttempt() {
        assertEquals(
            "Start: the last playlist load did not finish (attempt 2 of 3); the app was ended while loading",
            ExitInfoLogic.interruptedLine(2, 3)
        )
    }

    @Test
    fun ageRounding() {
        assertEquals("0 min", ExitInfoLogic.age(-5))
        assertEquals("119 min", ExitInfoLogic.age(119L * 60_000))
        assertEquals("2 h", ExitInfoLogic.age(120L * 60_000))
        assertEquals("2 days", ExitInfoLogic.age(48L * 3_600_000))
    }
}
