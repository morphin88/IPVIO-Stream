package com.ipvio.desktop

import org.junit.Assert.assertEquals
import org.junit.Test

class SrtCuesTest {
    private val srt = "\uFEFF1\r\n00:00:27,778 --> 00:00:30,573\r\nКЛЕЙФЕЙС\r\n\r\n" +
        "2\r\n00:00:40,875 --> 00:00:43,210\r\n<i>Обичам те, Бет.</i>\r\n\r\n" +
        "3\r\n00:00:44,503 --> 00:00:46,172\r\n{\\an8}\"Топлите му очи сияят.\"\r\nвтори ред\r\n"

    @Test fun readsTimesTextAndStripsTags() {
        val c = SrtCues.parse(srt)
        assertEquals(3, c.size)
        assertEquals(27_778L, c[0].startMs)
        assertEquals(43_210L, c[1].endMs)
        assertEquals("Обичам те, Бет.", c[1].text)
        assertEquals("\"Топлите му очи сияят.\"\nвтори ред", c[2].text)
    }

    @Test fun findsTheLineForAMoment() {
        val c = SrtCues.parse(srt)
        assertEquals("", SrtCues.at(c, 10_000))
        assertEquals("КЛЕЙФЕЙС", SrtCues.at(c, 28_000))
        assertEquals("", SrtCues.at(c, 35_000))
        assertEquals("Обичам те, Бет.", SrtCues.at(c, 42_000))
        assertEquals("", SrtCues.at(c, 44_000))
        assertEquals("\"Топлите му очи сияят.\"\nвтори ред", SrtCues.at(c, 45_000))
        assertEquals("", SrtCues.at(c, 60_000))
    }

    @Test fun readsWebVttTimes() {
        val c = SrtCues.parse("WEBVTT\n\n00:00:01.500 --> 00:00:02.000\nHi\n")
        assertEquals(1, c.size)
        assertEquals(1500L, c[0].startMs)
    }
}
