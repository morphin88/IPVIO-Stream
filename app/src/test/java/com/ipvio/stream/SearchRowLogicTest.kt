package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-583: Down from the category tiles, the card under the cursor when hits are added, and the kept list of live channels. */
class SearchRowLogicTest {
    private val o = SearchRowLogic
    private fun cards(l: List<String>, h: SearchRowLogic.Held? = null) = o.cards(l, h) { it }
    private fun ids(p: String, n: Int) = (1..n).map { "$p$it" }
    private val order = listOf("rs", "rm", "rl", "sp", "pe")

    @Test fun theListIsLookedThroughFromItsStart_thenAtTheRowItself() {
        assertEquals(listOf(0), o.places(order, setOf("rs", "rl"), "rs", 0))
        assertEquals(listOf(0, 1), o.places(order, setOf("rs", "rm"), "rm", 0))
        assertEquals(listOf(0, 2), o.places(order, setOf("rl", "sp"), "sp", 1))   // the Sports Hub button stands above
        assertEquals(listOf(0), o.places(order, emptySet(), "", 0))
    }

    @Test fun withoutTheCursorARowShowsItsFirst60CardsWithUniqueKeys() {
        val c = cards(listOf("a", "b", "a") + ids("x", 100))
        assertEquals(60, c.items.size)
        assertEquals(listOf("a", "b", "a#2"), c.keys.take(3))
        assertEquals(60, c.keys.toSet().size)
        assertNull(c.held)
    }

    @Test fun hitsAddedInFront_keepTheCardUnderTheCursor() {
        val old = ids("x", 30)
        val c = cards(ids("n", 10) + old, SearchRowLogic.Held("x4", "x4", 3))
        assertEquals("x4", c.items[13])
        assertEquals("x4", c.keys[13])
        assertEquals(13, c.held!!.index)
    }

    @Test fun moreThan60HitsAddedInFront_theRowReachesToTheCursor() {
        val c = cards(ids("n", 80) + ids("x", 30), SearchRowLogic.Held("x4", "x4", 3))
        assertEquals("x4", c.keys[83])
        assertEquals(94, c.items.size)   // and a few cards further, so Right goes on
    }

    @Test fun aTitleReplacedByAnotherLanguage_leavesTheCursorInItsPlace() {
        val first = cards(listOf("a", "b-en", "c"), SearchRowLogic.Held("b-en", "b-en", 1)).let { cards(listOf("a", "b-de", "c"), it.held) }
        assertEquals(listOf("a", "b-en", "c"), first.keys)   // the same key for the new title: the card and the cursor stay
        assertEquals("b-de", first.held!!.id)
        // and from then on the new title is followed
        val next = cards(listOf("n", "a", "b-de", "c"), first.held)
        assertEquals("b-en", next.keys[2])
        assertEquals(2, next.held!!.index)
    }

    @Test fun theOldTitleComesBack_keysStayUnique() {
        val c = cards(listOf("b-en", "b-de"), SearchRowLogic.Held("b-en", "b-de", 0))
        assertEquals("b-en", c.keys[1])
        assertEquals(2, c.keys.toSet().size)
    }

    @Test fun aShorterList_keepsTheCursorOnTheLastCard() {
        val c = cards(listOf("p", "q"), SearchRowLogic.Held("x", "x", 9))
        assertEquals(1, c.held!!.index)
        assertEquals(listOf("p", "x"), c.keys)
        assertTrue(cards(emptyList(), SearchRowLogic.Held("x", "x", 9)).items.isEmpty())
    }

    @Test fun aChannelWithTwoShows_isNotMixedUp() {
        val c = cards(listOf("c", "d", "c"), SearchRowLogic.Held("c#2", "c", 2))
        assertEquals(2, c.held!!.index)
        assertEquals(listOf("c", "d", "c#2"), c.keys)
    }

    @Test fun moviesAndSeriesAdded_keepTheListOfLiveChannels() {
        val live = BigLiveList.make()
        fun liveOf(l: List<Item>) = l.filter { it.kind == Kind.LIVE }
        val movies = (1..500).map { Item("m$it", Kind.MOVIE, "Film $it", 2000, "http://example.invalid/$it", null, "Drama") }
        val old = liveOf(live)
        assertSame(old, o.keepSame(old, liveOf(movies + live)))
        val more = liveOf(movies + live.drop(1))
        assertSame(more, o.keepSame(old, more))
    }

    @Test
    fun theRowOfTheBestHitComesFirst() {
        assertEquals(listOf("rm", "rs", "rl", "sp", "pe"), SearchRowLogic.order(true, true, true, false, true))
        assertEquals(listOf("rs", "rm", "rl", "sp", "pe"), SearchRowLogic.order(false, true, true, false, true))
        assertEquals(listOf("rl", "rm", "rs", "sp", "pe"), SearchRowLogic.order(false, false, true, false, true))
        assertEquals(listOf("sp", "rm", "rs", "rl", "pe"), SearchRowLogic.order(false, false, true, true, true))
        assertEquals(listOf("sp", "rm", "rs", "rl", "pe"), SearchRowLogic.order(false, false, false, false, true))
        assertEquals(listOf("rm", "rs", "rl", "sp", "pe"), SearchRowLogic.order(false, false, false, false, false))
    }

    @Test
    fun aSportHitBehindMoviesDoesNotMoveTheRows() {
        assertEquals("rm", SearchRowLogic.order(true, false, true, true, true).first())
        assertEquals("rs", SearchRowLogic.order(false, true, true, true, true).first())
    }

    @Test
    fun downOnTheTilesGoesToTheTopRowWithHits() {
        val sportFirst = SearchRowLogic.order(false, false, true, true, true)
        assertEquals("sp", SearchRowLogic.firstRow(sportFirst, setOf("rl", "sp", "pe")))
        assertEquals("pe", SearchRowLogic.firstRow(SearchRowLogic.order(false, false, false, false, false), setOf("pe")))
        assertEquals("", SearchRowLogic.firstRow(sportFirst, emptySet()))
    }
}
