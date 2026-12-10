package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class EpgOverrideLogicTest {
    private val L = EpgOverrideLogic

    @Test fun splitUrls_takesSeveralAddresses() {
        assertEquals(listOf("http://a/x.xml", "https://b/y.xml.gz"), L.splitUrls(" http://a/x.xml  https://b/y.xml.gz\nhttp://a/x.xml ftp://c"))
        // A comma inside an address is kept (review of PR #247)
        assertEquals(listOf("http://a/epg?ids=a,b", "http://b/x"), L.splitUrls("http://a/epg?ids=a,b http://b/x"))
        assertEquals(emptyList<String>(), L.splitUrls(""))
        assertEquals(emptyList<String>(), L.splitUrls(null))
    }

    @Test fun orderUrls_playlistFirstByDefault() {
        assertEquals(listOf("http://p", "http://o"), L.orderUrls(listOf("http://p"), listOf("http://o"), ownFirst = false))
        assertEquals(listOf("http://o", "http://p"), L.orderUrls(listOf("http://p"), listOf("http://o"), ownFirst = true))
        assertEquals(listOf("http://p"), L.orderUrls(listOf("http://p", "x"), listOf("http://p"), ownFirst = false))
    }

    @Test fun resolve_manualWins() {
        assertEquals("yle.tv1.fi", L.resolve("YLE.TV1.fi", "other", "byname"))
        assertNull(L.resolve(L.NONE, "other", "byname"))
        assertEquals("tvg", L.resolve(null, "tvg", "byname"))
        assertEquals("byname", L.resolve(null, null, "byname"))
        assertNull(L.resolve(null, null, null))
    }

    @Test fun logo_guideOnlyAsFallbackUnlessPreferred() {
        assertEquals("own", L.logo("own", "guide", false))
        assertEquals("guide", L.logo(null, "guide", false))
        assertEquals("guide", L.logo(" ", "guide", false))
        assertEquals("guide", L.logo("own", "guide", true))
        assertEquals("own", L.logo("own", null, true))
        assertNull(L.logo(null, null, true))
    }

    @Test fun encodeDecode_roundTrip() {
        val m = mapOf("live_1" to "yle.tv1.fi", "live:2" to L.NONE)
        assertEquals(m, L.decode(L.encode(m)))
        assertEquals(emptyMap<String, String>(), L.decode("broken\n\tx\nnovalue\t"))
    }

    @Test fun with_setsAndRemoves() {
        val m = L.with(emptyMap(), listOf("a", "b"), "MTV3.fi")
        assertEquals(mapOf("a" to "mtv3.fi", "b" to "mtv3.fi"), m)
        assertEquals(mapOf("b" to "mtv3.fi"), L.with(m, listOf("a"), null))
    }

    @Test fun sig_changesWithChoice() {
        assertNotEquals(L.sig(mapOf("a" to "x")), L.sig(mapOf("a" to "y")))
        assertEquals(L.sig(mapOf("a" to "x", "b" to "y")), L.sig(linkedMapOf("b" to "y", "a" to "x")))
    }

    @Test fun search_findsByNameOrIdAndPutsSameNameFirst() {
        val all = listOf(
            EpgOverrideLogic.GuideChannel("yle.tv1.fi", "Yle TV1", null),
            EpgOverrideLogic.GuideChannel("mtv3.fi", "MTV3", "http://l/mtv3.png"),
            EpgOverrideLogic.GuideChannel("tv1.de", "TV1 HD", null)
        )
        assertEquals(listOf("yle.tv1.fi"), L.search(all, "yle", null).map { it.id })
        assertEquals(listOf("mtv3.fi"), L.search(all, "mtv3.fi", null).map { it.id })
        val r = L.search(all, "tv1", "FI: Yle TV1 HD")
        assertEquals("yle.tv1.fi", r.first().id)
        assertTrue(r.any { it.id == "tv1.de" })
        assertEquals(3, L.search(all, "", null).size)
    }

    @Test fun channelsFile_roundTrip() {
        val list = listOf(EpgOverrideLogic.GuideChannel("a.fi", "A", "http://i/a.png"), EpgOverrideLogic.GuideChannel("b.fi", "B ü", null))
        val out = ByteArrayOutputStream().also { EpgCacheLogic.writeChannels(it, 42L, list) }.toByteArray()
        assertEquals(42L to list, EpgCacheLogic.readChannels(ByteArrayInputStream(out)))
        assertNull(EpgCacheLogic.readChannels(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
    }

    @Test fun channelsFile_keepsTheSourceHost() {
        val list = listOf(EpgOverrideLogic.GuideChannel("a.fi", "A", null, "epg.one.example"), EpgOverrideLogic.GuideChannel("b.fi", "B", null, "epg.two.example"))
        val out = ByteArrayOutputStream().also { EpgCacheLogic.writeChannels(it, 7L, list) }.toByteArray()
        assertEquals(7L to list, EpgCacheLogic.readChannels(ByteArrayInputStream(out)))
    }

    @Test fun channelsFile_versionTwoWithoutSource_isStillRead() {
        val bytes = ByteArrayOutputStream().also { b ->
            java.io.DataOutputStream(b).use { o ->
                o.writeInt(0x45504343); o.writeInt(2); o.writeLong(9L); o.writeInt(1)
                o.writeUTF("a.fi"); o.writeUTF("A"); o.writeUTF("")
            }
        }.toByteArray()
        assertEquals(9L to listOf(EpgOverrideLogic.GuideChannel("a.fi", "A", null, "")), EpgCacheLogic.readChannels(ByteArrayInputStream(bytes)))
    }

    @Test fun hostOf_givesOnlyTheHost() {
        assertEquals("epg.example.com", L.hostOf("https://epg.example.com:8443/path/guide.xml?token=secret"))
        assertEquals("", L.hostOf("not an address"))
    }

    @Test fun subLine_showsTheSourceOnlyWhenSeveralSourcesAreMixed() {
        val one = EpgOverrideLogic.GuideChannel("a.fi", "A", null, "epg.one.example")
        val two = EpgOverrideLogic.GuideChannel("b.fi", "B", null, "epg.two.example")
        assertEquals(false, L.mixesSources(listOf(one, one.copy(id = "c.fi"))))
        assertEquals(true, L.mixesSources(listOf(one, two)))
        assertEquals(false, L.mixesSources(listOf(one, EpgOverrideLogic.GuideChannel("x", "X", null, ""))))
        assertEquals("a.fi · epg.one.example", L.subLine(one, true))
        assertEquals("a.fi", L.subLine(one, false))
        assertEquals("x", L.subLine(EpgOverrideLogic.GuideChannel("x", "X", null, ""), true))
    }

    @Test fun guideCopy_keepsIcons() {
        val d = EpgCacheLogic.Data(1L, 2L, 3L, mapOf("a" to listOf(EpgEntry("T", "", 1L, 2L))), emptyMap(), emptyMap(), false, icons = mapOf("a" to "http://i/a.png"))
        val out = ByteArrayOutputStream().also { EpgCacheLogic.write(it, d) }.toByteArray()
        assertEquals(mapOf("a" to "http://i/a.png"), EpgCacheLogic.read(ByteArrayInputStream(out))!!.icons)
    }
}
