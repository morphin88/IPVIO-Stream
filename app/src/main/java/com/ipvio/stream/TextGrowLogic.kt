package com.ipvio.stream

/**
 * T-504: cards and rows with a fixed height grow with the text size, so their lines are not cut. Plain Kotlin, so JVM
 * tests cover it.
 */
object TextGrowLogic {
    /** Upper limit for very large system font sizes: beyond it too few rows would fit on the screen. */
    const val MAX = 1.6f

    /** [base] at a font scale of 1 and below; larger text makes it taller in the same ratio. */
    fun height(base: Float, fontScale: Float): Float = base * fontScale.coerceIn(1f, MAX)
}
