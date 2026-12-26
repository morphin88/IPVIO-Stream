package com.ipvio.stream

import com.ipvio.stream.ContentChoiceLogic.Category
import com.ipvio.stream.ContentChoiceLogic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-392: country of a category, read from invented names (table in docs/redesign/FUNCTIONAL_PROPOSALS.md section 4). */
class CountryTagLogicTest {
    private fun key(name: String) = CountryTagLogic.keyOf(name, LangTagLogic.detect(name) ?: LangTagLogic.UNKNOWN)
    private fun cat(name: String, count: Int = 0) = Category(name, Kind.LIVE, count, LangTagLogic.detect(name) ?: LangTagLogic.UNKNOWN)
    private fun check(vararg want: Pair<String, String>) = want.forEach { (n, k) -> assertEquals(n, k, key(n)) }

    @Test fun tagAtTheStartWithASeparator() = check(
        "DE | Kino" to "DE", "|TR| Filmler" to "TR", "[AT] Lokal" to "AT", "CH: Regional" to "CH", "PL - Sport" to "PL", "GB | News" to "UK", "UK | News" to "UK",
        "USA | News" to "US", "US | News" to "US", "GER | Doku" to "DE", "DE Kino" to "DE"
    )

    @Test fun aCollectionOrAQualityInFrontLetsTheSecondPartCount() = check("EU | PL | Sport" to "PL", "4K | DE | Filme" to "DE", "VOD - FR - Films" to "FR", "Netflix [GER]" to "DE")

    @Test fun collectionsStayTogether() = check("EU | Sport" to "#EU", "Skandinavien | Sport" to "#NORDIC", "LAT | Cine" to "#LATAM")

    @Test fun countryNameInTheText() = check("France Info" to "FR", "Türkiye Spor" to "TR", "Sport Deutschland" to "DE", "United Kingdom Local" to "UK", "Schweden Kanal" to "SE")

    @Test fun arabicIsALanguageAreaAndArgentinaNeedsItsOwnTag() = check("AR | Aflam" to "*ar", "ARA: Aflam" to "*ar", "ARG | Cine" to "AR", "Argentina Cine" to "AR", "EN | Movies" to "*en")

    @Test fun wordsThatLookLikeATagNeedAClearSeparator() {
        check("SE | Film" to "SE", "NO: Sport" to "NO", "IT | Cinema" to "IT", "BE | Info" to "BE")
        check("NO - Limits" to "", "IN - Concert" to "", "beIN Sports" to "", "Al Jazeera" to "", "BE Happy" to "", "MY - List" to "", "NO Stress" to "")
        // LangTagLogic still reads a language there: the row is the language, never the country
        check("IT - Welcome" to "*it", "US - Two" to "*en")
    }

    @Test fun nothingClearStaysWithoutACountry() = check("4K Filme" to "", "Neuheiten" to "", "24/7 | Serien" to "", "VIP | Kino" to "", "" to "")

    @Test fun adultCategoriesStayTogether() = assertEquals("*xxx", CountryTagLogic.keyOf("DE | XXX", LangTagLogic.ADULT))

    @Test fun everyDetectedLanguageKeepsARow() {
        for ((tag, lang) in LangTagLogic.CODES) assertTrue(tag, CountryTagLogic.keyOf("$tag | Kino", lang).isNotEmpty())
    }

    private val list = listOf(cat("DE | Kino", 10), cat("DE | Sport", 5), cat("AT | Lokal", 2), cat("TR | Film", 90), cat("EN | News", 3), cat("Neuheiten", 1), cat("EU | Sport", 4))

    @Test fun rowsStartWithNoCountryThenTheUsersLanguages() {
        val rows = CountryTagLogic.rows(list, "de")
        assertEquals(listOf("", "DE", "*en", "AT", "TR", "#EU"), rows.map { it.key })
        assertEquals(listOf("DE | Kino", "DE | Sport"), rows[1].names)
        assertEquals(15, rows[1].entries)
        assertEquals(list.size, rows.sumOf { it.names.size })
    }

    @Test fun theStartKeepsTheOwnLanguageEnglishAndEverythingUnclear() {
        assertEquals(setOf("TR | Film"), CountryTagLogic.startExcluded(CountryTagLogic.rows(list, "de"), "de"))
        // Nothing fits: nothing is left out
        val foreign = listOf(cat("TR | Film"), cat("PL | Film"))
        assertEquals(emptySet<String>(), CountryTagLogic.startExcluded(CountryTagLogic.rows(foreign, "de"), "de"))
        // Croatian, Bosnian and Serbian share the tags of the region
        val yu = listOf(cat("HR | Film"), cat("TR | Film"))
        assertEquals(setOf("TR | Film"), CountryTagLogic.startExcluded(CountryTagLogic.rows(yu, "hr"), "hr"))
    }

    @Test fun toggleOfARow() {
        val names = listOf("a", "b")
        assertEquals(setOf("x", "a", "b"), CountryTagLogic.toggle(names, setOf("x")))
        assertEquals(setOf("x"), CountryTagLogic.toggle(names, setOf("x", "a", "b")))
        assertEquals("partly chosen: OK drops the rest", setOf("a", "b"), CountryTagLogic.toggle(names, setOf("a")))
        assertEquals(State.SOME, CountryTagLogic.state(names, setOf("a")))
    }

    @Test fun germanRowOnlyWithTwoOfItsCountries() {
        assertEquals(listOf("DE | Kino", "DE | Sport", "AT | Lokal"), CountryTagLogic.germanNames(CountryTagLogic.rows(list, "de")))
        assertTrue(CountryTagLogic.germanNames(CountryTagLogic.rows(listOf(cat("DE | Kino"), cat("TR | Film")), "de")).isEmpty())
    }

    @Test fun isoCodesNameACountryInTheAppLanguage() {
        assertEquals("GB", CountryTagLogic.iso("UK"))
        assertNull(CountryTagLogic.iso("*ar")); assertNull(CountryTagLogic.iso("#EU")); assertNull(CountryTagLogic.iso(""))
        assertFalse(java.util.Locale("", "XK").getDisplayCountry(java.util.Locale.GERMAN).isBlank())
    }
}
