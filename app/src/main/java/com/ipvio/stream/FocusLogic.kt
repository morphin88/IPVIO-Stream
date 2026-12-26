package com.ipvio.stream

/**
 * The focus look the user picks in Appearance > Design and color (pure, no Android imports). Colours are 0xAARRGGBB numbers.
 * White is the default: a white fill with dark ink. Every colour drawn on that fill goes through [onWhite], so light text, accent
 * text, marks and icons stay readable without each screen choosing its own dark colours.
 */
object FocusLogic {
    const val WHITE = 0
    const val ACCENT = 1
    const val OUTLINE = 2

    /** Anything else than the three values (also a missing key) is White. */
    fun sanitize(style: Int): Int = if (style == ACCENT || style == OUTLINE) style else WHITE

    /** Main ink on the white fill (same as [ThemeMath.INK]). */
    const val INK = 0xFF0B0F19.toInt()
    /** Secondary text on white. */
    const val SOFT = 0xFF3D4352.toInt()
    /** Faint signs on white (an arrow at the end of a range): still 3:1. */
    const val DIM = 0xFF737A89.toInt()

    /** Smallest contrast of a mapped colour against the white fill. */
    const val MIN = 4.5
    /** The white fill as it really shows: the default focus indication of Compose lays 10 percent black over a focused element. */
    const val SHOWN = 0xE6E6E6

    /** Fill of a focused element. [deep] = the accent dark enough for white text; [rest] = the fill without focus. */
    fun fill(style: Int, deep: Int, rest: Int): Int = when (sanitize(style)) {
        WHITE -> 0xFFFFFFFF.toInt()
        ACCENT -> deep
        else -> rest
    }

    /** True if the text of a focused element is drawn on white and has to be dark. */
    fun darkInk(style: Int): Boolean = sanitize(style) == WHITE

    /** White ring around a focused element: only for [OUTLINE] (the other two have their fill). */
    fun ring(style: Int): Boolean = sanitize(style) == OUTLINE

    /** Contrast of [argb], laid over white, against the white fill ([SHOWN]). */
    fun contrastOnWhite(argb: Int): Double = ThemeMath.contrast(overWhite(argb), SHOWN)

    private fun overWhite(argb: Int): Int {
        val a = (argb ushr 24) / 255.0
        fun ch(shift: Int) = (((argb shr shift) and 0xFF) * a + 255 * (1 - a) + 0.5).toInt().coerceIn(0, 255)
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /**
     * The colour to draw on the white fill for a colour that was chosen for dark surfaces. A colour that already reads well stays.
     * White and greys become the dark inks; colours (accent, status, star) keep their hue and are darkened. A fully transparent
     * colour (an invisible placeholder) stays.
     */
    fun onWhite(argb: Int): Int {
        val alpha = argb ushr 24
        if (alpha == 0) return argb
        if (contrastOnWhite(argb) >= MIN) return argb
        val rgb = argb and 0xFFFFFF
        val (h, s, v0) = ThemeMath.rgbToHsv(rgb)
        if (s < GREY) return when {
            alpha < 128 -> DIM
            ThemeMath.luminance(rgb) >= BRIGHT && alpha > 220 -> INK
            else -> SOFT
        }
        var v = v0
        var out = ThemeMath.hsv(h, s, v)
        while (ThemeMath.contrast(out, SHOWN) < MIN && v > 0.05f) { v -= 0.01f; out = ThemeMath.hsv(h, s, v) }
        return out or (0xFF shl 24)
    }

    private const val GREY = 0.25f
    private const val BRIGHT = 0.7
}
