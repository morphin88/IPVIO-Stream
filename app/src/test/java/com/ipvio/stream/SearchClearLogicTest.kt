package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchClearLogicTest {
    @Test fun withTextTheCursorCanGoToTheClearKey() = assertTrue(SearchClearLogic.focusable(hasText = true, cursorOnIt = false))

    @Test fun cursorStaysOnTheKeyAfterClearing() = assertTrue(SearchClearLogic.focusable(hasText = false, cursorOnIt = true))

    @Test fun emptyFieldHasNoDeadStop() = assertFalse(SearchClearLogic.focusable(hasText = false, cursorOnIt = false))
}
