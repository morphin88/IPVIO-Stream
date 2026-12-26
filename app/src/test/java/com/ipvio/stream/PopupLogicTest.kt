package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-391: a menu hangs on the start edge of its element, also in a mirrored app. */
class PopupLogicTest {
    @Test fun startsAtTheLeftEdge() = assertEquals(100, PopupLogic.x(100, 200, 960, 300, rtl = false))
    @Test fun mirroredItEndsAtTheRightEdge() = assertEquals(500, PopupLogic.x(700, 800, 960, 300, rtl = true))
    @Test fun staysInsideTheWindow() {
        assertEquals(660, PopupLogic.x(900, 950, 960, 300, rtl = false))
        assertEquals(0, PopupLogic.x(10, 90, 960, 300, rtl = true))
        assertEquals(0, PopupLogic.x(10, 90, 200, 300, rtl = false))
    }
}
