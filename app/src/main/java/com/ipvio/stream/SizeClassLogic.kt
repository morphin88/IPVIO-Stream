package com.ipvio.stream

/** The three device classes the layout can follow (T-140). TV = remote, TABLET and PHONE = touch. */
enum class SizeClass { TV, TABLET, PHONE }

/**
 * Which device class a screen is drawn for (without Android, testable).
 *
 * The class comes from two facts the app already has: whether the device is a phone or tablet at all
 * (`MobilePrefs.isMobile`: no Leanback or Fire TV feature, touchscreen present) and the smallest screen width in dp.
 * The smallest width does not change when the device is rotated, so the class stays the same in both landscape positions.
 * The 600 dp border is the one Android itself uses for tablets (`sw600dp`).
 */
object SizeClassLogic {
    /** Smallest width (dp) from which a touch device counts as a tablet. */
    const val TABLET_MIN_SW_DP = 600

    /** Smallest size (dp) of a touch target; Android guideline. Not used on TV (remote). */
    const val TOUCH_MIN_DP = 48

    fun of(isMobile: Boolean, smallestWidthDp: Int): SizeClass = when {
        !isMobile -> SizeClass.TV
        smallestWidthDp >= TABLET_MIN_SW_DP -> SizeClass.TABLET
        else -> SizeClass.PHONE
    }

    /** Minimum size of a touch target in dp for the class; 0 on TV, where the focus ring marks the target. */
    fun touchMinDp(c: SizeClass): Int = if (c == SizeClass.TV) 0 else TOUCH_MIN_DP

    /** True when taps are the main input (tablet and phone). */
    fun isTouch(c: SizeClass): Boolean = c != SizeClass.TV
}
