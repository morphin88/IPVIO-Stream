package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideGroupLogicTest {
    private fun live(id: String, group: String) = Item(id, Kind.LIVE, "Channel $id", null, "http://x/$id", null, group)

    private val all = listOf(live("1", "Sport"), live("2", "News"), live("3", "Sport"), live("4", "Kids"))

    @Test
    fun groupsFollowTheOrderGiven() {
        val sorted = GuideGroupLogic.groups(all) { it.sorted() }
        assertEquals(listOf("Kids", "News", "Sport"), sorted.map { it.first })
    }

    @Test
    fun groupsKeepTheirChannelsInPlaylistOrder() {
        val sport = GuideGroupLogic.groups(all) { it.sorted() }.first { it.first == "Sport" }.second
        assertEquals(listOf("1", "3"), sport.map { it.id })
    }

    @Test
    fun providerOrderIsUsedWhenTheOrderIsIdentity() {
        assertEquals(listOf("Sport", "News", "Kids"), GuideGroupLogic.groups(all) { it }.map { it.first })
    }

    @Test
    fun noGroupsWhenThereIsOnlyOne() {
        assertTrue(GuideGroupLogic.groups(listOf(live("1", "Sport"), live("2", "Sport"))) { it }.isEmpty())
    }

    @Test
    fun unknownNamesFromTheOrderAreSkipped() {
        val res = GuideGroupLogic.groups(all) { listOf("Missing") + it.reversed() }
        assertEquals(listOf("Kids", "News", "Sport"), res.map { it.first })
    }
}
