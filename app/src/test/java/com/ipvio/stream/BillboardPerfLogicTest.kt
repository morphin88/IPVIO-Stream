package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillboardPerfLogicTest {
    @Test fun missingEmptyOrBrokenTextGivesZero() {
        assertEquals(0, BillboardPerfLogic.parse(null))
        assertEquals(0, BillboardPerfLogic.parse(""))
        assertEquals(0, BillboardPerfLogic.parse("  "))
        assertEquals(0, BillboardPerfLogic.parse("abc"))
        assertEquals(0, BillboardPerfLogic.parse("-3"))
    }

    @Test fun decimalNumbersAreRead() {
        assertEquals(1, BillboardPerfLogic.parse("1"))
        assertEquals(5, BillboardPerfLogic.parse(" 5 "))
        assertEquals(15, BillboardPerfLogic.parse("15"))
    }

    @Test fun unknownBitsAreCutOff() {
        assertEquals(31, BillboardPerfLogic.parse("31"))
        assertEquals(255, BillboardPerfLogic.parse("255"))
        // T-320a/b: 256 and 4194304 are bits now; the first number above every bit (2^30) is cut off
        assertEquals(256, BillboardPerfLogic.parse("256"))
        assertEquals(4194304, BillboardPerfLogic.parse("4194304"))
        assertEquals(0, BillboardPerfLogic.parse("1073741824"))
        assertEquals(1, BillboardPerfLogic.parse("1073741825"))
    }

    @Test fun bitsAreTestedOneByOne() {
        val m = BillboardPerfLogic.NO_SETTLE or BillboardPerfLogic.NO_CHEAP_FADE
        assertTrue(BillboardPerfLogic.has(m, BillboardPerfLogic.NO_SETTLE))
        assertFalse(BillboardPerfLogic.has(m, BillboardPerfLogic.NO_BAKE))
        assertTrue(BillboardPerfLogic.has(m, BillboardPerfLogic.NO_CHEAP_FADE))
        assertFalse(BillboardPerfLogic.has(m, BillboardPerfLogic.DRAW_HIDDEN))
        assertFalse(BillboardPerfLogic.has(0, BillboardPerfLogic.OWN_LAYER))
    }

    @Test fun bitValuesAreTheOnesOfTheMeasurementPlan() {
        assertEquals(listOf(1, 2, 4, 8, 16), listOf(
            BillboardPerfLogic.NO_SETTLE, BillboardPerfLogic.NO_BAKE, BillboardPerfLogic.NO_CHEAP_FADE,
            BillboardPerfLogic.DRAW_HIDDEN, BillboardPerfLogic.OWN_LAYER))
    }

    @Test fun newHomeFrameBitsFollowTheOldOnes() {
        assertEquals(listOf(32, 64, 128), listOf(
            BillboardPerfLogic.NO_HERO_BAKE, BillboardPerfLogic.NO_HW_BITMAP, BillboardPerfLogic.NO_LEAN_CARDS))
        assertTrue(BillboardPerfLogic.describe(32 or 64 or 128).contains("Hero baking off, hardware bitmaps off, card underlay kept"))
    }

    @Test fun onlyDebugAndBenchBuildsAllowTheMask() {
        assertTrue(BillboardPerfLogic.allowed(true, "debug"))
        assertTrue(BillboardPerfLogic.allowed(false, "bench"))
        assertFalse(BillboardPerfLogic.allowed(false, "release"))
        assertFalse(BillboardPerfLogic.allowed(false, ""))
    }

    @Test fun describeNamesTheSwitchedBits() {
        assertEquals("Billboard mask: 0 (all new on)", BillboardPerfLogic.describe(0))
        assertEquals("Billboard mask: 5 (focus rest off, cheap fade off)", BillboardPerfLogic.describe(5))
        assertTrue(BillboardPerfLogic.describe(8).contains("covered backgrounds drawn"))
    }

    @Test fun t320aBitsFollowTheOldOnesAndKeepTheirValues() {
        assertEquals(listOf(256, 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536, 131072, 262144, 524288, 1048576, 2097152), listOf(
            BillboardPerfLogic.NO_HERO_PIC, BillboardPerfLogic.NO_HERO_TEXT, BillboardPerfLogic.NO_CARD_ZOOM, BillboardPerfLogic.NO_LIST_LAYER,
            BillboardPerfLogic.NO_LIST_CLIP, BillboardPerfLogic.NO_BB_INFO, BillboardPerfLogic.NO_BB_BACKDROP, BillboardPerfLogic.HERO_LOW_RES,
            BillboardPerfLogic.HERO_CUT, BillboardPerfLogic.HERO_CALM_KEYS, BillboardPerfLogic.NO_WIDE_ZOOM, BillboardPerfLogic.NO_PARALLAX,
            BillboardPerfLogic.NO_HERO_LAYER, BillboardPerfLogic.SCROLL_CUT))
        assertEquals(listOf(1, 2, 4, 8, 16, 32, 64, 128), listOf(
            BillboardPerfLogic.NO_SETTLE, BillboardPerfLogic.NO_BAKE, BillboardPerfLogic.NO_CHEAP_FADE, BillboardPerfLogic.DRAW_HIDDEN,
            BillboardPerfLogic.OWN_LAYER, BillboardPerfLogic.NO_HERO_BAKE, BillboardPerfLogic.NO_HW_BITMAP, BillboardPerfLogic.NO_LEAN_CARDS))
    }

    @Test fun diagnosisAndCandidateBitsDoNotOverlapAndCoverEveryNewBit() {
        assertEquals(0, BillboardPerfLogic.DIAGNOSIS and BillboardPerfLogic.CANDIDATES)
        assertEquals(0x3FFF00, BillboardPerfLogic.DIAGNOSIS or BillboardPerfLogic.CANDIDATES)
        assertEquals(0x3FFFFFFF, BillboardPerfLogic.ALL_BITS)
    }

    @Test fun everyBitIsNamedAndTheAllBitsMaskHasNoUnnamedPart() {
        val text = BillboardPerfLogic.describe(BillboardPerfLogic.ALL_BITS)
        // 30 bits, 30 names: separated by ", "
        assertEquals(30, text.substringAfter("(").substringBeforeLast(")").split(", ").size)
        assertTrue(text.contains("Hero picture off"))
        assertTrue(text.contains("scroll cut"))
    }

    @Test fun sweepStartsAtZeroHasEveryNewBitAloneAndEndsWithAllCandidates() {
        val m = BillboardPerfLogic.sweepMasks()
        assertEquals(0, m.first())
        assertEquals(BillboardPerfLogic.CANDIDATES, m.last())
        assertEquals(16, m.size)
        assertEquals(m.size, m.toSet().size)
        for (bit in listOf(256, 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536, 131072, 262144, 524288, 1048576, 2097152)) assertTrue(bit in m)
        assertTrue(m.all { it == BillboardPerfLogic.parse(it.toString()) })
    }

    @Test fun describeNamesTheNewBits() {
        assertEquals("Billboard mask: 256 (Hero picture off)", BillboardPerfLogic.describe(256))
        assertEquals("Billboard mask: 65536 (Hero cut)", BillboardPerfLogic.describe(65536))
        assertTrue(BillboardPerfLogic.describe(BillboardPerfLogic.CANDIDATES).contains("Hero half resolution"))
    }

    @Test fun t320bBitsKeepTheirValuesAndDoNotOverlap() {
        assertEquals(listOf(4194304, 8388608, 16777216, 33554432, 67108864, 134217728, 268435456, 536870912), listOf(
            BillboardPerfLogic.NO_LIVE_PREVIEW, BillboardPerfLogic.NO_TRAILER, BillboardPerfLogic.NO_BB_PIC, BillboardPerfLogic.NO_BB_FADE,
            BillboardPerfLogic.NO_READ_SHADE, BillboardPerfLogic.LIVE_LATE, BillboardPerfLogic.LIVE_KEYS, BillboardPerfLogic.LIVE_SURFACE))
        // the two groups overlap only in NO_BB_FADE (a cut is a diagnosis and a candidate)
        assertEquals(BillboardPerfLogic.NO_BB_FADE, BillboardPerfLogic.BACKDROP_DIAGNOSIS and BillboardPerfLogic.BACKDROP_CANDIDATES)
        assertEquals(0, (BillboardPerfLogic.BACKDROP_DIAGNOSIS or BillboardPerfLogic.BACKDROP_CANDIDATES) and
            (BillboardPerfLogic.DIAGNOSIS or BillboardPerfLogic.CANDIDATES or 0xFF))
        assertEquals(0x3FC00000 or 0, BillboardPerfLogic.BACKDROP_DIAGNOSIS or BillboardPerfLogic.BACKDROP_CANDIDATES)
        assertEquals(973078528, BillboardPerfLogic.BACKDROP_CANDIDATES)
    }

    @Test fun backdropSweepListHasAllMasksOnce() {
        val l = BillboardPerfLogic.backdropSweepMasks()
        assertEquals(0, l.first())
        assertEquals(16384, l[1])
        assertEquals(12, l.size)
        assertEquals(l.size, l.toSet().size)
        assertEquals(BillboardPerfLogic.BACKDROP_CANDIDATES, l.last())
        assertTrue(l.contains(BillboardPerfLogic.OWN_LAYER))
        // every mask survives parse (no unknown bit)
        l.forEach { assertEquals(it, BillboardPerfLogic.parse(it.toString())) }
        // the T-320a sweep is unchanged
        assertEquals(16, BillboardPerfLogic.sweepMasks().size)
    }

    @Test fun livePreviewDelayAndKeyEpoch() {
        assertEquals(1_500L, LivePreviewLogic.startDelayMs(1_500L, false))
        assertEquals(3_000L, LivePreviewLogic.startDelayMs(1_500L, true))
        assertEquals(5_000L, LivePreviewLogic.startDelayMs(5_000L, true))
        assertEquals(0, LivePreviewLogic.keyEpoch(7, false))
        assertEquals(7, LivePreviewLogic.keyEpoch(7, true))
        assertTrue(LivePreviewLogic.keyEpoch(8, true) != LivePreviewLogic.keyEpoch(7, true))
    }

    // ---- T-320c: the second mask with the bake candidates

    @Test fun secondMaskBitsAreDistinctAndTheOldMaskIsUntouched() {
        assertEquals(1, BillboardBakeMask.BAKE_HALF)
        assertEquals(2, BillboardBakeMask.SETTLE_LONG)
        assertEquals(4, BillboardBakeMask.SHADE_LIVE)
        assertEquals(8, BillboardBakeMask.BAKE_IDLE)
        assertEquals(15, BillboardBakeMask.ALL_CANDIDATES)
        // the first mask: no old value moved, the highest bit in use is still LIVE_SURFACE, bit 30 stays free
        assertEquals(536870912, BillboardPerfLogic.LIVE_SURFACE)
        assertEquals(0, BillboardPerfLogic.ALL_BITS and 1073741824)
        assertEquals(2, BillboardPerfLogic.NO_BAKE)
        assertEquals(64, BillboardPerfLogic.NO_HW_BITMAP)
        assertEquals(16384, BillboardPerfLogic.NO_BB_BACKDROP)
        // the first mask does not know the new bits as its own: a number is still cut to the old bits
        assertEquals(BillboardPerfLogic.ALL_BITS, BillboardPerfLogic.parse("1073741823"))
    }

    @Test fun secondMaskParsing() {
        assertEquals(0, BillboardBakeMask.parse(null))
        assertEquals(0, BillboardBakeMask.parse(""))
        assertEquals(0, BillboardBakeMask.parse("x"))
        assertEquals(0, BillboardBakeMask.parse("-1"))
        assertEquals(5, BillboardBakeMask.parse(" 5 "))
        // T-342a: bit 16 (LIGHT_BACKDROP); T-524: bit 32 (STILL_OLD); 64 and above are still cut
        assertEquals(63, BillboardBakeMask.parse("255"))
        assertEquals(16, BillboardBakeMask.parse("16"))
        assertEquals(32, BillboardBakeMask.parse("32"))
        assertEquals(0, BillboardBakeMask.parse("64"))
        assertEquals(listOf(0 to 0, BillboardPerfLogic.NO_BB_BACKDROP to 0, 0 to BillboardBakeMask.STILL_OLD), BillboardBakeMask.stillSweepPairs())
    }

    @Test fun describeKeepsTheOldTextAndNamesTheNewBits() {
        assertEquals("Billboard mask: 0 (all new on)", BillboardPerfLogic.describe(0))
        assertEquals(BillboardPerfLogic.describe(64), BillboardPerfLogic.describe(64, 0))
        val d = BillboardPerfLogic.describe(64, 5)
        assertTrue(d.startsWith("Billboard mask: 64 + 5 ("))
        assertTrue(d.contains("hardware bitmaps off"))
        assertTrue(d.contains("bake half size"))
        assertTrue(d.contains("reading shade drawn live"))
        assertFalse(d.contains("settle 700 ms"))
        assertTrue(BillboardPerfLogic.describe(0, 15).contains("bake waits for key rest"))
    }

    @Test fun bakeSweepPairs() {
        val l = BillboardBakeMask.sweepPairs()
        assertEquals(10, l.size)
        assertEquals(l.size, l.toSet().size)
        assertEquals(0 to 0, l.first())
        assertEquals(listOf(0 to 0, 16384 to 0, 2 to 0, 64 to 0), l.take(4))
        assertEquals(listOf(1, 2, 4, 8), l.subList(4, 8).map { it.second })
        assertTrue(l.subList(4, 8).all { it.first == 0 })
        assertEquals(0 to 15, l[8])
        assertEquals(64 to 15, l.last())
        l.forEach { (m, m2) -> assertEquals(m, BillboardPerfLogic.parse(m.toString())); assertEquals(m2, BillboardBakeMask.parse(m2.toString())) }
        assertEquals(l, BillboardPerfLogic.bakeSweepPairs())
        // the older sweeps are unchanged
        assertEquals(16, BillboardPerfLogic.sweepMasks().size)
        assertEquals(12, BillboardPerfLogic.backdropSweepMasks().size)
    }

    // ---- T-342a: the light backdrop (modelled on IMD TV)

    @Test fun lightBackdropBitIsSeparateFromTheBakeCandidates() {
        assertEquals(16, BillboardBakeMask.LIGHT_BACKDROP)
        assertEquals(15, BillboardBakeMask.ALL_CANDIDATES)
        assertEquals(0, BillboardBakeMask.ALL_CANDIDATES and BillboardBakeMask.LIGHT_BACKDROP)
        assertEquals(63, BillboardBakeMask.ALL_BITS)
        assertTrue(LightBackdropLogic.on(16))
        assertTrue(LightBackdropLogic.on(31))
        assertFalse(LightBackdropLogic.on(15))
        assertFalse(LightBackdropLogic.on(0))
        assertTrue(BillboardPerfLogic.describe(0, 16).contains("light backdrop"))
        assertFalse(BillboardPerfLogic.describe(0, 15).contains("light backdrop"))
    }

    @Test fun lightSweepPairs() {
        val l = BillboardBakeMask.lightSweepPairs()
        assertEquals(listOf(0 to 0, 16384 to 0, 0 to 16), l)
        l.forEach { (m, m2) -> assertEquals(m, BillboardPerfLogic.parse(m.toString())); assertEquals(m2, BillboardBakeMask.parse(m2.toString())) }
    }

    @Test fun lightBackdropFadesRunFromEdgeToEdge() {
        for (stops in listOf(LightBackdropLogic.LEFT_FADE, LightBackdropLogic.BOTTOM_FADE)) {
            assertEquals(0f, stops.first().first, 0f)
            assertEquals(1f, stops.last().first, 0f)
            stops.zipWithNext().forEach { (a, b) -> assertTrue(a.first < b.first) }
            stops.forEach { (_, alpha) -> assertTrue(alpha in 0f..1f) }
        }
        // the left fade starts in the plain background and ends clear; the bottom fade starts clear and ends in the background
        assertEquals(1f, LightBackdropLogic.LEFT_FADE.first().second, 0f)
        assertEquals(0f, LightBackdropLogic.LEFT_FADE.last().second, 0f)
        assertEquals(0f, LightBackdropLogic.BOTTOM_FADE.first().second, 0f)
        assertEquals(1f, LightBackdropLogic.BOTTOM_FADE.last().second, 0f)
        // the same box as the live channel (LiveBackdropBox: 72 % of the width, 16:9)
        assertEquals(0.72f, LightBackdropLogic.WIDTH, 0f)
        assertEquals(16f / 9f, LightBackdropLogic.ASPECT, 0f)
    }

    @Test fun keyRestIsReachedOnlyWithoutAKey() {
        assertEquals(300L, BakeIdleLogic.REST_MS)
        assertTrue(BakeIdleLogic.rested(4, 4))
        assertFalse(BakeIdleLogic.rested(4, 5))
    }
}
