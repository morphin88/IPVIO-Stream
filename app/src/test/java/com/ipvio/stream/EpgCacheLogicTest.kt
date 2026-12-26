package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class EpgCacheLogicTest {
    private val h = 3_600_000L
    private fun ch(id: String, name: String, tvg: String? = null) = EpgMatchLogic.Channel(id, name, tvg, null)

    private fun sample(): EpgCacheLogic.Data = EpgCacheLogic.Data(
        urlsKey = 11L, channelSig = 22L, savedAt = 1_000L,
        progs = mapOf(
            "das.erste" to listOf(EpgEntry("News", "Daily news", 100L, 200L), EpgEntry("Film", "", 200L, 300L)),
            "zdf" to listOf(EpgEntry("News", "Other desc ü€", 150L, 250L))
        ),
        redirect = mapOf("ard" to "das.erste"), byItem = mapOf("item1" to "zdf"), truncated = false
    )

    private fun bytes(d: EpgCacheLogic.Data): ByteArray = ByteArrayOutputStream().also { EpgCacheLogic.write(it, d) }.toByteArray()

    @Test fun writeThenRead_returnsTheSameGuide() {
        val d = EpgCacheLogic.read(ByteArrayInputStream(bytes(sample())))
        assertNotNull(d); d!!
        assertEquals(11L, d.urlsKey); assertEquals(22L, d.channelSig); assertEquals(1_000L, d.savedAt)
        assertEquals(sample().progs, d.progs)
        assertEquals(mapOf("ard" to "das.erste"), d.redirect)
        assertEquals(mapOf("item1" to "zdf"), d.byItem)
        assertFalse(d.truncated)
    }

    @Test fun read_sharesEqualTitles() {
        val d = EpgCacheLogic.read(ByteArrayInputStream(bytes(sample())))!!
        assertTrue(d.progs["das.erste"]!![0].title === d.progs["zdf"]!![0].title)
    }

    @Test fun header_isReadWithoutTheShows() {
        assertEquals(Triple(11L, 22L, 1_000L), EpgCacheLogic.readHeader(ByteArrayInputStream(bytes(sample()))))
    }

    @Test fun damagedOrForeignFile_isRejected() {
        assertNull(EpgCacheLogic.read(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
        assertNull(EpgCacheLogic.readHeader(ByteArrayInputStream(ByteArray(0))))
        val cut = bytes(sample()).let { it.copyOf(it.size - 5) }
        assertNull(EpgCacheLogic.read(ByteArrayInputStream(cut)))
    }

    @Test fun stop_endsTheReadAndMarksItTruncated() {
        val many = (0 until 3).associate { c -> "ch$c" to (0 until 2_500).map { EpgEntry("T$it", "", it.toLong(), it + 1L) } }
        val d = EpgCacheLogic.Data(1L, 2L, 3L, many, emptyMap(), emptyMap(), false)
        val r = EpgCacheLogic.read(ByteArrayInputStream(bytes(d))) { true }!!
        assertTrue(r.truncated)
        assertEquals(1, r.progs.size)
    }

    // T-132
    @Test fun aReadStoppedForMemoryIsMarkedStopped() {
        val many = (0 until 3).associate { c -> "ch$c" to (0 until 2_500).map { EpgEntry("T$it", "", it.toLong(), it + 1L) } }
        val d = EpgCacheLogic.Data(1L, 2L, 3L, many, emptyMap(), emptyMap(), false)
        val r = EpgCacheLogic.read(ByteArrayInputStream(bytes(d))) { true }!!
        assertTrue(r.stopped)
    }

    @Test fun aCopyStoredAsCutAndReadInFullIsNotStopped() {
        val d = EpgCacheLogic.Data(1L, 2L, 3L, sample().progs, emptyMap(), emptyMap(), true)
        val r = EpgCacheLogic.read(ByteArrayInputStream(bytes(d))) { true }!!
        assertTrue(r.truncated)
        assertFalse(r.stopped)
        assertEquals(2, r.progs.size)
    }

    @Test fun aFullReadIsNotStopped() {
        assertFalse(EpgCacheLogic.read(ByteArrayInputStream(bytes(sample())))!!.stopped)
    }

    @Test fun retryDelay_startsWith30sThenGrowsAndEndsAfterAbout15Minutes() {
        assertNull(EpgCacheLogic.retryDelayMs(0))
        assertEquals(30_000L, EpgCacheLogic.retryDelayMs(1))
        assertEquals(30_000L, EpgCacheLogic.retryDelayMs(3))
        assertEquals(60_000L, EpgCacheLogic.retryDelayMs(4))
        assertEquals(60_000L, EpgCacheLogic.retryDelayMs(6))
        assertEquals(120_000L, EpgCacheLogic.retryDelayMs(7))
        var total = 0L
        var n = 0
        while (true) { total += EpgCacheLogic.retryDelayMs(n + 1) ?: break; n++ }
        assertEquals(11, n)
        assertTrue(total <= EpgCacheLogic.RETRY_TOTAL_MS)
        assertTrue(total > 5 * 60_000L)   // covers the 5 min the automatic device test waits
    }

    @Test fun decide_freshCopyForSameAddressesAndChannels_needsNoDownload() {
        val now = 100 * h
        assertEquals(EpgCacheLogic.Use.ONLY_CACHE, EpgCacheLogic.decide(Triple(1L, 2L, now - 2 * h), 1L, 2L, now, false))
    }

    @Test fun decide_oldCopyOrOtherChannels_showsCopyThenDownloads() {
        val now = 100 * h
        assertEquals(EpgCacheLogic.Use.CACHE_THEN_NETWORK, EpgCacheLogic.decide(Triple(1L, 2L, now - 12 * h), 1L, 2L, now, false))
        assertEquals(EpgCacheLogic.Use.CACHE_THEN_NETWORK, EpgCacheLogic.decide(Triple(1L, 9L, now - h), 1L, 2L, now, false))
        // clock moved back: treated as old
        assertEquals(EpgCacheLogic.Use.CACHE_THEN_NETWORK, EpgCacheLogic.decide(Triple(1L, 2L, now + h), 1L, 2L, now, false))
    }

    @Test fun decide_noCopyOtherAddressesOrReloadByHand_downloads() {
        val now = 100 * h
        assertEquals(EpgCacheLogic.Use.NETWORK, EpgCacheLogic.decide(null, 1L, 2L, now, false))
        assertEquals(EpgCacheLogic.Use.NETWORK, EpgCacheLogic.decide(Triple(7L, 2L, now), 1L, 2L, now, false))
        assertEquals(EpgCacheLogic.Use.NETWORK, EpgCacheLogic.decide(Triple(1L, 2L, now), 1L, 2L, now, true))
    }

    @Test fun urlsKey_ignoresOrderAndDuplicates() {
        assertEquals(EpgCacheLogic.urlsKey(listOf("http://a", "http://b")), EpgCacheLogic.urlsKey(listOf("http://b", "http://a", "http://a")))
        assertTrue(EpgCacheLogic.urlsKey(listOf("http://a")) != EpgCacheLogic.urlsKey(listOf("http://b")))
    }

    @Test fun channelSig_followsTheChannelSetNotItsOrder() {
        val a = listOf(ch("1", "ARD", "ard"), ch("2", "ZDF"))
        assertEquals(EpgCacheLogic.channelSig(a), EpgCacheLogic.channelSig(a.reversed()))
        assertTrue(EpgCacheLogic.channelSig(a) != EpgCacheLogic.channelSig(a + ch("3", "RTL")))
        assertTrue(EpgCacheLogic.channelSig(a) != EpgCacheLogic.channelSig(listOf(ch("1", "ARD", "ard.de"), ch("2", "ZDF"))))
    }

    // T-566
    @Test fun aGuideThatBrokeOffIsLoadedAgainAfterAnHour_aWholeOneAfterTwelve() {
        val now = 100 * h
        fun useAfter(part: Boolean, wait: Long) = EpgCacheLogic.decide(Triple(1L, 2L, EpgCacheLogic.savedAt(now, part)), 1L, 2L, now + wait, false)
        assertEquals(EpgCacheLogic.Use.ONLY_CACHE, useAfter(true, h - 1))
        assertEquals(EpgCacheLogic.Use.CACHE_THEN_NETWORK, useAfter(true, h))
        assertEquals(EpgCacheLogic.Use.ONLY_CACHE, useAfter(false, 12 * h - 1))
        assertEquals(EpgCacheLogic.Use.CACHE_THEN_NETWORK, useAfter(false, 12 * h))
    }

    @Test fun isPart_everyFailureOnceButADeadAddressNotForEver() {
        assertFalse(EpgCacheLogic.isPart(brokeOff = false, failed = false, hadBefore = false, filled = 0))
        assertTrue(EpgCacheLogic.isPart(brokeOff = true, failed = true, hadBefore = true, filled = 0))
        assertTrue(EpgCacheLogic.isPart(brokeOff = false, failed = true, hadBefore = false, filled = 0))
        assertTrue(EpgCacheLogic.isPart(brokeOff = false, failed = true, hadBefore = true, filled = 3))
        assertFalse(EpgCacheLogic.isPart(brokeOff = false, failed = true, hadBefore = true, filled = 0))
    }

    @Test fun channelSig_seesEverySingleChangeInALargeList() {
        val l = List(20_000) { ch("id$it", "Channel $it", if (it % 3 == 0) null else "tvg$it") }
        val whole = EpgCacheLogic.channelSig(l)
        assertEquals(whole, EpgCacheLogic.channelSig(l.shuffled(java.util.Random(566))))
        val seen = hashSetOf(whole)
        fun changed(i: Int, c: EpgMatchLogic.Channel) = EpgCacheLogic.channelSig(ArrayList(l).also { it[i] = c })
        for (i in 1 until 20_000 step 997) {
            val c = l[i]
            assertTrue(seen.add(changed(i, ch(c.id, c.name + "x", c.tvgId))))
            assertTrue(seen.add(changed(i, ch(c.id + "x", c.name, c.tvgId))))
            assertTrue(seen.add(changed(i, ch(c.id, c.name, "other"))))
            assertTrue(seen.add(changed(i, EpgMatchLogic.Channel(c.id, c.name, c.tvgId, "de"))))
            assertTrue(seen.add(EpgCacheLogic.channelSig(l - c)))
        }
    }

    @Test fun channelSig_seesTwoChannelsThatSwapTheirIds() {
        assertTrue(EpgCacheLogic.channelSig(listOf(ch("1", "ARD", "a"), ch("2", "ZDF", "b"))) != EpgCacheLogic.channelSig(listOf(ch("1", "ARD", "b"), ch("2", "ZDF", "a"))))
        assertTrue(EpgCacheLogic.channelSig(listOf(ch("1", "ab", "c"))) != EpgCacheLogic.channelSig(listOf(ch("1", "a", "bc"))))
        assertTrue(EpgCacheLogic.channelSig(listOf(ch("1", "a", "x"), ch("1", "a", "x"))) != EpgCacheLogic.channelSig(listOf(ch("1", "a", "x"))))
    }
}
