package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-531: languages that category names state in words the detection did not know. */
class CategoryLanguageTest {
    private fun of(group: String, live: Boolean = false) = LangTagLogic.of(group, "", live)

    @Test fun southAsianLanguagesAreReadFromTheCategory() {
        assertEquals("ur", of("URDU | WEB SERIES"))
        assertEquals("ml", of("MALAYALAM | 4K UHD"))
        assertEquals("bn", of("BANGLA | NATOK"))
        assertEquals("bn", of("BENGALI | 24/7", live = true))
        assertEquals("si", of("SINHALA | TV SHOWS"))
        assertEquals("or", of("ODIA", live = true))
        assertEquals("as", of("ASSAM", live = true))
        assertEquals("ne", of("NEPALI", live = true))
    }

    @Test fun languageNamesOfKnownLanguagesAreReadToo() {
        val words = mapOf(
            "PORTUGUESE | LATEST" to "pt", "FILIPINO" to "tl", "SWEDISH | MOVIES" to "sv", "DANISH | MOVIES" to "da",
            "NORWEGIAN | MOVIES" to "nb", "FINNISH | MOVIES" to "fi", "HUNGARIAN | MOVIES" to "hu", "BULGARIAN | MOVIES" to "bg",
            "UKRAINIAN | MOVIES" to "uk", "CZECH | MOVIES" to "cs", "HEBREW | MOVIES" to "he", "ALBANIAN | MOVIES" to "sq",
            "VIETNAMESE | MOVIES" to "vi", "THAI | MOVIES" to "th", "MANDARIN | SERIES" to "zh", "SERBIAN | MOVIES" to "yu"
        )
        for ((g, l) in words) assertEquals(g, l, of(g))
    }

    @Test fun aSubtitleLanguageIsNotTheAudioLanguage() {
        assertEquals("pa", of("PUNJABI | ENG SUBTITLE"))
        assertEquals("hi", of("HINDI | ENG SUBS"))
        assertEquals("ko", of("KOREAN SERIES | SUB ENG"))
        // nothing else names a language: the subtitle language is still the best hint, as before
        assertEquals("en", of("ENG SUBTITLE"))
        assertEquals("de", of("DE | SUB"))
    }

    @Test fun theFirstLanguageOfADubbedCategoryStays() {
        assertEquals("hi", of("HINDI DUB | ENG SERIES"))
        assertEquals("hi", of("HINDI DUB | MANDARIN SERIES"))
        assertEquals("ta", of("TAMIL DUB | ENGLISH MOVIES"))
    }

    @Test fun shortCodesThatAreWordsCountOnlyAsATag() {
        assertEquals("hi", of("HI | BOLLYWOOD"))
        assertEquals("hi", of("|HI| MOVIES"))
        assertEquals("hi", of("[HI] MOVIES"))
        assertEquals("ta", of("TA | MOVIES"))
        assertEquals("te", of("TE | MOVIES"))
        assertEquals("bn", of("BN | MOVIES"))
        assertEquals("ml", of("ML | MOVIES"))
        assertNull("(HI) in a title also means hearing impaired", LangTagLogic.detectTagged("Some Movie (HI)"))
        assertNull(LangTagLogic.detect("Hi Nolly"))
        assertNull(LangTagLogic.detect("Hi-5 Kids"))
        assertNull(LangTagLogic.detectTagged("Hi - The Movie"))
        assertNull(LangTagLogic.detectTagged("Ta: The Movie"))
        assertNull(LangTagLogic.detect("HI"))
        assertNull(LangTagLogic.detect("| |"))
    }

    @Test fun categoriesWithoutALanguageStayUntagged() {
        for (g in listOf("KIDS | MOVIES", "ANIME | SERIES", "SPORTS | CRICKET", "NEWS", "AFRICAN", "CARIBBEAN"))
            assertEquals(g, LangTagLogic.UNKNOWN, of(g))
    }

    @Test fun newScriptsAreRead() {
        assertEquals("ml", LangTagLogic.detectScript("മലയാളം സിനിമ"))
        assertEquals("bn", LangTagLogic.detectScript("বাংলা সিনেমা"))
        assertEquals("si", LangTagLogic.detectScript("සිංහල චිත්‍රපට"))
        assertEquals("or", LangTagLogic.detectScript("ଓଡ଼ିଆ ସିନେମା"))
    }

    @Test fun everyNewLanguageHasANameAndIsHiddenOnceWithUntagged() {
        assertEquals(setOf("ml", "bn", "si", "or", "as", "ne"), LangTagLogic.NEW_LANGUAGES)
        for (c in LangTagLogic.NEW_LANGUAGES) assertTrue(c, LangTagLogic.NAMES.containsKey(c))
    }

    @Test fun whoeverHidUntaggedKeepsTheNewLanguagesHidden() {
        assertEquals(setOf("?", "tr") + LangTagLogic.NEW_LANGUAGES, LangTagLogic.withNewLanguages(setOf("?", "tr")))
        assertEquals(setOf("tr"), LangTagLogic.withNewLanguages(setOf("tr")))
        assertEquals(emptySet<String>(), LangTagLogic.withNewLanguages(emptySet()))
    }
}
