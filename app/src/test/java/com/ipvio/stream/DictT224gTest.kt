package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224g: the touch hint of the episode list is translated into every language of the app (pattern of DictT224fTest). */
class DictT224gTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224gNl, DictT224gAr, DictT224gPl, DictT224gZh, DictT224gPt, DictT224gHe, DictT224gUk)

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224g).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT224g).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224g).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeyIsExactlyTheTextOfTheCode() {
        // Lang.tr finds a row only by the exact German text, as written in DetailScreen.kt
        assertEquals(listOf("Folge lange berühren = gesehen oder Download"), rows(DictT224g).map { it[0] })
    }
}
