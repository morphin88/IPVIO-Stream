package com.ipvio.stream

/**
 * T-224i: decisions of the search that differ on a phone or tablet (touch) from the TV. Pure, no Android imports, so a JVM test covers them.
 * On TV every function returns today's behaviour.
 */
object SearchTouchLogic {
    /**
     * True when the search uses the device keyboard instead of the app keyboard (D9). The setting "systemKeyboard" (its preference key
     * is unchanged) decides on TV; on touch the device keyboard is always used, because the app keyboard (about 527 app dp with the
     * field) does not fit a phone screen. Same rule as [LiveTouchLogic.deviceKeyboard].
     */
    fun deviceKeyboard(setting: Boolean, touch: Boolean): Boolean = LiveTouchLogic.deviceKeyboard(setting, touch)

    /** True when Back leaves the search at once (M20). On touch there is no focus to walk from the hit to the field to the sidebar. */
    fun backLeavesAtOnce(touch: Boolean): Boolean = touch

    /** True when the left panel's area under the field (suggestions, last searches) scrolls and takes the free height. Touch only. */
    fun panelAreaScrolls(touch: Boolean): Boolean = touch

    /** True when the guide search dialog fills the screen with a margin (it is 1180 x 640 dp on TV). Touch only. */
    fun guideDialogFillsScreen(touch: Boolean): Boolean = touch
}
