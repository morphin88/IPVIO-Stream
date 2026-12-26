package com.ipvio.stream

/**
 * T-557: what the second picture and the tiles of the multi view do when the app leaves the screen and when their stream breaks.
 * The same rules as the main player (T-157, T-093) with fewer tries, because every new connection can cost the main picture its own.
 * One instance per picture, main thread only. No Android dependencies, covered by SecondStreamLogicTest.
 */
class SecondStreamState {
    /** Back in front: [PLAY] = go on playing, [OPEN] = open the stream again, [NONE] = leave it as it is. */
    enum class Back { NONE, PLAY, OPEN }

    // ---- App in front or not
    private var front = true
    private var stopped = false
    private var released = false
    private var missed = false
    private var resumeAfter = false

    /** The app is no longer in front; the player is paused now. [failed] = the picture already showed its message. */
    fun onPause(playWhenReady: Boolean, failed: Boolean) { front = false; resumeAfter = playWhenReady && !failed }

    fun onStop() { stopped = true }

    fun onStart() { stopped = false }

    /** [BackgroundReleaseLogic.DELAY_MS] after [onStop]: true = release the decoder and the connection now. */
    fun release(mediaItemCount: Int): Boolean {
        if (!BackgroundReleaseLogic.shouldRelease(stopped, released, mediaItemCount)) return false
        released = true
        return true
    }

    /** Asked before a stream is opened. In the background nothing opens; the return catches up on it. */
    fun mayOpen(): Boolean {
        if (!front) missed = true
        return front
    }

    /** The app is in front again. [broken] = the player stands on an error or at the end of its stream. */
    fun onResume(broken: Boolean): Back {
        val back = when {
            released || missed || (broken && resumeAfter) -> Back.OPEN
            resumeAfter -> Back.PLAY
            else -> Back.NONE
        }
        front = true; released = false; missed = false; resumeAfter = false
        if (back == Back.OPEN) url = null
        return back
    }

    // ---- Breaks of the stream
    private var url: String? = null
    private var errors = 0
    private var ends = 0
    private var readySince = 0L

    /** Before the stream of [url] opens: true = a new start with fresh tries, false = another try after a break. */
    fun begin(url: String): Boolean {
        if (url == this.url) return false
        this.url = url
        errors = 0; ends = 0; readySince = 0L
        return true
    }

    fun onReady(nowMs: Long) { if (readySince == 0L) readySince = nowMs }

    /** The stream broke ([ended] = the server ended it, otherwise an error): true = open it again, false = show the message. */
    fun onFault(ended: Boolean, nowMs: Long): Boolean {
        if (readySince > 0L && nowMs - readySince >= LiveRecoverLogic.STABLE_MS) { errors = 0; ends = 0 }
        readySince = 0L
        return if (ended) ++ends <= MAX_ENDS else ++errors <= MAX_ERRORS
    }

    companion object {
        /** Errors in a row that are tried again: a provider often needs a moment before it accepts the extra connection. */
        const val MAX_ERRORS = 1

        /** Server-ended streams in a row that are opened again. Few: with one connection per login both pictures could end each other. */
        const val MAX_ENDS = 2

        /** Pause before another try. */
        const val RETRY_MS = 1_500L
    }
}
