package com.ipvio.stream

/**
 * T-318b: rules of the Home slideshow (pure, no Android).
 *
 * Before, the big picture on Home changed every few seconds without end (a 1.1 s cross-fade plus a 0.5 s text fade, and a
 * bar that filled between changes), so Home never stood still and the start jobs and key presses competed with it
 * (Fire TV stick: about 30 frames per second of about 60 ms). Now:
 * - the slideshow starts [START_AFTER_U1_MS] after the first Home rows (U1);
 * - it stops [IDLE_STOP_MS] after the last key (or after its own start if no key came); the current picture stays;
 * - any key press runs it again for another [IDLE_STOP_MS], with a fresh slide timer;
 * - the picture is cut on a device below memory tier 2 and with "Motion: off", and fades for [FADE_MS] on tier 2.
 * The stored setting `hero_sec` keeps its meaning (seconds per slide, 0 = off).
 */
object HeroSlideLogic {
    /** The slideshow starts this long after the first Home rows (U1). */
    const val START_AFTER_U1_MS = 20_000L

    /** The slideshow stops this long after the last key press. */
    const val IDLE_STOP_MS = 120_000L

    /** Cross-fade of the picture on a strong device (memory tier 2) with motion on. */
    const val FADE_MS = 300

    /** How often the slideshow looks at the clock (no frame is drawn by this). */
    const val TICK_MS = 1_000L

    /**
     * True while the slideshow may change pictures. [u1Ms] = uptime of U1 (0 = Home has not shown its first rows yet),
     * [lastKeyMs] = uptime of the last key (0 = none yet).
     */
    fun running(nowMs: Long, u1Ms: Long, lastKeyMs: Long): Boolean {
        if (u1Ms <= 0L) return false
        val startAt = u1Ms + START_AFTER_U1_MS
        if (nowMs < startAt) return false
        return nowMs - maxOf(lastKeyMs, startAt) < IDLE_STOP_MS
    }

    /** Next change is due when the slide has been shown for [slideSec] seconds. [slideSec] 0 = never. */
    fun due(nowMs: Long, shownSinceMs: Long, slideSec: Int): Boolean =
        slideSec > 0 && nowMs - shownSinceMs >= slideSec * 1000L

    /** Length of the picture cross-fade: 0 = cut. */
    fun fadeMs(memTier: Int, motion: Int): Int = if (motion > 0 && memTier >= 2) FADE_MS else 0

    /** T-320a (test builds, bit HERO_CALM_KEYS): no slide change within this long after a key. */
    const val KEY_PAUSE_MS = 5_000L

    /** True when a slide change must wait because a key was pressed less than [KEY_PAUSE_MS] ago ([enabled] = the measurement bit). */
    fun pausedByKeys(nowMs: Long, lastKeyMs: Long, enabled: Boolean): Boolean =
        enabled && lastKeyMs > 0L && nowMs - lastKeyMs < KEY_PAUSE_MS
}
