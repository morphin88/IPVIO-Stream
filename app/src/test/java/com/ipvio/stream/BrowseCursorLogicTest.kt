package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** T-550: cursor of the title list after a change of category and in a list that became shorter. */
class BrowseCursorLogicTest {
    @Test fun anotherCategoryStartsAgain() {
        assertNotEquals(BrowseCursorLogic.signature("Action", 0, null, "de"), BrowseCursorLogic.signature("Drama", 0, null, "de"))
        assertNotEquals(BrowseCursorLogic.signature(null, 0, null), BrowseCursorLogic.signature("Drama", 0, null))
    }

    @Test fun anotherFilterStartsAgain() {
        assertNotEquals(BrowseCursorLogic.signature("Drama", 0, null, "de"), BrowseCursorLogic.signature("Drama", 1, null, "de"))
        assertNotEquals(BrowseCursorLogic.signature("Drama", 0, null, "de"), BrowseCursorLogic.signature("Drama", 0, null, "en"))
    }

    @Test fun sameChoiceKeepsTheCursor() {
        assertEquals(BrowseCursorLogic.signature("Drama", 0, null, "de"), BrowseCursorLogic.signature("Drama", 0, null, "de"))
    }

    @Test fun cursorStaysInsideAShorterList() {
        assertEquals(29, BrowseCursorLogic.inList(40, 30))
        assertEquals(29, BrowseCursorLogic.inList(30, 30))
        assertEquals(0, BrowseCursorLogic.inList(7, 1))
    }

    @Test fun cursorInsideTheListIsNotMoved() {
        for (i in 0 until 30) assertEquals(i, BrowseCursorLogic.inList(i, 30))
        assertEquals(0, BrowseCursorLogic.inList(-1, 30))
    }

    @Test fun emptyListKeepsThePosition() {
        assertEquals(12, BrowseCursorLogic.inList(12, 0))
    }
}
