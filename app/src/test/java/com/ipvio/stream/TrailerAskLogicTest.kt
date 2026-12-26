package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-643: "Trailer" in the card menu of Home plays the trailer of that title in the big preview. */
class TrailerAskLogicTest {
    @Test
    fun homeSwitchStillTurnsTheTrailerOnForEveryTitle() {
        assertTrue(BillboardLogic.trailerSetting(home = true, askedId = null, focusedId = "a"))
    }

    @Test
    fun askedTitlePlaysWithTheHomeSwitchOff() {
        assertTrue(BillboardLogic.trailerSetting(home = false, askedId = "a", focusedId = "a"))
    }

    @Test
    fun otherTitlesStayOffWithTheHomeSwitchOff() {
        assertFalse(BillboardLogic.trailerSetting(home = false, askedId = "a", focusedId = "b"))
        assertFalse(BillboardLogic.trailerSetting(home = false, askedId = null, focusedId = "a"))
    }

    @Test
    fun askedTrailerStartsAtOnce() {
        assertEquals(0L, BillboardLogic.trailerDelayMs(asked = true))
        assertEquals(TrailerLogic.PREVIEW_DELAY_MS, BillboardLogic.trailerDelayMs(asked = false))
    }
}
