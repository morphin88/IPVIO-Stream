package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

/** T-589 (S11-13): loaded episodes that are no longer used leave the memory. */
class LazyCacheLogicTest {
    private val age = LazyCacheLogic.MAX_AGE_MS

    @Test fun entriesAreUsedForHalfAnHour() {
        assertEquals(30 * 60_000L, age)
        assertTrue(LazyCacheLogic.fresh(1_000L, 1_000L + age - 1))
        assertFalse(LazyCacheLogic.fresh(1_000L, 1_000L + age))
    }

    @Test fun onlyEntriesThatAreNoLongerUsedAreRemoved() {
        val now = 10 * age
        val map = ConcurrentHashMap<String, Long>()
        map["old"] = now - age - 1
        map["limit"] = now - age
        map["used"] = now - age + 1
        map["new"] = now
        map["clockSetBack"] = now + 5_000   // still used, as before
        LazyCacheLogic.dropOld(map, now) { it }
        assertEquals(setOf("used", "new", "clockSetBack"), map.keys.toSet())
    }

    @Test fun manyEntries() {
        val now = 10 * age
        val map = ConcurrentHashMap<Int, Long>()
        for (i in 0 until 10_000) map[i] = if (i % 2 == 0) now else 0L
        LazyCacheLogic.dropOld(map, now) { it }
        assertEquals(5_000, map.size)
        assertTrue(map.keys.all { it % 2 == 0 })
    }
}
