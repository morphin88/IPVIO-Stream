package com.ipvio.stream

import com.ipvio.stream.LoadLockLogic.Caller
import com.ipvio.stream.LoadLockLogic.Owner
import com.ipvio.stream.LoadLockLogic.Step
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** T-548 (#367): who gets the load lock, who gives way and who is refused. */
class LoadLockLogicTest {
    private val yielding = listOf(Owner.SILENT_WAIT, Owner.MIGRATION, Owner.BACKGROUND)

    // ---- rules ----

    @Test fun workNobodyWaitsForStopsForEverybody() {
        for (o in yielding) for (c in Caller.entries) assertEquals("$o, $c", Step.STOP, LoadLockLogic.step(o, c))
    }
    @Test fun aRealLoadIsNotStoppedForAnotherAction() = assertEquals(Step.LEAVE, LoadLockLogic.step(Owner.LOAD, Caller.VIEWER))
    @Test fun theStartWaitsForARealLoadInsteadOfGivingUp() = assertEquals(Step.WAIT, LoadLockLogic.step(Owner.LOAD, Caller.START))
    @Test fun deletingAPlaylistStopsItsOwnLoad() = assertEquals(Step.STOP, LoadLockLogic.step(Owner.LOAD, Caller.REMOVAL))
    @Test fun aShortStepOrAChangeOfHandsIsWaitedFor() {
        for (c in Caller.entries) {
            assertEquals(Step.WAIT, LoadLockLogic.step(Owner.SHORT, c))
            assertEquals(Step.WAIT, LoadLockLogic.step(null, c))
        }
    }

    // ---- the lock ----

    @Test fun onlyARealLoadCountsAsBusy() {
        for (o in Owner.entries) {
            val l = LoadLock()
            assertFalse(l.busy)
            assertTrue(l.tryTake(o))
            assertTrue(l.isLocked)
            assertEquals("$o", o == Owner.LOAD, l.busy)
            l.give()
            assertFalse(l.isLocked)
            assertNull(l.hold)
        }
    }

    @Test fun theSilentRefreshIsBusyOnlyWhileItWorks() {
        val l = LoadLock()
        l.tryTake(Owner.LOAD, "a")
        val h = l.hold
        l.become(Owner.SILENT_WAIT)
        assertFalse(l.busy)
        l.become(Owner.LOAD)
        assertTrue(l.busy)
        assertSame("still the same holder", h, l.hold)
        assertEquals("a", l.hold?.url)
    }

    @Test fun aFreeLockIsTakenWithoutSuspending() = runBlocking {
        val l = LoadLock()
        var got = false
        // UNDISPATCHED runs up to the first suspension: with a free lock the whole body runs
        val j = launch(start = CoroutineStart.UNDISPATCHED) { got = l.take(Owner.LOAD) { }; l.give() }
        assertTrue(got)
        assertTrue(j.isCompleted)
    }

    @Test fun aSecondActionIsRefusedDuringARealLoad() = runBlocking {
        val l = LoadLock()
        l.tryTake(Owner.LOAD)
        var asked = 0
        assertFalse(l.take(Owner.LOAD) { asked++ })
        assertEquals("a real load is never asked to stop", 0, asked)
    }

    /** S2-01: the hourly job refreshes the stored copy when the app is opened. */
    @Test fun theStartGetsTheLockFromABackgroundRefresh() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            val held = AtomicBoolean()
            val stopped = AtomicBoolean()
            val refresh = launch(Dispatchers.Default) { background(l, held) { stopped.set(true) } }
            while (!held.get()) delay(1)
            assertTrue(l.take(Owner.LOAD, caller = { Caller.START }) { it.job?.cancel() })
            assertTrue(stopped.get())
            assertEquals(Owner.LOAD, l.hold?.owner)
            l.give()
            refresh.join()
        }
    }

    /** S2-01: the job goes through its playlists one after the other; the next one must not take the lock from under the start. */
    @Test fun backgroundWorkDoesNotStartWhileSomebodyWaits() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            l.tryTake(Owner.SHORT)
            val start = async { l.take(Owner.LOAD, caller = { Caller.START }) { } }
            delay(20)
            l.give()
            assertFalse("the lock is free, but the start waits for it", l.tryTake(Owner.BACKGROUND))
            assertTrue(start.await())
            l.give()
            assertTrue(l.tryTake(Owner.BACKGROUND))
        }
    }

    @Test fun theStartWaitsForALoadAndThenRuns() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            l.tryTake(Owner.LOAD)
            val start = async { l.take(Owner.LOAD, caller = { Caller.START }) { throw AssertionError("a real load is not stopped") } }
            delay(30)
            assertFalse(start.isCompleted)
            l.give()
            assertTrue(start.await())
        }
    }

    @Test fun theStartLeavesWhenTheOtherLoadShowsAList() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            l.tryTake(Owner.LOAD)
            var shown = false
            val start = async { l.take(Owner.LOAD, caller = { if (shown) Caller.VIEWER else Caller.START }) { } }
            delay(20)
            shown = true
            assertFalse(start.await())
        }
    }

    @Test fun aRemovalStopsOnlyTheLoadOfItsPlaylist() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            val held = AtomicBoolean()
            fun caller(url: String): (LoadLock.Hold?) -> Caller = { if (it?.url == url) Caller.REMOVAL else Caller.VIEWER }
            val load = launch(Dispatchers.Default) { background(l, held, Owner.LOAD, "a") { } }
            while (!held.get()) delay(1)
            assertFalse(l.take(Owner.LOAD, "b", caller("b")) { it.job?.cancel() })
            assertTrue(load.isActive)
            assertTrue(l.take(Owner.LOAD, "a", caller("a")) { it.job?.cancel() })
            load.join()
            assertTrue(load.isCancelled)
        }
    }

    /** The holder that is asked to stop may be gone already: its job is cancelled, never the job of the next holder. */
    @Test fun stoppingReachesOnlyTheHolderThatWasSeen() {
        val l = LoadLock()
        val first = Job(); val second = Job()
        l.tryTake(Owner.BACKGROUND); l.hold?.job = first
        val seen = l.hold!!
        l.give()
        l.tryTake(Owner.LOAD); l.hold?.job = second
        seen.job?.cancel()
        assertTrue(first.isCancelled)
        assertTrue(second.isActive)
    }

    @Test fun aCancelledWaitLeavesTheLockUsable() = runBlocking {
        withTimeout(10_000) {
            val l = LoadLock(5)
            l.tryTake(Owner.SHORT)
            val w = launch { l.take(Owner.LOAD) { } }
            delay(20)
            w.cancelAndJoin()
            l.give()
            assertTrue("nobody counts as waiting any more", l.tryTake(Owner.BACKGROUND))
        }
    }

    /** Many viewers and many background jobs on several threads: one owner at any time, and every viewer that waits gets its turn. */
    @Test fun oneOwnerAtAnyTime() = runBlocking {
        withTimeout(60_000) {
            val l = LoadLock(1)
            val inside = AtomicInteger()
            val most = AtomicInteger()
            val served = AtomicInteger()
            val jobs = List(4) {
                launch(Dispatchers.Default) {
                    while (isActive) {
                        if (l.tryTake(Owner.BACKGROUND)) {
                            try {
                                most.accumulateAndGet(inside.incrementAndGet(), ::maxOf)
                                // stops only when it is asked, like a download that checks between two chunks
                                val h = l.hold!!
                                h.job = Job()
                                while (isActive && h.job!!.isActive) delay(1)
                            } finally { inside.decrementAndGet(); l.give() }
                        }
                        delay(1)
                    }
                }
            }
            List(8) {
                async(Dispatchers.Default) {
                    repeat(40) {
                        assertTrue(l.take(Owner.LOAD, caller = { Caller.START }) { h -> h.job?.cancel() })
                        most.accumulateAndGet(inside.incrementAndGet(), ::maxOf)
                        delay(1)
                        inside.decrementAndGet()
                        l.give()
                        served.incrementAndGet()
                    }
                }
            }.awaitAll()
            jobs.forEach { it.cancelAndJoin() }
            assertEquals(1, most.get())
            assertEquals(320, served.get())
            assertFalse(l.isLocked)
        }
    }

    /** Holds the lock until its job is cancelled, like `refreshCacheOnly`. */
    private suspend fun background(l: LoadLock, held: AtomicBoolean, owner: Owner = Owner.BACKGROUND, url: String? = null, onStop: () -> Unit) {
        assertTrue(l.tryTake(owner, url))
        try {
            l.hold?.job = currentCoroutineContext()[Job]
            held.set(true)
            while (true) delay(5)
        } finally { onStop(); l.give() }
    }
}
