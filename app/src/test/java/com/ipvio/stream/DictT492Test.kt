package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-492: every new text exists in every language. */
class DictT492Test {
    private val rows = DictT492.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllSixteenLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theServiceNameStaysInTheSpokenText() {
        I18nCore.load(DictT492)
        for (li in 1 until I18nCore.CODES.size) assertTrue(I18nCore.translate("Schlüssel löschen: {0}", li).contains("{0}"))
    }
}
