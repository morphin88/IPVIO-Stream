package com.ipvio.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XtreamLogicTest {
    @Test fun normalizesServers() {
        assertEquals("http://host.example:80", XtreamLogic.normalizeServer("host.example:80"))
        assertEquals("https://host.example", XtreamLogic.normalizeServer(" https://host.example/c/ "))
        assertNull(XtreamLogic.normalizeServer("  "))
    }

    @Test fun buildsAndReadsTheListAddress() {
        val u = XtreamLogic.m3uUrl("host.example:8080", "us er", "p&ss")!!
        assertEquals("http://host.example:8080/get.php?username=us+er&password=p%26ss&type=m3u_plus&output=ts", u)
        val l = XtreamLogic.parse(u)!!
        assertEquals("http://host.example:8080", l.server); assertEquals("us er", l.user); assertEquals("p&ss", l.pass)
    }

    @Test fun missingPartsGiveNothing() {
        assertNull(XtreamLogic.m3uUrl("host.example", "", "x"))
        assertNull(XtreamLogic.m3uUrl("", "u", "p"))
        assertNull(XtreamLogic.parse("http://host.example/list.m3u"))
    }
}
