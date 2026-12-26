package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-364: with "Always show playback options" on, a title with choices opens with its trailer held, so the choices are seen. */
class TrailerHoldTest {
    private fun src(name: String) = java.io.File("src/main/java/com/ipvio/stream/$name").takeIf { it.exists() }?.readText()

    @Test
    fun theTrailerIsHeldWhenTheOptionsAreAlwaysShownAndTheTitleHasChoices() {
        assertTrue(DetailOptionsLogic.holdTrailer(alwaysShow = true, hasChoices = true, byUser = false))
    }

    @Test
    fun theTrailerPlaysWhenTheSettingIsOff() {
        assertFalse(DetailOptionsLogic.holdTrailer(alwaysShow = false, hasChoices = true, byUser = false))
    }

    @Test
    fun aTitleWithOneSourceKeepsItsTrailer() {
        assertFalse(DetailOptionsLogic.holdTrailer(alwaysShow = true, hasChoices = false, byUser = false))
    }

    @Test
    fun theTrailerIsLeftAloneOnceTheUserStartedOrStoppedIt() {
        assertFalse(DetailOptionsLogic.holdTrailer(alwaysShow = true, hasChoices = true, byUser = true))
    }

    @Test
    fun theTitlePageHoldsTheTrailerWhenChoicesAreKnown() {
        val detail = src("DetailScreen.kt") ?: error("source not found")
        assertTrue(detail.contains("if (DetailOptionsLogic.holdTrailer(AppSettings.playOptsOpen, hasChoices, trailerByUser)) trailerPaused = true"))
        // The same condition as the "Playback options" button, so a title without choices keeps its trailer
        assertTrue(detail.contains("val hasChoices = (item.kind == Kind.MOVIE && movieAlts.size > 1) || DetailOptionsLogic.showOptionsRow(multi, qualities.size, labels.size)"))
        assertTrue(detail.contains("if (hasChoices)"))
    }

    @Test
    fun everyWayTheUserStartsOrStopsTheTrailerCounts() {
        val detail = src("DetailScreen.kt") ?: error("source not found")
        // T-401: one way to stop ("Stop trailer" on the page and over the trailer, Back) and one to start ("Resume
        // trailer", "Play in app"); both mark the choice as the user's
        assertTrue(detail.contains("fun stopTrailer() { closedByUser = true; trailerKeys.closed(); trailerAsked = false; trailerByUser = true; trailerPaused = true }"))
        assertTrue(detail.contains("fun askTrailer() { closedByUser = false; trailerRun++; trailerByUser = true; trailerPaused = true; trailerAsked = true }"))
        assertTrue(detail.contains("if (trailerPaused) askTrailer() else stopTrailer()"))
        assertTrue(detail.contains("BackHandler(enabled = trailerAsked || trailerVisible) { stopTrailer() }"))
        assertFalse(detail.contains("trailerPaused = !trailerPaused"))
        assertFalse(detail.contains("trailerPaused = false"))
    }
}
