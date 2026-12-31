package com.ipvio.stream

/**
 * T-686 (#584): when the next episode may wait in the player. Pure decisions (no Media3 import), covered by NextPreloadLogicTest.
 */
object NextPreloadLogic {
    /** "Near the end": not earlier than this before the end of the running episode. */
    const val WINDOW_MS = 180_000L

    /** Inaccurate durations: this close to the end counts as completely loaded. */
    const val TOLERANCE_MS = 500L

    /**
     * The running episode is completely loaded, plays and is near its end. Only then the next one is queued, so the provider
     * never serves two episodes at once. A paused player (also after the sleep timer) loads nothing new.
     */
    fun due(enabled: Boolean, playWhenReady: Boolean, ready: Boolean, loading: Boolean, positionMs: Long, bufferedMs: Long, durationMs: Long): Boolean =
        enabled && playWhenReady && ready && !loading && durationMs > 0L &&
            bufferedMs >= durationMs - TOLERANCE_MS && durationMs - positionMs <= WINDOW_MS

    /**
     * Not for portal addresses (valid only briefly), not for one file that holds both episodes, and not for addresses with
     * their own headers or another host: the player holds these for one stream at a time.
     * Not for encrypted addresses either (T-680): their key is attached when the stream is opened.
     */
    fun allowed(currentUrl: String, nextUrl: String): Boolean =
        currentUrl != nextUrl && !StalkerLogic.isItem(currentUrl) && !StalkerLogic.isItem(nextUrl) &&
            ClearKeyLogic.of(currentUrl) == null && ClearKeyLogic.of(nextUrl) == null &&
            StreamHeaderLogic.split(currentUrl).second.isEmpty() && StreamHeaderLogic.split(nextUrl).second.isEmpty() &&
            PlayerUaLogic.hostOf(currentUrl) == PlayerUaLogic.hostOf(nextUrl)
}
