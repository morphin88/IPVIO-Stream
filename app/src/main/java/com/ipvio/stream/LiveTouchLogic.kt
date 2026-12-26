package com.ipvio.stream

/**
 * T-224e: decisions of Live TV that differ on a phone or tablet (touch) from the TV. Pure, no Android imports, so a JVM test covers them.
 * On TV every function returns today's behaviour.
 */
object LiveTouchLogic {
    /**
     * Indices of the category menu entries that are shown. The entry [floatIndex] ("move with Up/Down") needs the D-pad keys, so it is
     * left out on touch; the entries "up", "down", "to the top", "to the bottom" do the same job with a tap. -1 = no such entry.
     */
    fun menuIndices(size: Int, floatIndex: Int, touch: Boolean): List<Int> =
        (0 until size).filter { !(touch && it == floatIndex) }

    /** True when Back from the channel list moves the focus to the category column. On touch there is no focus to move: Back leaves. */
    fun backToCategory(touch: Boolean, inChannels: Boolean, adding: Boolean): Boolean = !touch && inChannels && !adding

    /**
     * T-387: the quick settings button of Live TV. On the start page of Live TV ([home]) it leaves with the first row ([atTop]), otherwise it would
     * lie on the cards. In the search on touch the input field needs its place.
     */
    fun quickButton(touch: Boolean, home: Boolean, atTop: Boolean, search: Boolean): Boolean = (!home || atTop) && !(touch && search)

    /** The device keyboard is used when the user chose it, and always on touch (the TV keyboard would fill the Live search column). */
    fun deviceKeyboard(setting: Boolean, touch: Boolean): Boolean = setting || touch
}
