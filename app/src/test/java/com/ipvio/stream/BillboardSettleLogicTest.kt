package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillboardSettleLogicTest {
    /** Focus events (time in ms, title id) -> title shown at [now]; plays the `collectLatest { delay(waitMs) ... }` of the home screen. */
    private fun shownAt(events: List<Pair<Long, String?>>, now: Long, start: String? = null, settleOn: Boolean = true): String? {
        var shown = start
        var pending: Pair<Long, String?>? = null   // due time, id
        for ((t, id) in events) {
            if (t > now) break
            pending?.let { (due, pid) -> if (due <= t) shown = pid }   // the wait ran out before this event
            pending = null                                              // a new focus event cancels the wait
            val w = BillboardSettleLogic.waitMs(shown, id, settleOn)
            if (w == 0L) shown = id else if (w > 0L) pending = (t + w) to id
        }
        pending?.let { (due, pid) -> if (due <= now) shown = pid }
        return shown
    }

    @Test fun singleStepChangesAfterTheRest() {
        val ev = listOf(0L to "a", 1000L to "b")
        assertEquals("a", shownAt(ev, 1299, start = "a"))
        assertEquals("b", shownAt(ev, 1300, start = "a"))
    }

    @Test fun fastSequenceKeepsTheOldTitleUntilTheLastOneRests() {
        val ev = listOf(0L to "a", 1000L to "b", 1200L to "c", 1400L to "d", 1600L to "e")
        assertEquals("a", shownAt(ev, 1899, start = "a"))
        assertEquals("e", shownAt(ev, 1900, start = "a"))
    }

    @Test fun heldKeyNeverChangesTheBillboardUntilRelease() {
        // one step every 100 ms for 3 s
        val ev = (0..30).map { (1000L + it * 100L) to "t$it" }
        assertEquals("a", shownAt(ev, 4000, start = "a"))
        assertEquals("t30", shownAt(ev, 4300, start = "a"))
    }

    @Test fun returnToTheShownTitleWithin300msChangesNothing() {
        val ev = listOf(1000L to "b", 1150L to "a")
        assertEquals("a", shownAt(ev, 5000, start = "a"))
        assertEquals(BillboardSettleLogic.NO_CHANGE, BillboardSettleLogic.waitMs("a", "a"))
    }

    @Test fun firstTitleShowsAtOnce() {
        assertEquals(0L, BillboardSettleLogic.waitMs(null, "a"))
        assertNull(shownAt(emptyList(), 100))
        assertEquals("a", shownAt(listOf(0L to "a"), 0))
    }

    @Test fun restSwitchedOffFollowsEveryStep() {
        val ev = listOf(0L to "a", 100L to "b", 150L to "c")
        assertEquals("b", shownAt(ev, 120, start = "a", settleOn = false))
        assertEquals("c", shownAt(ev, 150, start = "a", settleOn = false))
    }

    @Test fun waitIsThreeHundredMilliseconds() {
        assertEquals(300L, BillboardSettleLogic.SETTLE_MS)
        assertEquals(300L, BillboardSettleLogic.waitMs("a", "b"))
    }

    @Test fun motionOffMeansNoFade() {
        assertEquals(0, BillboardSettleLogic.fadeMs(0, 600))
        assertEquals(600, BillboardSettleLogic.fadeMs(1, 600))
        assertEquals(450, BillboardSettleLogic.fadeMs(2, 450))
    }

    @Test fun longRestWaitsSevenHundredMilliseconds() {
        assertEquals(700L, BillboardSettleLogic.SETTLE_LONG_MS)
        assertEquals(700L, BillboardSettleLogic.waitMs("a", "b", longRest = true))
        assertEquals(300L, BillboardSettleLogic.waitMs("a", "b", longRest = false))
        // the first title and "no rest" still switch at once, an unchanged title still changes nothing
        assertEquals(0L, BillboardSettleLogic.waitMs(null, "b", longRest = true))
        assertEquals(0L, BillboardSettleLogic.waitMs("a", "b", settleOn = false, longRest = true))
        assertEquals(BillboardSettleLogic.NO_CHANGE, BillboardSettleLogic.waitMs("a", "a", longRest = true))
    }
}
