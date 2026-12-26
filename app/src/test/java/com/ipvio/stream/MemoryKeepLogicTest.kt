package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

/** T486 (B-886, T-606): what stays in memory after a trim or a new list. */
class MemoryKeepLogicTest {
    @Test fun theSeriesUsedLastStay() {
        val map = ConcurrentHashMap(mapOf("a" to 5L, "b" to 9L, "c" to 1L, "d" to 7L, "e" to 2L))
        RecentLogic.keepRecent(map) { it }
        assertEquals(setOf("a", "b", "d"), map.keys.toSet())
    }

    @Test fun aFewEntriesAreAllKept() {
        val map = ConcurrentHashMap(mapOf("a" to 1L, "b" to 2L))
        RecentLogic.keepRecent(map) { it }
        assertEquals(2, map.size)
    }

    @Test fun laterUsesAreNewer() {
        val first = RecentLogic.next()
        assertEquals(true, RecentLogic.next() > first)
    }

    @Test fun aReadThatBeganBeforeADropIsNotStored() {
        val kept = DropStaleLogic()
        var value: String? = null
        val old = kept.stamp()
        kept.drop { value = null }
        kept.keep(old) { value = "old file" }
        assertEquals(null, value)
        kept.keep(kept.stamp()) { value = "new file" }
        assertEquals("new file", value)
    }
}
