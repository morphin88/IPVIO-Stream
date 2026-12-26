package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * T-281 (ANR 09): `SearchCache` keeps its index in a [LastResults] and builds it under a lock that the look-up never takes.
 * The same pattern is tested here with a slow build over a 60,000-channel list: the main-thread look-up returns at once.
 */
class SearchCacheLockTest {
    private val all = BigLiveList.make()
    private val cache = LastResults<List<String>>(max = 1)
    private val buildLock = Any()
    private val builds = AtomicInteger()

    private fun build(l: List<Item>, gate: CountDownLatch? = null): List<String> =
        cache.peek(l) ?: synchronized(buildLock) {
            cache.get(l) { builds.incrementAndGet(); gate?.await(10, TimeUnit.SECONDS); l.map { it.title.lowercase() } }
        }

    @Test fun lookUp_doesNotWaitWhileTheIndexIsBuilt() {
        val gate = CountDownLatch(1)
        val t = Thread { build(all, gate) }
        t.start()
        while (builds.get() == 0) Thread.yield()
        val t0 = System.nanoTime()
        assertNull(cache.peek(all))                        // not built yet: null, without waiting
        // T-607 (S21-06): a look-up that waited would take the 10 s of the gate; half of it leaves room for a slow machine
        assertTrue(System.nanoTime() - t0 < TimeUnit.SECONDS.toNanos(5))
        gate.countDown()
        t.join(10_000)
        assertEquals(all.size, cache.peek(all)!!.size)
    }

    @Test fun twoBuilders_buildOnce_andShareTheIndex() {
        val gate = CountDownLatch(1)
        var a: List<String>? = null
        val t = Thread { a = build(all, gate) }
        t.start()
        while (builds.get() == 0) Thread.yield()
        val t2 = Thread { build(all) }
        t2.start()
        gate.countDown()
        t.join(10_000); t2.join(10_000)
        assertEquals(1, builds.get())
        assertSame(a, cache.peek(all))
    }
}
