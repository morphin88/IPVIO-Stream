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
    const val BAR_PAD = 16f
    /** Left padding inside each entry (design px). */
    const val ITEM_PAD = 17f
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
}
