package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** T-593: score lists are asked for once at a time, and only the oldest ones leave a full store. */
class SportLoadLogicTest {
    @Test fun askersAtTheSameTimeShareOneRequest() {
        val flight = OneFlight<String>()
        val requests = AtomicInteger()
        val started = CountDownLatch(1)
        val answer = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(4)
        try {
            val first = pool.submit<String> { flight.get("nfl|20261224") { requests.incrementAndGet(); started.countDown(); answer.await(10, TimeUnit.SECONDS); "games" } }
            assertTrue(started.await(10, TimeUnit.SECONDS))
            val asking = (1..2).map { Thread { assertEquals("games", flight.get("nfl|20261224") { requests.incrementAndGet(); "second" }) }.apply { start() } }
            // another league does not wait
            assertEquals("other", flight.get("nba|20261224") { "other" })
            // both wait for the answer that is under way
            val until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (asking.any { it.state != Thread.State.WAITING } && System.nanoTime() < until) Thread.sleep(2)
            answer.countDown()
            assertEquals("games", first.get(10, TimeUnit.SECONDS))
            asking.forEach { it.join(10_000) }
            assertEquals(1, requests.get())
        } finally { pool.shutdownNow() }
    }

    @Test fun theNextQuestionIsANewRequestAlsoAfterAFailure() {
        val flight = OneFlight<Int>()
        assertEquals(1, flight.get("k") { 1 })
        assertEquals(2, flight.get("k") { 2 })
        assertThrows(IllegalStateException::class.java) { flight.get("k") { error("no answer") } }
        assertEquals(3, flight.get("k") { 3 })
    }

    @Test fun onlyTheOldestListsLeave() {
        val at = (1..303).associate { "d$it" to (1_000L - it) }   // d303 is the oldest
        assertEquals(listOf("d303", "d302", "d301"), SportCacheLogic.oldest(at, SportCacheLogic.MAX))
        assertEquals(emptyList<String>(), SportCacheLogic.oldest(at, 303))
    }
}
