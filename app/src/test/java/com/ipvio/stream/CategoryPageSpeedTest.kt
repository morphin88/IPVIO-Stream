package com.ipvio.stream

import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T485 (B-885, T-605): the category pages ask for a portal total again after a change, and only then. */
class CategoryPageSpeedTest {
    @Test fun aNewListRaisesTheCounter() {
        val before = StalkerMore.changes
        StalkerMore.reset()
        Snapshot.sendApplyNotifications()
        assertTrue(StalkerMore.changes > before)
    }

    @Test fun twoCountsAtOnceMergeInsteadOfFailing() {
        val before = StalkerMore.changes
        val a = Snapshot.takeMutableSnapshot()
        val b = Snapshot.takeMutableSnapshot()
        a.enter { StalkerMore.reset() }
        b.enter { StalkerMore.reset() }
        a.apply().check()
        b.apply().check()
        a.dispose()
        b.dispose()
        assertTrue(StalkerMore.changes > before)
    }

    @Test fun removedHelperHasTheSameOrder() {
        // BrowseLangPrefs.available(items) had no caller; availableOf is what the pages use: most titles first, unknown last
        assertEquals(listOf("de", "en", LangTagLogic.UNKNOWN), BrowseLangPrefs.availableOf(listOf("en", LangTagLogic.UNKNOWN, "de", "de")))
    }
}
