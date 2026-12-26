package com.ipvio.stream

import com.ipvio.stream.DetailButtonLogic.Slot
import org.junit.Assert.assertEquals
import org.junit.Test

class DetailButtonLogicTest {
    @Test fun theBlackButtonsStandTogetherRightAfterPlay() {
        val order = DetailButtonLogic.ORDER
        val black = order.filter { it.black }
        assertEquals(Slot.PLAY, order.first())
        assertEquals(black, order.subList(1, 1 + black.size))
        assertEquals(listOf(Slot.LIST_FAVORITE, Slot.WATCHED, Slot.TRAILER, Slot.EPISODE_PICTURES), black)
    }

    @Test fun theBlueButtonsFollowStartingWithFromStart() {
        assertEquals(listOf(Slot.FROM_START, Slot.EXTERN, Slot.DOWNLOAD, Slot.REMOVE_HISTORY, Slot.CATEGORIES), DetailButtonLogic.ORDER.drop(5))
    }

    @Test fun everySlotIsDrawnOnce() {
        assertEquals(Slot.entries.toSet(), DetailButtonLogic.ORDER.toSet())
        assertEquals(Slot.entries.size, DetailButtonLogic.ORDER.size)
    }
}
