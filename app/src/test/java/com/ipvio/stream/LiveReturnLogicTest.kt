package com.ipvio.stream

import com.ipvio.stream.LiveReturnLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveReturnLogicTest {
    private fun step(buffered: Boolean = true, reconnecting: Boolean = false, failed: Boolean = false, behindMs: Long = 0L) =
        LiveReturnLogic.onReturn(buffered, reconnecting, failed, behindMs)

    @Test fun withoutTheBufferEverythingStaysAsItWas() {
        for (r in listOf(false, true)) for (f in listOf(false, true)) for (b in listOf(0L, 600_000L)) assertEquals(Step.DEFAULT, step(false, r, f, b))
    }

    @Test fun aViewerAtTheLivePictureReturnsToIt() {
        assertEquals(Step.LIVE, step(behindMs = 2_000L))
        // the longest short return, plus the 2 s the buffer keeps between the player and the live picture
        assertEquals(Step.LIVE, step(behindMs = BackgroundReleaseLogic.DELAY_MS + 2_000L))
        assertTrue(LiveReturnLogic.NEAR_MS > BackgroundReleaseLogic.DELAY_MS + 2_000L)
    }

    @Test fun aViewerWhoHasRewoundStaysThere() = assertEquals(Step.STAY, step(behindMs = 600_000L))

    @Test fun afterAnErrorThePlaceIsLost() = assertEquals(Step.LIVE, step(failed = true, behindMs = 600_000L))

    @Test fun aRunningReconnectIsNotDisturbed() {
        assertEquals(Step.DEFAULT, step(reconnecting = true, behindMs = 2_000L))
        assertEquals(Step.DEFAULT, step(reconnecting = true, failed = true))
    }
}
