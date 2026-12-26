package com.ipvio.stream

import com.ipvio.stream.ClassifierLogic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassifierLogicTest {
    @Test
    fun titleWithoutEntryIsNew() {
        assertEquals(State.NEW, ClassifierLogic.state(hasMeta = false, missed = false, countriesEmpty = false))
    }

    @Test
    fun storedNotFoundIsNotSearchedAgain() {
        val s = ClassifierLogic.state(hasMeta = false, missed = true, countriesEmpty = false)
        assertEquals(State.NOT_FOUND, s)
        assertFalse(ClassifierLogic.needsWork(s))
    }

    @Test
    fun entryWithoutCountryIsWorkedOnInTheSamePass() {
        val s = ClassifierLogic.state(hasMeta = true, missed = false, countriesEmpty = true)
        assertEquals(State.NO_COUNTRY, s)
        assertTrue(ClassifierLogic.needsWork(s))
    }

    @Test
    fun finishedEntryNeedsNoRequest() {
        val s = ClassifierLogic.state(hasMeta = true, missed = false, countriesEmpty = false)
        assertEquals(State.DONE, s)
        assertFalse(ClassifierLogic.needsWork(s))
    }

    @Test
    fun unchangedListHasNothingToDo() {
        val states = List(10_725) { State.DONE } + List(28) { State.NOT_FOUND }
        assertTrue(states.none { ClassifierLogic.needsWork(it) })
    }

    @Test
    fun countsAddUp() {
        val c = ClassifierLogic.counts(listOf(State.NEW, State.DONE, State.DONE, State.NO_COUNTRY, State.NOT_FOUND))
        assertEquals(ClassifierLogic.Counts(total = 5, done = 2, noCountry = 1, notFound = 1, new = 1), c)
    }

    @Test
    fun lineNamesEveryCountAndTheRequests() {
        val c = ClassifierLogic.Counts(total = 10, done = 7, noCountry = 1, notFound = 1, new = 1)
        assertEquals(
            "Genre detection end: 10 titles, 7 done, 1 without genres, 1 without country, 1 not found, 3 TMDB requests, 12 s",
            ClassifierLogic.line("end", c, requests = 3, ms = 12_400)
        )
        assertEquals(
            "Genre detection start: 10 titles, 7 done, 1 without genres, 1 without country, 1 not found",
            ClassifierLogic.line("start", c)
        )
    }

    // T-291b: detection target above the limit
    private data class T(val id: String, val added: Long, val series: Boolean)

    private fun target(items: List<T>, total: Int?, limit: Int, refs: Set<String> = emptySet()) =
        ClassifierLogic.target(items, total, 60_000, limit, refs, { it.id }, { it.added }, { if (it.series) 0 else 1 })

    private val list = (1..20).map { T("m$it", it.toLong(), false) } + (1..10).map { T("s$it", it.toLong() * 2, true) }

    @Test
    fun listUpToTheLimitKeepsEveryTitleUnchanged() {
        assertEquals(list, target(list, 60_000, 5))
        assertEquals(list, target(list, null, 5))
        assertFalse(ClassifierLogic.bounded(60_000, 60_000))
        assertTrue(ClassifierLogic.bounded(60_001, 60_000))
    }

    @Test
    fun largeListGetsTheNewestTitlesNewestFirstSeriesBeforeMovies() {
        val t = target(list, 220_000, 4)
        assertEquals(4, t.size)
        // newest four of all: m20 (20), s10 (20), m19 (19), m18 (18, ties s9: list order); series come first, newest first inside each kind
        assertEquals(listOf("s10", "m20", "m19", "m18"), t.map { it.id })
    }

    @Test
    fun userTitlesComeOnTopOfTheLimit() {
        val t = target(list, 220_000, 3, setOf("m1", "s1"))
        assertEquals(5, t.size)
        assertTrue(t.any { it.id == "m1" } && t.any { it.id == "s1" })
        val movies = t.filter { !it.series }
        assertEquals(movies.map { it.added }.sortedDescending(), movies.map { it.added })
    }

    @Test
    fun unknownDatesComeLastAndOrderIsStable() {
        val items = listOf(T("a", 0, false), T("b", 5, false), T("c", 0, false), T("d", 5, false))
        assertEquals(listOf("b", "d", "a"), target(items, 100_000, 3).map { it.id })
    }

    @Test
    fun targetNeverExceedsLimitPlusReferences() {
        val big = (1..10_000).map { T("x$it", it.toLong(), it % 3 == 0) }
        val t = target(big, 220_000, ClassifierLogic.GENRE_TARGET, setOf("x1", "x2"))
        assertTrue(t.size <= ClassifierLogic.GENRE_TARGET + 2)
        assertEquals(setOf("x1", "x2"), t.map { it.id }.toSet().intersect(setOf("x1", "x2")))
    }

    @Test
    fun targetLineHasNumbersOnly() {
        assertEquals("Genre detection target: 6000 of 220394 titles, 123 TMDB requests so far", ClassifierLogic.targetLine(220_394, 6_000, 123))
    }

    @Test fun withoutAFailedRequestTheWholeBatchCounts() {
        val step = ClassifierLogic.settle(listOf("a", "b", "c"), requestFailed = false) { it == "b" }
        assertEquals(3, step.finished)
        assertEquals(emptyList<String>(), step.retry)
    }

    @Test fun withAFailedRequestOnlyAnsweredTitlesCountAndTheOthersAreRetried() {
        val step = ClassifierLogic.settle(listOf("a", "b", "c"), requestFailed = true) { it != "a" }
        assertEquals(1, step.finished)
        assertEquals(listOf("b", "c"), step.retry)
    }

    @Test fun theWaitDoublesUpToFiveMinutes() {
        assertEquals(listOf(5_000L, 10_000L, 20_000L, 40_000L, 80_000L), (1..5).map { ClassifierLogic.retryDelayMs(it) })
        assertEquals(300_000L, ClassifierLogic.retryDelayMs(10))
    }

    @Test fun whichAnswersAreWorthAnotherTry() {
        assertEquals(listOf(true, true, true), listOf(429, 500, 503).map { ClassifierLogic.transientStatus(it) })
        assertEquals(listOf(false, false, false), listOf(200, 401, 404).map { ClassifierLogic.transientStatus(it) })
        assertEquals(true, ClassifierLogic.keyRejected(401))
        assertEquals(false, ClassifierLogic.keyRejected(404))
    }

    @Test fun theIndexIsSavedEvery500TitlesButNotWithinAMinute() {
        assertEquals(false, ClassifierLogic.saveDue(499, 120_000))
        assertEquals(false, ClassifierLogic.saveDue(500, 59_999))
        assertEquals(true, ClassifierLogic.saveDue(500, 60_000))
    }
}
