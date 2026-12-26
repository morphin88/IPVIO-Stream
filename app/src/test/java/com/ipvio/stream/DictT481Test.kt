package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-481: the help texts are translated into every language (pattern of DictT379Test). */
class DictT481Test {
    private val rows = DictT481.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllSixteenLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun helpTextsAreTranslated() {
        I18nCore.load(DictT481)
        assertEquals("Help", I18nCore.translate("Hilfe", 1))
        assertEquals("Help on your phone", I18nCore.translate("Hilfe am Handy", 1))
    }
}
