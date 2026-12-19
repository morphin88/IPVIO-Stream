package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SlimIndexLogicTest {
    private val n = SlimIndexLogic.Interner()
    private fun p(s: String) = SlimIndexLogic.parse(s, 0, n)

    private val full = "{\"ts\":1765000000000,\"tmdbId\":603,\"isTv\":false,\"poster\":\"/a\\/b.jpg\",\"backdrop\":\"/c.jpg\"," +
        "\"rating\":8.2,\"year\":\"1999\",\"genres\":\"Action|Science Fiction\",\"runtime\":136,\"ext\":true,\"imdb\":\"8.7\"," +
        "\"rt\":\"83%\",\"gids\":\"28,878\",\"lang\":\"en\",\"votes\":25000,\"countries\":\"US,AU\",\"ui\":\"en\",\"chk\":true}"

    @Test fun readsEveryFieldOfTheWriter() {
        val r = p(full)!!
        assertEquals(1765000000000L, r.ts)
        assertEquals(603, r.tmdbId)
        assertEquals(false, r.isTv)
        assertEquals("/a/b.jpg", r.poster)
        assertEquals("/c.jpg", r.backdrop)
        assertEquals(8.2, r.rating!!, 0.0)
        assertEquals("1999", r.year)
        assertEquals(listOf("Action", "Science Fiction"), r.genres)
        assertEquals(136, r.runtime)
        assertTrue(r.extended)
        assertEquals("8.7", r.imdb)
        assertEquals("83%", r.rt)
        assertEquals(listOf(28, 878), r.genreIds)
        assertEquals("en", r.lang)
        assertEquals(25000, r.votes)
        assertEquals(listOf("US", "AU"), r.countries)
        assertEquals("en", r.uiLang)
        assertTrue(r.checked)
    }

    @Test fun missingFieldsGetTheOldDefaults() {
        val r = p("{\"tmdbId\":5,\"isTv\":true}")!!
        assertEquals(0L, r.ts)
        assertNull(r.poster); assertNull(r.rating); assertNull(r.runtime)
        assertEquals(emptyList<String>(), r.genres)
        assertEquals("de", r.uiLang)
        assertEquals(0, r.votes)
        assertEquals(false, r.checked)
    }

    @Test fun nullAndBlankValuesReadAsMissing() {
        val r = p("{\"tmdbId\":5,\"isTv\":true,\"poster\":null,\"year\":\"\",\"runtime\":null,\"genres\":\"\"}")!!
        assertNull(r.poster); assertNull(r.year); assertNull(r.runtime)
        assertEquals(emptyList<String>(), r.genres)
    }

    @Test fun missLineCarriesVersionAndTime() {
        val r = p("{\"tmdbId\":-1,\"v\":2,\"ts\":1765000000000}")!!
        assertTrue(r.isMiss)
        assertEquals(2, r.version)
        assertEquals(1765000000000L, r.ts)
    }

    @Test fun escapedTextAndUnknownKeysAreHandled() {
        val r = p("{\"tmdbId\":1,\"isTv\":false,\"x\":\"a,}b\",\"poster\":\"q\\\"u\\u00e4\\\\\",\"y\":12}")!!
        assertEquals("q\"uä\\", r.poster)
    }

    @Test fun brokenLinesAreRejected() {
        assertNull(p(""))
        assertNull(p("{\"tmdbId\":1"))
        assertNull(p("{\"tmdbId\":1,\"a\":[1]}"))
        assertNull(p("{\"a\":{\"b\":1}}"))
        assertNull(p("[1]"))
        assertNull(p("{\"poster\":\"abc"))
        assertNotNull(p("{}"))
    }

    @Test fun parsesFromAnOffsetAfterTheKey() {
        val r = SlimIndexLogic.parse("M|Film\t{\"tmdbId\":7,\"isTv\":true}", 7, n)!!
        assertEquals(7, r.tmdbId)
    }

    @Test fun equalStringsAreSharedBetweenTitles() {
        val a = p(full)!!
        val b = p(full)!!
        assertSame(a.genres[0], b.genres[0])
        assertSame(a.countries[1], b.countries[1])
        assertSame(a.year, b.year)
    }
}
