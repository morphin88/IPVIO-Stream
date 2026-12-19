package com.ipvio.stream

// T-269: pure rules of the buffer reserve for on-demand playback (no Android, covered by VodBufferLogicTest).

/**
 * T-269: after a seek the player of a movie, an episode or a catch-up show restarts as soon as the start threshold of the
 * load control is met (1 to 1.5 s on the usual levels). With a thin buffer the picture then runs a second and stalls again.
 * [reserveUs] says how much playout time must be buffered before playback resumes after a seek or a rebuffer;
 * [reserveMet] says whether that is the case, or whether the byte budget ends the wait.
 * Live channels, the first start of a stream and the extra players are not touched.
 */
object VodBufferLogic {
    /** Playout time to buffer after a seek that left no buffer (5 s). */
    const val AFTER_SEEK_US = 5_000_000L

    /** Playout time to buffer after the buffer ran empty during playback (10 s). */
    const val AFTER_REBUFFER_US = 10_000_000L

    /**
     * Byte budget of the reserve when the buffer has no byte limit of its own (the largest memory tier). The same 64 MB that
     * [BufferLogic.byteLimit] never exceeds: about 5 s of a 100 Mbit/s remux.
     */
    const val UNLIMITED_BYTE_CAP = 64L * 1024 * 1024

    /**
     * Playout time to wait for before playback resumes, 0 = no extra wait (the load control decides alone).
     * [started] is false until the stream has started once: its first start keeps the short start threshold, only a seek or
     * a rebuffer after it needs the reserve. While the viewer has paused ([playWhenReady] false) nothing waits: a paused
     * seek shows its picture as before, and the first stall after Play uses the rebuffer reserve. The result never exceeds
     * [maxBufferUs], the playout time the load control keeps loading for, so the wait can always end.
     */
    fun reserveUs(onDemand: Boolean, started: Boolean, playWhenReady: Boolean, rebuffering: Boolean, maxBufferUs: Long): Long {
        if (!onDemand || !started || !playWhenReady) return 0L
        val want = if (rebuffering) AFTER_REBUFFER_US else AFTER_SEEK_US
        return if (maxBufferUs > 0) minOf(want, maxBufferUs) else want
    }

    /**
     * R-01: whether the stream of period [currentUid] has started playing already. [startedUid] is the period id that was
     * recorded when playback first started (null = none yet). A new stream has a new period id, so its first start keeps the
     * short start threshold even when the player was not idle and the load control saw no `onPrepared`.
     */
    fun startedFor(startedUid: Any?, currentUid: Any?): Boolean = startedUid != null && startedUid == currentUid

    /** Byte budget for the reserve: the buffer's own byte limit ([BufferLogic.byteLimit]), [UNLIMITED_BYTE_CAP] if it has none. */
    fun byteCap(byteLimit: Int): Long = if (byteLimit > 0) byteLimit.toLong() else UNLIMITED_BYTE_CAP

    /**
     * Whether the wait for the reserve is over: [reserveUs] is 0, or the buffered media covers it at the playback speed
     * ([bufferedUs] of media last [bufferedUs] / [speed] of playout time), or the buffer holds [byteCap] bytes already
     * (a high-bitrate stream must not wait for time it cannot store).
     */
    fun reserveMet(reserveUs: Long, bufferedUs: Long, speed: Float, allocatedBytes: Long, byteCap: Long): Boolean {
        if (reserveUs <= 0L) return true
        val s = if (speed > 0f) speed else 1f
        return bufferedUs.toDouble() / s >= reserveUs || allocatedBytes >= byteCap
    }
}
