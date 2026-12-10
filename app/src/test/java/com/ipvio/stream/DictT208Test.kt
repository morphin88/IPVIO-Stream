package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-208: the texts of the issue pass (start channel, subscription end, aspect mode, Drive backup and recordings) in every language. */
class DictT208Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val ph = Regex("""\{#?(\d)\}""")
    private val columns = listOf(DictT208Nl, DictT208Ar, DictT208Pl, DictT208Zh, DictT208Pt, DictT208He)

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT208).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnBlockCoversEveryKeyOnceWithTwoParts() {
        val keys = rows(DictT208).map { it[0] }
        for (c in columns) {
            val r = rows(c)
            assertEquals(keys, r.map { it[0] })
            r.forEach { assertEquals("row: " + it[0], 2, it.size); assertTrue(it[1].isNotBlank()) }
        }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT208) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val de = ph.findAll(r[0]).map { it.groupValues[1] }.toSet()
            r.drop(1).forEach { assertEquals("placeholders in: " + r[0] + " | " + it, de, ph.findAll(it).map { m -> m.groupValues[1] }.toSet()) }
        }
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT208).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ]").containsMatchIn(r[1])) }
    }

    @Test fun theEnglishLabelsOfTheMenuEntriesAreRight() {
        val en = rows(DictT208).associate { it[0] to it[1] }
        assertEquals("Set as start channel", en["Als Startsender festlegen"])
        assertEquals("Remove start channel", en["Startsender entfernen"])
        assertEquals("Original size", en["Originalgröße"])
    }

    @Test fun theKeysAreExactlyTheTextsOfTheCode() {
        // Lang.tr finds a row only by the exact German text: these keys are copied from LiveTab, SettingsHub, DriveUi and LiveSettingsUi
        val keys = rows(DictT208).map { it[0] }.toSet()
        listOf("Als Startsender festlegen", "Startsender entfernen", "Startsender: {0}", "Abo bis {0} (noch {1} Tage)", "Abo abgelaufen",
            "Abo ohne Ablaufdatum", "Originalgröße", "Täglich automatisch sichern", "Aufnahmen in Google Drive kopieren", "In Drive kopieren", "In Drive")
            .forEach { assertTrue("missing key: $it", it in keys) }
    }
}
