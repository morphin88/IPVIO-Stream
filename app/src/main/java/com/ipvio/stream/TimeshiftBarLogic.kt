package com.ipvio.stream

/**
 * T-527c: calculations of the rewind bar in the live player (issue #495). Without Android, testable.
 * All times are buffer times in ms (since the start of the buffer), as in [TapLogic.TimeIndex]. A chosen target keeps
 * its buffer time while the oldest data and the live picture move on.
 */
object TimeshiftBarLogic {
    /** Nearer than this to the live picture counts as live (the same limit as `LiveTimeshift.seekBy`). */
    const val LIVE_MS = 3000L
    /** Pause after the last step before the one jump happens. Longer than the delay before a held key repeats. */
    const val COMMIT_MS = 900L
    /** A held key moves the preview at most this often. */
    const val REPEAT_MS = 150L

    /** The bar belongs to live TV with a running buffer, never in Simple mode or for catch-up. */
    fun shown(live: Boolean, catchup: Boolean, buffer: Boolean, simple: Boolean): Boolean = live && !catchup && buffer && !simple

    /** A buffer shorter than [LIVE_MS] has nothing to jump to. */
    fun seekable(oldest: Long, now: Long): Boolean = now - oldest >= LIVE_MS

    fun atLive(target: Long, now: Long): Boolean = now - target < LIVE_MS

    /** Already this close to the live picture, a jump to it would only reopen the stream (playback sits about 2 s behind). */
    const val AT_LIVE_MS = 5000L

    /** False when the right end is chosen while the live picture plays already. [pos] is the position playing now. */
    fun needsJump(target: Long, pos: Long, now: Long): Boolean = !atLive(target, now) || now - pos >= AT_LIVE_MS

    /** Keeps a position inside the buffer; a target near the live picture snaps to it (the right end). */
    fun clamp(target: Long, oldest: Long, now: Long): Long =
        if (atLive(target, now)) now else target.coerceIn(minOf(oldest, now), now)

    /** Position of [ms] on the bar, 0 = oldest data, 1 = live picture. */
    fun fraction(ms: Long, oldest: Long, now: Long): Float {
        val span = now - oldest
        return if (span <= 0) 1f else ((ms - oldest).toFloat() / span).coerceIn(0f, 1f)
    }

    /** Buffer time at [x] of a bar [width] wide (touch). */
    fun targetAt(x: Float, width: Int, oldest: Long, now: Long): Long {
        if (width <= 0) return now
        val f = (x / width).coerceIn(0f, 1f)
        return clamp(oldest + ((now - oldest) * f.toDouble()).toLong(), oldest, now)
    }

    /**
     * Step of one key event after holding for [holdMs]: [base] first, then 1, 5 and 10 minutes, so hours take only
     * seconds. In a short buffer the step is at most a twentieth of the [span] (never less than [base]).
     */
    fun stepMs(holdMs: Long, base: Long, span: Long): Long {
        val want = when {
            holdMs < 800 -> base
            holdMs < 1800 -> 60_000L
            holdMs < 3000 -> 300_000L
            else -> 600_000L
        }
        return maxOf(base, minOf(want, span / 20))
    }

    /** Left / Right of the remote: which key event moves the preview, and how far. One per bar. */
    class Stepper {
        private var holdStart = 0L
        private var lastStep = 0L

        /** The signed move in ms, or 0 when this repeat comes too soon after the last one. [dir] is -1 or 1. */
        fun press(nowMs: Long, repeat: Boolean, dir: Int, base: Long, span: Long): Long {
            if (!repeat) holdStart = nowMs
            else if (nowMs - lastStep < REPEAT_MS) return 0L
            lastStep = nowMs
            return dir * stepMs(nowMs - holdStart, base, span)
        }
    }

    /** Hours and minutes, e.g. "1:20". */
    fun hoursMinutes(ms: Long): String {
        val min = (ms / 60_000).coerceAtLeast(0)
        return "${min / 60}:" + (min % 60).toString().padStart(2, '0')
    }

    /** How far the buffer reaches: "1:20", with a chosen time [limitMs] "1:20 von 4:00 h" (translated on screen). */
    fun spanText(spanMs: Long, limitMs: Long): String =
        if (limitMs <= 0) hoursMinutes(spanMs)
        else hoursMinutes(minOf(spanMs, limitMs)) + " von " + hoursMinutes(limitMs) + " h"

    /** Label of the chosen position: "LIVE" or the distance to the live picture. */
    fun positionText(target: Long, now: Long): String =
        if (atLive(target, now)) "LIVE" else "−" + TapLogic.behindText(now - target)

    /**
     * Places of programme starts on the bar. [startsSec] are clock times from the TV guide, [bufferStartWall] is the
     * clock time (ms) at which the buffer started.
     */
    fun marks(startsSec: List<Long>, bufferStartWall: Long, oldest: Long, now: Long): List<Float> =
        startsSec.map { it * 1000 - bufferStartWall }.filter { it > oldest && it < now }.distinct().sorted()
            .map { fraction(it, oldest, now) }
}
