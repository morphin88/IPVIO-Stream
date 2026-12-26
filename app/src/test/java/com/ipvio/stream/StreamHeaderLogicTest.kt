package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379a: header tags of a playlist, the pipe suffix, validation and limits. */
class StreamHeaderLogicTest {
    private val ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0 Safari/537.36"

    private fun take(vararg lines: String): String? {
        val c = StreamHeaderLogic.Collector()
        for (l in lines) if (l.startsWith("#EXTINF")) c.info(l) else c.tag(l)
        return c.take()
    }

    private fun headers(suffix: String?) = StreamHeaderLogic.split("http://h/x.m3u8" + (suffix ?: "")).second

    @Test fun extvlcoptUserAgentAndReferrer() {
        val s = take("#EXTVLCOPT:http-user-agent=$ua", "#EXTVLCOPT:http-referrer=https://site.example/")
        assertEquals(mapOf("User-Agent" to ua, "Referer" to "https://site.example/"), headers(s))
    }

    @Test fun extvlcoptRefererSpellingAndOrigin() {
        val s = take("#EXTVLCOPT:http-referer=https://a.example/", "#EXTVLCOPT:http-origin=https://a.example")
        assertEquals(mapOf("Referer" to "https://a.example/", "Origin" to "https://a.example"), headers(s))
    }

    @Test fun extvlcoptNameIsCaseInsensitive() {
        val s = take("#extvlcopt:HTTP-User-Agent=abc")
        assertEquals(mapOf("User-Agent" to "abc"), headers(s))
    }

    @Test fun kodiPropStreamHeaders() {
        val s = take("#KODIPROP:inputstream.adaptive.stream_headers=User-Agent=Foo%2F1.0&Referer=https%3A%2F%2Fx.example%2F")
        assertEquals(mapOf("User-Agent" to "Foo/1.0", "Referer" to "https://x.example/"), headers(s))
    }

    @Test fun kodiPropCommonHeaders() {
        val s = take("#KODIPROP:inputstream.adaptive.common_headers=Cookie=a%3Db")
        assertEquals(mapOf("Cookie" to "a=b"), headers(s))
    }

    @Test fun kodiPropOtherKeysIgnored() {
        assertNull(take("#KODIPROP:inputstream.adaptive.license_type=clearkey"))
    }

    @Test fun exthttpJson() {
        val s = take("#EXTHTTP:{\"User-Agent\":\"Bar/2\",\"Referer\":\"https://r.example/\",\"x-other\":\"1\"}")
        assertEquals(mapOf("User-Agent" to "Bar/2", "Referer" to "https://r.example/"), headers(s))
    }

    @Test fun exthttpJsonEscapesAndBrokenInput() {
        assertEquals(mapOf("a" to "q\"uo\\te/\u00e9"), StreamHeaderLogic.parseJsonObject("{\"a\":\"q\\\"uo\\\\te\\/\\u00e9\"}"))
        assertTrue(StreamHeaderLogic.parseJsonObject("{\"a\":{\"b\":\"c\"}}").isEmpty())
        assertTrue(StreamHeaderLogic.parseJsonObject("{\"a\":\"b\"").isEmpty())
        assertTrue(StreamHeaderLogic.parseJsonObject("not json").isEmpty())
        assertEquals(mapOf("a" to "b"), StreamHeaderLogic.parseJsonObject("{\"n\":5,\"t\":true,\"z\":null,\"a\":\"b\"}"))
    }

    @Test fun extinfAttributes() {
        val s = take("#EXTINF:-1 tvg-id=\"a\" http-user-agent=\"AgentX\" http-referrer=\"https://ref.example/\",Name")
        assertEquals(mapOf("User-Agent" to "AgentX", "Referer" to "https://ref.example/"), headers(s))
    }

    @Test fun tagWinsOverExtinfAttribute() {
        val s = take("#EXTINF:-1 http-user-agent=\"FromInfo\",Name", "#EXTVLCOPT:http-user-agent=FromTag")
        assertEquals(mapOf("User-Agent" to "FromTag"), headers(s))
    }

    @Test fun takeResetsForNextEntry() {
        val c = StreamHeaderLogic.Collector()
        c.tag("#EXTVLCOPT:http-user-agent=One")
        assertTrue(c.take() != null)
        assertNull(c.take())
    }

    @Test fun extinfOfNextEntryReplacesOldAttributes() {
        val c = StreamHeaderLogic.Collector()
        c.info("#EXTINF:-1 http-user-agent=\"A\",One")
        c.info("#EXTINF:-1,Two")
        assertNull(c.take())
    }

    @Test fun noTagGivesNull() {
        assertNull(take("#EXTINF:-1 tvg-id=\"a\",Name", "#EXTGRP:News", "# a comment"))
    }

    @Test fun pipeBuildEncodesValues() {
        val s = StreamHeaderLogic.suffixOf(mapOf("Referer" to "https://x.example/a b?c=d&e", "User-Agent" to "A+B"))
        assertEquals("|User-Agent=A%2BB&Referer=https%3A%2F%2Fx.example%2Fa%20b%3Fc%3Dd%26e", s)
        assertEquals(mapOf("User-Agent" to "A+B", "Referer" to "https://x.example/a b?c=d&e"), StreamHeaderLogic.split("http://h/p$s").second)
    }

    @Test fun pipeRoundTripNonAscii() {
        val v = "Caf\u00e9 \u4e2d"
        val u = StreamHeaderLogic.withHeaders("http://h/p", mapOf("User-Agent" to v))
        assertEquals(v, StreamHeaderLogic.headersOf(u)["User-Agent"])
        assertEquals("http://h/p", StreamHeaderLogic.clean(u))
    }

    @Test fun splitOfAddressWithoutSuffixIsUnchanged() {
        val u = "http://h/live/1.ts?token=a"
        assertSame(u, StreamHeaderLogic.clean(u))
        val (c, h) = StreamHeaderLogic.split(u)
        assertSame(u, c)
        assertTrue(h.isEmpty())
    }

    @Test fun pipeInsideAddressThatIsNotAHeaderStaysAsItIs() {
        val u = "http://h/a|b/1.ts"
        assertEquals(u, StreamHeaderLogic.clean(u))
        assertTrue(StreamHeaderLogic.headersOf(u).isEmpty())
    }

    @Test fun pipeInQueryWithUnknownNameStaysAsItIs() {
        val u = "http://h/x.ts?a=1|b=2"
        assertEquals(u, StreamHeaderLogic.clean(u))
    }

    @Test fun handWrittenPipeSuffixIsParsedWithUnencodedValue() {
        val (c, h) = StreamHeaderLogic.split("http://h/x.m3u8|User-Agent=Mozilla/5.0 (X11; Linux)&Referer=https://r.example/")
        assertEquals("http://h/x.m3u8", c)
        assertEquals("Mozilla/5.0 (X11; Linux)", h["User-Agent"])
        assertEquals("https://r.example/", h["Referer"])
    }

    @Test fun suffixWithOnlyUnknownHeadersIsStrippedAndNothingSent() {
        val (c, h) = StreamHeaderLogic.split("http://h/x.ts|Accept=*/*&X-Foo=1")
        assertEquals("http://h/x.ts", c)
        assertTrue(h.isEmpty())
    }

    @Test fun onlyFourKnownNamesAreAccepted() {
        val h = StreamHeaderLogic.sanitize(mapOf("Authorization" to "x", "Host" to "y", "user-agent" to "u", "REFERER" to "r", "Origin" to "o", "Cookie" to "c"))
        assertEquals(listOf("User-Agent", "Referer", "Origin", "Cookie"), h.keys.toList())
    }

    @Test fun controlCharactersAreDropped() {
        val h = StreamHeaderLogic.sanitize(mapOf("User-Agent" to "a\r\nX-Evil: 1", "Referer" to "ok", "Origin" to "a\u0000b", "Cookie" to "x\u007fy"))
        assertEquals(mapOf("Referer" to "ok"), h)
        // an encoded line break in a suffix is decoded and then dropped as well
        assertTrue(StreamHeaderLogic.headersOf("http://h/x|User-Agent=a%0D%0Ab").isEmpty())
    }

    @Test fun valueLimit512() {
        assertEquals(512, StreamHeaderLogic.sanitize(mapOf("User-Agent" to "a".repeat(512)))["User-Agent"]?.length)
        assertTrue(StreamHeaderLogic.sanitize(mapOf("User-Agent" to "a".repeat(513))).isEmpty())
    }

    @Test fun emptyValueIsDropped() {
        assertTrue(StreamHeaderLogic.sanitize(mapOf("User-Agent" to "  ")).isEmpty())
    }

    @Test fun badPercentSequenceIsKept() {
        assertEquals("100%zz", StreamHeaderLogic.decode("100%zz"))
        assertEquals("a%", StreamHeaderLogic.decode("a%"))
    }

    @Test fun mergeAddsSuffixAndAddressSuffixWins() {
        val s = "|User-Agent=Tag&Referer=https%3A%2F%2Ftag.example%2F"
        assertEquals("http://h/x.m3u8$s", StreamHeaderLogic.merge("http://h/x.m3u8", s))
        val m = StreamHeaderLogic.merge("http://h/x.m3u8|User-Agent=Own", s)
        assertEquals("http://h/x.m3u8", StreamHeaderLogic.clean(m))
        assertEquals(mapOf("User-Agent" to "Own", "Referer" to "https://tag.example/"), StreamHeaderLogic.headersOf(m))
        assertEquals("http://h/x", StreamHeaderLogic.merge("http://h/x", null))
    }

    @Test fun idRuleBuildFromRawAddressStaysTheSame() {
        // The parser builds the id from the address as written; the suffix is added afterwards, so the id does not change.
        val raw = "http://h/x.m3u8"
        val idPlain = raw.hashCode().toString()
        val played = StreamHeaderLogic.merge(raw, take("#EXTVLCOPT:http-user-agent=$ua"))
        assertTrue(played != raw)
        assertEquals(idPlain, raw.hashCode().toString())
        assertEquals(raw, StreamHeaderLogic.clean(played))
    }

    @Test fun carryKeepsHeadersForArchiveAddress() {
        val played = StreamHeaderLogic.withHeaders("http://h/live/1.m3u8", mapOf("Referer" to "https://r/"))
        assertEquals("http://h/arch/1.m3u8|Referer=https%3A%2F%2Fr%2F", StreamHeaderLogic.carry(played, "http://h/arch/1.m3u8"))
        assertEquals("http://h/arch/1.m3u8", StreamHeaderLogic.carry("http://h/live/1.m3u8", "http://h/arch/1.m3u8"))
    }

    @Test fun namesForReportHaveNoValues() {
        assertEquals("User-Agent, Referer", StreamHeaderLogic.namesOf(mapOf("User-Agent" to "secret", "Referer" to "secret2")))
    }

    @Test
    fun cookieOnlyToStreamHost() {
        val h = mapOf("Referer" to "https://a.example/", "Cookie" to "s=1")
        assertEquals(h, StreamHeaderLogic.forRequest(h, "cdn.example", "cdn.example"))
        assertEquals(mapOf("Referer" to "https://a.example/"), StreamHeaderLogic.forRequest(h, "cdn.example", "subs.example"))
        assertEquals(mapOf("Referer" to "https://a.example/"), StreamHeaderLogic.forRequest(h, null, null))
        val noCookie = mapOf("User-Agent" to "X")
        assertEquals(noCookie, StreamHeaderLogic.forRequest(noCookie, "a", "b"))
    }
}
