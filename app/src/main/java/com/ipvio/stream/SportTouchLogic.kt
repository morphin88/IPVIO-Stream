package com.ipvio.stream

/**
 * T-224k: decisions of the sports hub that differ on a phone or tablet (touch) from the TV. Pure, no Android imports, so a JVM test
 * covers them. On TV every function returns today's behaviour.
 */
object SportTouchLogic {
    /** T1: a tap on the goal / kick-off alert jumps to the game, but only where OK would (a channel for it is known) and only on touch. */
    fun alertTapJumps(touch: Boolean, hasTarget: Boolean): Boolean = touch && hasTarget

    /** German key of the jump hint of the alert card: "OK" on TV (unchanged), "Tap" on touch. Both rows are in the dictionaries. */
    fun alertHint(touch: Boolean): String = if (touch) "Tippen: zum Spiel" else "OK: Zum Spiel"

    /** T3: the action row of the match page (up to nine buttons) scrolls sideways on touch; on TV it keeps its fixed row. */
    fun actionRowScrolls(touch: Boolean): Boolean = touch

    /** T4: the text of the news dialog scrolls on touch, with "Close" fixed below it. */
    fun newsScrolls(touch: Boolean): Boolean = touch

    /** T-390: below this width (in the dp the app is laid out in) a game row has no room for its columns (phone held upright). */
    const val NARROW_DP = 700

    /** T-390: [screenDp] = width of the screen in system dp, [uiFactor] = the factor the app scales its layout with. */
    fun narrow(screenDp: Int, uiFactor: Float): Boolean = uiFactor > 0f && screenDp / uiFactor < NARROW_DP

    /** T-394: on a tablet held sideways the page of a game opens next to the list. [widthAppDp], [heightAppDp] = size of the hub in the dp of the layout. */
    fun split(size: SizeClass, widthAppDp: Float, heightAppDp: Float): Boolean =
        size == SizeClass.TABLET && widthAppDp > heightAppDp && widthAppDp >= SPLIT_DP

    /** T-394: smallest width of the hub for two columns, each about as wide as a phone held upright. */
    const val SPLIT_DP = 800f

    /** T-390: cards per row: half as many on a narrow screen, at least two. */
    fun columns(per: Int, narrow: Boolean): Int = if (narrow) maxOf(2, per / 2) else per
}
