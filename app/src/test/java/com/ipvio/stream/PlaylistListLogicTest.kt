package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistListLogicTest {

    @Test fun parseKeepsEntriesAfterADamagedOne() {
        val json = """[{"name":"A","url":"http://a"},"oops",{"name":"C"},{"name":"D","url":"http://d"}]"""
        assertEquals(listOf(PlaylistListLogic.Entry("A", "http://a"), PlaylistListLogic.Entry("D", "http://d")), PlaylistListLogic.parse(json))
    }
    @Test fun parseOfGarbageOrNullIsEmpty() {
        assertTrue(PlaylistListLogic.parse(null).isEmpty())
        assertTrue(PlaylistListLogic.parse("not json").isEmpty())
    }
    @Test fun parseUsesTheAddressWhenTheNameIsMissing() {
        assertEquals("http://a", PlaylistListLogic.parse("""[{"url":"http://a"}]""").single().name)
    }
    @Test fun mergeAddsOnlyUnknownAddresses() {
        val cur = listOf(PlaylistListLogic.Entry("New", "http://a"))
        val rec = listOf(PlaylistListLogic.Entry("Old A", "http://a "), PlaylistListLogic.Entry("B", "http://b"))
        assertEquals(listOf("http://a", "http://b"), PlaylistListLogic.merge(cur, rec).map { it.url })
        assertEquals("New", PlaylistListLogic.merge(cur, rec).first().name)
    }
    @Test fun stashKeepsEveryCopyOnce() {
        var s: String? = null
        s = PlaylistListLogic.stashAdd(s, "t1")
        s = PlaylistListLogic.stashAdd(s, "t2")
        s = PlaylistListLogic.stashAdd(s, "t1")
        assertEquals(listOf("t1", "t2"), PlaylistListLogic.stashTokens(s))
    }
    @Test fun stashRemoveGivesNullWhenEmpty() {
        val s = PlaylistListLogic.stashAdd(null, "t1")
        assertNull(PlaylistListLogic.stashRemove(s, "t1"))
        assertEquals(listOf("t1"), PlaylistListLogic.stashTokens(PlaylistListLogic.stashRemove(PlaylistListLogic.stashAdd(s, "t2"), "t2")))
    }
    @Test fun stashOfGarbageIsEmpty() = assertTrue(PlaylistListLogic.stashTokens("x").isEmpty())
    @Test fun toJsonRoundTrips() {
        val l = listOf(PlaylistListLogic.Entry("A", "http://a?x=1&y=2"), PlaylistListLogic.Entry("B", "http://b"))
        assertEquals(l, PlaylistListLogic.parse(PlaylistListLogic.toJson(l)))
    }

    // ---- T-548 (#367): the active playlist after a late keystore, after a removal ----

    private fun e(vararg n: String) = n.map { PlaylistListLogic.Entry(it, "http://$it") }

    @Test fun theStoredChoiceSurvivesALateKeystore() {
        // three playlists, the third one active; the list in memory was empty until the keystore was ready
        val stored = e("a", "b", "c")
        assertEquals(2, PlaylistListLogic.activeAfterRecovery(emptyList(), 0, stored, 2, PlaylistListLogic.merge(emptyList(), stored)))
    }
    @Test fun theStoredChoiceIsFoundByAddressWhenAnOlderCopyComesFirst() {
        val stored = e("b", "c")
        val merged = PlaylistListLogic.merge(e("a"), stored)   // "a" from an older copy that was kept
        assertEquals("http://c", merged[PlaylistListLogic.activeAfterRecovery(emptyList(), 0, stored, 1, merged)].url)
    }
    @Test fun aPlaylistAddedMeanwhileStaysActive() {
        val now = e("new")
        val merged = PlaylistListLogic.merge(now, e("a", "b"))
        assertEquals(0, PlaylistListLogic.activeAfterRecovery(now, 0, e("a", "b"), 1, merged))
    }
    @Test fun aStoredChoiceOutsideTheListIsCut() {
        assertEquals(1, PlaylistListLogic.activeAfterRecovery(emptyList(), 0, e("a", "b"), 7, e("a", "b")))
        assertEquals(0, PlaylistListLogic.activeAfterRecovery(emptyList(), 0, emptyList(), 3, emptyList()))
        assertEquals(0, PlaylistListLogic.activeAfterRecovery(emptyList(), 0, e("a"), -1, e("a")))
    }

    @Test fun removingAnotherPlaylistKeepsTheActiveOne() {
        for (size in 2..5) for (active in 0 until size) for (removed in 0 until size) {
            val before = (0 until size).toList()
            val after = before - removed
            val now = after[PlaylistListLogic.activeAfterRemoval(active, removed, after.size)]
            if (removed != active) assertEquals("size $size, active $active, removed $removed", active, now)
        }
    }
    @Test fun removingTheActivePlaylistGoesToTheNextOrTheLast() {
        assertEquals(1, PlaylistListLogic.activeAfterRemoval(1, 1, 2))   // a, B, c: c moves up
        assertEquals(1, PlaylistListLogic.activeAfterRemoval(2, 2, 2))   // a, b, C: b
        assertEquals(0, PlaylistListLogic.activeAfterRemoval(0, 0, 0))   // nothing left
    }

    @Test fun theStartTriesTwelveTimesTheReturnToTheAppOnce() {
        assertEquals(12, generateSequence(1) { it + 1 }.first { !PlaylistListLogic.retryAgain(false, long = true, tries = it) })
        assertEquals(1, generateSequence(1) { it + 1 }.first { !PlaylistListLogic.retryAgain(false, long = false, tries = it) })
        assertEquals(1, generateSequence(1) { it + 1 }.first { !PlaylistListLogic.retryAgain(true, long = true, tries = it) })
    }
}
