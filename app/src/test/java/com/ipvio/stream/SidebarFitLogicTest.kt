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
}
