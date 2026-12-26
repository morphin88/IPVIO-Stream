package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-603: when a game page asks for details, where the cursor goes on Live, and the kept sports texts. */
class SportGamePageLogicTest {
    @Test
    fun aPageAsksOnlyWhileItIsOnScreen() {
        assertTrue(SportGamePageLogic.onScreen(listOf("a"), "a"))
        assertTrue(SportGamePageLogic.onScreen(listOf(null, "a"), "a"))
        assertFalse(SportGamePageLogic.onScreen(listOf("a", null), "a"))   // a team page lies above
        assertFalse(SportGamePageLogic.onScreen(listOf("a", null, "b"), "a"))
        assertTrue(SportGamePageLogic.onScreen(emptyList(), "a"))   // next to the list on a tablet
        assertFalse(SportGamePageLogic.onScreen(listOf(null), "a"))
    }

    @Test
    fun aPageReloadsOnlyOnScreenAndWhileTheAppIsSeen() {
        assertTrue(SportGamePageLogic.reloadNow(listOf("l"), "l", visible = true))
        assertFalse(SportGamePageLogic.reloadNow(listOf("l"), "l", visible = false))   // app in the background
        assertFalse(SportGamePageLogic.reloadNow(listOf("l", null), "l", visible = true))   // another page lies above
        assertFalse(SportGamePageLogic.reloadNow(listOf("l", null), "l", visible = false))
    }

    @Test
    fun aGameThatDoesNotRunIsAskedOncePerState() {
        assertTrue(SportGamePageLogic.load(null, 0))
        assertFalse(SportGamePageLogic.load(0, 0))
        assertTrue(SportGamePageLogic.load(0, 1))   // kick-off with the page open
        assertTrue(SportGamePageLogic.load(1, 1))   // running: again and again
        assertTrue(SportGamePageLogic.load(1, 2))   // final whistle
        assertFalse(SportGamePageLogic.load(2, 2))
    }

    @Test
    fun theNeighbourTakesTheCursorWhenItsGameLeaves() {
        val before = listOf("a", "b", "c", "d")
        assertEquals("c", SportGamePageLogic.heir(before, listOf("a", "c", "d"), "b"))
        assertEquals("d", SportGamePageLogic.heir(before, listOf("a", "d"), "b"))
        assertEquals("c", SportGamePageLogic.heir(before, listOf("x", "c"), "d"))
        assertNull(SportGamePageLogic.heir(before, listOf("x", "b"), "b"))   // still there
        assertNull(SportGamePageLogic.heir(before, listOf("a"), null))   // the cursor is elsewhere
        assertNull(SportGamePageLogic.heir(before, emptyList(), "b"))
        assertNull(SportGamePageLogic.heir(before, listOf("y"), "b"))
    }

    @Test
    fun keptTextsAreTheSameAsFreshOnesAndTheStoreIsLimited() {
        var made = 0
        val memo = SportTextMemo<String, Int>(1_000) { made++; SportLogic.categoryOf(it, "") }
        val words = listOf("Fußball", "Tennis", "NBA", "Formel 1", "Nachrichten", "Golf", "UFC")
        val titles = List(900) { words[it % words.size] + " live " + it }
        repeat(3) { titles.forEach { t -> assertEquals(SportLogic.categoryOf(t, ""), memo[t]) } }
        assertEquals(900, made)
        repeat(5_000) { memo["other $it"] }
        assertTrue(memo.size <= 1_000)
    }

    @Test
    fun aKeptSearchTextBelongsToExactlyItsTexts() {
        val memo = SportTextMemo<List<String>, String>(100) { SportShowGroupLogic.haystack(it) }
        val a = listOf("Arena 1", "München – Köln")
        assertEquals(SportShowGroupLogic.haystack(a), memo[a])
        assertEquals(SportShowGroupLogic.haystack(a), memo[ArrayList(a)])
        assertEquals(SportShowGroupLogic.haystack(a + "Sport"), memo[a + "Sport"])
    }

    @Test
    fun theKeptSportOfAShowIsTheSameAsTheOldWayForEveryShowInOrder() {
        val words = listOf("Fußball", "Tennis", "NBA", "Formel 1", "Nachrichten", "Golf", "UFC", "Sport", "Halvern", "Eishockey", "NFL", "")
        val rnd = java.util.Random(603)
        fun text() = List(1 + rnd.nextInt(3)) { words[rnd.nextInt(words.size)] }.joinToString(" ")
        val titles = List(300) { text() + if (it % 2 == 0) " live" else "" }
        val channels = List(80) { "Arena " + text() + " " + text() }
        val shows = List(5_000) { titles[rnd.nextInt(titles.size)] to channels[rnd.nextInt(channels.size)] }
        repeat(2) {
            assertEquals(shows.map { SportLogic.categoryOf(it.first, it.second) }, shows.map { SportCategoryMemo.of(it.first, it.second) })
        }
        assertEquals(SportLogic.OTHER, SportLogic.categoryOf("", ""))
    }
}
