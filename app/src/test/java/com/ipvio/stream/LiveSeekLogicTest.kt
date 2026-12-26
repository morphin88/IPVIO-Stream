package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-556 (S6-05): rewind and fast-forward in the live buffer, also right after a zap. */
class LiveSeekLogicTest {
    /** seekBy goes to the live picture when the target is less than this behind it. */
    private val live = 3000L

    @Test fun aBufferThatHasJustStartedGoesToTheLivePicture() {
        for (now in longArrayOf(0, 1, 700, 1499, 1500)) for (delta in longArrayOf(-30_000, -10_000, 10_000, 30_000)) {
            val t = LiveSeekLogic.target(0, delta, 0, now)
            assertEquals("now $now, jump $delta", 0L, t)
            assertTrue(now - t < live)
        }
    }

    @Test fun firstDataThatCameLateIsNoReasonToFail() {
        // the server answered after 8 s: the oldest data is 8 s old in buffer time, the buffer itself holds 0.4 s
        for (delta in longArrayOf(-10_000, 10_000)) {
            val t = LiveSeekLogic.target(8_000, delta, 8_000, 8_400)
            assertEquals(8_000L, t)
            assertTrue(8_400 - t < live)
        }
    }

    @Test fun aFilledBufferJumpsAsBefore() {
        assertEquals(50_000L, LiveSeekLogic.target(60_000, -10_000, 0, 100_000))
        assertEquals(70_000L, LiveSeekLogic.target(60_000, 10_000, 0, 100_000))
        assertEquals("not before the buffer", 55_000L, LiveSeekLogic.target(60_000, -10_000, 55_000, 100_000))
        assertEquals("not beyond the live picture", 98_500L, LiveSeekLogic.target(95_000, 10_000, 0, 100_000))
    }
}
