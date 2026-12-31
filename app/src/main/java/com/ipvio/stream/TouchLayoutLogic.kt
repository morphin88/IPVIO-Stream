package com.ipvio.stream

import kotlin.math.roundToInt

/**
 * T-394: sizes of the shared layout on phone and tablet. Pure, no Android imports, so a JVM test covers them. On TV every function returns
 * the value the layout had before.
 */
object TouchLayoutLogic {
    /** Smallest text on touch in real sp. The design pixels of a TV gave about 8 sp on a phone in landscape. */
    const val MIN_TEXT = 11f

    /**
     * App dp per design pixel (see [Design]). The design is as wide as the screen. A phone or tablet held upright takes its long side, so buttons, text and
     * bars keep the size they have in landscape; the width then shows less at once ([narrow]) instead of everything tiny.
     */
    fun scale(widthDp: Float, heightDp: Float, touch: Boolean): Float =
        (if (touch) maxOf(widthDp, heightDp) else widthDp) / Design.WIDTH

    /** The page is too narrow for columns next to each other (phone held upright). The Sports Hub uses the same limit. */
    fun narrow(widthAppDp: Float, touch: Boolean): Boolean = touch && widthAppDp < SportTouchLogic.NARROW_DP

    /** Smallest text size in app sp ([MIN_TEXT] real sp), 0 = no limit (TV). [uiFactor] is the factor the app scales its layout with. */
    fun minText(touch: Boolean, uiFactor: Float): Float = if (touch && uiFactor > 0f) MIN_TEXT / uiFactor else 0f

    /** Font size of a design size: never below [minText], but small labels do not grow beyond their design value. */
    fun textFloor(size: Float, design: Float, minText: Float): Float = maxOf(size, minOf(minText, design))

    /** Cards per row: on a narrow page the cards keep about their size, at least two. */
    fun columns(per: Int, narrow: Boolean): Int = if (narrow) maxOf(2, (per * 0.4f).roundToInt()) else per

    /**
     * Width of the closed sidebar in design pixels. On touch it carries the names below the icons (there is no focus that opens the bar), so it follows
     * the longest name, within limits; a longer one is cut.
     */
    fun railWidth(longestLabelPx: Float, touch: Boolean): Float =
        if (!touch) RAIL_TV else (longestLabelPx + RAIL_PAD).coerceIn(RAIL_TOUCH_MIN, RAIL_TOUCH_MAX)

    /** Closed bar on TV: the icon (26) with room for the focus fill around it. */
    const val RAIL_TV = 68f
    /** Padding of the touch bar at each side, and the room around the longest word (both paddings plus a little air). */
    const val RAIL_SIDE = 4f
    const val RAIL_PAD = 14f
    const val RAIL_TOUCH_MIN = 96f
    const val RAIL_TOUCH_MAX = 190f

    /**
     * T-670: whether the sidebar opens over the content. Never on touch: there the closed bar and the open bar are built differently,
     * so opening it replaced the entry that had just taken the cursor of a remote, and the cursor fell back to the search field
     * (issue #591, boxes without the Android TV mark). The names are below the icons there anyway. [preview] is the running live
     * preview of the studio, [demo] its menu page, which shows the bar open.
     */
    fun barOpens(focusIn: Boolean, keyPressed: Boolean, preview: Boolean, demo: Boolean, touch: Boolean): Boolean =
        demo || (focusIn && keyPressed && !preview && !touch)

    /** The words of a menu name: the bar is as wide as the longest one, longer names take a second line. */
    fun words(label: String): List<String> = label.split(' ').filter { it.isNotEmpty() }
}
