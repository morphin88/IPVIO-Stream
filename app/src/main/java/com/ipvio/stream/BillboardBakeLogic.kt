package com.ipvio.stream

/**
 * T-294: rules for the baked billboard picture (picture, theme background, reading shade, fade from the bottom and darkening in
 * one opaque bitmap). Pure logic, no Android imports, covered by JVM tests.
 */
object BillboardBakeLogic {
    /** Largest baked size (the window is never baked bigger; the draw scales it up). */
    const val MAX_W = 1280
    const val MAX_H = 720

    /** Smallest baked width for a large window: a small source picture must not make the gradients coarse. */
    const val MIN_W = 640

    /** Entries of the LRU cache (about 3.7 MB each at the largest size). */
    const val CACHE_SIZE = 4

    /**
     * T-307d: smaller bake for devices with little memory (`DevicePerf.profile.smallImages`: "Weak device", and "Automatic" on a 1 GB
     * device since T-307c): at most 960 x 540 (about 2 MB each) and two entries, so the cache holds about 4 MB instead of about 15 MB.
     * The draw scales the picture up to the window, so it is softer on a 1080p TV.
     */
    const val SMALL_MAX_W = 960
    const val SMALL_MAX_H = 540
    const val SMALL_CACHE_SIZE = 2

    fun maxW(small: Boolean): Int = if (small) SMALL_MAX_W else MAX_W
    fun maxH(small: Boolean): Int = if (small) SMALL_MAX_H else MAX_H

    /** T-320c: largest size the source picture is decoded at; with [half] (bit BAKE_HALF) half of [maxW] / [maxH]. */
    fun srcMaxW(small: Boolean, half: Boolean): Int = if (half) maxOf(2, maxW(small) / 2) else maxW(small)
    fun srcMaxH(small: Boolean, half: Boolean): Int = if (half) maxOf(2, maxH(small) / 2) else maxH(small)
    fun cacheSize(small: Boolean): Int = if (small) SMALL_CACHE_SIZE else CACHE_SIZE

    /** Size of the baked bitmap. */
    data class Size(val w: Int, val h: Int)

    /**
     * Baked size for a window of [windowW] x [windowH]: the window size scaled down to at most [MAX_W] x [MAX_H], and not
     * wider than the source picture [srcW] (0 = unknown) as long as that stays above [MIN_W]: more pixels than the source has
     * add nothing to the picture. The aspect ratio of the window is kept.
     */
    fun bakeSize(windowW: Int, windowH: Int, srcW: Int, small: Boolean = false, half: Boolean = false): Size {
        if (windowW <= 0 || windowH <= 0) return Size(2, 2)
        if (half) {
            // T-320c (test builds, BAKE_HALF): half the width and height of the normal bake. The source is decoded at half the size ([srcMaxW]),
            // so its width is doubled here to get the size the normal bake would have had.
            val full = bakeSize(windowW, windowH, if (srcW > 0) srcW * 2 else 0, small)
            return Size(maxOf(2, Math.round(full.w / 2f)), maxOf(2, Math.round(full.h / 2f)))
        }
        val cap = minOf(1f, maxW(small).toFloat() / windowW, maxH(small).toFloat() / windowH)
        val floor = minOf(cap, MIN_W.toFloat() / windowW)
        val bySrc = if (srcW > 0) srcW.toFloat() / windowW else cap
        val s = bySrc.coerceIn(floor, cap)
        return Size(maxOf(2, Math.round(windowW * s)), maxOf(2, Math.round(windowH * s)))
    }

    /** Part of the source picture that stays visible (source pixels). */
    data class Crop(val left: Int, val top: Int, val w: Int, val h: Int)

    /**
     * Same cut as `ContentScale.Crop`: the picture is scaled until it covers [dstW] x [dstH], the overhang is cut at the side given by
     * [alignX] and [alignY] (0 = start, 0.5 = centre, 1 = end). Home uses TopEnd (1, 0), the cinema view Center (0.5, 0.5).
     */
    fun cropRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int, alignX: Float, alignY: Float): Crop {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) return Crop(0, 0, maxOf(srcW, 1), maxOf(srcH, 1))
        val scale = maxOf(dstW.toFloat() / srcW, dstH.toFloat() / srcH)
        val vw = minOf(srcW.toFloat(), dstW / scale)
        val vh = minOf(srcH.toFloat(), dstH / scale)
        val left = ((srcW - vw) * alignX.coerceIn(0f, 1f)).toInt()
        val top = ((srcH - vh) * alignY.coerceIn(0f, 1f)).toInt()
        return Crop(left, top, minOf(srcW - left, Math.round(vw)).coerceAtLeast(1), minOf(srcH - top, Math.round(vh)).coerceAtLeast(1))
    }

    /**
     * Key of a baked picture: everything that changes a pixel. The reading shade and darkening ([dim]) are part of the bitmap, so a
     * title seen in Search ([dim] 0.5) and on Home do not share an entry; [bgArgb] is the theme background (a theme change bakes again).
     */
    fun cacheKey(url: String, windowW: Int, windowH: Int, cinema: Boolean, readShade: Boolean, dim: Float, bgArgb: Int, half: Boolean = false): String =
        "$url|${windowW}x$windowH|${if (cinema) "c" else "k"}|${if (readShade) "s" else "-"}|${Math.round(dim * 1000)}|$bgArgb" +
            (if (half) "|half" else "")   // T-320c: the half-size bake never mixes with the normal one; the normal key is unchanged

    /**
     * T-295: share of the live shades (reading shade, fade from the bottom, darkening) that are drawn over the content, 0..1.
     * A baked picture carries its own shades, so none are drawn over it; with a hole for the trailer, without a baked picture (live channel,
     * placeholder, first picture still being made) they are drawn fully; while a baked picture fades out to a title without one they fade in
     * with the progress [t] of that fade, so the sum stays the same.
     */
    fun liveShadeScale(hole: Boolean, hasPicture: Boolean, fading: Boolean, t: Float): Float = when {
        hole -> 1f
        hasPicture -> 0f
        fading -> t.coerceIn(0f, 1f)
        else -> 1f
    }

    /**
     * T-295: true when the fade of the whole billboard may go into the draw as paint alpha (`ModulateAlpha`) instead of a group buffer: only
     * while nothing but one opaque baked picture is drawn, because then both give the same pixels.
     */
    fun modulateAlpha(cheap: Boolean, hole: Boolean, hasPicture: Boolean, fading: Boolean, shadeLive: Boolean = false): Boolean =
        cheap && !hole && hasPicture && !fading && !shadeLive   // T-320c: a picture plus a shade over it are two draws, so only a group buffer gives the same pixels

    /**
     * T-296: true when the billboard paints the whole root rect (r...) opaque in this frame, so the root background can be left out:
     * the billboard is fully faded in ([fade] at least 0.999, nothing while it fades), no hole for a trailer, a baked picture is there
     * (and, while two pictures fade, the fade is the one-pass way [cheap]: the old layered way blends with the background) and the
     * billboard's bounds (b...) contain the root's (r...), with half a pixel of tolerance.
     */
    fun opaqueCover(
        fade: Float, hole: Boolean, hasPicture: Boolean, fading: Boolean, cheap: Boolean,
        bl: Float, bt: Float, br: Float, bb: Float, rl: Float, rt: Float, rr: Float, rb: Float
    ): Boolean =
        fade >= 0.999f && !hole && hasPicture && (!fading || cheap) &&
            bl <= rl + 0.5f && bt <= rt + 0.5f && br >= rr - 0.5f && bb >= rb - 0.5f && rr > rl && rb > rt

    /**
     * T-297 (bit OWN_LAYER): true when the picture is on the own layer behind the window and the app draws no picture and no background there:
     * the layer was asked for, it shows exactly the picture of the shown title, no fade between two pictures runs, the billboard is fully
     * faded in, and the billboard covers the whole window (so the root fill, which is skipped for a full cover, cannot hide the layer).
     */
    fun layerShowing(own: Boolean, layerHoldsPicture: Boolean, fading: Boolean, fade: Float, coversWindow: Boolean): Boolean =
        own && layerHoldsPicture && !fading && fade >= 0.999f && coversWindow

    /** T-297: the billboard bounds (b...) contain the whole window of [winW] x [winH] pixels, half a pixel of tolerance. */
    fun coversWindow(bl: Float, bt: Float, br: Float, bb: Float, winW: Int, winH: Int): Boolean =
        winW > 0 && winH > 0 && bl <= 0.5f && bt <= 0.5f && br >= winW - 0.5f && bb >= winH - 0.5f
}
