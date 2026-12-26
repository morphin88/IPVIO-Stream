package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpisodeNavLogicTest {
    @Test fun leftOnTheFirstEpisodeGoesBackOneSeason() {
        assertEquals(EpisodeNavLogic.Left.PREVIOUS_SEASON, EpisodeNavLogic.left(0, 0, 2))
    }

    @Test fun leftFurtherDownKeepsTheWayToTheSeasonButtons() {
        assertEquals(EpisodeNavLogic.Left.SEASONS, EpisodeNavLogic.left(0, 4, 2))
    }

    @Test fun leftInTheFirstSeasonGoesToTheSeasonButtons() {
        assertEquals(EpisodeNavLogic.Left.SEASONS, EpisodeNavLogic.left(0, 0, 0))
    }

    @Test fun leftInALaterSectionGoesBackOneSection() {
        assertEquals(EpisodeNavLogic.Left.PREVIOUS_SECTION, EpisodeNavLogic.left(2, 7, 3))
    }

    @Test fun onlyARowWithADescriptionGrows() {
        assertFalse(EpisodeNavLogic.canExpand(null))
        assertFalse(EpisodeNavLogic.canExpand(" "))
        assertTrue(EpisodeNavLogic.canExpand("A ship arrives."))
    }

    @Test fun hintNamesWhatRightDoes() {
        assertEquals("Rechts: nächste Staffel", EpisodeNavLogic.rightHint(1, 3))
        assertEquals("Rechts: nächster Abschnitt", EpisodeNavLogic.rightHint(2, 1))
        assertEquals(null, EpisodeNavLogic.rightHint(1, 1))
    }

    @Test fun theMarkedRowIsBigAtOnceExceptWhileAKeyIsHeld() {
        assertTrue(EpisodeNavLogic.opens(true, true, "A ship arrives.", false))
        assertFalse(EpisodeNavLogic.opens(true, true, "A ship arrives.", true))
        assertFalse(EpisodeNavLogic.opens(false, true, "A ship arrives.", false))
        assertFalse(EpisodeNavLogic.opens(true, true, null, false))
    }

    @Test fun theCursorKeepsTheSecondPlaceOfTheList() {
        assertEquals(0, EpisodeNavLogic.topRow(0))
        assertEquals(0, EpisodeNavLogic.topRow(1))
        assertEquals(6, EpisodeNavLogic.topRow(7))
    }
}
