package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerListLogicTest {
    private val table = (0 until 5).map { EpgEntry("Show $it", "", 1000L + it * 100, 1100L + it * 100) }

    private fun why(nowSec: Long, due: Long?, guideNew: Boolean = false, inGuide: Boolean = false) =
        LiveProgramLogic.why(table, due, nowSec, guideNew, inGuide, inGuide)

    @Test fun `the end of a show inside the table asks for nothing`() {
        val due = PlayerListLogic.dueAt(table, 1050)
        assertEquals(1500L, due)
        for (now in 1050L until 1500L) assertEquals(LiveProgramLogic.Why.NONE, why(now, due))
    }

    @Test fun `after the last show the table is asked for once`() {
        assertEquals(LiveProgramLogic.Why.ENDED, why(1500, PlayerListLogic.dueAt(table, 1050)))
        // the answer holds nothing new: no request at every minute
        val again = PlayerListLogic.dueAt(table, 1500)
        assertNull(again)
        assertEquals(LiveProgramLogic.Why.NONE, why(1560, again))
    }

    @Test fun `another guide counts when it has the channel`() {
        val due = PlayerListLogic.dueAt(table, 1050)
        assertEquals(LiveProgramLogic.Why.GUIDE, why(1060, due, guideNew = true, inGuide = true))
        assertEquals(LiveProgramLogic.Why.NONE, why(1060, due, guideNew = true))
    }

    @Test fun `nothing shown, nothing due`() = assertNull(PlayerListLogic.dueAt(emptyList(), 1050))
}
