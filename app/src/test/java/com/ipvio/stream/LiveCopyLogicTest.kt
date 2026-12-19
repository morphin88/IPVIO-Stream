package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-267: when a copy of the playing live channel waits in the playlist, when it is dropped, when the player is pushed on. */
class LiveCopyLogicTest {
    private fun wanted(
        live: Boolean = true, archive: Boolean = false, timeshift: Boolean = false, portal: Boolean = false,
        progressive: Boolean = true, itemLive: Boolean = true, tooFast: Boolean = false,
    ) = LiveCopyLogic.wanted(live, archive, timeshift, portal, progressive, itemLive, tooFast)

    @Test fun wanted_liveProgressiveChannel_yes() = assertTrue(wanted())

    @Test fun wanted_movieOrEpisode_no() = assertFalse(wanted(live = false))

    @Test fun wanted_catchUpShow_no() = assertFalse(wanted(archive = true))

    @Test fun wanted_activeLiveBuffer_no() = assertFalse(wanted(timeshift = true))

    @Test fun wanted_portalAddress_no() = assertFalse(wanted(portal = true))

    @Test fun wanted_hlsOrDash_no() = assertFalse(wanted(progressive = false))

    @Test fun wanted_fileThatKnowsItsLength_no() = assertFalse(wanted(itemLive = false))

    @Test fun wanted_tooFast_no() = assertFalse(wanted(tooFast = true))

    @Test fun onState_readyWithoutNext_queuesCopy() =
        assertEquals(LiveCopyLogic.Action.QUEUE, LiveCopyLogic.onState(LiveCopyLogic.STATE_READY, hasNext = false, wanted = true))

    @Test fun onState_readyWithNext_doesNotQueueTwice() =
        assertEquals(LiveCopyLogic.Action.NONE, LiveCopyLogic.onState(LiveCopyLogic.STATE_READY, hasNext = true, wanted = true))

    @Test fun onState_readyButNotWanted_dropsWaitingCopy() =
        assertEquals(LiveCopyLogic.Action.DROP, LiveCopyLogic.onState(LiveCopyLogic.STATE_READY, hasNext = true, wanted = false))

    @Test fun onState_readyNotWantedNoNext_nothing() =
        assertEquals(LiveCopyLogic.Action.NONE, LiveCopyLogic.onState(LiveCopyLogic.STATE_READY, hasNext = false, wanted = false))

    @Test fun onState_bufferingWithNext_watchesStall() =
        assertEquals(LiveCopyLogic.Action.WATCH_STALL, LiveCopyLogic.onState(LiveCopyLogic.STATE_BUFFERING, hasNext = true, wanted = true))

    @Test fun onState_bufferingWithoutNext_nothing() =
        assertEquals(LiveCopyLogic.Action.NONE, LiveCopyLogic.onState(LiveCopyLogic.STATE_BUFFERING, hasNext = false, wanted = true))

    @Test fun onState_endedOrIdle_nothing() {
        assertEquals(LiveCopyLogic.Action.NONE, LiveCopyLogic.onState(4, hasNext = true, wanted = true))
        assertEquals(LiveCopyLogic.Action.NONE, LiveCopyLogic.onState(1, hasNext = false, wanted = true))
    }

    @Test fun skipToCopy_onlyWhenBufferingNothingLoadingAndNextWaits() {
        assertTrue(LiveCopyLogic.skipToCopy(LiveCopyLogic.STATE_BUFFERING, loading = false, hasNext = true))
        assertFalse(LiveCopyLogic.skipToCopy(LiveCopyLogic.STATE_BUFFERING, loading = true, hasNext = true))
        assertFalse(LiveCopyLogic.skipToCopy(LiveCopyLogic.STATE_BUFFERING, loading = false, hasNext = false))
        assertFalse(LiveCopyLogic.skipToCopy(LiveCopyLogic.STATE_READY, loading = false, hasNext = true))
    }

    @Test fun movedOn_autoAndSeekOnly() {
        assertTrue(LiveCopyLogic.movedOn(LiveCopyLogic.TRANSITION_AUTO))
        assertTrue(LiveCopyLogic.movedOn(LiveCopyLogic.TRANSITION_SEEK))
        assertFalse(LiveCopyLogic.movedOn(0)) // repeat
        assertFalse(LiveCopyLogic.movedOn(3)) // playlist changed (a zap)
    }

    @Test fun finishedItems_removesEverythingInFrontOfTheCurrentItem() {
        assertEquals(1, LiveCopyLogic.finishedItems(LiveCopyLogic.TRANSITION_AUTO, 1))
        assertEquals(2, LiveCopyLogic.finishedItems(LiveCopyLogic.TRANSITION_SEEK, 2))
        assertEquals(0, LiveCopyLogic.finishedItems(LiveCopyLogic.TRANSITION_AUTO, 0))
        assertEquals(0, LiveCopyLogic.finishedItems(3, 1)) // a zap replaces the playlist, nothing to remove
    }

    @Test fun queueAfterMove_onlyWhenWantedAndNothingWaits() {
        assertTrue(LiveCopyLogic.queueAfterMove(wanted = true, hasNext = false))
        assertFalse(LiveCopyLogic.queueAfterMove(wanted = true, hasNext = true))
        assertFalse(LiveCopyLogic.queueAfterMove(wanted = false, hasNext = false))
    }

    @Test fun dropFrom_keepsTheCurrentItemAndRemovesTheRest() {
        assertEquals(1, LiveCopyLogic.dropFrom(currentIndex = 0, itemCount = 2))
        assertEquals(2, LiveCopyLogic.dropFrom(currentIndex = 1, itemCount = 3))
        assertEquals(-1, LiveCopyLogic.dropFrom(currentIndex = 0, itemCount = 1))
        assertEquals(-1, LiveCopyLogic.dropFrom(currentIndex = 1, itemCount = 2))
        assertEquals(-1, LiveCopyLogic.dropFrom(currentIndex = -1, itemCount = 2))
    }

    @Test fun tooFast_threeMovesInHalfAMinute() {
        val now = 100_000L
        assertFalse(LiveCopyLogic.tooFast(emptyList(), now))
        assertFalse(LiveCopyLogic.tooFast(listOf(95_000L, 98_000L), now))
        assertTrue(LiveCopyLogic.tooFast(listOf(90_000L, 95_000L, 98_000L), now))
    }

    @Test fun tooFast_oldMovesDoNotCount() {
        val now = 100_000L
        assertFalse(LiveCopyLogic.tooFast(listOf(10_000L, 20_000L, 98_000L), now))
        // exactly at the edge of the window: no longer counted
        assertFalse(LiveCopyLogic.tooFast(listOf(70_000L, 95_000L, 98_000L), now))
    }

    @Test fun tooFast_sporadicProviderEndsNeverStopCopies() {
        // one end every few minutes (the case the copy is for)
        val times = listOf(0L, 180_000L, 360_000L)
        assertFalse(LiveCopyLogic.tooFast(times, 361_000L))
    }

    @Test fun notes_areEnglish() {
        assertEquals("Live: continued on the queued copy of the channel (2)", LiveCopyLogic.movedNote(2))
        assertTrue(LiveCopyLogic.stalledNote().startsWith("Live:"))
    }

    @Test fun errorIsLiveEnd_onlyAnIoErrorOfAQueuedCopyOnALiveChannel() {
        val http403 = 2004   // ERROR_CODE_IO_BAD_HTTP_STATUS
        assertTrue(LiveCopyLogic.errorIsLiveEnd(liveNow = true, hasNext = true, errorCode = http403))
        assertTrue(LiveCopyLogic.errorIsLiveEnd(true, true, 2001))   // network connection failed
        // no copy waiting: the normal error path (retry, dead link, other source)
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, false, http403))
        // not live (movie, episode, catch-up): never
        assertFalse(LiveCopyLogic.errorIsLiveEnd(false, true, http403))
        // decoder and parsing errors are not a failed open
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, true, 4001))
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, true, 3001))
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, true, 1000))
    }

    @Test fun errorIsLiveEnd_rangeEdges() {
        assertTrue(LiveCopyLogic.errorIsLiveEnd(true, true, LiveCopyLogic.IO_ERROR_FIRST))
        assertTrue(LiveCopyLogic.errorIsLiveEnd(true, true, LiveCopyLogic.IO_ERROR_LAST))
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, true, LiveCopyLogic.IO_ERROR_FIRST - 1))
        assertFalse(LiveCopyLogic.errorIsLiveEnd(true, true, LiveCopyLogic.IO_ERROR_LAST + 1))
    }

    @Test fun copyErrorNote_isEnglish() {
        assertTrue(LiveCopyLogic.copyErrorNote().startsWith("Live:"))
    }
}
