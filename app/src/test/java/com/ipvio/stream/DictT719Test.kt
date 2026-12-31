package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-719 (B-1131): texts of the switch for the larger read-ahead. */
class DictT719Test {
    private val rows = DictT719.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        assertEquals(3, rows.size)
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theSettingsSearchNameHasItsText() {
        val names = SETTING_HITS.map { it.label }.filter { label -> rows.any { it[0] == label } }
        assertEquals(1, names.size)
    }
}
