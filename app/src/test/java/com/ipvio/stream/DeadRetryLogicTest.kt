package com.ipvio.stream

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-684: which marked channels are tried again, what ends a run, and that a failed try changes nothing. */
class DeadRetryLogicTest {
    private val day = 24 * 60 * 60 * 1000L
    private val now = 100 * day

    private fun url(n: Int) = "http://tv.example/live/u/p/$n.ts"
    private fun channels(n: Int) = (1..n).map { DeadRetryLogic.Channel(url(it).hashCode(), url(it)) }

    private fun pick(failed: Map<Int, Long>, tried: Map<Int, Long> = emptyMap(), live: List<String> = (1..5).map(::url), max: Int = 20) =
        DeadRetryLogic.candidates(live.asSequence(), failed, tried, now, max) { true }.map { it.url }

    @Test fun onlyMarkedChannelsOfTheListAWeekAfterTheLastFailureOrTry() {
        val failed = mapOf(
            url(1).hashCode() to now - 8 * day, url(2).hashCode() to now - 6 * day, url(3).hashCode() to now - 30 * day,
            url(9).hashCode() to now - 30 * day,   // marked, but not a channel of the loaded list
        )
        assertEquals(listOf(url(3), url(1)), pick(failed))
        // tried two days ago: waits, although the failure is old
        assertEquals(listOf(url(1)), pick(failed, mapOf(url(3).hashCode() to now - 2 * day)))
    }

    @Test fun aChannelListedTwiceIsTriedOnceAndARunIsCapped() {
        val failed = (1..30).associate { url(it).hashCode() to now - (8 + it) * day }
        val live = (1..30).map(::url) + (1..30).map(::url)
        val got = pick(failed, live = live, max = DeadRetryLogic.MAX_PER_RUN)
        assertEquals(20, got.size)
        assertEquals(got.size, got.toSet().size)
        assertEquals(url(30), got.first())   // waiting longest
    }

    @Test fun aClockFarAheadOnceDoesNotBlockForGood() {
        assertTrue(DeadRetryLogic.due(now + 400 * day, now))
        assertFalse(DeadRetryLogic.due(now + day, now))
    }

    private class Run(val revived: MutableList<String> = mutableListOf(), val tried: MutableList<String> = mutableListOf(), var result: DeadRetryLogic.Result? = null)

    private fun run(n: Int, blockedAfter: Int = Int.MAX_VALUE, probe: (Int) -> DeadRetryLogic.Answer): Run = runBlocking {
        val r = Run()
        var probes = 0
        r.result = DeadRetryLogic.run(
            channels(n), blocked = { probes >= blockedAfter }, probe = { probe(++probes) },
            revive = { r.revived.add(it.url) }, tried = { r.tried.add(it.url) }, gapMs = 0,
        )
        r
    }

    private fun alive() = DeadRetryLogic.Answer(true, 200)
    private fun status(code: Int) = DeadRetryLogic.Answer(false, code)

    @Test fun onlyAChannelThatAnswersIsReleased() {
        val r = run(3) { if (it == 2) alive() else status(404) }
        assertEquals(listOf(url(2)), r.revived)
        assertEquals(3, r.tried.size)
        assertEquals(DeadRetryLogic.End.DONE, r.result!!.end)
    }

    @Test fun serverErrorsGoOn() {
        val r = run(5) { status(503) }
        assertEquals(5, r.result!!.tried)
        assertTrue(r.revived.isEmpty())
    }

    @Test fun aRequestLimitEndsTheRunAtOnce() {
        for (code in listOf(429, 458, 509)) {
            val r = run(5) { status(code) }
            assertEquals(1, r.result!!.tried)
            assertEquals(DeadRetryLogic.End.REFUSED, r.result!!.end)
        }
    }

    @Test fun refusedOrUnansweredThreeTimesInARowEndsTheRun() {
        for (code in listOf(0, 401, 403)) assertEquals(3, run(8) { status(code) }.result!!.tried)
        assertEquals(8, run(8) { if (it % 3 == 0) status(404) else status(403) }.result!!.tried)
    }

    @Test fun playbackStopsTheRunAndTheStoppedTryIsNotRemembered() {
        // something starts while the second try runs: its failure says nothing
        val r = run(5, blockedAfter = 2) { status(404) }
        assertEquals(DeadRetryLogic.End.INTERRUPTED, r.result!!.end)
        assertEquals(listOf(url(1)), r.tried)
        val cancelled = run(5) { if (it == 2) throw DeadRetryLogic.Interrupted() else status(404) }
        assertEquals(listOf(url(1)), cancelled.tried)
        assertEquals(DeadRetryLogic.End.INTERRUPTED, cancelled.result!!.end)
    }

    @Test fun nothingIsAskedWhileTheAccountIsInUseOrOffline() {
        val r = run(5, blockedAfter = 0) { throw AssertionError("asked") }
        assertEquals(0, r.result!!.tried)
        assertTrue(r.tried.isEmpty())
    }
}
