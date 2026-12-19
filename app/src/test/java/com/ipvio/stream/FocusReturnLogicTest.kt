package com.ipvio.stream

import com.ipvio.stream.FocusReturnLogic.DetailTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-225: where the cursor goes back to (settings tab bar, detail page). */
class FocusReturnLogicTest {
    @Test fun tabBarSendsUpAndDownToTheOpenTabButNotSideways() {
        assertTrue(FocusReturnLogic.tabBarEntersChosen(sideways = false))
        assertFalse(FocusReturnLogic.tabBarEntersChosen(sideways = true))
    }

    @Test fun detailKeysKeepTheOldCastAndSimilarFormat() {
        // "c:" and "s:" were written by the detail page before T-225; the format must stay the same
        assertEquals("c:287", FocusReturnLogic.detailKey(DetailTarget.CAST, "287"))
        assertEquals("s:vod_12", FocusReturnLogic.detailKey(DetailTarget.SIMILAR, "vod_12"))
        assertEquals("d:138", FocusReturnLogic.detailKey(DetailTarget.DIRECTOR, "138"))
    }

    @Test fun parsesEveryTargetAndRejectsUnknownKeys() {
        assertEquals(DetailTarget.CAST to "287", FocusReturnLogic.parseDetailKey("c:287"))
        assertEquals(DetailTarget.SIMILAR to "vod_12", FocusReturnLogic.parseDetailKey("s:vod_12"))
        assertEquals(DetailTarget.DIRECTOR to "138", FocusReturnLogic.parseDetailKey("d:138"))
        assertNull(FocusReturnLogic.parseDetailKey(null))
        assertNull(FocusReturnLogic.parseDetailKey("x:1"))
        assertNull(FocusReturnLogic.parseDetailKey("d:"))
    }

    @Test fun eachRowRestoresOnlyItsOwnKey() {
        assertEquals("138", FocusReturnLogic.restoreId("d:138", DetailTarget.DIRECTOR))
        assertNull(FocusReturnLogic.restoreId("c:138", DetailTarget.DIRECTOR))
        assertNull(FocusReturnLogic.restoreId(null, DetailTarget.DIRECTOR))
    }

    @Test fun downloadsBackClosesOnlyAShownEpisodeList() {
        assertTrue(FocusReturnLogic.episodesBackCloses("Dark", seriesShown = true))
        assertFalse(FocusReturnLogic.episodesBackCloses("Dark", seriesShown = false))
        assertFalse(FocusReturnLogic.episodesBackCloses(null, seriesShown = false))
    }
}
