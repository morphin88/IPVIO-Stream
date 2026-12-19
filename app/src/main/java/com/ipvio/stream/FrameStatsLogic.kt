package com.ipvio.stream

/**
 * T-262: counts frame times in fixed windows (pure, no Android, so JVM tests can cover it).
 *
 * Same window idea as the `Frames:` line of the reference app (VesperTV): per window of [WINDOW_MS] the frames over
 * [SLOW_MS], the frames over [JANK_MS] and the longest frame. A window is written to the log only when it had jank, so a
 * smooth window costs nothing. Not thread safe: use it from one thread (the frame metrics handler thread).
 * The frame path does not allocate; only a closing window creates one [Window].
 */
class FrameStats(private val windowMs: Long = WINDOW_MS) {
    /** The result of a closed window. [text] is the log line. */
    class Window(val frames: Int, val over16: Int, val over50: Int, val maxMs: Long) {
        /** True when the window is worth a log line: a frame over 50 ms, or several frames over 16 ms. */
        val janky: Boolean get() = over50 > 0 || over16 >= MIN_SLOW
        val text: String get() = "Frames: n=$frames >16ms=$over16 >50ms=$over50 max=${maxMs}ms"
    }

    private var startMs = -1L
    private var frames = 0
    private var over16 = 0
    private var over50 = 0
    private var maxNs = 0L

    /**
     * Adds one frame of [durationNs] that finished at [nowMs] (any steady clock, in ms). Returns the window that this
     * frame closed (the frame itself then opens the next one), or null while the window is still open.
     */
    fun add(durationNs: Long, nowMs: Long): Window? {
        var closed: Window? = null
        if (startMs < 0) startMs = nowMs
        else if (nowMs - startMs >= windowMs) {
            closed = Window(frames, over16, over50, maxNs / NS_PER_MS)
            reset(nowMs)
        }
        frames++
        if (durationNs > SLOW_MS * NS_PER_MS) over16++
        if (durationNs > JANK_MS * NS_PER_MS) over50++
        if (durationNs > maxNs) maxNs = durationNs
        return closed
    }

    /** Forget the open window (screen stopped: the pause must not count as one long window). */
    fun reset(nowMs: Long = -1L) {
        startMs = nowMs
        frames = 0; over16 = 0; over50 = 0; maxNs = 0L
    }

    companion object {
        const val WINDOW_MS = 10_000L
        const val SLOW_MS = 16L
        const val JANK_MS = 50L
        /** Frames over [SLOW_MS] needed in a window to log it when no frame was over [JANK_MS]. */
        const val MIN_SLOW = 5
        private const val NS_PER_MS = 1_000_000L
    }
}

/**
 * T-311: limits the `Frames:` lines in the Diagnostics log (pure, no Android).
 *
 * The log keeps [DiagLogic.MAX] lines. One line per janky 10 s window filled it during a long playlist load and pushed
 * the load's own start lines out. The gate sums the janky windows and releases at most one line per [intervalMs]; while
 * a playlist load runs ([loading]) it writes nothing and keeps summing, so the first line after the load covers it.
 * Not thread safe: use it from the frame metrics thread only, like [FrameStats].
 */
class FrameLogGate(private val intervalMs: Long = INTERVAL_MS) {
    private var windows = 0
    private var frames = 0
    private var over16 = 0
    private var over50 = 0
    private var maxMs = 0L
    private var lastLineMs = Long.MIN_VALUE

    /**
     * Call for every closed [w] (smooth windows too, so a pending sum is released in time). Returns the log line or null.
     * [nowMs] is a steady clock in ms, [loading] is true while a playlist download or parse runs.
     */
    fun offer(w: FrameStats.Window, nowMs: Long, loading: Boolean): String? {
        if (w.janky) {
            windows++
            frames += w.frames; over16 += w.over16; over50 += w.over50
            if (w.maxMs > maxMs) maxMs = w.maxMs
        }
        if (loading || windows == 0) return null
        if (lastLineMs != Long.MIN_VALUE && nowMs - lastLineMs < intervalMs) return null
        val line = if (windows == 1) "Frames: n=$frames >16ms=$over16 >50ms=$over50 max=${maxMs}ms"
        else "Frames: n=$frames >16ms=$over16 >50ms=$over50 max=${maxMs}ms windows=$windows"
        windows = 0; frames = 0; over16 = 0; over50 = 0; maxMs = 0L
        lastLineMs = nowMs
        return line
    }

    companion object {
        /** At most one `Frames:` line per minute. */
        const val INTERVAL_MS = 60_000L
    }
}
