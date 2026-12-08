package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-108e (rest): the pure parts of the database-mode screens give the old path's results: the stable key sort of the Browse
 * pass (TMDB sorts), the language filter, the reasons, the detail sources from the database rows and the list import in parts.
 */
class CatalogScreensLogicTest {
    private fun movie(id: String, title: String, lang: String, q: String? = null, year: Int? = 2001) =
        Item(id, Kind.MOVIE, title, year, "http://h/movie/$id.mp4", null, "G", quality = q, lang = lang)

    @Test
    fun keySortIsStableLikeSortedBy() {
        val r = Random(7)
        repeat(20) {
            val n = r.nextInt(1, 300)
            val ids = IntArray(n) { it * 3 + 1 }
            val keys = DoubleArray(n) { r.nextInt(0, 10).toDouble() }
            val pairs = ids.indices.map { ids[it] to keys[it] }
            assertArrayEquals(pairs.sortedByDescending { it.second }.map { it.first }.toIntArray(), BrowseDbLogic.sortByKeys(ids, keys, true))
            assertArrayEquals(pairs.sortedBy { it.second }.map { it.first }.toIntArray(), BrowseDbLogic.sortByKeys(ids, keys, false))
        }
    }

    @Test
    fun languageFilterKeepsOrderAndOnlyThatLanguage() {
        val rows = BrowseDbLogic.Rows(4)
        rows.add(1, 1, 1, 1, 1, false); rows.add(2, 2, 2, 2, 2, false); rows.add(5, 3, 3, 3, 1, false); rows.add(7, 4, 4, 4, 2, false)
        assertArrayEquals(intArrayOf(7, 2), BrowseDbLogic.onlyLang(rows, intArrayOf(7, 5, 2, 1), 2))
        assertArrayEquals(intArrayOf(), BrowseDbLogic.onlyLang(rows, intArrayOf(5, 1), 2))
    }

    @Test
    fun databaseModeReasonsAndPass() {
        fun want(sort: Int = 0, rating: Boolean = false, adult: Boolean = false, several: Boolean = false, sublist: Boolean = false) =
            BrowseDbLogic.Want(sort, rating, false, false, false, false, false, several, sublist, false, adult, false, false, false)
        assertNull(BrowseDbLogic.dbModeReason(want(sort = 1, rating = true, adult = true)))
        assertEquals("several playlists", BrowseDbLogic.dbModeReason(want(several = true)))
        assertEquals("sublist", BrowseDbLogic.dbModeReason(want(sublist = true)))
        assertFalse(BrowseDbLogic.needsPass(want()))
        assertTrue(BrowseDbLogic.needsPass(want(sort = 1)))      // popularity: TMDB data
        assertTrue(BrowseDbLogic.needsPass(want(rating = true)))
        assertTrue(BrowseDbLogic.needsPass(want(adult = true)))
        assertFalse(BrowseDbLogic.needsPass(want(sort = 6)))     // A–Z from the index
    }

    /** The old path: [Sources.withLanguages] = scan + the other languages' first entries and their alternatives. */
    private fun oldSources(item: Item, all: List<Item>): List<Item> {
        val own = MovieSourcesLogic.scan(item, all)
        val vod = all.filter { it.kind != Kind.LIVE }
        val others = LangMergeLogic.versions(vod, { it.mk }, { it.lang })[item.mk]?.filter { it.lang != item.lang } ?: emptyList()
        if (others.isEmpty()) return own
        return (own + others.flatMap { MovieSourcesLogic.scan(it, all) }).distinctBy { it.id }
    }

    @Test
    fun detailSourcesFromRowsEqualOldPath() {
        val r = Random(3)
        val langs = listOf("DE", "EN", "FR")
        val titles = listOf("Alpha", "Beta", "Gamma")
        val all = (0 until 200).map { i ->
            movie("m$i", titles[r.nextInt(titles.size)], langs[r.nextInt(langs.size)], listOf("HD", "4K", null)[r.nextInt(3)], 2000 + r.nextInt(2))
        }
        for (item in all) {
            val rows = all.filter { it.mk == item.mk }   // what the database returns: same kind and merge key, playlist order
            assertEquals(oldSources(item, all).map { it.id }, MovieSourcesLogic.fromRows(item, rows).map { it.id })
        }
        val series = Item("s_x", Kind.SERIES, "X", null, "", null, "S")
        assertEquals(listOf(series), MovieSourcesLogic.fromRows(series, listOf(series)))
    }

    @Test
    fun listImportInPartsEqualsWholeList() {
        val r = Random(11)
        val names = listOf("The Matrix", "Heat", "Alien", "Up", "Her")
        val items = (0 until 300).map { i ->
            if (i % 5 == 0) Item("s_$i", Kind.SERIES, names[r.nextInt(names.size)], 1990 + r.nextInt(20), "", null, "S")
            else movie("m$i", names[r.nextInt(names.size)], "EN", year = 1990 + r.nextInt(20))
        }
        val rows = (0 until 40).map {
            ListImportLogic.Row(names[r.nextInt(names.size)], if (r.nextBoolean()) 1990 + r.nextInt(20) else null,
                ListImportLogic.Status.values()[r.nextInt(2)], listOf(true, false, null)[r.nextInt(3)])
        }
        val whole = ListImportLogic.match(rows, items)
        for (size in listOf(1, 7, 50, 299, 300, 1000)) {
            assertEquals(whole, ListImportLogic.matchChunks(rows, items.chunked(size).asSequence()))
        }
    }
}
