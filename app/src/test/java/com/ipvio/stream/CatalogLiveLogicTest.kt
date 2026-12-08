package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-108d: pure logic of the live channels in the playlist database (meta values, live query, memory check, comparison). */
class CatalogLiveLogicTest {

    private val mb = 1024L * 1024

    @Test
    fun epgAddressesKeepTheirOrder() {
        val urls = listOf("http://b.tv/xmltv.php?username=u&password=p", "http://a.tv/epg.xml.gz")
        assertEquals(urls, CatalogLiveLogic.decodeEpg(CatalogLiveLogic.encodeEpg(urls)))
        assertEquals(emptyList<String>(), CatalogLiveLogic.decodeEpg(CatalogLiveLogic.encodeEpg(emptyList())))
        assertEquals(emptyList<String>(), CatalogLiveLogic.decodeEpg(null))
    }

    @Test
    fun catchupSurvivesInSeveralRows() {
        val m = (1..500).associate { "ch$it" to CatchupInfo(it % 4, it % 8, "http://s.tv/{utc}/$it?d={duration:60}") }
        val rows = CatalogLiveLogic.encodeCatchup(m, chunk = 2_000)
        assertTrue(rows.size > 5)
        assertTrue(rows.all { it.second.length <= 2_000 && CatalogLiveLogic.isCatchupKey(it.first) })
        assertEquals(rows.map { it.first }.sorted(), rows.map { it.first })   // key order = write order
        assertEquals(m, CatalogLiveLogic.decodeCatchup(rows.map { it.second }))
        assertEquals(rows, CatalogLiveLogic.encodeCatchup(m, chunk = 2_000))      // stable
    }

    @Test
    fun catchupWithSeparatorsOrEmptySourceIsHandled() {
        val m = mapOf("a" to CatchupInfo(1, 3), "b\u0001x" to CatchupInfo(1, 3), "c" to CatchupInfo(2, 7, "x\u0002y"))
        assertEquals(mapOf("a" to CatchupInfo(1, 3)), CatalogLiveLogic.decodeCatchup(CatalogLiveLogic.encodeCatchup(m).map { it.second }))
        assertEquals(emptyList<Pair<String, String>>(), CatalogLiveLogic.encodeCatchup(emptyMap()))
        assertEquals(emptyMap<String, CatchupInfo>(), CatalogLiveLogic.decodeCatchup(listOf("", "broken", "x\u0002y\u00021\u0002s")))
    }

    @Test
    fun metaIsParsed() {
        val rows = listOf(
            "live.first" to "3", "live.last" to "900", "epg" to "http://a/e.xml", "hidden" to "EN\u0001FR", "titles" to "5"
        ) + CatalogLiveLogic.Range().also { it.add(1) }.meta()
        val m = CatalogLiveLogic.Meta.parse(rows)
        assertEquals(1L, m.first)   // the later row wins, as in SQLite's meta (one row per key)
        assertEquals(1L, m.last)
        assertEquals(listOf("http://a/e.xml"), m.epg)
        assertEquals(setOf("EN", "FR"), m.hidden)
        val empty = CatalogLiveLogic.Meta.parse(emptyList())
        assertEquals(0L, empty.first)
        assertEquals(emptySet<String>(), empty.hidden)
    }

    @Test
    fun rangeTracksFirstAndLastLiveRow() {
        val r = CatalogLiveLogic.Range()
        assertEquals(emptyList<Pair<String, String>>(), r.meta())
        for (id in listOf(4L, 5L, 9L)) r.add(id)
        assertEquals(listOf("live.first" to "4", "live.last" to "9"), r.meta())
        assertEquals(3, r.n)
    }

    @Test
    fun liveQueryUsesRangeOnlyWhenRowsAreClose() {
        val packed = CatalogLiveLogic.liveQuery(CatalogLogic.COLS, 1, 30_000, 30_000)
        assertTrue(packed.range)
        assertEquals(listOf("1", "30000", "0"), packed.args.toList())
        val spread = CatalogLiveLogic.liveQuery(CatalogLogic.COLS, 1, 500_000, 30_000)
        assertFalse(spread.range)
        assertTrue(spread.sql.endsWith("ORDER BY rowid"))
        assertFalse(CatalogLiveLogic.liveQuery(CatalogLogic.COLS, 0, 0, 30_000).range)   // older file without the range
        for (q in listOf(packed, spread)) {
            assertEquals(q.args.size, q.sql.count { it == '?' })
            assertFalse("C2: every argument is cast", Regex("""(=|BETWEEN|AND)\s*\?""").containsMatchIn(q.sql))
            // R4: nothing SQLite 3.9.2 lacks
            for (w in listOf("OVER(", "RETURNING", "ON CONFLICT", "json_", "FILTER(")) assertFalse(w, q.sql.contains(w, ignoreCase = true))
        }
        assertTrue(CatalogLiveLogic.CU_SQL.contains("substr(k, 1, 3) = 'cu.'"))
        assertTrue(CatalogLogic.META_SQL.contains("substr(k, 1, 3) <> 'cu.'"))
    }

    @Test
    fun memoryCheckFollowsTheLowEndProfile() {
        val heap = 256 * mb
        // 256 MB heap: a quarter (64 MB) allows about 111,000 channels at 600 B
        assertTrue(CatalogLiveLogic.fits(30_000, heap, 40 * mb))
        assertTrue(CatalogLiveLogic.fits(100_000, heap, 40 * mb))
        assertFalse(CatalogLiveLogic.fits(120_000, heap, 40 * mb))
        // half of what is free: with 200 MB used only 28 MB may be taken
        assertFalse(CatalogLiveLogic.fits(60_000, heap, 200 * mb))
        assertTrue(CatalogLiveLogic.fits(0, heap, heap))
        assertTrue(CatalogLiveLogic.enoughHeap(heap, 200 * mb))
        assertFalse(CatalogLiveLogic.enoughHeap(heap, 240 * mb))
    }

    @Test
    fun firstDifferenceFindsChangedOrMissingChannels() {
        val a = (1..5).map { Item("$it", Kind.LIVE, "Ch $it", null, "http://s/$it", null, "News", tvgId = "c$it") }
        assertEquals(-1, CatalogLiveLogic.firstDifference(a, a.map { it.copy() }))
        assertEquals(2, CatalogLiveLogic.firstDifference(a, a.mapIndexed { i, it -> if (i == 2) it.copy(tvgId = "x") else it }))
        assertEquals(4, CatalogLiveLogic.firstDifference(a, a.take(4)))
        assertEquals(0, CatalogLiveLogic.firstDifference(a, a.reversed()))
    }

    @Test
    fun storedLiveChannelsGiveTheSameList() {
        // writer side → reader side for live rows (the same encoding the database uses)
        val pre = "http://server.tv:8080/user/pass/"
        val live = (1..300).map {
            Item("$it", Kind.LIVE, "Channel $it", null, pre + it, if (it % 3 == 0) null else "http://logo.tv/$it.png",
                "DE | Group ${it % 7}", tvgId = if (it % 5 == 0) null else "c$it.de", lang = "DE", quality = if (it % 2 == 0) "HD" else null)
        }
        val t = CatalogLogic.PrefixTable()
        val groups = HashMap<String, Int>()
        val rows = live.mapIndexed { i, it -> CatalogLogic.rowFor(it, i + 1L, groups.getOrPut(it.group) { groups.size + 1 }, t) }
        val names = groups.entries.associate { it.value to it.key }
        val read = rows.mapNotNull { CatalogLogic.toItem(it, { id -> t.text(id) }, { g -> names[g] }) }
        assertEquals(-1, CatalogLiveLogic.firstDifference(live, read))
    }

    @Test
    fun testLineHasNumbersOnly() {
        val l = CatalogLiveLogic.testLine(30_000, 450, true, -1, true, 2, true, 1200, 256 * mb)
        assertEquals(
            "Database live test: 30000 channels in 450 ms (15 ms per 1,000, range), same as list: yes, EPG addresses 2 (same), " +
                "catch-up 1200 (same), about 18.0 MB, fits: yes",
            l
        )
        assertTrue(CatalogLiveLogic.testLine(10, 1, false, 3, null, 0, null, 0, 256 * mb).contains("same as list: no (first difference at 3)"))
    }
}
