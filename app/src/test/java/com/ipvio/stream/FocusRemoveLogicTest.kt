package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-227: where the cursor goes before a row removes itself (focus audit A5, B4). */
class FocusRemoveLogicTest {
    @Test fun keyedListGoesToTheNextRowThenThePreviousOne() {
        assertEquals(listOf(2, 0), FocusRemoveLogic.targets(1, 3, slotKeeps = false))
        assertEquals(listOf(1), FocusRemoveLogic.targets(0, 3, slotKeeps = false))
    }

    @Test fun keyedListLastRowGoesToThePreviousRow() {
        assertEquals(listOf(1), FocusRemoveLogic.targets(2, 3, slotKeeps = false))
    }

    @Test fun onlyRowLeavesTheFallback() {
        assertEquals(emptyList<Int>(), FocusRemoveLogic.targets(0, 1, slotKeeps = false))
        assertEquals(emptyList<Int>(), FocusRemoveLogic.targets(0, 1, slotKeeps = true))
    }

    @Test fun listWithoutKeysKeepsTheSlotUnlessItIsTheLastCard() {
        // the next card moves into the focused slot: nothing to do
        assertNull(FocusRemoveLogic.targets(0, 3, slotKeeps = true))
        assertNull(FocusRemoveLogic.targets(1, 3, slotKeeps = true))
        // the last card loses its slot: the card before it
        assertEquals(listOf(1), FocusRemoveLogic.targets(2, 3, slotKeeps = true))
    }

    @Test fun unknownRowChangesNothing() {
        assertNull(FocusRemoveLogic.targets(-1, 3, slotKeeps = false))
        assertNull(FocusRemoveLogic.targets(3, 3, slotKeeps = false))
        assertNull(FocusRemoveLogic.targetKeys(listOf("a", "b"), "x", slotKeeps = false))
    }

    @Test fun keysAreReturnedInTryOrder() {
        val keys = listOf("e:1", "s:Show", "e:2")
        assertEquals(listOf("e:2", "e:1"), FocusRemoveLogic.targetKeys(keys, "s:Show", slotKeeps = false))
        assertEquals(listOf("s:Show"), FocusRemoveLogic.targetKeys(keys, "e:2", slotKeeps = true))
    }
}
