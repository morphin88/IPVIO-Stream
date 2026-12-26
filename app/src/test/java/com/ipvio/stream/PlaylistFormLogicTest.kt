package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistFormLogicTest {
    // S16-13: "Add" with a saved address keeps what is stored there, unless the user changed it in the form
    @Test fun anUntouchedFormDoesNotWriteOverASavedPlaylist() {
        assertFalse(PlaylistFormLogic.writesBackups(isNew = false, typed = listOf(""), start = listOf("")))
        assertFalse(PlaylistFormLogic.writesBackups(isNew = false, typed = listOf("", ""), start = emptyList()))
        assertFalse(PlaylistFormLogic.writesIdentifier(isNew = false, chosen = false, start = false))
    }

    @Test fun aChangeInTheFormIsStoredForASavedPlaylist() {
        assertTrue(PlaylistFormLogic.writesBackups(false, listOf("http://b.example"), listOf("")))
        assertTrue(PlaylistFormLogic.writesBackups(false, listOf(""), listOf("http://b.example")))
        assertTrue(PlaylistFormLogic.writesIdentifier(false, true, false))
    }

    @Test fun aNewPlaylistIsAlwaysWritten() {
        assertTrue(PlaylistFormLogic.writesBackups(true, listOf(""), listOf("")))
        assertTrue(PlaylistFormLogic.writesIdentifier(true, false, false))
    }

    // S16-14: the content choice goes with a new address only when it is certainly the same playlist
    private val old = "http://a.example:8080/get.php?username=anna&password=one&type=m3u_plus"

    @Test fun aNewPasswordOrAMovedServerIsTheSamePlaylist() {
        assertTrue(PlaylistFormLogic.samePlaylist(old, old.replace("password=one", "password=two"), false))
        assertTrue(PlaylistFormLogic.samePlaylist(old, old.replace("a.example:8080", "b.example"), false))
    }

    @Test fun anotherAccountIsNotKnownToBeTheSamePlaylist() {
        assertFalse(PlaylistFormLogic.samePlaylist(old, old.replace("anna", "ben"), false))
        assertFalse(PlaylistFormLogic.samePlaylist(old, "http://b.example/get.php?username=anna&password=two", false))
        assertFalse(PlaylistFormLogic.samePlaylist("http://a.example/list.m3u", "http://a.example/other.m3u", false))
        assertFalse(PlaylistFormLogic.samePlaylist(old, "http://a.example/list.m3u", true))
    }

    @Test fun aLoginFileNamesTheSamePlaylist() {
        assertTrue(PlaylistFormLogic.samePlaylist(old, old.replace("anna", "ben").replace("one", "two"), true))
    }

    @Test fun aPortalIsTheSameWithTheSamePortalAndMac() {
        val a = "stalker:http://p.example/c/#mac=00:1A:79:12:34:56"
        assertTrue(PlaylistFormLogic.samePlaylist(a, "$a#sn=123", false))
        assertFalse(PlaylistFormLogic.samePlaylist(a, a.replace("34:56", "34:57"), false))
        assertFalse(PlaylistFormLogic.samePlaylist(a, a.replace("p.example", "q.example"), false))
    }

    // S16-19: the edit window follows its playlist, not its place in the list
    @Test fun theWindowFollowsItsPlaylistWhenOneAboveIsDeleted() {
        assertEquals(0, PlaylistFormLogic.follow(listOf("a", "b", "c"), "b", listOf("b", "c")))
        assertEquals(1, PlaylistFormLogic.follow(listOf("a", "b"), "b", listOf("a", "b", "c")))
    }

    @Test fun theWindowStaysWithAPlaylistThatGotANewAddress() {
        assertEquals(1, PlaylistFormLogic.follow(listOf("a", "b", "c"), "b", listOf("a", "b2", "c")))
    }

    @Test fun theWindowClosesWhenItsPlaylistIsGone() {
        assertEquals(null, PlaylistFormLogic.follow(listOf("a", "b", "c"), "b", listOf("a", "c")))
        assertEquals(null, PlaylistFormLogic.follow(listOf("a"), "a", emptyList()))
        assertEquals(null, PlaylistFormLogic.follow(listOf("a", "b"), "a", listOf("b", "d")))
    }

    // S16-18: a restore can remove the playlist again, "Undo last restore" then needs its file
    @Test fun aCopyThatEverBecameAPlaylistIsNeverRemoved() {
        val copies = PlaylistFormLogic.Copies()
        copies.made("saved", 0L)
        copies.made("left", 0L)
        copies.becamePlaylist("saved")
        // the playlist is gone again, as after a restore
        assertEquals(listOf("left"), copies.sweep(saved = emptySet(), loading = emptySet(), now = 1_000_000L))
        assertEquals(emptyList<String>(), copies.sweep(emptySet(), emptySet(), 2_000_000L))
    }

    // S16-18: copies of loads that never became a playlist
    @Test fun onlyOldCopiesThatNothingNamesAreRemoved() {
        val made = mapOf("saved" to 0L, "running" to 0L, "left" to 0L, "justMade" to 900_000L)
        val (remove, forget) = PlaylistFormLogic.leftCopies(made, saved = setOf("saved"), loading = setOf("running"), now = 1_000_000L)
        assertEquals(listOf("left"), remove)
        // the running one stays watched: its load may still fail
        assertEquals(setOf("saved", "left"), forget.toSet())
    }
}
