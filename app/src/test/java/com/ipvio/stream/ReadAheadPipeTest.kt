package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** T-719 step 2: the thread between one connection and the ring. */
class ReadAheadPipeTest {
    /** Delivers [total] bytes counting up, then [failWith] or the end. [hold] blocks a read until released. */
    private class Source(val total: Int, val failWith: IOException? = null, val hold: CountDownLatch? = null, val holdAt: Int = 0) : ReadAheadUpstream {
        @Volatile var given = 0
        val closed = AtomicInteger()
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            check(closed.get() == 0) { "read after close" }
            if (hold != null && given >= holdAt) hold.await()
            if (given >= total) {
                failWith?.let { throw it }
                return -1
            }
            val n = minOf(length, total - given, 1000)
            for (i in 0 until n) buffer[offset + i] = (given + i).toByte()
            given += n
            return n
        }
        override fun close() { closed.incrementAndGet() }
    }

    private val freed = AtomicInteger()

    private fun pipe(source: Source, ringSize: Int, remaining: Long = source.total.toLong(), short: () -> Boolean = { false }, checkMs: Long = 20L) =
        ReadAheadPipe(ByteBuffer.allocate(ringSize), source, remaining, { freed.incrementAndGet() }, short, checkMs).also { it.start() }

    private fun until(what: String, condition: () -> Boolean) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!condition()) {
            if (System.nanoTime() > end) fail("never: $what")
            Thread.sleep(2)
        }
    }

    private fun readAll(p: ReadAheadPipe, out: ByteArray): Int {
        var at = 0
        while (at < out.size) {
            val n = p.read(out, at, minOf(777, out.size - at))
            if (n == ReadAheadPipe.END) break
            at += n
        }
        return at
    }

    @Test fun everyByteArrivesThroughASmallRing() {
        val source = Source(50_000)
        val p = pipe(source, 4096)
        val out = ByteArray(60_000)
        assertEquals(50_000, readAll(p, out))
        assertArrayEquals(ByteArray(50_000) { it.toByte() }, out.copyOfRange(0, 50_000))
        assertEquals(ReadAheadPipe.END, p.read(out, 0, 10))
        p.close()
        assertEquals(1, source.closed.get())
        assertEquals(1, freed.get())
    }

    @Test fun theConnectionIsClosedAtTheEndWhileTheRingStillHoldsData() {
        val source = Source(3_000)
        val p = pipe(source, 8_000)
        until("connection closed") { source.closed.get() == 1 }
        assertEquals(3_000, readAll(p, ByteArray(4_000)))
        p.close()
        assertEquals(1, source.closed.get())
    }

    @Test fun neverAsksForMoreThanRemains() {
        val source = Source(10_000)
        val p = pipe(source, 4096, remaining = 6_000)
        assertEquals(6_000, readAll(p, ByteArray(10_000)))
        assertEquals(6_000, source.given)
        p.close()
    }

    @Test fun aFullRingStopsTheReading() {
        val source = Source(100_000)
        val p = pipe(source, 4096)
        until("ring full") { source.given == 4096 }
        Thread.sleep(60)
        assertEquals(4096, source.given)
        p.close()   // close while the thread waits for room
        assertEquals(1, source.closed.get())
    }

    @Test fun anErrorComesAfterTheDataAndUnchanged() {
        val error = IOException("connection reset")
        val source = Source(2_500, failWith = error)
        val p = pipe(source, 8_000, remaining = 10_000)   // the connection breaks before the file is complete
        until("error reached") { source.closed.get() == 1 }
        val out = ByteArray(2_500)
        assertEquals(2_500, readAll(p, out))
        assertArrayEquals(ByteArray(2_500) { it.toByte() }, out)
        repeat(2) {
            try {
                p.read(out, 0, 10)
                fail("no error")
            } catch (e: IOException) {
                assertSame(error, e)
            }
        }
        p.close()
    }

    @Test fun closeReturnsOnlyWhenTheConnectionIsClosedAlsoWhenInterrupted() {
        val hold = CountDownLatch(1)
        val source = Source(10_000, hold = hold, holdAt = 1_000)   // the second read waits for the network
        val p = pipe(source, 4096)
        until("first bytes") { source.given == 1_000 }
        var after = -1
        var stillInterrupted = false
        val closing = Thread {
            Thread.currentThread().interrupt()   // a cancelled load is interrupted before it closes
            p.close()
            after = source.closed.get()
            stillInterrupted = Thread.currentThread().isInterrupted
        }
        closing.start()
        Thread.sleep(80)
        assertTrue("close waits for the read", closing.isAlive)
        hold.countDown()
        closing.join(5_000)
        assertEquals(1, after)
        assertTrue(stillInterrupted)
        assertEquals(1, freed.get())
    }

    @Test fun anInterruptEndsAWaitingRead() {
        val hold = CountDownLatch(1)
        val source = Source(10_000, hold = hold)
        val p = pipe(source, 4096)
        var thrown: Throwable? = null
        val reader = Thread { runCatching { p.read(ByteArray(10), 0, 10) }.onFailure { thrown = it } }
        reader.start()
        Thread.sleep(50)
        reader.interrupt()
        reader.join(5_000)
        assertTrue(thrown is InterruptedIOException)
        hold.countDown()
        p.close()
    }

    @Test fun givenBackFreesAtOnceAndTheThreadClosesTheConnection() {
        val source = Source(100_000)
        val p = pipe(source, 4096)
        until("ring full") { source.given == 4096 }
        p.giveBack()
        assertEquals(1, freed.get())
        assertEquals(ReadAheadPipe.GIVEN_BACK, p.read(ByteArray(10), 0, 10))
        until("connection closed") { source.closed.get() == 1 }
        p.giveBack()
        p.close()
        assertEquals(1, freed.get())
        assertEquals(1, source.closed.get())
    }

    @Test fun shortMemoryIsNoticedAlsoWhileTheRingIsFull() {
        val source = Source(100_000)
        val short = AtomicBoolean()
        val p = pipe(source, 4096, short = { short.get() })
        until("ring full") { source.given == 4096 }
        assertEquals(0, freed.get())
        short.set(true)
        until("given back") { freed.get() == 1 }
        until("connection closed") { source.closed.get() == 1 }
        assertEquals(ReadAheadPipe.GIVEN_BACK, p.read(ByteArray(10), 0, 10))
        p.close()
    }
}
