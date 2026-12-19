package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverPoolLogic.Stamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-275c: rules of the Discover candidate pool (keys, candidates, one per title, cap, validity, cache file, top-up). */
class DiscoverPoolLogicTest {
    private fun cand(id: String, tmdb: Int, tv: Boolean = false, runtime: Int? = null, rating: Double? = 7.0, votes: Int = 500) =
        DiscoverPoolLogic.candidate(id, tmdb, tv, listOf(28, 12), runtime, rating, votes, "Group $id", "Title $id")!!

    @Test fun gate_needsMainSwitchAndKey() {
        assertTrue(DiscoverPoolLogic.mayBuild(on = true, keyWorks = true))
        assertFalse(DiscoverPoolLogic.mayBuild(on = false, keyWorks = true))
        assertFalse(DiscoverPoolLogic.mayBuild(on = true, keyWorks = false))
        assertFalse(DiscoverPoolLogic.mayBuild(on = false, keyWorks = false))
    }

    @Test fun vodKeys_keepMoviesAndSeriesOnly() {
        val keys = listOf("MOVIE|matrix|1999", "SERIES|dark|2017", "LIVE|news|0", "P|MOVIE|x|0", "movie|lower|0")
        assertEquals(listOf("MOVIE|matrix|1999", "SERIES|dark|2017"), DiscoverPoolLogic.vodKeys(keys))
    }

    @Test fun candidate_needsTmdbMatchAndGenre() {
        assertNull(DiscoverPoolLogic.candidate("1", 0, false, listOf(28), null, null, 0, "", ""))
        assertNull(DiscoverPoolLogic.candidate("1", -1, false, listOf(28), null, null, 0, "", ""))
        assertNull(DiscoverPoolLogic.candidate("1", 603, false, emptyList(), null, null, 0, "", ""))
        assertNull(DiscoverPoolLogic.candidate("", 603, false, listOf(28), null, null, 0, "", ""))
        val c = DiscoverPoolLogic.candidate("42", 1399, true, listOf(18, 10765), 0, 8.4, -3, "Series DE", "Thrones")!!
        assertEquals("t:1399", c.tmdbKey)
        assertTrue(c.isTv)
        assertNull("runtime 0 means unknown", c.runtime)
        assertEquals(0, c.votes)
        assertEquals("42", c.itemId)
    }

    @Test fun collector_oneEntryPerTmdbTitle_bestLanguageWins_orderKept() {
        val col = DiscoverPoolLogic.Collector(DiscoverPoolLogic.langRank(listOf("DE", "EN")))
        col.add(cand("a-fr", 603), "FR")
        col.add(cand("b-en", 604), "EN")
        col.add(cand("a-de", 603), "DE")   // better language: replaces a-fr, keeps its place
        col.add(cand("a-en", 603), "EN")   // worse than DE: ignored
        col.add(cand("b-en2", 604), "EN")  // same rank: the first stays
        col.add(cand("c-tv", 603, tv = true), "?")   // series 603 is another title than movie 603
        assertEquals(listOf("a-de", "b-en", "c-tv"), col.result().map { it.itemId })
        assertEquals(3, col.size)
    }

    @Test fun cap_keepsBestWeightedRating_inPlaylistOrder() {
        val all = listOf(
            cand("low", 1, rating = 5.0, votes = 5000),
            cand("fewVotes", 2, rating = 10.0, votes = 3),
            cand("top", 3, rating = 8.5, votes = 9000),
            cand("good", 4, rating = 7.8, votes = 4000)
        )
        assertEquals(all, DiscoverPoolLogic.cap(all, 4))
        assertEquals(listOf("top", "good"), DiscoverPoolLogic.cap(all, 2).map { it.itemId })
        assertEquals(listOf("fewVotes", "top", "good"), DiscoverPoolLogic.cap(all, 3).map { it.itemId })
    }

    @Test fun stale_onOtherSourceOrFilters_orClearMetadataGrowth() {
        val f = DiscoverPoolLogic.filters(listOf("FR", "AR"), adultHidden = true, ignoredVersion = 2)
        assertEquals(f, DiscoverPoolLogic.filters(setOf("AR", "FR"), true, 2))
        val built = Stamp("db:7:111", f, 10_000)
        assertTrue(DiscoverPoolLogic.stale(null, built))
        assertFalse(DiscoverPoolLogic.stale(built, built))
        assertTrue(DiscoverPoolLogic.stale(built, built.copy(source = "db:7:112")))
        assertTrue(DiscoverPoolLogic.stale(built, built.copy(filters = DiscoverPoolLogic.filters(listOf("FR"), true, 2))))
        assertTrue(DiscoverPoolLogic.stale(built, built.copy(filters = DiscoverPoolLogic.filters(listOf("FR", "AR"), false, 2))))
        assertFalse("fewer titles with metadata", DiscoverPoolLogic.stale(built, built.copy(metaCount = 9_000)))
        assertFalse("small growth", DiscoverPoolLogic.stale(built, built.copy(metaCount = 10_999)))
        assertTrue("10 % or 1,000 titles", DiscoverPoolLogic.stale(built, built.copy(metaCount = 11_000)))
        val small = Stamp("mem:1:50", f, 50)
        assertFalse(DiscoverPoolLogic.stale(small, small.copy(metaCount = 54)))
        assertTrue(DiscoverPoolLogic.stale(small, small.copy(metaCount = 55)))
        assertTrue("from no metadata to some", DiscoverPoolLogic.stale(small.copy(metaCount = 0), small.copy(metaCount = 1)))
    }

    @Test fun cacheFile_roundTrip() {
        val stamp = Stamp("db:-5:123456789", DiscoverPoolLogic.filters(listOf("FR"), false, 0), 321)
        val pool = listOf(
            cand("m1", 603, runtime = 136, rating = 8.2, votes = 25000),
            DiscoverPoolLogic.candidate("s:9", 1399, true, listOf(18, 10765, 10759), null, null, 0, "Séries | HD", "Game of Thrones (2011)")!!
        )
        val text = DiscoverPoolLogic.encode(stamp, pool)
        val lines = text.trimEnd('\n').split('\n')
        assertEquals(stamp, DiscoverPoolLogic.decodeStamp(lines[0]))
        assertEquals(pool, DiscoverPoolLogic.decodeLines(lines.drop(1).asSequence()))
        val sb = StringBuilder()
        DiscoverPoolLogic.encodeTo(sb, stamp, pool)
        assertEquals(text, sb.toString())
    }

    @Test fun cacheFile_tabsAndBreaksInTextBecomeSpaces_badItemIdLeftOut() {
        val stamp = Stamp("db:1:2", "", 1)
        val tricky = DiscoverPoolLogic.candidate("ok", 5, false, listOf(35), 90, 6.0, 10, "A\tB", "Line\nbreak\r")!!
        val badId = DiscoverPoolLogic.candidate("x\ty", 6, false, listOf(35), 90, 6.0, 10, "G", "T")!!
        val lines = DiscoverPoolLogic.encode(stamp, listOf(tricky, badId)).trimEnd('\n').split('\n')
        assertEquals(2, lines.size)
        val back = DiscoverPoolLogic.decodeLines(lines.drop(1).asSequence())
        assertEquals(listOf("ok"), back.map { it.itemId })
        assertEquals("A B", back[0].group)
        assertEquals("Line break ", back[0].title)
    }

    @Test fun cacheFile_damagedOrOtherFormatIsIgnored() {
        assertNull(DiscoverPoolLogic.decodeStamp(null))
        assertNull(DiscoverPoolLogic.decodeStamp(""))
        assertNull(DiscoverPoolLogic.decodeStamp("ipvio-discover-pool\t999\t1\ts\tf"))
        assertNull(DiscoverPoolLogic.decodeStamp("other\t1\t1\ts\tf"))
        assertNull(DiscoverPoolLogic.decodeStamp("ipvio-discover-pool\t1\tx\ts\tf"))
        val good = "id1\tm\t603\t28,12\t\t\t0\tG\tT"
        val bad = listOf(
            "id\tx\t603\t28\t\t\t0\tG\tT",      // type
            "id\tm\tabc\t28\t\t\t0\tG\tT",      // tmdb id
            "id\tm\t603\t\t\t\t0\tG\tT",        // no genre
            "id\tm\t603\t28\tlong\t\t0\tG\tT",  // runtime
            "id\tm\t603\t28\t\t8,1\t0\tG\tT",   // rating
            "id\tm\t603\t28\t\t\t0\tG",         // field count
            ""
        )
        val got = DiscoverPoolLogic.decodeLines((bad + good).asSequence())
        assertEquals(listOf("id1"), got.map { it.itemId })
        assertNull(got[0].runtime)
        assertNull(got[0].rating)
    }

    @Test fun cacheFile_readerStopsAtMax() {
        val lines = (1..50).map { "id$it\tm\t$it\t28\t\t\t0\tG\tT" }
        assertEquals(10, DiscoverPoolLogic.decodeLines(lines.asSequence(), max = 10).size)
    }

    @Test fun fileName_isStable_andRecognised() {
        assertEquals("pool_5.tsv", DiscoverPoolLogic.fileName(5))
        assertEquals("pool_4294967295.tsv", DiscoverPoolLogic.fileName(-1))
        assertTrue(DiscoverPoolLogic.isPoolFile(DiscoverPoolLogic.fileName(-12345)))
        assertFalse(DiscoverPoolLogic.isPoolFile("pool_5.tsv.tmp"))
        assertFalse(DiscoverPoolLogic.isPoolFile("_slim.idx"))
    }

    @Test fun topUp_onlyUnknownRuntimes_bestFirst_bounded() {
        val ranked = listOf(cand("a", 1, runtime = 100), cand("b", 2), cand("c", 3), cand("b", 2), cand("d", 4))
        assertEquals(listOf("b", "c", "d"), DiscoverPoolLogic.topUpIds(ranked))
        assertEquals(listOf("b", "c"), DiscoverPoolLogic.topUpIds(ranked, max = 2))
        assertEquals(emptyList<String>(), DiscoverPoolLogic.topUpIds(ranked, max = -1))
        val many = (1..100).map { cand("x$it", it) }
        assertEquals(DiscoverPoolLogic.TOP_UP_MAX, DiscoverPoolLogic.topUpIds(many).size)
    }

    @Test fun withRuntimes_fillsOnlyUnknown_keepsOrder() {
        val pool = listOf(cand("a", 1, runtime = 100), cand("b", 2), cand("c", 3))
        val out = DiscoverPoolLogic.withRuntimes(pool, mapOf("a" to 50, "b" to 95, "c" to 0, "zz" to 10))
        assertEquals(listOf("a", "b", "c"), out.map { it.itemId })
        assertEquals(listOf<Int?>(100, 95, null), out.map { it.runtime })
        assertTrue(DiscoverPoolLogic.withRuntimes(pool, emptyMap()) === pool)
    }

    @Test fun poolFeedsTheEngine_itemIdsOnly() {
        val pool = (1..12).map { cand("item$it", 1000 + it, rating = 6.0 + it / 4.0, votes = 1000) }
        val picks = DiscoverLogic.recommend(
            pool, DiscoverLogic.Request(DiscoverLogic.Mood.ACTION, DiscoverLogic.TimeSlot.ANY, DiscoverLogic.ContentType.MOVIES),
            DiscoverLogic.Taste(), DiscoverLogic.Exclusions()
        )
        assertTrue(picks.isNotEmpty())
        assertTrue(picks.all { p -> pool.any { it.itemId == p.itemId } })
    }

    @Test fun lines_areEnglish() {
        assertEquals("Discover pool: 10 titles from 20 titles with metadata (database) in 5 ms", DiscoverPoolLogic.buildLine(true, 20, 10, 5))
        assertEquals("Discover off, skipped", DiscoverPoolLogic.OFF_LINE)
    }
}
