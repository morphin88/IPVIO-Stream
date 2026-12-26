package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyGroupLogicTest {
    @Test fun mainButtonStepsBackWhileAnotherHasTheCursor() {
        assertTrue(KeyGroupLogic.stepsBack(main = true, focused = false, groupHasCursor = true))
    }

    @Test fun mainButtonStaysFilledWithTheCursorOrWithoutAny() {
        assertFalse(KeyGroupLogic.stepsBack(main = true, focused = true, groupHasCursor = true))
        // touch, or the cursor outside the group
        assertFalse(KeyGroupLogic.stepsBack(main = true, focused = false, groupHasCursor = false))
    }

    @Test fun otherButtonsNeverStepBack() {
        for (f in listOf(true, false)) for (g in listOf(true, false)) assertFalse(KeyGroupLogic.stepsBack(false, f, g))
    }

    @Test fun ringOnEveryFocusedButtonOfAGroupAndOnTheMainButtonAlone() {
        assertTrue(KeyGroupLogic.ring(focused = true, main = false, inGroup = true))
        assertTrue(KeyGroupLogic.ring(focused = true, main = true, inGroup = false))
        assertFalse(KeyGroupLogic.ring(focused = true, main = false, inGroup = false))
        assertFalse(KeyGroupLogic.ring(focused = false, main = true, inGroup = true))
    }

    @Test fun thinOutlineNeverTogetherWithTheRing() {
        for (f in listOf(true, false)) for (m in listOf(true, false)) for (g in listOf(true, false))
            assertFalse(KeyGroupLogic.outline(f, m, g) && KeyGroupLogic.ring(f, m, g))
        assertTrue(KeyGroupLogic.outline(focused = true, main = false, inGroup = false))
    }

    @Test fun playerMainKeyOnARemoteIsFilledOnlyWithTheCursor() {
        for (g in listOf(true, false)) assertTrue(KeyGroupLogic.playerStepsBack(main = true, focused = false, touch = false, groupStepsBack = g))
        for (t in listOf(true, false)) for (g in listOf(true, false))
            assertFalse(KeyGroupLogic.playerStepsBack(main = true, focused = true, touch = t, groupStepsBack = g))
    }

    @Test fun playerMainKeyOnTouchStaysFilledWithoutACursor() {
        assertFalse(KeyGroupLogic.playerStepsBack(main = true, focused = false, touch = true, groupStepsBack = false))
        assertTrue(KeyGroupLogic.playerStepsBack(main = true, focused = false, touch = true, groupStepsBack = true))
        for (t in listOf(true, false)) assertFalse(KeyGroupLogic.playerStepsBack(main = false, focused = false, touch = t, groupStepsBack = true))
    }

    @Test fun removingButtonStaysRedWithTheCursorOnWhite() {
        assertTrue(KeyGroupLogic.redInk(danger = true, focused = false, darkInk = false))
        assertTrue(KeyGroupLogic.redInk(danger = true, focused = true, darkInk = true))
        assertFalse(KeyGroupLogic.redInk(danger = true, focused = true, darkInk = false))
        assertFalse(KeyGroupLogic.redInk(danger = false, focused = false, darkInk = true))
    }
}
