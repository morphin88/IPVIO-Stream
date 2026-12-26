package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.FrameRateModeLogic.DMode
import com.ipvio.stream.FrameRateModeLogic.Mode

/** T-379f: "Match frame rate: Off / Only seamless / Always". */
class FrameRateModeLogicTest {
    @Test fun existingUsersKeepTheirBehaviour() {
        // before: autoFps on = only seamless (default), off = off; the new key defaults to false
        assertEquals(Mode.SEAMLESS, FrameRateModeLogic.mode(true, false))
        assertEquals(Mode.OFF, FrameRateModeLogic.mode(false, false))
    }

    @Test fun alwaysCountsOnlyWhileMatchingIsOn() {
        assertEquals(Mode.ALWAYS, FrameRateModeLogic.mode(true, true))
        assertEquals(Mode.OFF, FrameRateModeLogic.mode(false, true))
    }

    @Test fun choicesRoundTrip() {
        for (m in Mode.values()) {
            val (a, al) = FrameRateModeLogic.fromChoice(FrameRateModeLogic.choice(m))
            assertEquals(m, FrameRateModeLogic.mode(a, al))
        }
        assertEquals(true to false, FrameRateModeLogic.fromChoice(99))
    }

    @Test fun media3OnlySwitchesInSeamlessMode() {
        assertTrue(FrameRateModeLogic.media3Seamless(Mode.SEAMLESS))
        assertFalse(FrameRateModeLogic.media3Seamless(Mode.OFF))
        assertFalse(FrameRateModeLogic.media3Seamless(Mode.ALWAYS))
    }

    @Test fun apiRanges() {
        assertTrue(FrameRateModeLogic.usesSurfaceApi(31)); assertFalse(FrameRateModeLogic.usesSurfaceApi(30))
        assertTrue(FrameRateModeLogic.usesDisplayMode(23)); assertTrue(FrameRateModeLogic.usesDisplayMode(30))
        assertFalse(FrameRateModeLogic.usesDisplayMode(22)); assertFalse(FrameRateModeLogic.usesDisplayMode(31))
    }

    @Test fun rateComesFromTheProbeElseFromTheDeclaredFormat() {
        assertEquals(25f, FrameRateModeLogic.rateFor(25f, 29.97f), 0f)
        assertEquals(29.97f, FrameRateModeLogic.rateFor(0f, 29.97f), 0f)
        assertEquals(24f, FrameRateModeLogic.rateFor(0f, 24.0f), 0f)
        assertEquals(0f, FrameRateModeLogic.rateFor(0f, 0f), 0f)
        assertEquals(0f, FrameRateModeLogic.rateFor(0f, 27.3f), 0f)   // not a standard rate: no switch
    }

    @Test fun multiples() {
        assertEquals(1, FrameRateModeLogic.multiple(50f, 50f))
        assertEquals(2, FrameRateModeLogic.multiple(50f, 25f))
        assertEquals(2, FrameRateModeLogic.multiple(47.952f, 23.976f))
        assertEquals(1, FrameRateModeLogic.multiple(59.94f, 59.94f))
        assertEquals(2, FrameRateModeLogic.multiple(60f, 30f))
        assertEquals(0, FrameRateModeLogic.multiple(60f, 25f))
        assertEquals(0, FrameRateModeLogic.multiple(60f, 0f))
    }

    private val m60 = DMode(1, 3840, 2160, 60f)
    private val m50 = DMode(2, 3840, 2160, 50f)
    private val m24 = DMode(3, 3840, 2160, 24f)
    private val m30 = DMode(4, 3840, 2160, 30f)
    private val m1080 = DMode(5, 1920, 1080, 50f)

    @Test fun picksTheLowestMatchingMultipleOfTheSameSize() {
        val modes = listOf(m60, m50, m24, m30, m1080)
        assertEquals(2, FrameRateModeLogic.pickMode(m60, modes, 25f))      // 50 Hz, not the 1080p one
        assertEquals(3, FrameRateModeLogic.pickMode(m60, modes, 24f))
        assertEquals(3, FrameRateModeLogic.pickMode(m60, modes, 23.976f))
        assertEquals(2, FrameRateModeLogic.pickMode(m60, modes, 50f))
    }

    @Test fun leavesTheModeWhenItAlreadyFitsOrNothingFits() {
        val modes = listOf(m60, m50, m24)
        assertNull(FrameRateModeLogic.pickMode(m60, modes, 30f))           // 60 = 2 x 30: already fits
        assertNull(FrameRateModeLogic.pickMode(m60, modes, 59.94f))
        assertNull(FrameRateModeLogic.pickMode(m60, listOf(m60), 25f))     // no 50 or 25 Hz mode
        assertNull(FrameRateModeLogic.pickMode(m60, listOf(m60, m1080), 25f))   // only another resolution
        assertNull(FrameRateModeLogic.pickMode(m60, modes, 0f))
    }

    @Test fun prefersTheCloserOfTwoModesWithTheSameMultiple() {
        val a = DMode(7, 1920, 1080, 24f); val b = DMode(8, 1920, 1080, 23.976f)
        assertEquals(8, FrameRateModeLogic.pickMode(DMode(6, 1920, 1080, 60f), listOf(a, b), 23.976f))
    }

    @Test fun reportLines() {
        assertEquals("Frame rate: always, 25 fps via surface", FrameRateModeLogic.line(25f, "surface", null))
        assertEquals("Frame rate: always, 23.976 fps via display mode, mode 3", FrameRateModeLogic.line(23.976f, "display mode", 3))
        assertEquals("Frame rate: always, 25 fps via display mode, no matching mode", FrameRateModeLogic.line(25f, "display mode", null))
        assertEquals("Frame rate: request given back (surface)", FrameRateModeLogic.line(0f, "surface", null))
    }

    @Test fun aKeptPlayerIsNotReusedAfterTheModeChanged() {
        val a = PlayerHandoverLogic.signature(0, 0, 1, true, "[A]")
        assertTrue(a != PlayerHandoverLogic.signature(0, 0, 1, true, "[A]", SoundModeLogic.AUTO, true))
        assertEquals(a, PlayerHandoverLogic.signature(0, 0, 1, true, "[A]", SoundModeLogic.AUTO, false))
    }
}
