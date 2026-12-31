package com.ipvio.stream

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRecoverLogicTest {
    private val other = 2001
    private val behind = LiveRecoverLogic.BEHIND_LIVE_WINDOW

    @Test fun live_firstRetriesAreQuickAndGrowToTenSeconds() {
        assertEquals(250L, LiveRecoverLogic.retryDelayMs(true, 1, other))
        assertEquals(1_000L, LiveRecoverLogic.retryDelayMs(true, 2, other))
        assertEquals(3_000L, LiveRecoverLogic.retryDelayMs(true, 3, other))
        assertEquals(10_000L, LiveRecoverLogic.retryDelayMs(true, 40, other))
    }

    @Test fun live_behindLiveWindow_rejoinsAtOnceWithoutMessage() {
        assertEquals(0L, LiveRecoverLogic.retryDelayMs(true, 5, behind))
        assertFalse(LiveRecoverLogic.showMessage(true, 5, behind))
    }

    @Test fun vod_keepsThePreviousTiming() {
        assertEquals(1_500L, LiveRecoverLogic.retryDelayMs(false, 1, other))
        assertEquals(4_500L, LiveRecoverLogic.retryDelayMs(false, 3, other))
        assertEquals(15_000L, LiveRecoverLogic.retryDelayMs(false, 50, other))
        assertTrue(LiveRecoverLogic.showMessage(false, 1, other))
    }

    @Test fun live_messageOnlyAfterTheQuietTries() {
        assertFalse(LiveRecoverLogic.showMessage(true, 1, other))
        assertFalse(LiveRecoverLogic.showMessage(true, 2, other))
        assertTrue(LiveRecoverLogic.showMessage(true, 3, other))
    }

    @Test fun stall_liveReconnectsSoonerThanMovies() {
        assertEquals(10_000L, LiveRecoverLogic.stallMs(true))
        assertEquals(30_000L, LiveRecoverLogic.stallMs(false))
    }

    @Test fun serverEnds_counterStartsAgainAfterStablePlayback() {
        val now = 10_000_000L
        assertEquals(6, LiveRecoverLogic.nextEnds(5, now - 10_000L, now))
        assertEquals(1, LiveRecoverLogic.nextEnds(29, now - LiveRecoverLogic.STABLE_MS, now))
        // never ready since the last end: keeps counting, so a stream that ends at once still gives up
        assertEquals(30, LiveRecoverLogic.nextEnds(29, 0L, now))
    }

    @Test fun serverEnds_manyHoursWithAnEndEveryFewMinutesNeverReachTheLimit() {
        var ends = 0
        var t = 0L
        repeat(200) {
            val readyAt = t + 2_000L
            t = readyAt + 5 * 60_000L   // plays 5 minutes, then the server ends the stream
            ends = LiveRecoverLogic.nextEnds(ends, readyAt, t)
            assertTrue(ends <= LiveRecoverLogic.MAX_ENDS)
        }
    }

    @Test fun limit_liveUnauthorizedIsRetriedFourTimesThenGivesUp() {
        for (r in 0..3) assertTrue(LiveRecoverLogic.limitRetry(true, 401, r, true))
        assertFalse(LiveRecoverLogic.limitRetry(true, 401, 4, true))
        assertTrue(LiveRecoverLogic.limitRetry(true, 403, 0, true))
    }

    @Test fun limit_notForMoviesOrOtherCodes() {
        assertFalse(LiveRecoverLogic.limitRetry(false, 401, 0, true))
        assertFalse(LiveRecoverLogic.limitRetry(true, 404, 0, true))
        assertFalse(LiveRecoverLogic.limitRetry(true, 0, 0, true))
    }

    @Test fun limit_notOnThirdPartyHosts() {
        for (st in listOf(401, 403)) for (r in 0..3) assertFalse(LiveRecoverLogic.limitRetry(true, st, r, false))
    }

    @Test fun limit_pausesGrowToAboutHalfAMinute() {
        assertEquals(28_000L, (1..LiveRecoverLogic.LIMIT_TRIES).sumOf { LiveRecoverLogic.limitDelayMs(it) })
    }

    // T-543

    @Test fun plannedReconnect_runsOnlyWhileItsReasonLasts() {
        val fault = LiveRecoverLogic.Fault.entries
        // Error: exactly the error it was planned for. The network callback or a zap and back has reconnected already: nothing to do.
        assertTrue(LiveRecoverLogic.stillBroken(LiveRecoverLogic.Fault.ERROR, Player.STATE_IDLE, sameError = true))
        for (s in listOf(Player.STATE_IDLE, Player.STATE_BUFFERING, Player.STATE_READY, Player.STATE_ENDED))
            assertFalse(LiveRecoverLogic.stillBroken(LiveRecoverLogic.Fault.ERROR, s, sameError = false))
        // End, stall and stopped player: only in that very state
        val state = mapOf(LiveRecoverLogic.Fault.ENDED to Player.STATE_ENDED, LiveRecoverLogic.Fault.STALLED to Player.STATE_BUFFERING, LiveRecoverLogic.Fault.STOPPED to Player.STATE_IDLE)
        for ((f, own) in state) for (s in listOf(Player.STATE_IDLE, Player.STATE_BUFFERING, Player.STATE_READY, Player.STATE_ENDED))
            assertEquals("$f in state $s", s == own, LiveRecoverLogic.stillBroken(f, s, sameError = true))
        assertEquals(4, fault.size)
    }

    @Test fun stall_aRunningChannelIsReconnectedAtOnceAsBefore() {
        assertEquals(LiveRecoverLogic.StallStep.RECONNECT, LiveRecoverLogic.stallStep(live = true, buffered = false, readySinceOpen = true, openForMs = 10_001))
        // The buffer of "Rewind live TV" and movies decide as before
        assertEquals(LiveRecoverLogic.StallStep.RECONNECT, LiveRecoverLogic.stallStep(live = true, buffered = true, readySinceOpen = false, openForMs = 10_001))
        assertEquals(LiveRecoverLogic.StallStep.RECONNECT, LiveRecoverLogic.stallStep(live = false, buffered = false, readySinceOpen = false, openForMs = 0))
    }

    @Test fun stall_aConnectionWithoutPictureKeepsHalfAMinuteThenIsReplaced() {
        for (ms in listOf(0L, 10_001L, 20_002L, 29_999L))
            assertEquals(LiveRecoverLogic.StallStep.KEEP, LiveRecoverLogic.stallStep(live = true, buffered = false, readySinceOpen = false, openForMs = ms))
        assertEquals(LiveRecoverLogic.StallStep.RESTART, LiveRecoverLogic.stallStep(live = true, buffered = false, readySinceOpen = false, openForMs = 30_000))
    }

    @Test fun stall_theLargestBufferStillFillsBeforeTheConnectionIsReplaced() {
        // A live server sends in real time: the largest buffer after a stall takes that long to fill
        val longest = (0..2).maxOf { tier -> BufferLogic.scale(Mem.bufferPlan(tier), 2).let { maxOf(it[2], it[3]) } }
        assertTrue("$longest ms", longest + 5_000 < LiveRecoverLogic.OPEN_MS)
        // and one full round of repeats inside Media3 (a server error) ends on its own before that: 0 + 1 + 2 + 3 + 4 + 5 s
        assertTrue(15_000 < LiveRecoverLogic.OPEN_MS)
    }

    @Test fun limit_busyStatusesAreRetriedOnTheProvidersServerOnly() {
        for (st in listOf(407, 429, 458, 509)) {
            assertTrue("$st", LiveRecoverLogic.limitRetry(true, st, 0, true))
            assertFalse("$st", LiveRecoverLogic.limitRetry(true, st, 4, true))
            assertFalse("$st", LiveRecoverLogic.limitRetry(true, st, 0, false))
            assertFalse("$st", LiveRecoverLogic.limitRetry(false, st, 0, true))
        }
    }

    @Test fun limit_busyStatusesWaitLongerAlsoAfterTheFirstTries() {
        assertEquals(listOf(5_000L, 10_000L, 15_000L, 20_000L, 20_000L), (1..5).map { LiveRecoverLogic.limitDelayMs(it, 458) })
        assertEquals(20_000L, LiveRecoverLogic.errorDelayMs(true, 9, 2004, 429, providerHost = true, limitTry = false))
        assertEquals(3_000L, LiveRecoverLogic.errorDelayMs(true, 1, 2004, 403, providerHost = true, limitTry = true))
        assertEquals(LiveRecoverLogic.retryDelayMs(true, 9, 2004), LiveRecoverLogic.errorDelayMs(true, 9, 2004, 429, providerHost = false, limitTry = false))
        assertEquals(LiveRecoverLogic.retryDelayMs(false, 2, 2004), LiveRecoverLogic.errorDelayMs(false, 2, 2004, 458, providerHost = true, limitTry = false))
    }

    @Test fun limit_theViewerIsTold() {
        assertTrue(LiveRecoverLogic.inUseHint(true, 458, 1, providerHost = true, limitTry = true))
        assertTrue(LiveRecoverLogic.inUseHint(true, 429, 9, providerHost = true, limitTry = false))
        assertFalse(LiveRecoverLogic.inUseHint(true, 403, 2, providerHost = true, limitTry = true))
        assertTrue(LiveRecoverLogic.inUseHint(true, 403, 3, providerHost = true, limitTry = true))
        assertFalse(LiveRecoverLogic.inUseHint(true, 458, 1, providerHost = false, limitTry = false))
        assertFalse(LiveRecoverLogic.inUseHint(false, 458, 1, providerHost = true, limitTry = false))
        assertFalse(LiveRecoverLogic.inUseHint(true, 500, 5, providerHost = true, limitTry = false))
    }
}
