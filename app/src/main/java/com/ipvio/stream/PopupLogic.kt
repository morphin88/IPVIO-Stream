package com.ipvio.stream

/** T-391: where a menu hangs on its element. Pure logic. */
object PopupLogic {
    /** Left edge of the menu: aligned with the start of the element (its right edge when the app is mirrored), always inside the window. */
    fun x(anchorLeft: Int, anchorRight: Int, window: Int, menu: Int, rtl: Boolean): Int =
        (if (rtl) anchorRight - menu else anchorLeft).coerceAtMost((window - menu).coerceAtLeast(0)).coerceAtLeast(0)
}
