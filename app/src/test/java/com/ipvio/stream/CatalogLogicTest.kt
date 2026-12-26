package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-108b: pure logic of the playlist database (schema text, keys, prefixes, episode blocks, counts). */
class CatalogLogicTest {

    private val allSql = CatalogLogic.TABLES + CatalogLogic.INDEXES + CatalogLogic.DROP + listOf(
        CatalogLogic.INSERT_ITEM, CatalogLogic.INSERT_PREFIX, CatalogLogic.INSERT_GROUP, CatalogLogic.INSERT_EPISODES,
        CatalogLogic.INSERT_META, CatalogLogic.UPDATE_RANKS
    ) + CatalogLogic.Order.values().map { CatalogLogic.rankQuery(it) } +
        // T-108c: read queries
        CatalogLogic.Sort.values().flatMap { s ->
            listOf(true, false).flatMap { cat -> listOf(true, false).map { rev -> CatalogLogic.pageSql(s, cat, rev) } }
        } + listOf(
            CatalogLogic.byIdsSql(1), CatalogLogic.byIdsSql(CatalogLogic.MAX_ARGS), CatalogLogic.byRowidsSql(3),
            CatalogLogic.VERSIONS_SQL, CatalogLogic.TMDB_VERSIONS_SQL, CatalogLogic.EPISODES_SQL, CatalogLogic.EPISODES_BY_ID_SQL, CatalogLogic.META_SQL,
            CatalogLogic.PREFIX_SQL, CatalogLogic.GROUPS_SQL, CatalogLogic.COUNT_SQL
        )

    @Test
    fun sqlUsesOnlyWhatAndroid7Understands() {
        // SQLite 3.9.2 (Android 7): no UPSERT, window functions, RETURNING, FTS5, JSON functions or row values
        val banned = listOf("ON CONFLICT", "DO UPDATE", " OVER", "OVER(", "RETURNING", "FTS5", "JSON", "WINDOW", "GENERATED", "STRICT", "IIF(")
        val rowValue = Regex("""\)\s*(<|>|<=|>=|=)\s*\(""")
        for (s in allSql) {
            val u = s.uppercase()
            for (b in banned) assertFalse("$b in: $s", u.contains(b))
            assertFalse("row value in: $s", rowValue.containsMatchIn(s))
            assertFalse("OFFSET in: $s", u.contains("OFFSET"))   // design rule 2: keyset paging only
        }
    }

    @Test
    fun insertStatementHasOnePlaceholderPerColumn() {
        val cols = CatalogLogic.INSERT_ITEM.substringAfter("(").substringBefore(")").split(',').size
        assertEquals(26, cols)   // T-108e: schema 2 adds tgrp, mkid, lid, dup; schema 3 adds lib
        assertEquals(cols, CatalogLogic.INSERT_ITEM.count { it == '?' })
    }

    @Test
    fun idIndexIsNotUnique() {
        // the same address can be listed in several categories, so the id repeats
        assertTrue(CatalogLogic.INDEXES.none { it.contains("UNIQUE") })
    }

    @Test
    fun rankQueriesCoverMoviesAndSeriesOnly() {
        for (o in CatalogLogic.Order.values()) {
            val q = CatalogLogic.rankQuery(o)
            assertTrue(q.contains("kind IN (1, 2)"))
            assertTrue(q.endsWith("rowid"))   // ties in playlist order, ranks unique
        }
    }

    @Test
    fun kindCodesAreFixed() {
        assertEquals(0, CatalogLogic.kindCode(Kind.LIVE))
        assertEquals(1, CatalogLogic.kindCode(Kind.MOVIE))
        assertEquals(2, CatalogLogic.kindCode(Kind.SERIES))
        for (k in Kind.values()) assertEquals(k, CatalogLogic.kindOf(CatalogLogic.kindCode(k)))
        assertNull(CatalogLogic.kindOf(7))
        assertFalse(CatalogLogic.paged(Kind.LIVE))
        assertTrue(CatalogLogic.paged(Kind.MOVIE) && CatalogLogic.paged(Kind.SERIES))
    }

    @Test
    fun mergeKeyGivesTheSameKeyAsItemMk() {
        val cases = listOf(
            Item("1", Kind.MOVIE, "Inception", 2010, "u", null, "g"),
            Item("2", Kind.SERIES, "Dark", null, "", null, "g"),
            Item("3", Kind.MOVIE, "Amélie | Ünïcode Ä", 2001, "u", null, "g"),
            Item("4", Kind.MOVIE, "Title|With|Bars", 1999, "u", null, "g")
        )
        for (i in cases) assertEquals(i.mk, CatalogLogic.mkOf(i.kind, CatalogLogic.mergeKey(i.title, i.year)))
    }

    @Test
    fun mergeKeySortsAShorterTitleFirst() {
        // "Abc" before "Abc D" whatever the years: the separator is below every printable character
        val a = CatalogLogic.mergeKey("Abc", 2020)
        val b = CatalogLogic.mergeKey("Abc D", 1990)
        assertTrue(a.toByteArray().let { x -> b.toByteArray().let { y -> compareBytes(x, y) < 0 } })
        assertEquals("abc", a.substring(0, a.indexOf(CatalogLogic.SEP)))
    }

    private fun compareBytes(x: ByteArray, y: ByteArray): Int {
        for (i in 0 until minOf(x.size, y.size)) {
            val c = (x[i].toInt() and 0xFF) - (y[i].toInt() and 0xFF)
            if (c != 0) return c
        }
        return x.size - y.size
    }

    @Test
    fun prefixTableSharesBeginnings() {
        val seen = ArrayList<Pair<Int, String>>()
        val t = CatalogLogic.PrefixTable { id, text -> seen.add(id to text) }
        val a = "http://server.tv:8080/movie/user/pass/123.mkv"
        val b = "http://server.tv:8080/movie/user/pass/456.mkv"
        val id = t.idOf(a)
        assertEquals(1, id)
        assertEquals(id, t.idOf(b))
        assertEquals("123.mkv", t.suffix(a, id))
        assertEquals(a, CatalogLogic.join(t.text(id), t.suffix(a, id)))
        assertEquals(listOf(1 to "http://server.tv:8080/movie/user/pass/"), seen)
        // too short for a prefix, or no "/" at all
        assertEquals(0, t.idOf("http://a/x"))
        assertEquals(0, t.idOf("stream"))
        assertEquals("stream", t.suffix("stream", 0))
        assertEquals("", CatalogLogic.join(null, null))
    }

    @Test
    fun prefixTableStopsGrowingAtItsCap() {
        val t = CatalogLogic.PrefixTable(cap = 2)
        assertEquals(1, t.idOf("http://host.example/a/1.ts"))
        assertEquals(2, t.idOf("http://host.example/b/1.ts"))
        assertEquals(0, t.idOf("http://host.example/c/1.ts"))   // full: stored as the whole address
        assertEquals(1, t.idOf("http://host.example/a/2.ts"))   // known ones still work
        assertEquals(2, t.size)
        assertNull(t.text(3))
    }

    @Test
    fun episodesRoundTrip() {
        val pre = "http://server.tv:8080/series/user/pass/"
        val other = "http://backup.tv:8080/series/user/pass/"
        val eps = listOf(
            Episode(1, 1, EpTitles.of(1), pre + "1001.mkv", emptyList(), null),
            Episode(1, 2, EpTitles.of(2), pre + "1002.mkv", emptyList(), "HD"),
            Episode(1, 1050, EpTitles.of(1050), pre + "1050.mkv", emptyList(), "4K"),
            Episode(2, 1, "Pilot – Ünïcode", other + "2001.mp4", emptyList(), "SD"),
            Episode(3, 7, EpTitles.of(7), "x.ts", emptyList(), "FHD"),
            Episode(
                4, 3, EpTitles.of(3), pre + "4003.mkv",
                listOf(
                    Variant(pre + "4003.mkv", "DE · FHD · Serien", "FHD", "DE"),
                    Variant(other + "9003.mkv", "EN · HD", "HD", "EN"),
                    Variant("short.ts", "no lang", null, null)
                ),
                "FHD"
            ),
            Episode(0, 0, EpTitles.of(0), pre + "0.mkv", emptyList(), null)
        )
        val t = CatalogLogic.PrefixTable()
        val b = CatalogLogic.encodeEpisodes(eps, t)
        assertEquals(eps.size, b.count)
        assertEquals(t.idOf(pre), b.pre)   // most episodes share this beginning
        val back = CatalogLogic.decodeEpisodes(b.pre, b.data) { t.text(it) }
        assertEquals(eps, back)
    }

    @Test
    fun episodeBlockIsSmall() {
        val pre = "http://server.tv:8080/series/user/pass/"
        val eps = (1..24).map { Episode(1, it, EpTitles.of(it), pre + (100000 + it) + ".mkv", emptyList(), "HD") }
        val b = CatalogLogic.encodeEpisodes(eps, CatalogLogic.PrefixTable())
        // season, number, flags, quality and "100001.mkv" with its length: about 15 bytes each, no address beginnings
        assertTrue("size ${b.data.size}", b.data.size <= 24 * 15 + 8)
    }

    @Test
    fun emptyEpisodeListRoundTrips() {
        val t = CatalogLogic.PrefixTable()
        val b = CatalogLogic.encodeEpisodes(emptyList(), t)
        assertEquals(emptyList<Episode>(), CatalogLogic.decodeEpisodes(b.pre, b.data) { t.text(it) })
    }

    @Test
    fun countsGoIntoMeta() {
        val c = CatalogLogic.Counts()
        c.add(1, "DE", 3, dated = true)
        c.add(1, "DE", 3, dated = false)
        c.add(1, "EN", 4, dated = false)
        c.add(0, "DE", 1, dated = false)
        c.add(9, "DE", 1, dated = false)   // unknown kind: ignored
        val m = c.meta().toMap()
        assertEquals(4, c.total())
        assertEquals("3", m["n.k1"]); assertEquals("1", m["dated.k1"]); assertEquals("1", m["n.k0"]); assertEquals("0", m["n.k2"])
        assertEquals("2", m["n.k1.DE"]); assertEquals("1", m["n.k1.EN"]); assertEquals("1", m["n.k0.DE"])
        assertEquals("2", m["n.g3"]); assertEquals("1", m["dated.g3"]); assertEquals("1", m["n.g4"]); assertEquals("0", m["dated.g4"])
    }

    @Test
    fun mapsAndSetsRoundTrip() {
        val m = mapOf("DE" to 120, "EN" to 60L, "?" to 3)
        assertEquals(mapOf("?" to 3L, "DE" to 120L, "EN" to 60L), CatalogLogic.decodeMap(CatalogLogic.encodeMap(m)))
        assertEquals(emptyMap<String, Long>(), CatalogLogic.decodeMap(null))
        assertEquals(emptyMap<String, Long>(), CatalogLogic.decodeMap(CatalogLogic.encodeMap(emptyMap())))
        val s = setOf("DE", "#live", "TR")
        assertEquals(s, CatalogLogic.decodeSet(CatalogLogic.encodeSet(s)))
        assertEquals(emptySet<String>(), CatalogLogic.decodeSet(CatalogLogic.encodeSet(emptySet())))
    }

    @Test
    fun freeStorageRule() {
        assertFalse(CatalogLogic.enoughSpace(10L * 1024 * 1024))
        assertTrue(CatalogLogic.enoughSpace(CatalogLogic.MIN_FREE_BYTES))
    }

    @Test
    fun reportLineFitsTheLogAndHasNoAddress() {
        // far above any real list: 9.9 million titles, 99 million episodes, 999 GB, almost 3 hours per step
        val l = CatalogLogic.reportLine(9_999_999, 99_999_999, 999_999_000_000L, 9_999_999L, 9_999_999L, 9_999_999L)
        assertTrue(l.length <= 160)
        assertFalse(l.contains("http"))
    }

    // T-134: the sort pass line holds the five numbers and nothing else
    @Test fun sortPassLineHasOnlyNumbers() {
        assertEquals(
            "Database sort passes: title first row 12 ms, title all 40 ms, memory sorts 3 ms, merge first row 15 ms, merge all 49 ms",
            CatalogLogic.sortPassLine(12, 40, 3, 15, 49)
        )
    }
}
