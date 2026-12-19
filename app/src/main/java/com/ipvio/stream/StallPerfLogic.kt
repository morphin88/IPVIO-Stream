package com.ipvio.stream

/**
 * T-340: rules of the main-thread stall log and the frame statistics of the first seconds after the start (test builds only, tag
 * [StartPerfLogic.TAG]). Pure logic, no Android imports, covered by JVM tests.
 */
object StallPerfLogic {
    /** A message of the main looper that runs at least this long is logged as a stall. */
    const val STALL_MS = 100L

    /** Frame statistics run for this long after the start of the process. */
    const val WINDOW_MS = 30_000L

    /** A frame interval above this counts as slow (one missed 60 Hz frame is 16.7 ms; 1.5 frames = 25 ms). */
    const val SLOW_FRAME_MS = 25L

    /** A frame interval of at least this counts as a stall of the frame loop. */
    const val FROZEN_FRAME_MS = 100L

    private const val DISPATCH = "Dispatching to "
    private const val MAX_WHAT = 120

    /** True for the line the looper prints before a message (`>>>>> Dispatching to ...`). */
    fun isStart(line: String?): Boolean = line != null && line.startsWith(">>>>> Dispatching to ")

    /** True for the line the looper prints after a message (`<<<<< Finished to ...`). */
    fun isEnd(line: String?): Boolean = line != null && line.startsWith("<<<<< Finished to ")

    /** The part of a start line that names handler and callback, cut to a short length; `?` when the line has no such part. */
    fun what(startLine: String?): String {
        if (startLine == null) return "?"
        val i = startLine.indexOf(DISPATCH)
        if (i < 0) return "?"
        val t = startLine.substring(i + DISPATCH.length).trim()
        return if (t.length > MAX_WHAT) t.substring(0, MAX_WHAT) else t
    }

    fun isStall(durationMs: Long, min: Long = STALL_MS): Boolean = durationMs >= min

    /** One log line of a stall: `stall at=<ms after process start> dur=<ms> <what>`. */
    fun stallLine(processStart: Long, end: Long, durationMs: Long, what: String): String =
        "stall at=" + StartPerfLogic.since(processStart, end) + " dur=" + durationMs + " " + what

    /** Counts frame intervals (milliseconds between two frame callbacks) for the summary line. */
    class Frames {
        var total = 0; private set
        var slow = 0; private set
        var frozen = 0; private set
        var maxMs = 0L; private set
        private val all = ArrayList<Long>()

        fun add(intervalMs: Long) {
            if (intervalMs < 0L) return
            total++
            if (intervalMs > SLOW_FRAME_MS) slow++
            if (intervalMs >= FROZEN_FRAME_MS) frozen++
            if (intervalMs > maxMs) maxMs = intervalMs
            all.add(intervalMs)
        }

        /** Value below which [p] percent (1..100) of the intervals lie; -1 without data. */
        fun percentile(p: Int): Long {
            if (all.isEmpty()) return -1L
            val s = all.sorted()
            val idx = ((p.coerceIn(1, 100) * s.size + 99) / 100 - 1).coerceIn(0, s.size - 1)
            return s[idx]
        }

        /** Share of slow frames in percent with one decimal (`0.0` without frames). */
        fun slowPercent(): String = if (total == 0) "0.0" else String.format(java.util.Locale.US, "%.1f", slow * 100.0 / total)

        /** `frames first <window> s: total=N slow=N (P%) frozen=N max=N ms p90=N p99=N`. */
        fun summary(windowSeconds: Long): String =
            "frames first $windowSeconds s: total=$total slow=$slow (${slowPercent()}%) frozen=$frozen max=$maxMs ms p90=${percentile(90)} p99=${percentile(99)}"
    }
}
