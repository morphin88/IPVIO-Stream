package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-593: the hub, Home and the notifications share one result for equal live lists. */
class SportSameListLogicTest {
    private val live = BigLiveList.make()

    @Test fun equalListsAreFilteredOnce() {
        val lists = SameList<Item>()
        val store = SigOnce<List<Item>>()
        var passes = 0
        fun sport(l: List<Item>): List<Item> {
            val sig = SigOnce.sigOf(System.identityHashCode(lists.of(l)), l.size)
            return store.peek(sig) ?: SportLogic.sportChannels(l).also { passes++; store.publish(sig, it) }
        }
        val hub = ArrayList(live)
        val alerts = live.filter { it.kind == Kind.LIVE }
        val first = sport(hub)
        repeat(3) { assertSame(first, sport(alerts)); assertSame(first, sport(hub)) }
        assertSame(first, sport(ArrayList(live)))   // a list made anew, as the phone does
        assertEquals(1, passes)
        assertEquals(SportLogic.sportChannels(alerts), first)
    }

    @Test fun anotherListStandsForItself() {
        val lists = SameList<Any>()
        val a = listOf(Any(), Any(), Any())
        assertSame(a, lists.of(a))
        val shorter = a.take(2)
        assertSame(shorter, lists.of(shorter))
        val order = listOf(a[1], a[0])
        assertSame(order, lists.of(order))
        assertSame(order, lists.of(listOf(a[1], a[0])))
        assertSame(a, lists.of(a))
    }

    @Test fun equalTitlesOfAnotherLoadAreAnotherList() {
        fun make() = listOf(Item("c1", Kind.LIVE, "Sky Sport", null, "http://h/1.ts", null, "Sport"))
        val lists = SameList<Item>()
        val old = make()
        val new = make()
        lists.of(old)
        assertSame(new, lists.of(new))
        assertTrue(new[0] !in SportSlotLogic.identities(old))
        assertTrue(old[0] in SportSlotLogic.identities(old))
    }

    private fun ch(id: String, group: String = "Sport") = Item(id, Kind.LIVE, "Channel $id", null, "http://h/$id.ts", null, group)

    @Test fun showsMoveToTheChannelsOfTheNewList() {
        val old = listOf(ch("a"), ch("b"), ch("c"))
        val slots = SportLogic.collect(old, { listOf(EpgEntry("Football " + it.id, "", 100, 200)) }, 0)
        slots.forEach { it.folded() }
        val new = listOf(ch("c"), old[1], ch("d"))
        val moved = SportSlotLogic.onList(slots, new)
        assertEquals(listOf("b", "c"), moved.map { it.ch.id })
        assertSame(slots[1], moved[0])
        assertSame(new[0], moved[1].ch)
        assertNotSame(old[2], moved[1].ch)
        assertSame(slots[2].prog, moved[1].prog)
        assertEquals(slots[2].live, moved[1].live)
        assertEquals(slots[2].folded(), moved[1].folded())
    }

    @Test fun anEqualListKeepsTheShowsSoTheStoredHitsStayValid() {
        val list = listOf(ch("a"), ch("b"))
        val slots = SportLogic.collect(list, { listOf(EpgEntry("Tennis", "", 100, 200)) }, 0)
        val moved = SportSlotLogic.onList(slots, ArrayList(list))
        assertTrue(GuideScanLogic.sameList(slots, moved) { a, b -> a === b })
    }
}
