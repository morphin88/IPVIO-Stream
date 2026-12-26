package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-639: only a channel that plays enters the history. */
class LiveHistoryLogicTest {
    private fun due(id: String, resolvedFor: String = "u/$id", noted: String = "", live: Boolean = true, archive: Boolean = false) =
        LiveHistoryLogic.due(live, archive, id, "u/$id", resolvedFor, noted)

    @Test fun aChannelThatPlaysIsRecorded() = assertTrue(due("a"))

    @Test fun aRebufferOrARetryRecordsNothing() = assertFalse(due("a", noted = "a"))

    @Test fun theChannelBeforeDoesNotCountForTheNewOne() = assertFalse(due("b", resolvedFor = "u/a", noted = "a"))

    @Test fun showsFromTheArchiveAndTitlesOnDemandAreNotItsBusiness() {
        assertFalse(due("a", archive = true))
        assertFalse(due("a", live = false))
    }

    /** Start A, B fails, open C, back to A: A, C and A again are recorded, B never is. */
    @Test fun aFailedChannelLeavesNoTrace() {
        val written = ArrayList<String>()
        var noted = ""
        var opened = ""
        fun ready(id: String) { if (due(id, opened, noted)) { noted = id; written += id } }
        opened = "u/a"; ready("a"); ready("a")
        ready("b")                       // the portal has not answered for B yet, A still plays
        opened = "u/b"                   // B is opened and never gets ready
        opened = "u/c"; ready("c")
        opened = "u/a"; ready("a")
        assertEquals(listOf("a", "c", "a"), written)
    }

    @Test fun backReturnsToTheFailedChannelNotToTheOneBefore() {
        assertEquals("b", LiveHistoryLogic.returnTo("b", listOf("a")).first())
        assertEquals("a", LiveHistoryLogic.returnTo(null, listOf("a")).first())
    }
}
