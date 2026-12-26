package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-649: the texts of the channel search filters in every language. */
class DictT649Test {
    private val rows = DictT649.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun lookupInEnglish() {
        I18nCore.load(DictT649)
        assertEquals("Categories only", I18nCore.translate("Nur Kategorien", I18nCore.CODES.indexOf("en")))
    }
}
