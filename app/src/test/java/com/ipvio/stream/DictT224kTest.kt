package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224k: the touch hint of the sports alert is translated into every language of the app (pattern of DictT224fTest). */
class DictT224kTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224kNl, DictT224kAr, DictT224kPl, DictT224kZh, DictT224kPt, DictT224kHe, DictT224kUk)

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224k).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT224k).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224k).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeyIsExactlyTheTextOfTheCode() {
        // Lang.tr finds a row only by the exact German text, as written in SportTouchLogic.kt
        assertEquals(listOf("Tippen: zum Spiel"), rows(DictT224k).map { it[0] })
    }
}
