package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestBuildLogicTest {
    @Test fun debugAndBenchAreTestBuilds() {
        assertTrue(TestBuildLogic.allowed(true, "debug"))
        assertTrue(TestBuildLogic.allowed(false, "bench"))
    }

    @Test fun releaseAndUnknownTypesAreNot() {
        assertFalse(TestBuildLogic.allowed(false, "release"))
        assertFalse(TestBuildLogic.allowed(false, ""))
        assertFalse(TestBuildLogic.allowed(false, "fasttest"))
        assertFalse(TestBuildLogic.allowed(false, "Bench"))
    }

    @Test fun billboardMaskFollowsTheSameRule() {
        for (t in listOf("debug", "bench", "release", "")) {
            for (d in listOf(true, false)) assertEquals(TestBuildLogic.allowed(d, t), BillboardPerfLogic.allowed(d, t))
        }
    }

    @Test fun onlyDebugIsDebuggable() {
        assertTrue(TestBuildLogic.debuggable(true))
        assertFalse(TestBuildLogic.debuggable(false))
    }

    @Test fun startLineShowsMillisecondsAfterProcessStart() {
        assertEquals("Start: onCreate 400 ms, first frame 1250 ms after process start", StartTimingLogic.line(10_000, 10_400, 11_250))
    }

    @Test fun startLineNeverShowsAWrongNumber() {
        assertEquals("Start: onCreate ? ms, first frame ? ms after process start", StartTimingLogic.line(0, 400, 900))
        assertEquals("Start: onCreate ? ms, first frame 50 ms after process start", StartTimingLogic.line(1_000, 900, 1_050))
    }

    @Test
    fun startTimingOverAMinuteIsNotMeasurable() {
        // the report of a TV box showed 15974844 ms (4.4 hours) after process start
        assertEquals(StartTimingLogic.NOT_MEASURABLE, StartTimingLogic.line(1_000, 15_975_844, 15_976_500))
        assertEquals(StartTimingLogic.NOT_MEASURABLE, StartTimingLogic.line(1_000, 1_400, 62_000))
        assertEquals("Start: onCreate 400 ms, first frame 59000 ms after process start", StartTimingLogic.line(1_000, 1_400, 60_000))
        // unknown process start: still "?" as before, not "not measurable"
        assertEquals("Start: onCreate ? ms, first frame ? ms after process start", StartTimingLogic.line(0, 15_000_000, 15_000_500))
    }
}
