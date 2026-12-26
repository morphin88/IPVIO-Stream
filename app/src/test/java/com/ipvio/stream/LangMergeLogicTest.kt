package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LangMergeLogicTest {
    private data class V(val id: String, val key: String, val lang: String)

    private fun merge(list: List<V>, pref: List<String>) = LangMergeLogic.merge(list, { it.key }, { it.lang }, pref)

    @Test fun sameTitleInThreeLanguagesIsShownOnceInThePreferredLanguage() {
        val list = listOf(V("1", "inception", "en"), V("2", "inception", "de"), V("3", "inception", "tr"))
        assertEquals(listOf("2"), merge(list, listOf("de")).map { it.id })
    }

    @Test fun withoutThePreferredLanguageTheFirstVersionIsShown() {
        val list = listOf(V("1", "inception", "en"), V("2", "inception", "tr"))
        assertEquals(listOf("1"), merge(list, listOf("de")).map { it.id })
    }

    @Test fun orderOfTheListIsKept() {
        val list = listOf(V("a", "x", "en"), V("b", "y", "de"), V("c", "x", "de"), V("d", "z", "en"))
        assertEquals(listOf("b", "c", "d"), merge(list, listOf("de")).map { it.id })
    }

    @Test fun severalEntriesOfTheShownLanguageStay() {
        // Two different series with the same name in one language are not merged (T-067)
        val list = listOf(V("1", "the office", "en"), V("2", "the office", "en"), V("3", "the office", "de"))
        assertEquals(listOf("1", "2"), merge(list, listOf("en")).map { it.id })
    }

    @Test fun listWithoutSeveralLanguagesIsReturnedUnchanged() {
        val list = listOf(V("1", "a", "de"), V("2", "b", "en"), V("3", "a", "de"))
        assertSame(list, merge(list, listOf("de")))
    }

    @Test fun entriesWithoutLanguageTagCountAsOneLanguage() {
        val list = listOf(V("1", "a", LangTagLogic.UNKNOWN), V("2", "a", "de"))
        assertEquals(listOf("2"), merge(list, listOf("de")).map { it.id })
        assertEquals(listOf("1"), merge(list, listOf("en")).map { it.id })
    }

    @Test fun versionsHoldOnlyTitlesInSeveralLanguagesWithOneEntryPerLanguage() {
        val list = listOf(V("1", "a", "de"), V("2", "a", "en"), V("3", "a", "de"), V("4", "b", "de"), V("5", "b", "de"))
        val v = LangMergeLogic.versions(list, { it.key }, { it.lang })
        assertEquals(setOf("a"), v.keys)
        assertEquals(listOf("1", "2"), v.getValue("a").map { it.id })
    }

    @Test fun versionsOfAnEmptyListAreEmpty() {
        assertTrue(LangMergeLogic.versions(emptyList<V>(), { it.key }, { it.lang }).isEmpty())
    }

    // T-227a: identity key (TMDB id) merges titles under different names

    private data class W(val id: String, val mk: String, val lang: String, val tmdb: Int)

    private fun mergeW(list: List<W>, pref: String) =
        LangMergeLogic.merge(list, { it.mk }, { it.lang }, listOf(pref), { TitleKeyLogic.tmdbKeyOf(false, it.tmdb) })

    @Test fun sameProviderIdUnderTwoNamesIsOneCardInTheAppLanguage() {
        val list = listOf(W("1", "godfather", "en", 238), W("2", "pate", "de", 238), W("3", "other", "de", 0))
        assertEquals(listOf("2", "3"), mergeW(list, "de").map { it.id })
        assertEquals(listOf("1", "3"), mergeW(list, "en").map { it.id })
    }

    @Test fun sameProviderIdInTheSameLanguageIsOneCardTheFirstInListOrder() {
        val list = listOf(W("1", "pate", "de", 238), W("2", "der pate", "de", 238))
        assertEquals(listOf("1"), mergeW(list, "de").map { it.id })
    }

    @Test fun sameNameSameLanguageWithoutIdStayApart() {
        val list = listOf(W("1", "the office", "en", 0), W("2", "the office", "en", 0))
        assertEquals(listOf("1", "2"), mergeW(list, "en").map { it.id })
    }

    @Test fun differentIdsWithTheSameNameStayApart() {
        val list = listOf(W("1", "dune", "en", 1), W("2", "dune", "en", 2))
        assertEquals(listOf("1", "2"), mergeW(list, "en").map { it.id })
    }

    @Test fun listWithoutIdsBehavesAsBefore() {
        val list = listOf(W("1", "a", "en", 0), W("2", "a", "de", 0), W("3", "b", "de", 0))
        assertEquals(listOf("2", "3"), mergeW(list, "de").map { it.id })
    }

    @Test fun titleWithoutIdJoinsTheLanguageVersionThatHasOne() {
        val list = listOf(W("1", "godfather", "en", 238), W("2", "godfather", "de", 0), W("3", "pate", "tr", 238))
        assertEquals(listOf("2"), mergeW(list, "de").map { it.id })
    }

    @Test fun listWithDistinctIdsIsReturnedUnchanged() {
        val list = listOf(W("1", "a", "de", 1), W("2", "b", "en", 2))
        assertSame(list, mergeW(list, "de"))
    }

    @Test fun versionsFindOtherNamesByIdentityKey() {
        val list = listOf(W("1", "godfather", "en", 238), W("2", "pate", "de", 238), W("3", "x", "de", 0))
        val v = LangMergeLogic.versions(list, { it.mk }, { it.lang }, { TitleKeyLogic.tmdbKeyOf(false, it.tmdb) })
        assertEquals(setOf("movie:238"), v.keys)
        assertEquals(listOf("1", "2"), v.getValue("movie:238").map { it.id })
    }

    @Test fun dashVariantsInTheTitleKeyAreTheSameTitle() {
        val list = listOf(W("1", "SERIES|avatar - der herr|2005", "en", 0), W("2", "SERIES|avatar \u2013  der herr|2005", "de", 0))
        assertEquals(listOf("2"), mergeW(list, "de").map { it.id })
        assertEquals("a - b", LangMergeLogic.normKey("a \u2014 b"))
    }

    @Test fun otherNameVariantsAreNotMergedWithoutId() {
        val list = listOf(W("1", "MOVIE|smile|2021", "en", 0), W("2", "MOVIE|smile - siehst du es auch?|2022", "en", 0),
            W("3", "SERIES|dexter|2006", "de", 0), W("4", "SERIES|dexter: new blood|2021", "de", 0))
        assertSame(list, mergeW(list, "de"))
    }

    @Test fun sameTitleAndLanguageWithSameIdIsOneCardWithoutIdBothStay() {
        // two groups (HD / UHD) of the same series
        val ids = listOf(W("1", "SERIES|x|2020", "de", 77), W("2", "SERIES|x|2020", "de", 77))
        assertEquals(listOf("1"), mergeW(ids, "de").map { it.id })
        val none = listOf(W("1", "SERIES|x|2020", "de", 0), W("2", "SERIES|x|2020", "de", 0))
        assertSame(none, mergeW(none, "de"))
    }

    @Test fun normKeyReturnsTheSameInstanceForAPlainKey() {
        val k = "MOVIE|the godfather|1972"
        assertSame(k, LangMergeLogic.normKey(k))
        assertEquals("a b", LangMergeLogic.normKey("a   b"))
        assertEquals("a b", LangMergeLogic.normKey("a\tb"))
        assertEquals("a-b", LangMergeLogic.normKey("a\u2013b"))
    }

    // T-356: the audio language decides the shown version, then the second audio language, then the app language
    @Test fun audioLanguageComesBeforeTheAppLanguage() {
        assertEquals(listOf("en", "fr", "de"), LangMergeLogic.pref("en", "fr", "de"))
        assertEquals(listOf("de"), LangMergeLogic.pref("", "", "de"))
        assertEquals(listOf("en"), LangMergeLogic.pref("en", "", "en"))
    }

    @Test fun englishAudioWithGermanMenusShowsTheEnglishVersion() {
        val list = listOf(V("1", "michael", "fr"), V("2", "michael", "en"), V("3", "michael", "hi"))
        assertEquals(listOf("2"), merge(list, LangMergeLogic.pref("en", "", "de")).map { it.id })
    }

    // T-356 series (device test on a Shield, 2026-12-17): "The Cage (French)" was on page 1 of "FRENCH | SERIES", the English
    // version deep in "ENGLISH | TV SHOWS". The series page opened and played French although the audio language was English.

    @Test fun seriesInAnotherLanguageOpensThePreferredVersion() {
        assertEquals("en", LangMergeLogic.preferredVersionLang("fr", listOf("fr", "en"), listOf("en", "de"), chosen = false))
    }

    @Test fun seriesAlreadyInAPreferredLanguageStays() {
        assertEquals(null, LangMergeLogic.preferredVersionLang("de", listOf("de", "en"), listOf("en", "de"), chosen = false))
    }

    @Test fun firstPreferredLanguageThatExistsWins() {
        assertEquals("de", LangMergeLogic.preferredVersionLang("fr", listOf("fr", "de", "hi"), listOf("en", "de"), chosen = false))
    }

    @Test fun versionChosenByHandIsKept() {
        assertEquals(null, LangMergeLogic.preferredVersionLang("fr", listOf("fr", "en"), listOf("en"), chosen = true))
    }

    @Test fun noVersionInAPreferredLanguageKeepsTheShownOne() {
        assertEquals(null, LangMergeLogic.preferredVersionLang("fr", listOf("fr", "hi"), listOf("en", "de"), chosen = false))
        assertEquals(null, LangMergeLogic.preferredVersionLang("fr", listOf("fr", "en"), emptyList(), chosen = false))
    }

    // T-356: Stalker series versions share their id ("s_the cage"); the loaded episodes of one must not be shown for the other

    @Test fun languageVersionsOfOneSeriesGetTheirOwnEpisodeCacheKey() {
        val fr = LangMergeLogic.versionKey("s_the cage", "fr")
        val en = LangMergeLogic.versionKey("s_the cage", "en")
        assertTrue(fr != en)
        assertEquals("s_the cage", LangMergeLogic.versionKey("s_the cage", ""))
    }
}
