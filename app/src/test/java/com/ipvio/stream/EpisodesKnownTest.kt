package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-510: no "0 seasons" and no "1 episode" for a series whose episodes are not loaded yet. */
class EpisodesKnownTest {
    private fun series(vararg e: Episode) = Item("s", Kind.SERIES, "Show", null, "", null, "g", e.toList())
    private fun ep(season: Int, num: Int, url: String = "http://h/series/u/p/$season$num.mkv") = Episode(season, num, "E", url)

    @Test fun seriesFromTheDatabase_withoutEpisodes_isNotCounted() {
        assertFalse(episodesKnown(series()))
        assertEquals("", seriesInfo(series()))
        assertEquals("", seriesCountText(series()))
    }

    @Test fun xtreamPlaceholder_isNotCounted() {
        val url = XtreamLogic.lazyEntry(XtreamLogic.Acct("http://h", "u", "p"), xtreamSeries()).lines().last()
        val s = series(ep(1, 1, url))
        assertTrue(XtreamLogic.hasPlaceholder(s))
        assertFalse(episodesKnown(s))
        assertEquals("", seriesInfo(s))
    }

    @Test fun loadedEpisodes_areCounted() {
        val s = series(ep(1, 1), ep(1, 2), ep(2, 1))
        assertTrue(episodesKnown(s))
        assertEquals("2 Staffeln · 3 Folgen", seriesInfo(s))
        assertEquals("1 Staffel · 1 Folge", seriesInfo(series(ep(1, 1))))
    }

    private fun xtreamSeries() = XtreamLogic.seriesOf(mapOf("series_id" to "7", "name" to "Show", "category_id" to "1"), mapOf("1" to "G"))!!
}
