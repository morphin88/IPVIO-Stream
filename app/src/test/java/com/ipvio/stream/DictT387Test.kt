package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-387: the texts of the shared quick settings panel, translated into every language (pattern of DictT247Test). */
class DictT387Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT387Nl, DictT387Ar, DictT387Pl, DictT387Zh, DictT387Pt, DictT387He, DictT387Uk)
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT387).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT387).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test fun keysAreUnique() {
        val keys = rows(DictT387).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT387).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT387) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT387)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT387Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Category order", I18nCore.translate("Sortierung der Kategorien", en))
        assertEquals("Volgorde van categorieën", I18nCore.translate("Sortierung der Kategorien", nl))
        assertEquals("Sortierung der Kategorien", I18nCore.translate("Sortierung der Kategorien", 0))
    }
}
