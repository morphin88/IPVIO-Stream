package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224g: detail page decisions on touch versus TV. */
class DetailTouchLogicTest {
    @Test
    fun trailerStartsByItselfOnTvOnly() {
        assertTrue(DetailTouchLogic.autoTrailer(touch = false))
        assertFalse(DetailTouchLogic.autoTrailer(touch = true))
    }

    @Test
    fun trailerButtonAlwaysAsksInTheAppOrOnYoutube() {
        // T-244 (#339): independent of the automatic trailer setting and of TV or touch
        assertTrue(DetailTouchLogic.trailerButtonAsks())
    }

    @Test
    fun episodeMenuHasTheTwoKeyActions() {
        assertEquals(listOf(DetailTouchLogic.EpAction.TOGGLE_SEEN, DetailTouchLogic.EpAction.DOWNLOAD), DetailTouchLogic.episodeActions(true))
        assertEquals(listOf(DetailTouchLogic.EpAction.TOGGLE_SEEN), DetailTouchLogic.episodeActions(false))
    }

    @Test
    fun episodeLabelsFollowTheWatchedState() {
        assertEquals("Als gesehen markieren", DetailTouchLogic.episodeLabel(DetailTouchLogic.EpAction.TOGGLE_SEEN, seen = false))
        assertEquals("Als ungesehen markieren", DetailTouchLogic.episodeLabel(DetailTouchLogic.EpAction.TOGGLE_SEEN, seen = true))
        assertEquals("Herunterladen", DetailTouchLogic.episodeLabel(DetailTouchLogic.EpAction.DOWNLOAD, seen = true))
    }

    @Test
    fun hintOnlyOnTheFirstEpisodeOnTouch() {
        assertTrue(DetailTouchLogic.showEpisodeHint(touch = true, indexInList = 0))
        assertFalse(DetailTouchLogic.showEpisodeHint(touch = true, indexInList = 1))
        assertFalse(DetailTouchLogic.showEpisodeHint(touch = false, indexInList = 0))
    }

    @Test
    fun rowsWrapAndProfileScrollsOnTouchOnly() {
        assertTrue(DetailTouchLogic.wrapRows(true)); assertFalse(DetailTouchLogic.wrapRows(false))
        assertTrue(DetailTouchLogic.profileScrolls(true)); assertFalse(DetailTouchLogic.profileScrolls(false))
    }

    @Test fun seriesOnTvHasTwoColumnsFullPageAndOpenCinemaView() {
        assertTrue(DetailTouchLogic.twoColumn(isSeries = true, showActions = true, touch = false))
        assertFalse(DetailTouchLogic.twoColumn(isSeries = false, showActions = true, touch = false))
        assertFalse(DetailTouchLogic.twoColumn(isSeries = true, showActions = false, touch = false))
        assertFalse(DetailTouchLogic.twoColumn(isSeries = true, showActions = true, touch = true))
    }

    @Test fun closedCinemaStripAlreadyLooksLikeTheSeriesPage() {
        assertTrue(DetailTouchLogic.wideSeries(isSeries = true, touch = false))
        assertFalse(DetailTouchLogic.wideSeries(isSeries = false, touch = false))
        assertFalse(DetailTouchLogic.wideSeries(isSeries = true, touch = true))
    }
}
