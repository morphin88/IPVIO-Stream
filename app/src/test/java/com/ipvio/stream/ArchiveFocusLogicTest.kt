package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-154: focus rules of the archive panel. */
class ArchiveFocusLogicTest {
    @Test fun startIndexKeepsRowsAboveTarget() = assertEquals(7, ArchiveFocusLogic.startIndex(10, 3))

    @Test fun startIndexNeverNegative() = assertEquals(0, ArchiveFocusLogic.startIndex(1, 3))

    @Test fun startIndexOfMissingTargetIsZero() = assertEquals(0, ArchiveFocusLogic.startIndex(-1, 3))

    @Test fun indexOfSelectedDay() = assertEquals(2, ArchiveFocusLogic.indexOf(listOf("a", "b", "c"), "c"))

    @Test fun indexOfUnknownDayIsMinusOne() = assertEquals(-1, ArchiveFocusLogic.indexOf(listOf("a", "b"), "x"))

    @Test fun indexOfNoSelectionIsMinusOne() = assertEquals(-1, ArchiveFocusLogic.indexOf(listOf("a"), null))

    @Test fun programmeTargetIsPlayingOne() = assertEquals(1, ArchiveFocusLogic.programmeTarget(listOf(100L, 200L, 300L), 200L))

    @Test fun programmeTargetIsNewestWhenNothingPlays() = assertEquals(2, ArchiveFocusLogic.programmeTarget(listOf(100L, 200L, 300L), null))

    @Test fun programmeTargetIsNewestWhenPlayingIsOtherDay() = assertEquals(2, ArchiveFocusLogic.programmeTarget(listOf(100L, 200L, 300L), 999L))

    @Test fun programmeTargetOfEmptyDayIsMinusOne() = assertEquals(-1, ArchiveFocusLogic.programmeTarget(emptyList(), 100L))

    @Test fun canMoveOnlyToExistingRow() {
        assertTrue(ArchiveFocusLogic.canMoveTo(0))
        assertFalse(ArchiveFocusLogic.canMoveTo(-1))
    }
}
