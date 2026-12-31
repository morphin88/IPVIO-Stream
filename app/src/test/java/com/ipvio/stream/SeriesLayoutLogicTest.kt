package com.ipvio.stream

import com.ipvio.stream.SeriesLayoutLogic.Press
import com.ipvio.stream.SeriesLayoutLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-717 (B-1128): the three layouts of the series page on TV. */
class SeriesLayoutLogicTest {
    private val L = SeriesLayoutLogic

    @Test fun withoutAChoiceNothingChanges() {
        assertEquals(L.COLUMNS, L.sanitize(0))
        for (bad in listOf(-1, 3, 99)) assertEquals(L.COLUMNS, L.sanitize(bad))
        assertFalse(L.ownPage(L.COLUMNS, series = true, touch = false))
    }

    @Test fun onlyASeriesPageOnTvChanges() {
        for (l in listOf(L.CLASSIC, L.CARDS)) {
            assertEquals(l, L.of(l, series = true, touch = false, embedded = false))
            assertEquals(L.COLUMNS, L.of(l, series = false, touch = false, embedded = false))
            assertEquals(L.COLUMNS, L.of(l, series = true, touch = true, embedded = false))
            assertEquals(L.COLUMNS, L.of(l, series = true, touch = false, embedded = true))
            assertTrue(L.ownPage(l, series = true, touch = false))
            assertFalse(L.ownPage(l, series = false, touch = false))
            assertFalse(L.ownPage(l, series = true, touch = true))
        }
    }

    private fun step(k: Press, card: Int = 1, tabs: Boolean = true) = L.step(k, card, 10, tabs)

    @Test fun upLeadsToTheSeasonTabsAndDownToTheCast() {
        assertEquals(Step.TABS, step(Press.UP)); assertEquals(Step.MOVE, step(Press.DOWN))
        assertEquals("one season: the buttons are above", Step.MOVE, step(Press.UP, tabs = false))
    }

    @Test fun leftOnTheFirstCardLeadsToTheButtonsAndTheLastCardIsTheEnd() {
        assertEquals(Step.BUTTONS, step(Press.BACKWARD, card = 0)); assertEquals(Step.MOVE, step(Press.BACKWARD, card = 3))
        assertEquals(Step.MOVE, step(Press.FORWARD, card = 8)); assertEquals(Step.STAY, step(Press.FORWARD, card = 9))
    }

    @Test fun everyTextHasAllLanguages() {
        val rows = DictT717.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
