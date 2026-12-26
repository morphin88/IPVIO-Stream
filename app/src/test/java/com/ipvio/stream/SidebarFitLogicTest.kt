package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarFitLogicTest {
    @Test fun roomyScreenKeepsDefaultStep() {
        assertEquals(SidebarFitLogic.STEPS.first(), SidebarFitLogic.choose(2000f, 14))
    }

    @Test fun fourteenEntriesOn932DesignPxUseSmallerStep() {
        val s = SidebarFitLogic.choose(932f, 14)
        assertTrue(s.itemH < 56f)
        assertTrue(SidebarFitLogic.needed(14, s) <= 932f)
    }

    @Test fun chosenStepFitsWheneverAnyStepFits() {
        for (n in 1..14) for (h in 500..1200 step 10) {
            val s = SidebarFitLogic.choose(h.toFloat(), n)
            val fits = SidebarFitLogic.STEPS.any { SidebarFitLogic.needed(n, it) <= h }
            if (fits) assertTrue(SidebarFitLogic.needed(n, s) <= h)
        }
    }

    @Test fun nothingFitsFallsBackToMostCompact() {
        assertEquals(SidebarFitLogic.STEPS.last(), SidebarFitLogic.choose(100f, 14))
    }

    @Test fun neededGrowsWithEntryCount() {
        val s = SidebarFitLogic.STEPS.first()
        assertTrue(SidebarFitLogic.needed(12, s) > SidebarFitLogic.needed(11, s))
    }

    private fun groupH(n: Int, s: SidebarFitLogic.Step) = n * s.itemH + (n - 1) * s.gap

    @Test fun fewEntriesSitInTheMiddleOfTheScreen() {
        val s = SidebarFitLogic.STEPS.first()
        val top = SidebarFitLogic.topSpace(1080f, 6, s)
        // the area of the entries is the screen without the top space and the phone search below; the group is centred in it
        val area = 1080f - top - (s.itemH + SidebarFitLogic.FOOTER_PAD)
        val groupTop = top + (area - groupH(6, s)) / 2
        assertEquals(1080f / 2, groupTop + groupH(6, s) / 2, 0.5f)
    }

    @Test fun manyEntriesNeverReachThePhoneSearchOrLeaveTheScreen() {
        for (n in 1..14) for (h in 700..1200 step 10) {
            val s = SidebarFitLogic.choose(h.toFloat(), n)
            if (SidebarFitLogic.needed(n, s) > h) continue
            val top = SidebarFitLogic.topSpace(h.toFloat(), n, s)
            assertTrue(top >= SidebarFitLogic.HEADER)
            assertTrue(top + groupH(n, s) + s.itemH + SidebarFitLogic.FOOTER_PAD <= h)
        }
    }

    @Test fun aColumnWithoutRoomKeepsTheSmallestTopSpace() {
        assertEquals(SidebarFitLogic.HEADER, SidebarFitLogic.topSpace(300f, 14, SidebarFitLogic.STEPS.last()), 0f)
    }
}
