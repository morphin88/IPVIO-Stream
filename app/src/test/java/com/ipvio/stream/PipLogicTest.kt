package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-706 (#617, B-1116): picture-in-picture. */
class PipLogicTest {
    private fun c(playing: Boolean = true, restricted: Boolean = false) = PipLogic.Candidate(playing, 1920, 1080, restricted)

    @Test fun onlyForPlayingUnrestrictedVideoOnASupportingDevice() {
        assertTrue(PipLogic.mayEnter(true, c()))
        assertFalse(PipLogic.mayEnter(false, c()))
        assertFalse(PipLogic.mayEnter(true, null))
        assertFalse(PipLogic.mayEnter(true, c(playing = false)))
        assertFalse(PipLogic.mayEnter(true, c(restricted = true)))
    }

    @Test fun adultPrivateAndUnknownTitlesStayOffTheHomeScreen() {
        fun movie(title: String, group: String) = Item("1", Kind.MOVIE, title, null, "", null, group)
        assertFalse(PipLogic.restricted(false, movie("Film", "Drama"), false))
        assertTrue(PipLogic.restricted(true, movie("Film", "Drama"), false))
        assertTrue(PipLogic.restricted(false, movie("Film", "Drama"), true))
        assertTrue(PipLogic.restricted(false, movie("Film", "XXX"), false))
        // a movie is in no channel list: what was started lately says its category, and without that the answer is no window
        val started = StartedTitles()
        started.note(movie("Film", "XXX"))
        assertTrue(PipLogic.restricted(false, started.find("1"), false))
        assertTrue(PipLogic.restricted(false, started.find("2"), false))
    }

    @Test fun theWindowKeepsTheShapeInsideAndroidsLimits() {
        assertEquals(1920 to 1080, PipLogic.aspect(1920, 1080))
        assertEquals(16 to 9, PipLogic.aspect(0, 0))
        assertEquals(239 to 100, PipLogic.aspect(4000, 1000))
        assertEquals(100 to 239, PipLogic.aspect(500, 2000))
    }

    @Test fun theMenuEntryStandsOnlyWhereItWorks() {
        val rows = PlayerMenuLogic.film(false)
        assertEquals(rows, PlayerMenuLogic.withPip(rows, false))
        assertEquals(listOf(PlayerMenuLogic.PIP, PlayerMenuLogic.EXTERNAL), PlayerMenuLogic.withPip(rows, true).takeLast(2))
        assertEquals(rows.size + 1, PlayerMenuLogic.withPip(rows, true).size)
    }
}
