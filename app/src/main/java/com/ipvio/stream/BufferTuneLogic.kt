package com.ipvio.stream

import java.util.LinkedHashMap

/**
 * T-379e: two conservative buffer rules (pure logic, no Android, covered by BufferTuneLogicTest). No device data exists yet, so both
 * only act where the stream itself shows the problem, and both are bounded.
 *
 * 1. Byte limit: [BufferLogic.byteLimit] is a size, the player's minimum buffer is a time. On tier 0 and 1 a high bitrate stream
 *    (a 4K channel with 25 Mbit/s fills 14 MB in 4.5 s) hits the byte limit before the minimum seconds are buffered, and the
 *    short buffer stalls on a small network gap. The load control may therefore keep loading past its byte limit while less than
 *    the minimum is buffered, up to [limit]: at least the minimum seconds of the announced (or measured) bitrate, never more
 *    than [heapCap], never less than the plan. Streams that fit their plan are not touched.
 * 2. Live edge: a channel whose playback stalled repeatedly near the live edge gets a larger target offset for its next opens
 *    ([LiveEdgeLogic], per channel, memory only).
 */
object BufferTuneLogic {
    /** Headroom over the announced bitrate (variable bitrate peaks), in percent. */
    const val HEADROOM_PERCENT = 120L

    /** Below this buffered time the measured bitrate is too noisy to use. */
    const val MIN_MEASURE_US = 2_000_000L

    /** Sanity limit for any bitrate value. */
    const val MAX_BITRATE_BPS = 200_000_000L

    /** Most memory the raise may use: a fifth of the Java heap, at most 64 MB (the cap of [BufferLogic.scale] and [BufferLogic.byteLimit]). */
    fun heapCap(maxHeapBytes: Long): Long = minOf(maxHeapBytes / 100 * 20, 64L * 1024 * 1024)

    /** Sum of the bitrates of the selected video and audio tracks that announce one; 0 when none does. */
    fun announcedBps(bitrates: List<Int>): Long = bitrates.filter { it > 0 }.sumOf { it.toLong() }.coerceAtMost(MAX_BITRATE_BPS)

    /** Bitrate of what is buffered: allocated bytes over buffered time; 0 while too little is buffered. */
    fun measuredBps(allocatedBytes: Long, bufferedUs: Long): Long =
        if (bufferedUs < MIN_MEASURE_US || allocatedBytes <= 0L) 0L else (allocatedBytes * 8L * 1_000_000L / bufferedUs).coerceAtMost(MAX_BITRATE_BPS)

    /** The larger of the announced and the measured bitrate (an announced value may be missing or too low). */
    fun bitrateBps(announced: Long, measured: Long): Long = maxOf(announced.coerceAtLeast(0L), measured.coerceAtLeast(0L)).coerceAtMost(MAX_BITRATE_BPS)

    /** Bytes that [minUs] of a stream with [bps] need, with headroom. */
    fun wantedBytes(minUs: Long, bps: Long): Long = bps / 8L * minUs / 1_000_000L * HEADROOM_PERCENT / 100L

    /**
     * The byte limit up to which loading continues while less than the minimum is buffered. [plannedLimit] = the limit of the plan
     * ([BufferLogic.byteLimit]); <= 0 means the plan has no byte limit, so nothing is raised (0 is returned). Otherwise: what the
     * minimum seconds need, but at most [heapCap], and never below the plan.
     */
    fun limit(plannedLimit: Int, minUs: Long, bps: Long, maxHeapBytes: Long): Long {
        if (plannedLimit <= 0 || minUs <= 0L || bps <= 0L) return 0L
        val capped = minOf(wantedBytes(minUs, bps), maxOf(heapCap(maxHeapBytes), plannedLimit.toLong()))
        return maxOf(plannedLimit.toLong(), capped)
    }

    /** True = keep loading although the delegate stopped (byte limit reached) because less than the minimum is buffered and [limit] is not reached. */
    fun keepLoading(delegateSaysLoad: Boolean, bufferedUs: Long, minUs: Long, allocatedBytes: Long, limit: Long): Boolean =
        delegateSaysLoad || (limit > 0L && bufferedUs < minUs && allocatedBytes < limit)

    /** Report line when the raise first acts on a stream. */
    fun line(limitBytes: Long, bps: Long): String =
        "Buffer: byte limit raised to " + limitBytes / (1024 * 1024) + " MB for " + String.format(java.util.Locale.US, "%.1f", bps / 1_000_000.0) + " Mbit/s"
}

/** T-379e: the larger live target offset of a channel with repeated stalls near the live edge (pure rules + a small memory). */
object LiveEdgeLogic {
    /** Used as the playlist's target offset when it gives none. */
    const val BASE_GUESS_MS = 10_000L
    const val NEAR_EDGE_SLACK_MS = 2_000L
    const val MIN_STALLS = 2
    const val STEP_MS = 6_000L
    const val FLOOR_MS = 15_000L
    const val MAX_MS = 40_000L
    const val MAX_CHANNELS = 200

    /** The stall began at [offsetMs] behind the live edge; near the edge = within [targetMs] (or the guess) plus the slack. A seek is no stall of this kind. */
    fun nearEdge(offsetMs: Long, targetMs: Long): Boolean = offsetMs >= 0L && offsetMs <= (if (targetMs > 0L) targetMs else BASE_GUESS_MS) + NEAR_EDGE_SLACK_MS

    /** The target offset for a channel after [stalls] stalls at the largest offset [observedMs]; -1 = leave the playlist's value. */
    fun offsetFor(stalls: Int, observedMs: Long): Long =
        if (stalls < MIN_STALLS) -1L else minOf(MAX_MS, maxOf(FLOOR_MS, observedMs + STEP_MS * (stalls / MIN_STALLS)))

    /** Stalls per channel for the running session. */
    class Memory {
        private class E(var stalls: Int, var maxOffsetMs: Long)
        private val map = object : LinkedHashMap<String, E>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, E>?): Boolean = size > MAX_CHANNELS
        }

        @Synchronized fun note(key: String, offsetMs: Long) {
            val e = map.getOrPut(key) { E(0, 0L) }
            e.stalls++
            e.maxOffsetMs = maxOf(e.maxOffsetMs, offsetMs)
        }

        @Synchronized fun offsetFor(key: String): Long = map[key]?.let { LiveEdgeLogic.offsetFor(it.stalls, it.maxOffsetMs) } ?: -1L

        @Synchronized fun clear() = map.clear()
    }

    /** The memory of the running app. */
    val memory = Memory()

    fun line(offsetMs: Long): String = "Live: target offset " + offsetMs / 1000 + " s for this channel (repeated stalls near the live edge)"
}
