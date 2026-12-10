package com.ipvio.stream

/**
 * T-157 (#209): the full player releases its decoder when the app stays in the background for a while (pure, no Android).
 *
 * A paused player keeps its hardware decoder and buffers. On a TV with 2 GB RAM the window buffers needed on return can then
 * no longer be allocated (log: "ion ... Out of memory") and the window stays black. After [DELAY_MS] in the background the
 * player is stopped (playlist and position stay); on return it is prepared again. A quick app switch never reaches the delay.
 */
object BackgroundReleaseLogic {
    /** Time in the background before the decoder is released. Returning earlier cancels the release. */
    const val DELAY_MS = 8_000L

    /** At the end of the delay: release only if the app is still stopped, not released yet, and something is loaded. */
    fun shouldRelease(stopped: Boolean, released: Boolean, mediaItemCount: Int): Boolean =
        stopped && !released && mediaItemCount > 0

    enum class Resume { NONE, PREPARE, RECONNECT_LIVE }

    /** What to do when the activity is resumed. Live without archive reconnects like after a network error. */
    fun onResume(released: Boolean, live: Boolean, archive: Boolean): Resume = when {
        !released -> Resume.NONE
        live && !archive -> Resume.RECONNECT_LIVE
        else -> Resume.PREPARE
    }

    /** Diagnostics lines (Settings > Diagnostics), text only. */
    fun releasedNote(): String = "Player: decoder released after ${DELAY_MS / 1000} s in the background"

    fun resumeNote(r: Resume): String = when (r) {
        Resume.NONE -> "Player: back from the background"
        Resume.PREPARE -> "Player: back from the background, prepared again"
        Resume.RECONNECT_LIVE -> "Player: back from the background, live channel reconnected"
    }
}
