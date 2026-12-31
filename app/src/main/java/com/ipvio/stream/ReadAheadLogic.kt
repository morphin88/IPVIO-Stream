package com.ipvio.stream

import java.nio.ByteBuffer

/**
 * T-719 (#586): the larger read-ahead for movies, decisions and ring arithmetic (no Android, covered by ReadAheadLogicTest).
 * The thread that fills the ring is [ReadAheadPipe], the player part is [ReadAhead].
 */
object ReadAheadLogic {
    private const val MB = 1024L * 1024

    /** `SharedMemory`, memory outside the app's Java heap, exists from Android 8.1. */
    const val MIN_SDK = 27

    /** Only the largest memory class ([Mem.tierFor]). */
    const val MIN_TIER = 2

    const val MAX_BYTES = 128 * MB

    /** A smaller ring is not worth a thread. */
    const val MIN_BYTES = 32 * MB

    /** The ring takes at most this part of the free memory. */
    const val SHARE_OF_FREE = 8

    /**
     * Each open is read directly for this long, as without the switch. Media3 opens a movie several times for short pieces
     * (header, the index at the end, badly interleaved files); those never start a ring.
     */
    const val START_AFTER_BYTES = 8 * MB

    const val CHUNK_BYTES = 64 * 1024

    /**
     * Media3's `ProgressiveMediaPeriod` sends this header with every request for a file it plays in one piece (MP4, MKV, TS);
     * HLS, DASH and side-loaded subtitles do not. Without it nothing changes, also after a Media3 update that drops it.
     */
    const val PROGRESSIVE_HEADER = "Icy-MetaData"

    fun supported(sdk: Int, tier: Int): Boolean = sdk >= MIN_SDK && tier >= MIN_TIER

    /** The file of a movie or episode from the network. [movie] = not live and not from the archive. */
    fun isMovieFile(movie: Boolean, scheme: String?, headerNames: Collection<String>): Boolean =
        movie && (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) &&
            headerNames.any { it.equals(PROGRESSIVE_HEADER, ignoreCase = true) }

    /**
     * Size of the ring for [remaining] bytes still to come (-1 = unknown) with [freeBytes] of working memory above the
     * system's own limit; 0 = no ring.
     */
    fun ringBytes(remaining: Long, freeBytes: Long, lowMemory: Boolean): Int {
        if (lowMemory || remaining <= 0L) return 0
        val size = minOf(MAX_BYTES, freeBytes / SHARE_OF_FREE, remaining)
        return if (size < MIN_BYTES) 0 else size.toInt()
    }
}

/** A ring of bytes in [memory] (from position 0 to its capacity). Not thread-safe: [ReadAheadPipe] guards it. */
class ReadRing(private val memory: ByteBuffer) {
    val capacity: Int = memory.capacity()
    private var head = 0

    /** Bytes waiting to be read. */
    var size = 0
        private set

    val free: Int get() = capacity - size

    /** Appends as much of [source] as fits; returns how much that was. */
    fun write(source: ByteArray, offset: Int, length: Int): Int {
        val n = minOf(length, free)
        if (n <= 0) return 0
        val tail = ((head.toLong() + size) % capacity).toInt()
        val first = minOf(n, capacity - tail)
        memory.position(tail)
        memory.put(source, offset, first)
        if (n > first) {
            memory.position(0)
            memory.put(source, offset + first, n - first)
        }
        size += n
        return n
    }

    /** Takes up to [length] of the oldest bytes; returns how many. */
    fun read(target: ByteArray, offset: Int, length: Int): Int {
        val n = minOf(length, size)
        if (n <= 0) return 0
        val first = minOf(n, capacity - head)
        memory.position(head)
        memory.get(target, offset, first)
        if (n > first) {
            memory.position(0)
            memory.get(target, offset + first, n - first)
        }
        head = ((head.toLong() + n) % capacity).toInt()
        size -= n
        return n
    }
}
