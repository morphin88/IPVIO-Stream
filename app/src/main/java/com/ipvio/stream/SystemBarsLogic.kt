package com.ipvio.stream

/**
 * System bars and camera cut-out (T-224b, decision D4). No Android imports, so a JVM test can cover it.
 *
 * On phone and tablet the app is a full-screen media app: the status and navigation bars are hidden and come back
 * for a moment with a swipe from the screen edge. The window is drawn into the camera cut-out area on the short
 * edges; the app pads its content by the cut-out so nothing sits under the camera. TV and Fire TV stay as they are.
 */
object SystemBarsLogic {
    /** Android 9 (API 28) is the first version with `layoutInDisplayCutoutMode`. */
    const val CUTOUT_MIN_SDK = 28

    /** Hide the bars and pad for the cut-out: only on a touch device (phone, tablet). */
    fun immersive(c: SizeClass): Boolean = SizeClassLogic.isTouch(c)

    /** Draw into the cut-out area on the short edges; older Android has no such mode. */
    fun useCutoutMode(c: SizeClass, sdk: Int): Boolean = immersive(c) && sdk >= CUTOUT_MIN_SDK
}
