package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** T-566: only the latest guide load counts, and two never run at the same time. */
class OneRunTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val run = OneRun(scope)
    private fun CountDownLatch.reached() = await(10, TimeUnit.SECONDS)
    private fun CoroutineScope.job() = coroutineContext[Job]

    @After fun end() = scope.cancel()

    @Test fun aNewStartEndsABlockedRequestAndBeginsAfterIt() {
        val blocked = CountDownLatch(1); val cancelled = CountDownLatch(1); val second = CountDownLatch(1)
        var firstEnded = false
        run.launch {
            run.blocking(job(), { cancelled.countDown() }) { blocked.countDown(); cancelled.reached(); Thread.sleep(50); firstEnded = true }
        }
        assertTrue(blocked.reached())
        var endedBefore = false
        run.launch { endedBefore = firstEnded; second.countDown() }
        assertTrue("the request was cancelled", cancelled.count == 0L)
        assertTrue(second.reached())
        assertTrue("the second run waited for the first", endedBefore)
    }

    @Test fun manyStarts_neverTwoAtOnce_theLastOneRuns() {
        val inside = AtomicInteger(); val most = AtomicInteger(); val last = CountDownLatch(1)
        for (i in 1..200) run.launch {
            most.accumulateAndGet(inside.incrementAndGet(), ::maxOf)
            Thread.sleep(2)
            inside.decrementAndGet()
            if (i == 200) last.countDown()
        }
        assertTrue(last.reached())
        assertEquals(1, most.get())
    }

    @Test fun aRunThatWasEndedCommitsNothing() {
        val ready = CountDownLatch(1); val go = CountDownLatch(1); val done = CountDownLatch(1)
        var shown = "guide"
        var committed = true
        run.launch { ready.countDown(); go.reached(); committed = run.commit(job()) { shown = "old download" }; done.countDown() }
        assertTrue(ready.reached())
        assertTrue(run.busy)
        assertEquals("freed", run.stop { shown = "empty"; "freed" })
        assertFalse(run.busy)
        go.countDown()
        assertTrue(done.reached())
        assertFalse(committed)
        assertEquals("empty", shown)
    }

    @Test fun aRequestIsNotStartedAfterTheRunWasEnded() {
        val ready = CountDownLatch(1); val go = CountDownLatch(1); val done = CountDownLatch(1)
        var asked = false
        run.launch { ready.countDown(); go.reached(); run.blocking(job(), {}) { asked = true }; done.countDown() }
        assertTrue(ready.reached())
        run.stop { }
        go.countDown()
        assertTrue(done.reached())
        assertFalse(asked)
    }

    @Test fun aFailedRunLetsTheNextOneIn() {
        val next = CountDownLatch(1); val failed = CountDownLatch(1)
        val quiet = CoroutineScope(SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> failed.countDown() })
        val r = OneRun(quiet)
        r.launch { r.blocking(job(), {}) { throw OutOfMemoryError("test") } }
        assertTrue(failed.reached())
        r.launch { if (r.commit(job()) {}) next.countDown() }
        assertTrue(next.reached())
        quiet.cancel()
    }
}
