package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-530, T-633: "Play" and the "Language" list on the detail page. */
class PlayLangLogicTest {
    private val L = PlayLangLogic
    private fun v(url: String, q: String?, lang: String, label: String = url) = Variant(url, label, q, lang)

    @Test fun oneLanguageHasNoLanguageList() {
        assertTrue(L.langs(listOf("en", "en"), "en", listOf("en"), emptyList()).isEmpty())
        assertTrue(L.langs(emptyList(), "en", listOf("en"), emptyList()).isEmpty())
    }

    @Test fun adultAndInternalCodesAreNoLanguage() {
        assertTrue(L.langs(listOf("en", LangTagLogic.ADULT, "~live", ""), "en", listOf("en"), emptyList()).isEmpty())
    }

    @Test fun leadComesFirstThenAudioThenSubtitleLanguagesUntaggedLast() {
        val r = L.langs(listOf(LangTagLogic.UNKNOWN, "fr", "hi", "tr", "en", "de"), "hi", listOf("de", "en"), listOf("tr"))
        assertEquals(listOf("hi", "de", "en", "tr", "fr", LangTagLogic.UNKNOWN), r)
    }

    @Test fun aLeadThatIsNotOfferedChangesNothing() {
        assertEquals(listOf("en", "fr"), L.langs(listOf("fr", "en"), "es", listOf("en"), emptyList()))
    }

    @Test fun everyLanguageIsInTheList() {
        val found = listOf("de", "en", "el", "it", "fr", "es", "tr")
        assertEquals(found.toSet(), L.langs(found, "de", emptyList(), emptyList()).toSet())
    }

    @Test fun automaticIsOfferedOnceASeriesRemembersAChoice() {
        assertTrue(L.offersAutomatic(true, 2, "DE", null))
        assertTrue(L.offersAutomatic(true, 2, null, "HD · DE | SERIEN"))
        assertFalse(L.offersAutomatic(true, 2, null, null))
        // one entry per language, and movies: there was no "Automatic" language before either
        assertFalse(L.offersAutomatic(true, 1, "DE", null))
        assertFalse(L.offersAutomatic(false, 2, "DE", null))
    }

    @Test fun bestVersionOfALanguageFitsTheDevice() {
        val vars = listOf(v("de-hd", "HD", "de"), v("de-4k", "4K", "de"), v("de-fhd", "FHD", "de"), v("en-4k", "4K", "en"))
        assertEquals("de-fhd", L.best(vars, "de", null, null, 3) { false }?.url)
        assertEquals("de-4k", L.best(vars, "de", null, null, 4) { false }?.url)
        assertEquals("en-4k", L.best(vars, "en", null, null, 3) { false }?.url)
        assertNull(L.best(vars, "fr", null, null, 4) { false })
    }

    @Test fun aChosenSourceOrQualityCountsInItsLanguage() {
        val vars = listOf(v("de-hd", "HD", "de"), v("de-4k", "4K", "de"), v("en-hd", "HD", "en"), v("en-4k", "4K", "en"))
        assertEquals("de-hd", L.best(vars, "de", null, "de-hd", 4) { false }?.url)
        assertEquals("en-4k", L.best(vars, "en", null, "de-hd", 4) { false }?.url)
        assertEquals("en-hd", L.best(vars, "en", "HD", null, 4) { false }?.url)
    }

    @Test fun aBrokenSourceIsAvoidedWhileThereIsAnother() {
        val vars = listOf(v("a", "FHD", "de"), v("b", "HD", "de"))
        assertEquals("b", L.best(vars, "de", null, null, 4) { it == "a" }?.url)
        assertEquals("a", L.best(vars, "de", null, null, 4) { true }?.url)
    }

    @Test fun anEpisodeSourceGetsItsLanguageFromTagOrCategory() {
        assertEquals("de", L.sourceLang(Variant("u", "DE · HD · FILME", "HD", "DE")))
        assertEquals("de", L.sourceLang(Variant("u", "HD · DE | SERIEN", "HD", null)))
        assertEquals("en", L.sourceLang(Variant("u", "EN | DRAMA SERIES", null, null)))
        assertEquals(LangTagLogic.UNKNOWN, L.sourceLang(Variant("u", "HD · Series", "HD", null)))
    }

    @Test fun aSeriesRemembersTheTagOrTheSource() {
        val tagged = listOf(Variant("a", "DE · HD", "HD", "DE"), Variant("b", "EN · HD", "HD", "EN"))
        assertEquals("EN" to null, L.seriesChoice(tagged, "en", null, 4))
        val byGroup = listOf(Variant("a", "HD · DE | SERIEN", "HD", null), Variant("b", "FHD · DE | SERIEN", "FHD", null), Variant("c", "HD · EN | SERIES", "HD", null))
        assertEquals(null to "FHD · DE | SERIEN", L.seriesChoice(byGroup, "de", null, 4))
        assertEquals(null to "HD · DE | SERIEN", L.seriesChoice(byGroup, "de", "HD", 4))
        assertNull(L.seriesChoice(byGroup, "fr", null, 4))
    }

    @Test fun resumeStaysInTheLanguageWatchedLast() {
        val vars = listOf(v("de", "HD", "de"), v("de2", "4K", "de"), v("en", "HD", "en"))
        assertEquals("en", L.resumeUrl("de", "de", "en", vars))
        // another quality of the title's own language: the automatic choice decides, as before
        assertEquals("de", L.resumeUrl("de", "de", "de2", vars))
        // the provider changed the address
        assertEquals("de", L.resumeUrl("de", "de", "gone", vars))
    }

    @Test fun anotherLanguageVersionOfASeriesGoesOnAtTheSameEpisode() {
        val eps = listOf(1 to 1, 1 to 2, 2 to 1)
        assertEquals(1, L.episodeIndex(eps, 1 to 2))
        assertEquals(-1, L.episodeIndex(eps, 3 to 1))
        assertEquals(-1, L.episodeIndex(eps, null))
    }

    @Test fun aRequestIsForOneVersionAndRunsOut() {
        val r = PlayLangLogic.Request("s1", "en", 2 to 3, 60_000L, 1_000L)
        assertTrue(L.answers(r, "s1", "en", 2_000L))
        assertFalse(L.answers(r, "s1", "de", 2_000L))
        assertFalse(L.answers(r, "s2", "en", 2_000L))
        assertFalse(L.answers(r, "s1", "en", 1_000L + L.REQUEST_TTL_MS + 1))
        assertFalse(L.answers(null, "s1", "en", 0L))
    }

    @Test fun theHintsOfTheListAreTranslatedInEveryLanguage() {
        val rows = DictT633.trim().lines().filter { "abzuspielen" in it.substringBefore("¦") }
        assertEquals(2, rows.size)
        for (row in rows) assertEquals(16, row.split("¦").onEach { assertTrue(it.isNotBlank()) }.size)
    }

    /** T-633: the main button names the language, but not "Untagged". */
    @Test fun theMainButtonLeavesUntaggedOut() {
        assertEquals("Resume · 10 min · German", L.mainLabel("Resume · 10 min", "de", "German"))
        assertEquals("Resume · 10 min", L.mainLabel("Resume · 10 min", LangTagLogic.UNKNOWN, "Untagged"))
    }
}
