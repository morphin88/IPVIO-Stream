package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

/** T-700 (#613, B-1110): events and start times read from channel names. */
class EventNameLogicTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val berlin = TimeZone.getTimeZone("Europe/Berlin")
    private val newYork = TimeZone.getTimeZone("America/New_York")

    private fun sec(zone: TimeZone, y: Int, month: Int, d: Int, h: Int, min: Int): Long =
        GregorianCalendar(zone).apply { clear(); set(y, month - 1, d, h, min) }.timeInMillis / 1000

    private val now = sec(utc, 2026, 12, 18, 9, 0)
    private fun parse(name: String, zone: TimeZone = utc, at: Long = now) = EventNameLogic.parse(name, at, zone)

    @Test fun theExampleOfTheIssue() {
        val e = parse("NCAAB 001 | TEAM A @ TEAM B | 12.18 11:00 AM", newYork)!!
        assertEquals("NCAAB 001", e.shortName)
        assertEquals("TEAM A @ TEAM B", e.title)
        assertEquals(sec(newYork, 2026, 12, 18, 11, 0), e.start)
        assertEquals(e.start + EventNameLogic.DURATION_SEC, e.end)
    }

    @Test fun aZoneInTheNameWinsOverTheSetting() {
        assertEquals(sec(newYork, 2026, 12, 18, 20, 0), parse("PPV 1: Fighter A vs Fighter B 8PM ET", berlin)!!.start)
        assertEquals(sec(utc, 2026, 12, 19, 15, 0), parse("A vs B | 19/12 15:00 GMT", berlin)!!.start)
    }

    @Test fun europeanDates() {
        assertEquals(sec(berlin, 2026, 12, 19, 15, 30), parse("DE: Sky 3 | FC A vs FC B | 19.12. 15:30", berlin)!!.start)
        assertEquals("FC A vs FC B", parse("DE: Sky 3 | FC A vs FC B | 19.12. 15:30", berlin)!!.title)
        assertEquals(sec(berlin, 2027, 1, 5, 20, 45), parse("A v. B - 05/01 20h45", berlin)!!.start)
        assertEquals(sec(berlin, 2027, 3, 7, 18, 0), parse("A vs B 7. März 18:00", berlin, sec(berlin, 2027, 3, 1, 12, 0))!!.start)
        assertEquals(sec(utc, 2026, 12, 20, 14, 0), parse("Match A - B | Sun 20 Dec 14:00")!!.start)
        assertEquals(sec(utc, 2026, 12, 20, 14, 0), parse("A vs B Dec 20th 2:00 PM")!!.start)
    }

    @Test fun aTimeAloneNeedsAPairing() {
        assertEquals(sec(utc, 2026, 12, 18, 21, 0), parse("Court 1 | A vs B 21:00")!!.start)
        assertNull(parse("News 21:00"))
        assertNull(parse("Cinema 24/7 HD"))
        assertNull(parse("Sky Sport 1"))
        assertNull(parse("Canal 10:00 TV"))
    }

    @Test fun theYearIsTheNearestOne() {
        val e = parse("A vs B 01.01 18:00", utc, sec(utc, 2026, 12, 31, 12, 0))!!
        assertEquals(sec(utc, 2027, 1, 1, 18, 0), e.start)
    }

    @Test fun oldFarAndImpossibleEventsAreLeftOut() {
        assertNull(parse("A vs B 12.01 11:00 AM"))
        assertNull(parse("A vs B 15.03 20:00"))
        assertNull(parse("A vs B 31.02 20:00"))
        assertNull(parse("A vs B 18.12 25:00"))
        assertNull(parse("A vs B 18.12 13:00 PM"))
        assertNull(parse("18.12 20:00"))
    }

    @Test fun sortedBySoonestStartWithoutFinishedOnes() {
        val names = listOf("A vs B 18.12 20:00", "C vs D 18.12 04:00", "E vs F 18.12 12:00", "Plain channel")
        val out = EventNameLogic.byTime(names, now) { parse(it) }
        assertEquals(listOf("E vs F 18.12 12:00", "A vs B 18.12 20:00"), out)
    }

    @Test fun theZoneSetting() {
        assertEquals(berlin.id, EventNameLogic.zoneFor(0, berlin).id)
        assertEquals("America/New_York", EventNameLogic.zoneFor(1, berlin).id)
        assertEquals(berlin.id, EventNameLogic.zoneFor(99, berlin).id)
    }
}
