package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-285c: the home snapshot (file names, the stored entries, when it is shown and written). */
class HomeSnapshotLogicTest {
    private val id: (String) -> String = { it }

    @Test fun profileZeroKeepsThePlainName() {
        assertEquals("pl_123.home", HomeSnapshotLogic.fileName(123, 0))
        assertEquals("pl_-45.home", HomeSnapshotLogic.fileName(-45, 0))
    }

    @Test fun otherProfilesGetTheirSuffix() {
        assertEquals("pl_123_p2.home", HomeSnapshotLogic.fileName(123, 2))
    }

    @Test fun filesOfThePlaylistAreFoundInEveryProfile() {
        assertTrue(HomeSnapshotLogic.isFileOf("pl_123.home", 123))
        assertTrue(HomeSnapshotLogic.isFileOf("pl_123_p3.home", 123))
        assertTrue(HomeSnapshotLogic.isFileOf("pl_123.home.tmp", 123))
        assertTrue(HomeSnapshotLogic.isFileOf("pl_-829043848.home", -829043848))
    }

    @Test fun filesOfOtherPlaylistsAndOtherFilesAreNotMatched() {
        assertFalse(HomeSnapshotLogic.isFileOf("pl_1234.home", 123))
        assertFalse(HomeSnapshotLogic.isFileOf("pl_12.home", 123))
        assertFalse(HomeSnapshotLogic.isFileOf("pl_123.bin", 123))
        assertFalse(HomeSnapshotLogic.isFileOf("pl_-123.home", 123))
    }

    @Test fun filesOfADeletedProfileAreFoundInEveryPlaylist() {
        assertTrue(HomeSnapshotLogic.isProfileFile("pl_123_p1.home", 1))
        assertTrue(HomeSnapshotLogic.isProfileFile("pl_-829043848_p1.home", 1))
        assertTrue(HomeSnapshotLogic.isProfileFile("pl_123_p1.home.tmp", 1))
    }

    @Test fun profileFilesOfOtherProfilesAndTheMainProfileAreKept() {
        assertFalse(HomeSnapshotLogic.isProfileFile("pl_123_p12.home", 1))
        assertFalse(HomeSnapshotLogic.isProfileFile("pl_123_p2.home", 1))
        assertFalse(HomeSnapshotLogic.isProfileFile("pl_123.home", 1))
        assertFalse(HomeSnapshotLogic.isProfileFile("pl_123_p1.bin", 1))
        assertFalse(HomeSnapshotLogic.isProfileFile("pl_123.home", 0))
    }

    @Test fun subsetKeepsTheOrderOfTheList() {
        val all = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("b", "d", "e"), HomeSnapshotLogic.subset(all, listOf("e", "b", "d"), id))
    }

    @Test fun entriesMissingFromTheListComeFirst() {
        val all = listOf("a", "b", "c")
        assertEquals(listOf("x", "y", "a", "c"), HomeSnapshotLogic.subset(all, listOf("c", "x", "a", "y"), id))
    }

    @Test fun subsetTakesEveryEntryOnce() {
        val all = listOf("a", "b", "a")
        assertEquals(listOf("a", "b"), HomeSnapshotLogic.subset(all, listOf("a", "b", "a", "b"), id))
    }

    @Test fun subsetIsCapped() {
        val all = (1..10).map { "i$it" }
        val out = HomeSnapshotLogic.subset(all, all.reversed(), id, max = 3)
        assertEquals(listOf("i8", "i9", "i10"), out)
    }

    @Test fun signatureFollowsIdsAndOrder() {
        assertEquals(HomeSnapshotLogic.sig(listOf("a", "b")), HomeSnapshotLogic.sig(listOf("a", "b")))
        assertNotEquals(HomeSnapshotLogic.sig(listOf("a", "b")), HomeSnapshotLogic.sig(listOf("b", "a")))
        assertNotEquals(HomeSnapshotLogic.sig(listOf("a")), HomeSnapshotLogic.sig(listOf("a", "b")))
    }

    @Test fun snapshotShowsOnTheHomeTabDuringThePendingStart() {
        assertTrue(HomeSnapshotLogic.use(0, listEmpty = true, startupPending = true, hasSnap = true, heavyLoading = false, asking = false, hasError = false))
    }

    @Test fun snapshotNeverShowsOutsideItsCase() {
        fun use(tab: Int = 0, listEmpty: Boolean = true, pending: Boolean = true, snap: Boolean = true, heavy: Boolean = false, ask: Boolean = false, err: Boolean = false) =
            HomeSnapshotLogic.use(tab, listEmpty, pending, snap, heavy, ask, err)
        assertFalse("other tab", use(tab = 1))
        assertFalse("Live TV", use(tab = 3))
        assertFalse("list is there", use(listEmpty = false))
        assertFalse("start-up load returned", use(pending = false))
        assertFalse("no snapshot", use(snap = false))
        assertFalse("loading screen", use(heavy = true))
        assertFalse("language or content question", use(ask = true))
        assertFalse("load error", use(err = true))
    }

    @Test fun writtenOnlyForOnePlaylistWithoutFilters() {
        assertTrue(HomeSnapshotLogic.writeAllowed(1, sublist = false, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeAllowed(2, sublist = false, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeAllowed(1, sublist = true, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeAllowed(1, sublist = false, areaFiltered = true))
    }

    @Test fun snapshotRowsAreNotComputingOnTheHomeTab() {
        assertFalse(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = true, tab = 0))
    }

    @Test fun snapshotRowsShowTheSkeletonOnOtherTabs() {
        assertTrue(HomeSnapshotLogic.computing(listEmpty = true, rowsEmpty = false, partial = true, tab = 1))
        assertTrue(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = true, tab = 2))
    }

    @Test fun fullRowsKeepTheT260Rule() {
        assertTrue(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = true, partial = false, tab = 0))
        assertFalse(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = false, tab = 1))
        assertFalse(HomeSnapshotLogic.computing(listEmpty = true, rowsEmpty = true, partial = false, tab = 0))
    }

    @Test
    fun cachedRowsWaitForTheCoverIndexOnlyBriefly() {
        // the rows must never wait long for the stored covers (a weak device reads them in seconds)
        org.junit.Assert.assertTrue(HomeSnapshotLogic.INDEX_WAIT_MS in 1..500)
    }

    // T-287: clicks, "Show all" and categories over the snapshot

    @Test fun clickOpensAtOnceWhenTheFullListIsThere() {
        assertEquals(HomeSnapshotLogic.Route.NOW, HomeSnapshotLogic.route(partial = false, dbReady = true))
        assertEquals(HomeSnapshotLogic.Route.NOW, HomeSnapshotLogic.route(partial = false, dbReady = false))
    }

    @Test fun clickOverTheSnapshotReadsTheDatabaseWhenItIsThere() {
        assertEquals(HomeSnapshotLogic.Route.DATABASE, HomeSnapshotLogic.route(partial = true, dbReady = true))
    }

    @Test fun clickOverTheSnapshotIsHeldWithoutDatabase() {
        assertEquals(HomeSnapshotLogic.Route.HOLD, HomeSnapshotLogic.route(partial = true, dbReady = false))
    }

    @Test fun foundTitleOpensAndMissingTitleStaysHeld() {
        assertEquals(HomeSnapshotLogic.Outcome.OPEN, HomeSnapshotLogic.afterLookup(found = true))
        assertEquals(HomeSnapshotLogic.Outcome.HOLD, HomeSnapshotLogic.afterLookup(found = false))
    }

    @Test fun showAllOverTheSnapshotOnlyFromTheDatabase() {
        assertTrue(HomeSnapshotLogic.browseAllowed(partial = true, dbReady = true, pagedFromDb = true))
        assertFalse(HomeSnapshotLogic.browseAllowed(partial = true, dbReady = true, pagedFromDb = false))
        assertFalse(HomeSnapshotLogic.browseAllowed(partial = true, dbReady = false, pagedFromDb = true))
    }

    @Test fun showAllWithTheFullListIsNeverBlocked() {
        assertTrue(HomeSnapshotLogic.browseAllowed(partial = false, dbReady = false, pagedFromDb = false))
        assertTrue(HomeSnapshotLogic.browseAllowed(partial = false, dbReady = true, pagedFromDb = true))
    }

    @Test fun categoriesOverTheSnapshotNeedTheDatabase() {
        assertTrue(HomeSnapshotLogic.categoriesAllowed(partial = true, dbReady = true))
        assertFalse(HomeSnapshotLogic.categoriesAllowed(partial = true, dbReady = false))
        assertTrue(HomeSnapshotLogic.categoriesAllowed(partial = false, dbReady = false))
    }

    // T-289: Live TV over the snapshot

    @Test fun liveTabIsNotComputingOverTheSnapshotOnceItsChannelsAreRead() {
        assertTrue(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = true, tab = 3))
        assertFalse(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = true, tab = 3, liveEarly = true))
    }

    @Test fun otherTabsStayOnTheSkeletonEvenWithEarlyLiveChannels() {
        for (tab in listOf(1, 2, 4, 5)) assertTrue(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = true, tab = tab, liveEarly = true))
    }

    @Test fun earlyLiveChangesNothingOnceTheFullListIsThere() {
        assertFalse(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = false, partial = false, tab = 3, liveEarly = true))
        assertTrue(HomeSnapshotLogic.computing(listEmpty = false, rowsEmpty = true, partial = false, tab = 3, liveEarly = true))
    }

    @Test fun earlyLiveIsReadOnlyOnTheLiveTabOverTheSnapshotWithADatabase() {
        assertTrue(HomeSnapshotLogic.liveEarlyWanted(partial = true, tab = 3, dbReady = true))
        assertFalse(HomeSnapshotLogic.liveEarlyWanted(partial = true, tab = 3, dbReady = false))
        assertFalse(HomeSnapshotLogic.liveEarlyWanted(partial = true, tab = 0, dbReady = true))
        assertFalse(HomeSnapshotLogic.liveEarlyWanted(partial = false, tab = 3, dbReady = true))
    }

    // T-338: the snapshot is written on every tab once the full list is shown

    @Test fun snapshotIsWantedForTheFullListOfOnePlaylist() {
        assertTrue(HomeSnapshotLogic.writeWanted(listEmpty = false, partial = false, sources = 1, sublist = false, areaFiltered = false))
    }

    @Test fun snapshotIsNotWantedWhileTheListIsEmptyOrOnlyTheSnapshot() {
        assertFalse(HomeSnapshotLogic.writeWanted(listEmpty = true, partial = false, sources = 1, sublist = false, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeWanted(listEmpty = false, partial = true, sources = 1, sublist = false, areaFiltered = false))
    }

    @Test fun snapshotKeepsTheOldWriteConditions() {
        assertFalse(HomeSnapshotLogic.writeWanted(false, false, sources = 2, sublist = false, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeWanted(false, false, sources = 1, sublist = true, areaFiltered = false))
        assertFalse(HomeSnapshotLogic.writeWanted(false, false, sources = 1, sublist = false, areaFiltered = true))
    }

    @Test fun heroCandidatesAreTheHomePageSelection() {
        val trend = (1..12).map { "t$it" }
        val movies = (1..40).map { "m$it" }
        val series = (1..30).map { "s$it" }
        val c = HomeSnapshotLogic.heroCandidates(trend, movies, series, 5L, id)
        assertEquals(HeroPickLogic.trending(trend, 5L, id), c.take(8))
        assertEquals((movies.takeLast(25) + series.takeLast(15)).toSet(), c.drop(8).toSet())
        assertEquals(48, c.size)
    }

    @Test fun heroCandidatesListEveryTitleOnce() {
        val c = HomeSnapshotLogic.heroCandidates(listOf("a", "b"), listOf("b", "m1"), listOf("m1", "s1"), 5L, id)
        assertEquals(listOf("a", "b", "m1", "s1"), c.sorted())
        assertEquals(setOf("a", "b"), c.take(2).toSet())
    }

    @Test fun heroCandidatesOfEmptyListsAreEmpty() {
        assertTrue(HomeSnapshotLogic.heroCandidates(emptyList<String>(), emptyList(), emptyList(), 5L, id).isEmpty())
    }

    @Test fun snapshotShowsWhileTheStoredListIsParsedAgain() {
        // T-367: after a profile switch the stored copy fits another language choice and is parsed again on the device
        fun use(heavy: Boolean = true, reparse: Boolean = true, ask: Boolean = false, err: Boolean = false, pending: Boolean = true, tab: Int = 0) =
            HomeSnapshotLogic.use(tab, listEmpty = true, startupPending = pending, hasSnap = true, heavyLoading = heavy, asking = ask, hasError = err, reparsing = reparse)
        assertTrue("re-parse of the stored list", use())
        assertFalse("download (loading screen stays)", use(reparse = false))
        assertFalse("language or content question wins", use(ask = true))
        assertFalse("load error wins", use(err = true))
        assertFalse("start-up load returned", use(pending = false))
        assertFalse("other tab", use(tab = 1))
    }
}
