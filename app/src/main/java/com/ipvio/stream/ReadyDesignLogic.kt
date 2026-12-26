package com.ipvio.stream

/**
 * T-497: what a complete ready-made design sets besides its colour theme and background (no Android imports). Only existing
 * settings: style (corners, home screen, menu, cards), font, text size and focus look. Nothing about a design is stored; the
 * settings land in their usual keys, so a backup and an undo treat them like a choice made by hand.
 */
object ReadyDesignLogic {
    /** Indices into `General.FONTS`. */
    const val OUTFIT = 0
    const val INTER = 1
    const val CONDENSED = 3
    const val SERIF = 4
    const val LIGHT = 5
    const val MONO = 6

    /** Indices into `General.TEXT_SCALES`. */
    const val TEXT_SMALL = 0
    const val TEXT_NORMAL = 1
    const val TEXT_LARGE = 2
    const val TEXT_HUGE = 3

    /** The extra settings of a design. [values] are complete, background included. [line] is the German key of its description. */
    class Full(val style: Int, val values: StyleLogic.Values, val font: Int, val textScale: Int, val focus: Int, val line: String)

    /** The settings of style [id] on background [bg], to be adjusted with `copy`. */
    fun base(id: Int, bg: Int): StyleLogic.Values = StyleLogic.of(id).values.copy(bg = bg)
}
