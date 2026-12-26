package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-387 (#373): the provider's own episode details fill what TMDB does not know. */
class XtreamEpisodeInfoLogicTest {
    private val L = XtreamEpisodeInfoLogic

    @Test fun `title loses the series name and the episode mark`() {
        assertEquals("Pilot", L.title("Some Show - S01E01 - Pilot"))
        assertEquals("Pilot", L.title("Some Show S1 E1: Pilot"))
        assertEquals("The End", L.title("Some Show 2x10 The End"))
        assertEquals("الحلقة 5", L.title("مسلسل S01E05 - الحلقة 5"))
        assertEquals("الحلقة 5", L.title("الحلقة 5"))
        assertEquals("1920x1080 Dreams", L.title("1920x1080 Dreams"))
        assertNull(L.title("Some Show S01E01"))
        assertNull(L.title("  ")); assertNull(L.title("null")); assertNull(L.title(null))
    }

    @Test fun `length comes from seconds, else from the clock text`() {
        assertEquals(45, L.minutes("2700", "00:10:00"))
        assertEquals(63, L.minutes("0", "01:02:40"))
        assertEquals(42, L.minutes(null, "00:42:00"))
        assertNull(L.minutes(null, "42 min")); assertNull(L.minutes("", null)); assertNull(L.minutes("-5", "00:00:00"))
    }

    @Test fun `details are read from the info object`() {
        val i = L.of(mapOf("title" to "Show S01E02 - Two", "info.plot" to "They meet.", "info.movie_image" to "https://h/2.jpg",
            "info.duration_secs" to "1500", "info.releasedate" to "2020-03-01", "info.rating" to "7.5"))
        assertEquals(EpInfo("Two", "They meet.", "https://h/2.jpg", 25, "2020-03-01", 7.5), i)
    }

    @Test fun `unusable values are left out`() {
        assertNull(L.of(mapOf("id" to "5", "episode_num" to "1")))
        assertNull(L.of(mapOf("title" to "Show S01E02", "info.plot" to "", "info.movie_image" to "file:///data/x.jpg",
            "info.rating" to "0", "info.releasedate" to "soon")))
        assertEquals(2_000, L.of(mapOf("info.plot" to "x".repeat(9_000)))?.plot?.length)
    }

    @Test fun `a title that every episode shares is dropped`() {
        fun ep(n: Int, t: String?, p: String? = null) = Episode(1, n, "Episode $n", "u$n", info = EpInfo(title = t, plot = p))
        val shared = L.dropSharedTitle(listOf(ep(1, "Some Show", "a"), ep(2, "Some Show")))
        assertEquals(listOf(EpInfo(plot = "a"), null), shared.map { it.info })
        val own = listOf(ep(1, "One"), ep(2, "Two"))
        assertSame(own, L.dropSharedTitle(own))
        val single = listOf(ep(1, "Pilot"))
        assertSame(single, L.dropSharedTitle(single))
    }

    @Test fun `TMDB comes first, the provider fills the gaps`() {
        val info = EpInfo("Prov", "Prov plot", "http://h/i.jpg", 40, "2020-01-01", 6.0)
        val tmdb = EpMeta(3, "Tmdb", null, null, 8.0, "7.9", null, "2021-02-02")
        assertEquals(EpMeta(3, "Tmdb", "Prov plot", "http://h/i.jpg", 8.0, "7.9", 40, "2021-02-02"), L.fill(tmdb, info, 3))
        assertEquals(EpMeta(3, "Prov", "Prov plot", "http://h/i.jpg", 6.0, null, 40, "2020-01-01"), L.fill(null, info, 3))
        assertSame(tmdb, L.fill(tmdb, null, 3))
        assertNull(L.fill(null, null, 3))
    }

    @Test fun `merging two sources keeps the details`() {
        val a = listOf(Episode(1, 1, "Episode 1", "a1"), Episode(1, 2, "Episode 2", "a2", info = EpInfo("A2")))
        val b = listOf(Episode(1, 1, "Episode 1", "b1", info = EpInfo("B1")), Episode(1, 2, "Episode 2", "b2", info = EpInfo("B2")))
        assertEquals(listOf("B1", "A2"), MultiLogic.mergeEpisodes(a, b, "2").map { it.info?.title })
    }

    @Test fun `loading a whole list still skips titles and plots`() {
        assertTrue(listOf("title", "plot", "info").none { XtreamFieldsLogic.wanted(it) })
    }
}
