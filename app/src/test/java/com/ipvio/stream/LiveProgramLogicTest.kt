package com.ipvio.stream

import com.ipvio.stream.LiveProgramLogic.Why
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-568: when a channel on screen in Live TV reads its programme again. */
class LiveProgramLogicTest {
    private fun show(start: Long, end: Long) = EpgEntry("Show $start", "", start, end)
    private val shows = listOf(show(0, 1000), show(1000, 2000), show(3000, 4000))

    private fun why(l: List<EpgEntry>, due: Long?, now: Long, new: Boolean = false, has: Boolean = false, had: Boolean = false) =
        LiveProgramLogic.why(l, due, now, new, has, had)

    @Test fun `the wait ends just after the next full minute`() {
        for (now in listOf(0L, 1L, 59_999L, 60_000L, 1_766_563_227_431L)) {
            val at = now + LiveProgramLogic.untilNextMinute(now)
            assertEquals(LiveProgramLogic.minute(now) + 1, LiveProgramLogic.minute(at))
            assertTrue(at % 60_000L < 100)
        }
    }

    @Test fun `due at the end of the running show, in a gap at the end of the next one`() {
        assertEquals(1000L, LiveProgramLogic.dueAt(shows, 500))
        assertEquals(2000L, LiveProgramLogic.dueAt(shows, 1000))
        assertEquals(4000L, LiveProgramLogic.dueAt(shows, 2500))
        assertNull(LiveProgramLogic.dueAt(shows, 4000))
        assertNull(LiveProgramLogic.dueAt(emptyList(), 0))
    }

    @Test fun `nothing is read while the show runs`() = assertEquals(Why.NONE, why(shows, 1000, 999))
    @Test fun `read again when the show is over`() = assertEquals(Why.ENDED, why(shows, 1000, 1000))
    @Test fun `an empty row is not asked for every minute`() = assertEquals(Why.NONE, why(emptyList(), null, 5000))
    @Test fun `an empty row looks again when a guide arrives`() = assertEquals(Why.GUIDE, why(emptyList(), null, 0, new = true))

    @Test fun `a filled row follows a new guide only when the guide has or had the channel`() {
        assertEquals(Why.NONE, why(shows, 1000, 500, new = true))
        assertEquals(Why.GUIDE, why(shows, 1000, 500, new = true, has = true))
        assertEquals(Why.GUIDE, why(shows, 1000, 500, new = true, had = true))
    }

    @Test fun `a failed query does not take the coming shows away`() {
        assertSame(shows, LiveProgramLogic.shown(shows, emptyList(), Why.ENDED, 1500))
        val past = listOf(show(0, 1000))
        assertSame(shows, LiveProgramLogic.shown(shows, past, Why.ENDED, 1500))
        val fresh = listOf(show(1000, 2500))
        assertSame(fresh, LiveProgramLogic.shown(shows, fresh, Why.ENDED, 1500))
    }

    @Test fun `nothing left on both sides shows nothing`() =
        assertEquals(emptyList<EpgEntry>(), LiveProgramLogic.shown(shows, emptyList(), Why.ENDED, 9000))

    @Test fun `after a change of the guide an empty answer counts`() =
        assertEquals(emptyList<EpgEntry>(), LiveProgramLogic.shown(shows, emptyList(), Why.GUIDE, 500))
}
