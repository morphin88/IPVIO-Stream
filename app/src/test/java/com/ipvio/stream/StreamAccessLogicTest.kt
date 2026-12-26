package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-379b: provider host rule, the one browser User-Agent retry and the report line. */
class StreamAccessLogicTest {
    private val sources = listOf(
        PlayerUaLogic.Source("http://provider.example:8080/get.php?username=u&password=p", false),
        PlayerUaLogic.Source("http://backup.example/get.php", false)
    )

    @Before fun reset() = BrowserUa.clearAll()
    @After fun after() = BrowserUa.clearAll()

    @Test fun providerHost_matchesPlaylistAndBackupHostsOnly() {
        assertTrue(StreamAccessLogic.isProviderHost("http://provider.example:8080/live/u/p/1.ts", sources))
        assertTrue(StreamAccessLogic.isProviderHost("http://BACKUP.example/x.m3u8", sources))
        assertFalse(StreamAccessLogic.isProviderHost("https://cdn.third.example/x.m3u8", sources))
        assertFalse(StreamAccessLogic.isProviderHost("not an address", sources))
        assertFalse(StreamAccessLogic.isProviderHost("http://provider.example/x", emptyList()))
    }

    @Test fun browserRetry_onlyOn403OfThirdPartyHostWithoutListUserAgent() {
        assertTrue(StreamAccessLogic.shouldBrowserRetry(403, false, false, "cdn.third.example", false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(401, false, false, "cdn.third.example", false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(404, false, false, "cdn.third.example", false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(403, true, false, "provider.example", false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(403, false, true, "cdn.third.example", false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(403, false, false, null, false))
        assertFalse(StreamAccessLogic.shouldBrowserRetry(403, false, false, "cdn.third.example", true))
    }

    @Test fun browserRetry_notAgainForAHostThatAlreadyHasTheBrowserValue() {
        BrowserUa.set("cdn.third.example", StreamAccessLogic.BROWSER_UA)
        assertFalse(StreamAccessLogic.shouldBrowserRetry(403, false, false, "CDN.third.example", false))
        BrowserUa.clear("cdn.third.example")
        assertTrue(StreamAccessLogic.shouldBrowserRetry(403, false, false, "cdn.third.example", false))
    }

    @Test fun browserUa_isPerHostCaseInsensitiveAndInMemory() {
        assertNull(BrowserUa.get("a.example"))
        BrowserUa.set("A.example", "x")
        assertEquals("x", BrowserUa.get("a.EXAMPLE"))
        assertNull(BrowserUa.get("b.example"))
        assertNull(BrowserUa.get(null))
    }

    @Test fun browserValue_hasNoControlCharacters() {
        assertTrue(StreamHeaderLogic.validValue(StreamAccessLogic.BROWSER_UA))
        assertTrue(StreamAccessLogic.BROWSER_UA.startsWith("Mozilla/5.0"))
    }

    @Test fun uaSource_namesTheOrigin() {
        assertEquals("list", StreamAccessLogic.uaSource(true, "h.example", false))
        assertEquals("default", StreamAccessLogic.uaSource(false, "h.example", false))
        assertEquals("playlist", StreamAccessLogic.uaSource(false, "h.example", true))
        BrowserUa.set("h.example", "x")
        assertEquals("browser retry", StreamAccessLogic.uaSource(false, "h.example", false))
        assertEquals("list", StreamAccessLogic.uaSource(true, "h.example", false))
    }

    @Test fun reportLine_hasStatusSourceAndNamesButNoHostOrValue() {
        val line = StreamAccessLogic.reportLine(403, false, "browser retry", "Referer", "secret-host.example")
        assertTrue(line, line.contains("HTTP 403"))
        assertTrue(line.contains("playlist host: no"))
        assertTrue(line.contains("User-Agent: browser retry"))
        assertTrue(line.contains("list headers: Referer"))
        assertFalse(line.contains("secret-host"))
        assertTrue(StreamAccessLogic.reportLine(0, true, "playlist", "", null).contains("list headers: none"))
        assertTrue(StreamAccessLogic.reportLine(0, true, "playlist", "", null).contains("no HTTP status"))
        assertEquals(8, StreamAccessLogic.hostTag("x.example").length)
        assertEquals(StreamAccessLogic.hostTag("X.example"), StreamAccessLogic.hostTag("x.example"))
    }
}
