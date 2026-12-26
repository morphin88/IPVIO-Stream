package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteNowLogicTest {
    @Test fun quickBarStartsWithRecentChannelsThenFavorites() {
        val live = setOf("a", "b", "c", "d")
        assertEquals(listOf("c", "a", "b"), RemoteNowLogic.quickIds(listOf("movie", "c", "a", "c"), listOf("a", "b", "movie"), live))
        assertEquals(emptyList<String>(), RemoteNowLogic.quickIds(listOf("x"), listOf("y"), live))
    }

    @Test fun quickBarIsLimited() {
        val ids = (1..40).map { "c$it" }
        val got = RemoteNowLogic.quickIds(ids.take(10), ids, ids.toSet())
        assertEquals(RemoteNowLogic.QUICK_MAX, got.size)
        assertEquals(ids.take(RemoteNowLogic.QUICK_RECENT), got.take(RemoteNowLogic.QUICK_RECENT))
    }

    private val guide = listOf(EpgEntry("Late", "", 300, 400), EpgEntry("Now", "", 100, 200), EpgEntry("Next", "", 200, 300))

    @Test fun currentAndFollowingShow() {
        val (now, next) = RemoteNowLogic.nowNext(guide, 150)
        assertEquals("Now", now?.title)
        assertEquals("Next", next?.title)
    }

    @Test fun gapInTheGuideGivesOnlyTheFollowingShow() {
        val (now, next) = RemoteNowLogic.nowNext(guide, 50)
        assertNull(now)
        assertEquals("Now", next?.title)
        assertNull(RemoteNowLogic.nowNext(guide, 500).second)
    }

    @Test fun stateKeepsItsTextWithoutExtras() {
        val s = RemoteLogic.state(true, "T", true, 1, 2, false)
        assertEquals(s, RemoteNowLogic.withNow(s, "", null, null, null))
        assertEquals(s.dropLast(1) + ",\"id\":\"7\",\"p\":\"u\",\"np\":\"Now\",\"ns\":100,\"ne\":200,\"xp\":\"Next\",\"xs\":200}",
            RemoteNowLogic.withNow(s, "7", "u", guide[1], guide[2]))
    }

    @Test fun seekStaysInsideTheTitle() {
        assertEquals(30_000L, RemoteNowLogic.seekMs(30, 60_000))
        assertEquals(60_000L, RemoteNowLogic.seekMs(999, 60_000))
        assertEquals(0L, RemoteNowLogic.seekMs(-5, 60_000))
        assertNull(RemoteNowLogic.seekMs(30, 0))
        assertNull(RemoteNowLogic.seekMs(null, 60_000))
    }

    @Test fun tracksAsText() {
        assertEquals("{\"a\":[{\"n\":\"\",\"l\":\"de\",\"c\":6,\"s\":true,\"ok\":true}],\"t\":[],\"off\":true}",
            RemoteNowLogic.tracks(listOf(RemoteNowLogic.Track("", "de", 6, true, true)), emptyList(), true))
    }
}
