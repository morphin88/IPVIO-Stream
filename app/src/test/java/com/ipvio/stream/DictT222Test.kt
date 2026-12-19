package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-222: every text of the playback tuning settings is translated into every language of the app (pattern of DictT153Test). */
class DictT222Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT222Nl, DictT222Ar, DictT222Pl, DictT222Zh, DictT222Pt, DictT222He)
    private val ph = Regex("""\{#?(\d)\}""")

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT222).forEach { r ->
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
        val main = rows(DictT222).map { it[0] }.toSet()
        columns.forEach { block -> rows(block).forEach { r -> assertTrue("unknown key: " + r[0], r[0] in main) } }
    }

    @Test
    fun everyKeyHasOneRowInEveryColumnBlock() {
        val keys = rows(DictT222).map { it[0] }
        columns.forEach { block -> assertEquals(keys, rows(block).map { it[0] }) }
    }

    @Test
    fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT222) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val de = ph.findAll(r[0]).map { it.groupValues[1] }.toSet()
            r.drop(1).forEach { assertEquals("placeholders in: " + r[0] + " | " + it, de, ph.findAll(it).map { m -> m.groupValues[1] }.toSet()) }
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT222).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheCode() {
        // Lang.tr finds a row only by the exact German text: copied from SettingsHub (tab "Network and frame rate"),
        // SettingsExtra (SourceSettingsSection) and the retry messages in PlayerScreen
        val keys = rows(DictT222).map { it[0] }.toSet()
        listOf(
            "Automatische Neuversuche", "Weniger – schneller aufgeben", "Mehr – länger versuchen",
            "Live-Vorschau auf der Startseite", "Live TV: bei Ruckeln andere Qualität",
            "Verbindung unterbrochen – neuer Versuch ({#0}/{#1})", "Verbindung hängt – neuer Versuch ({#0}/{#1})"
        ).forEach { assertTrue("missing key: $it", it in keys) }
        assertEquals(10, keys.size)
    }
}
