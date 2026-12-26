package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveLogicTest {
    private fun show(title: String, start: Long, minutes: Int) = EpgEntry(title, "", start, start + minutes * 60L)

    @Test fun groups_shows_by_day_newest_day_first_and_shows_oldest_first() {
        val d0 = 20_000L * 86400          // some day at 00:00 UTC
        val list = listOf(show("b", d0 + 21 * 3600, 30), show("a", d0 + 20 * 3600, 30), show("c", d0 - 3600, 60))
        val days = ArchiveLogic.days(list) { 0 }
        assertEquals(listOf(20_000L, 19_999L), days.map { it.index })
        assertEquals(listOf("a", "b"), days[0].shows.map { it.title })
        assertEquals(listOf("c"), days[1].shows.map { it.title })
    }

    @Test fun time_zone_offset_moves_a_late_show_to_the_next_day() {
        val d0 = 20_000L * 86400
        val s = show("late", d0 + 23 * 3600, 30)
        assertEquals(20_000L, ArchiveLogic.days(listOf(s)) { 0 }[0].index)
        assertEquals(20_001L, ArchiveLogic.days(listOf(s)) { 2 * 3600 }[0].index)
        assertEquals(19_999L, ArchiveLogic.dayIndex(d0 - 1, 0))
    }

    @Test fun shows_without_a_duration_are_dropped() {
        assertEquals(emptyList<ArchiveLogic.Day>(), ArchiveLogic.days(listOf(EpgEntry("x", "", 100, 100))) { 0 })
    }

    @Test fun day_names_and_minutes() {
        assertEquals(0, ArchiveLogic.nameKind(5, 5))
        assertEquals(1, ArchiveLogic.nameKind(4, 5))
        assertEquals(2, ArchiveLogic.nameKind(3, 5))
        assertEquals(90, ArchiveLogic.minutes(show("x", 0, 90)))
        assertEquals(0, ArchiveLogic.minutes(EpgEntry("x", "", 100, 50)))
    }

    @Test fun start_day_is_the_remembered_one_or_the_newest() {
        val days = ArchiveLogic.days(listOf(show("a", 20_000L * 86400, 30), show("b", 19_999L * 86400, 30))) { 0 }
        assertEquals(1, ArchiveLogic.startDay(days, 19_999L))
        assertEquals(0, ArchiveLogic.startDay(days, 5L))
        assertEquals(0, ArchiveLogic.startDay(days, null))
    }

    // T-565: equal keys crash a lazy list ("Key ... was already used")
    private fun assertUnique(keys: List<String>) = assertEquals(keys.size, keys.toSet().size)

    @Test fun shows_with_the_same_start_keep_their_rows_and_get_different_keys() {
        val t = 20_000L * 86400
        val twice = show("b", t + 3600, 30)
        // the same show twice, the same start with another title and length (two guide files), and a normal one
        val list = CatchupLogic.archived(CatchupInfo(CatchupLogic.XC, 7), listOf(show("a", t, 60), twice, twice, show("b2", t + 3600, 45), show("c", t + 7200, 30)), t + 86400)
        val day = ArchiveLogic.days(list) { 0 }.single()
        assertEquals(listOf("a", "b", "b", "b2", "c"), day.shows.map { it.title })
        assertEquals(day.shows.size, day.keys.size)
        assertUnique(day.keys)
    }

    @Test fun a_channel_listed_twice_gets_two_keys_and_only_one_row_is_the_chosen_one() {
        val ids = listOf("x", "y", "x", "z", "x")
        val keys = ArchiveLogic.channelKeys(ids)
        assertEquals(ids.size, keys.size)
        assertUnique(keys)
        for (i in ids.indices) assertEquals(i, ArchiveLogic.startChannel(keys, keys[i]))
    }

    @Test fun channels_without_doubles_keep_the_id_as_key() {
        val ids = listOf("x", "y", "z")
        assertEquals(ids, ArchiveLogic.channelKeys(ids))
        assertEquals(1, ArchiveLogic.startChannel(ids, "y"))
        assertEquals(0, ArchiveLogic.startChannel(ids, "gone"))
        assertEquals(0, ArchiveLogic.startChannel(ids, null))
    }

    @Test fun days_before_a_clock_change_use_their_own_offset() {
        val vienna = java.util.TimeZone.getTimeZone("Europe/Vienna")
        fun at(day: Int, h: Int, m: Int) = java.util.GregorianCalendar(vienna).run { clear(); set(2026, java.util.Calendar.OCTOBER, day, h, m); timeInMillis / 1000 }
        // Summer time ends on 25 October 2026: 24 October 00:30 is still the 24th, not the 23rd
        val days = ArchiveLogic.days(listOf(show("before", at(24, 0, 30), 30), show("noon", at(24, 12, 0), 30), show("after", at(26, 0, 30), 30))) { vienna.getOffset(it * 1000) / 1000 }
        assertEquals(listOf(listOf("after"), listOf("before", "noon")), days.map { d -> d.shows.map { it.title } })
        assertEquals(2L, days[0].index - days[1].index)
    }
}
