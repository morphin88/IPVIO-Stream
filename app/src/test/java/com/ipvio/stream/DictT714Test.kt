package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-714 (B-1124, B-1125): texts of the technical window keys, the button position and the colour designs. */
class DictT714Test {
    private val rows = DictT714.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun newDesignsBackgroundsAndActionsHaveTexts() {
        val keys = rows.map { it[0] }.toSet()
        Look.DESIGNS.takeLast(8).forEach { assertTrue(it.name, it.name in keys) }
        Look.BGS.drop(15).forEach { assertTrue(it.name, it.name in keys) }
        for (a in listOf(ColourKeyLogic.Action.PLAYER_INFO, ColourKeyLogic.Action.PLAYER_INFO_STAY)) assertTrue(a.de, a.de in keys)
    }
}
