package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-108 (E19/E20): the Home steps, the person-page matching and the Trakt plan on a part of the playlist read from the
 * database give exactly the result of the in-memory code on the whole list.
 */
class HomeDbLogicTest {
    private fun gen(seed: Int, n: Int): List<Item> {
        val rnd = Random(seed)
        val langs = listOf("de", "en", "tr")
        val titles = (1..n / 4).map { "Film " + ('a' + rnd.nextInt(26)) + rnd.nextInt(n / 5 + 1) + (if (rnd.nextInt(6) == 0) ": Part" else "") }
        val groups = listOf("Action", "Adult XXX", "Kids", "Private")
        val out = ArrayList<Item>()
        repeat(n) { i ->
            val series = rnd.nextInt(3) == 0
            val url = "http://x/" + (if (series) "s" else "m") + rnd.nextInt(n)
            out.add(Item(if (series) "s_$i" else url.hashCode().toString(), if (series) Kind.SERIES else Kind.MOVIE,
                titles[rnd.nextInt(titles.size)], if (rnd.nextInt(4) == 0) null else 2000 + rnd.nextInt(3), url, null,
                groups[rnd.nextInt(groups.size)], lang = langs[rnd.nextInt(langs.size)]))
        }
        return out
    }

    private val priv: (List<Item>) -> List<Item> = { l -> l.filter { it.group != "Private" } }
    private val adult: (Item) -> Boolean = { it.group.contains("XXX") }

    @Test
    fun rowsOnCompleteGroupsEqualTheWholeListRestricted() {
        for (seed in 1..10) {
            val all = gen(seed, 600)
            for (noAdult in listOf(false, true)) for (pref in listOf(listOf("en"), listOf("tr", "de"), emptyList())) {
                for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                    val whole = HomeDbLogic.rows(all.filter { it.kind == kind }, kind == Kind.MOVIE, priv, pref, noAdult, adult)
                    val rnd = Random(seed * 31)
                    val mks = all.map { it.mk }.distinct().filter { rnd.nextInt(3) == 0 }.toSet()
                    // the database reads every entry of these titles in playlist order
                    val part = all.filter { it.mk in mks }
                    val got = HomeDbLogic.rows(part.filter { it.kind == kind }, kind == Kind.MOVIE, priv, pref, noAdult, adult)
                    assertEquals("$seed $noAdult $pref $kind", whole.filter { it.mk in mks }.map { it.id }, got.map { it.id })
                }
            }
        }
    }

    @Test
    fun trendOfPartEqualsWholeList() {
        val all = gen(4, 500)
        val trend = all.map { LibMatch.norm(it.title) }.distinct().take(15).toSet()
        val m = HomeDbLogic.rows(all.filter { it.kind == Kind.MOVIE }, true, priv, listOf("en"), false, adult)
        val s = HomeDbLogic.rows(all.filter { it.kind == Kind.SERIES }, false, priv, listOf("en"), false, adult)
        val whole = HomeDbLogic.trendOf(m, s, trend)
        val mks = all.filter { LibMatch.norm(it.title) in trend }.map { it.mk }.toSet()
        val part = all.filter { it.mk in mks }
        val pm = HomeDbLogic.rows(part.filter { it.kind == Kind.MOVIE }, true, priv, listOf("en"), false, adult)
        val ps = HomeDbLogic.rows(part.filter { it.kind == Kind.SERIES }, false, priv, listOf("en"), false, adult)
        assertEquals(whole.map { it.id }, HomeDbLogic.trendOf(pm, ps, trend).map { it.id })
        assertTrue(whole.isNotEmpty())
        assertTrue(HomeDbLogic.trendOf(m, s, emptySet()).isEmpty())
    }

    /** T-645: titles added from the title index of a portal are only in memory. */
    @Test
    fun trendingTitlesOnlyInMemoryJoinTheOnesOfTheDatabase() {
        val all = gen(5, 400).distinctBy { it.kind.name + LibMatch.norm(it.title) }
        val db = all.take(20)
        assertEquals(all.take(25).map { it.id }, HomeDbLogic.joinTrend(db, all.subList(10, 25)).map { it.id })
        assertTrue("nothing new: the same list, so the rows are not built again", HomeDbLogic.joinTrend(db, all.take(5)) === db)
        assertTrue(HomeDbLogic.joinTrend(null, all) === all)
    }

    @Test
    fun genresFollowTheWholePlaylistInTheDatabaseMode() {
        assertTrue(HomeDbLogic.genresAllowed(10_000, null, 60_000))
        assertFalse(HomeDbLogic.genresAllowed(10_000, 70_000, 60_000))
        assertTrue(HomeDbLogic.genresAllowed(10_000, 60_000, 60_000))
    }

    @Test
    fun libMatchWithLookupEqualsIndex() {
        val all = gen(7, 800)
        val refs = all.shuffled(Random(2)).take(120).map { Ref(0, it.kind == Kind.SERIES, it.title.uppercase(), null, (it.year?.plus(1))?.toString(), null) } +
            listOf(Ref(0, false, "Nothing here", "Film b1", null, null))
        // lookup as the database gives it: titles of the key in playlist order
        val byKey = all.groupBy { CatalogLogic.libKeyOf(it.kind == Kind.SERIES, it.title) }
        val lookup: (Boolean, String) -> List<Item> = { tv, n -> byKey[(if (tv) "s|" else "m|") + n].orEmpty() }
        assertEquals(LibMatch.matches(all, refs, 60).map { it.id }, LibMatch.matchesWith(refs, 60, lookup).map { it.id })
        val idx = LibMatch.Index(all)
        for (r in refs) assertEquals(idx.find(r)?.id, LibMatch.findWith(r, lookup)?.id)
        // the stored hash is the hash of the same key
        val i = all.first()
        assertEquals(CatalogLogic.libKeyOf(i.kind == Kind.SERIES, i.title).hashCode().toLong(), CatalogLogic.libHash(i.kind == Kind.SERIES, LibMatch.norm(i.title)))
    }

    @Test
    fun traktPlanWithHitsEqualsPlanOnTheList() {
        val all = gen(9, 700)
        val rnd = Random(5)
        val movies = all.filter { it.kind == Kind.MOVIE }.shuffled(rnd).take(40).map { TraktSyncLogic.WatchedMovie(it.title, it.year, "2026-0${1 + rnd.nextInt(9)}-01") } +
            TraktSyncLogic.WatchedMovie("Unknown", 1999, "2026-01-01")
        val shows = all.filter { it.kind == Kind.SERIES }.shuffled(rnd).take(20).map { TraktSyncLogic.WatchedShow(it.title, null, setOf(ResumeLogic.key(1, 2)), "2026-02-0${1 + rnd.nextInt(9)}") }
        val wl = all.shuffled(rnd).take(30).map { ListImportLogic.Row(it.title, it.year, ListImportLogic.Status.WATCHLIST, it.kind == Kind.SERIES) }
        val a = TraktSyncLogic.plan(movies, shows, wl, all, existing = { null }, stored = 0, capacity = 50)
        // the database mode: the list read in parts
        val b = TraktSyncLogic.plan(movies, shows, wl, { rows -> ListImportLogic.hitsChunks(rows, all.chunked(97).asSequence()) }, { null }, 0, 50)
        assertEquals(a.watchedIds, b.watchedIds)
        assertEquals(a.watchlistIds, b.watchlistIds)
        assertEquals(a.marks, b.marks)
        assertTrue(a.watchedIds.isNotEmpty())
    }

    // T-291c: the genre groups of a list above 60,000 titles are built from the complete groups of the titles that have metadata
    private fun genresOf(detected: Map<String, List<String>>): (Item) -> List<String> = { detected[it.mk].orEmpty() }

    @Test
    fun genresComeFromTheDatabaseOnlyAboveTheLimit() {
        assertFalse(HomeDbLogic.genresFromDatabase(null, 60_000))
        assertFalse(HomeDbLogic.genresFromDatabase(60_000, 60_000))
        assertTrue(HomeDbLogic.genresFromDatabase(60_001, 60_000))
        assertTrue(HomeDbLogic.genresFromDatabase(220_000, 60_000))
    }

    @Test
    fun databaseGenreGroupsEqualTheMemoryGroupsOfTheDetectedTitles() {
        val genres = listOf("Drama", "Animation", "Anime", "Krimi", "Horror")
        for (seed in 1..8) {
            val all = gen(seed, 700)
            val rnd = Random(seed * 17)
            val detected = HashMap<String, List<String>>()
            for (mk in all.map { it.mk }.distinct()) if (rnd.nextInt(3) == 0) detected[mk] = genres.shuffled(rnd).take(1 + rnd.nextInt(2))
            val part = all.filter { it.mk in detected }   // what Catalog.byMks gives: complete groups, playlist order
            for (noAdult in listOf(false, true)) for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                val whole = HomeDbLogic.rows(all.filter { it.kind == kind }, kind == Kind.MOVIE, priv, listOf("en"), noAdult, adult)
                val memory = GenreLogic.groups(whole, genresOf(detected)).filterKeys { it != GenreLogic.OTHER }
                    .mapValues { e -> e.value.map { it.id } }
                val db = HomeDbLogic.genreGroups(part, kind, priv, listOf("en"), noAdult, adult, genresOf(detected))
                assertEquals("$seed $noAdult $kind", memory, db.mapValues { e -> e.value.map { it.id } })
                assertEquals("$seed $kind order", memory.keys.toList(), db.keys.toList())
                assertFalse(db.containsKey(GenreLogic.OTHER))
            }
        }
    }

    @Test
    fun databaseGenreGroupsAreEmptyWithoutDetectedTitles() {
        val all = gen(3, 300)
        assertTrue(HomeDbLogic.genreGroups(emptyList(), Kind.MOVIE, priv, listOf("en"), false, adult) { listOf("Drama") }.isEmpty())
        assertTrue(HomeDbLogic.genreGroups(all, Kind.MOVIE, priv, listOf("en"), false, adult) { emptyList() }.isEmpty())
    }
}
