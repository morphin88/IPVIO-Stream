package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #309: stream requests on a Stalker portal's host carry the MAC cookie; other hosts never get it (pure, no Android). */
class StalkerStreamLogicTest {

    private val stalker = "stalker:http://portal.example.net/c/#mac=00:1A:79:00:00:01"
    private val xtream = "http://line.example.com:8080/get.php?username=a&password=b&type=m3u_plus"

    @Test
    fun streamOnPortalHost_getsMacCookie() {
        assertEquals(
            StalkerLogic.cookie("00:1A:79:00:00:01"),
            StalkerStreamLogic.cookieFor("http://portal.example.net/live/12.ts?token=x", listOf(xtream, stalker))
        )
    }

    @Test
    fun hostMatchIgnoresCase() {
        assertEquals(
            StalkerLogic.cookie("00:1A:79:00:00:01"),
            StalkerStreamLogic.cookieFor("http://PORTAL.example.net/play/x.m3u8", listOf(stalker))
        )
    }

    @Test
    fun otherHost_getsNoCookie() {
        assertNull(StalkerStreamLogic.cookieFor("http://cdn.example.org/live/1.ts", listOf(stalker)))
    }

    @Test
    fun noStalkerLogin_getsNoCookie() {
        assertNull(StalkerStreamLogic.cookieFor("http://line.example.com:8080/live/a/b/1.ts", listOf(xtream)))
    }

    @Test
    fun unparseableAddress_getsNoCookie() {
        assertNull(StalkerStreamLogic.cookieFor("not a url", listOf(stalker)))
    }

    // ---- T-546 (S4-14): two logins on one portal

    private val second = "stalker:http://portal.example.net/c/#mac=00:1A:79:00:00:02"
    private fun channelOf(login: String) = StalkerLogic.itemUrl(StalkerLogic.parse(login)!!.key, "live", "ffrt http://localhost/ch/7")

    @Test
    fun twoLoginsOnOnePortal_theOneOfTheChannelCounts() {
        val shown = listOf(stalker, xtream, second)
        val a = "http://portal.example.net/play/live.php?stream=7&play_token=a"
        val b = "http://portal.example.net/play/live.php?stream=7&play_token=b"
        StalkerStreamLogic.remember(a, channelOf(stalker))
        StalkerStreamLogic.remember(b, channelOf(second))
        assertEquals(StalkerLogic.cookie("00:1A:79:00:00:01"), StalkerStreamLogic.cookieFor(a, shown))
        assertEquals(StalkerLogic.cookie("00:1A:79:00:00:02"), StalkerStreamLogic.cookieFor(b, shown))
        // A part of the stream (HLS): the player knows the channel it opened
        val part = "http://portal.example.net/hls/7/1.ts"
        assertEquals(StalkerLogic.cookie("00:1A:79:00:00:02"), StalkerStreamLogic.cookieFor(part, shown, StalkerStreamLogic.itemOf(b)))
        assertEquals("nothing known: as before", StalkerLogic.cookie("00:1A:79:00:00:01"), StalkerStreamLogic.cookieFor(part, shown))
        assertNull("another host never", StalkerStreamLogic.cookieFor("http://cdn.example.org/1.ts", shown, channelOf(second)))
    }

    @Test
    fun oneLogin_isTakenWhateverTheChannel() {
        assertEquals(StalkerLogic.cookie("00:1A:79:00:00:01"), StalkerStreamLogic.cookieFor("http://portal.example.net/1.ts", listOf(stalker), channelOf(second)))
    }

    @Test
    fun aLoginThatIsNotShown_fallsBackToTheFirst() {
        val third = "stalker:http://portal.example.net/c/#mac=00:1A:79:00:00:03"
        assertEquals(StalkerLogic.cookie("00:1A:79:00:00:01"), StalkerStreamLogic.cookieFor("http://portal.example.net/1.ts", listOf(stalker, second), channelOf(third)))
    }

    @Test
    fun theChannelOfAnAddress() {
        StalkerStreamLogic.remember("https://portal.example.net/play/x?t=1", channelOf(stalker))
        assertEquals("asked over http after a wrong certificate", channelOf(stalker), StalkerStreamLogic.itemOf("http://portal.example.net/play/x?t=1"))
        assertNull(StalkerStreamLogic.itemOf("http://portal.example.net/play/x?t=2"))
        for (n in 1..100) StalkerStreamLogic.remember("http://portal.example.net/many/$n", channelOf(second))
        assertNull("only the last ones are kept", StalkerStreamLogic.itemOf("http://portal.example.net/play/x?t=1"))
        assertEquals(channelOf(second), StalkerStreamLogic.itemOf("http://portal.example.net/many/100"))
    }
}
