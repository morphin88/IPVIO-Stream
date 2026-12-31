package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

/** T-568: list rules of Live TV and the TV guide. */
class LiveListLogicTest {
    private fun item(id: String, title: String = id) = Item(id, Kind.LIVE, title, null, "", null, "Group")
    private val id: (Item) -> String = { it.id }

    @Test fun `row of the channel itself`() = assertEquals(1, LiveListLogic.rowOf(listOf(item("a"), item("b")), emptyMap(), "b", id))
    @Test fun `no row for an unknown channel or an empty list`() {
        assertEquals(-1, LiveListLogic.rowOf(listOf(item("a")), emptyMap(), "x", id))
        assertEquals(-1, LiveListLogic.rowOf(emptyList(), emptyMap(), "a", id))
    }

    @Test fun `another quality version leads to the row that stands for it`() {
        val all = listOf(item("n", "News HD"), item("shd", "Kanal HD"), item("s4k", "Kanal 4K"), item("ssd", "Kanal SD"))
        val b = LiveBundleLogic.bundle(all)
        assertEquals(listOf("n", "s4k"), b.list.map { it.id })
        for (v in listOf("shd", "s4k", "ssd")) assertEquals(1, LiveListLogic.rowOf(b.list, b.variants, v, id))
        assertEquals(0, LiveListLogic.rowOf(b.list, b.variants, "n", id))
    }

    @Test fun `a seen list answers like a copy`() {
        val l = List(5_000) { item("c${it % 4_900}") }
        val copy = l.map { it.id }
        val seen = l.seenAs { it.id }
        assertEquals(copy, seen)
        for (k in listOf("c0", "c99", "c4899", "x")) { assertEquals(copy.indexOf(k), seen.indexOf(k)); assertEquals(k in copy, k in seen) }
        val memo = mapOf("A" to "c4000", "B" to "x")
        for (cat in listOf("A", "B", "C")) assertEquals(LiveChanReturnLogic.target(memo, cat, copy), LiveChanReturnLogic.target(memo, cat, seen))
        assertEquals(-1, LiveChanReturnLogic.target(memo, "A", emptyList<Item>().seenAs { it.id }))
    }

    @Test fun `the category of the playing channel is the same as with copies`() {
        val cats = List(40) { c -> List(100) { item("c$c-$it") } } + listOf(emptyList(), listOf(item("c3-7")))
        val copy = cats.map { c -> c.map { it.id } }
        val seen = cats.seenAs { c -> c.seenAs { it.id } }
        for (k in listOf("c0-0", "c3-7", "c39-99", "x")) for (at in listOf(0, 3, 41, 99))
            assertEquals(GuideNowLogic.categoryFor(copy, at, k), GuideNowLogic.categoryFor(seen, at, k))
    }

    @Test fun `an own list is looked up once and again after a change`() {
        val live = List(1_000) { item("c$it") } + item("c5", "second c5")   // an id that occurs twice: the last one, as before
        var looks = 0
        val own = OwnListItems { ids -> looks++; ChannelIndex(live).lookup(ids) }
        val l = ChList(1, "Evening", listOf("c9", "gone", "c5", "c700"))
        val first = own.of(l)
        assertEquals(ChannelListLogic.resolve(l, ChannelIndex(live).byId()), first)
        assertSame(first, own.of(l))
        assertSame(first, own.of(l.copy()))
        assertEquals(1, looks)
        val more = own.of(l.copy(ids = l.ids + "c1"))
        assertNotSame(first, more)
        assertEquals(listOf("c9", "c5", "c700", "c1"), more.map { it.id })
        assertEquals(2, looks)
        assertEquals(emptyList<Item>(), own.of(ChList(2, "Empty", emptyList())))
    }

    @Test fun `the first list always gets the cursor, a later one only while nobody pressed a key`() {
        val r = LiveRestore("GEN:movies", 7, 1_000)
        assertEquals(true, r.next(false, 9, 1_100))
        assertEquals(false, r.next(false, 8, 1_200))
        assertEquals(true, r.next(false, 7, 1_300))
        assertEquals(false, r.next(false, 7, 1_000 + LiveRestore.MAX_MS))
        r.done = true
        assertEquals(false, r.next(false, 7, 1_300))
        val t = LiveRestore("ALL", 0, 0)
        assertEquals(true, t.next(true, 0, 10))
        assertEquals(false, t.next(true, 0, 20))
    }

    // T-641: back from the player to a page without a row for the channel
    private fun at(r: LiveRestore, sel: String, row: Int = -1, cards: Boolean = true, touch: Boolean = false, keys: Long = 3, now: Long = 500) =
        r.fallback(sel, row, cards, touch, keys, now)

    @Test fun channelWithoutRow_cursorGoesToTheFirstCardOnHome() {
        assertEquals(LiveRestore.Fallback.FIRST_CARD, at(LiveRestore(LIVE_HOME, 3, 0), LIVE_HOME))
        assertEquals(LiveRestore.Fallback.CATEGORY, at(LiveRestore(LIVE_HOME, 3, 0), LIVE_HOME, cards = false))
    }

    @Test fun channelWithoutRow_cursorGoesToTheShownCategory() {
        for (sel in listOf("SEARCH", "GEN:news", "ALL")) assertEquals(LiveRestore.Fallback.CATEGORY, at(LiveRestore(sel, 3, 0), sel))
    }

    @Test fun fallback_neverMovesTheCursorAwayFromTheViewer() {
        val r = LiveRestore("GEN:news", 3, 0)
        assertEquals("the channel has a row", LiveRestore.Fallback.NONE, at(r, "GEN:news", row = 0))
        assertEquals("a key was pressed", LiveRestore.Fallback.NONE, at(r, "GEN:news", keys = 4))
        assertEquals("another category", LiveRestore.Fallback.NONE, at(r, "ALL"))
        assertEquals("touch has no cursor", LiveRestore.Fallback.NONE, at(r, "GEN:news", touch = true))
        assertEquals("too late", LiveRestore.Fallback.NONE, at(r, "GEN:news", now = LiveRestore.MAX_MS))
        r.done = true
        assertEquals("already placed", LiveRestore.Fallback.NONE, at(r, "GEN:news"))
    }
}
