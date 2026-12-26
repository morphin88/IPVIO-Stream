package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-368 (#434): a series carries the provider's date, so "Recently added" sorts series newest first (pure, no Android). */
class SeriesAddedDateTest {

    private val a = XtreamLogic.Acct("http://s.tv:80", "u", "p")

    private fun series(m3u: String) =
        M3uParser.parseLines(m3u.trimIndent().lineSequence(), emptySet()).items.filter { it.kind == Kind.SERIES }

    @Test fun placeholderWritesTheDateOnlyWhenKnown() {
        assertTrue(XtreamLogic.lazyEntry(a, XtreamLogic.Series("1", "Show", null, "G", 1700000000L)).contains(" added=\"1700000000\""))
        assertFalse(XtreamLogic.lazyEntry(a, XtreamLogic.Series("1", "Show", null, "G", 0L)).contains("added"))
    }

    @Test fun parserCarriesTheDateIntoTheSeries() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="G" added="1700000000",Show S01E01
            http://s.tv:80/series/u/p/11.xtser
        """).single()
        assertEquals(1700000000L, s.added)
    }

    @Test fun noDateMeansZero() {
        assertEquals(0L, series("""
            #EXTM3U
            #EXTINF:-1 group-title="G",Show S01E01
            http://s.tv:80/series/u/p/11.xtser
        """).single().added)
    }

    @Test fun recentlyAddedPutsTheNewestSeriesFirst() {
        val items = series("""
            #EXTM3U
            #EXTINF:-1 group-title="G" added="100",Old S01E01
            http://s.tv:80/series/u/p/1.xtser
            #EXTINF:-1 group-title="G" added="300",New S01E01
            http://s.tv:80/series/u/p/2.xtser
            #EXTINF:-1 group-title="G" added="200",Mid S01E01
            http://s.tv:80/series/u/p/3.xtser
        """)
        assertEquals(listOf("New", "Mid", "Old"), RecentSortLogic.newestFirst(items) { it.added }.map { it.title })
    }
}
