package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-391: the texts of search, TV guide, windows and PIN pad, translated into every language (pattern of DictT247Test). */
class DictT391Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT391Nl, DictT391Ar, DictT391Pl, DictT391Zh, DictT391Pt, DictT391He, DictT391Uk)
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT391).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT391).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test fun keysAreUnique() {
        val keys = rows(DictT391).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT391).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT391) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT391)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT391Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("New search", I18nCore.translate("Neue Suche", en))
        assertEquals("Nieuwe zoekopdracht", I18nCore.translate("Neue Suche", nl))
        assertEquals("Neue Suche", I18nCore.translate("Neue Suche", 0))
    }
}
