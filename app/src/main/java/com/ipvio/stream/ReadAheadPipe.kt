package com.ipvio.stream

import java.io.InterruptedIOException
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** The connection a [ReadAheadPipe] reads. After [ReadAheadPipe.start] only the pipe's own thread calls it. */
interface ReadAheadUpstream {
    /** Like `DataSource.read`: at least one byte, or -1 at the end. */
    fun read(buffer: ByteArray, offset: Int, length: Int): Int
    fun close()
}

/**
 * T-719 (#586): one thread reads one open connection into a [ReadRing], the player reads from the ring (no Android, covered
 * by ReadAheadPipeTest).
 *
 * - The thread closes the connection itself: at the end of the [remaining] bytes, after an error, after [giveBack] and on
 *   [close]. [close] returns only when that has happened, so the next open never finds the old connection still there.
 * - An error of the connection reaches the reader only when the ring is empty, as the same object.
 * - [giveBack] frees [memory] at once, from any thread. [read] then returns [GIVEN_BACK] and the caller opens the
 *   connection again at its own position; what was read ahead is lost.
 *
 * [freeMemory] is called exactly once. [memoryShort] is asked by the thread every [checkMs] while it runs.
 */
class ReadAheadPipe(
    memory: ByteBuffer,
    private val upstream: ReadAheadUpstream,
    private val remaining: Long,
    private val freeMemory: () -> Unit,
    private val memoryShort: () -> Boolean = { false },
    private val checkMs: Long = 2_000L
) {
    private val lock = ReentrantLock()
    private val data = lock.newCondition()
    private val space = lock.newCondition()

    // All below is guarded by [lock]
    private var ring: ReadRing? = ReadRing(memory)
    private var stopped = false
    private var ended = false
    private var failure: Throwable? = null

    private val thread = Thread(::pump, "read-ahead")

    fun start() = thread.start()

    /** At least one byte, [END] at the end, or [GIVEN_BACK]. Waits for data; an interrupt ends the wait. */
    fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        lock.lock()
        try {
            while (true) {
                if (stopped) throw InterruptedIOException()
                val r = ring ?: return GIVEN_BACK
                if (r.size > 0) {
                    val n = r.read(buffer, offset, length)
                    space.signalAll()
                    return n
                }
                failure?.let { throw it }
                if (ended) return END
                try {
                    data.await()
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw InterruptedIOException()
                }
            }
        } finally {
            lock.unlock()
        }
    }

    /** Frees the ring now; the thread ends and closes the connection. */
    fun giveBack() = lock.withLock {
        if (ring == null) return@withLock
        ring = null
        freeMemory()
        data.signalAll()
        space.signalAll()
    }

    /**
     * Ends thread and connection and frees the ring. Waits for the thread even when the caller is interrupted (a cancelled
     * load is); a read that is waiting for the network ends after the connection's read timeout at the latest.
     */
    fun close() {
        lock.withLock {
            stopped = true
            data.signalAll()
            space.signalAll()
        }
        var interrupted = false
        while (thread.isAlive) {
            try {
                thread.join()
            } catch (e: InterruptedException) {
                interrupted = true
            }
        }
        if (interrupted) Thread.currentThread().interrupt()
        giveBack()
    }

    private fun pump() {
        try {
            val chunk = ByteArray(ReadAheadLogic.CHUNK_BYTES)
            var left = remaining
            var checkedAt = System.nanoTime()
            while (left > 0L) {
                if (System.nanoTime() - checkedAt >= TimeUnit.MILLISECONDS.toNanos(checkMs)) {
                    checkedAt = System.nanoTime()
                    if (memoryShort()) giveBack()
                }
                // Only this thread writes, so the room found here cannot shrink before the write
                val want = lock.withLock {
                    val r = ring
                    if (stopped || r == null) -1
                    else if (r.free == 0) { space.await(checkMs, TimeUnit.MILLISECONDS); 0 }
                    else minOf(minOf(r.free, chunk.size).toLong(), left).toInt()
                }
                if (want < 0) return
                if (want == 0) continue
                val n = upstream.read(chunk, 0, want)
                if (n < 0) break
                left -= n
                lock.withLock {
                    ring?.write(chunk, 0, n)
                    data.signalAll()
                }
            }
            lock.withLock { ended = true }
        } catch (t: Throwable) {
            lock.withLock { failure = t }
        } finally {
            runCatching { upstream.close() }
            lock.withLock { data.signalAll() }
        }
    }

    companion object {
        const val END = -1
        const val GIVEN_BACK = -2
    }
}
