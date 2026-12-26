package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-533: a movie starts in its original language when the switch is on. */
class OriginalLanguageFirstTest {
    private val L = PlayLangLogic
    private val versions = listOf("hi", "ta", "te", "ml", "kn")

    @Test fun offChangesNothing() = assertNull(L.original(false, "ml", versions))

    @Test fun onGivesTheOriginalWhenTheProviderHasIt() = assertEquals("ml", L.original(true, "ml", versions))

    @Test fun anOriginalWithoutAVersionOrUnknownChangesNothing() {
        assertNull(L.original(true, "en", versions))
        assertNull(L.original(true, null, versions))
        assertNull(L.original(true, "", versions))
        assertNull(L.original(true, "xx", versions))
    }

    @Test fun codesOfTmdbThatDifferFromTheListAreMapped() {
        assertEquals("zh", L.original(true, "cn", listOf("en", "zh")))
        assertEquals("nb", L.original(true, "no", listOf("en", "nb")))
    }

    @Test fun theOriginalLeadsBeforeTheAudioLanguage() {
        val found = listOf("en", "hi", "ta")
        val o = L.original(true, "ta", found)
        assertEquals(listOf("ta", "en", "hi"), L.langs(found, o!!, listOf(o, "en"), emptyList()))
    }

    @Test fun aStartedMovieKeepsItsLanguageFirstAndTheOriginalFollows() {
        assertEquals(listOf("hi", "ta", "en"), L.langs(listOf("en", "hi", "ta"), "hi", listOf("ta", "en"), emptyList()))
    }

    @Test fun theSwitchIsStoredOffByDefaultAndPartOfTheReset() {
        val store = File("src/main/java/com/ipvio/stream/Store.kt").readText()
        assertTrue(store.contains("originalFirst = p.getBoolean(\"original_first\", false)"))
        assertTrue(store.contains("putBoolean(\"original_first\", on)"))
        assertTrue(SettingsResetLogic.appSettingsKeys(SettingsResetLogic.AUDIO).contains("original_first"))
    }

    @Test fun theTextsExistInAllSixteenLanguages() {
        val rows = DictT533.lineSequence().filter { it.isNotBlank() }.map { it.split("\u00a6") }.toList()
        rows.forEach { r -> assertEquals("row: " + r[0], 16, r.size); assertTrue(r.all { it.isNotBlank() }) }
        assertTrue(rows.any { it[0] == ORIGINAL_FIRST_HELP })
    }
}
