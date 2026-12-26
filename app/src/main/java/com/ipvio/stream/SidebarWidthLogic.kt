package com.ipvio.stream

import kotlin.math.max

/**
 * Width of the expanded sidebar, worked out from its longest entry (issue #283).
 * Pure logic without Android imports, so JVM tests can cover it.
 *
 * Sizes are design pixels (see [Design]); `k` is the dp per design pixel. The label width is already in dp.
 */
object SidebarWidthLogic {
    /** Left and right padding of the bar (design px). */
    const val BAR_PAD = 10f
    /** Left padding inside each entry (design px): the icon of the closed bar stands in its middle. */
    const val ITEM_PAD = 11f
    /** Icon size of an entry (design px). */
    const val ICON = 26f
    /** Gap between icon and text (design px). */
    const val ICON_GAP = 18f
    /** Spare room for rounding and the trailing edge of the entry (design px). */
    const val SAFETY = 10f
    /** The bar is never narrower than this (design px). */
    const val MIN_OPEN = 150f

    /** Open width in dp for a longest label of [longestLabelDp] dp at scale [k]. */
    fun openWidthDp(longestLabelDp: Float, k: Float): Float {
        val chrome = (2 * BAR_PAD + ITEM_PAD + ICON + ICON_GAP + SAFETY) * k
        return max(MIN_OPEN * k, chrome + longestLabelDp)
    }

    /**
     * Physical side of the bar: true when it sits at the right edge of the screen. The bar's position is given as "right"
     * or not; in right-to-left languages the layout mirrors, so "not right" (the start edge) is the physical right edge.
     * Used for the dimming behind an open bar and its edge line (T-353): both were drawn with the position alone.
     */
    fun sideOnRight(barRight: Boolean, rtl: Boolean): Boolean = if (rtl) !barRight else barRight

    /** Languages laid out right to left (the same codes as the layout direction in MainActivity). */
    fun isRtl(langCode: String): Boolean = langCode == "ar" || langCode == "he"

    /** T-396: stops of a shade that starts at the side of the text (position 0..1 to value); mirrored where the text stands on the right. */
    fun <T> sideStops(stops: List<Pair<Float, T>>, rtl: Boolean): List<Pair<Float, T>> = if (!rtl) stops else stops.reversed().map { (x, v) -> 1f - x to v }

    /**
     * Labels whose width sets the open bar (issue #331). Right-to-left languages show translated labels,
     * so those are measured. Other languages keep measuring the German keys, so their width does not change.
     */
    fun labelsToMeasure(keys: List<String>, langCode: String, translate: (String) -> String): List<String> =
        if (isRtl(langCode)) keys.map(translate) else keys
}
