package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class GuideWindowLogicTest {
    private val day = 1_700_000_000L - Math.floorMod(1_700_000_000L, 86_400L)

    @Test fun anchorIsStartOfCurrentHalfHour() {
        val now = day + 18 * 3600 + 8 * 60 // 18:08
        assertEquals(day + 18 * 3600, GuideWindowLogic.nowAnchor(now, 0L, Long.MAX_VALUE))
    }

    @Test fun anchorInSecondHalfOfHour() {
        val now = day + 18 * 3600 + 47 * 60 // 18:47
        assertEquals(day + 18 * 3600 + 30 * 60, GuideWindowLogic.nowAnchor(now, 0L, Long.MAX_VALUE))
    }

    @Test fun anchorExactlyOnHalfHourStaysThere() {
        val now = day + 18 * 3600 + 30 * 60
        assertEquals(now, GuideWindowLogic.nowAnchor(now, 0L, Long.MAX_VALUE))
    }

    @Test fun anchorIsSameForEveryChannel() {
        val now = day + 18 * 3600 + 8 * 60
        val a = GuideWindowLogic.nowAnchor(now, 0L, Long.MAX_VALUE)
        repeat(5) { assertEquals(a, GuideWindowLogic.nowAnchor(now, 0L, Long.MAX_VALUE)) }
    }

    @Test fun anchorRespectsLimits() {
        val now = day + 18 * 3600 + 8 * 60
        assertEquals(day + 19 * 3600, GuideWindowLogic.nowAnchor(now, day + 19 * 3600, day + 20 * 3600))
        assertEquals(day + 17 * 3600, GuideWindowLogic.nowAnchor(now, 0L, day + 17 * 3600))
    }

    @Test fun labelOfShowStartedBeforeWindowMovesToWindowStart() {
        val win = day + 18 * 3600
        assertEquals(30L, GuideWindowLogic.labelShiftMin(win, day + 17 * 3600 + 1800, day + 20 * 3600 + 1800))
    }

    @Test fun labelOfShowInsideWindowStays() {
        val win = day + 18 * 3600
        assertEquals(0L, GuideWindowLogic.labelShiftMin(win, win, win + 3600))
        assertEquals(0L, GuideWindowLogic.labelShiftMin(win, win + 1800, win + 3600))
    }

    @Test fun labelKeepsRoomBeforeShowEnds() {
        val win = day + 18 * 3600
        // 17:00–18:10: only 10 minutes visible, the text keeps 20 minutes of the show → shift 50, not 60
        assertEquals(50L, GuideWindowLogic.labelShiftMin(win, day + 17 * 3600, day + 18 * 3600 + 600))
    }

    @Test fun labelOfBrokenEntryStays() {
        assertEquals(0L, GuideWindowLogic.labelShiftMin(day + 18 * 3600, day + 17 * 3600, day + 17 * 3600))
    }

    @Test fun runningShowKeepsWindowAtNow() {
        val now = day + 18 * 3600 + 30 * 60 // 18:30, film 17:30–20:30
        val start = GuideWindowLogic.startForShow(day + 17 * 3600 + 1800, day + 20 * 3600 + 1800, now, 150, 0L, Long.MAX_VALUE)
        assertEquals(day + 18 * 3600 + 30 * 60, start)
    }

    @Test fun runningNewsAt1840StaysAt1830() {
        val now = day + 18 * 3600 + 40 * 60 // ABC NEWS 18:00–19:30
        assertEquals(day + 18 * 3600 + 30 * 60, GuideWindowLogic.startForShow(day + 18 * 3600, day + 19 * 3600 + 1800, now, 150, 0L, Long.MAX_VALUE))
    }

    @Test fun laterShowIsCentredAsBefore() {
        val now = day + 18 * 3600 + 40 * 60
        val s = day + 19 * 3600 + 1800
        val e = day + 20 * 3600
        // centre 19:45 minus half of 150 min = 18:30
        assertEquals(day + 18 * 3600 + 30 * 60, GuideWindowLogic.startForShow(s, e, now, 150, 0L, Long.MAX_VALUE))
    }

    @Test fun startForShowRespectsLimits() {
        val now = day + 18 * 3600
        assertEquals(day + 17 * 3600, GuideWindowLogic.startForShow(day + 10 * 3600, day + 11 * 3600, now, 150, day + 17 * 3600, day + 30 * 3600))
    }

    @Test fun leftFromShowAtWindowEdgeGoesToChannel() {
        val win = day + 18 * 3600 + 1800
        assertEquals(true, GuideWindowLogic.leftGoesToChannel(day + 17 * 3600 + 1800, win)) // started before the window
        assertEquals(true, GuideWindowLogic.leftGoesToChannel(win, win))                      // starts exactly at the edge
    }

    @Test fun leftFromLaterShowGoesToPreviousShow() {
        val win = day + 18 * 3600 + 1800
        assertEquals(false, GuideWindowLogic.leftGoesToChannel(day + 19 * 3600, win))
    }

    @Test fun nearestFirstGivesTheOrderOfSortingByDistance() {
        for (size in listOf(0, 1, 2, 7, 50)) for (idx in 0 until maxOf(size, 1)) for (count in listOf(0, 1, 5, 17, 100)) {
            val expected = (0 until size).sortedBy { kotlin.math.abs(it - idx) }.take(count)
            assertEquals("size $size idx $idx count $count", expected, GuideWindowLogic.nearestFirst(size, idx, count))
        }
    }

    @Test fun preloadStepsKeepTheOrderAndLoadTheScreenFirstEightAtATime() {
        val order = (0 until 80).toList()
        val steps = GuideWindowLogic.preloadSteps(order, 7)
        assertEquals(order, steps.flatten())
        assertEquals(listOf(8, 6), steps.take(2).map { it.size })
        assertEquals(3, steps[2].size)
        assertEquals(listOf(listOf(1, 2)), GuideWindowLogic.preloadSteps(listOf(1, 2), 7))
    }
}
