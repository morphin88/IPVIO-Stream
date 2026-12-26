package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpgRequestLogicTest {
    @Test fun anEmptyAnswerIsHeldForTwoMinutes() {
        val m = EmptyAnswers<String>()
        m.empty("a", 1_000)
        assertTrue(m.skip("a", 1_000 + EmptyAnswers.EMPTY_MS - 1))
        assertFalse(m.skip("a", 1_000 + EmptyAnswers.EMPTY_MS))
        assertFalse(m.skip("never asked", 0))
        assertEquals(120_000L, EmptyAnswers.EMPTY_MS)
    }

    @Test fun clearForgetsAndAClockThatJumpsBackDoesNotHoldForLonger() {
        val m = EmptyAnswers<String>()
        m.empty("a", 10_000_000)
        assertFalse(m.skip("a", 1_000))
        m.empty("a", 1_000)
        m.clear()
        assertFalse(m.skip("a", 1_000))
    }

    @Test fun theOldestEntryGoesWhenFull() {
        val m = EmptyAnswers<Int>(max = 2)
        m.empty(1, 0); m.empty(2, 0); m.empty(3, 0)
        assertFalse(m.skip(1, 1))
        assertTrue(m.skip(3, 1))
    }

    @Test fun callersOfTheSameKeyShareOneQueryAndALaterCallAsksAgain() = runBlocking {
        val calls = SharedCalls<String, Int>(CoroutineScope(SupervisorJob()))
        val answer = CompletableDeferred<Int>()
        var asked = 0
        val a = async { calls.run("k") { asked++; answer.await() } }
        val b = async { calls.run("k") { asked++; answer.await() } }
        yield()
        answer.complete(7)
        assertEquals(7, a.await())
        assertEquals(7, b.await())
        assertEquals(1, asked)
        assertEquals(8, calls.run("k") { asked++; 8 })
        assertEquals(2, asked)
    }

    @Test fun theQueryIsCancelledOnlyWhenNobodyWaitsForIt() = runBlocking {
        val calls = SharedCalls<String, Int>(CoroutineScope(SupervisorJob()))
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val block: suspend () -> Int = {
            started.complete(Unit)
            try { awaitCancellation() } finally { cancelled.complete(Unit) }
        }
        val a: Job = async { calls.run("k", block) }
        val b: Job = async { calls.run("k", block) }
        started.await()
        a.cancelAndJoin()
        assertFalse(cancelled.isCompleted)
        b.cancelAndJoin()
        cancelled.await()
        assertEquals(1, calls.run("k") { 1 })
    }
}
