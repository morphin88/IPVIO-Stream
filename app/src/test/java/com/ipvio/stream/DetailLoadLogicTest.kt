package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-588: loading and cursor rules of the detail page and the person page. */
class DetailLoadLogicTest {
    private fun eps(n: Int) = (1..n).map { Episode(1, it, "Part $it", "http://x/$it") }
    private fun season(num: Int, count: Int) = EpisodeLogic.TmdbSeason(num, count, "Season $num")

    @Test
    fun aStoredSeasonIsNotLoading() {
        assertTrue(DetailLoadLogic.seasonNeeded(true, true, 7, 2, stored = false))
        assertFalse(DetailLoadLogic.seasonNeeded(true, true, 7, 1, stored = true))
        assertFalse("a section TMDB does not know", DetailLoadLogic.seasonNeeded(true, true, 7, -1, stored = false))
        assertFalse(DetailLoadLogic.seasonNeeded(true, true, null, 1, stored = false))
        assertFalse(DetailLoadLogic.seasonNeeded(true, true, 0, 1, stored = false))
        assertFalse(DetailLoadLogic.seasonNeeded(true, false, 7, 1, stored = false))
        assertFalse(DetailLoadLogic.seasonNeeded(false, true, 7, 1, stored = false))
    }

    @Test
    fun ratingsAreAskedOnceWithTheBestId() {
        assertFalse("short entry, the details may bring the IMDb ID", DetailLoadLogic.askRatings(null, 7, detailsDone = false))
        assertTrue(DetailLoadLogic.askRatings("tt1", 7, detailsDone = false))
        assertTrue(DetailLoadLogic.askRatings("tt1", 7, detailsDone = true))
        assertTrue("no IMDb ID, or the details failed", DetailLoadLogic.askRatings(null, 7, detailsDone = true))
        assertFalse(DetailLoadLogic.askRatings(null, 0, detailsDone = true))
        assertFalse(DetailLoadLogic.askRatings(null, null, detailsDone = true))
    }

    @Test
    fun theFirstTitleDoesNotTakeTheCursorFromTheUser() {
        assertTrue("no tab got the cursor", DetailLoadLogic.firstTitleTakesCursor(-1, 12))
        assertTrue("no key since", DetailLoadLogic.firstTitleTakesCursor(12, 12))
        assertFalse(DetailLoadLogic.firstTitleTakesCursor(12, 13))
    }

    @Test
    fun newSectionsKeepTheEpisodeWithTheCursor() {
        val eps = eps(120)
        val blocks = EpisodeLogic.groups(eps, 1, 1, emptyList())
        val seasons = EpisodeLogic.groups(eps, 1, 1, listOf(season(1, 61), season(2, 16), season(3, 43)))
        assertEquals(listOf(0, 61, 77), seasons.map { it.from })
        val second = blocks[1].from
        assertTrue(DetailLoadLogic.cursorMoves(second + 5, second, seasons, second))
        assertTrue("the section that opens ends before the episode", DetailLoadLogic.cursorMoves(70, 0, seasons, 0))
        assertFalse("same section start, its rows stay", DetailLoadLogic.cursorMoves(5, 0, seasons, 0))
        assertFalse("the cursor is not on an episode", DetailLoadLogic.cursorMoves(-1, second, seasons, second))
        assertFalse(DetailLoadLogic.cursorMoves(5, 0, emptyList(), 0))
    }
}
