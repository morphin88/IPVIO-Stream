package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The three focus looks: what is filled, and that everything on it can be read in every colour theme and on every background. */
class FocusLogicTest {
    private val white = 0xFFFFFF
    private fun opaque(rgb: Int) = rgb or (0xFF shl 24)

    /** Every accent the app can be set to: the presets (both colours), the swatches and a few extreme own colours. */
    private val accents: List<Pair<Int, Int>> = Look.ACCENTS.map { it.fill to it.highlight } +
        (Look.SWATCHES + listOf(0x000000, 0xFFFFFF, 0xFFFF00, 0x39FF13, 0x0000FF)).flatMap { c ->
            Look.BGS.map { c to ThemeMath.accentFromRgb(c, it.bg).second }
        }

    @Test
    fun whiteIsTheDefaultForEveryoneWhoChoseNothing() {
        assertEquals(FocusLogic.WHITE, FocusLogic.sanitize(0))
        assertEquals(FocusLogic.WHITE, FocusLogic.sanitize(-1))
        assertEquals(FocusLogic.WHITE, FocusLogic.sanitize(99))
        assertEquals(FocusLogic.ACCENT, FocusLogic.sanitize(1))
        assertEquals(FocusLogic.OUTLINE, FocusLogic.sanitize(2))
    }

    @Test
    fun eachLookHasItsFill() {
        val deep = 0xFF123456.toInt()
        val rest = 0xFF222222.toInt()
        assertEquals(opaque(white), FocusLogic.fill(FocusLogic.WHITE, deep, rest))
        assertEquals(deep, FocusLogic.fill(FocusLogic.ACCENT, deep, rest))
        assertEquals(rest, FocusLogic.fill(FocusLogic.OUTLINE, deep, rest))
        assertTrue(FocusLogic.darkInk(FocusLogic.WHITE) && !FocusLogic.darkInk(FocusLogic.ACCENT) && !FocusLogic.darkInk(FocusLogic.OUTLINE))
        assertTrue(FocusLogic.ring(FocusLogic.OUTLINE) && !FocusLogic.ring(FocusLogic.WHITE) && !FocusLogic.ring(FocusLogic.ACCENT))
    }

    @Test
    fun accentTextAndMarksReadOnTheWhiteFill() = accents.forEach { (fill, high) ->
        listOf(fill, high).forEach { rgb ->
            val c = FocusLogic.contrastOnWhite(FocusLogic.onWhite(opaque(rgb)))
            assertTrue("#%06X: $c".format(rgb), c >= FocusLogic.MIN)
        }
    }

    @Test
    fun everyTextAndStatusColourReadsOnTheWhiteFill() {
        // texts (also the see-through greys), status, star, LIVE and the tile hues
        val colours = listOf(
            0xFFFFFFFF, 0xEBFFFFFF, 0xB3FFFFFF, 0x99FFFFFF, 0xFFD7DAE5, 0xFFA6ADBF, 0xFF8B93A7,
            0xFFFF6B6B, 0xFFFFD166, 0xFFFF4D4F, 0xFFFFB020, 0xFF22C55E, 0xFFFF3B5C,
            0xFFF59E0B, 0xFF60A5FA, 0xFFC084FC, 0xFFFB7185, 0xFF2DD4BF
        ).map { it.toInt() } + listOf(Tok.TextHi, Tok.TextMid, Tok.TextLow).map { argb(it) }
        colours.forEach { c ->
            val got = FocusLogic.contrastOnWhite(FocusLogic.onWhite(c))
            assertTrue("%08X: $got".format(c), got >= FocusLogic.MIN)
        }
    }

    @Test
    fun faintSignsKeepTheContrastOfAnIcon() {
        assertTrue(FocusLogic.contrastOnWhite(FocusLogic.onWhite(0x59FFFFFF)) >= 3.0)
    }

    @Test
    fun darkInkAndInvisiblePlaceholdersStay() {
        assertEquals(FocusLogic.INK, FocusLogic.onWhite(FocusLogic.INK))
        assertEquals(0, FocusLogic.onWhite(0))
    }

    @Test
    fun whiteTextReadsOnTheAccentLookInEveryTheme() = accents.forEach { (fill, _) ->
        val deep = FocusLogic.fill(FocusLogic.ACCENT, opaque(ThemeMath.focusFillRgb(fill)), 0)
        assertTrue(ThemeMath.contrast(white, deep and 0xFFFFFF) >= 4.5)
    }

    @Test
    fun theOutlineAndTheWhiteFillStandOutOnEveryBackground() = Look.BGS.forEach { bg ->
        listOf(bg.bg, bg.surf, bg.surf2).forEach { assertTrue(bg.name, ThemeMath.contrast(white, it) >= 3.0) }
    }

    @Test
    fun aDarkFieldKeepsLightLogosReadable() = Look.BGS.forEach { assertTrue(it.name, ThemeMath.contrast(white, it.surf2) >= 4.5) }

    private fun argb(c: androidx.compose.ui.graphics.Color): Int {
        fun b(f: Float) = (f * 255f + 0.5f).toInt()
        return (b(c.alpha) shl 24) or (b(c.red) shl 16) or (b(c.green) shl 8) or b(c.blue)
    }
}
