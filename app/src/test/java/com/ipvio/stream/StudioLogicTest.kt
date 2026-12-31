package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-388: rules of the Appearance studio (settings rail next to the real app). */
class StudioLogicTest {
    @Test fun theFourAppearancePagesOpenTheStudio() {
        val appearance = SettingsGroups.GROUPS.first { it.first == "Aussehen" }.second
        assertEquals(StudioLogic.PAGES, appearance.toSet())
        assertEquals(SettingsNav.HOME, StudioLogic.HOME)
        assertEquals(QuickPanelLogic.PAGE_VIEW, StudioLogic.VIEW)
        assertEquals(QuickPanelLogic.PAGE_HOME, StudioLogic.HOME)
        assertFalse(StudioLogic.isStudio(QuickPanelLogic.PAGE_LIVE))
        assertFalse(StudioLogic.isStudio(-1))
    }

    @Test fun previewAndRailNeverOverlapAndStayInTheWindow() {
        // app dp: TV at 85, 100, 115 and 130 percent, phone in landscape (850 x 392 at 0.72), tablet
        for ((w, h) in listOf(1129f to 635f, 960f to 540f, 835f to 470f, 738f to 415f, 1180f to 544f, 1280f to 800f)) for (rtl in listOf(false, true)) for (dp in listOf(1f, 2f)) {
            val f = StudioLogic.frame(w * dp, h * dp, dp, rtl)
            val right = f.x + w * dp * f.scale; val bottom = f.y + h * dp * f.scale
            assertTrue("$w $rtl", if (rtl) f.x >= f.rail else right <= w * dp - f.rail)
            assertTrue("$w $rtl", f.x > 0 && right < w * dp)
            assertTrue("room for the explanation $w", h * dp - bottom >= StudioLogic.CAPTION_DP * dp - 1f)
            assertTrue("large enough to judge $w: ${f.scale}", f.scale >= 0.4f)
            assertTrue("rail wide enough $w", f.rail >= 320f * dp)
        }
    }

    @Test fun stepsStopAtTheEnds() {
        assertEquals(0, StudioLogic.step(0, 3, -1))
        assertEquals(2, StudioLogic.step(2, 3, 1))
        assertEquals(1, StudioLogic.step(0, 3, 1))
        assertEquals(0, StudioLogic.step(5, 0, 1))
    }

    @Test fun genreBlocksAreFoundByTheirPrefix() {
        assertTrue(StudioLogic.isBlock("sg:Drama", "sg"))
        assertTrue(StudioLogic.isBlock("coll:Slasher", "coll"))   // T-479: one item per smart collection
        assertTrue(StudioLogic.isBlock("resume", "resume"))
        assertFalse(StudioLogic.isBlock("newm", "news"))
        assertFalse(StudioLogic.isBlock("histlive", "hist"))
        assertFalse(StudioLogic.isBlock(null, "hist"))
    }

    private val some = listOf("hero", "tiles", "resume", "chnow", "trend")
    private fun orders(l: List<String>): List<List<String>> = if (l.size <= 1) listOf(l) else l.flatMap { x -> orders(l - x).map { listOf(x) + it } }

    @Test fun theEditorShowsTheOrderOfTheHomeScreen() {
        for (o in orders(some.drop(1)).map { listOf("hero") + it }) for (classic in listOf(true, false)) for (tiles in listOf(true, false)) {
            val shown = StudioLogic.shownOrder(o, classic, tiles)
            assertEquals(o.toSet(), shown.toSet())
            assertEquals(o.size, shown.size)
            assertEquals(BillboardLogic.homeOrder(o, classic, tiles), if (classic || tiles) shown else shown.filter { it != "tiles" })
        }
    }

    @Test fun storedOrderGivesBackWhatWasShown() {
        for (o in orders(some.drop(1)).map { listOf("hero") + it }) for (classic in listOf(true, false)) for (tiles in listOf(true, false)) {
            val stored = StudioLogic.storedOrder(o, classic, tiles)
            assertEquals(o.toSet(), stored.toSet())
            assertEquals(o.filter { it != "tiles" }, StudioLogic.shownOrder(stored, classic, tiles).filter { it != "tiles" })
        }
    }

    @Test fun onePressMovesOneVisiblePlaceAndTheBannerStaysOnTop() {
        val l = listOf("hero", "resume", "chnow", "tiles", "trend")
        val skip = { id: String -> id == "tiles" }
        assertEquals(listOf("hero", "resume", "trend", "chnow", "tiles"), StudioLogic.moveShown(l, "trend", -1, true, { false }).let { StudioLogic.moveShown(it, "trend", -1, true, skip) })
        assertEquals(listOf("hero", "resume", "trend", "chnow", "tiles"), StudioLogic.moveShown(l, "trend", -1, true, skip))
        assertEquals(l, StudioLogic.moveShown(l, "resume", -1, true, skip))
        assertEquals(l, StudioLogic.moveShown(l, "hero", 1, true, skip))
        assertEquals(l, StudioLogic.moveShown(l, "trend", 1, true, skip))
    }

    @Test fun undoGoesBackStepByStep() {
        var h = UndoHistory<Int>()
        assertTrue(h.empty)
        h = h.before("size", 1).before("size", 2).before("clock", 3)
        val (a, rest) = h.undo(4)
        assertEquals(3, a)
        val (b, none) = rest.undo(3)
        assertEquals("several steps of one setting are one undo", 1, b)
        assertTrue(none.empty)
        assertNull(none.undo(1).first)
    }

    @Test fun undoSkipsStepsWithoutEffect() {
        val h = UndoHistory<Int>().before("a", 1).before("b", 5)
        assertEquals(1, h.undo(5).first)
        assertNull(UndoHistory<Int>().before("a", 1).undo(1).first)
    }

    /** T-723: the series shown in the preview of "Series page". */
    @Test fun thePreviewPrefersASeriesWithSeasons() {
        assertEquals(3, StudioLogic.sample(sequenceOf(0, 1, 3, 2)) { it })
        assertEquals("only unread ones: the first", 0, StudioLogic.sample(sequenceOf(0, 1)) { it })
        assertEquals(null, StudioLogic.sample(emptySequence<Int>()) { it })
    }
}
