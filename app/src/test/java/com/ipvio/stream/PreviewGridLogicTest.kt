package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** R-11: when the category title grid goes back to its first row. */
class PreviewGridLogicTest {
    @Test fun newFirstTitleWithoutFocusScrollsToTop() {
        assertTrue(PreviewGridLogic.scrollToTop(before = "a", now = "z", hasFocus = false, restoreIdx = null))
    }

    @Test fun sameFirstTitleKeepsThePosition() {
        assertFalse(PreviewGridLogic.scrollToTop("a", "a", false, null))
    }

    @Test fun firstListNeverScrolls() {
        assertFalse(PreviewGridLogic.scrollToTop(null, "a", false, null))
    }

    @Test fun neverUnderTheFocus() {
        assertFalse(PreviewGridLogic.scrollToTop("a", "z", true, null))
    }

    @Test fun aPositionWaitingToBeRestoredIsKept() {
        assertFalse(PreviewGridLogic.scrollToTop("a", "z", false, 7))
        assertTrue(PreviewGridLogic.scrollToTop("a", "z", false, 0))
    }

    @Test fun anEmptiedListDoesNotCrash() {
        assertTrue(PreviewGridLogic.scrollToTop("a", null, false, null))
    }
}
