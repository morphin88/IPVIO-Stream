package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-656: the new tab name and the corrected trailer texts in every language. */
class DictT656Test {
    private val rows = DictT656.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theTrailerTextsNameTheXtreamException() {
        val trailer = rows.filter { it[0].startsWith("Auf der") }
        assertEquals(2, trailer.size)
        trailer.forEach { r -> r.forEach { assertTrue(it, it.contains("Xtream") && it.contains("YouTube") && it.contains("TMDB")) } }
    }
}
