package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SubLangLogicTest {
    private val L = SubLangLogic

    @Test fun codes_includeNordicLanguages_andAreUnique() {
        assertTrue(L.CODES.containsAll(listOf("fi", "sv", "no", "da", "et")))
        assertEquals(L.CODES.size, L.CODES.toSet().size)
        assertTrue(L.CODES.all { it.length == 2 })
    }

    @Test fun named_usesTheAppLanguage_andSorts() {
        assertEquals("Finnish", L.name("fi", Locale.ENGLISH))
        assertEquals("Finnisch", L.name("fi", Locale.GERMAN))
        val n = L.named(Locale.ENGLISH, listOf("sv", "fi", "en")).map { it.first }
        assertEquals(listOf("en", "fi", "sv"), n)
    }

    @Test fun extra_decodeDropsFirstDuplicatesAndLimits() {
        assertEquals(listOf("sv", "en"), L.decodeExtra("fi,sv,sv,en,de", "fi"))
        assertEquals(emptyList<String>(), L.decodeExtra(null))
        assertEquals("sv,en", L.encodeExtra(listOf("SV", "en", "x1", "de")))
    }

    @Test fun setExtra_setsReplacesAndRemoves() {
        val a = L.setExtra(emptyList(), 0, "sv", "fi")
        assertEquals(listOf("sv"), a)
        val b = L.setExtra(a, 1, "en", "fi")
        assertEquals(listOf("sv", "en"), b)
        assertEquals(listOf("de", "en"), L.setExtra(b, 0, "de", "fi"))
        assertEquals(listOf("en"), L.setExtra(b, 0, "", "fi"))
        assertEquals(listOf("sv"), L.setExtra(a, 1, "fi", "fi"))
    }

    @Test fun searchLangs_addsAppLanguageAndEnglish_unlessOnlyChosen() {
        assertEquals(listOf("fi", "sv", "de", "en"), L.searchLangs("fi", listOf("sv"), "de", onlyChosen = false))
        assertEquals(listOf("fi", "sv"), L.searchLangs("fi", listOf("sv"), "de", onlyChosen = true))
        assertEquals(listOf("de", "en"), L.searchLangs("", emptyList(), "de", onlyChosen = false))
        assertEquals(listOf("de"), L.searchLangs("", emptyList(), "de", onlyChosen = true))
    }

    @Test fun query_keepsTheGivenLanguages() {
        val q = SubSearchLogic.query("FI - Inception (2010)", 27205, 0, 0, listOf("fi", "sv"))
        assertEquals(listOf("fi", "sv"), q.langs)
        assertEquals(SubSearchLogic.query("Inception", 1, 0, 0, "fi", "de").langs, listOf("fi", "de", "en"))
    }
}
