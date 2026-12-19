package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-228 (focus audit A6): Right from the sidebar goes back to the content element the cursor came from. */
class SidebarReturnLogicTest {
    @Test fun outermostLevelLeftByTheSameKeyPressIsKept() {
        val m = ReturnMemory<String>()
        // Left from a card: the row is left first, then the list around it (same key press 7)
        m.exited("row", saved = true, key = 7)
        m.exited("list", saved = true, key = 7)
        m.sidebarEntered(7)
        assertEquals("list", m.level)
    }

    @Test fun levelLeftByAnEarlierKeyPressIsForgotten() {
        val m = ReturnMemory<String>()
        // Key 3: from the grid to a header button without a level; key 4: from the button into the sidebar
        m.exited("grid", saved = true, key = 3)
        m.sidebarEntered(4)
        assertNull(m.level)
    }

    @Test fun levelThatStoredNothingDoesNotReplaceTheStoredOne() {
        val m = ReturnMemory<String>()
        m.exited("row", saved = true, key = 2)
        m.exited("list", saved = false, key = 2)
        m.sidebarEntered(2)
        assertEquals("row", m.level)
    }

    @Test fun menuPickAndDisposedLevelClearTheMemory() {
        val m = ReturnMemory<String>()
        m.exited("grid", saved = true, key = 1)
        m.reset()
        assertNull(m.level)
        val grid = "grid"
        m.exited(grid, saved = true, key = 2)
        m.disposed("other")
        assertSame(grid, m.level)
        m.disposed(grid)
        assertNull(m.level)
    }

    @Test fun waysRunInOrderAndStopAtTheFirstThatWorks() {
        val ran = mutableListOf<String>()
        val ok = SidebarReturnLogic.firstThatWorks(
            listOf({ ran += "level"; false }, { ran += "memory"; true }, { ran += "content"; true }),
            cursorLeftSidebar = { false }
        )
        assertTrue(ok)
        assertEquals(listOf("level", "memory"), ran)
    }

    @Test fun cursorMovedByAnEnterRuleCountsAsDone() {
        val ran = mutableListOf<String>()
        var left = false
        // The settings tab bar sends the cursor to the open tab and cancels the request: false, but the cursor is in the content
        val ok = SidebarReturnLogic.firstThatWorks(
            listOf({ ran += "level"; left = true; false }, { ran += "memory"; true }),
            cursorLeftSidebar = { left }
        )
        assertTrue(ok)
        assertEquals(listOf("level"), ran)
    }

    @Test fun nothingWorksLeavesTheKeyToTheDefaultSearch() {
        assertFalse(SidebarReturnLogic.firstThatWorks(listOf({ false }, { false }), cursorLeftSidebar = { false }))
    }
}
