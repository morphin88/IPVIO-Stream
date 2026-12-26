package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** T-590 (S13-17): the playlist choice per section is complete for every reader, also while another thread is just reading it. */
class SectionChoiceLogicTest {
    private val stored = mapOf(1 to setOf(11), 2 to setOf(22, 23), 3 to emptySet<Int>())

    @Test fun aSecondReaderDuringTheFirstReadGetsTheStoredChoice() {
        val choice = SectionChoiceLogic(1..3)
        val reading = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)
        try {
            val first = pool.submit(Callable { choice.get(1) { reading.countDown(); goOn.await(5, TimeUnit.SECONDS); stored.getValue(it) } })
            reading.await(5, TimeUnit.SECONDS)
            val second = pool.submit(Callable { choice.get(2) { stored.getValue(it) } })
            Thread.sleep(50)   // before the change the second reader had its (empty) answer by now
            goOn.countDown()
            assertEquals(setOf(11), first.get(5, TimeUnit.SECONDS))
            assertEquals(setOf(22, 23), second.get(5, TimeUnit.SECONDS))
        } finally { pool.shutdownNow() }
    }

    @Test fun storageIsReadOnce() {
        val reads = AtomicInteger()
        val choice = SectionChoiceLogic(1..3)
        repeat(5) { for (t in 1..3) assertEquals(stored[t], choice.get(t) { reads.incrementAndGet(); stored.getValue(it) }) }
        assertEquals(3, reads.get())
    }

    @Test fun aChangeKeepsTheOtherSections() {
        val choice = SectionChoiceLogic(1..3)
        choice.set(1, setOf(7)) { stored.getValue(it) }   // also as the very first access
        assertEquals(setOf(7), choice.get(1) { stored.getValue(it) })
        assertEquals(setOf(22, 23), choice.get(2) { stored.getValue(it) })
    }

    @Test fun anUnknownSectionHasNoChoice() = assertEquals(emptySet<Int>(), SectionChoiceLogic(1..3).get(9) { setOf(1) })
}
