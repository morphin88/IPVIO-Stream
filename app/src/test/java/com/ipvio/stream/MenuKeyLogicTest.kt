package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-590 (S13-01): holding the Menu key in "Continue watching" removed one title after the other. */
class MenuKeyLogicTest {
    @Test fun onlyThePressItselfActs() {
        assertTrue(MenuKeyLogic.acts(0))
        for (repeat in 1..200) assertFalse(MenuKeyLogic.acts(repeat))
    }

    /** The next title moves under the cursor after each removal, as in the row on the home screen. */
    @Test fun holdingRemovesOneTitle() {
        val row = (1..12).toMutableList()
        for (repeat in 0..60) if (MenuKeyLogic.acts(repeat) && row.isNotEmpty()) row.removeAt(0)
        assertEquals((2..12).toList(), row)
    }

    @Test fun twoPressesActTwice() {
        var favorite = false
        for (repeat in listOf(0, 1, 2, 0)) if (MenuKeyLogic.acts(repeat)) favorite = !favorite
        assertFalse(favorite)
    }
}
