package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-498 (H9): the Home rows are not computed again and again while the smart collections load. */
class SmartCatRefreshLogicTest {

    /** The load of the diagnostics log: 1156 pages in 515 s. Returns the times of the steps the screens take over, the end included. */
    private fun load(pages: Int = 1156, ms: Long = 515_000L): List<Long> {
        val steps = SmartCatRefreshLogic.Steps(SmartCatFetchLogic.PAGES_PER_STEP)
        val out = ArrayList<Long>()
        for (p in 1..pages) { val now = ms * p / pages; if (steps.item(now)) out.add(now) }
        out.add(ms)
        return out
    }

    @Test fun aLoadOf1156PagesIsTakenOverSixTimesInsteadOfThirty() {
        assertEquals(29, 1156 / SmartCatFetchLogic.PAGES_PER_STEP + 1)   // before: every 40 pages and once at the end
        assertEquals(6, load().size)
    }

    @Test fun theFirstRowsComeAsFastAsBeforeAndTheEndIsExact() {
        val t = load()
        assertEquals(515_000L * SmartCatFetchLogic.PAGES_PER_STEP / 1156, t.first())
        assertEquals(515_000L, t.last())
        val gaps = t.dropLast(1).zipWithNext { a, b -> b - a }
        gaps.forEachIndexed { i, g -> assertTrue("gap $i = $g", g >= SmartCatRefreshLogic.GAPS_MS[i]) }
    }

    @Test fun aFastLoadStillNeedsEnoughPagesAndASlowOneDoesNotRunTooOften() {
        assertEquals(2, load(ms = 20_000L).size)     // done before the first gap is over: the first step and the end
        assertTrue(load(ms = 3_600_000L).size <= 18)   // one hour: at most one step every 4 minutes
        assertEquals(1, load(pages = 39).size)
    }

    @Test fun databaseListsAreComputedOnceWhileTheirInputsStayTheSame() {
        // Before: once for every step. The Top lists read nothing of the collections, so their inputs do not change.
        val memo = SmartCatRefreshLogic.Memo<Int>()
        var runs = 0
        repeat(load().size) { memo.get(listOf("playlist", 2328, setOf("a"))) { ++runs } }
        assertEquals(1, runs)
        memo.get(listOf("playlist", 2400, setOf("a"))) { ++runs }
        assertEquals(2, runs)
    }

    @Test fun rowsAreOnlyComputedWhereTheyAreSeen() {
        for (tab in listOf(MenuLogic.HOME, 1, MenuLogic.SERIES, MenuLogic.ANIME, MenuLogic.KIDS)) {
            assertTrue(SmartCatRefreshLogic.shows(tab, hidden = false))
            assertFalse(SmartCatRefreshLogic.shows(tab, hidden = true))
        }
        for (tab in listOf(3, MenuLogic.SPORT, MenuLogic.SETTINGS, MenuLogic.ARCHIVE, MenuLogic.EPG))
            assertFalse(SmartCatRefreshLogic.shows(tab, hidden = false))
    }

    @Test fun theFirstResultIsAlwaysComputed() {
        assertTrue(SmartCatRefreshLogic.mayBuild(shown = false, haveResult = false))
        assertFalse(SmartCatRefreshLogic.mayBuild(shown = false, haveResult = true))
        assertTrue(SmartCatRefreshLogic.mayBuild(shown = true, haveResult = true))
    }

    @Test fun titlesOfAnIdAreReadOnceAndTheResultIsTheSameAsReadingAllAtOnce() {
        val playlist = mapOf(1 to listOf("a", "a2"), 3 to listOf("c"), 4 to listOf("d"))
        val asked = ArrayList<Set<Int>>()
        val load = { ids: Set<Int> -> asked.add(ids); playlist.filterKeys { it in ids } }
        val byId = SmartCatRefreshLogic.ById<String>()
        assertEquals(mapOf(1 to listOf("a", "a2")), byId.get(setOf(1, 2), load))
        assertEquals(playlist, byId.get(setOf(1, 2, 3, 4), load))
        assertEquals(playlist, byId.get(setOf(1, 2, 3, 4), load))
        assertEquals(listOf(setOf(1, 2), setOf(3, 4)), asked)
    }
}
