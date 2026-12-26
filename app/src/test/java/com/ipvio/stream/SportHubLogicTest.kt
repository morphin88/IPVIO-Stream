package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportHubLogicTest {
    private val tabs = SportHubLogic.TABS
    private fun t(i: Int) = SportHubLogic.tabOf(i)

    @Test fun eightTabsInScreenOrder() = assertEquals(listOf("overview", "live", "schedule", "leagues", "teams", "favorites", "channels", "archive"), SportHubLogic.visible(emptySet()).map { it.id })

    @Test fun storedIndicesKeepTheirMeaning() = assertEquals(tabs, (0..7).map { t(it) })

    @Test fun anUnknownStartTabOpensTheOverview() = assertEquals(SportHubLogic.Tab.OVERVIEW, t(42))

    /** The values the four-area version wrote as start tab. */
    @Test fun startTabsOfTheAreaVersionOpenAFittingTab() =
        assertEquals(listOf("overview", "schedule", "favorites", "channels"), listOf(0, 2, 5, 6).map { t(it).id })

    @Test fun sectionsOfTheOverviewHaveFixedIds() = assertEquals(listOf("featured", "live", "upcoming", "finals", "news"), SportHubLogic.SECTIONS.map { it.id })

    /** All 256 stored combinations: exactly the hidden tabs are gone, and one tab always stays. */
    @Test fun everyStoredHiddenSetMapsToTheRightTabs() {
        for (bits in 0 until 256) {
            val hidden = (0..7).filter { bits and (1 shl it) != 0 }.toSet()
            val want = tabs.filter { it.index !in hidden }.ifEmpty { tabs }
            assertEquals("hidden $hidden", want, SportHubLogic.visible(hidden))
            assertEquals(hidden, SportHubLogic.decode(SportHubLogic.encode(hidden)))
        }
    }

    @Test fun switchingATabChangesNoOtherTab() {
        for (bits in 0 until 256) for (tab in tabs) {
            val hidden = (0..7).filter { bits and (1 shl it) != 0 }.toSet()
            assertEquals(hidden + tab.index, SportHubLogic.withTab(hidden, tab, shown = false))
            assertEquals(hidden - tab.index, SportHubLogic.withTab(hidden, tab, shown = true))
        }
    }

    @Test fun resolveKeepsAShownTabAndMovesOffAHiddenOne() {
        assertEquals(SportHubLogic.Tab.TEAMS, SportHubLogic.resolve(SportHubLogic.Tab.TEAMS, setOf(1, 3)))
        assertEquals(SportHubLogic.Tab.SCHEDULE, SportHubLogic.resolve(SportHubLogic.Tab.OVERVIEW, setOf(0, 1)))
    }

    @Test fun aLinkIntoAHiddenTabShowsItWhileItIsOpen() {
        val hidden = setOf(2, 3, 4, 5, 6)
        assertEquals(listOf("overview", "live", "archive"), SportHubLogic.tabRow(hidden, SportHubLogic.Tab.OVERVIEW).map { it.id })
        assertEquals(listOf("overview", "live", "teams", "archive"), SportHubLogic.tabRow(hidden, SportHubLogic.Tab.TEAMS).map { it.id })
    }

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

    // --- T-403: several sports, "All" as its own state ---

    private val all = listOf("soccer", "golf", "tennis")

    @Test fun fromAllTheFirstSportIsTheOnlyOneAndMoreAreAdded() {
        val one = SportHubLogic.toggleSport(emptySet(), "golf", all)
        assertEquals(setOf("golf"), one)
        assertEquals(setOf("golf", "soccer"), SportHubLogic.toggleSport(one, "soccer", all))
    }

    @Test fun removingTheLastSportOrTickingEveryOneIsAllAgain() {
        assertEquals(emptySet<String>(), SportHubLogic.toggleSport(setOf("golf"), "golf", all))
        assertEquals(emptySet<String>(), SportHubLogic.toggleSport(setOf("golf", "soccer"), "tennis", all))
    }

    @Test fun theStoredChoiceIsReadBackAndASingleSportStaysAChoiceOfOne() {
        assertEquals(setOf("golf", "soccer"), SportHubLogic.decodeSports(SportHubLogic.encodeSports(setOf("soccer", "golf")), all))
        assertEquals(setOf("golf"), SportHubLogic.decodeSports("golf", all))
        assertEquals(emptySet<String>(), SportHubLogic.decodeSports("curling,", all))
        assertEquals(emptySet<String>(), SportHubLogic.decodeSports(null, all))
    }

    @Test fun aChannelStandsUnderItsNameAndItsShowsAndUnderOtherOnlyWithoutBoth() {
        assertEquals(setOf("soccer", "golf"), SportHubLogic.channelSports("golf", listOf("soccer", "other"), "other"))
        assertEquals(setOf("soccer"), SportHubLogic.channelSports("other", listOf("soccer"), "other"))
        assertEquals(setOf("other"), SportHubLogic.channelSports("other", emptyList(), "other"))
    }

    // --- T-322 (maintainer): Back inside the hub goes up one level ---

    @Test fun backFromTheContentGoesToTheTabFirst() {
        assertEquals(SportHubLogic.Back.TO_TAB, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = false, quickOpen = false))
    }

    @Test fun backFromTheTabRowPagesQuickSettingsAndSidebarIsLeftToThem() {
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = true, pageOpen = false, quickOpen = false))
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = false, inTabRow = false, pageOpen = false, quickOpen = false))
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = true, quickOpen = false))
        assertEquals(SportHubLogic.Back.PASS, SportHubLogic.back(hubFocused = true, inTabRow = false, pageOpen = false, quickOpen = true))
    }
}
