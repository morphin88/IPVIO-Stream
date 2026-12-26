package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-594: the channel window after a playlist refresh, and the archive search without a guide. */
class SportScreenLogicTest {
    @Test
    fun theTextsOfAnOldChannelListAreNotUsedForANewOne() {
        val old = listOf("Arena 1", "Deich TV")
        val texts = SportPickTexts(old) { it.lowercase() }
        assertEquals(listOf("arena 1", "deich tv"), texts.of(old))
        assertNull(texts.of(old + "Deich Sport"))
        // Same length and even equal content: another list, the texts are built again
        assertNull(texts.of(listOf("Deich TV", "Arena 1")))
        assertNull(texts.of(ArrayList(old)))
    }

    @Test
    fun aSearchWithTheTextsOfItsOwnListFindsTheNewChannels() {
        val new = listOf("Arena 1", "Deich TV", "Deich Sport")
        val texts = SportPickTexts(new) { SportShowGroupLogic.haystack(listOf(it)) }
        assertEquals(listOf("Deich TV", "Deich Sport"), SportChannelPickLogic.search(new, texts.of(new)!!, "deich"))
    }

    @Test
    fun onlyAGuideWithPastShowsCountsAsRead() {
        val now = 100_000L
        assertFalse(SportScreenLogic.hasPast(emptyList(), now))
        assertFalse(SportScreenLogic.hasPast(listOf(EpgEntry("now", "", now - 60, now + 60), EpgEntry("next", "", now + 60, now + 120)), now))
        assertTrue(SportScreenLogic.hasPast(listOf(EpgEntry("over", "", now - 7200, now), EpgEntry("now", "", now, now + 60)), now))
    }
}
