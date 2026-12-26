package com.ipvio.stream

/**
 * T-524 (test builds only): which way the billboard background was drawn in a frame, and how many of these frames were slow.
 * Pure logic, no Android imports, covered by JVM tests.
 *
 * The way is the one the billboard drew last: a frame without a new draw step still shows (and renders) that recording.
 */
object BillboardPathLogic {
    /** No billboard on the screen. */
    const val NONE = 0
    /** One baked picture. */
    const val BAKED = 1
    /** Placeholder, channel still or logo with the shades, kept in one offscreen layer. */
    const val STILL = 2
    /** Live pieces; the shades are drawn over the preview video box only. */
    const val BOX = 3
    /** Live pieces; the shades are drawn over the whole window. */
    const val FULL = 4

    private val NAMES = listOf("none", "baked", "still", "box", "full")

    /** A frame that took longer than two 60 Hz refreshes counts as slow. */
    const val SLOW_NS = 33_000_000L

    /** One line per this time while frames are drawn (short, so little is lost when a test run stops). */
    const val WINDOW_MS = 2_000L

    /** Counts per way; one thread only (the frame statistics thread). */
    class Counter {
        private val frames = IntArray(NAMES.size)
        private val slow = IntArray(NAMES.size)
        private var since = -1L

        /** Counts one frame; returns the log line when a window is full (the counts start again), else null. */
        fun add(path: Int, durationNs: Long, nowMs: Long): String? {
            if (since < 0L) since = nowMs
            val p = if (path in NAMES.indices) path else NONE
            frames[p]++
            if (durationNs > SLOW_NS) slow[p]++
            if (nowMs - since < WINDOW_MS) return null
            val line = "BBPATH " + NAMES.indices.joinToString(" ") { "${NAMES[it]}=${frames[it]}/${slow[it]}" }
            frames.fill(0)
            slow.fill(0)
            since = nowMs
            return line
        }
    }
}
