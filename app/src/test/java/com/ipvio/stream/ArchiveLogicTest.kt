package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveLogicTest {
    private fun show(title: String, start: Long, minutes: Int) = EpgEntry(title, "", start, start + minutes * 60L)

    @Test fun groups_shows_by_day_newest_day_first_and_shows_oldest_first() {
        val d0 = 20_000L * 86400          // some day at 00:00 UTC
        val list = listOf(show("b", d0 + 21 * 3600, 30), show("a", d0 + 20 * 3600, 30), show("c", d0 - 3600, 60))
        val days = ArchiveLogic.days(list, 0)
        assertEquals(listOf(20_000L, 19_999L), days.map { it.index })
        assertEquals(listOf("a", "b"), days[0].shows.map { it.title })
        assertEquals(listOf("c"), days[1].shows.map { it.title })
    }

    @Test fun time_zone_offset_moves_a_late_show_to_the_next_day() {
        val d0 = 20_000L * 86400
        val s = show("late", d0 + 23 * 3600, 30)
        assertEquals(20_000L, ArchiveLogic.days(listOf(s), 0)[0].index)
        assertEquals(20_001L, ArchiveLogic.days(listOf(s), 2 * 3600)[0].index)
        assertEquals(19_999L, ArchiveLogic.dayIndex(d0 - 1, 0))
    }

    @Test fun shows_without_a_duration_are_dropped() {
        assertEquals(emptyList<ArchiveLogic.Day>(), ArchiveLogic.days(listOf(EpgEntry("x", "", 100, 100)), 0))
    }

    @Test fun day_names_and_minutes() {
        assertEquals(0, ArchiveLogic.nameKind(5, 5))
        assertEquals(1, ArchiveLogic.nameKind(4, 5))
        assertEquals(2, ArchiveLogic.nameKind(3, 5))
        assertEquals(90, ArchiveLogic.minutes(show("x", 0, 90)))
        assertEquals(0, ArchiveLogic.minutes(EpgEntry("x", "", 100, 50)))
    }

    @Test fun start_day_is_the_remembered_one_or_the_newest() {
        val days = ArchiveLogic.days(listOf(show("a", 20_000L * 86400, 30), show("b", 19_999L * 86400, 30)), 0)
        assertEquals(1, ArchiveLogic.startDay(days, 19_999L))
        assertEquals(0, ArchiveLogic.startDay(days, 5L))
        assertEquals(0, ArchiveLogic.startDay(days, null))
    }
}
