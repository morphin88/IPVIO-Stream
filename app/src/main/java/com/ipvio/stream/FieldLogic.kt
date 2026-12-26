package com.ipvio.stream

/**
 * T-460: the fine line that makes an input field visible on every background. A sunken field ([KeyWell]) on "OLED black" is
 * black on black, so the fill alone cannot show where the field is. Pure Kotlin, so a JVM test covers all backgrounds.
 */
object FieldLogic {
    /** Alpha (0 to 255) of the white line at rest. */
    const val EDGE_ALPHA = 0x40

    /** The line must differ at least this much from what lies around the field (WCAG contrast ratio). */
    const val MIN_CONTRAST = 1.5

    /** The colour the line has on [fill] (RGB): white at [EDGE_ALPHA] over it. */
    fun edgeOn(fill: Int): Int {
        fun ch(shift: Int): Int = ((fill shr shift and 0xFF) * (255 - EDGE_ALPHA) + 255 * EDGE_ALPHA) / 255
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
