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
}
