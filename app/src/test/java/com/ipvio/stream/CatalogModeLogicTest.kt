package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-108f/g: mode choice, the in-memory window of the database mode, storage check, start and clean-up rules. */
class CatalogModeLogicTest {
    private fun movie(i: Int, added: Long = 0L) = Item("m$i", Kind.MOVIE, "Movie $i", 2000, "http://h/movie/u/p/$i.mp4", null, "G", added = added)
    private fun series(i: Int) = Item("s_$i", Kind.SERIES, "Series $i", null, "", null, "S")
    private fun live(i: Int) = Item("l$i", Kind.LIVE, "Ch $i", null, "http://h/u/p/$i", null, "L")

    @Test
    fun databaseModeOnlyWhenTooBigOrForced() {
        assertFalse(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 100, budget = 100))
        assertTrue(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 101, budget = 100))
        assertTrue(CatalogModeLogic.useDatabase(allowed = true, forced = true, estimate = 1, budget = 100))
        assertFalse(CatalogModeLogic.useDatabase(allowed = false, forced = true, estimate = 1_000, budget = 100))
    }

    @Test
    fun windowKeepsLiveRefsAndNewestInParseOrder() {
        // Budget so small that only the minimum per kind fits
        val w = CatalogModeLogic.Window(budget = 1_000L, refs = setOf("m5"))
        val all = ArrayList<Item>()
        for (i in 0 until 3) all.add(live(i))
        for (i in 0 until CatalogModeLogic.MIN_PER_KIND + 100) all.add(movie(i, added = i.toLong() + 1))
        for (i in 0 until 10) all.add(series(i))
        all.forEach { w.offer(it) }
        val kept = w.items()
        // live channels and the referenced old movie stay
        assertTrue(kept.take(3).all { it.kind == Kind.LIVE })
        assertTrue(kept.any { it.id == "m5" })
        // movies: the newest MIN_PER_KIND (dates 101 … MIN+100) plus the reference
        val movies = kept.filter { it.kind == Kind.MOVIE }
        assertEquals(CatalogModeLogic.MIN_PER_KIND + 1, movies.size)
        assertTrue(movies.filter { it.id != "m5" }.all { it.added > 100 })
        // parse order kept
        val idx = kept.map { all.indexOf(it) }
        assertEquals(idx.sorted(), idx)
        assertEquals(listOf(3, CatalogModeLogic.MIN_PER_KIND + 100, 10), w.total.toList())
        assertEquals(99, w.dropped)
    }

    @Test
    fun undatedListKeepsItsEndLikeNewestN() {
        val w = CatalogModeLogic.Window(budget = 1_000L, refs = emptySet())
        val all = (0 until CatalogModeLogic.MIN_PER_KIND + 50).map { movie(it) }
        all.forEach { w.offer(it) }
        val kept = w.items()
        assertEquals(all.takeLast(CatalogModeLogic.MIN_PER_KIND), kept)
        // the newest 40 of the window are the newest 40 of the whole list (Home row "Newly added")
        assertEquals(RecentSortLogic.newestN(all, 40) { it.added }, RecentSortLogic.newestN(kept, 40) { it.added })
    }

    @Test
    fun datedWindowGivesTheSameNewestRowAsTheWholeList() {
        val w = CatalogModeLogic.Window(budget = 1_000L, refs = emptySet())
        val all = (0 until CatalogModeLogic.MIN_PER_KIND * 2).map { movie(it, added = ((it * 7919) % 5000).toLong()) }
        all.forEach { w.offer(it) }
        assertEquals(RecentSortLogic.newestN(all, 40) { it.added }, RecentSortLogic.newestN(w.items(), 40) { it.added })
    }

    @Test
    fun largeBudgetKeepsEverything() {
        val w = CatalogModeLogic.Window(budget = 1L shl 40, refs = emptySet())
        val all = (0 until 5_000).map { movie(it) } + (0 until 50).map { series(it) }
        all.forEach { w.offer(it) }
        assertEquals(all, w.items())
        assertEquals(0, w.dropped)
    }

    @Test
    fun storageCheckGrowsWithTheList() {
        assertTrue(CatalogModeLogic.enoughStorage(CatalogLogic.MIN_FREE_BYTES, 0))
        val big = 165L * 1024 * 1024   // about 500,000 titles of text
        val need = CatalogModeLogic.neededBytes(big)
        assertTrue(need > 300L * 1024 * 1024)
        assertFalse(CatalogModeLogic.enoughStorage(need - 1, big))
        assertTrue(CatalogModeLogic.enoughStorage(need, big))
    }

    @Test
    fun startRules() {
        val s = CatalogModeLogic::start
        // memory mode: the stored list as today
        assertEquals(CatalogModeLogic.Start.STORED, s(true, false, false, true, false))
        // database mode with a valid database: the stored window
        assertEquals(CatalogModeLogic.Start.STORED, s(true, true, true, true, false))
        // database missing: build it from the stored whole list, no download
        assertEquals(CatalogModeLogic.Start.BUILD_FROM_STORED, s(true, true, false, true, false))
        assertEquals(CatalogModeLogic.Start.BUILD_FROM_STORED, s(true, false, false, true, true))
        // forced without a stored whole list: today's list
        assertEquals(CatalogModeLogic.Start.STORED, s(true, false, false, false, true))
        // a window without its database and without the whole list: download
        assertEquals(CatalogModeLogic.Start.DOWNLOAD, s(true, true, false, false, false))
        assertEquals(CatalogModeLogic.Start.DOWNLOAD, s(false, false, false, false, false))
    }

    @Test
    fun cleanupOnlyWhenSwitchedOnAndVerified() {
        assertFalse(CatalogModeLogic.cleanup(enabled = false, dbValid = true, gzExists = true))
        assertFalse(CatalogModeLogic.cleanup(enabled = true, dbValid = false, gzExists = true))
        assertFalse(CatalogModeLogic.cleanup(enabled = true, dbValid = true, gzExists = false))
        assertTrue(CatalogModeLogic.cleanup(enabled = true, dbValid = true, gzExists = true))
    }

    /** T-108 (F21): a tight heap makes the window smaller (oldest first) instead of stopping the load. */
    @Test
    fun shrinkDropsTheOldestDownToTheTightMinimum() {
        val w = CatalogModeLogic.Window(budget = 100_000_000L, refs = setOf("m1"))
        repeat(3) { w.offer(live(it)) }
        val n = 20_000
        for (i in 0 until n) w.offer(movie(i, added = i.toLong() + 1))
        assertEquals(n + 3, w.kept)
        var times = 0
        while (w.shrink()) times++
        val kept = w.items()
        val movies = kept.filter { it.kind == Kind.MOVIE && it.id != "m1" }
        assertEquals(CatalogModeLogic.MIN_PER_KIND_TIGHT, movies.size)
        // the newest stay, live channels and references are never dropped
        assertTrue(movies.all { it.added > n - CatalogModeLogic.MIN_PER_KIND_TIGHT })
        assertEquals(3, kept.count { it.kind == Kind.LIVE })
        assertTrue(kept.any { it.id == "m1" })
        assertEquals(times, w.shrunk)
        assertTrue(times > 0)
        // later titles still go in, within the smaller share
        w.offer(movie(n + 1, added = n + 10L))
        assertTrue(w.items().any { it.id == "m${n + 1}" })
        assertTrue(CatalogModeLogic.tightLine(true, 90, 128, 300, 3, 2).contains("load goes on"))
    }

    /** T-108 (F37): the Diagnostics lines of a reload: freed guide, and the window read from the database with its own numbers. */
    @Test
    fun reloadLinesCarryRealNumbers() {
        val g = CatalogModeLogic.guideLine(3062, 120_000)
        assertTrue(g.contains("3062 channels") && g.contains("120000 shows") && g.contains("read again after the load"))
        val m = CatalogModeLogic.modeLine(intArrayOf(56607, 187042, 53635), 83487, 213797, 30_000_000L, 165_200_000L, false)
        assertTrue(m.contains("83487 titles in memory") && m.contains("213797 only in the database") && m.contains("30.0 MB"))
    }

    /** T-108 (F43): the guide is freed at the start of a reload only on small heaps. */
    @Test
    fun guideFreedOnReloadOnlyOnSmallHeaps() {
        assertTrue(CatalogModeLogic.freeGuideOnReload(268_435_456L))
        assertTrue(CatalogModeLogic.freeGuideOnReload(384_000_000L))
        assertFalse(CatalogModeLogic.freeGuideOnReload(512_000_000L))
    }

    // T-132 (option B)
    @Test fun aSmallHeapKeepsHalfTheWindowBudgetForTheGuide() {
        val heap = 268_435_456L
        val budget = LoadLogic.budget(heap)
        assertEquals(budget / 2, CatalogModeLogic.windowBudget(budget, heap))
        // the movies and series of the window: about the first-load size measured on the test emulator (40.8 MB)
        val vod = CatalogModeLogic.windowBudget(budget, heap) * CatalogModeLogic.WINDOW_SHARE / 1_000_000
        assertTrue(vod in 40.0..42.0)
    }

    @Test fun aLargeHeapKeepsTheWholeWindowBudget() {
        val heap = 512_000_000L
        val budget = LoadLogic.budget(heap)
        assertEquals(budget, CatalogModeLogic.windowBudget(budget, heap))
    }

    /** T-108 (F34): a counting window keeps nothing but counts like a normal one. */
    @Test
    fun countingWindowKeepsNothing() {
        val all = (0 until 3).map { live(it) } + (0 until 50).map { movie(it, added = it.toLong()) } + (0 until 5).map { series(it) }
        val a = CatalogModeLogic.Window(1_000_000L, setOf("m3"))
        val b = CatalogModeLogic.Window(1_000_000L, setOf("m3"), keep = false)
        all.forEach { a.offer(it); b.offer(it) }
        assertEquals(a.total.toList(), b.total.toList())
        assertTrue(b.items().isEmpty())
        assertEquals(0, b.kept)
        assertFalse(b.shrink())
    }

    // T-134: the counting pass is left out only for a clearly too big, uncompressed list nobody asked a question for
    @Test fun countingPassSkippedOnlyForClearlyTooBigLists() {
        val budget = 236_000_000L
        assertTrue(CatalogModeLogic.skipCheck(wantAsk = false, dbAllowed = true, gz = false, size = 563_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.skipCheck(wantAsk = false, dbAllowed = true, gz = false, size = 300_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.skipCheck(wantAsk = true, dbAllowed = true, gz = false, size = 563_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.skipCheck(wantAsk = false, dbAllowed = false, gz = false, size = 563_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.skipCheck(wantAsk = false, dbAllowed = true, gz = true, size = 563_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.skipCheck(wantAsk = false, dbAllowed = true, gz = false, size = 563_000_000L, budget = 0L))
    }

    // T-288: the small start window for lists of more than 60,000 movies and series

    @Test
    fun wholeWindowOnlyUpToTheLimit() {
        assertTrue(CatalogModeLogic.wholeWindow(holdsAll = true, vodTotal = 60_000))
        assertFalse(CatalogModeLogic.wholeWindow(holdsAll = true, vodTotal = 60_001))
        assertFalse(CatalogModeLogic.wholeWindow(holdsAll = true, vodTotal = 242_000))
        assertTrue(CatalogModeLogic.wholeWindow(holdsAll = true, vodTotal = 0))
    }

    @Test
    fun wholeWindowKeepsTheOldRuleWhenTheTotalIsUnknown() {
        assertTrue(CatalogModeLogic.wholeWindow(holdsAll = true, vodTotal = null))
        assertFalse(CatalogModeLogic.wholeWindow(holdsAll = false, vodTotal = null))
        assertFalse(CatalogModeLogic.wholeWindow(holdsAll = false, vodTotal = 100))
    }

    @Test
    fun weakDeviceAlwaysGetsTheSmallStartWindow() {
        assertTrue(CatalogModeLogic.smallStart(null, true))
        assertTrue(CatalogModeLogic.smallStart(1_000, true))
        assertFalse(CatalogModeLogic.wholeWindow(true, 1_000, true))
        assertFalse(CatalogModeLogic.smallStart(null, false))
        assertTrue(CatalogModeLogic.wholeWindow(true, 1_000, false))
    }

    @Test
    fun weakWindowFollowsTierAndHeap() {
        assertTrue(CatalogModeLogic.weakWindow(0, 512))
        assertTrue(CatalogModeLogic.weakWindow(2, 256))
        assertFalse(CatalogModeLogic.weakWindow(1, 512))
    }

    @Test
    fun smallStartOnlyAboveTheLimit() {
        assertFalse(CatalogModeLogic.smallStart(60_000))
        assertTrue(CatalogModeLogic.smallStart(60_001))
        assertFalse(CatalogModeLogic.smallStart(null))
    }

    @Test
    fun smallListKeepsTheWholeBudgetAndBigListTheCappedOne() {
        val budget = 300_000_000L
        val heap = 512_000_000L
        val whole = CatalogModeLogic.windowBudgetFor(CatalogModeLogic.wholeWindow(true, 50_000), budget, heap, CatalogModeLogic.smallStart(50_000))
        val small = CatalogModeLogic.windowBudgetFor(CatalogModeLogic.wholeWindow(true, 220_000), budget, heap, CatalogModeLogic.smallStart(220_000))
        assertEquals(budget * CatalogModeLogic.WHOLE_FACTOR, whole)
        assertEquals(CatalogModeLogic.START_WINDOW_BUDGET, small)
        // a list that does not fit memory and has at most 60,000 titles keeps the usual share as before
        assertEquals(CatalogModeLogic.windowBudget(budget, heap),
            CatalogModeLogic.windowBudgetFor(CatalogModeLogic.wholeWindow(false, 50_000), budget, heap, CatalogModeLogic.smallStart(50_000)))
        // a small heap keeps room for the guide, below the cap
        assertEquals(50L, CatalogModeLogic.windowBudgetFor(false, 100L, 268_000_000L, true))
    }

    @Test
    fun startVodLimitIsFiveThousandWithTodaysShares() {
        assertEquals(5_000, CatalogModeLogic.startVodLimit())
    }

    @Test
    fun aStoredWindowIsShrunkOnlyWhenLargerThanTheStartWindowCanBe() {
        val limit = CatalogModeLogic.startVodLimit()
        assertTrue(CatalogModeLogic.shrinkStored(stored = 220_394, live = 56_632, refs = 120))
        assertFalse(CatalogModeLogic.shrinkStored(stored = 56_632 + 120 + limit, live = 56_632, refs = 120))
        assertTrue(CatalogModeLogic.shrinkStored(stored = 56_632 + 120 + limit + 1, live = 56_632, refs = 120))
        assertFalse(CatalogModeLogic.shrinkStored(stored = 220_394, live = -1, refs = 0))
    }

    @Test
    fun aListUpToTheLimitGetsItsWholeWindowBackAfterABuildThatMadeItSmall() {
        // 200 live + 30,000 movies and series: the build 87e272c9 stored about 200 + 5,000 titles
        assertTrue(CatalogModeLogic.growStored(stored = 5_200, live = 200, vodTotal = 30_000))
        assertFalse(CatalogModeLogic.growStored(stored = 30_200, live = 200, vodTotal = 30_000))
        assertFalse(CatalogModeLogic.growStored(stored = 28_000, live = 200, vodTotal = 30_000))
        assertFalse(CatalogModeLogic.growStored(stored = 5_200, live = -1, vodTotal = 30_000))
    }

    @Test
    fun smallWindowKeepsLiveChannelsAndEveryUserReference() {
        // the small budget (a fraction of the memory budget) still keeps every live channel and every reference
        val w = CatalogModeLogic.Window(budget = 1_000L, refs = setOf("m7", "s_3"))
        val all = ArrayList<Item>()
        for (i in 0 until 500) all.add(live(i))
        for (i in 0 until 5_000) all.add(movie(i, added = i.toLong() + 1))
        for (i in 0 until 5_000) all.add(series(i))
        all.forEach { w.offer(it) }
        val kept = w.items().map { it.id }.toSet()
        assertEquals(500, kept.count { it.startsWith("l") })
        assertTrue("m7" in kept)
        assertTrue("s_3" in kept)
        assertTrue(kept.size < all.size)
    }

    @Test
    fun startAndSmallWindowLinesAreNumbersOnly() {
        assertEquals("Start: window of 70000 titles read in 5100 ms", CatalogModeLogic.startWindowLine(70_000, 5_100))
        assertEquals("Database mode: stored start window rewritten, 70000 titles (before 220394), 242000 rows read in 3000 ms",
            CatalogModeLogic.smallWindowLine(220_394, 70_000, 242_000, 3_000))
    }

    // T-301
    @Test
    fun dropVodKeepsLiveAndRefsAndKeepsNoMoreVod() {
        val w = CatalogModeLogic.Window(budget = 1L shl 40, refs = setOf("m5"))
        for (i in 0 until 3) w.offer(live(i))
        for (i in 0 until 10) w.offer(movie(i, added = i + 1L))
        for (i in 0 until 5) w.offer(series(i))
        assertTrue(w.dropVod())
        assertTrue(w.vodOff)
        // later titles: counted, not kept; a user reference is still kept
        for (i in 10 until 20) w.offer(movie(i, added = i + 1L))
        w.offer(live(9))
        val ids = w.items().map { it.id }.toSet()
        assertEquals(setOf("l0", "l1", "l2", "l9"), ids.filter { it.startsWith("l") }.toSet())
        assertTrue(ids.none { it.startsWith("s") })
        assertEquals(1, ids.count { it == "m5" })  // a user reference is pinned when offered, so the drop keeps it
    }

    @Test
    fun dropVodKeepsReferenceOfferedAfterwards() {
        val w = CatalogModeLogic.Window(budget = 1L shl 40, refs = setOf("m15"))
        for (i in 0 until 10) w.offer(movie(i, added = i + 1L))
        w.dropVod()
        for (i in 10 until 20) w.offer(movie(i))
        assertEquals(listOf("m15"), w.items().map { it.id })
        assertEquals(10 + 9, w.dropped)
        assertEquals(20, w.total[1])
    }

    @Test
    fun dropVodTwiceOrWithNothingHeldReturnsFalse() {
        val w = CatalogModeLogic.Window(budget = 1L shl 40, refs = emptySet())
        w.offer(live(1))
        assertFalse(w.dropVod())
        assertFalse(w.dropVod())
    }

    @Test
    fun leanLoadOnWeakDevices() {
        assertTrue(CatalogModeLogic.leanLoad(0, 512))
        assertTrue(CatalogModeLogic.leanLoad(1, 256))
        assertFalse(CatalogModeLogic.leanLoad(1, 384))
        assertFalse(CatalogModeLogic.leanLoad(2, 512))
        // T-305: a load that continues after the app was ended is lean on every device
        assertTrue(CatalogModeLogic.leanLoad(2, 512, resumedAfterEnd = true))
    }
}
