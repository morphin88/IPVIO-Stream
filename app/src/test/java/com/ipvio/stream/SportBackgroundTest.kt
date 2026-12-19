package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-278: the sports filter of a 60,000-channel list runs once per list and is shared (SigOnce is SportWatch's store). */
class SportBackgroundTest {
    private val live = BigLiveList.make()

    @Test fun sportsFilter_sameChannelsAsTheLiveTvSportRow() {
        val sport = live.filter { SportLogic.isSportChannel(it) }
        assertTrue(sport.isNotEmpty())
        assertEquals(sport, LiveGenre.split(live).getValue("GEN:sport"))
    }

    @Test fun sportChannels_groupCache_sameResultAsTheOldFilter() {
        // T-336: the group regex runs once per group; same channels, same order (also a VOD item in a sports group stays out)
        val mixed = live + Item("v1", Kind.MOVIE, "Football Movie", null, "http://example.invalid/v1.mp4", null, "DE| SPORT")
        assertEquals(mixed.filter { SportLogic.isSportChannel(it) }, SportLogic.sportChannels(mixed))
    }

    @Test fun filteredOncePerList_thenReused() {
        val store = SigOnce<List<Item>>()
        val sig = SigOnce.sigOf(System.identityHashCode(live), live.size)
        var passes = 0
        fun get(): List<Item> = store.peek(sig) ?: run {
            assertTrue(store.claim(sig))
            passes++
            live.filter { SportLogic.isSportChannel(it) }.also { store.publish(sig, it) }
        }
        val a = get()
        val b = get()
        assertSame(a, b)
        assertEquals(1, passes)
        assertFalse(store.claim(sig))
    }

    @Test fun peek_neverPairsANewResultWithAnOldSignature() {
        val store = SigOnce<List<String>>()
        store.publish(1, listOf("old"))
        store.publish(2, listOf("new"))
        assertNull(store.peek(1))
        assertEquals(listOf("new"), store.peek(2))
        // readers on other threads see either nothing or the value of their own signature
        val t = Thread { repeat(100_000) { store.publish(if (it % 2 == 0) 3 else 4, listOf(if (it % 2 == 0) "three" else "four")) } }
        t.start()
        repeat(100_000) {
            store.peek(3)?.let { v -> assertEquals(listOf("three"), v) }
            store.peek(4)?.let { v -> assertEquals(listOf("four"), v) }
        }
        t.join()
    }
}
