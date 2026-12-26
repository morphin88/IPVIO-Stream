package com.ipvio.stream

/**
 * T-342b (b3, b4): pure rules of the player handover and the kept player. No Android imports, covered by JVM tests.
 *
 * - b3 handover: the muted Home preview of a live channel keeps running and becomes the main player when OK opens that channel.
 * - b4 kept player: the main player is not released on Back but stopped and kept for the next open.
 * Each step has its own switch ([PlayerHandoverSwitch]); with a switch off the code path is exactly the one from before T-342b.
 */
object PlayerHandoverLogic {
    /** Path of an open, written into the timing line (`path=`). */
    const val PATH_NEW = "new"
    const val PATH_HANDOVER = "handover"
    const val PATH_KEPT = "kept"

    /** Bits of the test-build "off" mask (`--ei ph_off <n>`): a set bit switches the step off. */
    const val OFF_HANDOVER = 1
    const val OFF_KEEP = 2

    /** Same numbers as `androidx.media3.common.Player.STATE_*` (this file has no Android imports). */
    const val STATE_IDLE = 1
    const val STATE_BUFFERING = 2
    const val STATE_READY = 3

    fun off(mask: Int, bit: Int): Boolean = mask and bit != 0

    /** A mask from text: a number, or names joined by `,` or `+` (`handover`, `keep`, `all`, `none`). Anything else = 0 (all on). */
    fun parseMask(text: String?): Int {
        val t = text?.trim()?.lowercase() ?: return 0
        t.toIntOrNull()?.let { return it and (OFF_HANDOVER or OFF_KEEP) }
        var m = 0
        for (p in t.split(',', '+', ' ')) when (p) {
            "handover", "b3" -> m = m or OFF_HANDOVER
            "keep", "kept", "b4" -> m = m or OFF_KEEP
            "all" -> m = m or OFF_HANDOVER or OFF_KEEP
        }
        return m
    }

    /** Short text of a mask for the log: `handover=on keep=off`. */
    fun describe(mask: Int): String =
        "handover=" + (if (off(mask, OFF_HANDOVER)) "off" else "on") + " keep=" + (if (off(mask, OFF_KEEP)) "off" else "on")

    /**
     * May the muted preview of the Home screen be taken over by the main player? Only a live channel that the preview shows
     * with a picture, with the same item and address, that did not fail, and that the main player would open the plain way
     * (no portal address, no catch-up, no live buffer, no recording of that channel).
     */
    fun canTake(
        switchOn: Boolean, live: Boolean, archive: Boolean, portal: Boolean, liveBuffer: Boolean, recording: Boolean,
        previewItemId: String?, itemId: String, previewUrl: String?, url: String, previewFailed: Boolean, previewHasFrame: Boolean, previewTaken: Boolean
    ): Boolean =
        switchOn && live && !archive && !portal && !liveBuffer && !recording &&
            previewItemId != null && previewItemId == itemId && previewUrl != null && previewUrl == url &&
            !previewFailed && previewHasFrame && !previewTaken

    /**
     * The screen state of the player screen after it took a player that already runs (the listener events of READY and the first
     * frame happened before the screen listened): taken from the player, or the spinner would stay.
     */
    data class TakenState(val playbackState: Int, val buffering: Boolean, val readyOnce: Boolean, val playing: Boolean, val playWhenReady: Boolean)

    fun afterTake(playbackState: Int, isPlaying: Boolean, playWhenReady: Boolean): TakenState =
        TakenState(playbackState, playbackState == STATE_BUFFERING, playbackState == STATE_READY, isPlaying, playWhenReady)

    /**
     * Preview cap: loading stops while the buffer holds [maxUs] playout time or [maxBytes] are allocated (Home keeps today's
     * memory, T-222). [maxBytes] <= 0 = no byte cap.
     */
    fun previewStopsLoading(bufferedUs: Long, allocatedBytes: Long, maxUs: Long, maxBytes: Long): Boolean =
        bufferedUs >= maxUs || (maxBytes > 0L && allocatedBytes >= maxBytes)

    /** Keep the main player on Back? Not with the switch off and not on a 1 GB box (memory tier 0), not after an error. */
    fun keepAllowed(switchOn: Boolean, tier: Int, hadError: Boolean): Boolean = switchOn && tier >= 1 && !hadError

    /**
     * What a player reads when it is built: the buffer plan, the frame rate switch, the sound setting and the User-Agent rules of the playlists. A kept
     * player is used again only when the same text comes out now (a changed setting or playlist needs a new player).
     */
    fun signature(bufferMode: Int, bufferLearned: Int, tier: Int, autoFps: Boolean, uaSources: String, sound: Int = SoundModeLogic.AUTO, fpsAlways: Boolean = false): String =
        "$bufferMode|$bufferLearned|$tier|$autoFps|$uaSources|" + SoundModeLogic.tag(sound) + (if (fpsAlways) "|fa" else "")   // T-379c: the sound setting is read when the player is built

    fun keptUsable(keptSignature: String?, nowSignature: String): Boolean = keptSignature != null && keptSignature == nowSignature
}
