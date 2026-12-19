package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-262g: the rows of the Sports Hub Archive tab, translated into every language (pattern of DictT247Test). */
class DictT262gTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT262gNl, DictT262gAr, DictT262gPl, DictT262gZh, DictT262gPt, DictT262gHe, DictT262gUk)
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT262g).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT262g).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test fun keysAreUnique() {
        val keys = rows(DictT262g).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT262g).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT262g) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT262g)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262gNl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("No games in the archive", I18nCore.translate("Keine Spiele im Archiv", en))
        assertEquals("Geen wedstrijden in het archief", I18nCore.translate("Keine Spiele im Archiv", nl))
        assertEquals("Searching the archive …", I18nCore.translate("Suche im Archiv …", en))
        // German is never translated
        assertEquals("Keine Spiele im Archiv", I18nCore.translate("Keine Spiele im Archiv", 0))
    }

    @Test fun fourRowsInEveryBlock() {
        assertEquals(4, rows(DictT262g).size)
        columns.forEach { assertEquals(4, rows(it).size) }
    }
}
