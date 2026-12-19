package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The settings overview is one grid: one column per group, footer row below (T-161). */
class SettingsGroupsTest {
    private val all = SettingsGroups.GROUPS.flatMap { it.second } + SettingsGroups.FOOTER + SettingsGroups.DONATE

    @Test fun everyPageAppearsExactlyOnce() {
        assertEquals((0..22).toList(), all.sorted())
    }

    @Test fun groupsFitOneScreenGrid() {
        assertTrue(SettingsGroups.GROUPS.size <= 5)
        assertTrue(SettingsGroups.GROUPS.all { it.second.size <= 4 })
        assertTrue(SettingsGroups.FOOTER.size + 1 <= SettingsGroups.GROUPS.size)
    }

    @Test fun discoverPageIsInTheGrid() {
        assertTrue(SettingsGroups.GROUPS.any { DiscoverSettingsLogic.PAGE in it.second })
    }

    @Test fun firstTileIsTopLeftOfTheGrid() {
        assertEquals(SettingsGroups.FIRST, SettingsGroups.GROUPS.first().second.first())
    }
}
