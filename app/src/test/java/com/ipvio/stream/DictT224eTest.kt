package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224e: every text of the playback tuning settings is translated into every language of the app (pattern of DictT153Test). */
class DictT224eTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224eNl, DictT224eAr, DictT224ePl, DictT224eZh, DictT224ePt, DictT224eHe, DictT224eUk)
    private val ph = Regex("""\{#?(\d)\}""")

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224e).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnRowHasTheGermanKeyAndOneTranslation() {
        columns.forEach { block ->
            rows(block).forEach { r ->
                assertEquals("row: " + r[0], 2, r.size)
                assertTrue("empty translation for: " + r[0], r[1].isNotBlank())
            }
        }
    }

    @Test
    fun everyColumnKeyExistsInTheMainBlock() {
        val main = rows(DictT224e).map { it[0] }.toSet()
        columns.forEach { block -> rows(block).forEach { r -> assertTrue("unknown key: " + r[0], r[0] in main) } }
    }

    @Test
    fun everyKeyHasOneRowInEveryColumnBlock() {
        val keys = rows(DictT224e).map { it[0] }
        columns.forEach { block -> assertEquals(keys, rows(block).map { it[0] }) }
    }

    @Test
    fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT224e) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val de = ph.findAll(r[0]).map { it.groupValues[1] }.toSet()
            r.drop(1).forEach { assertEquals("placeholders in: " + r[0] + " | " + it, de, ph.findAll(it).map { m -> m.groupValues[1] }.toSet()) }
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224e).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheCode() {
        // Lang.tr finds a row only by the exact German text, as written in LiveTab.kt
        val keys = rows(DictT224e).map { it[0] }.toSet()
        listOf(
            "Einen Sender lange berühren und „Zu Favoriten“ wählen.",
            "In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.",
            "“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen"
        ).forEach { assertTrue("missing key: $it", it in keys) }
        assertEquals(3, keys.size)
    }
}
