package com.ipvio.stream

/**
 * T-636: the first web player for a trailer starts the browser engine of the device. That took 0.2 to 0.9 s on the main thread of a
 * Shield, in the middle of moving through Home. So the engine is started before, at a quiet moment. Pure rules, no Android imports.
 */
object TrailerWarmLogic {
    /** The engine's code is loaded (in the background) this long after Home showed its first rows. */
    const val AFTER_HOME_MS = 1_500L

    /** The part on the main thread needs this time without a key. */
    const val QUIET_MS = 1_500L

    /** An automatic trailer starts only after this time without a key, also when the key did not change the title. */
    const val KEY_REST_MS = 1_000L

    /** Longest wait of an automatic trailer for [KEY_REST_MS]. */
    const val KEY_WAIT_MAX_MS = 30_000L

    /**
     * Whether the engine is worth its memory: a trailer can start by itself ([home] or [detail] setting) and has a source ([source] =
     * TMDB key), and the device is not a weak one ([weak]).
     */
    fun wanted(home: Boolean, detail: Boolean, source: Boolean, weak: Boolean): Boolean = (home || detail) && source && !weak

    /** Whether the main-thread part may run at [nowMs]: Home is there, the app is in front, nothing plays, no key for [QUIET_MS]. */
    fun mayRun(nowMs: Long, homeShownAtMs: Long, lastKeyMs: Long, inFront: Boolean, playing: Boolean): Boolean =
        homeShownAtMs > 0L && nowMs - homeShownAtMs >= AFTER_HOME_MS && inFront && !playing && CalmLogic.isCalm(nowMs, lastKeyMs, QUIET_MS)

    /** One Diagnostics line per process (numbers only). */
    fun line(backgroundMs: Long, mainMs: Long): String = "Trailer: web player prepared, $backgroundMs ms in the background, $mainMs ms on the main thread"
}
