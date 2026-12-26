package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** T-580: work of the playlist store that outlives its screen, waits for a load, or is stored in the background. */
class StoreWorkLogicTest {
    private val store = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After fun after() = store.cancel()

    @Test
    fun onlyAReloadOfTheViewerOutlivesItsScreen() {
        assertTrue(StoreWorkLogic.viewerReload(save = false, skipNetworkWhenCached = false, startup = false, scheduled = false))
        assertFalse(StoreWorkLogic.viewerReload(save = true, skipNetworkWhenCached = false, startup = false, scheduled = false))
        assertFalse(StoreWorkLogic.viewerReload(save = false, skipNetworkWhenCached = true, startup = false, scheduled = false))
        assertFalse(StoreWorkLogic.viewerReload(save = false, skipNetworkWhenCached = false, startup = true, scheduled = false))
        assertFalse(StoreWorkLogic.viewerReload(save = false, skipNetworkWhenCached = false, startup = false, scheduled = true))
    }

    @Test
    fun theReloadGoesOnWhenItsScreenIsLeft() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val goOn = CompletableDeferred<Unit>()
        val done = CompletableDeferred<Boolean>()
        val screen = launch(Dispatchers.Default) { store.outlive { started.complete(Unit); goOn.await(); done.complete(true) } }
        started.await()
        screen.cancelAndJoin()
        goOn.complete(Unit)
        assertTrue(withTimeout(5_000) { done.await() })
    }

    @Test
    fun theCallerGetsTheResultAndACancelOfTheWork() = runBlocking {
        assertEquals(7, store.outlive { 7 })
        val stopped = runCatching { store.outlive { currentCoroutineContext().job.cancel(); kotlinx.coroutines.yield(); 1 } }
        assertTrue(stopped.exceptionOrNull() is CancellationException)
        assertEquals(8, store.outlive { 8 })
    }

    /** S10-13: the old loop ended after 60 tries, about 30 s; the load of a large playlist takes longer. */
    @Test
    fun aChoiceWaitsForTheEndOfALongLoad() = runBlocking {
        var tries = 0
        StoreWorkLogic.untilDone(pollMs = 0) { ++tries == 500 }
        assertEquals(500, tries)
    }

    @Test
    fun theWaitEndsWhenThePlaylistIsGone() = runBlocking {
        var tries = 0
        StoreWorkLogic.untilDone(pollMs = 0, wanted = { tries < 3 }) { tries++; false }
        assertEquals(3, tries)
    }

    @Test
    fun severalChangesInARowAreStoredOnceAndWithTheLastState() {
        val waiting = ArrayList<() -> Unit>()
        val stored = ArrayList<Int>()
        var state = 0
        val w = LatestWrite { waiting.add(it) }
        for (n in 1..5) { state = n; w.soon { stored.add(state) } }
        assertEquals(1, waiting.size)
        waiting.removeAt(0)()
        assertEquals(listOf(5), stored)
        state = 6; w.soon { stored.add(state) }
        waiting.removeAt(0)()
        assertEquals(listOf(5, 6), stored)
    }

    @Test
    fun aWriteThatMustBeDoneTakesTheWaitingOneAlong() {
        val waiting = ArrayList<() -> Unit>()
        val stored = ArrayList<Int>()
        var state = 1
        val w = LatestWrite { waiting.add(it) }
        w.soon { stored.add(state) }
        state = 2
        w.now { stored.add(state) }
        assertEquals(listOf(2), stored)
        waiting.removeAt(0)()
        assertEquals("the older write has nothing left to do", listOf(2), stored)
    }

    @Test
    fun aChangeDuringAWriteIsStoredAfterIt() {
        val pool = Executors.newFixedThreadPool(4)
        try {
            val inside = CountDownLatch(1)
            val goOn = CountDownLatch(1)
            val stored = java.util.concurrent.CopyOnWriteArrayList<Int>()
            val state = java.util.concurrent.atomic.AtomicInteger(1)
            val w = LatestWrite { pool.execute(it) }
            w.soon { val v = state.get(); inside.countDown(); goOn.await(5, TimeUnit.SECONDS); stored.add(v) }
            assertTrue(inside.await(5, TimeUnit.SECONDS))
            state.set(2)
            w.soon { stored.add(state.get()) }
            goOn.countDown()
            w.now { stored.add(state.get()) }
            assertEquals(2, stored.last())
            assertEquals(1, stored.first())
        } finally { pool.shutdownNow() }
    }

    @Test
    fun manyThreadsLeaveTheLastState() = runBlocking {
        val pool = Executors.newFixedThreadPool(4)
        try {
            val state = java.util.concurrent.atomic.AtomicInteger()
            val stored = java.util.concurrent.atomic.AtomicInteger()
            val w = LatestWrite { pool.execute(it) }
            List(4) { t -> async(Dispatchers.Default) { repeat(2_000) { n -> state.incrementAndGet(); if ((n + t) % 7 == 0) w.now { stored.set(state.get()) } else w.soon { stored.set(state.get()) } } } }
                .forEach { it.await() }
            w.now { stored.set(state.get()) }
            assertEquals(8_000, stored.get())
        } finally { pool.shutdownNow() }
    }
}
