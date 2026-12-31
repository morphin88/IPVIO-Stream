package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-497: the ready-made designs are readable and leave stored numbers valid. */
class ReadyDesignLogicTest {
    private val full = Look.DESIGNS.filter { it.full != null }
    private val textHi = 0xF4F6FB
    private val textMid = 0xD3D7E2
    private val textLow = 0xA0A6B8

    private fun assertContrast(min: Double, a: Int, b: Int, what: String) =
        assertTrue("$what: " + ThemeMath.contrast(a, b), ThemeMath.contrast(a, b) >= min)

    @Test fun numbersOfExistingDesignsAndBackgroundsAreUnchanged() {
        assertEquals(
            listOf("Nachteule" to (0 to 0), "Vampir" to (10 to 5), "Eisbär" to (8 to 6), "Tiefsee" to (2 to 7), "Waldschrat" to (3 to 8), "Mitternachtssnack" to (6 to 2), "Sonnenbrand" to (4 to 9)),
            Look.DESIGNS.take(7).map { it.name to (it.accent to it.bg) }
        )
        assertTrue(Look.DESIGNS.take(7).all { it.full == null })
        assertEquals(listOf("IPVIO Navy", "Mitternacht", "OLED-Schwarz", "Graphit", "Tiefblau", "Vampir", "Eisfach", "Tiefsee", "Waldboden", "Glut"), Look.BGS.take(10).map { it.name })
        // The number of the custom colour theme is stored, so no colour theme may be added in front of it
        assertEquals(12, Look.CUSTOM)
    }

    @Test fun eightToTenCompleteDesignsThatDiffer() {
        assertTrue(full.size in 8..10)
        assertEquals(Look.DESIGNS.size, Look.DESIGNS.map { it.name }.toSet().size)
        assertEquals(Look.DESIGNS.size, Look.DESIGNS.map { it.accent to it.bg }.toSet().size)
        val looks = full.map { d -> d.full!!.let { listOf(it.style, it.font, it.textScale, it.focus) } }
        assertEquals(looks.size, looks.toSet().size)
    }

    // T-714: the maintainer asked for about 15 designs that only change colours
    @Test fun fifteenDesignsChangeOnlyColours() {
        assertEquals(15, Look.DESIGNS.count { it.full == null })
        assertEquals(listOf("Bordeaux", "Aubergine", "Königsblau", "Moos", "Stahl"), Look.BGS.subList(10, 15).map { it.name })
        // The designs of T-714 are readable on every surface, not only on the page
        Look.DESIGNS.takeLast(8).forEach { d ->
            assertTrue(d.name, d.full == null)
            val b = Look.BGS[d.bg]
            for (ground in listOf(b.surf, b.surf2)) assertContrast(4.5, textLow, ground, d.name)
        }
    }

    @Test fun everyValueIsAnExistingChoice() = Look.DESIGNS.forEach { d ->
        assertTrue(d.name, d.accent in Look.ACCENTS.indices && d.bg in Look.BGS.indices)
        val f = d.full ?: return@forEach
        assertEquals(d.name, d.bg, f.values.bg)
        assertEquals(d.name, f.style, StyleLogic.sanitize(f.style))
        assertTrue(d.name, f.font in 0..6 && f.textScale in 0..3 && f.focus == FocusLogic.sanitize(f.focus))
        assertTrue(d.name, f.values.heroSec in listOf(0, 6, 9, 15))
        assertTrue(d.name, f.values.cardSize in CardSizeLogic.SMALL..CardSizeLogic.LARGE && f.values.cardArt in 0..1 && f.values.previewStyle in 0..1)
    }

    @Test fun mainTextReachesFourAndAHalfInEveryDesign() = Look.DESIGNS.forEach { d ->
        val b = Look.BGS[d.bg]
        for (ground in listOf(b.bg, b.surf, b.surf2)) {
            assertContrast(4.5, textHi, ground, d.name)
            assertContrast(4.5, textMid, ground, d.name)
        }
        // Hint text: also on every surface of a complete design; a colour design of 1.2 keeps its colours, checked on the page only
        assertContrast(4.5, textLow, b.bg, d.name)
        if (d.full != null) { assertContrast(4.5, textLow, b.surf, d.name); assertContrast(4.5, textLow, b.surf2, d.name) }
    }

    @Test fun accentTextAndFocusReadInEveryDesign() = Look.DESIGNS.forEach { d ->
        val b = Look.BGS[d.bg]
        val a = Look.ACCENTS[d.accent]
        assertContrast(4.5, a.highlight, b.bg, d.name + " accent text")
        // The three focus looks: dark ink on white, white on the deep accent, a white ring on the page
        assertContrast(4.5, FocusLogic.INK and 0xFFFFFF, FocusLogic.SHOWN, d.name + " white focus")
        assertContrast(4.5, 0xFFFFFF, ThemeMath.focusFillRgb(a.fill), d.name + " accent focus")
        assertContrast(3.0, 0xFFFFFF, b.surf2, d.name + " focus ring")
        assertContrast(if (d.full != null) 4.5 else 4.0, ThemeMath.onAccent(a.fill), a.fill, d.name + " main button")
    }
}
