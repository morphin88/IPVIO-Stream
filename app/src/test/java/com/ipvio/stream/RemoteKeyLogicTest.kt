package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-160b: keys of the phone remote (whitelist, repeat count, rate limit). */
class RemoteKeyLogicTest {
    @Test fun only_known_key_names_are_accepted() {
        assertEquals(RemoteKeyLogic.Key.UP, RemoteKeyLogic.parse("up"))
        assertEquals(RemoteKeyLogic.Key.PLAY_PAUSE, RemoteKeyLogic.parse("playpause"))
        assertEquals(RemoteKeyLogic.Key.BLUE, RemoteKeyLogic.parse("blue"))
        for (bad in listOf(null, "", "UP", "home", "power", "up ", "../up", "19")) assertNull("$bad", RemoteKeyLogic.parse(bad))
    }

    @Test fun every_wire_name_is_unique_and_round_trips() {
        val names = RemoteKeyLogic.Key.entries.map { it.wire }
        assertEquals(names.size, names.toSet().size)
        for (k in RemoteKeyLogic.Key.entries) assertEquals(k, RemoteKeyLogic.parse(k.wire))
    }

    @Test fun navigation_keys_are_injected_and_the_others_are_actions() {
        for (k in listOf("up", "down", "left", "right", "ok", "back", "playpause", "chup", "chdown")) assertTrue(k, RemoteKeyLogic.parse(k)!!.injected)
        for (k in listOf("mute", "red", "green", "yellow", "blue", "live", "guide", "movies", "series")) assertFalse(k, RemoteKeyLogic.parse(k)!!.injected)
        assertEquals(listOf(0, 1, 2, 3), listOf("red", "green", "yellow", "blue").map { RemoteKeyLogic.parse(it)!!.colour })
        assertEquals(-1, RemoteKeyLogic.Key.UP.colour)
    }

    @Test fun area_keys_map_to_actions() {
        assertEquals(ColourKeyLogic.Action.LIVE, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.LIVE))
        assertEquals(ColourKeyLogic.Action.GUIDE, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.GUIDE))
        assertEquals(ColourKeyLogic.Action.MOVIES, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.MOVIES))
        assertEquals(ColourKeyLogic.Action.SERIES, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.SERIES))
        assertEquals(ColourKeyLogic.Action.MUTE, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.MUTE))
        assertEquals(ColourKeyLogic.Action.SPORTS, RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.SPORT))
        assertNull(RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.UP))
        assertNull(RemoteKeyLogic.areaAction(RemoteKeyLogic.Key.RED))
    }

    @Test fun repeat_count_is_clamped() {
        assertEquals(0, RemoteKeyLogic.repeat(null))
        assertEquals(0, RemoteKeyLogic.repeat("x"))
        assertEquals(0, RemoteKeyLogic.repeat("-3"))
        assertEquals(7, RemoteKeyLogic.repeat("7"))
        assertEquals(RemoteKeyLogic.MAX_REPEAT, RemoteKeyLogic.repeat("100000"))
    }

    @Test fun limiter_allows_a_burst_then_refills_over_time() {
        var now = 1_000L
        val l = RemoteKeyLogic.Limiter(perSecond = 10.0, burst = 5.0) { now }
        repeat(5) { assertTrue(l.allow()) }
        assertFalse(l.allow())
        now += 100   // one token back after 100 ms at 10 per second
        assertTrue(l.allow())
        assertFalse(l.allow())
        now += 10_000   // never more than the burst
        repeat(5) { assertTrue(l.allow()) }
        assertFalse(l.allow())
    }

    @Test fun limiter_lets_a_held_arrow_through() {
        // The phone repeats a held arrow every 160 ms (about 6 per second); the default limit must never drop those
        var now = 0L
        val l = RemoteKeyLogic.Limiter { now }
        repeat(200) { assertTrue("press $it", l.allow()); now += 160 }
    }
}
