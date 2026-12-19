package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-318c: order, waiting and hold rules of the start queue. */
class StartQueueLogicTest {
    private fun w(id: Long, rank: Int) = StartQueueLogic.Waiting(id, rank)

    @Test fun ranksFollowThePlanOrder() {
        assertEquals(StartQueueLogic.ORDER.sorted(), StartQueueLogic.ORDER)
        assertEquals(StartQueueLogic.ORDER.size, StartQueueLogic.ORDER.toSet().size)
        assertTrue(StartQueueLogic.RANK_SEARCH < StartQueueLogic.RANK_GENRE)
        assertTrue(StartQueueLogic.RANK_LANG < StartQueueLogic.RANK_MIGRATE)
        assertTrue(StartQueueLogic.RANK_MIGRATE < StartQueueLogic.RANK_UPDATER)
        assertTrue(StartQueueLogic.RANK_UPDATER < StartQueueLogic.RANK_SPORT)
        assertTrue(StartQueueLogic.RANK_OTHERS == StartQueueLogic.ORDER.last())
    }

    @Test fun lowestRankGoesFirstEvenWhenItArrivedLater() {
        val line = listOf(w(1, StartQueueLogic.RANK_UPDATE_CHECK), w(2, StartQueueLogic.RANK_SOURCES), w(3, StartQueueLogic.RANK_GENRE))
        assertEquals(2L, StartQueueLogic.nextId(line))
    }

    @Test fun equalRanksGoInArrivalOrder() {
        assertEquals(4L, StartQueueLogic.nextId(listOf(w(7, 40), w(4, 40), w(9, 40))))
    }

    @Test fun emptyLineHasNoNext() {
        assertEquals(0L, StartQueueLogic.nextId(emptyList()))
    }

    @Test fun slotIsFreeWithoutHolder() {
        assertTrue(StartQueueLogic.slotFree(0L, 0L, 1_000L, 5L))
    }

    @Test fun slotStaysTakenWhileHoldTimeRuns() {
        assertFalse(StartQueueLogic.slotFree(3L, 1_000L, StartQueueLogic.HOLD_MS, 1_000L + StartQueueLogic.HOLD_MS - 1))
    }

    @Test fun stuckJobFreesTheSlotAfterItsHoldTime() {
        assertTrue(StartQueueLogic.slotFree(3L, 1_000L, StartQueueLogic.HOLD_MS, 1_000L + StartQueueLogic.HOLD_MS))
    }

    @Test fun jobsWaitForHomeRowsUntilTheCap() {
        assertTrue(StartQueueLogic.homeKeepsWaiting(homeShown = false, waitedMs = 0L, weak = false))
        assertTrue(StartQueueLogic.homeKeepsWaiting(homeShown = false, waitedMs = StartQueueLogic.homeWaitMaxMs(false) - 1, weak = false))
        assertFalse(StartQueueLogic.homeKeepsWaiting(homeShown = false, waitedMs = StartQueueLogic.homeWaitMaxMs(false), weak = false))
    }

    @Test fun jobsStartAtOnceWhenHomeIsShown() {
        assertFalse(StartQueueLogic.homeKeepsWaiting(homeShown = true, waitedMs = 0L, weak = true))
        assertFalse(StartQueueLogic.homeKeepsWaiting(homeShown = true, waitedMs = 0L, weak = false))
    }

    @Test fun weakDevicesKeepTheTenMinuteCap() {
        assertEquals(10L * 60 * 1000, StartQueueLogic.homeWaitMaxMs(true))
        assertTrue(StartQueueLogic.homeWaitMaxMs(false) < StartQueueLogic.homeWaitMaxMs(true))
    }

    @Test fun settleIsShorterThanTheJobHold() {
        assertTrue(StartQueueLogic.SETTLE_MS < StartQueueLogic.HOLD_MS)
        assertTrue(StartQueueLogic.HOLD_MS < StartQueueLogic.HOLD_LONG_MS)
        assertEquals(3_000L, StartQueueLogic.QUIET_MS)
    }
}
