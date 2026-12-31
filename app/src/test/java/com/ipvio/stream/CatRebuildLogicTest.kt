package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatRebuildLogicTest {
    private val one = listOf("Main")
    private val two = listOf("Main", "Second")

    @Test fun unchangedPlaylistsKeepThePage() {
        assertFalse(CatRebuildLogic.stale(CatStamp(3, two), 3, two))
    }

    @Test fun playlistShownAfterThePageWasBuiltBuildsItAgain() {
        assertTrue(CatRebuildLogic.stale(CatStamp(3, one), 3, two))
    }

    @Test fun changedPlaylistChoiceBuildsItAgain() {
        assertTrue(CatRebuildLogic.stale(CatStamp(3, two), 4, two))
    }

    @Test fun emptiedListDoesNotEmptyThePage() {
        assertFalse(CatRebuildLogic.stale(CatStamp(3, two), 3, emptyList()))
    }

    @Test fun requestWithoutStampIsNeverRebuilt() {
        assertFalse(CatRebuildLogic.stale(null, 1, two))
    }

    private val made = CatContent(genres = 5, colls = 2, list = 77)

    @Test fun newGenresOrCollectionsCountOnlyWhileTheyAreShown() {
        for (now in listOf(made.copy(genres = 6), made.copy(colls = 3))) {
            assertTrue(CatRebuildLogic.outdated(made, now, auto = true))
            assertFalse(CatRebuildLogic.outdated(made, now, auto = false))
        }
        assertFalse(CatRebuildLogic.outdated(made, made, auto = true))
    }

    @Test fun aReloadedPlaylistCountsForEverySource() {
        assertTrue(CatRebuildLogic.outdated(made, made.copy(list = 78), auto = false))
        assertTrue("opened over the home snapshot", CatRebuildLogic.outdated(made.copy(list = 0), made, auto = false))
        assertFalse("list being replaced", CatRebuildLogic.outdated(made, made.copy(list = 0), auto = true))
        assertFalse("hub", CatRebuildLogic.outdated(null, made, auto = true))
    }

    @Test fun thePageChangesOnlyInACalmMomentAndNotTooOften() {
        assertTrue(CatRebuildLogic.mayRebuild(first = false, sinceMs = null, calm = true, busy = false))
        assertFalse("key pressed", CatRebuildLogic.mayRebuild(false, null, calm = false, busy = false))
        assertFalse("loading or on a poster", CatRebuildLogic.mayRebuild(false, null, calm = true, busy = true))
        assertFalse(CatRebuildLogic.mayRebuild(false, 44_999, calm = true, busy = false))
        assertTrue(CatRebuildLogic.mayRebuild(false, 45_000, calm = true, busy = false))
        assertTrue("first genres of an empty page", CatRebuildLogic.mayRebuild(true, 10_000, calm = true, busy = false))
        assertTrue(CatRebuildLogic.quietMs(true) < CatRebuildLogic.quietMs(false))
    }

    @Test fun theSelectionFollowsItsCategory() {
        assertEquals(2, CatRebuildLogic.follow(listOf("Action", "Comedy", "Drama"), "Drama", 0))
        assertEquals("gone: same place", 1, CatRebuildLogic.follow(listOf("Action", "Comedy"), "Drama", 1))
        assertEquals("gone: last row", 1, CatRebuildLogic.follow(listOf("Action", "Comedy"), "Drama", 7))
        assertEquals(0, CatRebuildLogic.follow(emptyList(), "Drama", 3))
    }

    @Test fun newInfoReadsTheCategoryAgainOnlyWhenItCanHaveChanged() {
        val from = BrowseFrom(1, "Action", auto = true, list = 7)
        assertTrue(CatRebuildLogic.reread(from, 7))
        assertFalse(CatRebuildLogic.reread(from.copy(auto = false), 7))
        assertTrue(CatRebuildLogic.reread(from.copy(auto = false), 8))
        assertFalse("list being replaced", CatRebuildLogic.reread(from, 0))
        assertFalse(CatRebuildLogic.reread(null, 7))
    }

    @Test fun anOpenedCategoryIsReadFromItsOwnSource() {
        val genres = mapOf("Action" to listOf(1, 2))
        val provider = mapOf("Action" to listOf(9), "EN" to listOf(8))
        assertEquals(listOf(1, 2), CatRebuildLogic.titles(true, "Action", genres, provider))
        assertEquals(listOf(9), CatRebuildLogic.titles(false, "Action", genres, provider))
        assertNull("never the other source", CatRebuildLogic.titles(true, "EN", genres, provider))
        assertNull(CatRebuildLogic.titles(true, "gone", genres, provider))
    }
}
