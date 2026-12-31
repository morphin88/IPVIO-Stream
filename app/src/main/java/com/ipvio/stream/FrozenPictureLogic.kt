package com.ipvio.stream

/**
 * T-674 (#555): notices a picture that stands while the sound goes on. Playback time moves then, so the stall watchdog sees
 * nothing. Pure logic (no Android, no Media3), covered by FrozenPictureLogicTest.
 */
object FrozenPictureLogic {
    /** Pause between two looks at the frame counter. */
    const val SAMPLE_MS = 2_000L

    /** No new frame for this long counts as frozen ... */
    const val FROZEN_MS = 8_000L

    /** ... if the playback time moved on by at least this much in the same span. */
    const val MOVED_MS = 4_000L

    /**
     * Frames per second that must have been seen once before a standing picture counts. A radio channel with a still picture of
     * one frame a second or less is left alone. A picture that never moved is therefore not noticed.
     */
    const val FLOW_FPS = 5

    /** Restarts per title; after that nothing more is done. */
    const val MAX_RESTARTS = 3

    enum class Step { RESTART, RESTART_SOFTWARE }

    /** What to do after [earlier] restarts of this title; null = give up. */
    fun step(earlier: Int): Step? = when {
        earlier <= 0 -> Step.RESTART
        earlier < MAX_RESTARTS -> Step.RESTART_SOFTWARE
        else -> null
    }

    /** Line for the report, without any address. */
    fun reportLine(software: Boolean): String =
        "Picture frozen while playback went on: restart" + if (software) " with the software decoder" else ""
}

/** The state of [FrozenPictureLogic] for one player screen. Main thread only. */
class FrozenPictureWatch {
    private var title: String? = null
    private var restarts = 0
    private var flowed = false

    // the last look
    private var frames = -1
    private var at = 0L

    // since when no new frame came, and the playback position then
    private var stillSince = 0L
    private var stillFrom = 0L

    /** A stream opens. Another [newTitle] starts from the beginning; a source change of the same title keeps its restarts. */
    fun newStream(newTitle: String) {
        if (newTitle != title) restarts = 0
        title = newTitle
        flowed = false
        frames = -1
    }

    /**
     * One look: [rendered] frames of the decoder so far (-1 = no decoder), [positionMs] of the playback. [eligible] is false while
     * a standing picture is normal (paused, buffering, background, no video track). True = the picture is frozen.
     */
    fun sample(eligible: Boolean, rendered: Int, positionMs: Long, nowMs: Long): Boolean {
        if (!eligible || rendered < 0) { frames = -1; return false }
        val before = frames
        val since = nowMs - at
        frames = rendered
        at = nowMs
        // the first look, a new decoder, or a jump back in the stream
        if (before < 0 || rendered < before || positionMs < stillFrom) { stillSince = nowMs; stillFrom = positionMs; return false }
        if (rendered > before) {
            if (since > 0 && (rendered - before) * 1000L >= FrozenPictureLogic.FLOW_FPS * since) flowed = true
            stillSince = nowMs; stillFrom = positionMs
            return false
        }
        if (!flowed || nowMs - stillSince < FrozenPictureLogic.FROZEN_MS || positionMs - stillFrom < FrozenPictureLogic.MOVED_MS) return false
        stillSince = nowMs; stillFrom = positionMs
        return true
    }

    /** The next step for a frozen picture, counted against this title. */
    fun nextStep(): FrozenPictureLogic.Step? = FrozenPictureLogic.step(restarts)?.also { restarts++ }
}
