package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-227d: the parser carries the provider's TMDB id of a series into its item (pure, no Android). */
class SeriesTmdbParseTest {

    private fun series(m3u: String, flags: Set<String> = emptySet()) =
        M3uParser.parseLines(m3u.trimIndent().lineSequence(), flags).items.filter { it.kind == Kind.SERIES }

    @Test fun placeholderLineCarriesTheId() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="Serien" tmdb="1396",Breaking Bad S01E01
            http://s.tv:80/series/u/p/11.xtser
        """).single()
        assertEquals(1396, s.tmdb)
        assertEquals("s_breaking bad", s.id)
    }

    @Test fun noIdMeansZeroAndTheIdIsUnchanged() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="Serien",Breaking Bad S01E01
            http://s.tv:80/series/u/p/11.xtser
        """).single()
        assertEquals(0, s.tmdb)
        assertEquals("s_breaking bad", s.id)
    }

    @Test fun firstNonZeroValueOfTheSeriesEntriesWins() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="Serien",Show S01E01
            http://s.tv/series/u/p/1.mkv
            #EXTINF:-1 group-title="Serien" tmdb="77",Show S01E02
            http://s.tv/series/u/p/2.mkv
            #EXTINF:-1 group-title="Serien" tmdb="88",Show S01E03
            http://s.tv/series/u/p/3.mkv
        """).single()
        assertEquals(77, s.tmdb)
        assertEquals(3, s.episodes.size)
    }

    @Test fun nonDigitValueGivesZero() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="Serien" tmdb="abc",Show S01E01
            http://s.tv/series/u/p/1.mkv
        """).single()
        assertEquals(0, s.tmdb)
    }

    @Test fun joinedSeasonsTakeTheFirstId() {
        val s = series("""
            #EXTM3U
            #EXTINF:-1 group-title="Serien" tmdb="5",Show S01 S01E01
            http://s.tv:80/series/u/p/11.xtser
            #EXTINF:-1 group-title="Serien" tmdb="6",Show S02 S01E01
            http://s.tv:80/series/u/p/12.xtser
        """, setOf(LangTagLogic.MERGE_SEASONS)).single()
        assertEquals("s_show", s.id)
        assertEquals(5, s.tmdb)
    }
}
