package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagLogicTest {

    @Test
    fun append_keepsOrderAndCutsMessage() {
        val l = DiagLogic.append(DiagLogic.append(emptyList(), 1L, "a"), 2L, "b".repeat(300))
        assertEquals(listOf(1L, 2L), l.map { it.first })
        assertEquals(160, l[1].second.length)
    }

    @Test
    fun append_keepsOnlyNewestEntries() {
        // Append more entries than MAX, so the oldest ones must be dropped
        val total = DiagLogic.MAX + 5
        var l = emptyList<Pair<Long, String>>()
        for (i in 1..total) l = DiagLogic.append(l, i.toLong(), "m$i")
        assertEquals(DiagLogic.MAX, l.size)
        assertEquals("m6", l.first().second)
        assertEquals("m$total", l.last().second)
    }
}

class DiagLogicAgeAndRepeatTest {
    @Test
    fun entriesOlderThanADayAreDropped() {
        val day = DiagLogic.MAX_AGE_MS
        val l = DiagLogic.append(DiagLogic.append(emptyList(), 0L, "old"), day + 1, "new")
        assertEquals(listOf("new"), l.map { it.second })
    }

    @Test
    fun entryExactlyADayOldIsKept() {
        val l = DiagLogic.append(DiagLogic.append(emptyList(), 0L, "a"), DiagLogic.MAX_AGE_MS, "b")
        assertEquals(listOf("a", "b"), l.map { it.second })
    }

    @Test
    fun sameMessageInARowIsCountedOnOneLine() {
        var l = emptyList<Pair<Long, String>>()
        for (i in 1..3) l = DiagLogic.append(l, i.toLong(), "stall")
        assertEquals(listOf("stall (×3)"), l.map { it.second })
        assertEquals(3L, l.single().first)   // the time is the newest repeat
    }

    @Test
    fun otherMessageBreaksTheRun() {
        var l = emptyList<Pair<Long, String>>()
        for (m in listOf("a", "b", "a")) l = DiagLogic.append(l, 1L, m)
        assertEquals(listOf("a", "b", "a"), l.map { it.second })
    }

    @Test
    fun countedLineStillStartsWithItsText() {
        var l = emptyList<Pair<Long, String>>()
        for (i in 1..2) l = DiagLogic.append(l, i.toLong(), "Database mode: memory keeps")
        assertEquals(true, l.single().second.startsWith("Database mode: memory keeps"))
    }

    // ---- T-379g: grouped error summary ----

    @Test
    fun errorKind_groupsByStatusAndKind() {
        assertEquals("HTTP 403", DiagLogic.errorKind("Playback: ERROR_CODE_IO_BAD_HTTP_STATUS (HTTP 403)"))
        assertEquals("HTTP 404", DiagLogic.errorKind("Playback: ERROR_CODE_IO_BAD_HTTP_STATUS (HTTP 404)"))
        assertEquals("decoder", DiagLogic.errorKind("Playback: ERROR_CODE_DECODER_INIT_FAILED"))
        assertEquals("decoder", DiagLogic.errorKind("Playback: ERROR_CODE_DECODING_FAILED"))
        assertEquals("network", DiagLogic.errorKind("Playback: ERROR_CODE_IO_NETWORK_CONNECTION_FAILED"))
        assertEquals("network", DiagLogic.errorKind("Playback: ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT"))
        assertEquals("parsing container malformed", DiagLogic.errorKind("Playback: ERROR_CODE_PARSING_CONTAINER_MALFORMED"))
        assertEquals("other", DiagLogic.errorKind("Background job stopped: X"))
    }

    @Test
    fun summarize_countsErrorsAndDistinctChannels() {
        val e = List(97) { DiagLogic.Err("HTTP 403", "c" + (it % 23)) } + List(10) { DiagLogic.Err("HTTP 404", "d" + (it % 4)) } + List(5) { DiagLogic.Err("decoder", null) }
        assertEquals("HTTP 403 ×97 on 23 channels, HTTP 404 ×10 on 4 channels, decoder ×5", DiagLogic.summarize(e, e.size.toLong()))
    }

    @Test
    fun summarize_singularNoneAndLimits() {
        assertEquals("none", DiagLogic.summarize(emptyList(), 0))
        assertEquals("HTTP 403 ×2 on 1 channel", DiagLogic.summarize(listOf(DiagLogic.Err("HTTP 403", "a"), DiagLogic.Err("HTTP 403", "a")), 2))
        val many = (1..8).flatMap { k -> List(10 - k) { DiagLogic.Err("kind$k", null) } }
        val s = DiagLogic.summarize(many, many.size.toLong())
        assertTrue(s, s.startsWith("kind1 ×9, kind2 ×8"))
        assertTrue(s, s.endsWith(", +5 other"))   // kind7 ×3 and kind8 ×2
        assertEquals("decoder ×1 (newest 1 of 40)", DiagLogic.summarize(listOf(DiagLogic.Err("decoder", null)), 40))
    }

    @Test
    fun channelTag_isShortAndStable() {
        assertEquals(8, DiagLogic.channelTag("123456").length)
        assertEquals(DiagLogic.channelTag("abc"), DiagLogic.channelTag("abc"))
        assertTrue(DiagLogic.channelTag("abc") != DiagLogic.channelTag("abd"))
    }
}
