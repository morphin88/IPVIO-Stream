package com.ipvio.stream

import org.junit.Assert.assertEquals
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
}
