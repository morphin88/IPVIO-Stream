package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-577 (S7-26): the report names all three frame rate settings. */
class PlaybackReportTextTest {
    private fun text(autoFps: Boolean, always: Boolean) = PlaybackSummary.frameRateText(FrameRateModeLogic.mode(autoFps, always))

    @Test fun frameRateSetting() {
        assertEquals("off", text(false, false))
        assertEquals("off", text(false, true))
        assertEquals("only seamless", text(true, false))
        assertEquals("always", text(true, true))
    }
}
