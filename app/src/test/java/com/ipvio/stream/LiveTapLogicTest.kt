package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-546: pauses and refusals of the live buffer (pure, no Android). */
class LiveTapLogicTest {
    @Test fun thePausesGrowAndStayAtEightSeconds() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 8_000L), (1..5).map { LiveTapLogic.pauseMs(it) })
        assertEquals(8_000L, LiveTapLogic.pauseMs(100_000))
        assertEquals(1_000L, LiveTapLogic.pauseMs(0))
    }

    @Test fun whatCountsAsAGoodConnection() {
        assertFalse("closed at once", LiveTapLogic.good(0, 0))
        assertFalse("an error page", LiveTapLogic.good(300, 20_000))
        assertTrue("a live stream after two seconds", LiveTapLogic.good(2_000, 188))
        assertTrue("a piece of video at full speed", LiveTapLogic.good(400, 1_500_000))
    }

    private fun pauses(status: Int, providerHost: Boolean, recording: Boolean): List<Long> {
        val out = ArrayList<Long>()
        while (true) { val p = LiveTapLogic.refusedPauseMs(status, out.size, providerHost, recording); if (p < 0) return out; out.add(p) }
    }

    @Test fun aRecordingWaitsAsLongAsThePlayer() {
        val player = (0 until LiveRecoverLogic.LIMIT_TRIES).map { LiveRecoverLogic.limitDelayMs(it + 1) }
        assertEquals(player, pauses(403, providerHost = true, recording = true))
        assertEquals(player, pauses(401, providerHost = true, recording = true))
    }

    @Test fun withoutARecordingTheBufferGivesUpBeforeTheWatchdogOfThePlayer() {
        assertEquals(listOf(3_000L, 5_000L), pauses(403, providerHost = true, recording = false))
        assertTrue(pauses(403, providerHost = true, recording = false).sum() < LiveRecoverLogic.stallMs(true))
    }

    @Test fun otherServersAndOtherAnswersAreNoConnectionLimit() {
        assertEquals(emptyList<Long>(), pauses(403, providerHost = false, recording = true))
        for (s in listOf(404, 410, 451, 500, 520)) assertEquals("$s", emptyList<Long>(), pauses(s, providerHost = true, recording = true))
    }

    @Test fun busyAnswersOfTheProviderAreNeverFinalAndWaitLonger() {
        for (s in listOf(407, 429, 458, 509)) {
            assertEquals("$s", 5_000L, LiveTapLogic.refusedPauseMs(s, 0, providerHost = true, recording = false))
            assertEquals("$s", 20_000L, LiveTapLogic.refusedPauseMs(s, 9, providerHost = true, recording = false))
            assertEquals("$s", -1L, LiveTapLogic.refusedPauseMs(s, 0, providerHost = false, recording = true))
        }
    }

    @Test fun whenTheBufferAsksThePortal() {
        assertTrue("after a refusal", LiveTapLogic.asksPortal(refused = true, failures = 1, recording = false))
        // The player asks by itself in its rounds (PortalRetryLogic)
        for (n in 1..9) assertFalse(LiveTapLogic.asksPortal(refused = false, failures = n, recording = false))
        assertEquals(listOf(3, 6, 9), (1..9).filter { LiveTapLogic.asksPortal(refused = false, failures = it, recording = true) })
    }
}
