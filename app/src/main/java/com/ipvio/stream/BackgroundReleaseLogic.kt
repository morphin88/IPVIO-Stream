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

    /** T-623: time in the background before the live buffer is released. Returning earlier keeps what can be rewound. */
    const val BUFFER_DELAY_MS = 5 * 60_000L

    /** T-623: at the end of that time. [released] makes sure the player is stopped and opens the channel again on return. */
    fun shouldReleaseBuffer(stopped: Boolean, released: Boolean): Boolean = stopped && released

    /** T-623: with the buffer given up, nothing that happens in the background (network back, a late retry) may start it again. */
    fun mayReconnect(bufferReleased: Boolean, foreground: Boolean): Boolean = !bufferReleased || foreground

    fun bufferReleasedNote(): String = "Player: live buffer released after ${BUFFER_DELAY_MS / 60_000} min in the background"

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
