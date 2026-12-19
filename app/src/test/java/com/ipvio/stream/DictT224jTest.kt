package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224j: the touch hints of the settings are translated into every language of the app (pattern of DictT224gTest). */
class DictT224jTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224jNl, DictT224jAr, DictT224jPl, DictT224jZh, DictT224jPt, DictT224jHe, DictT224jUk)

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224j).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT224j).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224j).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeysAreExactlyTheTouchTextsOfTheCode() {
        assertEquals(SettingsTouchLogic.TOUCH_HINTS.values.toList(), rows(DictT224j).map { it[0] })
    }
}
