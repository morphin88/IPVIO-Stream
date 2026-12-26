package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-637: the texts of the per-category sort button in every language. */
class DictT637Test {
    private val rows = DictT637.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun lookupInEnglish() {
        I18nCore.load(DictT637)
        val en = I18nCore.CODES.indexOf("en")
        assertEquals("This category", I18nCore.translate("Diese Kategorie", en))
        assertEquals("Like everywhere", I18nCore.translate("Wie überall", en))
    }
}
