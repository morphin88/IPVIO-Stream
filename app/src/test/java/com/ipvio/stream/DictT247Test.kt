package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-247 (issue #284): the rows for texts that showed German in the English UI, translated into every language (pattern of DictT224lTest). */
class DictT247Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT247Nl, DictT247Ar, DictT247Pl, DictT247Zh, DictT247Pt, DictT247He, DictT247Uk)
    private val ph = Regex("""\{#?\d\}""")

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT247).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT247).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test
    fun keysAreUnique() {
        val keys = rows(DictT247).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT247).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT247) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test
    fun translationsDifferFromTheEnglishTextWhereExpected() {
        // The long hints must not be copies of the English text in any language
        val en = rows(DictT247).associate { it[0] to it[1] }
        val long = rows(DictT247).filter { it[1].length > 60 }
        long.forEach { r ->
            r.drop(2).forEach { t -> assertNotEquals("English copy in: " + r[0].take(40), en[r[0]], t) }
        }
        columns.forEach { block ->
            rows(block).filter { en[it[0]]!!.length > 60 }.forEach { r -> assertNotEquals("English copy in: " + r[0].take(40), en[r[0]], r[1]) }
        }
    }

    @Test
    fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT247)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT247Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Category", I18nCore.translate("Kategorie", en))
        assertEquals("Categorie", I18nCore.translate("Kategorie", nl))
        assertEquals("Account", I18nCore.translate("Konto", en))
        assertEquals("days", I18nCore.translate("Tage", en))
        assertEquals("dagen", I18nCore.translate("Tage", nl))
        // Error of a portal without channels, with the reason appended in brackets (the Stalker notes are English since T-247)
        assertEquals(
            "The portal returned no channels (no connection). Check the MAC address and subscription with your provider.",
            I18nCore.translate("Das Portal hat keine Sender geliefert (no connection). MAC-Adresse und Abo beim Anbieter prüfen.", en)
        )
        assertEquals(
            "Het portaal heeft geen zenders geleverd (no connection). Controleer MAC-adres en abonnement bij de aanbieder.",
            I18nCore.translate("Das Portal hat keine Sender geliefert (no connection). MAC-Adresse und Abo beim Anbieter prüfen.", nl)
        )
        assertEquals("Invalid response", I18nCore.translate("Antwort ungültig", en))
        // German is never translated
        assertEquals("Kategorie", I18nCore.translate("Kategorie", 0))
    }
}
