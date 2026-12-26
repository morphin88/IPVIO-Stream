package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleVersionLogicTest {
    private fun order(langs: List<String>, audio: List<String>, subs: List<String>) =
        SubtitleVersionLogic.order(langs, { it }, audio, subs)

    @Test fun audioLanguageFirstThenSubtitleLanguageThenTheRest() {
        assertEquals(listOf("de", "fr", "tr", "en"), order(listOf("tr", "en", "fr", "de"), listOf("de"), listOf("fr")))
    }

    @Test fun withoutSubtitleLanguageTheOrderIsUnchanged() {
        assertEquals(listOf("tr", "en", "fr"), order(listOf("tr", "en", "fr"), listOf("de"), emptyList()))
    }

    @Test fun sameLanguageSourcesKeepTheirOrder() {
        val l = listOf("en" to 1, "fr" to 2, "fr" to 3, "en" to 4)
        assertEquals(listOf(2, 3, 1, 4), SubtitleVersionLogic.order(l, { it.first }, listOf("de"), listOf("fr")).map { it.second })
    }

    @Test fun playKeepsAnAudioLanguageVersion() {
        assertNull(SubtitleVersionLogic.playLang("de", listOf("de", "fr"), listOf("de"), listOf("fr")))
    }

    @Test fun playPrefersAnAudioLanguageOverASubtitleLanguage() {
        assertEquals("de", SubtitleVersionLogic.playLang("en", listOf("en", "fr", "de"), listOf("de"), listOf("fr")))
    }

    @Test fun playUsesASubtitleLanguageWhenNoVersionIsInAnAudioLanguage() {
        assertEquals("fr", SubtitleVersionLogic.playLang("en", listOf("en", "tr", "fr"), listOf("de"), listOf("fr")))
    }

    @Test fun playKeepsTheShownVersionWhenItIsInASubtitleLanguage() {
        assertNull(SubtitleVersionLogic.playLang("fr", listOf("fr", "tr"), listOf("de"), listOf("fr")))
    }

    @Test fun playKeepsTheShownVersionWhenNothingMatches() {
        assertNull(SubtitleVersionLogic.playLang("en", listOf("en", "tr"), listOf("de"), listOf("fr")))
    }
}
