package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadOwnerLogicTest {
    private val own = DownloadOwnerLogic.engineId("vod:12", 2)

    @Test fun aNewIdCarriesTheProfileAndGivesThePlainIdBack() {
        assertEquals("vod:12", DownloadOwnerLogic.plainId(own))
        assertEquals(2, DownloadOwnerLogic.owner(own))
        assertEquals(0, DownloadOwnerLogic.owner(DownloadOwnerLogic.engineId("vod:12", 0)))
    }

    @Test fun storedIdsOfAnExistingUserStayAsTheyAreAndAreShownEverywhere() {
        // movie, episode, and ids that look like a mark without being one
        listOf("vod:12", "vod:series:S1E2", "vod:http://h/x#p2", "vod:x|p1", "vod:a_p3").forEach { id ->
            assertEquals(id, DownloadOwnerLogic.plainId(id))
            assertNull(DownloadOwnerLogic.owner(id))
            (0..4).forEach { assertTrue(id, DownloadOwnerLogic.visible(id, it)) }
        }
    }

    @Test fun theStoredListOfFinishedDownloadsKeepsPlainIds() {
        val stored = "vod:12\t5\thttp%3A%2F%2Fh%2F1.mp4\tFilm"
        val list = DoneListLogic.decode(stored)
        assertEquals("vod:12", list.single().id)
        assertEquals(stored, DoneListLogic.encode(list))
    }

    @Test fun aMarkedDownloadIsOnlyInItsProfile() {
        assertTrue(DownloadOwnerLogic.visible(own, 2))
        assertFalse(DownloadOwnerLogic.visible(own, 0))
        assertFalse(DownloadOwnerLogic.visible(own, 1))
    }

    @Test fun theOwnOneStandsBeforeOneWithoutAMark() {
        val other = DownloadOwnerLogic.engineId("vod:12", 1)
        val all = listOf("vod:12", own, other, "vod:7")
        assertEquals(listOf(own, "vod:7"), DownloadOwnerLogic.visibleOnes(all, 2) { it })
        assertEquals(listOf("vod:12", "vod:7"), DownloadOwnerLogic.visibleOnes(all, 0) { it })
    }

    @Test fun downloadsOfAnotherProfileAreHeldAndLetGoInTheirOwn() {
        assertEquals(DownloadOwnerLogic.HELD, DownloadOwnerLogic.holdChange(own, 0, 1))
        assertNull(DownloadOwnerLogic.holdChange(own, DownloadOwnerLogic.HELD, 1))
        assertEquals(0, DownloadOwnerLogic.holdChange(own, DownloadOwnerLogic.HELD, 2))
        assertNull(DownloadOwnerLogic.holdChange(own, 0, 2))
    }

    @Test fun aPauseOfTheUserIsNeverReplaced() {
        assertNull(DownloadOwnerLogic.holdChange(own, 1, 1))
        assertNull(DownloadOwnerLogic.holdChange(own, 1, 2))
    }

    @Test fun aStoredDownloadWithoutAMarkIsNotTouched() {
        assertNull(DownloadOwnerLogic.holdChange("vod:12", 0, 3))
        assertNull(DownloadOwnerLogic.holdChange("vod:12", 1, 3))
    }
}
