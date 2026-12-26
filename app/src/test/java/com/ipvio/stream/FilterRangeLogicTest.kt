package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterRangeLogicTest {
    private val now = 2026
    private fun label(from: Int, to: Int) = FilterRangeLogic.label(from, to, "From", "To")

    @Test fun twentyTwentyToTwentyFourIsThePeriodKeyAndTwoSteps() {
        var (from, to) = FilterRangeLogic.PERIODS.first { it.first == "2020s" }.second
        repeat(2) { to = FilterRangeLogic.step(to, from, -1, now) }
        assertEquals(2020 to 2024, from to to)
        assertEquals("2020 – 2024", label(from, to))
    }

    @Test fun periodsAndSingleYearsKeepTheirLabels() {
        assertEquals("1990s", label(1990, 1999))
        assertEquals("2023", label(2023, 2023))
        assertEquals("From 2001", label(2001, 0))
        assertEquals("To 2001", label(0, 2001))
        assertEquals("Alle Jahre", label(0, 0))
        assertEquals(listOf(2026, 2025, 2024, 2023, 2022, 2021), FilterRangeLogic.singleYears(now))
    }

    @Test fun openEndsStartAtTheCurrentYearAndOpenAgainPastTheLimits() {
        assertEquals(now, FilterRangeLogic.step(0, 0, -1, now))
        assertEquals(2010, FilterRangeLogic.step(0, 2010, 1, now))
        assertEquals(0, FilterRangeLogic.step(now, 0, 1, now))
        assertEquals(0, FilterRangeLogic.step(FilterRangeLogic.MIN_YEAR, 0, -1, now))
    }

    @Test fun theEndsNeverCross() {
        assertEquals(2022 to 2022, FilterRangeLogic.withFrom(2022, 2010))
        assertEquals(2005 to 2005, FilterRangeLogic.withTo(2010, 2005))
        assertEquals(2022 to 0, FilterRangeLogic.withFrom(2022, 0))
    }

    @Test fun heldKeysRunFaster() {
        assertEquals(1, FilterRangeLogic.stepSize(0))
        assertEquals(5, FilterRangeLogic.stepSize(6))
        assertEquals(10, FilterRangeLogic.stepSize(30))
    }

    @Test fun aTitleWithoutAYearFailsEveryLimit() {
        assertTrue(FilterRangeLogic.inRange(0, 0, 0))
        assertFalse(FilterRangeLogic.inRange(1990, 1999, 0))
        assertTrue(FilterRangeLogic.inRange(1990, 1999, 1999))
        assertFalse(FilterRangeLogic.inRange(0, 1989, 1990))
    }
}
