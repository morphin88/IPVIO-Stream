package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private typealias A = ColourKeyLogic.Action
private typealias B = ColourKeyLogic.Binding

/** T-160c: colour keys as shortcuts (bindings, stored string, empty defaults, press versus hold). */
class ColourKeyLogicTest {
    @Test fun all_keys_start_empty() {
        assertEquals(ColourKeyLogic.SLOTS, ColourKeyLogic.DEFAULTS.size)
        assertTrue(ColourKeyLogic.DEFAULTS.all { it.empty })
        assertEquals(ColourKeyLogic.DEFAULTS, ColourKeyLogic.parse(null))
        assertEquals(ColourKeyLogic.DEFAULTS, ColourKeyLogic.parse(""))
    }

    @Test fun simple_actions_parse_only_without_argument() {
        assertEquals(B(A.LAST_CHANNEL), ColourKeyLogic.parseSlot("last"))
        assertEquals(B(A.FAVORITES), ColourKeyLogic.parseSlot(" favs "))
        assertNull(ColourKeyLogic.parseSlot("last:x"))
        assertNull(ColourKeyLogic.parseSlot("search"))   // removed by the maintainer: the phone has its own search
        assertNull(ColourKeyLogic.parseSlot("nope"))
        assertNull(ColourKeyLogic.parseSlot(null))
    }

    @Test fun channel_and_category_bindings_carry_their_argument() {
        assertEquals(B(A.CHANNEL, "abc:1"), ColourKeyLogic.parseSlot("ch:abc:1"))   // only the first ":" separates
        assertEquals(B(A.CATEGORIES, "s"), ColourKeyLogic.parseSlot("cats:s"))
        assertNull(ColourKeyLogic.parseSlot("cats:x"))
        assertEquals(B(A.CATEGORY, "m|Action | Drama"), ColourKeyLogic.parseSlot("cat:m|Action | Drama"))
        assertEquals("l" to "Sport HD", ColourKeyLogic.category(B(A.CATEGORY, "l|Sport HD")))
        assertNull(ColourKeyLogic.parseSlot("cat:x|Drama"))
        assertNull(ColourKeyLogic.parseSlot("cat:m|"))
        assertNull(ColourKeyLogic.parseSlot("ch:"))
        assertNull(ColourKeyLogic.parseSlot("ch:a\nb"))
        assertNull(ColourKeyLogic.parseSlot("ch:" + "x".repeat(ColourKeyLogic.MAX_ARG + 1)))
        assertNull(ColourKeyLogic.category(B(A.CHANNEL, "x")))
    }

    @Test fun damaged_slots_are_empty_one_by_one() {
        val l = ColourKeyLogic.parse("surprise\n???\n\nmute\nch:")
        assertEquals(B(A.SURPRISE), l[0])
        assertTrue(l[1].empty)
        assertTrue(l[2].empty)
        assertEquals(B(A.MUTE), l[3])
        for (i in 4 until ColourKeyLogic.SLOTS) assertTrue("$i", l[i].empty)
        assertEquals(ColourKeyLogic.SLOTS, ColourKeyLogic.parse("none\n".repeat(12)).size)
    }

    @Test fun write_and_parse_round_trip() {
        var l = ColourKeyLogic.DEFAULTS
        l = ColourKeyLogic.with(l, 0, B(A.LAST_CHANNEL))
        l = ColourKeyLogic.with(l, 1, B(A.CHANNEL, "id-7"))
        l = ColourKeyLogic.with(l, 4, B(A.CATEGORY, "s|Kids, family"))
        l = ColourKeyLogic.with(l, 7, B(A.CATEGORIES, "m"))
        val s = ColourKeyLogic.write(l)
        assertEquals("last\nch:id-7\nnone\nnone\ncat:s|Kids, family\nnone\nnone\ncats:m", s)
        assertEquals(l, ColourKeyLogic.parse(s))
        // Slots out of range leave the list unchanged
        assertEquals(l, ColourKeyLogic.with(l, 99, B(A.MUTE)))
    }

    @Test fun action_ids_are_unique_and_the_choice_lists_cover_every_action() {
        assertEquals(A.entries.size, A.entries.map { it.id }.toSet().size)
        for (a in A.entries) assertEquals(a, A.of(a.id))
        assertNull(A.of("nope"))
        assertTrue(ColourKeyLogic.SIMPLE.none { it.needsArg })
        assertEquals(A.entries.filter { !it.needsArg }.toSet(), ColourKeyLogic.SIMPLE.toSet())
        assertEquals(A.NONE, ColourKeyLogic.SIMPLE.first())
        assertFalse(B(A.CHANNEL, "x").empty)
    }

    @Test fun the_choice_list_of_the_phone_is_sorted_by_topic() {
        val groups = ColourKeyLogic.GROUPS
        assertEquals(listOf("Player", "Live TV", "Filme und Serien", "Allgemein"), groups.map { it.de })
        // Every binding stands in exactly one group: the plain actions, one channel, both category pages, one category
        val all = groups.flatMap { it.entries }
        assertEquals(all.size, all.toSet().size)
        assertEquals(A.entries.filter { !it.needsArg && it != A.NONE }.map { it.id }.toSet() + setOf("ch:", "cats:m", "cats:s", "cat:"), all.toSet())
        // Everything for the running player is in the group "Player", "Surprise me" with the movies
        assertTrue(groups[0].entries.containsAll(A.entries.filter { it.player }.map { it.id }))
        assertTrue("surprise" in groups[2].entries)
    }

    @Test fun technical_info_can_pop_up_or_stay() {
        // The stored id of the former action stays, so an assigned key keeps working
        assertEquals("pinfo", A.PLAYER_INFO.id)
        assertTrue(A.PLAYER_INFO.player && A.PLAYER_INFO_STAY.player)
        assertTrue(ColourKeyLogic.INFO_POPUP_MS in 5_000L..10_000L)
    }

    @Test fun area_actions_open_menu_areas() {
        assertEquals(MenuLogic.FAVS, ColourKeyLogic.tabOf(A.FAVORITES))
        assertEquals(3, ColourKeyLogic.tabOf(A.LIVE))
        assertEquals(1, ColourKeyLogic.tabOf(A.MOVIES))
        assertEquals(2, ColourKeyLogic.tabOf(A.SERIES))
        for (a in listOf(A.NONE, A.LAST_CHANNEL, A.CONTINUE, A.GUIDE, A.MUTE, A.PHONE, A.SURPRISE, A.CHANNEL, A.CATEGORY)) assertNull("$a", ColourKeyLogic.tabOf(a))
        assertEquals(listOf(3, 1, 2), listOf("l", "m", "s").map { ColourKeyLogic.tabOfKind(it) })
    }

    @Test fun short_press_fires_on_key_up() {
        val t = ColourKeyLogic.Tracker()
        assertNull(t.down(0, 0, 1_000))
        assertEquals(false, t.up(0, 1_150))
    }

    @Test fun remote_with_repeats_fires_hold_once_and_not_the_press() {
        val t = ColourKeyLogic.Tracker()
        assertNull(t.down(1, 0, 0))
        assertNull(t.down(1, 1, 300))
        assertEquals(true, t.down(1, 2, ColourKeyLogic.HOLD_MS))
        assertNull(t.down(1, 3, ColourKeyLogic.HOLD_MS + 50))
        assertNull(t.up(1, ColourKeyLogic.HOLD_MS + 400))
    }

    @Test fun remote_without_repeats_decides_hold_on_key_up() {
        val t = ColourKeyLogic.Tracker()
        assertNull(t.down(2, 0, 0))
        assertEquals(true, t.up(2, ColourKeyLogic.HOLD_MS + 10))
        assertNull(t.down(2, 0, 5_000))
        assertEquals(false, t.up(2, 5_100))
    }

    @Test fun key_up_without_a_tracked_down_counts_as_a_press() {
        assertEquals(false, ColourKeyLogic.Tracker().up(3, 10))
    }
}
