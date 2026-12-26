package com.ipvio.stream

import com.ipvio.stream.PreviewRowLogic.Action
import com.ipvio.stream.PreviewRowLogic.Card
import com.ipvio.stream.PreviewRowLogic.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewRowLogicTest {
    private fun item(id: String, kind: Kind = Kind.MOVIE, title: String = "Title $id") =
        Item(id, kind, title, null, "http://host/$id", null, "G")

    private fun card(id: String, weight: Int = 1) = Card(id, "T$id", false, null, false, weight)

    @Test
    fun cardsKeepTheRankAsWeightAndLeaveOutLiveAndDuplicates() {
        val items = listOf(item("a"), item("live", Kind.LIVE), item("b", Kind.SERIES), item("a"), item("c", title = " "), item("d"))
        val cards = PreviewRowLogic.cards(items) { null to false }
        assertEquals(listOf("a", "b", "d"), cards.map { it.id })
        assertEquals(listOf(3, 2, 1), cards.map { it.weight })
        assertEquals(listOf(false, true, false), cards.map { it.series })
    }

    @Test
    fun cardsAreCappedAtTheLauncherLimit() {
        val cards = PreviewRowLogic.cards((1..20).map { item("i$it") }) { null to false }
        assertEquals(PreviewRowLogic.MAX_CARDS, cards.size)
        assertEquals(PreviewRowLogic.MAX_CARDS, cards.first().weight)
        assertEquals(1, cards.last().weight)
    }

    @Test
    fun onlyWebPicturesAreUsedAndWideOnlyWithAPicture() {
        val cards = PreviewRowLogic.cards(listOf(item("a"), item("b"), item("c"))) { i ->
            when (i.id) {
                "a" -> "https://img/x.jpg" to true
                "b" -> "file:///x.jpg" to true
                else -> null to true
            }
        }
        assertEquals("https://img/x.jpg", cards[0].art)
        assertTrue(cards[0].wideArt)
        assertNull(cards[1].art)
        assertFalse(cards[1].wideArt)
        assertNull(cards[2].art)
        assertFalse(cards[2].wideArt)
    }

    @Test
    fun planInsertsUpdatesAndDeletes() {
        val rows = listOf(Row(1, "a"), Row(2, "gone"), Row(3, "b"), Row(4, "a"))
        val plan = PreviewRowLogic.plan(rows, listOf(card("a", 3), card("b", 2), card("new", 1)))
        assertEquals(listOf("new"), plan.insert.map { it.id })
        assertEquals(listOf(1L, 3L), plan.update.map { it.first })
        assertEquals(listOf(2L, 4L), plan.delete)   // a title that is not wanted any more, and a second card of "a"
    }

    @Test
    fun planWithNoCardsEmptiesTheChannel() {
        val plan = PreviewRowLogic.plan(listOf(Row(1, "a"), Row(2, "b")), emptyList())
        assertTrue(plan.insert.isEmpty() && plan.update.isEmpty())
        assertEquals(listOf(1L, 2L), plan.delete)
    }

    @Test
    fun actionFollowsTheSwitchDiscoverAndTheList() {
        assertEquals(Action.CLEAR, PreviewRowLogic.action(false, true, true, true, false))   // switch off
        assertEquals(Action.CLEAR, PreviewRowLogic.action(true, false, true, true, false))   // Discover off or no TMDB key
        assertEquals(Action.CLEAR, PreviewRowLogic.action(true, true, false, true, false))   // no playlist
        assertEquals(Action.PUBLISH, PreviewRowLogic.action(true, true, true, true, false))
        assertEquals(Action.KEEP, PreviewRowLogic.action(true, true, true, false, false))    // list still loading
        assertEquals(Action.CLEAR, PreviewRowLogic.action(true, true, true, false, true))    // another profile's cards must go
    }

    @Test
    fun theSeedChangesOncePerDay() {
        val day = 86_400_000L
        assertEquals(PreviewRowLogic.daySeed(5 * day), PreviewRowLogic.daySeed(5 * day + day - 1))
        assertTrue(PreviewRowLogic.daySeed(5 * day) != PreviewRowLogic.daySeed(6 * day))
    }

    @Test
    fun aSelectedCardIsOnlyBelievedWhenPublishedForTheActiveProfile() {
        val published = setOf("a", "b")
        assertTrue(PreviewRowLogic.accepts("a", published, 2, 2))
        assertFalse(PreviewRowLogic.accepts("x", published, 2, 2))
        assertFalse(PreviewRowLogic.accepts("a", published, 1, 2))
        assertFalse(PreviewRowLogic.accepts("a", emptySet(), 2, 2))
    }

    @Test
    fun theSwitchIsOffByDefaultAndStoredUnderItsOwnKey() {
        val general = java.io.File("src/main/java/com/ipvio/stream/General.kt").readText()
        assertTrue(general.contains("var recommendRow by mutableStateOf(false)"))
        assertTrue(general.contains("p.getBoolean(\"recommend_row\", false)"))
    }
}
