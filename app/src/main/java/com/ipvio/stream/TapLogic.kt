package com.ipvio.stream

import java.io.IOException

/**
 * Live buffer on the device (rewinding and recording in Live TV, round 20). Without Android, testable.
 *
 * The live stream (MPEG-TS) is written over ONE connection in pieces of [CHUNK] bytes to the storage.
 * The player reads from these pieces (a few seconds behind the live picture), a recording copies from them.
 * Old pieces are deleted as soon as the configured buffer size is exceeded (ring buffer), or, with a chosen
 * rewind time (T-527a), when they are older than that time or the free space needs it.
 * Time and byte position are noted continuously ([TimeIndex]) so "30 s back" finds the right position.
 */
object TapLogic {
    const val CHUNK = 16L * 1024 * 1024
    /** Size of a TS packet: read positions are aligned to it. */
    const val TS = 188L
    /** The live buffer leaves this much of the storage free. */
    const val RESERVE = 400L * 1024 * 1024

    fun chunkOf(pos: Long): Long = pos / CHUNK
    fun offsetIn(pos: Long): Long = pos % CHUNK
    fun align(pos: Long): Long = if (pos <= 0) 0 else pos - pos % TS

    /** From which position the buffer still has data if at most [maxBytes] are kept (whole pieces). */
    fun keepFrom(written: Long, maxBytes: Long): Long {
        if (written <= maxBytes) return 0L
        // The piece containing the limit is kept entirely
        return chunkOf(written - maxBytes) * CHUNK
    }

    /** Buffer size from the setting (MB) and the free space: at least [reserve] bytes always stay free. */
    fun budget(settingMb: Int, usable: Long, reserve: Long = RESERVE): Long {
        val want = settingMb.toLong() * 1024 * 1024
        val can = usable - reserve
        return if (can < 3 * CHUNK) 0L else minOf(want, can).coerceAtLeast(3 * CHUNK)
    }

    /**
     * T-575 (S7-04): [maxBytes] was chosen when the buffer started; a recording or a download may have taken the space since then. With less
     * than [reserve] left the buffer that holds [held] bytes does not grow any more: each new piece replaces the oldest one.
     */
    fun limit(maxBytes: Long, held: Long, usable: Long, reserve: Long = RESERVE): Long =
        if (usable >= reserve) maxBytes else minOf(maxBytes, held.coerceAtLeast(3 * CHUNK))

    /** T-527a: rewind times in minutes that can be chosen; 0 = by buffer size. */
    val REWIND_MIN = listOf(0, 30, 60, 120, 180, 240)

    /** The rewind time a new buffer gets: none while rewinding is off (the buffer then only serves a recording). */
    fun effectiveRewindMin(timeshift: Boolean, stored: Int): Int = if (timeshift) rewindMin(stored) else 0

    /** A stored value the app does not know means "by size". */
    fun rewindMin(stored: Int): Int = if (stored in REWIND_MIN) stored else 0

    /**
     * T-527a: how many bytes the buffer may hold now. [held] is what it holds, [usable] what is still free.
     * By size ([rewindMin] 0): the setting, 400 MB stay free. By time: everything but 1 GB, at least what
     * "by size" with 512 MB gives. 0 = too little space for a buffer.
     */
    fun room(rewindMin: Int, settingMb: Int, held: Long, usable: Long): Long {
        val free = held + usable
        if (rewindMin <= 0) return budget(settingMb, free)
        return maxOf(free - TIME_RESERVE, budget(512, free))
    }

    private const val TIME_RESERVE = 1024L * 1024 * 1024

    /** T-527a: from which position the buffer is still needed for the last [rewindMin] minutes (whole pieces). */
    fun keepFromTime(index: TimeIndex, nowMs: Long, rewindMin: Int): Long {
        if (rewindMin <= 0) return 0L
        val from = nowMs - rewindMin * 60_000L
        if (from <= index.firstMs()) return 0L
        return chunkOf(index.byteAt(from)) * CHUNK
    }

    /**
     * T-527a: does the free space, not the chosen time, cut the buffer? [sizeKeep] and [timeKeep] are the start
     * positions the two limits ask for. The answer stays until the time cuts again or there is room to grow.
     */
    fun spaceLimited(before: Boolean, rewindMin: Int, sizeKeep: Long, timeKeep: Long, start: Long, held: Long, room: Long): Boolean = when {
        rewindMin <= 0 -> false
        sizeKeep > start && sizeKeep > timeKeep -> true
        timeKeep > start -> false
        room >= held + CHUNK -> false
        else -> before
    }

    /**
     * T-527a: writes, and on a failed write (disk full) makes room and writes the same bytes again. [cut] removes
     * what arrived only partly, [free] deletes the oldest data. false = not possible: nothing left to delete.
     */
    fun writeRetrying(write: () -> Unit, cut: () -> Unit, free: () -> Boolean): Boolean {
        while (true) {
            try {
                write()
                return true
            } catch (e: IOException) {
                try { cut() } catch (e2: IOException) { return false }
                if (!free()) return false
            }
        }
    }

    /** T-527a: the piece of [pos] is missing: start of the next piece that exists before [written], null = none. */
    fun nextPiece(pos: Long, written: Long, exists: (Long) -> Boolean): Long? {
        var i = chunkOf(pos) + 1
        while (i * CHUNK < written) {
            if (exists(i)) return i * CHUNK
            i++
        }
        return null
    }

    /**
     * T-527b: which place takes the buffer. 0 = internal storage, also for a stored value the app does not know and
     * for a stick or card that is missing or cannot be written ([writable]).
     */
    fun pickDir(stored: Int, count: Int, writable: (Int) -> Boolean): Int =
        if (stored in 1 until count && writable(stored)) stored else 0

    /** T-527b: a buffer folder that is not from this run of the app ([session]) is left over from a crash. */
    fun isLeftover(name: String, session: Long): Boolean = !name.startsWith("t$session-")

    /** Text for the display "LIVE −1:05". */
    fun behindText(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return if (s >= 3600) "${s / 3600}:" + ((s / 60) % 60).toString().padStart(2, '0') + ":" + (s % 60).toString().padStart(2, '0')
        else "${s / 60}:" + (s % 60).toString().padStart(2, '0')
    }

    /** Can this address run through the buffer? Only continuous streams (TS), no playlists (HLS/DASH) or files. */
    fun tappable(url: String): Boolean {
        val u = StreamHeaderLogic.clean(url).lowercase().substringBefore('?')   // T-379a: not the header suffix
        if (!u.startsWith("http://") && !u.startsWith("https://")) return false
        if (u.endsWith(".m3u8") || u.endsWith(".m3u") || u.endsWith(".mpd") || u.endsWith(".mp4") || u.endsWith(".mkv")) return false
        return true
    }

    /** File name of a recording (without characters file systems do not like). */
    fun fileName(channel: String, title: String, startMs: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): String {
        val f = java.text.SimpleDateFormat("yyyy-MM-dd HHmm", java.util.Locale.ROOT).apply { timeZone = zone }
        val base = listOf(channel, title).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" - ")
        val clean = base.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_").replace(Regex("""\s+"""), " ").take(80).trim()
        return (if (clean.isEmpty()) "Aufnahme" else clean) + " " + f.format(java.util.Date(startMs)) + ".ts"
    }

    /**
     * Time (ms since the start of the buffer) ↔ byte position. Extended about every half second while writing.
     * Between two points it is calculated linearly; before the first or after the last point the edge value applies.
     */
    class TimeIndex {
        private var t = LongArray(256)
        private var b = LongArray(256)
        private var n = 0

        @Synchronized fun add(ms: Long, bytes: Long) {
            if (n > 0 && (ms <= t[n - 1] || bytes < b[n - 1])) return
            if (n == t.size) { t = t.copyOf(n * 2); b = b.copyOf(n * 2) }
            t[n] = ms; b[n] = bytes; n++
        }

        /** Discard points before byte position [bytes] (deleted pieces); one stays as an anchor. */
        @Synchronized fun trimBefore(bytes: Long) {
            var i = 0
            while (i + 1 < n && b[i + 1] <= bytes) i++
            if (i == 0) return
            System.arraycopy(t, i, t, 0, n - i); System.arraycopy(b, i, b, 0, n - i)
            n -= i
        }

        @Synchronized fun size() = n
        @Synchronized fun firstMs(): Long = if (n == 0) 0 else t[0]
        @Synchronized fun lastMs(): Long = if (n == 0) 0 else t[n - 1]

        @Synchronized fun byteAt(ms: Long): Long {
            if (n == 0) return 0
            if (ms <= t[0]) return b[0]
            if (ms >= t[n - 1]) return b[n - 1]
            var lo = 0; var hi = n - 1
            while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (t[m] <= ms) lo = m else hi = m }
            val dt = t[hi] - t[lo]
            return if (dt <= 0) b[lo] else b[lo] + (b[hi] - b[lo]) * (ms - t[lo]) / dt
        }

        @Synchronized fun msAt(bytes: Long): Long {
            if (n == 0) return 0
            if (bytes <= b[0]) return t[0]
            if (bytes >= b[n - 1]) return t[n - 1]
            var lo = 0; var hi = n - 1
            while (hi - lo > 1) { val m = (lo + hi) ushr 1; if (b[m] <= bytes) lo = m else hi = m }
            val db = b[hi] - b[lo]
            return if (db <= 0) t[lo] else t[lo] + (t[hi] - t[lo]) * (bytes - b[lo]) / db
        }
    }
}
