package com.ipvio.stream

/**
 * T-267: seamless live reconnect with a queued copy. Pure decisions (no Media3 import), covered by LiveCopyLogicTest.
 *
 * Idea (VesperTV, `VideoPlayer.queueLiveCopy`): while a live MPEG-TS channel plays, a second copy of the same channel waits as the
 * next playlist item. When the provider closes the connection, ExoPlayer plays out the buffered seconds of the first item and
 * then moves on to the copy, so the picture does not drop. Afterwards the finished item is removed and a new copy is queued.
 * Without a copy the player ends (`STATE_ENDED`) and the app reconnects after 800 ms, which stays as the fallback.
 *
 * One connection at a time: ExoPlayer creates the period of the next item only when the loading period is fully buffered and its
 * duration is known (`MediaPeriodQueue.shouldLoadNextMediaPeriod`). A live stream knows its duration only after the server has
 * closed it (`ProgressiveMediaPeriod.onLoadCompleted`). So the copy opens its connection when the old one has ended, never in
 * parallel, and a zap (`setMediaItem`) throws the unopened copy away. Read in the Media3 1.11.1 sources; not device tested.
 */
object LiveCopyLogic {
    /** Media3 error code range of I/O errors (`PlaybackException.ERROR_CODE_IO_*`, 2000 to 2999), guarded by Media3ContractTest. */
    const val IO_ERROR_FIRST = 2000
    const val IO_ERROR_LAST = 2999

    /**
     * R-05: a playback error while a copy waits in the playlist ([hasNext]) of a live channel ([liveNow]) and is an I/O error comes
     * from the copy's connection: the first item was loaded to its end before the copy opened (see above), so it cannot fail to
     * load any more. A panel that frees the old connection slot late answers the copy with "max connections" (HTTP 403 or 429).
     * That is a live end like [STATE_ENDED]: reconnect on the old path after a short pause. A real permanent error comes back from
     * that reconnect without a copy and is handled as before (dead link, other source).
     */
    fun errorIsLiveEnd(liveNow: Boolean, hasNext: Boolean, errorCode: Int): Boolean =
        liveNow && hasNext && errorCode in IO_ERROR_FIRST..IO_ERROR_LAST

    /** Log line of [errorIsLiveEnd] (Settings > Diagnostics). */
    fun copyErrorNote(): String = "Live: the queued copy could not open, reconnecting like after an end of the stream"

    /** Buffering this long at the end of a copy with nothing left to load: the player moves on to the next item itself. */
    const val STALL_MS = 2_500L

    // Mirrored Media3 constants (guarded by Media3ContractTest).
    const val STATE_BUFFERING = 2
    const val STATE_READY = 3
    const val TRANSITION_AUTO = 1
    const val TRANSITION_SEEK = 2

    /** What the player screen knows about the channel on screen. */
    data class Channel(val live: Boolean, val archive: Boolean, val portalAddress: Boolean)

    /**
     * Whether a copy of the playing item may wait in the playlist. Never for movies, episodes, catch-up shows and an active live buffer
     * (rewind), never for HLS or DASH (they have no server-side end), and not for portal addresses that are valid only briefly.
     * [itemIsLive] is Media3's own view (unknown duration), so a finite file served as a stream never gets a copy.
     */
    fun wanted(
        live: Boolean, archive: Boolean, timeshiftActive: Boolean, portalAddress: Boolean, progressive: Boolean, itemIsLive: Boolean,
        tooFast: Boolean = false,
    ): Boolean = live && !archive && !timeshiftActive && !portalAddress && progressive && itemIsLive && !tooFast

    /** A provider that ends every connection after a few seconds: this many moves inside [FAST_WINDOW_MS] stop the copies. */
    const val FAST_MOVES = 3
    const val FAST_WINDOW_MS = 30_000L

    /**
     * Whether the moves to a copy come so fast that the app would hammer the provider with new connections. Then no copy is queued
     * and the old path takes over (`STATE_ENDED`, 800 ms, at most [LiveRecoverLogic.MAX_ENDS] ends in a row, with its message).
     * [moveTimesMs] are the times of the earlier moves; the window slides, so copies come back after a quiet half minute.
     */
    fun tooFast(moveTimesMs: List<Long>, nowMs: Long): Boolean = moveTimesMs.count { nowMs - it in 0 until FAST_WINDOW_MS } >= FAST_MOVES

    /** What to do after a change of the player state. */
    enum class Action { NONE, QUEUE, DROP, WATCH_STALL }

    fun onState(state: Int, hasNext: Boolean, wanted: Boolean): Action = when {
        state == STATE_READY && !wanted -> if (hasNext) Action.DROP else Action.NONE
        state == STATE_READY -> if (hasNext) Action.NONE else Action.QUEUE
        state == STATE_BUFFERING && hasNext -> Action.WATCH_STALL
        else -> Action.NONE
    }

    /** After the stall time: buffering, nothing loading, a next item waiting = the copy must be started by hand. */
    fun skipToCopy(state: Int, loading: Boolean, hasNext: Boolean): Boolean = state == STATE_BUFFERING && !loading && hasNext

    /** The player moved on by itself (end of the item) or by a seek to the next item: the items before the current one are done. */
    fun movedOn(reason: Int): Boolean = reason == TRANSITION_AUTO || reason == TRANSITION_SEEK

    /** Number of finished items in front of the current one to remove after a move (0 = none). */
    fun finishedItems(reason: Int, currentIndex: Int): Int = if (movedOn(reason) && currentIndex > 0) currentIndex else 0

    /** After a move: queue a new copy when the playlist has no next item and a copy is wanted. */
    fun queueAfterMove(wanted: Boolean, hasNext: Boolean): Boolean = wanted && !hasNext

    /** First index to remove so that nothing follows the current item (-1 = nothing to remove). */
    fun dropFrom(currentIndex: Int, itemCount: Int): Int = if (currentIndex >= 0 && itemCount > currentIndex + 1) currentIndex + 1 else -1

    /** Log line (Settings > Diagnostics) for the n-th move to a queued copy of this playback. */
    fun movedNote(n: Int): String = "Live: continued on the queued copy of the channel ($n)"

    /** Log line when the player had to be pushed to the copy. */
    fun stalledNote(): String = "Live: end of the stream, moving on to the queued copy by hand"
}
