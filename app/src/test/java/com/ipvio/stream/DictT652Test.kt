package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-652: the texts of "Clean up titles" in every language. */
class DictT652Test {
    private val rows = DictT652.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
