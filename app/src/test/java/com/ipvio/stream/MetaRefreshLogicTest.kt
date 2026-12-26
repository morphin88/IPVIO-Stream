package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class MetaRefreshLogicTest {
    private val day = 24L * 3600 * 1000
    private val now = 1000 * day

    private fun plan(ages: List<Pair<String, Int?>>, missed: Set<String> = emptySet()) = MetaRefreshLogic.plan(
        ages.map { it.first }, now, { name -> ages.first { it.first == name }.second?.let { now - it * day - 1 } }, { it in missed })

    private fun list(vararg ages: Pair<String, Int?>, fill: Int = 0) = ages.toList() + (1..fill).map { "new$it" to (null as Int?) }

    @Test fun aTitleIsDueAfter30DaysAndTheOldestComeFirst() {
        assertEquals(listOf("c", "a"), plan(list("a" to 31, "b" to 29, "c" to 200, fill = 37)))
    }

    @Test fun notFoundWaits90Days() {
        assertEquals(listOf("b"), plan(list("a" to 60, "b" to 91, fill = 38), missed = setOf("a", "b")))
    }

    @Test fun aDayTakesOneTwentiethOfTheList() {
        val all = list(*(1..100).map { "t$it" to (30 + it) as Int? }.toTypedArray())
        assertEquals(listOf("t100", "t99", "t98", "t97", "t96"), plan(all))
    }

    @Test fun whatWasFetchedTodayCountsAgainstTheSlice() {
        assertEquals(3, MetaRefreshLogic.budget(100, 2))
        assertEquals(0, MetaRefreshLogic.budget(100, 50))
        assertEquals(2438, MetaRefreshLogic.budget(48_744, 0))
        assertEquals(emptyList<String>(), plan(list("old" to 90, "fresh" to 0)))
    }

    @Test fun onlyTitlesOutOfTheListAndOldAreForgotten() {
        val stamps = mapOf("inList" to now - 400 * day, "leftLongAgo" to now - 181 * day, "leftRecently" to now - 179 * day)
        assertEquals(listOf("leftLongAgo"), MetaRefreshLogic.gone(stamps, setOf("inList"), now))
    }

    @Test fun noCleanupFromAPartOfTheLibrary() {
        assertEquals(true, MetaRefreshLogic.wholeList(100, null))
        assertEquals(true, MetaRefreshLogic.wholeList(100, 100))
        assertEquals(false, MetaRefreshLogic.wholeList(100, 70_000))
        assertEquals(false, MetaRefreshLogic.wholeList(0, null))
    }

    @Test fun aTitleNeverFetchedIsNotPartOfTheRefresh() {
        assertEquals(emptyList<String>(), plan(list("a" to null, "b" to null)))
    }
}
