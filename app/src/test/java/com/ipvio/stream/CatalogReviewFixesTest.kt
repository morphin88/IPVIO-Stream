package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-108 review of 2026-12-04 (rows F44–F57 in `docs/tasks/T-108-playlist-database.md`): the decisions behind the fixes of
 * the reload, the language question, storage errors, the TV guide, Browse and the window after a reload.
 */
class CatalogReviewFixesTest {
    @Test
    fun aListReducedForTheReloadIsAlwaysReplaced() {
        // F44: unchanged playlist, stored list shown, same languages and mode: the ids equal those before the reduction
        assertTrue(CatalogModeLogic.showAfterLoad(sameIds = true, usedCache = true, sameHidden = true, sameMode = true, slimmed = true))
        // without a reduction nothing has to be shown again (as before)
        assertFalse(CatalogModeLogic.showAfterLoad(sameIds = true, usedCache = true, sameHidden = true, sameMode = true, slimmed = false))
        // every other reason still shows the new list
        assertTrue(CatalogModeLogic.showAfterLoad(sameIds = false, usedCache = true, sameHidden = true, sameMode = true, slimmed = false))
        assertTrue(CatalogModeLogic.showAfterLoad(sameIds = true, usedCache = false, sameHidden = true, sameMode = true, slimmed = false))
        assertTrue(CatalogModeLogic.showAfterLoad(sameIds = true, usedCache = true, sameHidden = false, sameMode = true, slimmed = false))
        assertTrue(CatalogModeLogic.showAfterLoad(sameIds = true, usedCache = true, sameHidden = true, sameMode = false, slimmed = false))
    }

    @Test
    fun theMarkerFollowsTheNewDatabaseOfADatabaseModePlaylistAtOnce() {
        // F45: database-mode playlist, its database just replaced: the next start shows the stored window with the new one
        assertTrue(CatalogModeLogic.markEarly(window = true, marker = 42L))
        // memory mode until now: the stored whole list stays in the memory mode until the load ends
        assertFalse(CatalogModeLogic.markEarly(window = true, marker = 0L))
        // memory-mode load (the test build's probe database): never
        assertFalse(CatalogModeLogic.markEarly(window = false, marker = 42L))
    }

    @Test
    fun aRequestedLanguageQuestionIsAskedInTheDatabaseModeToo() {
        // F49: the database mode already decided (test build, or a playlist that stays there): asked only when requested
        assertTrue(CatalogModeLogic.askFirst(useDb = true, wantAsk = true, unchosen = false))
        assertTrue(CatalogModeLogic.askFirst(useDb = true, wantAsk = true, unchosen = true))
        assertFalse(CatalogModeLogic.askFirst(useDb = true, wantAsk = false, unchosen = true))
        // memory mode: as before (requested, or no language chosen yet)
        assertTrue(CatalogModeLogic.askFirst(useDb = false, wantAsk = false, unchosen = true))
        assertTrue(CatalogModeLogic.askFirst(useDb = false, wantAsk = true, unchosen = false))
        assertFalse(CatalogModeLogic.askFirst(useDb = false, wantAsk = false, unchosen = false))
    }

    @Test
    fun aPlaylistThatStaysTooBigGoesStraightIntoTheDatabase() {
        val bytes = mapOf("de" to 60L, "en" to 50L, "?" to 10L)
        // F51: marker of a database-mode window and sizes over the budget
        assertTrue(CatalogModeLogic.stillTooBig(marker = 7L, bytes = bytes, hidden = emptySet(), budget = 100L))
        // the chosen languages fit now: the normal path decides
        assertFalse(CatalogModeLogic.stillTooBig(marker = 7L, bytes = bytes, hidden = setOf("de"), budget = 100L))
        // memory mode last time, or sizes unknown: no shortcut
        assertFalse(CatalogModeLogic.stillTooBig(marker = 0L, bytes = bytes, hidden = emptySet(), budget = 100L))
        assertFalse(CatalogModeLogic.stillTooBig(marker = 7L, bytes = emptyMap(), hidden = emptySet(), budget = 100L))
    }

    @Test
    fun aFullStorageSaysSoInsteadOfTooBig() {
        // F50: not a ParseStop (that is reported as "too big for this device's memory") but the storage message
        val e: Throwable = CatalogModeLogic.noSpace()
        assertFalse(e is ParseStop)
        assertEquals(PlaylistLogic.NO_SPACE, PlaylistLogic.friendlyError(e))
    }

    @Test
    fun theGuideComesBackWhenItsLoadWasStopped() {
        // F47: freed channels, or a load stopped before anything was on screen
        assertTrue(CatalogModeLogic.guideRestart(freedChannels = 3_000, wasLoading = false))
        assertTrue(CatalogModeLogic.guideRestart(freedChannels = 0, wasLoading = true))
        assertFalse(CatalogModeLogic.guideRestart(freedChannels = 0, wasLoading = false))
    }

    @Test
    fun theWholeWindowReplacesTheQuarterOnlyWhenItKeepsMore() {
        // F53
        assertTrue(CatalogModeLogic.topUpBetter(read = 110_000, shown = 83_000))
        assertFalse(CatalogModeLogic.topUpBetter(read = 83_000, shown = 83_000))
        assertFalse(CatalogModeLogic.topUpBetter(read = 60_000, shown = 83_000))
    }

    @Test
    fun pickedGivesTheRowsAndNumbersOfTheWindow() {
        // F53: the window's choice without the window object: the same rows and numbers as before
        val w = CatalogModeLogic.Window(budget = 1_000L, refs = emptySet())
        var row = 0L
        for (i in 0 until 5) w.offerRow(++row, Kind.LIVE, 0L, 0, ref = false)
        for (i in 0 until CatalogModeLogic.MIN_PER_KIND + 50) w.offerRow(++row, Kind.MOVIE, i + 1L, 0, ref = i == 3)
        for (i in 0 until 20) w.offerRow(++row, Kind.SERIES, 0L, 10, ref = false)
        val p = w.picked(read = row.toInt())
        assertArrayEquals(w.rows(), p.rows)
        assertArrayEquals(w.total, p.total)
        assertEquals(w.dropped, p.dropped)
        assertEquals(w.bytes, p.bytes)
        assertEquals(row.toInt(), p.read)
        // a copy: the numbers stay when the window goes on
        w.offerRow(++row, Kind.LIVE, 0L, 0, ref = false)
        assertEquals(5, p.total[Kind.LIVE.ordinal])
    }

    @Test
    fun browseOpensTheDatabaseAgainAfterAPageFailedInTheDatabaseMode() {
        // F46: database mode: the list is read from the (new) database again, a few times at most
        assertTrue(BrowseDbLogic.openFromDb(retry = 0, dbMode = true))
        for (r in 1..BrowseDbLogic.MAX_REOPEN) assertTrue(BrowseDbLogic.openFromDb(retry = r, dbMode = true))
        assertFalse(BrowseDbLogic.openFromDb(retry = BrowseDbLogic.MAX_REOPEN + 1, dbMode = true))
        // memory mode (test build check): the old path after the first failure, as before
        assertTrue(BrowseDbLogic.openFromDb(retry = 0, dbMode = false))
        assertFalse(BrowseDbLogic.openFromDb(retry = 1, dbMode = false))
    }

    @Test
    fun aCategoryPreviewShowsTheSameFilmOnceAcrossItsPages() {
        // F54: two entries of one TMDB film on different pages; titles without a key always stay
        val once = BrowseDbLogic.firstPerKey<Pair<String, Int>> { p -> TopRatedLogic.keyOf(p.second, 0, false) }
        val page1 = listOf("A (DE)" to 11, "B" to 0, "C" to 12).filter(once)
        val page2 = listOf("A (EN)" to 11, "D" to 0, "C 4K" to 12, "E" to 13).filter(once)
        assertEquals(listOf("A (DE)", "B", "C"), page1.map { it.first })
        assertEquals(listOf("D", "E"), page2.map { it.first })
        // same as TopRatedLogic.collapse on the joined list
        val all = listOf("A (DE)" to 11, "B" to 0, "C" to 12, "A (EN)" to 11, "D" to 0, "C 4K" to 12, "E" to 13)
        assertEquals(TopRatedLogic.collapse(all, { it.second }, { 0 }, { false }), page1 + page2)
    }

    @Test
    fun theDatabaseReadTestWaitsForTheLoadButNotForever() {
        // F57: not next to a running load (the window read of a reload); at most 15 minutes
        assertTrue(CatalogModeLogic.probeWaits(loadRunning = true, waitedMs = 0L))
        assertTrue(CatalogModeLogic.probeWaits(loadRunning = true, waitedMs = CatalogModeLogic.PROBE_WAIT_MAX_MS - 1_000L))
        assertFalse(CatalogModeLogic.probeWaits(loadRunning = true, waitedMs = CatalogModeLogic.PROBE_WAIT_MAX_MS))
        assertFalse(CatalogModeLogic.probeWaits(loadRunning = false, waitedMs = 0L))
    }
}
