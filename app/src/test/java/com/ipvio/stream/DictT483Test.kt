package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-483: the series label of the search has its own key, in every language. */
class DictT483Test {
    private val rows = DictT483.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllSixteenLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun seriesInTheSearchIsNotTheSportsStreak() {
        I18nCore.load(DictJ, DictT483)
        assertEquals("Series", I18nCore.translate("TV-Serie", 1))
        assertEquals("Streak", I18nCore.translate("Serie", 1))
    }
}
