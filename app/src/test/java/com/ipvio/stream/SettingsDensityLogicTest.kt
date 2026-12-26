package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsDensityLogicTest {

    @Test
    fun densePagesAreSmallerButKeepReadableText() {
        val n = SettingsDensityLogic.NORMAL
        val d = SettingsDensityLogic.metrics(true)
        assertTrue(d.pageGap < n.pageGap && d.togglePadV < n.togglePadV && d.selectPadV < n.selectPadV)
        assertTrue(d.fieldHeight < n.fieldHeight && d.chipHeight < n.chipHeight && d.section < n.section)
        // B-108: 15 sp is the smallest text outside the player
        assertTrue(minOf(d.rowTitle, d.buttonText, d.fieldText, d.tabText, d.section) >= 15)
        assertEquals(n, SettingsDensityLogic.metrics(false))
    }

    @Test
    fun tileRowsKeepGroupsInTheirColumnAndLeaveGaps() {
        assertEquals(
            listOf(listOf(0, 10, 7), listOf(1, 11, null), listOf(13, null, null)),
            SettingsDensityLogic.tileRows(listOf(listOf(0, 1, 13), listOf(10, 11), listOf(7))),
        )
        assertEquals(emptyList<List<Int?>>(), SettingsDensityLogic.tileRows(emptyList()))
    }

    @Test
    fun everyTileOfTheOverviewIsInExactlyOneRow() {
        val columns = SettingsGroups.GROUPS.map { it.second }
        assertEquals(columns.flatten().sorted(), SettingsDensityLogic.tileRows(columns).flatten().filterNotNull().sorted())
    }
}
