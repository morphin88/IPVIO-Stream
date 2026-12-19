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
}
