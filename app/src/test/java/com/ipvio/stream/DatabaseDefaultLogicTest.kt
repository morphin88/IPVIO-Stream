package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-272 (ADR 0008): the database as the default for every playlist: mode choice, whole-list window, low storage, migration. */
class DatabaseDefaultLogicTest {
    private fun movie(i: Int) = Item("m$i", Kind.MOVIE, "Movie $i", 2000, "http://h/movie/u/p/$i.mp4", null, "G", added = i.toLong() + 1)
    private fun series(i: Int) = Item("s_$i", Kind.SERIES, "Series $i", null, "", null, "S")

    @Test
    fun everyPlaylistUsesTheDatabaseWhateverItsSize() {
        assertTrue(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 1, budget = 100, everyPlaylist = true))
        assertTrue(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 0, budget = 100, everyPlaylist = true))
        // the rollback switch wins
        assertFalse(CatalogModeLogic.useDatabase(allowed = false, forced = false, estimate = 1, budget = 100, everyPlaylist = true))
        // without the default the old rule stays
        assertFalse(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 100, budget = 100, everyPlaylist = false))
        assertTrue(CatalogModeLogic.useDatabase(allowed = true, forced = false, estimate = 101, budget = 100, everyPlaylist = false))
    }

    @Test
    fun holdsAllUsesTheKnownEstimateFirst() {
        assertTrue(CatalogModeLogic.holdsAll(estimate = 100, rawBytes = Long.MAX_VALUE, budget = 100))
        assertFalse(CatalogModeLogic.holdsAll(estimate = 101, rawBytes = 0, budget = 100))
        assertTrue(CatalogModeLogic.holdsAll(estimate = 0, rawBytes = Long.MAX_VALUE, budget = 100))
        assertFalse(CatalogModeLogic.holdsAll(estimate = 1, rawBytes = 0, budget = 0))
    }

    @Test
    fun holdsAllJudgesAnUnknownListByItsTextSize() {
        val budget = 90_000_000L
        assertTrue(CatalogModeLogic.holdsAll(estimate = -1, rawBytes = 30_000_000L, budget = budget))
        assertFalse(CatalogModeLogic.holdsAll(estimate = -1, rawBytes = 30_000_001L, budget = budget))
        // nothing known at all: never the whole list
        assertFalse(CatalogModeLogic.holdsAll(estimate = -1, rawBytes = Long.MAX_VALUE, budget = budget))
    }

    @Test
    fun windowBudgetIsTheWholeListOrTheUsualShare() {
        assertEquals(500L, CatalogModeLogic.windowBudgetFor(true, 100L, 512_000_000L))
        assertEquals(CatalogModeLogic.windowBudget(100L, 512_000_000L), CatalogModeLogic.windowBudgetFor(false, 100L, 512_000_000L))
        assertEquals(50L, CatalogModeLogic.windowBudgetFor(false, 100L, 268_000_000L))   // small heap keeps room for the guide
    }

    @Test
    fun wholeListWindowKeepsEveryTitleInParseOrder() {
        // a list that fits the budget: 3 times the minimum per kind, skewed to movies, still nothing is left out
        val budget = (CatalogModeLogic.MIN_PER_KIND * 3 + 100) * CatalogModeLogic.TITLE_BYTES
        val w = CatalogModeLogic.Window(CatalogModeLogic.windowBudgetFor(true, budget, 512_000_000L), refs = emptySet())
        val all = ArrayList<Item>()
        for (i in 0 until CatalogModeLogic.MIN_PER_KIND * 3) all.add(movie(i))
        for (i in 0 until 100) all.add(series(i))
        all.forEach { w.offer(it) }
        assertEquals(all.size, w.items().size)
        assertEquals(0, w.dropped)
        assertEquals(all.map { it.id }, w.items().map { it.id })
    }

    @Test
    fun normalWindowStillDropsOldTitlesOfALargeList() {
        val budget = 1_000L
        val w = CatalogModeLogic.Window(CatalogModeLogic.windowBudgetFor(false, budget, 512_000_000L), refs = emptySet())
        for (i in 0 until CatalogModeLogic.MIN_PER_KIND + 500) w.offer(movie(i))
        assertTrue(w.dropped > 0)
    }

    @Test
    fun lowStorageFallsBackToTheMemoryPathOnlyForListsThatFit() {
        assertTrue(CatalogModeLogic.lowStorageFallsBack(forced = true, everyPlaylist = true, estimate = 1_000, budget = 100))
        assertTrue(CatalogModeLogic.lowStorageFallsBack(forced = false, everyPlaylist = true, estimate = 100, budget = 100))
        assertTrue(CatalogModeLogic.lowStorageFallsBack(forced = false, everyPlaylist = true, estimate = 0, budget = 100))   // unknown
        assertFalse(CatalogModeLogic.lowStorageFallsBack(forced = false, everyPlaylist = true, estimate = 101, budget = 100))
        assertFalse(CatalogModeLogic.lowStorageFallsBack(forced = false, everyPlaylist = false, estimate = 1, budget = 100))
    }

    @Test
    fun migrationRunsOnceForAMemoryModePlaylistWithAStoredList() {
        fun m(every: Boolean = true, forced: Boolean = false, marker: Long = 0L, gz: Boolean = true, storage: Boolean = true, tried: Boolean = false, alone: Boolean = true) =
            CatalogModeLogic.migrate(every, forced, marker, gz, storage, tried, alone)
        assertTrue(m())
        assertFalse(m(every = false))
        assertFalse(m(forced = true))        // the test build builds before the start
        assertFalse(m(marker = 1234L))       // already in the database mode
        assertFalse(m(gz = false))           // nothing to build from: the next load downloads
        assertFalse(m(storage = false))      // low storage: the memory path stays
        assertFalse(m(tried = true))
        assertFalse(m(alone = false))        // several playlists or a sublist: the database does not serve the screens
    }

    @Test
    fun startKeepsTheStoredListForAMemoryPlaylistInTheDefaultMode() {
        // release build, default mode: not forced, so the stored list (memory mode) is the start; the migration follows
        assertEquals(CatalogModeLogic.Start.STORED,
            CatalogModeLogic.start(binExists = true, binWindow = false, dbValid = false, gz = true, forced = false))
        // a window with a valid database: stored window
        assertEquals(CatalogModeLogic.Start.STORED,
            CatalogModeLogic.start(binExists = true, binWindow = true, dbValid = true, gz = true, forced = false))
        // a window whose database is gone: built from the stored whole list, without a download
        assertEquals(CatalogModeLogic.Start.BUILD_FROM_STORED,
            CatalogModeLogic.start(binExists = true, binWindow = true, dbValid = false, gz = true, forced = false))
        // nothing stored: download
        assertEquals(CatalogModeLogic.Start.DOWNLOAD,
            CatalogModeLogic.start(binExists = false, binWindow = false, dbValid = false, gz = false, forced = false))
    }

    @Test
    fun migrationLineHasNumbersOnly() {
        assertEquals("Database mode: migration done, used from the next start (123 titles, 4500 ms)",
            CatalogModeLogic.migrateLine("done, used from the next start", 4500L, 123))
    }
}
