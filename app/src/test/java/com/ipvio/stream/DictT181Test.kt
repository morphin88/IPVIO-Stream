package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-181 (issue #284): the playback options button of the detail page has an English label and a translation in every language. */
class DictT181Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns = listOf(DictT181Nl, DictT181Ar, DictT181Pl, DictT181Zh, DictT181Pt, DictT181He)

    @Test
    fun theTwoDetailPillKeysHaveARow() {
        val keys = rows(DictT181).map { it[0] }
        assertTrue("Wiedergabe-Optionen" in keys)
        assertTrue("Optionen ausblenden" in keys)
    }

    @Test
    fun englishLabelsAreEnglishAndNotGerman() {
        val en = rows(DictT181).associate { it[0] to it[1] }
        assertEquals("Playback options", en["Wiedergabe-Optionen"])
        assertEquals("Hide options", en["Optionen ausblenden"])
        en.forEach { (key, text) ->
            assertTrue("English text equals the German key: $key", text != key)
            assertFalse("German word in English text: $text", Regex("[äöüßÄÖÜ]|Optionen|Wiedergabe|ausblenden").containsMatchIn(text))
        }
    }

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT181).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnBlockCoversEveryKeyOnce() {
        val keys = rows(DictT181).map { it[0] }
        columns.forEach { block ->
            val r = rows(block)
            assertEquals(keys, r.map { it[0] })
            r.forEach { assertTrue("bad row: " + it[0], it.size == 2 && it[1].isNotBlank()) }
        }
    }
}
