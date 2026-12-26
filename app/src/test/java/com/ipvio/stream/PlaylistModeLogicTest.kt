package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-371 (issue #440): content types per playlist. */
class PlaylistModeLogicTest {
    private val L = PlaylistModeLogic.LIVE
    private val M = PlaylistModeLogic.MOVIES
    private val S = PlaylistModeLogic.SERIES

    @Test fun oldModesMapToTheSameMasks() {
        assertEquals(L or M or S, PlaylistModeLogic.maskOf(0))
        assertEquals(L, PlaylistModeLogic.maskOf(1))
        assertEquals(M or S, PlaylistModeLogic.maskOf(2))
    }

    @Test fun codeAndMaskRoundTripForEveryMask() {
        for (mask in 1..7) assertEquals(mask, PlaylistModeLogic.maskOf(PlaylistModeLogic.codeOf(mask)))
        for (code in 0..PlaylistModeLogic.MAX_CODE) assertEquals(code, PlaylistModeLogic.codeOf(PlaylistModeLogic.maskOf(code)))
    }

    @Test fun invalidInputFallsBackToAll() {
        assertEquals(0, PlaylistModeLogic.codeOf(0))
        assertEquals(0, PlaylistModeLogic.codeOf(99))
        assertEquals(7, PlaylistModeLogic.maskOf(-3))
        assertEquals(7, PlaylistModeLogic.maskOf(0))
    }

    @Test fun existingCombinationsKeepTheirPseudoCodes() {
        assertEquals(emptySet<String>(), PlaylistModeLogic.pseudoCodes(L or M or S))
        assertEquals(setOf(LangTagLogic.NO_VOD), PlaylistModeLogic.pseudoCodes(L))
        assertEquals(setOf(LangTagLogic.NO_LIVE), PlaylistModeLogic.pseudoCodes(M or S))
    }

    @Test fun newCombinationsUseTheNewCodes() {
        assertEquals(setOf(LangTagLogic.NO_SERIES), PlaylistModeLogic.pseudoCodes(L or M))
        assertEquals(setOf(LangTagLogic.NO_MOVIE), PlaylistModeLogic.pseudoCodes(L or S))
        assertEquals(setOf(LangTagLogic.NO_LIVE, LangTagLogic.NO_SERIES), PlaylistModeLogic.pseudoCodes(M))
        assertEquals(setOf(LangTagLogic.NO_LIVE, LangTagLogic.NO_MOVIE), PlaylistModeLogic.pseudoCodes(S))
    }

    @Test fun legacyKeyKeepsAnOldValue() {
        assertEquals(0, PlaylistModeLogic.legacyCode(7))
        assertEquals(1, PlaylistModeLogic.legacyCode(L))
        assertEquals(2, PlaylistModeLogic.legacyCode(M or S))
        for (mask in 1..7) assertTrue(PlaylistModeLogic.legacyCode(mask) in 0..2)
    }

    @Test fun hidesFollowsTheKindOfTheEntry() {
        for (mask in 1..7) {
            val hidden = PlaylistModeLogic.pseudoCodes(mask)
            assertEquals("live $mask", mask and L == 0, LangTagLogic.hides(hidden, "de", Kind.LIVE))
            assertEquals("movie $mask", mask and M == 0, LangTagLogic.hides(hidden, "de", Kind.MOVIE))
            assertEquals("series $mask", mask and S == 0, LangTagLogic.hides(hidden, "de", Kind.SERIES))
            for (k in Kind.values()) assertEquals(PlaylistModeLogic.allows(mask, k), !LangTagLogic.modeHides(hidden, k))
        }
    }

    @Test fun aLanguageStillHidesWhateverTheMode() {
        assertTrue(LangTagLogic.hides(setOf("fr"), "fr", Kind.MOVIE))
        assertFalse(LangTagLogic.hides(setOf("fr"), "de", Kind.MOVIE))
    }

    @Test fun theLastTypeCannotBeSwitchedOff() {
        assertEquals(L or S, PlaylistModeLogic.toggle(7, M))
        assertEquals(L, PlaylistModeLogic.toggle(L or S, S))
        assertEquals(L, PlaylistModeLogic.toggle(L, L))   // refused: unchanged
        assertEquals(L or M, PlaylistModeLogic.toggle(L, M))
    }

    @Test fun sectionsFollowTheTypes() {
        val live = SectionSourceLogic.SECTION_LIVE
        val movies = SectionSourceLogic.SECTION_MOVIES
        val series = SectionSourceLogic.SECTION_SERIES
        val liveSeries = PlaylistModeLogic.codeOf(L or S)
        assertTrue(SectionSourceLogic.eligible(liveSeries, live))
        assertFalse(SectionSourceLogic.eligible(liveSeries, movies))
        assertTrue(SectionSourceLogic.eligible(liveSeries, series))
        val moviesOnly = PlaylistModeLogic.codeOf(M)
        assertFalse(SectionSourceLogic.eligible(moviesOnly, live))
        assertTrue(SectionSourceLogic.eligible(moviesOnly, movies))
        assertFalse(SectionSourceLogic.eligible(moviesOnly, series))
    }

    @Test fun phoneFieldsGiveTheMask() {
        assertNull(PlaylistModeLogic.maskFromFields(emptyList()))
        assertNull(PlaylistModeLogic.maskFromFields(listOf("bogus")))
        assertEquals(L or S, PlaylistModeLogic.maskFromFields(listOf("live", "series")))
        assertEquals(7, PlaylistModeLogic.maskFromFields(listOf("live", "movies", "series")))
    }

    @Test fun phoneSaveWithTypesAndWithoutThem() {
        val base = "i=0&name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=0"
        assertEquals(PlaylistModeLogic.codeOf(L or S), PhoneEditLogic.parseSave("$base&tt=1&t=live&t=series")!!.mode)
        assertNull(PhoneEditLogic.parseSave("$base&tt=1"))   // new page, nothing ticked
        assertEquals(0, PhoneEditLogic.parseSave(base)!!.mode)   // older page: legacy mode
        assertNull(PhoneEditLogic.parseSave("$base&tt=1&t=bogus"))
    }

    @Test fun labelsKeepTheOldThreeAndNameTheOthers() {
        assertEquals(listOf("Live TV", "Filme", "Serien"), PlaylistModeLogic.partKeys(7))
        assertEquals(listOf("Live TV", "Serien"), PlaylistModeLogic.partKeys(L or S))
    }
}
