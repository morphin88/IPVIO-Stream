package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-707 (#616, B-1117): planned recordings. */
class PlannedRecLogicTest {
    private val now = 1_000_000L
    private fun e(ch: String, start: Long, end: Long, before: Int = 2, after: Int = 3, state: PlannedRecLogic.State = PlannedRecLogic.State.PLANNED) =
        PlannedRecLogic.Entry(ch, "Channel $ch", "Show", start, end, before, after, "v1:x", state)

    @Test fun startsWithLeadAndStopsAfterTheExtraTime() {
        val x = e("a", now + 600, now + 4200)
        assertEquals(now + 480, x.begin)
        assertEquals(now + 4380, x.until)
        assertTrue(PlannedRecLogic.due(listOf(x), now + 400).isEmpty())
        assertEquals(listOf(x), PlannedRecLogic.due(listOf(x), x.begin - PlannedRecLogic.LEAD_SEC))
        assertEquals(listOf(x), PlannedRecLogic.due(listOf(x), x.until - 1))
        assertTrue(PlannedRecLogic.due(listOf(x), x.until).isEmpty())
        assertEquals(x.begin - PlannedRecLogic.LEAD_SEC, PlannedRecLogic.nextAlarm(listOf(x), now))
        assertEquals(now + 505, PlannedRecLogic.nextAlarm(listOf(x), now + 500))
        assertNull(PlannedRecLogic.nextAlarm(emptyList(), now))
    }

    @Test fun onlyFutureShows() {
        assertTrue(PlannedRecLogic.canPlan(now + 60, now))
        assertFalse(PlannedRecLogic.canPlan(now - 60, now))
    }

    @Test fun overlapsAreFound() {
        val a = e("a", now + 3600, now + 7200)
        assertEquals(listOf(a), PlannedRecLogic.overlapping(listOf(a), e("b", now + 7200, now + 9000)))
        assertTrue(PlannedRecLogic.overlapping(listOf(a), e("b", now + 8000, now + 9000)).isEmpty())
        assertTrue(PlannedRecLogic.overlapping(listOf(a), a).isEmpty())
        assertTrue(PlannedRecLogic.overlapping(listOf(a.copy(state = PlannedRecLogic.State.MISSED)), e("b", now + 4000, now + 5000)).isEmpty())
    }

    @Test fun passedEntriesBecomeMissedAndAreDroppedLater() {
        val old = e("a", now - 7200, now - 3600)
        assertEquals(PlannedRecLogic.State.MISSED, PlannedRecLogic.tidy(listOf(old), now).single().state)
        assertTrue(PlannedRecLogic.tidy(listOf(old), now + PlannedRecLogic.KEEP_SEC).isEmpty())
        assertTrue(PlannedRecLogic.tidy(listOf(old.copy(state = PlannedRecLogic.State.STARTED)), now).isEmpty())
    }

    @Test fun addReplacesTheSameShowAndSorts() {
        val later = e("a", now + 9000, now + 9900)
        val sooner = e("b", now + 100, now + 200)
        val list = PlannedRecLogic.add(PlannedRecLogic.add(PlannedRecLogic.add(emptyList(), later), sooner), later.copy(after = 10))
        assertEquals(listOf("b", "a"), list.map { it.chId })
        assertEquals(10, list[1].after)
    }

    @Test fun storedTextRoundTrip() {
        val list = listOf(e("a", now + 1, now + 2), e("b", now + 3, now + 4, state = PlannedRecLogic.State.FAILED))
        assertEquals(list, PlannedRecLogic.decode(PlannedRecLogic.encode(list) + "\nbroken"))
    }
}
