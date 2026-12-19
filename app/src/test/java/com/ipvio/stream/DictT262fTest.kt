package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-262f: the rows of the Sports Hub Favorites, Channels, reminder and "Hide results" texts, translated into every language (pattern of DictT247Test). */
class DictT262fTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT262fNl, DictT262fAr, DictT262fPl, DictT262fZh, DictT262fPt, DictT262fHe, DictT262fUk)
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT262f).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT262f).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test fun keysAreUnique() {
        val keys = rows(DictT262f).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT262f).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT262f) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT262f)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262fNl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Upcoming broadcasts", I18nCore.translate("Kommende Sendungen", en))
        assertEquals("Komende uitzendingen", I18nCore.translate("Kommende Sendungen", nl))
        assertEquals("1 channel", I18nCore.translate("1 Sender", en))
        assertEquals("3 channels", I18nCore.translate("3 Sender", en))
        assertEquals("3 zenders", I18nCore.translate("3 Sender", nl))
        // German is never translated
        assertEquals("Kommende Sendungen", I18nCore.translate("Kommende Sendungen", 0))
    }
}
