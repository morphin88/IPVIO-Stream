package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistNumberLogicTest {
    /** The TV's side of "pls" and "pldel". */
    private class Tv(vararg urls: String) {
        val lists = urls.toMutableList()
        val numbers = PlaylistNumberLogic(501)
        fun page(): Map<String, Int> = lists.zip(numbers.numbers(lists)).toMap()
        fun delete(i: Int?): Boolean = numbers.find(i, lists)?.let { lists.remove(it) } ?: false
    }

    @Test fun twoDeletionsFromTheSamePageRemoveTheTwoPlaylistsAskedAbout() {
        val tv = Tv("a", "b", "c", "d")
        val page = tv.page()
        assertTrue(tv.delete(page["a"]))
        assertTrue(tv.delete(page["b"]))   // the page was not loaded again; the place in the list would now be c
        assertEquals(listOf("c", "d"), tv.lists)
    }

    @Test fun aPageOpenedBeforeADeletionElsewhereStillMeansTheSamePlaylist() {
        val tv = Tv("a", "b", "c")
        val first = tv.page()
        tv.lists.remove("a")          // on the TV or on another phone
        val second = tv.page()        // the list was handed out again, but the first page still shows the old one
        assertEquals(first["b"], second["b"])
        assertTrue(tv.delete(first["b"]))
        assertEquals(listOf("c"), tv.lists)
    }

    @Test fun aDeletedPlaylistAndAnUnknownNumberAreRefused() {
        val tv = Tv("a", "b")
        val page = tv.page()
        tv.delete(page["a"])
        for (i in listOf(page["a"], 0, 1, -1, null)) assertNull("$i", tv.numbers.find(i, tv.lists))
        assertEquals(listOf("b"), tv.lists)
    }

    @Test fun aNumberIsNeverGivenToAnotherPlaylist() {
        val tv = Tv("a", "b")
        val page = tv.page()
        tv.delete(page["b"])
        tv.lists.add("c")
        assertTrue(tv.page()["c"] !in page.values)
        assertNull(tv.numbers.find(page["b"], tv.lists))
    }

    @Test fun aPlaylistKeepsItsNumberWhenThePhoneChangesItsAddress() {
        val tv = Tv("a", "b")
        val page = tv.page()
        tv.numbers.moving("a", "a2")
        assertEquals("a", tv.numbers.find(page["a"], tv.lists))    // still being checked, or refused
        tv.lists[0] = "a2"
        assertEquals("a2", tv.numbers.find(page["a"], tv.lists))   // the open page, without loading it again
        assertEquals(page["a"], tv.page()["a2"])
    }

    @Test fun anAddressThatBecameAnotherPlaylistIsNotTheChangedOne() {
        val tv = Tv("a", "b")
        val page = tv.page()
        tv.numbers.moving("a", "x")   // did not load, a stays
        tv.lists.add("x")             // added as a playlist of its own
        val x = tv.page()["x"]
        assertTrue(x != page["a"])
        tv.delete(page["a"])
        assertNull(tv.numbers.find(page["a"], tv.lists))
        assertEquals("x", tv.numbers.find(x, tv.lists))
    }
}
