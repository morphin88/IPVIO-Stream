package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-590 (S13-15): the marked header tab counts only for the way back inside its own area. */
class HeaderReturnLogicTest {
    private fun marked() = HeaderReturnLogic().apply { mark("tb:all1", 1) }

    @Test fun backFromThePageOfTheSameAreaKeepsTheTab() {
        val m = marked()
        m.areaShown(1)   // the page ("All movies") and the area below it have the same sidebar entry
        m.areaShown(1)
        assertEquals("tb:all1", m.id)
    }

    @Test fun anotherAreaDropsIt() {
        val m = marked()
        m.areaShown(0)   // Home key
        m.areaShown(1)   // colour key back to the movies
        assertNull(m.id)
    }

    @Test fun aNewMarkReplacesTheOldArea() {
        val m = marked()
        m.mark("tb:cats2", 2)
        m.areaShown(2)
        assertEquals("tb:cats2", m.id)
        m.areaShown(1)
        assertNull(m.id)
    }

    @Test fun withoutAMarkNothingHappens() {
        val m = HeaderReturnLogic()
        m.areaShown(3)
        assertNull(m.id)
    }
}
