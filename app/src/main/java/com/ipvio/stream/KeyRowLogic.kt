package com.ipvio.stream

/** T-402: where the name below a focused button starts inside a one-line button row. Pure Kotlin, covered by a JVM test. */
object KeyRowLogic {
    /**
     * Shift (pixels) of the name, which normally starts at the left edge of its button ([left], window coordinates): back by
     * what would run past the end of the row ([rowEnd]); 0 when it fits or there is no row.
     */
    fun labelShift(left: Float, labelWidth: Int, rowEnd: Float?): Int {
        if (rowEnd == null) return 0
        val over = left + labelWidth - rowEnd
        return if (over > 0f) -over.toInt() else 0
    }
}
