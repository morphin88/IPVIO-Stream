package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-108 (F29): one read for both checks gives the same categories as the two separate reads before. */
class ScanGroupsTest {
    @Test
    fun oneReadEqualsTheTwoChecks() {
        val text = """
            #EXTM3U
            #EXTINF:-1 group-title="DE | Sport",Sky 1
            http://h/live/u/p/1.ts
              #EXTINF:-1 group-title="EN | Movies",Film
            http://h/movie/u/p/2.mkv
            #EXTINF:-1 group-title="EN | Series",Show S01E01

            http://h/series/u/p/3.mkv
            #EXTINF:-1,No group
            http://h/movie/u/p/4.mkv
            #EXTINF:-1 group-title="Kids",Cartoon
            #EXTGRP:Other
            http://h/series/u/p/5.mkv
        """.trimIndent() + "\n  #EXTINF:-1 group-title=\"Indented\",X\nhttp://h/movie/u/p/6.mkv\n"
        val lines = text.lineSequence().toList()
        val s = LoadLogic.scanGroups(lines.asSequence())
        // live-category check before: every line that starts with #EXTINF (not trimmed)
        val all = HashSet<String>()
        for (l in lines) if (l.startsWith("#EXTINF")) LoadLogic.groupTitle(l)?.let { all.add(LoadLogic.normGroup(it)) }
        assertEquals(all, s.all)
        val v = LoadLogic.vodGroups(lines.asSequence())
        assertEquals(v.movies, s.vod.movies)
        assertEquals(v.series, s.vod.series)
        var calls = 0
        LoadLogic.scanGroups(List(45_000) { "x" }.asSequence()) { calls++ }
        assertEquals(2, calls)
    }
}
