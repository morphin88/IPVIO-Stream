package com.ipvio.stream

/**
 * Picture area for the aspect modes 0 = fit, 1 = crop (fill the screen, cut the overhang), 2 = stretch (issue 10).
 * Pure, without Android, so it can be tested. [ar] = display aspect ratio of the video (width / height).
 */
object AspectLogic {
    /** Size of the video area inside a [w] × [h] screen, centered by the caller. */
    fun box(mode: Int, ar: Float, w: Int, h: Int): Pair<Int, Int> {
        if (ar <= 0f || w <= 0 || h <= 0 || mode == 2) return w to h
        val screen = w.toFloat() / h
        val wider = ar > screen
        return when (mode) {
            // Crop: the short side fills the screen, the long side runs over
            1 -> if (wider) Math.round(h * ar) to h else w to Math.round(w / ar)
            // Fit: the long side fills the screen, bars on the short side
            else -> if (wider) w to Math.round(w / ar) else Math.round(h * ar) to h
        }
    }

    /** Mode 6 "16:9": the largest 16:9 area inside a [w] × [h] screen (bars on the sides of a wider screen, above and below on a taller one). */
    fun box169(w: Int, h: Int): Pair<Int, Int> = box(0, 16f / 9f, w, h)

    /**
     * Mode 7 "Original size": the picture at its own pixel size ([vw] × [vh], pixel shape [par]), never enlarged; a picture
     * larger than the screen is reduced to fit. Without a known size it fills the screen.
     */
    fun original(vw: Int, vh: Int, par: Float, w: Int, h: Int): Pair<Int, Int> {
        if (vw <= 0 || vh <= 0 || w <= 0 || h <= 0) return w to h
        val pw = vw * (if (par > 0f) par else 1f)
        val scale = minOf(1f, w / pw, h / vh.toFloat())
        return Math.round(pw * scale) to Math.round(vh * scale)
    }

    /** True when the video has (almost) the shape of the screen: then fit, crop and stretch look the same. */
    fun sameShape(ar: Float, screen: Float): Boolean = ar > 0f && kotlin.math.abs(ar / screen - 1f) < 0.02f
}
