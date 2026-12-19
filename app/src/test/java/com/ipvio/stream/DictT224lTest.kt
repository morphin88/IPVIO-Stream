package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224l: the new touch texts are translated into every language of the app (pattern of DictT224kTest). */
class DictT224lTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224lNl, DictT224lAr, DictT224lPl, DictT224lZh, DictT224lPt, DictT224lHe, DictT224lUk)

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224l).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT224l).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224l).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheCode() {
        val keys = rows(DictT224l).map { it[0] }
        assertTrue(keys.contains(RestTouchLogic.donateQrKey(true)))
        assertTrue(keys.contains(RestTouchLogic.layoutHintKey(true, "")))
        assertTrue(keys.contains(RestTouchLogic.menuHintKey(true, "")))
        assertTrue(keys.contains("Keine App zum Öffnen des Links gefunden"))
        assertEquals(4, keys.size)
    }
}
