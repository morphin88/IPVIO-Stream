package com.ipvio.stream

/**
 * Pure calculation logic for colors and scaling (without Android/Compose, hence testable on its own).
 * Colors are given as a 0xRRGGBB number.
 */
object ThemeMath {
    /** Relative luminance according to WCAG 2.x (0 = black, 1 = white). */
    fun luminance(rgb: Int): Double {
        fun ch(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * ch((rgb shr 16) and 0xFF) + 0.7152 * ch((rgb shr 8) and 0xFF) + 0.0722 * ch(rgb and 0xFF)
    }

    /** Contrast ratio of two colors (1 = equal, 21 = black on white). */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** HSV (h 0..360, s and v 0..1) to 0xRRGGBB. */
    fun hsv(h: Float, s: Float, v: Float): Int {
        val hh = ((h % 360f) + 360f) % 360f / 60f
        val i = hh.toInt()
        val f = hh - i
        val p = v * (1f - s)
        val q = v * (1f - s * f)
        val t = v * (1f - s * (1f - f))
        val (r, g, b) = when (i) {
            0 -> Triple(v, t, p)
            1 -> Triple(q, v, p)
            2 -> Triple(p, v, t)
            3 -> Triple(p, q, v)
            4 -> Triple(t, p, v)
            else -> Triple(v, p, q)
        }
        fun c(x: Float) = (x * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (c(r) shl 16) or (c(g) shl 8) or c(b)
    }

    /**
     * From a freely chosen hue two accent colors are formed that ALWAYS stay readable:
     * - Surface: white text sits on it, contrast at least 4.5 : 1.
     * - Highlight: lies as text or frame on the dark background, contrast at least 4.5 : 1.
     */
    fun accentFromHue(hue: Int, bg: Int = 0x07080C): Pair<Int, Int> {
        var v = 0.92f
        var fill = hsv(hue.toFloat(), 0.62f, v)
        while (contrast(0xFFFFFF, fill) < 4.5 && v > 0.2f) { v -= 0.02f; fill = hsv(hue.toFloat(), 0.62f, v) }
        // Highlight: first make it lighter if that is not enough (e.g. for blue), additionally desaturate.
        val hh = hue + 150f
        var w = 0.80f
        var hi = hsv(hh, 0.70f, w)
        while (contrast(hi, bg) < 4.5 && w < 1f) { w = (w + 0.02f).coerceAtMost(1f); hi = hsv(hh, 0.70f, w) }
        var sat = 0.70f
        while (contrast(hi, bg) < 4.5 && sat > 0f) { sat = (sat - 0.05f).coerceAtLeast(0f); hi = hsv(hh, sat, 1f) }
        return fill to hi
    }

    /** 0xRRGGBB -> floatArrayOf(h 0..360, s 0..1, v 0..1) */
    fun rgbToHsv(rgb: Int): FloatArray {
        val r = ((rgb shr 16) and 0xFF) / 255f
        val g = ((rgb shr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val d = mx - mn
        val h = when {
            d == 0f -> 0f
            mx == r -> 60f * (((g - b) / d) % 6f)
            mx == g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        return floatArrayOf((h + 360f) % 360f, if (mx == 0f) 0f else d / mx, mx)
    }

    /**
     * From a freely chosen color the surface (white text on it, contrast >= 4.5) and
     * highlight (on a dark ground, contrast >= 4.5) are derived. The hue is preserved.
     */
    fun accentFromRgb(rgb: Int, bg: Int = 0x07080C): Pair<Int, Int> {
        val hsv = rgbToHsv(rgb)
        val h = hsv[0]
        val s = hsv[1]
        var v = hsv[2].coerceAtLeast(0.25f)
        var fill = hsv(h, s, v)
        while (contrast(0xFFFFFF, fill) < 4.5 && v > 0.05f) { v -= 0.02f; fill = hsv(h, s, v) }
        var w = maxOf(hsv[2], 0.80f)
        val hs = minOf(s, 0.75f)
        var hi = hsv(h, hs, w)
        while (contrast(hi, bg) < 4.5 && w < 1f) { w = (w + 0.02f).coerceAtMost(1f); hi = hsv(h, hs, w) }
        var sat = hs
        while (contrast(hi, bg) < 4.5 && sat > 0f) { sat = (sat - 0.05f).coerceAtLeast(0f); hi = hsv(h, sat, 1f) }
        return fill to hi
    }

    /** White text on the focus fill of the key look reaches at least this contrast. */
    const val FOCUS_FILL_MIN = 5.0

    /**
     * Focus fill of the key look: the hue of [accent] at the brightness where white text reads well ([FOCUS_FILL_MIN]). Bright
     * accents are darkened, dark ones brightened, so the focus is equally strong in every colour theme.
     */
    fun focusFillRgb(accent: Int): Int {
        val (h, s0, v0) = rgbToHsv(accent)
        var s = s0
        var v = v0
        fun c() = contrast(0xFFFFFF, hsv(h, s, v))
        while (c() < FOCUS_FILL_MIN && v > 0.05f) v -= 0.01f
        while (v < 1f && contrast(0xFFFFFF, hsv(h, s, (v + 0.01f).coerceAtMost(1f))) >= FOCUS_FILL_MIN) v = (v + 0.01f).coerceAtMost(1f)
        while (v >= 1f && s > 0.01f && contrast(0xFFFFFF, hsv(h, s - 0.01f, v)) >= FOCUS_FILL_MIN) s -= 0.01f
        return hsv(h, s, v)
    }

    /** Dark text for very light accent colors (e.g. neon green): company color navy. */
    const val INK = 0x0B0F19

    /** T-215: smallest contrast of an accent mark (icon, line, stripe, selected border) against the page (WCAG 1.4.11). */
    const val MARK_MIN = 3.0

    /**
     * T-215: colour for accent marks on the page background [bg]: colour 1 ([fill]) while it reaches [MARK_MIN], otherwise
     * whichever of colour 1 and colour 2 ([high]) stands out more. Fills behind text keep colour 1 (see [onAccent]).
     */
    fun markRgb(fill: Int, high: Int, bg: Int): Int {
        val cf = contrast(fill, bg)
        if (cf >= MARK_MIN) return fill
        return if (contrast(high, bg) > cf) high else fill
    }

    /** T-396: smallest contrast of an accent surface (main button, checked box) against the page. Every built-in colour theme reaches it on every background. */
    const val FILL_MIN = 1.75

    /**
     * T-396: colour 1 as a surface on [bg]. A freely chosen colour can be almost as dark as the page, then the main button was darker than the buttons next
     * to it. Such a colour is lifted in its own hue (first brighter, then paler) until it stands out; every other colour is returned unchanged.
     */
    fun visibleFillRgb(fill: Int, bg: Int): Int {
        if (contrast(fill, bg) >= FILL_MIN) return fill
        val (h, s0, v0) = rgbToHsv(fill)
        var s = s0
        var v = v0
        while (v < 1f && contrast(hsv(h, s, v), bg) < FILL_LIFT) v = (v + 0.01f).coerceAtMost(1f)
        while (s > 0f && contrast(hsv(h, s, v), bg) < FILL_LIFT) s = (s - 0.01f).coerceAtLeast(0f)
        return hsv(h, s, v)
    }
    private const val FILL_LIFT = 2.2

    /**
     * Text color on an accent surface: white as long as it is well readable (contrast >= 4), otherwise the better readable
     * of white and dark navy. So even very light colors like #39FF13 remain usable as a surface.
     */
    fun onAccent(fill: Int): Int {
        val w = contrast(0xFFFFFF, fill)
        if (w >= 4.0) return 0xFFFFFF
        return if (contrast(INK, fill) > w) INK else 0xFFFFFF
    }

    /** "#2F6FE0", "2f6fe0" or "26E" -> 0xRRGGBB, otherwise null. */
    fun parseHex(text: String): Int? {
        var t = text.trim().removePrefix("#")
        if (t.length == 3) t = t.map { "$it$it" }.joinToString("")
        if (t.length != 6) return null
        return t.toIntOrNull(16)
    }

    fun hexOf(rgb: Int): String = "#" + String.format("%06X", rgb and 0xFFFFFF)

    /** T-069d: fade-in of a new screen in ms by animation level (0 = off, 1 = subtle, 2 = normal). Before: 220 and 380 ms. */
    fun screenEnterMs(motion: Int): Int = when (motion) { 0 -> 0; 1 -> 110; else -> 160 }

    /** T-093: opacity of a new screen in its first frame (before: 0, the screen was invisible until the fade had run). */
    const val SCREEN_ENTER_FROM = 0.7f

    /** T-093: share (1 … 0) of the small downward offset of a new screen at fade value [a] ([SCREEN_ENTER_FROM] … 1). */
    fun screenEnterShift(a: Float): Float = ((1f - a) / (1f - SCREEN_ENTER_FROM)).coerceIn(0f, 1f)

    /** T-069d: soft scrolling to the focused element in ms, for every animation level as before. Before: 280 ms. */
    const val SCROLL_MS = 200

    /** T-070: the same scrolling with "Weak device": short, so a slow device does not animate while the next key arrives. */
    fun scrollMs(weak: Boolean): Int = if (weak) 120 else SCROLL_MS

    /** T-069d: scrolling that keeps the focused row at its height, in ms ("Off": at once). Before: 380 ms. */
    fun pivotScrollMs(motion: Int): Int = if (motion == 0) 1 else 260

    /** T-113 (docs/DESIGN.md section 3): the largest focus scale anywhere in the app. Before: up to 1.18 per element. */
    const val FOCUS_SCALE_MAX = 1.04f

    /** T-113: duration of the focus scale and focus colour change in ms (ease out, no overshoot). */
    const val FOCUS_MS = 160

    /**
     * Scaling on focusing depending on the animation level (0 = off, 1 = subtle, 2 = normal).
     * T-113: the target of every element is capped at [FOCUS_SCALE_MAX], so the whole app grows by the same small step.
     */
    fun focusScale(target: Float, motion: Int): Float {
        val t = target.coerceAtMost(FOCUS_SCALE_MAX)
        return when (motion) {
            0 -> 1f
            1 -> 1f + (t - 1f) * 0.4f
            else -> t
        }
    }

    /**
     * Factor for the whole UI. Auto: devices with a very wide dp range (e.g. Fire TV with 1280 dp)
     * are brought to the design width of 960 dp so nothing looks too small.
     */
    fun uiFactor(mode: Int, screenWidthDp: Int, screenHeightDp: Int = 100_000): Float = when (mode) {
        1 -> 0.85f
        2 -> 1f
        3 -> 1.15f
        4 -> 1.3f
        // Phone in landscape (e.g. 780 x 360 dp): the design is 960 x 540 dp, so scale down so everything fits on the screen
        else -> if (screenWidthDp > 1000) (screenWidthDp / 960f).coerceIn(1f, 2f)
        else minOf(screenWidthDp / 960f, screenHeightDp / 540f, 1f).coerceIn(0.72f, 1f)
    }
}
