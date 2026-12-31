package com.ipvio.stream

import java.io.InterruptedIOException
import java.io.OutputStream
import java.io.RandomAccessFile

/**
 * T-575: the copying of a recording from the live buffer ([LiveTap]) into its file, and the rules around it. Pure logic (no Android),
 * covered by RecordLogicTest.
 */
object RecordLogic {
    /** What the copy needs to know about its recording ([Recorder.Rec]); other threads change it while the copy runs. */
    interface State {
        val running: Boolean
        val endAtMs: Long
        /** S7-14: how far the buffer was when the recording was stopped. */
        val stopByte: Long
        /** S7-15: deleted while it runs: nothing of it is kept. */
        val deleted: Boolean
        var bytes: Long
    }

    /** S7-01: without data the copy looks this often whether the recording is over. */
    const val READ_WAIT_MS = 500L

    /**
     * S7-14: a recording that began in the buffer copies the older part first. When it ends before it has caught up, it goes on up to the
     * byte the buffer had reached then, but no longer than this.
     */
    const val FINISH_MS = 10_000L

    /** S7-04: this much stays free on the storage of the recordings. Needed at the start and looked at every [SPACE_EVERY] bytes. */
    const val RESERVE = 300L * 1024 * 1024
    const val SPACE_EVERY = 16L * 1024 * 1024

    // Reasons for a recording that broke off. T-612 (S7-13): stored as written here in the info file (key "err") and never changed
    const val NO_SPACE = "Storage almost full"
    const val TIME_LIMIT = "Time limit"
    const val ENDED = "Connection ended"
    const val FILE_LIMIT = "File size limit"
    const val WRITE_FAILED = "Write failed"
    /** Not stored: the info file never got an end (the app or the device was ended, or the file could not be written any more). */
    const val UNFINISHED = "Unfinished"
    private val STORED = setOf(NO_SPACE, TIME_LIMIT, ENDED, FILE_LIMIT, WRITE_FAILED)

    /** T-612 (S7-03): the largest file of a FAT32 storage is one byte less than 4 GB. */
    const val FAT32_MAX = 4L * 1024 * 1024 * 1024 - 1

    /** T-612: why writing failed, from the system's [message] and the [bytes] already in the file. */
    fun failReason(message: String?, bytes: Long): String {
        val m = message.orEmpty()
        return when {
            m.contains("EFBIG") || m.contains("File too large") || bytes >= FAT32_MAX - SPACE_EVERY -> FILE_LIMIT
            m.contains("ENOSPC") || m.contains("No space left") -> NO_SPACE
            else -> WRITE_FAILED
        }
    }

    /** T-612: the value for the info file. Anything else that ended the copy came from the live buffer: the connection. */
    fun storedReason(error: String): String = if (error in STORED) error else ENDED

    /**
     * T-612: why the recording in the list broke off, null = it did not. [stored] = key "err" ("" = none, also in older files),
     * [end] = key "end" (null = no info file or no such key), [active] = it is still being recorded or finished.
     */
    fun brokenReason(stored: String?, end: Long?, active: Boolean): String? = when {
        active -> null
        !stored.isNullOrEmpty() -> storedReason(stored)
        end == 0L -> UNFINISHED
        else -> null
    }

    /** T-612: the text of a reason (German = translation key). */
    fun reasonText(reason: String): String = when (reason) {
        NO_SPACE -> "Speicher fast voll"
        TIME_LIMIT -> "Zeitlimit des Systems erreicht"
        FILE_LIMIT -> "Datei an der 4-GB-Grenze (FAT32)"
        WRITE_FAILED -> "Fehler beim Speichern"
        UNFINISHED -> "nicht fertig gespeichert (App oder Gerät beendet?)"
        else -> "Verbindung beendet"
    }

    /**
     * Copies from byte [from] of [tap] to [out] until the recording is over. [free] = free space of the storage in bytes.
     * null = ended as planned, otherwise the reason.
     */
    fun copy(tap: LiveTap, from: Long, out: OutputStream, rec: State, free: () -> Long, finishMs: Long = FINISH_MS, now: () -> Long = System::currentTimeMillis): String? {
        val at = longArrayOf(from)
        val raf = arrayOfNulls<RandomAccessFile>(1)
        val idx = longArrayOf(-1)
        val buf = ByteArray(64 * 1024)
        var last = -1L        // S7-14: the byte to copy up to, known as soon as the recording is over
        var finishBy = 0L     // monotonic
        var written = 0L
        var spaceAt = 0L      // S7-04: ask for the free space when this much is written
        try {
            while (!rec.deleted) {
                if (last < 0) {
                    if (!rec.running) last = rec.stopByte else if (now() >= rec.endAtMs) last = tap.written
                    if (last >= 0) finishBy = System.nanoTime() + finishMs * 1_000_000
                }
                if (last >= 0 && (at[0] >= last || System.nanoTime() - finishBy >= 0)) return null
                if (written >= spaceAt) {
                    if (free() < RESERVE) return NO_SPACE
                    spaceAt = written + SPACE_EVERY
                }
                val len = if (last < 0) buf.size else minOf(buf.size.toLong(), last - at[0]).toInt()
                val n = try { tap.read(at, buf, 0, len, raf, idx, READ_WAIT_MS) } catch (e: InterruptedIOException) { return null }
                if (n < 0) return if (last >= 0) null else tap.failure ?: ENDED
                if (n == 0) continue
                out.write(buf, 0, n)
                written += n
                rec.bytes += n
            }
            return null
        } finally {
            runCatching { raf[0]?.close() }
        }
    }

    /**
     * S7-02: how long the device is kept awake at most for the recordings that end at [ends]: a safety, normally the end of the last
     * recording lets go. A guide entry without a sensible end counts as [AWAKE_MAX_MS].
     */
    fun awakeMs(ends: List<Long>, now: Long): Long =
        if (ends.isEmpty()) 0L else (ends.max() - now).coerceIn(0L, AWAKE_MAX_MS) + FINISH_MS + 60_000L

    const val AWAKE_MAX_MS = 24L * 3600_000

    /**
     * T-707: does the running recording of [channel] until [end] already do what is asked for ([wantChannel])? By hand ([wantEnd] =
     * null) one recording per channel is enough; a planned one has its own end, so two shows in a row overlap by their extra minutes.
     */
    fun sameRecording(channel: String, end: Long, wantChannel: String, wantEnd: Long?): Boolean =
        channel == wantChannel && (wantEnd == null || end == wantEnd)

    /** S7-08: [name] ("… .ts"), or the first of "… (2).ts", "… (3).ts" that is not [taken]. Existing files keep their names. */
    fun freeName(name: String, taken: (String) -> Boolean): String {
        if (!taken(name)) return name
        val base = name.removeSuffix(".ts")
        return generateSequence(2) { it + 1 }.map { "$base ($it).ts" }.first { !taken(it) }
    }
}
