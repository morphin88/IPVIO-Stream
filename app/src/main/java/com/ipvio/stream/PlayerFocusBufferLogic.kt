package com.ipvio.stream

/** T-672 (#585): audio focus of the main player and the back buffer for a short rewind. Pure logic, no Android. */
object PlayerFocusBufferLogic {
    /** Played video kept in memory per memory tier ([Mem.tierFor]); 0 = none, the 1 GB boxes need the room for the normal buffer. */
    fun backBufferMs(tier: Int): Int = when (tier) { 0 -> 0; 1 -> 15_000; else -> 30_000 }

    /** Back buffer the stream holds at [positionUs]: none for live, never more than what was played. */
    fun heldBackUs(onDemand: Boolean, backBufferUs: Long, positionUs: Long): Long =
        if (!onDemand) 0L else minOf(backBufferUs, positionUs).coerceAtLeast(0L)

    /**
     * The player passes "position minus back buffer" to the discard call, also for live channels (the length is fixed when the
     * player is built). For live the length is added again, so played video is dropped at once, as without a back buffer.
     */
    fun discardUpToUs(onDemand: Boolean, positionUs: Long, backBufferUs: Long): Long =
        if (onDemand) positionUs else positionUs + backBufferUs

    /** The extra picture is silent while another app holds the audio focus. */
    fun secondStreamAudible(audioOn: Boolean, focusPaused: Boolean, focusTaken: Boolean): Boolean = audioOn && !focusPaused && !focusTaken
}
