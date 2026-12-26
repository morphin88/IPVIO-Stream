package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverMenuLogic as L

/** T-275e: menu area "Discover" (id 13), its gate (shown, dimmed, hidden) and the states of the Discover screen. */
class DiscoverMenuLogicTest {

    @Test fun discoverIsTheNewLastId() {
        assertEquals(13, MenuLogic.DISCOVER)
        assertEquals(16, MenuLogic.COUNT)
        assertTrue(MenuLogic.DISCOVER in MenuLogic.DEFAULT_ORDER)
        assertEquals(MenuLogic.COUNT, MenuLogic.DEFAULT_ORDER.toSet().size)
        // Not hidden through menu_hidden: the Discover gate decides, the user's hidden list stays as it was
        assertFalse(MenuLogic.DISCOVER in MenuLogic.parseHidden(MenuLogic.DEFAULT_HIDDEN))
        assertEquals(listOf(4, 6, 12), MenuLogic.parseHidden(MenuLogic.DEFAULT_HIDDEN))
    }

    @Test fun storedOrderFromBeforeStaysValid_discoverGoesInFrontOfSettings() {
        // The full default order of 1.x as stored before T-275e
        val old = "0,3,1,2,10,6,7,8,9,4,11,12,5"
        assertEquals(listOf(0, 3, 1, 2, 14, 15, 10, 6, 7, 8, 9, 4, 11, 12, 13, 5), MenuLogic.parseOrder(old))   // T-276f: Anime after Series
        // A user order with Settings in the middle: every old position is kept, Discover lands in front of Settings
        assertEquals(listOf(0, 1, 13, 5, 3, 2, 14, 15, 10, 6, 7, 8, 9, 4, 11, 12), MenuLogic.parseOrder("0,1,5,3,2,10,6,7,8,9,4,11,12"))
        // An order that already holds Discover keeps its place
        assertEquals(listOf(13, 0, 3, 1, 2, 14, 15, 10, 6, 7, 8, 9, 4, 11, 12, 5), MenuLogic.parseOrder("13,0,3,1,2,10,6,7,8,9,4,11,12,5"))
    }

    @Test fun storedHiddenListKeepsWorking() {
        assertEquals(listOf(4, 6, 12), MenuLogic.parseHidden("4,6,12"))
        // The user may still hide Discover under Settings > Menu
        assertEquals(listOf(4, 13), MenuLogic.parseHidden("4,13"))
        assertEquals(listOf(13), MenuLogic.toggle(emptyList(), MenuLogic.DISCOVER))
        // Ids beyond the menu are still dropped
        assertEquals(listOf(4), MenuLogic.parseHidden("4,16,99"))
    }

    @Test fun entryFollowsMainSwitchAndMenuOff() {
        assertEquals(L.Entry.SHOWN, L.entry(on = true, menuOff = true))
        assertEquals(L.Entry.SHOWN, L.entry(on = true, menuOff = false))
        assertEquals(L.Entry.GONE, L.entry(on = false, menuOff = true))     // default when off: hidden (D4)
        assertEquals(L.Entry.DIMMED, L.entry(on = false, menuOff = false))  // "Show the menu entry when Discover is off"
    }

    @Test fun defaultsGiveHiddenEntryWithoutKey_andShownEntryWithKey() {
        val d = DiscoverPrefsLogic.Settings()
        // No stored choice (existing user, D3 reading): without a working key the entry is gone, with one it is shown
        assertEquals(L.Entry.GONE, L.entry(DiscoverSettingsLogic.effectiveOn(d.on, keyWorks = false), d.menuOff))
        assertEquals(L.Entry.SHOWN, L.entry(DiscoverSettingsLogic.effectiveOn(d.on, keyWorks = true), d.menuOff))
        // A stored "off" wins over a working key
        assertEquals(L.Entry.GONE, L.entry(DiscoverSettingsLogic.effectiveOn(false, keyWorks = true), d.menuOff))
    }

    @Test fun gateRemovesOnlyDiscoverAndOnlyWhenGone() {
        val v = listOf(0, 3, 13, 5)
        assertEquals(listOf(0, 3, 5), L.gate(v, L.Entry.GONE))
        assertEquals(v, L.gate(v, L.Entry.SHOWN))
        assertEquals(v, L.gate(v, L.Entry.DIMMED))
        // Hidden by the user (not in the visible list): stays hidden whatever the gate says
        assertEquals(listOf(0, 5), L.gate(listOf(0, 5), L.Entry.SHOWN))
    }

    @Test fun screenAsksForKeyFirst() {
        assertEquals(L.Screen.NO_KEY, L.screen(keyWorks = false, on = true))
        assertEquals(L.Screen.NO_KEY, L.screen(keyWorks = false, on = false))
        assertEquals(L.Screen.OFF, L.screen(keyWorks = true, on = false))
        assertEquals(L.Screen.READY, L.screen(keyWorks = true, on = true))
    }

    @Test fun everyNewTextHasARowInEveryBlock() {
        val blocks = listOf(DictT275, DictT275Nl, DictT275Ar, DictT275Pl, DictT275Zh, DictT275Pt, DictT275He, DictT275Uk)
        for (t in L.newTexts()) for ((i, b) in blocks.withIndex()) {
            val row = b.lineSequence().firstOrNull { it.split('¦')[0].trim() == t }
            assertTrue("missing '$t' in block $i", row != null)
            val cols = row!!.split('¦').map(String::trim)
            assertEquals("columns of '$t' in block $i", if (i == 0) 9 else 2, cols.size)
            cols.drop(1).forEach { assertNotEquals("German copy of '$t' in block $i", t, it) }
        }
        assertEquals(L.newTexts().size, L.newTexts().toSet().size)
    }

    @Test fun reusedKeysAreNotNewRows() {
        val main = DictT275.lineSequence().map { it.split('¦')[0].trim() }.toSet()
        listOf(L.TURN_ON, L.SETTINGS, L.OFF_MARK).forEach { assertFalse(it in main) }
    }
}
