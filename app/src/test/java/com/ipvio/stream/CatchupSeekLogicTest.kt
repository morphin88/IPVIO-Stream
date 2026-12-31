package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** T-062: rewinding a catch-up channel finds the show and the offset inside it (pure, no Android). */
class CatchupSeekLogicTest {

    private fun show(title: String, start: Long, end: Long) = EpgEntry(title, "", start, end)

    @Test
    fun target_isStepBeforeNow() {
        assertEquals(970L, CatchupSeekLogic.target(1000L, 30L))
        assertEquals(999L, CatchupSeekLogic.target(1000L, 0L))   // a step of zero still moves one second
    }

    @Test
    fun pick_findsTheRunningShowAndTheOffset() {
        val list = listOf(show("A", 0, 1800), show("B", 1800, 3600), show("C", 3600, 5400))
        val p = CatchupSeekLogic.pick(list, 2000L)
        assertNotNull(p)
        assertEquals("B", p!!.show.title)
        assertEquals(200L, p.offsetSec)
    }

    @Test
    fun pick_goesBackIntoThePreviousShow() {
        val list = listOf(show("A", 0, 1800), show("B", 1800, 3600))
        // Now is 1810 and the step is 300 s: the target 1510 is in the previous show
        val p = CatchupSeekLogic.pick(list, CatchupSeekLogic.target(1810L, 300L))
        assertEquals("A", p!!.show.title)
        assertEquals(1510L, p.offsetSec)
    }

    @Test
    fun pick_endOfShowBelongsToTheNext_andGapsGiveNull() {
        val list = listOf(show("A", 0, 1800), show("B", 2000, 3600))
        assertNull(CatchupSeekLogic.pick(list, 1800L))
        assertEquals("B", CatchupSeekLogic.pick(list, 2000L)!!.show.title)
        assertNull(CatchupSeekLogic.pick(emptyList(), 100L))
    }

    /** T-725: jumps while the Live TV player shows the archive. The show runs from 1000 to 4000. */
    @Test
    fun jump_staysInTheShowOrLeavesIt() {
        val j = CatchupSeekLogic::jump
        assertEquals(CatchupSeekLogic.Jump.SEEK, j(1000, 500_000, 2000, true))
        assertEquals("the live edge", CatchupSeekLogic.Jump.LIVE, j(1000, 996_000, 2000, true))
        assertEquals("not yet on air", CatchupSeekLogic.Jump.LIVE, j(1000, 1_500_000, 2000, true))
        assertEquals(CatchupSeekLogic.Jump.PREVIOUS, j(1000, -4_000, 2000, true))
        assertEquals("no earlier show: its start", CatchupSeekLogic.Jump.SEEK, j(1000, -4_000, 2000, false))
    }

    @Test
    fun jump_backIntoTheEarlierShow_andTheDistanceToLive() {
        assertEquals(1_796_000L, CatchupSeekLogic.inPrevious(show("A", 0, 1800), 1800, -4_000))
        assertEquals("a gap between the shows: the end", 1_699_000L, CatchupSeekLogic.inPrevious(show("A", 0, 1700), 1800, -4_000))
        assertEquals(0L, CatchupSeekLogic.inPrevious(show("A", 1000, 1800), 1800, -900_000))
        assertEquals(500L, CatchupSeekLogic.behind(1000, 500_000, 2000)); assertEquals(0L, CatchupSeekLogic.behind(1000, 2_000_000, 2000))
    }

    @Test
    fun pick_ignoresBrokenEntries_andOverlapTakesTheLaterStart() {
        val list = listOf(show("bad", 500, 500), show("A", 0, 2000), show("B", 1000, 3000))
        assertEquals("B", CatchupSeekLogic.pick(list, 1500L)!!.show.title)
        assertEquals("A", CatchupSeekLogic.pick(list, 600L)!!.show.title)
    }
}
