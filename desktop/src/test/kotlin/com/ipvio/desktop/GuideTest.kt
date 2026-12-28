package com.ipvio.desktop

import com.ipvio.stream.EpgEntry
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideTest {
    private val title = java.util.Base64.getEncoder().encodeToString("News".toByteArray())

    @Test fun readsTitlesFlagsAndOrder() {
        val body = """{"epg_listings":[
            {"title":"$title","description":"","start_timestamp":"2000","stop_timestamp":"3000","has_archive":1},
            {"title":"Plain","description":"d","start_timestamp":"1000","stop_timestamp":"2000","has_archive":0},
            {"title":"bad","start_timestamp":"x","stop_timestamp":"5"}]}"""
        val l = Guide.parseTable(body)
        assertEquals(2, l.size)
        assertEquals("Plain", l[0].e.title); assertTrue(!l[0].archive)
        assertEquals("News", l[1].e.title); assertTrue(l[1].archive)
    }

    @Test fun readsServerZone() {
        assertEquals("Europe/London", Guide.serverZone("""{"server_info":{"timezone":"Europe/London"}}""")?.id)
        assertNull(Guide.serverZone("""{"server_info":{"timezone":"Nowhere/Land"}}"""))
        assertNull(Guide.serverZone("not json"))
    }

    @Test fun buildsXtreamArchiveAddress() {
        val now = 1_700_000_000L
        val e = EpgEntry("x", "", now - 7200, now - 3600)
        val u = Guide.archiveUrl("http://h.example:8080/live/user/pass/123.ts", e, TimeZone.getTimeZone("UTC"), now)
        assertNotNull(u)
        assertTrue(u, u!!.startsWith("http://h.example:8080/timeshift/user/pass/60/"))
        assertTrue(u, u.endsWith("/123.ts"))
        assertNull(Guide.archiveUrl("http://h.example:8080/live/user/pass/123.ts", EpgEntry("f", "", now + 60, now + 3600), TimeZone.getTimeZone("UTC"), now))
    }
}
