package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-633: "Undo" in "Continue watching". */
class ResumeUndoLogicTest {
    private fun e(id: String, pos: Long = 60_000L) = Entry(id, "Movie $id", "http://x/$id", pos, 600_000L, 1L, season = 2, ep = 3)
    private val all = listOf(e("a"), e("b", 123_000L), e("c"))

    private fun undo(id: String, now: List<Entry>) = ResumeUndoLogic.restore(now, all.first { it.itemId == id }, ResumeUndoLogic.behind(all, id))

    @Test fun theTitleComesBackInItsPlaceWithItsPosition() {
        for (id in listOf("a", "b", "c")) assertEquals(all, undo(id, all.filter { it.itemId != id }))
    }

    @Test fun theOnlyTitleComesBack() {
        val one = listOf(e("a"))
        assertEquals(one, ResumeUndoLogic.restore(emptyList(), one[0], ResumeUndoLogic.behind(one, "a")))
    }

    @Test fun somethingWatchedMeanwhileStaysInFront() {
        assertEquals(listOf("n", "a", "b", "c"), undo("b", listOf(e("n"), all[0], all[2]))?.map { it.itemId })
    }

    @Test fun aTitleStartedAgainKeepsItsNewPosition() {
        assertNull(undo("b", listOf(e("b", 300_000L), all[0], all[2])))
    }

    @Test fun aShorterListDoesNotBreak() {
        assertEquals(listOf("a"), undo("a", emptyList())?.map { it.itemId })
        assertEquals(0, ResumeUndoLogic.behind(all, "missing"))
    }

    @Test fun theTimeLeftIsNeverNegativeOrTooLong() {
        assertEquals(3_000L, ResumeUndoLogic.left(10_000L, 7_000L))
        assertEquals(0L, ResumeUndoLogic.left(10_000L, 90_000L))
        assertEquals(ResumeUndoLogic.SHOW_MS, ResumeUndoLogic.left(900_000L, 0L))
    }
}
