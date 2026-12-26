package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-375: the texts of the quick menu hints are translated into every language (pattern of DictT343Test). */
class DictT375Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test
    fun everyRowHasAllSixteenLanguages() {
        rows(DictT375).forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheScreen() {
        val code = java.io.File("src/main/java/com/ipvio/stream/CategoriesScreen.kt").takeIf { it.exists() }?.readText() ?: error("source not found")
        rows(DictT375).forEach { r -> assertTrue("not in CategoriesScreen: " + r[0], code.contains(r[0])) }
    }
}
