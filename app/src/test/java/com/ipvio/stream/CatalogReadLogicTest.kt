package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-108c: pure read logic of the playlist database (rows back to items, query texts, paging maths, meta counts). */
class CatalogReadLogicTest {

    private val pre = "http://server.tv:8080/movie/user/pass/"

    private fun roundTrip(items: List<Item>): List<Item?> {
        val t = CatalogLogic.PrefixTable()
        val groups = HashMap<String, Int>()
        val rows = items.mapIndexed { i, it -> CatalogLogic.rowFor(it, i + 1L, groups.getOrPut(it.group) { groups.size + 1 }, t) }
        val names = groups.entries.associate { it.value to it.key }
        return rows.map { CatalogLogic.toItem(it, { id -> t.text(id) }, { g -> names[g] }) }
    }

    @Test
    fun storedRowGivesTheSameItem() {
        val items = listOf(
            Item("1", Kind.MOVIE, "Inception", 2010, pre + "1.mkv", "http://img.tmdb.org/t/p/w300/abc.jpg", "Action", quality = "FHD",
                lang = "EN", src = 0, added = 1_700_000_000L, tmdb = 27205),
            Item("2", Kind.LIVE, "Das Erste HD", null, "http://server.tv:8080/user/pass/77", null, "DE | News", tvgId = "daserste.de", lang = "DE"),
            Item("s_9", Kind.SERIES, "Dark", 0, "", "http://img.tmdb.org/t/p/w300/", "Serien", lang = "DE", src = 2),   // logo = prefix
            Item("4", Kind.MOVIE, "Amélie | Ünïcode", null, "x.ts", "short.png", "Ä Ö", lang = "?"),                    // no prefixes
            Item("5", Kind.MOVIE, "No logo", 1999, pre + "5.mp4", null, "Action")
        )
        assertEquals(items, roundTrip(items))
        // Item.mk (T-099 key) also survives
        assertEquals(items.map { it.mk }, roundTrip(items).map { it!!.mk })
    }

    @Test
    fun damagedRowsAreSkipped() {
        val r = CatalogLogic.Row(1, "1", 1, "T", null, 5, "a.ts", 0, null, 3, null, null, "?", 0, 0, 0)
        assertNull(CatalogLogic.toItem(r, { null }, { "G" }))            // unknown prefix
        assertNull(CatalogLogic.toItem(r, { "http://h.tv/x/" }, { null }))   // unknown category
        val k = CatalogLogic.Row(1, "1", 7, "T", null, 0, "a.ts", 0, null, 3, null, null, "?", 0, 0, 0)
        assertNull(CatalogLogic.toItem(k, { null }, { "G" }))            // unknown kind
        val ok = CatalogLogic.toItem(r, { "http://h.tv/x/" }, { "G" })!!
        assertEquals("http://h.tv/x/a.ts", ok.url)
        assertNull(ok.logo)
    }

    @Test
    fun episodesComeBackAsEpisodeTable() {
        val eps = (1..12).map { Episode(1 + it / 7, it, EpTitles.of(it), "http://server.tv:8080/series/u/p/$it.mkv", emptyList(), "HD") }
        val t = CatalogLogic.PrefixTable()
        val b = CatalogLogic.encodeEpisodes(eps, t)
        val back = CatalogLogic.episodeTable(b.pre, b.data) { t.text(it) }
        assertTrue(back is EpisodeTable)
        assertEquals(eps, back.toList())
        assertEquals(2, seasonCount(Item("s", Kind.SERIES, "X", null, "", null, "g", back)))
    }

    @Test
    fun pageQueriesUseKeysetAndTheRightIndex() {
        val A = CatalogLogic.ARG
        val S = CatalogLogic.Sort.PROVIDER
        val cat = CatalogLogic.pageSql(S, inCategory = true, reverse = false)
        assertTrue(cat, cat.contains("kind = $A AND grp = $A AND ord > $A") && cat.endsWith("ORDER BY ord LIMIT 61"))
        val catRev = CatalogLogic.pageSql(S, inCategory = true, reverse = true)
        assertTrue(catRev, catRev.contains("ord < $A") && catRev.contains("ORDER BY ord DESC"))
        // category in a rank order: the unary + keeps SQLite on (kind, grp, ord)
        val catTitle = CatalogLogic.pageSql(CatalogLogic.Sort.TITLE, inCategory = true, reverse = false)
        assertTrue(catTitle, catTitle.contains("+rank_title > $A") && catTitle.contains("ORDER BY +rank_title"))
        // whole kind in a rank order: matches the partial index item_rt
        val all = CatalogLogic.pageSql(CatalogLogic.Sort.NEW, inCategory = false, reverse = false)
        assertTrue(all, all.contains("kind = $A AND rank_new IS NOT NULL AND rank_new > $A") && all.contains("ORDER BY rank_new LIMIT"))
        // whole kind in provider order: playlist position
        val pos = CatalogLogic.pageSql(S, inCategory = false, reverse = true)
        assertTrue(pos, pos.contains("+kind = $A AND rowid < $A") && pos.contains("ORDER BY rowid DESC"))
        // every page reads the card columns plus its key as the last column
        for (s in CatalogLogic.Sort.values()) for (c in listOf(true, false)) {
            val q = CatalogLogic.pageSql(s, c, false)
            assertTrue(q.startsWith("SELECT ${CatalogLogic.COLS}, ${CatalogLogic.keyColumn(s, c)} FROM item"))
        }
        assertEquals(CatalogLogic.COLS_N, CatalogLogic.COLS.split(',').size)
        // Android binds every argument as text: no bare "?" may be compared with a column without affinity ("+col")
        for (s in CatalogLogic.Sort.values()) for (c in listOf(true, false)) for (r in listOf(true, false)) {
            val q = CatalogLogic.pageSql(s, c, r)
            assertFalse(q, Regex("""\+\w+ [=<>] \?""").containsMatchIn(q))
            assertEquals(q, q.count { it == '?' }, Regex.escape(A).toRegex().findAll(q).count())
        }
        assertEquals(0L, CatalogLogic.startKey(false))
        assertEquals(Long.MAX_VALUE, CatalogLogic.startKey(true))
    }

    @Test
    fun newestWithoutDatesPagesBackwards() {
        val N = CatalogLogic.Sort.NEW
        assertTrue(CatalogLogic.effectiveReverse(N, false, dated = 0))
        assertFalse(CatalogLogic.effectiveReverse(N, false, dated = 5))
        assertFalse(CatalogLogic.effectiveReverse(N, true, dated = 0))
        assertFalse(CatalogLogic.effectiveReverse(CatalogLogic.Sort.TITLE, false, dated = 0))
    }

    @Test
    fun pageKnowsWhetherMoreFollow() {
        val p = CatalogLogic.Page.of((1..61).toList(), { it * 10L })
        assertEquals(60, p.rows.size)
        assertTrue(p.more)
        assertEquals(600L, p.last)
        val q = CatalogLogic.Page.of((1..3).toList(), { it.toLong() })
        assertFalse(q.more)
        assertArrayEquals(longArrayOf(1, 2, 3), q.keys)
        assertNull(CatalogLogic.Page.of(emptyList<Int>(), { 0L }).last)
    }

    /** Simulates the stored keys of a scope and checks that the key maths reaches the title at every position. */
    @Test
    fun positionsOfDenseScopes() {
        val P = CatalogLogic.Sort.PROVIDER
        val T = CatalogLogic.Sort.TITLE
        val movies = 250; val series = 40
        // category in provider order: ord 1..n
        for (rev in listOf(false, true)) {
            val keys = (1L..37L).toList().let { if (rev) it.reversed() else it }
            for (i in 0..36) {
                val k = CatalogLogic.keyBefore(P, true, rev, i, 37, 0)!!
                val first = keys.first { if (rev) it < k else it > k }
                assertEquals(keys[i], first)
                assertEquals(i, CatalogLogic.indexOfKey(P, true, rev, keys[i], 37, 0))
            }
        }
        // whole kind in a rank order: movies 1..250, series 251..290
        for (kind in listOf(Kind.MOVIE, Kind.SERIES)) for (rev in listOf(false, true)) {
            val base = CatalogLogic.rankBase(kind, movies)
            val n = if (kind == Kind.MOVIE) movies else series
            val keys = (base until base + n).toList().let { if (rev) it.reversed() else it }
            for (i in 0 until n) {
                val k = CatalogLogic.keyBefore(T, false, rev, i, n, base)!!
                assertEquals(keys[i], keys.first { if (rev) it < k else it > k })
                assertEquals(i, CatalogLogic.indexOfKey(T, false, rev, keys[i], n, base))
            }
        }
        assertEquals(251L, CatalogLogic.rankBase(Kind.SERIES, movies))
        // keys with gaps: no position maths
        assertNull(CatalogLogic.keyBefore(P, false, false, 3, 100, 1))
        assertNull(CatalogLogic.keyBefore(T, true, false, 3, 100, 1))
        assertNull(CatalogLogic.indexOfKey(T, true, false, 3, 100, 1))
        assertNull(CatalogLogic.keyBefore(P, true, false, 101, 100, 0))
        assertNull(CatalogLogic.indexOfKey(P, true, false, 0, 100, 0))
    }

    @Test
    fun pageWindowAroundTheFocus() {
        assertEquals(0, CatalogLogic.pageOf(59))
        assertEquals(1, CatalogLogic.pageOf(60))
        assertEquals(0..1, CatalogLogic.window(0, 200))
        assertEquals(1..3, CatalogLogic.window(2, 1000))
        assertEquals(2..3, CatalogLogic.window(9, 200))   // 200 titles = pages 0..3
        assertTrue(CatalogLogic.window(0, 0).isEmpty())
        assertEquals(0..0, CatalogLogic.window(0, 10, radius = 2))
    }

    @Test
    fun idLookupsKeepTheRequestedOrder() {
        val ids = (1..1203).map { "id$it" }
        val ch = CatalogLogic.chunks(ids + listOf("id5", "id7"))
        assertEquals(listOf(500, 500, 203), ch.map { it.size })
        assertEquals(ids, ch.flatten())
        val sql = CatalogLogic.byIdsSql(3)
        assertTrue(sql, sql.endsWith("WHERE id IN (?,?,?) ORDER BY rowid"))
        // rows come in playlist order; id "b" twice (same address in two categories): its first row wins
        data class R(val rowid: Long, val id: String)
        val rows = listOf(R(1, "c"), R(2, "b"), R(3, "a"), R(4, "b"))
        assertEquals(listOf(R(3, "a"), R(2, "b")), CatalogLogic.inRequestOrder(listOf("a", "x", "b", "a"), rows) { it.id })
        assertEquals(listOf(R(4, "b"), R(1, "c")), CatalogLogic.inRowidOrder(longArrayOf(4, 9, 1), rows) { it.rowid })
    }

    @Test
    fun languageVersionsFromTheMergeKey() {
        val a = Item("1", Kind.MOVIE, "Title|With|Bars", 1999, "u", null, "g", lang = "DE")
        val (key, kind) = CatalogLogic.mergeKeyOfMk(a.mk)!!
        assertEquals(CatalogLogic.mergeKey(a.title, a.year), key)
        assertEquals(1, kind)
        assertEquals(CatalogLogic.mergeKey("Dark", null) to 2, CatalogLogic.mergeKeyOfMk(Item("s", Kind.SERIES, "Dark", null, "", null, "g").mk))
        assertNull(CatalogLogic.mergeKeyOfMk(Item("l", Kind.LIVE, "Ch", null, "u", null, "g").mk))   // live: no versions stored
        assertNull(CatalogLogic.mergeKeyOfMk("garbage"))
        // first of each language in playlist order, as LangMergeLogic.versions keeps them
        val rows = listOf("DE" to 1, "EN" to 2, "DE" to 3, "TR" to 4, "EN" to 5)
        assertEquals(listOf("DE" to 1, "EN" to 2, "TR" to 4), CatalogLogic.firstPerLang(rows) { it.first })
        assertTrue(CatalogLogic.VERSIONS_SQL.contains("merge_key IS NOT NULL AND merge_key = ? AND kind = ?"))
        assertTrue(CatalogLogic.TMDB_VERSIONS_SQL.contains("tmdb IS NOT NULL AND tmdb = ? AND kind = ?"))
    }

    @Test
    fun countsAreReadBackFromMeta() {
        val c = CatalogLogic.Counts()
        repeat(3) { c.add(1, "DE", 2, dated = it == 0) }
        c.add(1, "EN", 5, dated = false)
        c.add(2, "DE", 7, dated = true)
        c.add(0, "?", 1, dated = false)
        val rows = c.meta() + listOf("schema" to "1", "titles" to "6", "episodes" to "40", "groups" to "7", "keys" to "123456789012",
            "lang.counts" to "x", "complete" to "1", "n.gx" to "9")
        val m = CatalogLogic.MetaCounts.parse(rows)
        assertTrue(m.complete)
        assertEquals(1, m.schema); assertEquals(6, m.titles); assertEquals(40, m.episodes); assertEquals(123456789012L, m.keysStamp)
        assertEquals(4, m.count(Kind.MOVIE)); assertEquals(1, m.dated(Kind.MOVIE)); assertEquals(1, m.count(Kind.SERIES)); assertEquals(1, m.count(Kind.LIVE))
        assertEquals(3, m.count(2)); assertEquals(1, m.dated(2)); assertEquals(1, m.count(7)); assertEquals(0, m.count(99))
        assertEquals(mapOf("DE" to 3, "EN" to 1), m.langs(Kind.MOVIE))
        assertFalse(CatalogLogic.MetaCounts.parse(listOf("schema" to "1")).complete)
    }

    @Test
    fun sizeLineHasOnlyNumbers() {
        val m = CatalogLogic.MetaCounts.parse(listOf("titles" to "500000", "episodes" to "2600000", "groups" to "3200", "n.k1" to "400000"))
        val ok = CatalogLogic.sizeLine(143_000_000L, 9_400_000L, 500_000, m)
        assertEquals("Database: 143.0 MB, search keys 9.4 MB, 500000 rows (live 0, movies 400000, series 0), 2600000 episodes, 3200 categories", ok)
        assertTrue(CatalogLogic.sizeLine(1, 1, 499_999, m).contains("499999 rows, expected 500000"))
        assertTrue(ok.length <= 160)
        assertEquals("0.0", CatalogLogic.mb(0)); assertEquals("0.4", CatalogLogic.mb(420_000)); assertEquals("1.0", CatalogLogic.mb(999_999))
    }
}
