package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderAlarmLogicTest {
    private val now = 10_000L
    private fun r(start: Long, end: Long = start + 3600) = Reminder("c", "Channel", "Show $start", start, end)

    @Test fun inFrontADueReminderIsNotAskedAgainAtOnce() {
        assertEquals(now + 60, ReminderAlarmLogic.next(listOf(r(now - 5)), now, 0L, inFront = true))
    }

    @Test fun anEarlierFutureReminderStillComesInTime() {
        assertEquals(now + 20, ReminderAlarmLogic.next(listOf(r(now - 5), r(now + 20)), now, 0L, inFront = true))
    }

    @Test fun otherwiseAsBefore() {
        assertEquals(now, ReminderAlarmLogic.next(listOf(r(now - 5)), now, 0L, inFront = false))
        assertEquals(now + 500, ReminderAlarmLogic.next(listOf(r(now + 800)), now, 300L, inFront = true))
        assertNull(ReminderAlarmLogic.next(emptyList(), now, 0L, inFront = true))
    }
}
