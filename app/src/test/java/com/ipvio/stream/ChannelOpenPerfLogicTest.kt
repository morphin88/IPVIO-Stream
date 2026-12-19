package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelOpenPerfLogicTest {
    @Test fun sourceNamesHomeAndLiveTvAndNumbersTheRest() {
        assertEquals("home", ChannelOpenPerfLogic.source(0))
        assertEquals("live", ChannelOpenPerfLogic.source(3))
        assertEquals("tab10", ChannelOpenPerfLogic.source(10))
    }

    @Test fun summaryShowsDeltasFromTheLastStageSeen() {
        val t = ChannelOpenPerfLogic.Trace("home", 1000L)
        t.mark(ChannelOpenPerfLogic.BUILT, 1040L)
        t.mark(ChannelOpenPerfLogic.RESOLVED, 1045L)
        t.mark(ChannelOpenPerfLogic.LOAD, 1345L)
        t.mark(ChannelOpenPerfLogic.MEDIA, 1545L)
        t.mark(ChannelOpenPerfLogic.FRAME, 2145L)
        assertTrue(t.finished)
        assertEquals("channel-open from=home path=new total=1145 built=+40 resolved=+5 load=+300 media=+200 frame=+600", t.summary())
    }

    @Test fun missingStageShowsDashAndNextDeltaCountsFromLastSeen() {
        val t = ChannelOpenPerfLogic.Trace("live", 500L)
        t.mark(ChannelOpenPerfLogic.BUILT, 520L)
        t.mark(ChannelOpenPerfLogic.LOAD, 820L)
        t.mark(ChannelOpenPerfLogic.FRAME, 1000L)
        assertEquals("channel-open from=live path=new total=500 built=+20 resolved=- load=+300 media=- frame=+180", t.summary())
    }

    @Test fun firstMarkOfAStageWins() {
        val t = ChannelOpenPerfLogic.Trace("home", 0L)
        assertTrue(t.mark(ChannelOpenPerfLogic.LOAD, 100L))
        assertFalse(t.mark(ChannelOpenPerfLogic.LOAD, 200L))
        assertEquals(100L, ChannelOpenPerfLogic.delta(t.summary(), "load"))
    }

    @Test fun markBeforeOkOrAfterTheEndOrUnknownStageIsDropped() {
        val t = ChannelOpenPerfLogic.Trace("home", 1000L)
        assertFalse(t.mark(ChannelOpenPerfLogic.BUILT, 900L))
        assertFalse(t.mark("nonsense", 1100L))
        assertTrue(t.mark(ChannelOpenPerfLogic.FRAME, 1500L))
        assertFalse(t.mark(ChannelOpenPerfLogic.MEDIA, 1600L))
        assertEquals("channel-open from=home path=new total=500 built=- resolved=- load=- media=- frame=+500", t.summary())
    }

    @Test fun unfinishedOpenHasNoTotal() {
        val t = ChannelOpenPerfLogic.Trace("home", 1000L)
        t.mark(ChannelOpenPerfLogic.BUILT, 1010L)
        assertFalse(t.finished)
        assertNull(ChannelOpenPerfLogic.total(t.summary()))
    }

    @Test fun numbersAreReadBackFromALine() {
        val line = "channel-open from=live path=new total=1145 built=+40 resolved=+5 load=+300 media=- frame=+800"
        assertEquals(1145L, ChannelOpenPerfLogic.total(line))
        assertEquals(40L, ChannelOpenPerfLogic.delta(line, "built"))
        assertEquals(800L, ChannelOpenPerfLogic.delta(line, "frame"))
        assertNull(ChannelOpenPerfLogic.delta(line, "media"))
        assertNull(ChannelOpenPerfLogic.delta(line, "ok"))
    }

    @Test fun pathIsShownAndReadBack() {
        val t = ChannelOpenPerfLogic.Trace("home", 0L)
        t.path = PlayerHandoverLogic.PATH_HANDOVER
        t.mark(ChannelOpenPerfLogic.FRAME, 50L)
        assertEquals("channel-open from=home path=handover total=50 built=- resolved=- load=- media=- frame=+50", t.summary())
        assertEquals("handover", ChannelOpenPerfLogic.path(t.summary()))
        assertNull(ChannelOpenPerfLogic.path("channel-open from=home total=5"))
    }
}
