package com.ipvio.stream

import java.io.BufferedReader
import java.io.Reader
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Reads the lines of a playlist on a helper thread, so that reading, decompressing, decoding and the compressed copy
 * (see `TeeReader` in PlaylistStore) overlap with parsing instead of taking turns. On large lists this is a good third
 * of the load time on devices with several cores.
 *
 * Use it with `use { }`: [close] stops the helper and waits for it, so nothing is still reading when the caller closes
 * the underlying streams afterwards. Errors of the helper (broken file, out of memory) are rethrown in the reading thread.
 */
class LinePump(private val reader: Reader, private val batchSize: Int = 1024, queueSize: Int = 8) : java.io.Closeable {
    private class Fail(val error: Throwable)

    /**
     * T-135: timing of one read for the load profile of the test builds ([LoadProfile]): processor time of the reader thread
     * (-1 without [cpuClock]), how long the reader waited for room in the queue (the parser was slower) and how long the
     * parser waited for lines (the reader was slower), and when the last line was handed on ([System.nanoTime]).
     */
    class Stats {
        @Volatile var readerCpuMs = -1L
        @Volatile var readerWaitNs = 0L
        @Volatile var parserWaitNs = 0L
        @Volatile var endNs = 0L
    }

    val stats = Stats()
    private val queue = ArrayBlockingQueue<Any>(queueSize)
    private val done = Any()
    @Volatile private var stop = false
    private val worker = Thread({ pump() }, "playlist-reader").apply { isDaemon = true; start() }

    init {
        current = worker
        last = stats
    }

    private fun pump() {
        val clock = cpuClock
        val cpu0 = clock?.invoke() ?: -1L
        try {
            pumpLines()
        } finally {
            stats.endNs = System.nanoTime()
            if (clock != null) stats.readerCpuMs = clock() - cpu0
        }
    }

    private fun pumpLines() {
        try {
            val br = BufferedReader(reader, 1 shl 16)
            var batch = ArrayList<String>(batchSize)
            while (!stop) {
                val line = br.readLine() ?: break
                batch.add(line)
                if (batch.size >= batchSize) {
                    if (!put(batch)) return
                    batch = ArrayList(batchSize)
                }
            }
            if (stop) return
            if (batch.isNotEmpty() && !put(batch)) return
            put(done)
        } catch (e: Throwable) {
            put(Fail(e))
        }
    }

    /** Waits for room in the queue; false = the consumer is gone, give up. */
    private fun put(x: Any): Boolean {
        if (queue.offer(x)) return true
        val t0 = System.nanoTime()
        try {
            while (!stop) if (queue.offer(x, 50, TimeUnit.MILLISECONDS)) return true
            return false
        } finally {
            stats.readerWaitNs += System.nanoTime() - t0
        }
    }

    /** The lines in order. Can be read once. */
    fun lines(): Sequence<String> = sequence {
        while (true) {
            val x = queue.poll() ?: run {
                val t0 = System.nanoTime()
                queue.take().also { stats.parserWaitNs += System.nanoTime() - t0 }
            }
            if (x === done) return@sequence
            if (x is Fail) throw x.error
            @Suppress("UNCHECKED_CAST")
            for (l in x as List<String>) yield(l)
        }
    }

    override fun close() {
        stop = true
        worker.join()
        if (current === worker) current = null
        runCatching { reader.close() }
    }

    companion object {
        /** T-135: processor time of the calling thread in ms, set by the test builds' load profile (null: not measured). */
        @Volatile var cpuClock: (() -> Long)? = null

        /** T-135: the reader thread of the running read (sampled by the load profile), null when none runs. */
        @Volatile var current: Thread? = null
            private set

        /** T-135: [Stats] of the last read started. */
        @Volatile var last: Stats? = null
            private set
    }
}
