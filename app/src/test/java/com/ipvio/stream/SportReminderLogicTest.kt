package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportReminderLogicTest {
    private fun r(k: String, s: Long, l: String = "A – B") = SportReminderLogic.Reminder(k, s, l)
    private val L = SportReminderLogic

    @Test fun encodeAndDecodeRoundTrip() {
        val list = listOf(r("soccer/ger.1|1", 1000, "Dortmund – Bayern"), r("ch|7|2000", 2000, "Snooker · Eurosport"))
        val back = L.decode(L.encode(list))
        assertEquals(list.map { it.key }, back.map { it.key }); assertEquals(list.map { it.start }, back.map { it.start }); assertEquals(list.map { it.label }, back.map { it.label })
    }
    @Test fun decodeOfNothingIsEmpty() { assertTrue(L.decode(null).isEmpty()); assertTrue(L.decode("").isEmpty()); assertTrue(L.decode("  ").isEmpty()) }
    @Test fun decodeSkipsDamagedLines() {
        val s = "k1\t100\tok\nbroken\nk2\tabc\tbad number\n\t50\tno key\nk3\t0\tzero start\nk4\t300\tfine"
        assertEquals(listOf("k1", "k4"), L.decode(s).map { it.key })
    }
    @Test fun decodeKeepsTheFirstLineOfAKey() = assertEquals(100L, L.decode("k\t100\ta\nk\t200\tb").single().start)
    @Test fun labelsWithTabsAndNewlinesStayOneLine() {
        val back = L.decode(L.encode(listOf(r("k", 5, "a\tb\nc"))))
        assertEquals(1, back.size); assertEquals("a b c", back[0].label)
    }
    @Test fun toggleAddsAndRemoves() {
        val one = L.toggle(emptyList(), r("k", 10)); assertTrue(L.has(one, "k"))
        assertFalse(L.has(L.toggle(one, r("k", 10)), "k"))
    }
    @Test fun toggleKeepsTheOtherReminders() = assertEquals(listOf("b"), L.toggle(listOf(r("a", 1), r("b", 2)), r("a", 1)).map { it.key })
    @Test fun toggleCapsTheListAndDropsTheEarliest() {
        var l = emptyList<SportReminderLogic.Reminder>()
        for (i in 1..(L.MAX + 5)) l = L.toggle(l, r("k$i", i.toLong()))
        assertEquals(L.MAX, l.size); assertFalse(L.has(l, "k1")); assertTrue(L.has(l, "k${L.MAX + 5}"))
    }
    @Test fun aNewReminderThatStartsFirstIsKeptInAFullList() {
        val full = (1..L.MAX).map { r("k$it", 100L + it) }
        val l = L.toggle(full, r("new", 1))
        assertEquals(L.MAX, l.size); assertTrue(L.has(l, "new")); assertFalse(L.has(l, "k1")); assertTrue(L.has(l, "k2"))
        assertEquals(l.map { it.start }.sorted(), l.map { it.start })
    }
    @Test fun dueFiresTenMinutesBeforeTheStart() {
        val now = 10_000L
        assertTrue(L.due(listOf(r("a", now + 600)), now).isNotEmpty())
        assertTrue(L.due(listOf(r("a", now + 601)), now).isEmpty())
    }
    @Test fun dueStillFiresShortlyAfterTheStart() = assertEquals(1, L.due(listOf(r("a", 10_000 - 120)), 10_000).size)
    @Test fun staleReminderNeverFires() {
        val old = r("a", 10_000 - L.STALE_SEC - 1)
        assertTrue(L.due(listOf(old), 10_000).isEmpty()); assertEquals(1, L.stale(listOf(old), 10_000).size)
    }
    @Test fun dueAreOrderedByStart() = assertEquals(listOf("b", "a"), L.due(listOf(r("a", 10_300), r("b", 10_100)), 10_000).map { it.key })
    @Test fun aFutureReminderIsNeitherDueNorStale() {
        val f = listOf(r("a", 50_000)); assertTrue(L.due(f, 10_000).isEmpty()); assertTrue(L.stale(f, 10_000).isEmpty())
    }
    @Test fun broadcastKeyHasChannelAndStart() = assertEquals("ch|42|1700", L.broadcastKey("42", 1700))
}
