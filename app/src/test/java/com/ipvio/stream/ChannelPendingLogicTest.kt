package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-337: when the Sports Hub channel match counts as settled, and when a "no channel" text may show. */
class ChannelPendingLogicTest {
    @Test fun settled_whenTheIndexIsBuilt() {
        assertTrue(ChannelPendingLogic.settled(indexReady = true, tried = false))
    }

    @Test fun settled_whenTheIndexBuildEndedWithoutAnIndex() {
        assertTrue(ChannelPendingLogic.settled(indexReady = false, tried = true))
    }

    @Test fun notSettled_whileFilterAndIndexAreStillRunning() {
        assertFalse(ChannelPendingLogic.settled(indexReady = false, tried = false))
    }

    @Test fun showNone_onlyForAFinishedSearchWithZeroChannels() {
        assertTrue(ChannelPendingLogic.showNone(0, pending = false))
        assertFalse(ChannelPendingLogic.showNone(0, pending = true))    // still searching: no final-sounding text
        assertFalse(ChannelPendingLogic.showNone(2, pending = false))   // channels found: the "N channels" label shows instead
        assertFalse(ChannelPendingLogic.showNone(2, pending = true))
    }
}
