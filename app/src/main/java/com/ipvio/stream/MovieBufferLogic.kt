package com.ipvio.stream

import java.util.Locale

/**
 * T-719 (#586), step 1: what the diagnostics report says about the buffer of one movie or episode (pure logic, covered by
 * MovieBufferLogicTest). Only numbers: no address, no title, no account.
 *
 * An interruption is a rebuffer while the viewer wants to play, not one after a jump. At that moment the buffer is nearly
 * empty by definition, so the line also says how much it held at most before.
 */
class MovieBufferLog {
    private class Stop(val bufferedMs: Long, val since: Long) {
        var waitMs = -1L   // -1 = still waiting
        var resumed = false
    }

    private val stops = ArrayList<Stop>()
    private var count = 0
    private var bps = 0L
    private var limitBytes = 0L
    private var mostUs = 0L

    val interruptions: Int @Synchronized get() = count

    @Synchronized fun began(nowMs: Long, bufferedMs: Long) {
        count++
        stops.add(Stop(bufferedMs.coerceAtLeast(0L), nowMs))
        if (stops.size > SHOWN) stops.removeAt(0)
    }

    /** The open interruption ended. [resumed] false = the viewer jumped or left while it was still waiting. */
    @Synchronized fun ended(nowMs: Long, resumed: Boolean) {
        val s = stops.lastOrNull() ?: return
        if (s.waitMs >= 0L) return
        s.waitMs = (nowMs - s.since).coerceAtLeast(0L)
        s.resumed = resumed
    }

    /** What the load control knows now; 0 = not known, which keeps the value seen before. */
    @Synchronized fun see(bps: Long, limitBytes: Long, mostUs: Long) {
        if (bps > 0L) this.bps = bps
        if (limitBytes > 0L) this.limitBytes = limitBytes
        if (mostUs > this.mostUs) this.mostUs = mostUs
    }

    /**
     * The report line. "1.2/3.0" = seconds buffered when it began / seconds until it went on, "+" = it had not gone on when
     * the viewer jumped or left. [readAhead] = the state of the larger read-ahead, null = leave it out.
     * At most 160 characters, the limit of the diagnostics log; the interruptions come last.
     */
    @Synchronized fun line(nowMs: Long, readAhead: String?): String {
        val head = "Movie buffer: " + (if (bps > 0L) one(bps / 1_000_000.0) + " Mbit/s" else "bitrate ?") +
            ", " + (if (limitBytes > 0L) "limit " + limitBytes / (1024 * 1024) + " MB" else "no app limit") +
            ", at most " + sec(mostUs / 1000) + " s" +
            (if (readAhead != null) ", read-ahead $readAhead" else "")
        if (count == 0) return "$head, no interruption".take(160)
        val list = stops.joinToString(" ") { s ->
            sec(s.bufferedMs) + "/" + sec(if (s.waitMs >= 0L) s.waitMs else (nowMs - s.since).coerceAtLeast(0L)) + (if (s.resumed) "" else "+")
        }
        return "$head, $count stops (buffered/wait s): $list".take(160)
    }

    @Synchronized fun reset() {
        stops.clear(); count = 0; bps = 0L; limitBytes = 0L; mostUs = 0L
    }

    private fun one(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun sec(ms: Long): String = one(ms / 1000.0)

    companion object {
        /** The newest interruptions that are listed one by one. */
        const val SHOWN = 4
    }
}
