package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNotSame
import org.junit.Test

class PlayerOverlayFilterLogicTest {
    private val all = listOf("a" to 0, "b" to 1, "c" to 0, "d" to 1)

    @Test fun emptySelectionKeepsEveryPlaylist() {
        assertSame(all, PlayerOverlayFilterLogic.filter(all, emptySet()) { it.second })
    }

    @Test fun onePlaylistShowsOnlyItsChannels() {
        assertEquals(listOf("a", "c"), PlayerOverlayFilterLogic.filter(all, setOf(0)) { it.second }.map { it.first })
    }

    @Test fun noPlaylistSelectedShowsNothing() {
        assertEquals(emptyList<Pair<String, Int>>(), PlayerOverlayFilterLogic.filter(all, setOf(-1)) { it.second })
    }

    @Test fun categoryRowIndexFollowsTheRowOrder() {
        val lists = listOf("l1", "l2")
        val cats = listOf("FR", "DE", "UK")
        assertEquals(0, PlayerOverlayFilterLogic.catRowIndex("FAV", "FAV", lists, cats))
        assertEquals(2, PlayerOverlayFilterLogic.catRowIndex("l2", "FAV", lists, cats))
        assertEquals(3, PlayerOverlayFilterLogic.catRowIndex(LIVE_ALL, "FAV", lists, cats))
        assertEquals("a provider category called ALL is its own row", 5, PlayerOverlayFilterLogic.catRowIndex("ALL", "FAV", listOf("L:1"), listOf("News", "Sport", "ALL")))
        assertEquals(5, PlayerOverlayFilterLogic.catRowIndex("DE", "FAV", lists, cats))
        assertEquals(0, PlayerOverlayFilterLogic.catRowIndex("gone", "FAV", lists, cats))
    }

    @Test fun theFilteredListIsTheSameObjectForTheSameListAndSources() {
        fun ch(id: String, src: Int) = Item(id, Kind.LIVE, id, null, "u", null, "g", src = src)
        val all = listOf(ch("a", 0), ch("b", 1))
        PlayerOverlayLists.clear()
        val one = PlayerOverlayLists.get(all, setOf(1))
        assertEquals(listOf("b"), one.map { it.id })
        assertSame(one, PlayerOverlayLists.get(all, setOf(1)))
        assertSame(all, PlayerOverlayLists.get(all, emptySet()))
        assertEquals(listOf("a"), PlayerOverlayLists.get(all, setOf(0)).map { it.id })
        PlayerOverlayLists.clear()
        assertNotSame(one, PlayerOverlayLists.get(all, setOf(1)))
    }
}
