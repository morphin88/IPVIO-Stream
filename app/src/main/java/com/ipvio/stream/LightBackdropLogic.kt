package com.ipvio.stream

/**
 * T-342a: pure rules of the light billboard background (test builds only, bit [BillboardBakeMask.LIGHT_BACKDROP] of `bb_mask2`).
 * No Android imports, covered by JVM tests.
 *
 * Model: the VOD screens of IMD TV (GPL-3.0, majorleeevil/imd-tv, `VodScreens.kt` `Backdrop`): the picture sits in a box at the top
 * right, not under the whole window, with one fade from the left and one from the bottom inside that box. Nothing is baked, nothing
 * cross-fades, the page under the rows is the plain theme background. The box is the one the live channel already uses
 * ([LiveBackdropBox]: 72 % of the width, 16:9), so a movie and a live channel stand in the same place.
 */
object LightBackdropLogic {
    /** Width of the picture box as a part of the window width (same as the live channel box). */
    const val WIDTH = 0.72f

    /** Aspect ratio of the picture box. */
    const val ASPECT = 16f / 9f

    /** Fade from the left edge of the box into the theme background: (x as a part of the box width, alpha of the background). */
    val LEFT_FADE: List<Pair<Float, Float>> = listOf(0f to 1f, 0.22f to 0.85f, 0.6f to 0.2f, 1f to 0f)

    /** Fade from the bottom edge of the box into the theme background: (y as a part of the box height, alpha of the background). */
    val BOTTOM_FADE: List<Pair<Float, Float>> = listOf(0f to 0f, 0.45f to 0f, 0.75f to 0.6f, 1f to 1f)

    /** True when the light background replaces the full-window billboard background for this `bb_mask2`. */
    fun on(mask2: Int): Boolean = BillboardBakeMask.has(mask2, BillboardBakeMask.LIGHT_BACKDROP)
}
