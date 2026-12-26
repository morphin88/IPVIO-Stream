package com.ipvio.stream

import com.ipvio.stream.SportHubLogic.Layout
import com.ipvio.stream.SportHubLogic.Section
import com.ipvio.stream.SportHubLogic.Tab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-404: order, hiding, start tab and restore of the user's own Sports Hub. */
class SportLayoutTest {
    @Test fun defaultsAreTheHubAsItWas() {
        val l = Layout()
        assertEquals(SportHubLogic.TABS, l.tabs)
        assertEquals(SportHubLogic.SECTIONS, l.sections)
        assertEquals(Tab.OVERVIEW, l.startTab)
        assertEquals(SportHubLogic.Density.COMPACT, SportHubLogic.densityOf(l.density))
        assertTrue(l.yours && l.crests && l.channel && l.league)
    }

    @Test fun aStoredOrderIsRead() {
        val text = Tab.entries.reversed().joinToString(",") { it.id }
        assertEquals(Tab.entries.reversed(), SportHubLogic.tabOrder(text))
        assertEquals(listOf(Section.NEWS, Section.FEATURED, Section.LIVE, Section.UPCOMING, Section.FINALS), SportHubLogic.sectionOrder("news,featured,live,upcoming,finals"))
    }

    @Test fun noOrUnknownStoredValuesGiveTheDefault() {
        assertEquals(SportHubLogic.TABS, SportHubLogic.tabOrder(null))
        assertEquals(SportHubLogic.TABS, SportHubLogic.tabOrder("future,,x"))
        assertEquals(SportHubLogic.SECTIONS, SportHubLogic.sectionOrder(""))
        assertEquals(setOf("news"), SportHubLogic.sectionsOff("news,future"))
        assertEquals(SportHubLogic.Density.COMPACT, SportHubLogic.densityOf(7))
    }

    @Test fun aMissingEntryStandsBehindItsNeighbourAndNoneIsDoubled() {
        // An older value without "archive" and "live": "live" goes behind "overview", "archive" behind "channels"
        val order = SportHubLogic.tabOrder("channels,overview,schedule,leagues,teams,favorites,channels")
        assertEquals(listOf(Tab.CHANNELS, Tab.ARCHIVE, Tab.OVERVIEW, Tab.LIVE, Tab.SCHEDULE, Tab.LEAGUES, Tab.TEAMS, Tab.FAVORITES), order)
        assertEquals(Tab.entries.size, order.toSet().size)
        assertEquals(Section.FEATURED, SportHubLogic.sectionOrder("news,live").first())
    }

    @Test fun hidingKeepsTheOrderAndTheLastTabStays() {
        val order = SportHubLogic.tabOrder("live,overview")
        val l = Layout(tabOrder = order, hidden = setOf(Tab.OVERVIEW.index))
        assertFalse(Tab.OVERVIEW in l.tabs)
        assertEquals(Tab.LIVE, l.tabs.first())
        val allButOne = Tab.entries.filter { it != Tab.TEAMS }.map { it.index }.toSet()
        assertFalse(SportHubLogic.canHide(allButOne, Tab.TEAMS))
        assertTrue(SportHubLogic.canHide(allButOne, Tab.LIVE))
        assertTrue(SportHubLogic.canHide(emptySet(), Tab.TEAMS))
        // A damaged value that hides everything shows everything
        assertEquals(SportHubLogic.TABS, Layout(hidden = Tab.entries.map { it.index }.toSet()).tabs)
    }

    @Test fun aHiddenStartTabOpensTheFirstShownOne() {
        val l = Layout(tabOrder = SportHubLogic.tabOrder("schedule,overview"), hidden = setOf(Tab.LIVE.index), start = Tab.LIVE.index)
        assertEquals(l.tabs.first(), l.startTab)
        assertEquals(Tab.TEAMS, l.copy(start = Tab.TEAMS.index).startTab)
        // A link to a hidden tab still has a place in the row, at its position in the user's order
        assertEquals(l.tabOrder, SportHubLogic.tabRow(l.hidden, Tab.LIVE, l.tabOrder))
    }

    @Test fun sectionsSwitchedOffAreLeftOut() {
        val l = Layout(sectionOrder = SportHubLogic.sectionOrder("news,featured"), sectionsOff = setOf("live", "finals"))
        assertEquals(listOf(Section.NEWS, Section.FEATURED, Section.UPCOMING), l.sections)
        assertTrue(Layout(sectionsOff = Section.entries.map { it.id }.toSet()).sections.isEmpty())
    }

    @Test fun thePreviewFollowsTheMarkedRow() {
        val l = Layout(hidden = setOf(Tab.LIVE.index), start = Tab.TEAMS.index)
        assertEquals(Tab.SCHEDULE, SportHubLogic.previewTab(SportHubLogic.tabKey(Tab.SCHEDULE), l))
        assertEquals(Tab.OVERVIEW, SportHubLogic.previewTab(SportHubLogic.tabKey(Tab.LIVE), l))
        assertEquals(Tab.TEAMS, SportHubLogic.previewTab(SportHubLogic.START_KEY, l))
        assertEquals(Tab.OVERVIEW, SportHubLogic.previewTab(SportHubLogic.sectionKey(Section.NEWS), l.copy(hidden = setOf(Tab.OVERVIEW.index))))
        assertEquals(Tab.OVERVIEW, SportHubLogic.previewTab(null, l))
    }

    @Test fun undoRestoresTheWholeArrangement() {
        val before = Layout()
        val after = before.copy(hidden = setOf(Tab.LIVE.index), density = 2, tabOrder = SportHubLogic.tabOrder("live"))
        val history = UndoHistory<Layout>().before("x", before)
        assertEquals(before, history.undo(after).first)
    }
}
