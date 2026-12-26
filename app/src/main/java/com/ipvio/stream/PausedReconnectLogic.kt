package com.ipvio.stream

/**
 * T-601: opening a stream again switches playback on. A reconnect must leave it as it was, so a viewer who had paused stays paused.
 * Pure, covered by JVM tests.
 */
inline fun keepingPlay(playing: () -> Boolean, set: (Boolean) -> Unit, reopen: () -> Unit) {
    val was = playing()
    reopen()
    set(was)
}
