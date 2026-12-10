package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-217: room the home header keeps for the genre detection card. */
class HeaderRoomLogicTest {
    @Test fun reserve_isCardWidthPlusMarginPlusGapMinusHeaderPadding() {
        // card 250 dp, 22 dp from the edge, header padding 24.5 dp (36 design px at k = 0.68): 250 + 22 + 12 - 24.5
        assertEquals(259.5f, HeaderRoomLogic.reserveDp(250f, 22f, 24.5f), 0.001f)
    }

    @Test fun headerButtons_endLeftOfTheCardWithTheGap() {
        val screen = 1130f; val cardW = 250f; val cardEnd = 22f
        for (headerEnd in listOf(16f, 24.5f, 30f, 48f)) {
            val buttonsRight = screen - headerEnd - HeaderRoomLogic.reserveDp(cardW, cardEnd, headerEnd)
            val cardLeft = screen - cardEnd - cardW
            assertEquals("header padding $headerEnd", HeaderRoomLogic.GAP_DP, cardLeft - buttonsRight, 0.001f)
        }
    }

    @Test fun reserve_isNeverNegative() {
        assertTrue(HeaderRoomLogic.reserveDp(10f, 0f, 400f) >= 0f)
        assertEquals(0f, HeaderRoomLogic.reserveDp(10f, 0f, 400f), 0.0f)
    }
}
