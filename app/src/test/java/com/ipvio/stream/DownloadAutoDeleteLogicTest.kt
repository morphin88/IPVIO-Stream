package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadAutoDeleteLogicTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = DownloadAutoDeleteLogic.EARLIEST_MS + 1000 * day

    private fun c(id: String, used: Long = now - 40 * day, done: Long = now - 100 * day, finished: Boolean = true, removable: Boolean = true, url: String = "http://h/$id") =
        DownloadAutoDeleteLogic.Candidate(id, url, finished, removable, used, done)

    private fun plan(vararg items: DownloadAutoDeleteLogic.Candidate, days: Int = 30, at: Long = now) =
        DownloadAutoDeleteLogic.plan(days, at, items.toList())

    @Test fun oldIsRemovedNewStays() = assertEquals(listOf("old"), plan(c("old"), c("new", used = now - 2 * day)).delete)

    @Test fun offAndNonsenseValuesRemoveNothing() {
        for (days in listOf(0, -1, 1, 7, 15, 100000, Int.MIN_VALUE, Int.MAX_VALUE)) {
            val p = plan(c("a"), c("b", used = 0), days = days)
            assertEquals("days $days", emptyList<String>(), p.delete)
            assertEquals("days $days", emptyList<String>(), p.stamp)
        }
    }

    @Test fun everyChoiceWorks() {
        for (days in listOf(14, 30, 90)) assertEquals(listOf("a"), plan(c("a", used = now - (days + 1) * day, done = now - 200 * day), days = days).delete)
    }

    @Test fun exactlyAtTheLimitStays() {
        assertEquals(emptyList<String>(), plan(c("a", used = now - 30 * day)).delete)
        assertEquals(listOf("a"), plan(c("a", used = now - 30 * day - 1)).delete)
    }

    @Test fun neverUsedStartsCountingNow() {
        val p = plan(c("a", used = 0, done = now - 400 * day))
        assertEquals(emptyList<String>(), p.delete)
        assertEquals(listOf("a"), p.stamp)
    }

    @Test fun nothingCountsFromBeforeItFinished() = assertEquals(emptyList<String>(), plan(c("a", used = now - 200 * day, done = now - day)).delete)

    @Test fun unknownFinishTimeUsesTheTimeOfUse() {
        assertEquals(listOf("a"), plan(c("a", done = 0)).delete)
        assertEquals(listOf("a"), plan(c("a", done = 5000)).delete)
    }

    @Test fun finishedInTheFutureStays() = assertEquals(emptyList<String>(), plan(c("a", done = now + day)).delete)

    @Test fun usedInTheFutureStaysAndStartsAgain() {
        val p = plan(c("a", used = now + day))
        assertEquals(emptyList<String>(), p.delete)
        assertEquals(listOf("a"), p.stamp)
    }

    @Test fun timeOfUseFromAnUnsetClockStartsAgain() {
        val p = plan(c("a", used = 90_000))
        assertEquals(emptyList<String>(), p.delete)
        assertEquals(listOf("a"), p.stamp)
    }

    @Test fun unsetClockOfTheDeviceDoesNothing() {
        val p = plan(c("a"), c("b", used = 0), at = 40 * day)
        assertEquals(emptyList<String>(), p.delete)
        assertEquals(emptyList<String>(), p.stamp)
    }

    /** Running, waiting, paused, failed and being removed all count as not finished. */
    @Test fun notFinishedIsNeverRemovedOrStamped() {
        val p = plan(c("a", finished = false), c("b", used = 0, finished = false))
        assertEquals(emptyList<String>(), p.delete)
        assertEquals(emptyList<String>(), p.stamp)
    }

    @Test fun filesOfAnotherProfileStay() = assertEquals(emptyList<String>(), plan(c("a", removable = false)).delete)

    @Test fun aSharedAddressStaysWhileOneOfThemStays() {
        assertEquals(emptyList<String>(), plan(c("a", url = "u"), c("b", url = "u", used = now - day)).delete)
        assertEquals(emptyList<String>(), plan(c("a", url = "u"), c("b", url = "u", finished = false)).delete)
        assertEquals(listOf("a", "b"), plan(c("a", url = "u"), c("b", url = "u")).delete)
    }
}
