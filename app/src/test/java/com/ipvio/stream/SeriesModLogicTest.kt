package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class SeriesModLogicTest {
    @Test fun parseReadsSecondsAndRejectsJunk() {
        assertEquals(1763400000L, SeriesModLogic.parse("1763400000"))
        assertEquals(1763400000L, SeriesModLogic.parse(" 1763400000 "))
        assertEquals(0L, SeriesModLogic.parse(null))
        assertEquals(0L, SeriesModLogic.parse(""))
        assertEquals(0L, SeriesModLogic.parse("abc"))
        assertEquals(0L, SeriesModLogic.parse("0"))
        assertEquals(0L, SeriesModLogic.parse("-5"))
    }

    @Test fun encodeDecodeRoundTrip() {
        val text = SeriesModLogic.encode("http://srv.tld:8080/", listOf("12" to 100L, "13" to 0L, "14" to 300L))
        val m = HashMap<String, Long>()
        SeriesModLogic.decode(text, m)
        assertEquals(mapOf("http://srv.tld:8080|12" to 100L, "http://srv.tld:8080|14" to 300L), m)
    }

    @Test fun decodeSkipsBrokenLinesAndEmptyText() {
        val m = HashMap<String, Long>()
        SeriesModLogic.decode("", m)
        SeriesModLogic.decode("http://a\nno-tab\n\t5\n7\tx\n8\t9\n", m)
        assertEquals(mapOf("http://a|8" to 9L), m)
    }

    @Test fun sameIdOnTwoServersStaysApart() {
        assertEquals(false, SeriesModLogic.key("http://a", "1") == SeriesModLogic.key("http://b", "1"))
        assertEquals(SeriesModLogic.key("http://a/", "1"), SeriesModLogic.key("http://a", "1"))
    }

    @Test fun newestChangeFirstUndatedKeepRecentlyAddedOrder() {
        // Playlist order: a, b, c, d (d added last). Changes: b newest, c older; a and d unknown.
        val mod = mapOf("b" to 300L, "c" to 200L)
        val out = SeriesModLogic.sortNewestFirst(listOf("a", "b", "c", "d"), { 0L }) { mod[it] ?: 0L }
        assertEquals(listOf("b", "c", "d", "a"), out)
    }

    @Test fun undatedTitlesFollowTheProvidersAddedDate() {
        // No "last modified" for a, c, d: they follow the added date (c newest, then a, then d), behind the dated b
        val added = mapOf("a" to 20L, "c" to 30L, "d" to 10L)
        val out = SeriesModLogic.sortNewestFirst(listOf("a", "b", "c", "d"), { added[it] ?: 0L }) { if (it == "b") 500L else 0L }
        assertEquals(listOf("b", "c", "a", "d"), out)
    }

    @Test fun xtreamSeriesCarriesLastModified() {
        val s = XtreamLogic.seriesOf(mapOf("series_id" to "42", "name" to "Show", "last_modified" to "1763400000"), emptyMap())
        assertEquals(1763400000L, s?.lastMod)
        val t = XtreamLogic.seriesOf(mapOf("series_id" to "43", "name" to "Other"), emptyMap())
        assertEquals(0L, t?.lastMod)
    }

    @Test fun nameKeyIgnoresLanguagePrefixYearAndPunctuation() {
        val k = SeriesModLogic.nameKey("Marvel's Agents of S.H.I.E.L.D")
        assertEquals(k, SeriesModLogic.nameKey("EN | Marvel's Agents of S.H.I.E.L.D (2013)"))
        assertEquals(k, SeriesModLogic.nameKey("Marvels Agents of SHIELD"))
        assertEquals(false, SeriesModLogic.nameKey("The Bear") == SeriesModLogic.nameKey("I Kill the Bear"))
    }

    @Test fun byNameKeepsNewestOfDuplicatesAndDropsEmpty() {
        val out = SeriesModLogic.byName(listOf("Show (2019)" to 100L, "EN | Show" to 300L, "" to 50L, "Other" to 0L))
        assertEquals(listOf(SeriesModLogic.nameKey("Show") to 300L), out)
    }

    @Test fun byNameEntriesRoundTripThroughFile() {
        val m = HashMap<String, Long>()
        SeriesModLogic.decode(SeriesModLogic.encode(SeriesModLogic.BY_NAME, SeriesModLogic.byName(listOf("The Bear" to 500L))), m)
        assertEquals(500L, m[SeriesModLogic.key(SeriesModLogic.BY_NAME, SeriesModLogic.nameKey("The Bear"))])
    }

    @Test fun lastModifiedSortIsNotServedByTheIndexAndStartsFromNewest() {
        assertEquals(null, BrowseDbLogic.orderOf(SeriesModLogic.SORT_INDEX))
        assertEquals(BrowseDbLogic.Order.NEW, BrowseDbLogic.passBase(SeriesModLogic.SORT_INDEX))
        assertEquals(BrowseDbLogic.Order.PROVIDER, BrowseDbLogic.passBase(1))
    }

    @Test fun sortDateFallsBackToTheAddedDate() {
        // #479: database-mode cards have no address, so the stored "last modified" is not found; API lists carry it as "added"
        assertEquals(500L, SeriesModLogic.sortDate(500L, 100L))
        assertEquals(100L, SeriesModLogic.sortDate(0L, 100L))
        assertEquals(0L, SeriesModLogic.sortDate(0L, 0L))
    }
}
