package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** T-578: one build at a time, work only for what is on the screen, caches of the shown list only. */
class HomeWorkLogicTest {
    private fun <T> test(block: suspend kotlinx.coroutines.CoroutineScope.() -> T): T = runBlocking { withTimeout(10_000) { block() } }

    @Test fun aCancelledBuildEndsAtItsNextStepAndTheNextOneWaitsForThat() = test {
        val gate = HomeWorkLogic.OneAtATime()
        val running = AtomicInteger(); val most = AtomicInteger(); val parts = AtomicInteger()
        val inFirst = CompletableDeferred<Unit>(); val goOn = CountDownLatch(1)
        val old = launch {
            withContext(Dispatchers.Default) {
                gate.run { step ->
                    most.accumulateAndGet(running.incrementAndGet(), ::maxOf)
                    try {
                        parts.incrementAndGet(); inFirst.complete(Unit)
                        goOn.await(5, TimeUnit.SECONDS)   // blocking work: a cancel alone does not stop it
                        step()
                        parts.incrementAndGet()
                    } finally { running.decrementAndGet() }
                }
            }
        }
        inFirst.await()
        old.cancel()
        val new = async(Dispatchers.Default) {
            gate.run { step -> most.accumulateAndGet(running.incrementAndGet(), ::maxOf); step(); running.decrementAndGet(); "new" }
        }
        Thread.sleep(50)
        assertFalse(new.isCompleted)
        goOn.countDown()
        assertEquals("new", new.await())
        old.join()
        assertEquals("one build at a time", 1, most.get())
        assertEquals("the rest of the old build is left out", 1, parts.get())
    }

    @Test fun aFailedBuildLetsTheNextOneRun() = test {
        val gate = HomeWorkLogic.OneAtATime()
        assertTrue(runCatching { gate.run<Unit> { error("broken") } }.isFailure)
        assertEquals(1, gate.run { 1 })
    }

    /** Runs a kept build, cancels its caller in the middle, asks again with [next] and returns how often a build ran to its end. */
    private fun keptEnds(next: String): Int = test {
        val gate = HomeWorkLogic.OneAtATime()
        val ends = AtomicInteger(); var kept: String? = null
        val inFirst = CompletableDeferred<Unit>(); val goOn = CountDownLatch(1)
        suspend fun ask(inputs: String, hold: Boolean): String = withContext(Dispatchers.Default) {
            gate.runKept(inputs) { step ->
                kept?.takeIf { it == inputs } ?: run {
                    if (hold) { inFirst.complete(Unit); goOn.await(5, TimeUnit.SECONDS) }
                    step()
                    ends.incrementAndGet()
                    inputs.also { kept = it }
                }
            }
        }
        val old = launch { ask("a", hold = true) }
        inFirst.await()
        old.cancel()
        val new = async { ask(next, hold = false) }
        kotlinx.coroutines.delay(50)
        goOn.countDown()
        assertEquals(next, new.await())
        old.cancelAndJoin()
        ends.get()
    }

    @Test fun aKeptBuildOfTheSameInputsIsUsedAndOneOfOtherInputsIsStopped() {
        assertEquals("the second caller takes the result of the first build", 1, keptEnds("a"))
        assertEquals("the first build is stopped", 1, keptEnds("b"))
    }

    @Test fun progressWaitsUntilTheRowsAreSeenAndNoKeyIsPressed() = test {
        // Seen, but left again while waiting for calm: nothing is taken over; then seen until calm
        val seen = ArrayDeque(listOf(false, false, true))
        val log = ArrayList<String>()
        HomeWorkLogic.seenAndCalm({ seen.removeFirst() }, { log += "seen" }, { log += "calm" })
        assertEquals(listOf("seen", "calm", "seen", "calm", "seen", "calm"), log)
        assertTrue(seen.isEmpty())
    }

    @Test fun theBigPictureIsLookedUpOnlyWhereItIsShown() {
        val with = (0 until MenuLogic.COUNT).filter { HomeWorkLogic.hasBigPicture(it) }.toSet()
        assertEquals(setOf(MenuLogic.HOME, 1, MenuLogic.SERIES, MenuLogic.ANIME, MenuLogic.KIDS), with)
        assertFalse(HomeWorkLogic.hasBigPicture(HomeSnapshotLogic.LIVE_TAB))
        assertFalse(HomeWorkLogic.hasBigPicture(MenuLogic.SETTINGS))
        assertFalse(HomeWorkLogic.hasBigPicture(MenuLogic.FAVS))
    }

    @Test fun filteredListsBelongToTheShownListOnly() {
        val cache = HomeWorkLogic.ListCache<String, List<Int>>(2)
        val list = List(1_000) { it }
        val even = cache.get(list, "even") { list.filter { it % 2 == 0 } }
        assertSame(even, cache.get(list, "even") { error("kept") })
        cache.get(list, "odd") { list.filter { it % 2 == 1 } }
        assertSame(even, cache.get(list, "even") { error("kept") })
        cache.get(list, "third") { list.filter { it % 3 == 0 } }   // the third one drops the one used longest ago
        assertSame(even, cache.get(list, "even") { error("kept") })
        var again = 0
        cache.get(list, "odd") { again++; emptyList() }
        assertEquals(1, again)
        // An equal list of a reload is another list: everything of the old one goes, also without a new selection
        val reloaded = list.toList().toMutableList()
        cache.keepOnly(reloaded)
        val fresh = cache.get(reloaded, "even") { reloaded.filter { it % 2 == 0 } }
        assertNotSame(even, fresh)
        assertEquals(even, fresh)
        cache.clear()
        assertNotSame(fresh, cache.get(reloaded, "even") { reloaded.filter { it % 2 == 0 } })
    }
}
