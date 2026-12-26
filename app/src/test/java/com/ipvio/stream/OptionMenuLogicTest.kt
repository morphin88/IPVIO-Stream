package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-590 (S13-04): every menu with rows has a row that gets the cursor. */
class OptionMenuLogicTest {
    @Test fun aValidChoiceKeepsItsRow() { for (i in 0..9) assertEquals(i, OptionMenuLogic.startRow(i, 10)) }

    @Test fun withoutAChoiceTheFirstRow() = assertEquals(0, OptionMenuLogic.startRow(-1, 4))

    @Test fun aChoicePastTheEndGoesToTheLastRow() {
        assertEquals(3, OptionMenuLogic.startRow(4, 4))
        assertEquals(3, OptionMenuLogic.startRow(99, 4))
    }

    @Test fun anEmptyMenuDoesNotFail() = assertEquals(0, OptionMenuLogic.startRow(3, 0))
}
