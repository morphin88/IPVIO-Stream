package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-108e: the Browse list from the database numbers ([BrowseDbLogic.select]) gives exactly the old path's list
 * (`firstPerKey` for movies, `LangMergeLogic.merge`, then the sort of `BrowseScreen`), for a whole kind and for every
 * category, in all four database orders, on generated lists with duplicates, language versions, title ties and dates.
 */
class BrowseDbLogicTest {

    /** The playlist as the writer stores it: row number = position + 1 (live first, then movies, series at the end). */
    private class Db(val items: List<Item>) {
        val rows = items.size
        val grp = HashMap<String, Int>()
        val grpOf = IntArray(rows + 1)
        val tp = BrowseDbLogic.TitlePass(rows)
        val mp = BrowseDbLogic.MergePass(rows)
        val rankNew = IntArray(rows + 1)
        val movies = items.count { it.kind == Kind.MOVIE }

        init {
            items.forEachIndexed { i, it -> grpOf[i + 1] = grp.getOrPut(it.kind.name + "|" + it.group) { grp.size + 1 } }
            val paged = (1..rows).filter { items[it - 1].kind != Kind.LIVE }
            fun kc(r: Int) = CatalogLogic.kindCode(items[r - 1].kind)
            fun mkey(r: Int) = CatalogLogic.mergeKey(items[r - 1].title, items[r - 1].year)
            // TITLE_PASS_SQL: kind, lower-case title, rowid (titles here are ASCII, so byte order = String order)
            paged.sortedWith(compareBy<Int>({ kc(it) }, { items[it - 1].title.lowercase() }, { it }))
                .forEach { tp.add(it, items[it - 1].title.lowercase()) }
            // MERGE_PASS_SQL: kind, merge_key, rowid
            paged.sortedWith(compareBy<Int>({ kc(it) }, { mkey(it) }, { it })).forEach { mp.add(it, kc(it), mkey(it), items[it - 1].lang) }
            // rank NEW: kind, added desc, rowid; ranks 1… over movies then series
            paged.sortedWith(compareBy<Int>({ kc(it) }, { -items[it - 1].added }, { it })).forEachIndexed { n, r -> rankNew[r] = n + 1 }
        }

        fun rowsOf(kind: Kind, category: String?): BrowseDbLogic.Rows {
            val r = BrowseDbLogic.Rows(4)
            val g = category?.let { grp[kind.name + "|" + it] }
            for (row in 1..rows) {
                val it = items[row - 1]
                if (it.kind != kind || (g != null && grpOf[row] != g)) continue
                r.add(row, tp.tgrp[row], rankNew[row], mp.mkid[row], mp.lid[row], mp.dup[row])
            }
            return r
        }

        fun datedBelow(kind: Kind): Int =
            (CatalogLogic.rankBase(kind, movies) + items.count { it.kind == kind && it.added > 0 }).toInt()
    }

    private fun gen(seed: Int, n: Int): List<Item> {
        val rnd = Random(seed)
        val langs = listOf("DE", "EN", "TR", "?")
        val groups = listOf("Action", "Drama", "Kids", "New", "4K")
        val titles = (1..n / 3).map { "Title " + ('a' + rnd.nextInt(26)) + rnd.nextInt(n / 4 + 1) }
        val out = ArrayList<Item>()
        repeat(5) { out.add(Item("l$it", Kind.LIVE, "Ch $it", null, "http://x/l$it", null, "Live")) }
        repeat(n) { i ->
            val t = titles[rnd.nextInt(titles.size)].let { if (rnd.nextInt(5) == 0) it.uppercase() else it }
            val y = if (rnd.nextInt(4) == 0) null else 1990 + rnd.nextInt(3)
            val url = "http://x/m" + rnd.nextInt(n)   // repeats: same address in several categories
            out.add(Item(url.hashCode().toString(), Kind.MOVIE, t, y, url, null, groups[rnd.nextInt(groups.size)],
                lang = langs[rnd.nextInt(langs.size)], added = if (rnd.nextInt(3) == 0) 0L else 1_000L + rnd.nextInt(20)))
        }
        repeat(n / 2) { i ->
            val t = titles[rnd.nextInt(titles.size)]
            out.add(Item("s_$i", Kind.SERIES, t, null, "http://x/s$i", null, groups[rnd.nextInt(groups.size)],
                lang = langs[rnd.nextInt(langs.size)], added = if (rnd.nextInt(2) == 0) 0L else 500L + rnd.nextInt(5)))
        }
        return out
    }

    private fun oldSort(l: List<Item>, o: BrowseDbLogic.Order): List<Item> = when (o) {
        BrowseDbLogic.Order.NEW -> RecentSortLogic.newestFirst(l) { it.added }
        BrowseDbLogic.Order.TITLE -> l.sortedBy { it.title.lowercase() }
        BrowseDbLogic.Order.TITLE_DESC -> l.sortedByDescending { it.title.lowercase() }
        BrowseDbLogic.Order.PROVIDER -> l
    }

    private fun check(items: List<Item>, pref: List<String>) {
        val db = Db(items)
        val prefLids = pref.mapNotNull { db.mp.langs[it] }.toIntArray()
        for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
            val kindItems = items.filter { it.kind == kind }
            val base = if (kind == Kind.MOVIE) PlaylistLogic.firstPerKey(kindItems) { it.mk + "|" + it.lang } else kindItems
            // T-243: a category keeps the first entry per title and language inside that category only (categoryOnly)
            val scopes: List<Triple<String?, List<Item>, Boolean>> = listOf(Triple<String?, List<Item>, Boolean>(null, base, false)) +
                kindItems.groupBy { it.group }.map { (g, l) -> Triple<String?, List<Item>, Boolean>(g, if (kind == Kind.MOVIE) PlaylistLogic.firstPerKey(l) { it.mk + "|" + it.lang } else l, true) }
            for ((cat, list, perCategory) in scopes) {
                val merged = LangMergeLogic.merge(list, { it.mk }, { it.lang }, pref)
                for (o in BrowseDbLogic.Order.values()) {
                    val got = BrowseDbLogic.select(db.rowsOf(kind, cat), kind == Kind.MOVIE, prefLids, o, db.datedBelow(kind), categoryOnly = perCategory)
                    assertEquals("$kind $cat $o", oldSort(merged, o).map { it.id }, got.map { items[it - 1].id })
                }
            }
        }
    }

    /** T-108 (F10): a database with every language, rows of hidden languages left out: the old path's list of the shown ones. */
    @Test
    fun hiddenLanguagesLeftOutGiveTheShownLanguagesList() {
        for (seed in 1..6) {
            val all = gen(seed, 300)
            val db = Db(all)
            val hidden = setOf("TR", "?")
            val shownItems = all.filter { it.lang !in hidden }
            val hideLids = hidden.mapNotNull { db.mp.langs[it] }.toSet()
            val pref = listOf("EN")
            val prefLids = pref.mapNotNull { db.mp.langs[it] }.toIntArray()
            for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                val kindItems = shownItems.filter { it.kind == kind }
                val base = if (kind == Kind.MOVIE) PlaylistLogic.firstPerKey(kindItems) { it.mk + "|" + it.lang } else kindItems
                // T-243: a category keeps the first entry per title and language inside that category (categoryOnly)
                val scopes: List<Triple<String?, List<Item>, Boolean>> = listOf(Triple<String?, List<Item>, Boolean>(null, base, false)) +
                    kindItems.groupBy { it.group }.map { (g, l) -> Triple<String?, List<Item>, Boolean>(g, if (kind == Kind.MOVIE) PlaylistLogic.firstPerKey(l) { it.mk + "|" + it.lang } else l, true) }
                for ((cat, list, perCategory) in scopes) {
                    val merged = LangMergeLogic.merge(list, { it.mk }, { it.lang }, pref)
                    val rows = BrowseDbLogic.withoutLids(db.rowsOf(kind, cat), hideLids)
                    val got = BrowseDbLogic.select(rows, kind == Kind.MOVIE, prefLids, BrowseDbLogic.Order.PROVIDER, db.datedBelow(kind), categoryOnly = perCategory)
                    assertEquals("$seed $kind $cat", merged.map { it.id }, got.map { all[it - 1].id })
                }
            }
        }
    }

    /** T-108 (E16): card counts per category equal the sizes of the old path's category lists (shown languages, pref). */
    @Test
    fun cardCountsEqualTheOldCategoryLists() {
        for (seed in 1..8) {
            val all = gen(seed, 400)
            val db = Db(all)
            for (hidden in listOf(emptySet(), setOf("DE"))) {
                for (pref in listOf(listOf("EN"), listOf("DE", "TR"), emptyList())) {
                    val prefLids = pref.mapNotNull { db.mp.langs[it] }.toIntArray()
                    val hideLids = hidden.mapNotNull { db.mp.langs[it] }.toSet()
                    for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                        val shown = all.filter { it.kind == kind && it.lang !in hidden }
                        // T-243: movies once per title and language inside each category
                        val base = if (kind == Kind.MOVIE) CategoryTitlesLogic.firstPerKeyInGroup(shown, { it.group }) { it.mk + "|" + it.lang } else shown
                        val want = base.groupBy { it.group }.mapValues { LangMergeLogic.merge(it.value, { i -> i.mk }, { i -> i.lang }, pref).size }
                            .mapKeys { db.grp[kind.name + "|" + it.key]!! }
                        val rows = BrowseDbLogic.withoutLids(db.rowsOf(kind, null), hideLids)
                        val grp = IntArray(rows.size) { db.grpOf[rows.rowid[it]] }
                        val got = BrowseDbLogic.cardCounts(rows, grp, kind == Kind.MOVIE, prefLids)!!.filterValues { it > 0 }
                        assertEquals("$seed $hidden $pref $kind", want, got)
                    }
                }
            }
        }
    }

    /** T-108 (E30): stored whole-kind orders: codec in parts, and when a stored order may stand for the selection. */
    @Test
    fun storedOrdersRoundTripAndRules() {
        val ids = IntArray(250_001) { (it * 7919) % 1_000_003 + 1 }
        val parts = ArrayList<ByteArray>()
        var from = 0
        while (from < ids.size) { val to = minOf(from + BrowseDbLogic.ORD_PART, ids.size); parts.add(BrowseDbLogic.encodeIds(ids, from, to)); from = to }
        assertEquals(3, parts.size)
        assertTrue(ids.contentEquals(BrowseDbLogic.decodeIds(parts)))
        val pref = BrowseDbLogic.encodePref(listOf("de", "en"))
        val hid = CatalogLogic.encodeSet(setOf("tr"))
        assertTrue(BrowseDbLogic.storedUsable(pref, hid, listOf("de", "en"), setOf("tr"), false))
        assertFalse(BrowseDbLogic.storedUsable(pref, hid, listOf("en", "de"), setOf("tr"), false))   // other app language
        assertFalse(BrowseDbLogic.storedUsable(pref, hid, listOf("de", "en"), emptySet(), false))   // other language choice
        assertFalse(BrowseDbLogic.storedUsable(pref, hid, listOf("de", "en"), setOf("tr"), true))   // language filter
        assertFalse(BrowseDbLogic.storedUsable(null, null, listOf("de"), emptySet(), false))        // older file
        // the writer tells movies from series by the title rank (movies first)
        assertTrue(CatalogLogic.rankQuery(CatalogLogic.Order.TITLE).contains("ORDER BY kind,"))
        assertTrue(CatalogLogic.TABLES.any { it.startsWith("CREATE TABLE ord(") })
        assertTrue(CatalogLogic.DROP.any { it.endsWith(" ord") })
    }

    /** T-108: an added playlist already shown stays added when its update fails; the reload budget leaves room for the shown list. */
    @Test
    fun failedAddAndReloadBudget() {
        assertTrue(LoadLogic.keepAfterFailedAdd(save = true, usedCache = true, shown = true))
        assertFalse(LoadLogic.keepAfterFailedAdd(save = true, usedCache = false, shown = true))
        assertFalse(LoadLogic.keepAfterFailedAdd(save = false, usedCache = true, shown = true))
        assertFalse(LoadLogic.keepAfterFailedAdd(save = true, usedCache = true, shown = false))
        assertEquals(100L, CatalogModeLogic.refreshBudget(160L, 60L))
        assertEquals(40L, CatalogModeLogic.refreshBudget(160L, 150L))
        assertEquals(160L, CatalogModeLogic.refreshBudget(160L, 0L))
    }

    @Test
    fun countSqlIsCoveredAndCast() {
        assertTrue(BrowseDbLogic.countSql().contains("INDEXED BY item_kgo"))
        assertTrue(BrowseDbLogic.countSql().contains(CatalogLogic.ARG))
        val idx = CatalogLogic.INDEXES.first { it.contains("item_kgo") }
        for (col in listOf("grp", "tgrp", "rank_new", "mkid", "lid", "dup")) assertTrue(col, idx.contains(col))
    }

    @Test
    fun sameAsOldPathOnGeneratedLists() {
        for (seed in 1..12) check(gen(seed, 400), listOf("DE"))
        check(gen(99, 3000), listOf("EN"))
        check(gen(7, 300), emptyList())
    }

    @Test
    fun listWithoutDatesIsReversePlaylistOrder() {
        val items = (1..6).map { Item("m$it", Kind.MOVIE, "T$it", null, "u$it", null, "G") }
        val db = Db(items)
        val got = BrowseDbLogic.select(db.rowsOf(Kind.MOVIE, null), true, IntArray(0), BrowseDbLogic.Order.NEW, db.datedBelow(Kind.MOVIE))
        assertEquals(listOf(6, 5, 4, 3, 2, 1), got.toList())
    }

    @Test
    fun descendingTitleKeepsTiesInPlaylistOrder() {
        val items = listOf("b", "a", "B", "a", "c").mapIndexed { i, t -> Item("m$i", Kind.MOVIE, t, i, "u$i", null, "G") }
        val db = Db(items)
        val got = BrowseDbLogic.select(db.rowsOf(Kind.MOVIE, null), true, IntArray(0), BrowseDbLogic.Order.TITLE_DESC, 0)
        assertEquals(listOf(5, 1, 3, 2, 4), got.toList())
    }

    @Test
    fun idSqlIsCoveredAndCast() {
        for (cat in listOf(true, false)) {
            val q = BrowseDbLogic.idsSql(cat)
            assertTrue(q.contains("INDEXED BY item_kgo"))
            assertFalse(Regex("""[=<>]\s*\?""").containsMatchIn(q))   // every number argument is CAST (C2)
            val cols = q.substringAfter("SELECT ").substringBefore(" FROM").split(",").map { it.trim() }.filter { it != "rowid" }
            val idx = CatalogLogic.INDEXES.first { it.contains("item_kgo") }
            for (c in cols) assertTrue("$c in item_kgo", idx.contains(c))
        }
        for (s in listOf(BrowseDbLogic.idsSql(true), BrowseDbLogic.MERGE_PASS_SQL, BrowseDbLogic.TITLE_PASS_SQL, CatalogLogic.episodesInSql(3))) {
            val u = s.uppercase()
            for (b in listOf(" OVER", "RETURNING", "OFFSET", "IIF(", "JSON")) assertFalse("$b in $s", u.contains(b))
        }
    }

    @Test
    fun pagesAroundFocusAndEviction() {
        assertEquals(0..2, BrowseDbLogic.pagesFor(0, 1000))
        assertEquals(4..7, BrowseDbLogic.pagesFor(5 * 60 + 3, 1000))
        assertEquals(15..16, BrowseDbLogic.pagesFor(999, 1000))
        assertTrue(BrowseDbLogic.pagesFor(0, 0).isEmpty())
        val kept = (0..14).toList()
        val drop = BrowseDbLogic.evict(kept, 14 * 60, BrowseDbLogic.pagesFor(14 * 60, 1000))
        assertEquals(listOf(0, 1, 2), drop)
        assertTrue(BrowseDbLogic.evict((0..5).toList(), 0, 0..2).isEmpty())
    }

    @Test
    fun oldPathReasons() {
        fun w(sort: Int = 0, lang: Boolean = false, adult: Boolean = false, several: Boolean = false) =
            BrowseDbLogic.Want(sort, false, false, false, false, lang, false, several, false, false, adult, false, false, false)
        assertNull(BrowseDbLogic.oldPathReason(w()))
        for (s in listOf(0, 6, 7, 8)) assertNull(BrowseDbLogic.oldPathReason(w(sort = s)))
        for (s in 1..5) assertEquals("sort", BrowseDbLogic.oldPathReason(w(sort = s)))
        assertEquals("language filter", BrowseDbLogic.oldPathReason(w(lang = true)))
        assertEquals("parental control", BrowseDbLogic.oldPathReason(w(adult = true)))
        assertEquals("several playlists", BrowseDbLogic.oldPathReason(w(several = true)))
    }

    @Test
    fun langNumbersRoundTripAndLines() {
        val m = linkedMapOf("DE" to 1, "EN" to 2, "?" to 3)
        assertEquals(m, BrowseDbLogic.decodeLangs(BrowseDbLogic.encodeLangs(m)))
        assertTrue(BrowseDbLogic.decodeLangs(null).isEmpty())
        assertEquals(-1, BrowseDbLogic.firstDifference(listOf("a", "b"), listOf("a", "b")))
        assertEquals(1, BrowseDbLogic.firstDifference(listOf("a", "b"), listOf("a", "c")))
        assertEquals(2, BrowseDbLogic.firstDifference(listOf("a", "b"), listOf("a", "b", "c")))
        assertTrue(BrowseDbLogic.checkLine(5, -1, true).endsWith("same as list: yes"))
        assertTrue(BrowseDbLogic.checkLine(5, 2, false).contains("position 3"))
        assertTrue(BrowseDbLogic.speedLine(12, 300, 5, 320, 4, "category").startsWith("Speed S2: database list 12 ms, 300 titles"))
    }
}
