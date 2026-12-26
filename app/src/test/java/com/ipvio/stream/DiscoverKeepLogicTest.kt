package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-585: the pool of Discover is really given back when Discover is left. */
class DiscoverKeepLogicTest {
    private fun keep() = DiscoverKeep<Int, List<String>>(CoroutineScope(SupervisorJob() + Dispatchers.Default)) { built, now -> built == now }
    private fun test(block: suspend CoroutineScope.() -> Unit) = runBlocking { withTimeout(10_000) { block() } }
    private suspend fun DiscoverKeep<Int, List<String>>.untilDone() { while (holds) kotlinx.coroutines.delay(5) }

    @Test fun aKeptPoolIsUsedAgainAndGoesWithRelease() = test {
        val k = keep(); var builds = 0
        suspend fun ask(now: Int) = k.get(k.visit(), now) { keep -> builds++; listOf("p$now").also { keep(now, it) } }
        assertEquals(listOf("p1"), ask(1))
        assertEquals(listOf("p1"), ask(1))
        assertEquals(1, builds)
        assertEquals(listOf("p2"), ask(2))   // other playlist or filters
        assertEquals(2, builds)
        k.release()
        k.untilDone()   // before T-585 the finished build still held the pool
        assertFalse(k.holds)
        assertEquals(listOf("p2"), ask(2))
        assertEquals(3, builds)
    }

    @Test fun aBuildThatEndsAfterTheReleaseIsNotKept() = test {
        val k = keep(); val go = CompletableDeferred<Unit>(); val started = CompletableDeferred<Unit>()
        val r = async { k.get(k.visit(), 1) { keep -> started.complete(Unit); go.await(); listOf("p").also { keep(1, it) } } }
        started.await()
        k.release()
        go.complete(Unit)
        assertEquals("whoever waits still gets it", listOf("p"), r.await())
        k.untilDone()
        assertFalse(k.holds)
    }

    @Test fun aNewVisitJoinsTheRunningBuildAndKeepsIt() = test {
        val k = keep(); val go = CompletableDeferred<Unit>(); val started = CompletableDeferred<Unit>(); var builds = 0
        val build: suspend ((Int, List<String>) -> Unit) -> List<String>? = { keep -> builds++; started.complete(Unit); go.await(); listOf("p").also { keep(1, it) } }
        val a = async { k.get(k.visit(), 1, build) }
        started.await()
        k.release()
        val b = async { k.get(k.visit(), 1, build) }
        kotlinx.coroutines.yield()
        kotlinx.coroutines.delay(50)
        go.complete(Unit)
        assertEquals(listOf("p"), a.await()); assertEquals(listOf("p"), b.await())
        assertEquals(1, builds)
        assertEquals(listOf("p"), k.get(k.visit(), 1) { error("must not build again") })
    }

    @Test fun aRequestFromBeforeTheReleaseDoesNotKeep() = test {
        val k = keep()
        val visit = k.visit()   // the request started, then Discover was left before the build began
        k.release()
        assertEquals(listOf("p"), k.get(visit, 1) { keep -> listOf("p").also { keep(1, it) } })
        k.untilDone()
        assertFalse(k.holds)
    }

    @Test fun aTopUpThatEndsAfterTheReleaseIsNotKept() = test {
        val k = keep()
        k.get(k.visit(), 1) { keep -> listOf("p").also { keep(1, it) } }
        k.update { it + "runtime" }
        assertEquals(listOf("p", "runtime"), k.get(k.visit(), 1) { null })
        k.update { k.release(); it + "late" }
        k.untilDone()
        assertFalse(k.holds)
        k.update { error("nothing to change") }
    }

    @Test fun aFailedOrEmptyBuildLeavesNothingBehind() = test {
        val k = keep()
        assertTrue(runCatching { k.get(k.visit(), 1) { error("broken") } }.isFailure)
        assertEquals(null, k.get(k.visit(), 1) { null })
        k.untilDone()
        assertEquals(listOf("p"), k.get(k.visit(), 1) { keep -> listOf("p").also { keep(1, it) } })
    }

    @Test fun stopEndsTheRunningBuild() = test {
        val k = keep(); val started = CompletableDeferred<Unit>()
        val r = async { runCatching { k.get(k.visit(), 1) { started.complete(Unit); kotlinx.coroutines.awaitCancellation() } } }
        started.await()
        k.stop()
        assertTrue(r.await().isFailure)
        assertFalse(k.holds)
    }
}
