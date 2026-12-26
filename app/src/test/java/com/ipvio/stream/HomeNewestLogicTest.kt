package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-571: the Home row "Recently added" of a database playlist is chosen from a few cards instead of every card. Every test
 * compares with [oldRow], the loop the app used before, on generated lists: several language versions of one title, private,
 * ignored, adult and hidden (hub) titles, few and many categories, with, without and with a few added dates.
 */
class HomeNewestLogicTest {
    private val n = HomeDb.NEW_ROW

    /** [HomeDb.newest] before T-571, word for word (cards read through [card]). */
    private fun oldRow(ids: IntArray, card: (Int) -> Item?, keep: (Item) -> Boolean): List<Item> {
        val out = ArrayList<Item>(n)
        val undated = ArrayList<Item>()
        var dated: Boolean? = null
        var from = 0
        while (from < ids.size) {
            val to = minOf(from + 500, ids.size)
            for (r in ids.copyOfRange(from, to)) {
                val x = card(r) ?: continue
                if (!keep(x)) continue
                if (dated == null) dated = x.added > 0L
                if (dated == true) {
                    out.add(x)
                    if (out.size >= n) return out
                } else undated.add(x)
            }
            from = to
        }
        if (dated == true) return out
        return RecentSortLogic.roundRobin(undated, n) { it.group }
    }

    private enum class Dates { NONE, FEW, HALF, ALL }

    /** A playlist of one kind: rows 1.. in playlist order after [first] other rows, read as the database gives it. */
    private class Db(val items: List<Item>, val first: Int, val categories: List<String>, val ids: IntArray) {
        val catId = categories.withIndex().associate { it.value to it.index }
        val rowsOf: Map<Int, IntArray> = items.indices.groupBy { catId.getValue(items[it].group) }.mapValues { e -> e.value.map { it + first }.toIntArray() }
        var cards = 0
        var reads = 0
        var largest = 0
        fun card(row: Int): Item? = items.getOrNull(row - first)?.takeIf { it.title != BROKEN }
        fun read(rows: IntArray): List<Item?> { reads++; cards += rows.size; largest = maxOf(largest, rows.size); return rows.map(::card) }
    }

    /** [block]: the categories follow one another as in most playlists; otherwise the titles are mixed. */
    private fun db(seed: Int, size: Int, cats: Int, dates: Dates, block: Boolean, movies: Boolean, pref: List<Int> = listOf(2)): Db {
        val rnd = Random(seed)
        val names = (0 until cats).map { c ->
            when {
                cats > 2 && c % 11 == 3 -> "XXX $c"
                cats > 2 && c % 7 == 2 -> "Private $c"
                cats > 2 && c % 9 == 4 -> "TR | $c"
                cats > 2 && c % 13 == 5 -> "Hub $c"
                else -> "Cat $c"
            }
        }
        val langs = listOf("de", "en", "tr")
        val kind = if (movies) Kind.MOVIE else Kind.SERIES
        val dateFrom = Random(seed + 1)
        val items = (0 until size).map { i ->
            val g = names[if (block) (i.toLong() * cats / size).toInt() else rnd.nextInt(cats)]
            val no = rnd.nextInt(size * 2 / 3 + 1)
            val title = when (rnd.nextInt(40)) { 0 -> "Film $no XXX"; 1 -> "TR | Film $no"; 2 -> "Anime $no"; 3 -> BROKEN; else -> "Film $no" }
            val added = when (dates) {
                Dates.NONE -> 0L
                Dates.FEW -> if (dateFrom.nextInt(size / 12 + 1) == 0) 1_000L + dateFrom.nextInt(50) else 0L
                Dates.HALF -> if (dateFrom.nextBoolean()) 1_000L + dateFrom.nextInt(5_000) else 0L
                Dates.ALL -> 1_000L + dateFrom.nextInt(5_000)
            }
            Item("i$i", kind, title, if (rnd.nextInt(3) == 0) 2000 + rnd.nextInt(3) else null, "http://x/$i", null, g, lang = langs[rnd.nextInt(3)], added = added)
        }
        // the numbers the database writer stores for the selection
        val first = 1 + rnd.nextInt(300)
        val mk = HashMap<String, Int>()
        val seen = HashSet<String>()
        val rank = items.indices.sortedWith(compareByDescending<Int> { items[it].added }.thenBy { it }).withIndex().associate { it.value to it.index + 1 }
        val rows = BrowseDbLogic.Rows(size)
        for ((i, x) in items.withIndex()) {
            val lid = langs.indexOf(x.lang) + 1
            rows.add(first + i, 0, rank.getValue(i), mk.getOrPut(x.mk) { mk.size + 1 }, lid, !seen.add(x.mk + "|" + lid))
        }
        val ids = BrowseDbLogic.select(rows, movies, pref.toIntArray(), BrowseDbLogic.Order.NEW, 1 + items.count { it.added > 0L })
        return Db(items, first, names, ids)
    }

    /** Which filters are on. */
    private class Filters(val adult: Boolean, val private: Boolean, val ignored: Boolean, val hub: Boolean) {
        private val keys = (0..600).map { PrivateLogic.key(Kind.MOVIE, "Private $it") }.toSet() + (0..600).map { PrivateLogic.key(Kind.SERIES, "Private $it") }
        private fun ignored(group: String, title: String) = (tag(group) ?: tag(title) ?: "") == "TR"
        val keep: (Item) -> Boolean = { i ->
            !(adult && (adultText(i.group, "") || adultText("", i.title))) && !(private && PrivateLogic.isPrivate(i, keys, parental = false)) &&
                !(ignored && ignored(i.group, i.title)) && !(hub && (i.title.startsWith("Anime") || i.group.startsWith("Hub")))
        }
        /** Whole categories, asked with an entry without a title as in the app; the hub decides per title only. */
        fun hidden(kind: Kind, name: String): Boolean =
            !Filters(adult, private, ignored, hub = false).keep(CatPlaceholder.of(kind, name))
    }

    private val allFilters = listOf(false, true).flatMap { a -> listOf(false, true).flatMap { p -> listOf(false, true).flatMap { i -> listOf(false, true).map { h -> Filters(a, p, i, h) } } } }

    private fun newRow(db: Db, f: Filters): List<Item> {
        val kind = db.items.firstOrNull()?.kind ?: Kind.MOVIE
        return HomeNewestLogic.row(
            db.ids, n, { HomeNewestLogic.lanes(db.ids, db.categories, { it }, { f.hidden(kind, it) }) { c -> db.rowsOf[db.catId.getValue(c)] ?: IntArray(0) } },
            db::read, f.keep) { it.added }
    }

    private fun same(what: String, db: Db, f: Filters): List<Item> {
        val old = oldRow(db.ids, db::card, f.keep)
        assertEquals("$what a=${f.adult} p=${f.private} i=${f.ignored} h=${f.hub}", old.map { it.id }, newRow(db, f).map { it.id })
        return old
    }

    @Test
    fun manySmallLists_sameTitlesInTheSameOrder() {
        for (seed in 1..6) for (cats in listOf(1, 2, 5, 39, 40, 41, 130)) for (dates in Dates.entries) for (block in listOf(true, false)) {
            val size = listOf(0, 1, 30, 45, 400, 1_500)[seed % 6]
            val db = db(seed * 1_000 + cats, size, cats, dates, block, movies = (seed + cats) % 2 == 0, pref = if (seed % 3 == 0) emptyList() else listOf(2, 1))
            for (f in allFilters) same("seed=$seed cats=$cats dates=$dates block=$block", db, f)
        }
    }

    @Test
    fun largeListWithoutDates_sameRowFromAFewCards() {
        for (cats in listOf(1, 6, 60, 600)) for (block in listOf(true, false)) {
            val db = db(cats, 60_000, cats, Dates.NONE, block, movies = true)
            for (f in allFilters) {
                db.cards = 0; db.reads = 0
                val old = same("cats=$cats block=$block", db, f)
                assertEquals(n, old.size)
                // the hub decides per title, so a category it hides as a whole is read once (never more than the list)
                val byTitle = if (f.hub) db.items.count { it.group.startsWith("Hub") } else 0
                assertTrue("cards read: ${db.cards} of ${db.ids.size}, hub $byTitle", db.cards < 2_000 + byTitle)
                assertTrue("reads: ${db.reads}", db.reads <= 20 + byTitle / 200)
            }
            assertTrue(db.largest <= HomeNewestLogic.READ)
        }
    }

    @Test
    fun largeListWithDates_sameRow() {
        for (dates in listOf(Dates.FEW, Dates.HALF, Dates.ALL)) {
            val db = db(7, 60_000, 80, dates, block = true, movies = false)
            for (f in allFilters) same("$dates", db, f)
        }
    }

    @Test
    fun fewerTitlesLeftThanTheRowHolds_allOfThem() {
        val db = db(3, 3_000, 30, Dates.NONE, block = false, movies = true)
        val few = db.items.filter { it.title != BROKEN }.shuffled(Random(5)).take(700).map { it.id }.toSet()
        for (left in listOf(0, 1, 7, 39, 60)) {
            val ids = few.take(left).toSet()
            val keep: (Item) -> Boolean = { it.id in ids }
            val lanes = { HomeNewestLogic.lanes(db.ids, db.categories, { it }, { false }) { c -> db.rowsOf[db.catId.getValue(c)] ?: IntArray(0) } }
            assertEquals("$left", oldRow(db.ids, db::card, keep).map { it.id }, HomeNewestLogic.row(db.ids, n, lanes, db::read, keep) { it.added }.map { it.id })
        }
    }

    @Test
    fun hiddenCategoryAtTheEndOfThePlaylist_isNotRead() {
        // reverse playlist order starts with 20,000 adult titles
        val items = (0 until 40_000).map { Item("i$it", Kind.MOVIE, "Film $it", null, "http://x/$it", null, if (it < 20_000) "Cat ${it % 3}" else "XXX") }
        val db = Db(items, 1, listOf("Cat 0", "Cat 1", "Cat 2", "XXX"), IntArray(40_000) { 40_000 - it })
        assertEquals(n, same("adult block", db, Filters(adult = true, private = false, ignored = false, hub = false)).size)
        assertTrue("cards read: ${db.cards}", db.cards < 600)
    }

    @Test
    fun twoCategoriesWithOneName_areOneLane() {
        val lanes = HomeNewestLogic.lanes(intArrayOf(5, 4, 3, 2, 1), listOf(1 to "A", 2 to "B", 3 to "A", 4 to "C"), { it.second }, { it == "C" }) { c ->
            when (c.first) { 1 -> intArrayOf(1); 2 -> intArrayOf(2); 3 -> intArrayOf(3, 9); else -> intArrayOf(4) }
        }
        assertEquals(listOf(-1, 0, 1, 0, -1, -1), lanes.toList())
    }

    @Test
    fun keptRow_onlyForTheSameDatabaseAndFilters() {
        val db1 = Any(); val db2 = Any()
        val key = HomeNewestLogic.keptFor(db1, listOf(0, "k", false, 3), hubRule = false, brokenHidden = false)
        assertNotNull(key)
        assertEquals(key, HomeNewestLogic.keptFor(db1, listOf(0, "k", false, 3), hubRule = false, brokenHidden = false))
        assertTrue(key != HomeNewestLogic.keptFor(db2, listOf(0, "k", false, 3), hubRule = false, brokenHidden = false))
        for (other in listOf(listOf(1, "k", false, 3), listOf(0, "x", false, 3), listOf(0, "k", true, 3), listOf(0, "k", false, 4)))
            assertTrue(key != HomeNewestLogic.keptFor(db1, other, hubRule = false, brokenHidden = false))
        // these two decide per title from data that changes without a new version: never kept
        assertNull(HomeNewestLogic.keptFor(db1, listOf(0), hubRule = true, brokenHidden = false))
        assertNull(HomeNewestLogic.keptFor(db1, listOf(0), hubRule = false, brokenHidden = true))
    }

    private companion object {
        const val BROKEN = "broken row"
        // the same names come up many times: each is checked once
        val tags = HashMap<String, String>()
        val adults = HashMap<String, Boolean>()
        fun tag(s: String): String? = tags.getOrPut(s) { IgnoredGroups.tagIn(s) ?: "" }.ifEmpty { null }
        fun adultText(group: String, title: String): Boolean = adults.getOrPut("$group|$title") { ParentalLogic.isAdult(group, title) }
    }
}
