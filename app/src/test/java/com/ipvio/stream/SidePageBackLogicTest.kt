package com.ipvio.stream

import com.ipvio.stream.SidePageBackLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class SidePageBackLogicTest {
    @Test fun backFromThePageGoesToTheMenuOnTv() = assertEquals(Step.TO_MENU, SidePageBackLogic.step(touch = false, inSidebar = false))

    @Test fun backInTheMenuGoesHome() = assertEquals(Step.HOME, SidePageBackLogic.step(touch = false, inSidebar = true))

    @Test fun backOnTouchGoesHomeInOneStep() {
        assertEquals(Step.HOME, SidePageBackLogic.step(touch = true, inSidebar = false))
        assertEquals(Step.HOME, SidePageBackLogic.step(touch = true, inSidebar = true))
    }
}
