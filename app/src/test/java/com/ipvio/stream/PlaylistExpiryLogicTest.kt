package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-210: playlist end date, reminder steps and day arithmetic (pure, no Android). */
class PlaylistExpiryLogicTest {
    private val L = PlaylistExpiryLogic
    private val hour = 3_600_000L

    @Test fun epochDay_countsFromTheStartOf1970() {
        assertEquals(0L, L.epochDay(1970, 0, 1))
        assertEquals(1L, L.epochDay(1970, 0, 2))
    }

    @Test fun addDays_movesByWholeDays() {
        val d = L.epochDay(2026, 11, 10)
        assertEquals(L.epochDay(2026, 11, 17), L.addDays(d, 7))
        assertEquals(L.epochDay(2026, 11, 9), L.addDays(d, -1))
    }

    @Test fun addMonths_endOfMonthRulesApply() {
        // 31 January + 1 month = 28 February (2027 is not a leap year)
        assertEquals(L.epochDay(2027, 1, 28), L.addMonths(L.epochDay(2027, 0, 31), 1))
        // 29 January 2028 + 1 month = 29 February 2028 (leap year)
        assertEquals(L.epochDay(2028, 1, 29), L.addMonths(L.epochDay(2028, 0, 29), 1))
        assertEquals(L.epochDay(2027, 11, 10), L.addMonths(L.epochDay(2026, 11, 10), 12))
    }

    @Test fun dayOf_usesTheLocalZoneOffset() {
        // 00:30 UTC on day 5 in a zone at UTC+1 is already day 5 locally; 23:30 UTC in UTC+2 is day 6 locally
        assertEquals(5L, L.dayOf(5 * L.DAY_MS + 30 * 60_000L, hour))
        assertEquals(6L, L.dayOf(5 * L.DAY_MS + 23 * hour + 30 * 60_000L, 2 * hour))
    }

    @Test fun daysLeft_isNegativeAfterTheEnd() {
        val today = L.epochDay(2026, 11, 10)
        assertEquals(7L, L.daysLeft(L.epochDay(2026, 11, 17), today))
        assertEquals(-2L, L.daysLeft(L.epochDay(2026, 11, 8), today))
    }

    @Test fun step_mapsTheDaysToTheReminderSteps() {
        assertEquals(-1, L.step(-1))
        assertEquals(-1, L.step(-30))
        assertEquals(0, L.step(0))
        assertEquals(1, L.step(1))
        assertEquals(7, L.step(2))
        assertEquals(7, L.step(7))
        assertNull(L.step(8))
        assertNull(L.step(400))
    }

    @Test fun due_firesOnlyWhenTheStepIsCloser() {
        assertTrue(L.due(7, L.NONE))      // first reminder within a week
        assertFalse(L.due(6, 7))          // same step again: no repeat
        assertTrue(L.due(1, 7))           // one day left after the week reminder
        assertFalse(L.due(1, 1))          // not again
        assertTrue(L.due(0, 1))           // ends today
        assertTrue(L.due(-1, 0))          // ended after the day-of reminder
        assertFalse(L.due(-3, -1))        // ended reminder not repeated
        assertFalse(L.due(9, L.NONE))     // more than a week away: nothing
    }

    @Test fun due_aNewerDateStartsAgainAtTheFirstStep() {
        // A date set later on resets the stored step to NONE (see PlaylistExpiry.set): the first step is sent again
        assertTrue(L.due(5, L.NONE))
    }

    @Test fun valid_rejectsEmptyAndAbsurdDays() {
        assertFalse(L.valid(0L))
        assertFalse(L.valid(-5L))
        assertTrue(L.valid(L.epochDay(2026, 11, 10)))
    }
}
