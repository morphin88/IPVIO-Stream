package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerInfoLogicTest {
    @Test fun fullLine() {
        assertEquals("1920 × 1080 · 50 fps · H.264 · 8.0 Mbit/s · E-AC-3 6 ch",
            PlayerInfoLogic.line(1920, 1080, 50f, "video/avc", 8_000_000, "audio/eac3", 6))
    }

    @Test fun unknownPartsAreLeftOut() {
        assertEquals("", PlayerInfoLogic.line(0, 0, -1f, null, -1, null, -1))
        assertEquals("HEVC", PlayerInfoLogic.line(0, 0, 0f, "video/hevc", 0, null, 0))
    }
}
