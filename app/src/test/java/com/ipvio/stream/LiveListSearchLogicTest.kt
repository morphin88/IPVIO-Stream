package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class LiveListSearchLogicTest {
    private fun ch(title: String, group: String) = Item(title, Kind.LIVE, title, null, "http://x/$title", null, group)

    private val channels = listOf(
        ch("Sky Sport 4K", "UK | Sports"),
        ch("BBC One", "UK | 4K"),
        ch("RTL 4K", "DE | 4K"),
        ch("BBC Two HD", "UK | General"),
    )

    private fun hits(query: String, hidden: Set<String> = emptySet()) =
        LiveListSearchLogic.hits(channels, query, hidden).map { it.title }

    @Test fun everyWordMustMatchNameOrCategoryInAnyOrder() {
        assertEquals(setOf("Sky Sport 4K", "BBC One"), hits("4K UK").toSet())
        assertEquals(hits("4K UK").toSet(), hits("uk 4k").toSet())
        assertEquals(listOf("Sky Sport 4K"), hits("uk 4k sky"))
        assertEquals(emptyList<String>(), hits("4k fr"))
    }

    @Test fun blankQueryGivesBackTheWholeList() {
        assertSame(channels, LiveListSearchLogic.hits(channels, ""))
        assertSame(channels, LiveListSearchLogic.hits(channels, "  ", setOf("UK | 4K")))
    }

    @Test fun onlyTheShownCategoryIsSearched() {
        val shown = channels.filter { it.group == "UK | General" }
        assertEquals(listOf("BBC Two HD"), LiveListSearchLogic.hits(shown, "bbc").map { it.title })
    }

    @Test fun channelsOfHiddenCategoriesAreNoHits() {
        assertEquals(listOf("Sky Sport 4K"), hits("4k uk", setOf("UK | 4K")))
    }

    @Test fun anEndedSearchStops() {
        class Stop : RuntimeException()
        var stopped = false
        try { LiveListSearchLogic.hits(channels, "4k") { throw Stop() } } catch (e: Stop) { stopped = true }
        assertTrue(stopped)
    }

    @Test fun buttonStandsAboveAChannelListOnly() {
        assertTrue(LiveListSearchLogic.offered(LIVE_ALL, 3))
        assertTrue(LiveListSearchLogic.offered("UK | 4K", 1))
        assertFalse(LiveListSearchLogic.offered(LIVE_ALL, 0))
        assertFalse(LiveListSearchLogic.offered(LIVE_HOME, 3))
        assertFalse(LiveListSearchLogic.offered(LIVE_SEARCH, 3))
    }
}
