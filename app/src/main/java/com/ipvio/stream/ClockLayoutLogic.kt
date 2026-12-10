package com.ipvio.stream

/**
 * Placement of the clock and the end time on the player picture (T-208).
 * Corners use the same numbers as the clock setting: 0 top right, 1 top left, 2 bottom right, 3 bottom left.
 * No Android imports, so it runs in JVM tests.
 */
object ClockLayoutLogic {
    /** True for the corners on the right edge (0 and 2): their text is right-aligned. */
    fun rightSide(corner: Int): Boolean = corner == 0 || corner == 2

    /** True when the clock and the end time are both on and share a corner: they are drawn as one column, clock first. */
    fun stacked(clockOn: Boolean, clockCorner: Int, endOn: Boolean, endCorner: Int): Boolean =
        clockOn && endOn && clockCorner == endCorner
}
