package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XtreamWorkersLogicTest {
    @Test fun maxConnectionsFromTextAndNumber() {
        assertEquals(2, XtreamWorkersLogic.parseMaxConnections("2"))
        assertEquals(2, XtreamWorkersLogic.parseMaxConnections(" 2 "))
        assertEquals(2, XtreamWorkersLogic.parseMaxConnections(2))
        assertEquals(2, XtreamWorkersLogic.parseMaxConnections(2.0))
        assertEquals(5, XtreamWorkersLogic.parseMaxConnections("5"))
    }

    @Test fun maxConnectionsUnknownIsZero() {
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections(null))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections(""))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections("null"))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections("abc"))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections("0"))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections(-3))
        assertEquals(0, XtreamWorkersLogic.parseMaxConnections(Double.NaN))
    }

    @Test fun workersFollowTheLimitClampedToOneToThree() {
        assertEquals(1, XtreamWorkersLogic.workers(1))
        assertEquals(2, XtreamWorkersLogic.workers(2))
        assertEquals(3, XtreamWorkersLogic.workers(3))
        assertEquals(3, XtreamWorkersLogic.workers(10))
        assertEquals(3, XtreamWorkersLogic.workers(10_000))
    }

    @Test fun unknownLimitUsesThreeWorkers() {
        assertEquals(3, XtreamWorkersLogic.workers(0))
        assertEquals(3, XtreamWorkersLogic.workers(XtreamWorkersLogic.parseMaxConnections(null)))
    }

    @Test fun failedCategoryIsAskedAgainAtMostTwice() {
        assertTrue(XtreamWorkersLogic.retry(1, 0))
        assertTrue(XtreamWorkersLogic.retry(2, 0))
        assertFalse(XtreamWorkersLogic.retry(3, 0))
        assertFalse(XtreamWorkersLogic.retry(0, 0))
    }

    @Test fun noRetryAfterEntriesArrived() {
        assertFalse(XtreamWorkersLogic.retry(1, 1))
    }

    @Test fun backoffGrows() {
        assertTrue(XtreamWorkersLogic.backoffMs(2) > XtreamWorkersLogic.backoffMs(1))
    }

    @Test fun roundNeverExceedsWorkersOrCategoriesLeft() {
        assertEquals(1, XtreamWorkersLogic.round(1, 10))
        assertEquals(3, XtreamWorkersLogic.round(3, 10))
        assertEquals(2, XtreamWorkersLogic.round(3, 2))
        assertEquals(0, XtreamWorkersLogic.round(3, 0))
        assertEquals(1, XtreamWorkersLogic.round(0, 5))
    }

    @Test fun noteHasNumbersOnly() {
        assertEquals("Xtream: 1 parallel requests, max_connections 1, 0 refused or repeated", XtreamWorkersLogic.note(1, 1, 0))
        assertTrue(XtreamWorkersLogic.note(3, 0, 2).contains("max_connections unknown"))
    }

    @Test fun withPermit_neverMoreThanTheGateAllows() {
        val gate = java.util.concurrent.Semaphore(2, true)
        val now = java.util.concurrent.atomic.AtomicInteger()
        val most = java.util.concurrent.atomic.AtomicInteger()
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        val done = (1..30).map {
            pool.submit<Int> {
                XtreamWorkersLogic.withPermit(gate) {
                    val n = now.incrementAndGet()
                    most.accumulateAndGet(n) { a, b -> maxOf(a, b) }
                    Thread.sleep(2)
                    now.decrementAndGet()
                }
            }
        }
        done.forEach { it.get() }
        pool.shutdownNow()
        assertTrue("most=${most.get()}", most.get() in 1..2)
        assertEquals(2, gate.availablePermits())
    }

    @Test fun withPermit_releasesAfterAnError() {
        val gate = java.util.concurrent.Semaphore(1)
        try {
            XtreamWorkersLogic.withPermit(gate) { throw IllegalStateException("x") }
            org.junit.Assert.fail("expected the error")
        } catch (e: IllegalStateException) {
            // passed on
        }
        assertEquals(1, gate.availablePermits())
    }

    @Test fun withPermit_noGateRunsAtOnce() {
        assertEquals(7, XtreamWorkersLogic.withPermit(null) { 7 })
    }

    @Test fun retry_permanentAnswersAreNotAskedAgain() {
        for (code in listOf(401, 403, 404, 410, 451)) {
            assertFalse("code=$code", XtreamWorkersLogic.retry(1, 0, code))
        }
    }

    @Test fun retry_otherAnswersStayRetried() {
        for (code in listOf(0, 429, 458, 500, 502, 503, 509, 512, 884, 885)) {
            assertTrue("code=$code", XtreamWorkersLogic.retry(1, 0, code))
            assertTrue("code=$code", XtreamWorkersLogic.retry(2, 0, code))
            assertFalse("code=$code", XtreamWorkersLogic.retry(3, 0, code))
        }
    }

    @Test fun retry_stillNotAfterEntriesArrived() {
        assertFalse(XtreamWorkersLogic.retry(1, 5, 503))
    }
}
