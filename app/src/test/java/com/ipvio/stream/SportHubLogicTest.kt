package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportHubLogicTest {
    @Test fun allTabsShownByDefault() = assertEquals(listOf(0, 1, 2, 7, 3, 4, 5, 6), SportHubLogic.visible(emptySet()))
    // T-262a: Archive has the stored index 7, the screen order puts it after Schedule; T-262g: it has content now and is shown
    @Test fun archiveIsShownAfterSchedule() = assertTrue(7 in SportHubLogic.visible(emptySet()))
    @Test fun screenOrderPutsArchiveAfterSchedule() = assertEquals(listOf(0, 1, 2, 7, 3, 4, 5, 6), SportHubLogic.ORDER)
    @Test fun oldStoredValuesKeepTheirMeaning() {
        // an install from before T-262a: hidden "3,4" (Leagues, Teams), start tab 5 (Favorites)
        val hidden = SportHubLogic.decode("3,4")
        assertEquals(listOf(0, 1, 2, 7, 5, 6), SportHubLogic.visible(hidden))   // the new Archive appears (never hidden before)
        assertEquals(5, SportHubLogic.resolve(5, hidden))
    }
    @Test fun indexSevenSurvivesEncodeDecode() = assertEquals(setOf(7), SportHubLogic.decode(SportHubLogic.encode(setOf(7))))
    @Test fun indexEightIsStillDropped() = assertEquals(emptySet<Int>(), SportHubLogic.decode("8"))
    @Test fun hiddenTabsAreLeftOut() = assertEquals(listOf(0, 1, 7, 6), SportHubLogic.visible(setOf(2, 3, 4, 5)))
    @Test fun hidingEverythingShowsEverything() = assertEquals(listOf(0, 1, 2, 7, 3, 4, 5, 6), SportHubLogic.visible((0..7).toSet()))
    @Test fun resolveKeepsAShownTab() = assertEquals(3, SportHubLogic.resolve(3, setOf(1)))
    @Test fun resolveMovesOffAHiddenTab() = assertEquals(0, SportHubLogic.resolve(3, setOf(3)))
    @Test fun resolveWhenFirstIsHiddenTakesTheNextShown() = assertEquals(1, SportHubLogic.resolve(0, setOf(0)))
    @Test fun encodeDecodeRoundTripAndBadInput() {
        assertEquals(setOf(1, 4), SportHubLogic.decode(SportHubLogic.encode(setOf(4, 1))))
        assertEquals(setOf(2), SportHubLogic.decode("2,x,99,-1, "))
        assertEquals(emptySet<Int>(), SportHubLogic.decode(null))
    }
    @Test fun emptySportSelectionMeansAll() {
        assertTrue(SportHubLogic.sportShown(emptySet(), "tennis"))
        assertTrue(SportHubLogic.sportShown(setOf("soccer"), "soccer"))
        assertFalse(SportHubLogic.sportShown(setOf("soccer"), "tennis"))
    }

    // --- T-322 (maintainer): Back inside the hub goes up one level ---

    @Test fun backFromTheContentGoesToTheTabFirst() {
        assertEquals(SportHubLogic.Back.TO_TAB, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = false, quickOpen = false, allChannels = false))
    }

    @Test fun backFromTheTabRowIsLeftToHome() {
        // Home's handler then moves the focus to the sidebar, as before
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = true, pageOpen = false, quickOpen = false, allChannels = false))
    }

    @Test fun backOnAllSportsChannelsReturnsToTheChannelTab() {
        assertEquals(SportHubLogic.Back.CLOSE_ALL_CHANNELS, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = false, quickOpen = false, allChannels = true))
        assertEquals(SportHubLogic.Back.CLOSE_ALL_CHANNELS, SportHubLogic.back(hubFocused = true, inTabRow = true, pageOpen = false, quickOpen = false, allChannels = true))
    }

    @Test fun pagesQuickSettingsAndTheSidebarKeepTheirOwnBack() {
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = false, inTabRow = false, pageOpen = false, quickOpen = false, allChannels = false))
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = true, quickOpen = false, allChannels = false))
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = false, quickOpen = true, allChannels = true))
    }
}
