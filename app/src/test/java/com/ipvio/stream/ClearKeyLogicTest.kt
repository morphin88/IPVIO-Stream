package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-680 (#347): ClearKey from `#KODIPROP:inputstream.adaptive.drm` and `drm_legacy`, with the examples of the issue. */
class ClearKeyLogicTest {
    private val kid = "e4cce7421f2843fe94915343372ba185"
    private val key = "a55effc1eb5ccf1af1c4f09abbb1cd39"
    private val mpd = "https://d1zx6l1dn8vaj5.cloudfront.net/out/v1/5e99aa024db04f4a877d37ad9512ef24/index.mpd"
    private val kid64 = "5MznQh8oQ_6UkVNDNyuhhQ"
    private val key64 = "pV7_wetczxrxxPCau7HNOQ"

    private val json = "{\"org.w3.clearkey\":{\"license\":{\"keyids\":{\"$kid\":\"$key\"}}}}"

    private fun entry(name: String, prop: String) = """
        #EXTINF:-1 group-title="DRM test" tvg-id="SIC.pt" tvg-logo="https://example.org/SIC.png",$name
        #EXTVLCOPT:http-user-agent="Mozilla/5.0 (X11; Linux x86_64; rv:160.0) Gecko/20100101 Firefox/160.0"
        #EXTVLCOPT:http-origin=https://opto.sic.pt/
        #EXTVLCOPT:http-referrer=https://opto.sic.pt/
        $prop
        $mpd
    """.trimIndent()

    private val list = "#EXTM3U\n" +
        entry("SIC (DRM)", "#KODIPROP:inputstream.adaptive.drm=$json") + "\n" +
        entry("SIC (DRM legacy)", "#KODIPROP:inputstream.adaptive.drm_legacy=org.w3.clearkey|$kid:$key") + "\n" +
        "#EXTINF:-1,Plain\nhttp://example.org/live/u/p/1.ts\n"

    private fun assertKeys(c: ClearKeyLogic.Config?) {
        assertEquals(listOf("$kid:$key"), c!!.keys.map { it.kid + ":" + it.key })
    }

    @Test fun issueExamplesGiveKeysAndKeepHeaders() {
        val items = M3uParser.parse(list)
        for (i in items.take(2)) {
            assertKeys(ClearKeyLogic.of(i.url))
            assertEquals(mpd, StreamHeaderLogic.clean(i.url))
            val h = StreamHeaderLogic.headersOf(i.url)
            assertEquals(listOf("User-Agent", "Referer", "Origin"), h.keys.toList())
            assertEquals("https://opto.sic.pt/", h["Origin"])
        }
    }

    @Test fun drmDoesNotReachTheNextEntryAndDoesNotChangeTheId() {
        val items = M3uParser.parse(list)
        assertEquals("http://example.org/live/u/p/1.ts", items[2].url)
        val without = M3uParser.parse(list.lines().filterNot { it.startsWith("#KODIPROP") }.joinToString("\n"))
        assertEquals(without.map { it.id }, items.map { it.id })
    }

    @Test fun drmWinsOverLegacy() {
        val other = "00000000000000000000000000000001"
        val items = M3uParser.parse(
            "#EXTM3U\n#EXTINF:-1,A\n#KODIPROP:inputstream.adaptive.drm_legacy=org.w3.clearkey|$other:$other\n" +
                "#KODIPROP:inputstream.adaptive.drm=$json\n$mpd\n"
        )
        assertKeys(ClearKeyLogic.of(items[0].url))
    }

    @Test fun otherKeySystemsStayUntouched() {
        assertNull(ClearKeyLogic.parseDrm("{\"com.widevine.alpha\":{\"license\":{\"server_url\":\"https://l.example\"}}}"))
        assertNull(ClearKeyLogic.parseLegacy("com.widevine.alpha|https://l.example"))
        assertNull(ClearKeyLogic.parseDrm("not json"))
        val items = M3uParser.parse("#EXTM3U\n#EXTINF:-1,A\n#KODIPROP:inputstream.adaptive.drm_legacy=com.widevine.alpha|https://l.example\n$mpd\n")
        assertEquals(mpd, items[0].url)
    }

    @Test fun legacyWithSeveralPairsAndBrokenPairs() {
        val c = ClearKeyLogic.parseLegacy("org.w3.clearkey|$kid:$key,$key:$kid")!!
        assertEquals(2, c.keys.size)
        assertNull(ClearKeyLogic.parseLegacy("org.w3.clearkey|abc:def"))
        assertNull(ClearKeyLogic.parseDrm("{\"org.w3.clearkey\":{\"license\":{\"keyids\":{\"abc\":\"def\"}}}}"))
    }

    @Test fun licenseServerWithHeaders() {
        val drm = "{\"org.w3.clearkey\":{\"license\":{\"server_url\":\"https://l.example/k?a=1&b=2\",\"req_headers\":\"X-Token=a%26b&Referer=https%3A%2F%2Fr.example\"}}}"
        val legacy = "org.w3.clearkey|https://l.example/k?a=1&b=2|X-Token=a%26b&Referer=https%3A%2F%2Fr.example"
        for (prop in listOf("drm=$drm", "drm_legacy=$legacy")) {
            val url = M3uParser.parse("#EXTM3U\n#EXTINF:-1,A\n#KODIPROP:inputstream.adaptive.$prop\n$mpd\n")[0].url
            assertEquals(mpd, StreamHeaderLogic.clean(url))
            assertTrue(StreamHeaderLogic.headersOf(url).isEmpty())   // license headers are not stream headers
            val c = ClearKeyLogic.of(url)!!
            assertTrue(c.keys.isEmpty())
            assertEquals("https://l.example/k?a=1&b=2", c.licenseUrl)
            assertEquals(mapOf("X-Token" to "a&b", "Referer" to "https://r.example"), c.headers)
        }
    }

    @Test fun manifestNamesTheServer() {
        for (c in listOf(ClearKeyLogic.parseDrm("{\"org.w3.clearkey\":{}}"), ClearKeyLogic.parseLegacy("org.w3.clearkey"))) {
            val back = ClearKeyLogic.of(mpd + "|" + ClearKeyLogic.params(c!!))!!
            assertTrue(back.keys.isEmpty())
            assertNull(back.licenseUrl)
        }
    }

    @Test fun dataUri() {
        val body = java.util.Base64.getEncoder().encodeToString("{\"keys\":[{\"kty\":\"oct\",\"kid\":\"$kid64\",\"k\":\"$key64\"}]}".toByteArray())
        assertKeys(ClearKeyLogic.parseLegacy("org.w3.clearkey|data:application/json;base64,$body"))
        assertKeys(ClearKeyLogic.parseDrm("{\"org.w3.clearkey\":{\"license\":{\"server_url\":\"data:application/json;base64,$body\"}}}"))
    }

    @Test fun platformLicense() {
        assertEquals(
            "{\"keys\":[{\"kty\":\"oct\",\"kid\":\"$kid64\",\"k\":\"$key64\"}],\"type\":\"temporary\"}",
            ClearKeyLogic.license(ClearKeyLogic.parseLegacy("org.w3.clearkey|$kid:$key")!!.keys)
        )
    }

    @Test fun archiveAddressKeepsKeys() {
        val url = M3uParser.parse(list)[0].url
        val to = StreamHeaderLogic.carry(url, "https://a.example/archive.mpd")
        assertKeys(ClearKeyLogic.of(to))
        assertEquals(3, StreamHeaderLogic.headersOf(to).size)
    }

    @Test fun ownHeaderSuffixOfTheAddressKeepsKeys() {
        val url = M3uParser.parse("#EXTM3U\n#EXTINF:-1,A\n#KODIPROP:inputstream.adaptive.drm=$json\n$mpd|User-Agent=Own\n")[0].url
        assertKeys(ClearKeyLogic.of(url))
        assertEquals("Own", StreamHeaderLogic.headersOf(url)["User-Agent"])
    }

    @Test fun noDownloadOfEncryptedStreams() {
        assertFalse(DownloadLogic.supported(M3uParser.parse(list)[0].url))
        assertTrue(DownloadLogic.supported(mpd))
    }

    @Test fun textsNeverShowKeys() {
        val c = ClearKeyLogic.parseLegacy("org.w3.clearkey|$kid:$key")!!
        for (t in listOf(c.toString(), c.keys[0].toString())) {
            assertFalse(t.contains(kid))
            assertFalse(t.contains(key))
        }
        // the diagnostics replace whole addresses, the suffix included
        val line = AutoLogLogic.scrub("error " + M3uParser.parse(list)[0].url)
        assertFalse(line.contains(key))
        assertFalse(line.contains("x-ipvio"))
    }
}
