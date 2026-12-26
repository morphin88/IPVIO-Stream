package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ArchiveDaysLogicTest {
    private fun label(zone: TimeZone): (Long) -> String {
        val f = SimpleDateFormat("EE dd.MM.", Locale.ENGLISH).apply { timeZone = zone }
        return { f.format(Date(it * 1000)) }
    }

    /** What the panel did before T-577. */
    private fun before(shows: List<EpgEntry>, label: (Long) -> String): Map<String, List<EpgEntry>> =
        shows.map { label(it.start) }.distinct().associateWith { d -> shows.filter { label(it.start) == d }.sortedBy { it.start } }

    /** Shows of 20 minutes over [days] days up to [end], newest first as the archive gives them. */
    private fun shows(end: Long, days: Int) = (1..days * 72).map { EpgEntry("Show $it", "", end - it * 1200L, end - it * 1200L + 1200L) }

    @Test fun `same days, order and shows as before, also when the clocks change`() {
        // End of 1 April, 1 November and 15 March 2026 (UTC): the days before hold a change of the clocks in most of these zones
        for (id in listOf("UTC", "Europe/Berlin", "America/New_York", "America/Havana", "Asia/Beirut", "Africa/Cairo", "Asia/Kathmandu", "Australia/Lord_Howe", "Pacific/Apia")) {
            val zone = TimeZone.getTimeZone(id)
            for (end in listOf(1_775_088_000L, 1_793_577_600L, 1_773_619_200L, 1_777_600_000L)) {
                val list = shows(end, 14)
                val want = before(list, label(zone))
                val got = ArchiveDaysLogic.group(list, zone, label(zone))
                assertEquals("$id $end", want.keys.toList(), got.keys.toList())
                assertEquals("$id $end", want, got)
            }
        }
    }

    @Test fun `a list in no order gives the same as before`() {
        val zone = TimeZone.getTimeZone("Europe/Berlin")
        val list = shows(1_775_088_000L, 10).shuffled(java.util.Random(7))
        val got = ArchiveDaysLogic.group(list, zone, label(zone))
        assertEquals(before(list, label(zone)), got)
        assertEquals(before(list, label(zone)).keys.toList(), got.keys.toList())
    }

    @Test fun `the day text is made once per day`() {
        val zone = TimeZone.getTimeZone("Europe/Berlin")
        var n = 0
        val l = label(zone)
        val got = ArchiveDaysLogic.group(shows(1_777_600_000L, 14), zone) { n++; l(it) }
        assertEquals(got.size, n)
    }

    @Test fun `no shows, no days`() = assertTrue(ArchiveDaysLogic.group(emptyList(), TimeZone.getTimeZone("UTC")) { "x" }.isEmpty())
}
