package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportQuickLogicTest {
    private fun r(k: String, s: Long) = SportReminderLogic.Reminder(k, s, "A – B")

    @Test fun remindersAreOnByDefault() { assertTrue(SportQuickLogic.remindersOn(null)); assertTrue(SportQuickLogic.remindersOn(true)); assertFalse(SportQuickLogic.remindersOn(false)) }
    @Test fun switchOnShowsDueReminders() = assertEquals(listOf("a"), SportReminderLogic.dueIf(true, listOf(r("a", 1000), r("b", 5000)), 900).map { it.key })
    @Test fun switchOffShowsNothing() = assertTrue(SportReminderLogic.dueIf(false, listOf(r("a", 1000)), 900).isEmpty())
    @Test fun switchOffDoesNotKeepStaleReminders() {
        val l = listOf(r("a", 1000), r("b", 100_000))
        assertEquals(listOf("a"), SportReminderLogic.stale(l, 1000 + SportReminderLogic.STALE_SEC + 1).map { it.key })
    }
    @Test fun switchedOffReminderShowsAgainWhenOnAndNotStale() {
        val l = listOf(r("a", 1000))
        assertTrue(SportReminderLogic.dueIf(false, l, 1100).isEmpty())
        assertEquals(1, SportReminderLogic.dueIf(true, l, 1100).size)
    }
    @Test fun panelRowsAreInDraftOrderWithoutDuplicates() {
        assertEquals(SportQuickLogic.Row.values().toList(), SportQuickLogic.ROWS)
        assertEquals(SportQuickLogic.ROWS.size, SportQuickLogic.ROWS.toSet().size)
        assertEquals(SportQuickLogic.Row.ALERTS, SportQuickLogic.ROWS.first())
        assertEquals(SportQuickLogic.Row.ALL_SETTINGS, SportQuickLogic.ROWS.last())
    }

    @Test fun overlayRowMapsOffAndCorners() {
        assertEquals(0, SportQuickLogic.overlayIndex(false, 3))
        assertEquals(4, SportQuickLogic.overlayIndex(true, 3))
        assertEquals(1, SportQuickLogic.overlayIndex(true, 0))
        assertEquals(false to null, SportQuickLogic.overlayPick(0))
        assertEquals(true to 0, SportQuickLogic.overlayPick(1))
        assertEquals(true to 3, SportQuickLogic.overlayPick(4))
        for (i in 0..3) assertEquals(i + 1, SportQuickLogic.overlayIndex(true, SportQuickLogic.overlayPick(i + 1).second!!))
    }

    @Test fun everyRowHasATitleAndEveryRowButTheLinkHasADescription() {
        SportQuickLogic.ROWS.forEach { assertTrue(SportQuickLogic.title(it).isNotBlank()) }
        SportQuickLogic.ROWS.filter { it != SportQuickLogic.Row.ALL_SETTINGS }.forEach { assertTrue("no description: $it", !SportQuickLogic.description(it).isNullOrBlank()) }
        assertEquals(null, SportQuickLogic.description(SportQuickLogic.Row.ALL_SETTINGS))
    }

    @Test fun selectRowsHaveADescriptionLine() {
        listOf(SportQuickLogic.Row.DELAY, SportQuickLogic.Row.OVERLAY, SportQuickLogic.Row.START_TAB).forEach { assertTrue(SportQuickLogic.description(it) != null) }
    }

    @Test fun titlesAreUnique() {
        assertEquals(SportQuickLogic.ROWS.size, SportQuickLogic.ROWS.map { SportQuickLogic.title(it) }.toSet().size)
    }
}
