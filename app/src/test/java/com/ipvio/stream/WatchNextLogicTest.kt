package com.ipvio.stream

import com.ipvio.stream.WatchNextLogic.Action
import com.ipvio.stream.WatchNextLogic.Card
import com.ipvio.stream.WatchNextLogic.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchNextLogicTest {
    private fun item(id: String, kind: Kind = Kind.MOVIE, group: String = "Drama") =
        Item(id, kind, "Title $id", null, "http://host/$id", "http://img/$id.jpg", group)

    private fun entry(id: String, ts: Long = 100, season: Int = 0, ep: Int = 0, title: String = "Title $id", next: Boolean = false) =
        Entry(id, title, "http://host/$id", 60_000, 600_000, ts, season, ep, next)

    private fun card(id: String, ts: Long = 100) = Card(id, "Title $id", false, false, 0, 0, 60_000, 600_000, ts)

    @Test
    fun rowKeepsTheOrderAndDropsTitlesThatAreNotInTheList() {
        val byId = listOf(item("a"), item("b")).associateBy { it.id }
        val row = WatchNextLogic.row(listOf(entry("b"), entry("gone"), entry("a")), byId, noAdult = false)
        assertEquals(listOf("b", "a"), row.map { it.first.itemId })
    }

    @Test
    fun rowLeavesAdultTitlesOutWhenParentalControlAsksForIt() {
        val byId = listOf(item("a"), item("x", group = "Adult")).associateBy { it.id }
        val entries = listOf(entry("a"), entry("x"))
        assertEquals(listOf("a"), WatchNextLogic.row(entries, byId, noAdult = true).map { it.first.itemId })
        assertEquals(listOf("a", "x"), WatchNextLogic.row(entries, byId, noAdult = false).map { it.first.itemId })
    }

    /** T-563: an entry merged from another device, where the category is not private. */
    @Test
    fun rowLeavesTitlesOfPrivateCategoriesOutAndKeepsTheStoredEntries() {
        val byId = listOf(item("a"), item("p", group = "Secret"), item("s", Kind.SERIES, group = "Secret")).associateBy { it.id }
        val entries = listOf(entry("p"), entry("a"), entry("s"))
        val keys = setOf(PrivateLogic.key(Kind.MOVIE, "Secret"))
        val hidden = { i: Item -> PrivateLogic.isPrivate(i, keys, false) }
        assertEquals(listOf("a", "s"), WatchNextLogic.row(entries, byId, noAdult = false, hidden = hidden).map { it.first.itemId })
        assertEquals(listOf("a", "s"), WatchNextLogic.visible(WatchNextLogic.row(entries, byId, noAdult = false), noAdult = true, hidden = hidden).map { it.first.itemId })
        assertEquals(listOf("p", "a", "s"), entries.map { it.itemId })
        // a card that is already on the home screen is taken away
        val cards = WatchNextLogic.row(entries, byId, noAdult = false, hidden = hidden).map { (e, i) -> WatchNextLogic.card(e, i) }
        assertEquals(listOf(7L), WatchNextLogic.plan(listOf(Row(7, "p", true, 100), Row(8, "a", true, 100)), cards).delete)
    }

    @Test
    fun seriesCardTakesSeasonAndEpisodeFromTheTitleWhenTheEntryHasNone() {
        val c = WatchNextLogic.card(entry("s", title = "Show S2E5"), item("s", Kind.SERIES))
        assertEquals(2, c.season)
        assertEquals(5, c.episode)
        assertTrue(c.series)
    }

    @Test
    fun onlyWebAddressesBecomeArtwork() {
        assertNull(WatchNextLogic.card(entry("a"), item("a"), art = "file:///data/x.jpg").art)
        assertEquals("https://img/x.jpg", WatchNextLogic.card(entry("a"), item("a"), art = "https://img/x.jpg").art)
    }

    @Test
    fun planInsertsUpdatesAndDeletes() {
        val plan = WatchNextLogic.plan(
            listOf(Row(1, "a", true, 50), Row(2, "old", true, 50), Row(3, "a", true, 50)),
            listOf(card("a"), card("b"))
        )
        assertEquals(listOf("b"), plan.insert.map { it.id })
        assertEquals(listOf(1L), plan.update.map { it.first })
        assertEquals(listOf(2L, 3L), plan.delete)
    }

    @Test
    fun aCardTheViewerRemovedStaysRemovedUntilTheTitleIsWatchedAgain() {
        val rows = listOf(Row(1, "a", false, 100))
        val same = WatchNextLogic.plan(rows, listOf(card("a", ts = 100)))
        assertTrue(same.insert.isEmpty() && same.update.isEmpty() && same.delete.isEmpty())
        val again = WatchNextLogic.plan(rows, listOf(card("a", ts = 200)))
        assertEquals(listOf("a"), again.insert.map { it.id })
        assertEquals(listOf(1L), again.delete)
    }

    @Test
    fun switchedOffOrNothingStartedClearsTheHomeScreen() {
        assertEquals(Action.CLEAR, WatchNextLogic.action(false, true, true, true, false))
        assertEquals(Action.CLEAR, WatchNextLogic.action(true, false, true, true, false))
        assertEquals(Action.CLEAR, WatchNextLogic.action(true, true, false, true, false))
    }

    @Test
    fun aListThatIsStillLoadingKeepsTheCardsUnlessTheyBelongToAnotherProfile() {
        assertEquals(Action.KEEP, WatchNextLogic.action(true, true, true, false, false))
        assertEquals(Action.CLEAR, WatchNextLogic.action(true, true, true, false, true))
        assertEquals(Action.PUBLISH, WatchNextLogic.action(true, true, true, true, true))
    }

    /** A launcher sends a card with its own flags (NEW_TASK only): a running app gets it only when the activity is singleTop. */
    @Test
    fun mainActivityTakesACardWhileTheAppIsRunning() {
        val manifest = java.io.File("src/main/AndroidManifest.xml").readText()
        val main = manifest.substringAfter("android:name=\".MainActivity\"").substringBefore("<intent-filter>")
        assertTrue(main.contains("android:launchMode=\"singleTop\""))
    }
}
