package com.ipvio.stream

import com.ipvio.stream.FocusSwapLogic.Dir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-230: focus park during content swaps, row memory, stable lazy keys, focus waits. */
class FocusSwapLogicTest {
    @Test fun parkOnlyWhenTheContentReallyChanges() {
        assertTrue(FocusSwapLogic.swapParks(-1, 5))
        assertTrue(FocusSwapLogic.swapParks<String?>("FR", null))
        assertFalse(FocusSwapLogic.swapParks(5, 5))
        assertFalse(FocusSwapLogic.swapParks<String?>(null, null))
    }

    @Test fun anchorIsFocusableOnlyWhileParked() {
        assertTrue(FocusSwapLogic.anchorCanFocus(parked = true))
        assertFalse(FocusSwapLogic.anchorCanFocus(parked = false))
    }

    @Test fun refusedParkRequestLeavesNothingParked() {
        assertTrue(FocusSwapLogic.parkedAfterRequest(granted = true))
        assertFalse(FocusSwapLogic.parkedAfterRequest(granted = false))
    }

    @Test fun parkEndsWhenTheFocusLeavesTheAnchor() {
        // a parked anchor that gets the focus stays parked
        assertTrue(FocusSwapLogic.parkedAfterAnchorChange(parked = true, anchorFocused = true))
        // the new content took the focus (or a key press moved it on): the anchor can no longer be found
        assertFalse(FocusSwapLogic.parkedAfterAnchorChange(parked = true, anchorFocused = false))
        // the first event after the anchor is attached (not focused) never starts a park
        assertFalse(FocusSwapLogic.parkedAfterAnchorChange(parked = false, anchorFocused = false))
        assertFalse(FocusSwapLogic.parkedAfterAnchorChange(parked = false, anchorFocused = true))
    }

    @Test fun rowsRememberOnlyForUpAndDown() {
        assertTrue(FocusSwapLogic.rowEntersRemembered(Dir.UP))
        assertTrue(FocusSwapLogic.rowEntersRemembered(Dir.DOWN))
        // sideways the sidebar and the neighbour stay reachable
        assertFalse(FocusSwapLogic.rowEntersRemembered(Dir.LEFT))
        assertFalse(FocusSwapLogic.rowEntersRemembered(Dir.RIGHT))
        // a direct request ("Back = Filter", the sidebar's way back) keeps its own target
        assertFalse(FocusSwapLogic.rowEntersRemembered(Dir.ENTER))
        assertFalse(FocusSwapLogic.rowEntersRemembered(Dir.OTHER))
    }

    @Test fun keysAreTheIdsAndStayWithAMovedItem() {
        assertEquals(listOf("a", "b", "c"), FocusSwapLogic.uniqueKeys(listOf("a", "b", "c")))
        // moving "c" to the front keeps its key (the old "id#index" key changed)
        assertEquals(listOf("c", "a", "b"), FocusSwapLogic.uniqueKeys(listOf("c", "a", "b")))
    }

    @Test fun repeatedIdsGetUniqueKeys() {
        assertEquals(listOf("a", "b", "a#2", "a#3"), FocusSwapLogic.uniqueKeys(listOf("a", "b", "a", "a")))
        // an id that already looks like a suffixed key does not collide
        val keys = FocusSwapLogic.uniqueKeys(listOf("a#2", "a", "a"))
        assertEquals(3, keys.toSet().size)
        assertEquals(listOf("a#2", "a", "a#3"), keys)
        assertEquals(emptyList<String>(), FocusSwapLogic.uniqueKeys(emptyList()))
    }

    @Test fun waitIsNeverShorterThanTheOldDelay() {
        assertEquals(FocusSwapLogic.MIN_WAIT_MS, FocusSwapLogic.waitMs(50))
        assertEquals(FocusSwapLogic.MIN_WAIT_MS, FocusSwapLogic.waitMs(150))
        assertEquals(400L, FocusSwapLogic.waitMs(400))
    }
}
