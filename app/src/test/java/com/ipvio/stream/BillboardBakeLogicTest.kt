package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class BillboardBakeLogicTest {
    @Test fun fullHdWindowIsBakedAtMostAtTheLargestSize() {
        val s = BillboardBakeLogic.bakeSize(1920, 1080, 1280)
        assertEquals(1280, s.w); assertEquals(720, s.h)
        val k = BillboardBakeLogic.bakeSize(3840, 2160, 3000)
        assertEquals(1280, k.w); assertEquals(720, k.h)
    }

    @Test fun smallSourceKeepsTheBakeNearTheSourceWidth() {
        val s = BillboardBakeLogic.bakeSize(1920, 1080, 780)
        assertEquals(780, s.w); assertEquals(439, s.h)
    }

    @Test fun tinySourceNeverGoesBelowTheMinimumWidth() {
        val s = BillboardBakeLogic.bakeSize(1920, 1080, 342)
        assertEquals(640, s.w); assertEquals(360, s.h)
    }

    @Test fun smallWindowIsNotBakedLargerThanItself() {
        val s = BillboardBakeLogic.bakeSize(960, 540, 1280)
        assertEquals(960, s.w); assertEquals(540, s.h)
        val t = BillboardBakeLogic.bakeSize(400, 300, 0)
        assertEquals(400, t.w); assertEquals(300, t.h)
    }

    @Test fun aspectRatioOfTheWindowIsKept() {
        for ((w, h) in listOf(1920 to 1080, 2560 to 1080, 1280 to 800, 1366 to 768)) {
            val s = BillboardBakeLogic.bakeSize(w, h, 780)
            assertEquals(w.toDouble() / h, s.w.toDouble() / s.h, 0.01)
            assertTrue(s.w <= BillboardBakeLogic.MAX_W && s.h <= BillboardBakeLogic.MAX_H)
        }
    }

    @Test fun unknownWindowGivesAMinimalSize() {
        assertEquals(BillboardBakeLogic.Size(2, 2), BillboardBakeLogic.bakeSize(0, 0, 780))
    }

    @Test fun cropOfAnEqualAspectPictureKeepsAll() {
        val c = BillboardBakeLogic.cropRect(1280, 720, 1920, 1080, 1f, 0f)
        assertEquals(BillboardBakeLogic.Crop(0, 0, 1280, 720), c)
    }

    @Test fun cropOfAWiderWindowCutsHeightAtTopEndAndCenter() {
        // 16:9 picture into 2:1 window: full width, 640 of 720 rows visible
        val top = BillboardBakeLogic.cropRect(1280, 720, 2000, 1000, 1f, 0f)
        assertEquals(0, top.left); assertEquals(0, top.top); assertEquals(1280, top.w); assertEquals(640, top.h)
        val mid = BillboardBakeLogic.cropRect(1280, 720, 2000, 1000, 0.5f, 0.5f)
        assertEquals(40, mid.top); assertEquals(640, mid.h)
    }

    @Test fun cropOfANarrowerWindowCutsWidthAtTheEnd() {
        // 16:9 picture into a 4:3 window: full height 720, 960 of 1280 columns, kept at the right edge (TopEnd)
        val c = BillboardBakeLogic.cropRect(1280, 720, 1440, 1080, 1f, 0f)
        assertEquals(960, c.w); assertEquals(720, c.h); assertEquals(320, c.left); assertEquals(0, c.top)
        val mid = BillboardBakeLogic.cropRect(1280, 720, 1440, 1080, 0.5f, 0.5f)
        assertEquals(160, mid.left)
    }

    @Test fun cropStaysInsideThePicture() {
        for ((sw, sh) in listOf(342 to 513, 780 to 439, 1280 to 720)) for ((dw, dh) in listOf(1920 to 1080, 1280 to 800, 700 to 2000)) for (a in listOf(0f, .5f, 1f)) {
            val c = BillboardBakeLogic.cropRect(sw, sh, dw, dh, a, a)
            assertTrue(c.left >= 0 && c.top >= 0 && c.w >= 1 && c.h >= 1)
            assertTrue(c.left + c.w <= sw && c.top + c.h <= sh)
        }
    }

    @Test fun cacheKeyChangesWithEverythingThatChangesAPixel() {
        val base = BillboardBakeLogic.cacheKey("u", 1920, 1080, true, true, 0f, -1)
        assertEquals(base, BillboardBakeLogic.cacheKey("u", 1920, 1080, true, true, 0f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("v", 1920, 1080, true, true, 0f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("u", 1280, 720, true, true, 0f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("u", 1920, 1080, false, true, 0f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("u", 1920, 1080, true, false, 0f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("u", 1920, 1080, true, true, 0.5f, -1))
        assertNotEquals(base, BillboardBakeLogic.cacheKey("u", 1920, 1080, true, true, 0f, -2))
    }

    @Test fun gradientStopsAreTheOnesOfBeforeT294() {
        assertEquals(listOf(0f to 0f, 0.45f to 0f, 0.62f to 0.6f, 1f to 0.85f), BillboardLogic.verticalFade(true))
        assertEquals(listOf(0f to 0f, 0.38f to 0f, 0.58f to 0.82f, 0.78f to 1f), BillboardLogic.verticalFade(false))
        assertEquals(listOf(0f to 0.90f, 0.25f to 0.82f, 0.45f to 0.66f, 0.62f to 0.55f, 0.75f to 0.25f, 0.88f to 0f), BillboardLogic.READ_SHADE)
    }

    @Test fun gradientStopsRiseAndStayInRange() {
        for (list in listOf(BillboardLogic.FADE_CINEMA, BillboardLogic.FADE_CLASSIC, BillboardLogic.READ_SHADE)) {
            for (i in 1 until list.size) assertTrue(list[i].first > list[i - 1].first)
            for ((p, a) in list) assertTrue(p in 0f..1f && a in 0f..1f)
        }
    }

    @Test fun liveShadesAreOnlyDrawnWhereThereIsNoBakedPicture() {
        assertEquals(0f, BillboardBakeLogic.liveShadeScale(hole = false, hasPicture = true, fading = false, t = 1f), 0f)
        assertEquals(0f, BillboardBakeLogic.liveShadeScale(hole = false, hasPicture = true, fading = true, t = 0.5f), 0f)
        assertEquals(1f, BillboardBakeLogic.liveShadeScale(hole = false, hasPicture = false, fading = false, t = 1f), 0f)
        assertEquals(1f, BillboardBakeLogic.liveShadeScale(hole = true, hasPicture = true, fading = false, t = 1f), 0f)
        assertEquals(1f, BillboardBakeLogic.liveShadeScale(hole = true, hasPicture = false, fading = true, t = 0.2f), 0f)
    }

    @Test fun liveShadesFadeInWhileABakedPictureFadesOut() {
        assertEquals(0.25f, BillboardBakeLogic.liveShadeScale(hole = false, hasPicture = false, fading = true, t = 0.25f), 0f)
        assertEquals(1f, BillboardBakeLogic.liveShadeScale(hole = false, hasPicture = false, fading = true, t = 7f), 0f)
    }

    @Test fun alphaGoesIntoTheDrawOnlyForOneOpaquePicture() {
        assertTrue(BillboardBakeLogic.modulateAlpha(cheap = true, hole = false, hasPicture = true, fading = false))
        assertFalse(BillboardBakeLogic.modulateAlpha(cheap = false, hole = false, hasPicture = true, fading = false))
        assertFalse(BillboardBakeLogic.modulateAlpha(cheap = true, hole = true, hasPicture = true, fading = false))
        assertFalse(BillboardBakeLogic.modulateAlpha(cheap = true, hole = false, hasPicture = false, fading = false))
        assertFalse(BillboardBakeLogic.modulateAlpha(cheap = true, hole = false, hasPicture = true, fading = true))
    }

    private fun cover(fade: Float = 1f, hole: Boolean = false, pic: Boolean = true, fading: Boolean = false, cheap: Boolean = true,
                      b: List<Float> = listOf(0f, 0f, 1920f, 1080f), r: List<Float> = listOf(0f, 0f, 1920f, 1080f)) =
        BillboardBakeLogic.opaqueCover(fade, hole, pic, fading, cheap, b[0], b[1], b[2], b[3], r[0], r[1], r[2], r[3])

    @Test fun rootBackgroundIsSkippedOnlyForAFullyOpaqueFullCover() {
        assertTrue(cover())
        assertTrue(cover(fading = true))   // one-pass cross-fade: old picture opaque, new one over it
        assertFalse(cover(fading = true, cheap = false))   // layered fade blends with the background
        assertFalse(cover(fade = 0.5f))
        assertFalse(cover(fade = 0.998f))
        assertFalse(cover(hole = true))
        assertFalse(cover(pic = false))
    }

    @Test fun rootBackgroundIsKeptWhereThePictureDoesNotReach() {
        assertFalse(cover(b = listOf(0f, 0f, 1900f, 1080f)))      // inset at the right
        assertFalse(cover(b = listOf(40f, 0f, 1920f, 1080f)))     // inset at the left
        assertFalse(cover(b = listOf(0f, 0f, 1920f, 1000f)))      // not down to the bottom
        assertTrue(cover(b = listOf(-10f, -10f, 1930f, 1090f)))   // larger than the root
        assertTrue(cover(b = listOf(0.4f, 0f, 1919.6f, 1080f)))   // half a pixel of tolerance
        assertFalse(cover(r = listOf(0f, 0f, 0f, 0f)))            // an empty root is never "covered"
    }

    @Test fun ownLayerShowsOnlyWhenEverythingIsInPlace() {
        assertTrue(BillboardBakeLogic.layerShowing(own = true, layerHoldsPicture = true, fading = false, fade = 1f, coversWindow = true))
        assertFalse(BillboardBakeLogic.layerShowing(own = false, layerHoldsPicture = true, fading = false, fade = 1f, coversWindow = true))
        assertFalse(BillboardBakeLogic.layerShowing(own = true, layerHoldsPicture = false, fading = false, fade = 1f, coversWindow = true))
        assertFalse(BillboardBakeLogic.layerShowing(own = true, layerHoldsPicture = true, fading = true, fade = 1f, coversWindow = true))
        assertFalse(BillboardBakeLogic.layerShowing(own = true, layerHoldsPicture = true, fading = false, fade = 0.9f, coversWindow = true))
        assertFalse(BillboardBakeLogic.layerShowing(own = true, layerHoldsPicture = true, fading = false, fade = 1f, coversWindow = false))
    }

    @Test fun billboardMustCoverTheWholeWindowForTheOwnLayer() {
        assertTrue(BillboardBakeLogic.coversWindow(0f, 0f, 1920f, 1080f, 1920, 1080))
        assertFalse(BillboardBakeLogic.coversWindow(0f, 0f, 1900f, 1080f, 1920, 1080))
        assertFalse(BillboardBakeLogic.coversWindow(30f, 0f, 1920f, 1080f, 1920, 1080))
        assertFalse(BillboardBakeLogic.coversWindow(0f, 0f, 100f, 100f, 0, 0))
    }

    @Test fun smallBakeIsAtMost960By540AndKeepsTheAspectRatio() {
        val s = BillboardBakeLogic.bakeSize(1920, 1080, 1280, small = true)
        assertEquals(960, s.w); assertEquals(540, s.h)
        val k = BillboardBakeLogic.bakeSize(3840, 2160, 3000, small = true)
        assertEquals(960, k.w); assertEquals(540, k.h)
        val w = BillboardBakeLogic.bakeSize(2560, 1080, 3000, small = true)
        assertTrue(w.w <= 960 && w.h <= 540)
        assertEquals(2560.0 / 1080, w.w.toDouble() / w.h, 0.01)
    }

    @Test fun smallBakeStaysAboveTheMinimumWidthAndBelowItsWindow() {
        assertEquals(640, BillboardBakeLogic.bakeSize(1920, 1080, 342, small = true).w)
        val s = BillboardBakeLogic.bakeSize(800, 450, 1280, small = true)
        assertEquals(800, s.w); assertEquals(450, s.h)
    }

    @Test fun normalBakeIsUnchangedByTheSmallSwitch() {
        assertEquals(BillboardBakeLogic.bakeSize(1920, 1080, 1280), BillboardBakeLogic.bakeSize(1920, 1080, 1280, small = false))
        assertEquals(1280, BillboardBakeLogic.maxW(false)); assertEquals(720, BillboardBakeLogic.maxH(false))
        assertEquals(4, BillboardBakeLogic.cacheSize(false))
    }

    @Test fun smallCacheHoldsAboutAQuarterOfTheBytes() {
        assertEquals(2, BillboardBakeLogic.cacheSize(true))
        val small = BillboardBakeLogic.cacheSize(true) * 960L * 540 * 4
        val normal = BillboardBakeLogic.cacheSize(false) * 1280L * 720 * 4
        assertTrue(small * 3 < normal)
    }

    // ---- T-320c: half-size bake, cache key, group buffer with a live shade

    @Test fun halfBakeIsHalfOfTheNormalBake() {
        val full = BillboardBakeLogic.bakeSize(1920, 1080, 1280)
        val half = BillboardBakeLogic.bakeSize(1920, 1080, 640, half = true)   // the source is decoded at half the size
        assertEquals(BillboardBakeLogic.Size(640, 360), half)
        assertEquals(full.w / 2, half.w)
        assertEquals(full.h / 2, half.h)
        assertEquals(BillboardBakeLogic.Size(640, 360), BillboardBakeLogic.bakeSize(1920, 1080, 0, half = true))   // unknown source width: half of the cap
        assertEquals(BillboardBakeLogic.Size(480, 270), BillboardBakeLogic.bakeSize(1920, 1080, 480, small = true, half = true))
        assertEquals(BillboardBakeLogic.Size(2, 2), BillboardBakeLogic.bakeSize(0, 0, 640, half = true))
        // without half nothing changed
        assertEquals(BillboardBakeLogic.bakeSize(1920, 1080, 1280), BillboardBakeLogic.bakeSize(1920, 1080, 1280, half = false))
    }

    @Test fun halfDecodesTheSourceAtHalfTheSize() {
        assertEquals(1280, BillboardBakeLogic.srcMaxW(false, false))
        assertEquals(640, BillboardBakeLogic.srcMaxW(false, true))
        assertEquals(360, BillboardBakeLogic.srcMaxH(false, true))
        assertEquals(480, BillboardBakeLogic.srcMaxW(true, true))
        assertEquals(270, BillboardBakeLogic.srcMaxH(true, true))
    }

    @Test fun halfAndNormalBakeNeverShareACacheKey() {
        val normal = BillboardBakeLogic.cacheKey("u", 1920, 1080, false, true, 0f, -1)
        val half = BillboardBakeLogic.cacheKey("u", 1920, 1080, false, true, 0f, -1, half = true)
        assertNotEquals(normal, half)
        assertEquals(normal, BillboardBakeLogic.cacheKey("u", 1920, 1080, false, true, 0f, -1, half = false))
        // a picture baked without the reading shade (SHADE_LIVE) has its own key too
        assertNotEquals(normal, BillboardBakeLogic.cacheKey("u", 1920, 1080, false, false, 0f, -1))
    }

    @Test fun aLiveShadeNeedsTheGroupBufferWhileFading() {
        assertTrue(BillboardBakeLogic.modulateAlpha(cheap = true, hole = false, hasPicture = true, fading = false, shadeLive = false))
        assertFalse(BillboardBakeLogic.modulateAlpha(cheap = true, hole = false, hasPicture = true, fading = false, shadeLive = true))
    }

    @Test fun stillPiecesGoIntoALayerOnlyWithoutPictureHoleOrVideo() {
        assertTrue(BillboardBakeLogic.stillLayer(hole = false, hasPicture = false, fading = false, videos = 0))
        assertFalse(BillboardBakeLogic.stillLayer(hole = true, hasPicture = false, fading = false, videos = 0))
        assertFalse(BillboardBakeLogic.stillLayer(hole = false, hasPicture = true, fading = false, videos = 0))
        assertFalse(BillboardBakeLogic.stillLayer(hole = false, hasPicture = false, fading = true, videos = 0))
        assertFalse(BillboardBakeLogic.stillLayer(hole = false, hasPicture = false, fading = false, videos = 1))
    }

    @Test fun gradientsAreCutToTheVideoBoxOnlyForARunningLivePreview() {
        assertTrue(BillboardBakeLogic.shadeVideoBoxOnly(live = true, hole = false, hasPicture = false, fading = false, videos = 2))
        assertFalse(BillboardBakeLogic.shadeVideoBoxOnly(live = false, hole = false, hasPicture = false, fading = false, videos = 1))
        assertFalse(BillboardBakeLogic.shadeVideoBoxOnly(live = true, hole = false, hasPicture = false, fading = false, videos = 0))
        assertFalse(BillboardBakeLogic.shadeVideoBoxOnly(live = true, hole = true, hasPicture = false, fading = false, videos = 1))
        assertFalse(BillboardBakeLogic.shadeVideoBoxOnly(live = true, hole = false, hasPicture = true, fading = false, videos = 1))
        assertFalse(BillboardBakeLogic.shadeVideoBoxOnly(live = true, hole = false, hasPicture = false, fading = true, videos = 1))
    }

    @Test fun videoBoxIsTheTopEndPartOfTheWindow() {
        // 72 % of 1920 = 1382.4, 16:9 = 777.6; rounded outwards with one pixel of room
        assertEquals(BillboardBakeLogic.Box(536, 0, 1921, 779), BillboardBakeLogic.videoBox(1920f, 1080f, rtl = false))
        assertEquals(BillboardBakeLogic.Box(-1, 0, 1384, 779), BillboardBakeLogic.videoBox(1920f, 1080f, rtl = true))
        assertNull(BillboardBakeLogic.videoBox(3000f, 800f, rtl = false))
        assertNull(BillboardBakeLogic.videoBox(0f, 0f, rtl = false))
    }
}
