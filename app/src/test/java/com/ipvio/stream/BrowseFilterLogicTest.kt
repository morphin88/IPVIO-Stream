package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** T-551: the filter and the "last modified" sort give the same lists as before, with one lookup per title. */
class BrowseFilterLogicTest {
    private val rnd = Random(551)
    private val items = List(20_000) { n ->
        Item("s:$n", Kind.SERIES, "Title ${n % 7_000}", listOf(null, 0, 1949, 1990, 2005, 2024)[rnd.nextInt(6)], "http://example.invalid/$n", null, "G${n % 40}",
            lang = listOf("de", "en", "?")[rnd.nextInt(3)], added = rnd.nextInt(0, 400).toLong())
    }
    private val metas: Map<String, Meta> = items.filter { rnd.nextInt(4) != 0 }.associate {
        it.id to Meta(1, true, null, null, null, listOf(null, 0.0, 4.9, 5.0, 7.3, 9.0)[rnd.nextInt(6)], listOf(null, "", "1990", "2010", "x")[rnd.nextInt(5)],
            imdbRating = listOf(null, "7,0", "N/A")[rnd.nextInt(3)], genreIds = listOf(listOf(), listOf(16), listOf(18, 80), listOf(35))[rnd.nextInt(4)],
            lang = listOf(null, "ja")[rnd.nextInt(2)], countries = listOf(listOf(), listOf("DE"), listOf("US", "DE"))[rnd.nextInt(3)])
    }

    /** The filter as it was before T-551. */
    private fun old(minR: Double, year: String, genre: String?, country: String?, lang: String?): (Item) -> Boolean = { i ->
        val m = metas[i.id]
        val r = m?.score() ?: 0.0
        val y = metas[i.id]?.year?.toIntOrNull() ?: i.year ?: 0
        r >= minR &&
            FilterRangeLogic.inRange(year.substringBefore('-').toIntOrNull() ?: 0, year.substringAfter('-').toIntOrNull() ?: 0, y) &&
            (genre == null || (m != null && Genres.categoriesOf(m).contains(genre))) &&
            (country == null || (m != null && m.countries.contains(country))) &&
            (lang == null || i.lang == lang)
    }

    @Test fun sameTitlesAsBeforeForEveryCombination() {
        val items = items.take(3_000)   // 360 combinations
        var some = 0
        for (r in listOf(0.0, 5.0, 7.0)) for (y in listOf("0-0", "1990-0", "0-1990", "1990-2005", "2030-2031"))
            for (g in listOf(null, "Anime", "Krimi", "No such genre")) for (c in listOf(null, "DE")) for (l in listOf(null, "de", "?")) {
                val want = items.filter(old(r, y, g, c, l))
                assertEquals("$r $y $g $c $l", want, items.filter(BrowseFilterLogic.keep(r, y, g, c, l) { metas[it.id] }))
                if (want.isNotEmpty() && want.size < items.size) some++
            }
        assertTrue("the data must hit the filters", some > 50)
    }

    @Test fun metadataIsReadOnlyWhenNeeded() {
        var n = 0
        val meta: (Item) -> Meta? = { n++; metas[it.id] }
        assertEquals(items.size, items.count(BrowseFilterLogic.keep(0.0, "0-0", null, null, null, meta)))
        items.count(BrowseFilterLogic.keep(0.0, "0-0", null, null, "de", meta))
        assertEquals(0, n)
        items.count(BrowseFilterLogic.keep(5.0, "1990-0", "Krimi", "DE", null, meta))
        assertEquals(items.size, n)
    }

    @Test fun lastModifiedKeepsTheOrderIncludingTies() {
        val mod = items.associate { it.id to (if (rnd.nextInt(3) == 0) 0L else rnd.nextLong(1, 300)) }
        for (list in listOf(items, items.map { it.copy(added = 0L) }, items.take(1), emptyList())) {
            val want = RecentSortLogic.newestFirst(list) { it.added }.sortedByDescending { mod.getValue(it.id) }
            var n = 0
            val got = SeriesModLogic.sortNewestFirst(list, { it.added }) { n++; mod.getValue(it.id) }
            assertEquals(want.map { it.id }, got.map { it.id })
            assertEquals("one lookup per title", list.size, n)
        }
    }

    @Test fun privateTitlesAreTheSameOneByOne() {
        val keys = setOf(PrivateLogic.key(Kind.SERIES, "G3"), PrivateLogic.key(Kind.MOVIE, "G4"), "broken")
        val list = items.take(3_000) + items.take(50).map { it.copy(title = "XXX " + it.title, group = "Adult") }
        for (k in listOf(keys, emptySet())) for (p in listOf(false, true))
            for (i in list) assertEquals(PrivateLogic.visible(listOf(i), k, p).isEmpty(), PrivateLogic.isPrivate(i, k, p))
    }

    @Test fun moviesDoNotOpenWithLastModified() {
        assertEquals(0, SeriesModLogic.sortFor(SeriesModLogic.SORT_INDEX, hasDates = false))
        assertEquals(SeriesModLogic.SORT_INDEX, SeriesModLogic.sortFor(SeriesModLogic.SORT_INDEX, hasDates = true))
        for (s in 0 until SeriesModLogic.SORT_INDEX) for (d in listOf(true, false)) assertEquals(s, SeriesModLogic.sortFor(s, d))
    }
}
