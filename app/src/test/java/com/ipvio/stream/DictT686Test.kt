package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-686: the preload switch in every language. */
class DictT686Test {
    private val rows = DictT686.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        assertEquals(3, rows.size)
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
