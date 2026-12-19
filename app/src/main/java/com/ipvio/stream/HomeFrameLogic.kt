package com.ipvio.stream

/**
 * T-318e: rules for the cheaper Home frame (baked Hero, hardware copy of baked pictures, no fills under loaded posters).
 * Pure logic, no Android imports, covered by JVM tests.
 */
object HomeFrameLogic {
    /** Baked Hero pictures kept (one per slide shown last); one on a device with little memory. */
    const val HERO_CACHE_SIZE = 2
    const val SMALL_HERO_CACHE_SIZE = 1

    fun heroCacheSize(small: Boolean): Int = if (small) SMALL_HERO_CACHE_SIZE else HERO_CACHE_SIZE

    /** Key of a baked Hero picture: everything that changes a pixel (picture address, Hero size, theme background). */
    fun heroKey(url: String, w: Int, h: Int, bgArgb: Int): String = "hero|$url|${w}x$h|$bgArgb"

    /** Hardware copy (`Bitmap.Config.HARDWARE`) needs API 26 ([sdk]); [enabled] is false with the measurement bit NO_HW_BITMAP. */
    fun hardwareCopy(sdk: Int, enabled: Boolean): Boolean = enabled && sdk >= 26

    /**
     * Whether a card draws its gradient and placeholder under the poster. Only until the poster has loaded ([loaded]); a live logo
     * (transparent, `Fit`, padded) always keeps them; with [lean] false (measurement bit NO_LEAN_CARDS) they stay as before.
     */
    fun underlayVisible(live: Boolean, loaded: Boolean, lean: Boolean): Boolean = live || !lean || !loaded

    /** Parallax: how far the Hero picture is pushed down while the page scrolls by [scrollPx] (0 with "Motion: off"). */
    fun parallaxPx(scrollPx: Int, motionOff: Boolean): Float = if (motionOff || scrollPx <= 0) 0f else scrollPx * 0.4f

    /** Height of the strip at the top that the pushed-down picture leaves free (filled with the background), at most [heroH]. */
    fun stripPx(dy: Float, heroH: Float): Float = dy.coerceIn(0f, maxOf(heroH, 0f))
}
