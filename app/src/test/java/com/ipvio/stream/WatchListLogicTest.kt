package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-701 (#614, B-1111): watchlist words. */
class WatchListLogicTest {
    private val now = 1_000_000L
    private fun show(ch: String, title: String, inMin: Long, desc: String = "") =
        WatchListLogic.Show(ch, "Channel $ch", title, desc, now + inMin * 60, now + (inMin + 90) * 60)
    private fun pick(
        words: List<String>, shows: List<WatchListLogic.Show>, hours: Int = 24, inDesc: Boolean = false,
        reminded: Set<String> = emptySet(), before: List<WatchListLogic.Auto> = emptyList()
    ) = WatchListLogic.pick(words, shows, now, hours, inDesc, reminded, before).map { it.first.reminderKey }

    @Test fun wholeWordsOnly() {
        assertTrue(WatchListLogic.matches("Live: Bundesliga - Matchday 3", WatchListLogic.tokens("bundesliga")))
        assertFalse(WatchListLogic.matches("Party time", WatchListLogic.tokens("art")))
        assertTrue(WatchListLogic.matches("Formula 1: Qualifying", WatchListLogic.tokens("Formula 1")))
        assertFalse(WatchListLogic.matches("Formula E, 1 race", WatchListLogic.tokens("Formula 1")))
    }

    @Test fun onlyUpcomingShowsInsideTheHorizon() {
        val shows = listOf(show("a", "Derby", -10), show("a", "Derby", 120), show("a", "Derby", 23 * 60), show("a", "Derby", 25 * 60))
        assertEquals(listOf(shows[1].reminderKey, shows[2].reminderKey), pick(listOf("derby"), shows))
        assertEquals(listOf(shows[1].reminderKey), pick(listOf("derby"), shows, hours = 6))
    }

    @Test fun descriptionsOnlyWhenAsked() {
        val shows = listOf(show("a", "Sports night", 60, "Highlights of the Bundesliga"))
        assertTrue(pick(listOf("Bundesliga"), shows).isEmpty())
        assertEquals(1, pick(listOf("Bundesliga"), shows, inDesc = true).size)
    }

    @Test fun oneReminderPerBroadcastAndTheFirstChannelWins() {
        val shows = listOf(show("fav", "Derby", 60), show("other", "Derby", 60))
        assertEquals(listOf(shows[0].reminderKey), pick(listOf("derby"), shows))
        assertTrue(pick(listOf("derby"), shows, reminded = setOf(shows[1].reminderKey)).isEmpty())
    }

    @Test fun aCancelledReminderDoesNotComeBack() {
        val s = show("a", "Derby", 60)
        val before = listOf(WatchListLogic.Auto(s.signature, "derby", s.reminderKey, s.start))
        assertTrue(pick(listOf("derby"), listOf(s), before = before).isEmpty())
        // also not through a quality variant of the channel
        assertTrue(pick(listOf("derby"), listOf(show("b", "Derby", 60)), before = before).isEmpty())
    }

    @Test fun atMostFiveWaitingPerWord() {
        val shows = (1..8).map { show("a", "Derby $it", it * 60L) }
        assertEquals(WatchListLogic.PER_WORD, pick(listOf("derby"), shows).size)
        val before = shows.take(5).map { WatchListLogic.Auto(it.signature, "derby", it.reminderKey, it.start) }
        assertTrue(pick(listOf("derby"), shows, reminded = before.map { it.reminderKey }.toSet(), before = before).isEmpty())
        // cancelled ones free their place
        assertEquals(3, pick(listOf("derby"), shows, before = before).size)
    }

    @Test fun addingWords() {
        assertEquals(listOf("Bundesliga"), WatchListLogic.add(emptyList(), "  Bundesliga "))
        assertEquals(listOf("Bundesliga"), WatchListLogic.add(listOf("Bundesliga"), "BUNDESLIGA"))
        assertEquals(emptyList<String>(), WatchListLogic.add(emptyList(), "a"))
        assertEquals(emptyList<String>(), WatchListLogic.add(emptyList(), " - "))
        val full = (1..WatchListLogic.MAX_WORDS).map { "word$it" }
        assertEquals(full, WatchListLogic.add(full, "more"))
    }

    @Test fun storedTextRoundTrip() {
        val a = listOf(WatchListLogic.Auto("derby@5", "derby", "c@5", 5))
        assertEquals(WatchListLogic.encode(a), WatchListLogic.encode(WatchListLogic.decode(WatchListLogic.encode(a) + "\nbroken")))
    }

    // T-713: a long programme title is cut between words, so the saved name still matches the title
    @Test fun aLongTitleIsCutBetweenWords() {
        val title = "The Very Long Evening Programme About Countries And Mountains Around The World"
        val saved = WatchListLogic.add(emptyList(), title).single()
        assertTrue(saved.length <= WatchListLogic.MAX_LENGTH)
        assertTrue(WatchListLogic.matches(title, WatchListLogic.tokens(saved)))
        assertEquals("News", WatchListLogic.short("News"))
        assertTrue(WatchListLogic.short(title).endsWith(" …"))
    }
}
