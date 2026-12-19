package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.Genre
import com.ipvio.stream.DiscoverLogic.GenreChoice
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.TimeSlot
import com.ipvio.stream.DiscoverScreenLogic as L
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-275i: the genre choice of the Discover picker, the "More like this" fallback (JVM, no Android). */
class DiscoverGenreTest {

    private fun cand(id: String, tv: Boolean = false, vararg genres: Int) = Candidate(id, "k$id", tv, genres.toList())

    @Test fun movieGenreUsesMovieId() {
        assertTrue(DiscoverLogic.genreMatches(cand("1", false, Genre.ACTION), GenreChoice.ACTION))
        assertFalse(DiscoverLogic.genreMatches(cand("1", false, Genre.COMEDY), GenreChoice.ACTION))
    }

    @Test fun seriesGenreUsesTvId() {
        assertTrue(DiscoverLogic.genreMatches(cand("2", true, Genre.TV_ACTION_ADVENTURE), GenreChoice.ACTION))
        // A movie id is not a series id: a series tagged with the movie id 28 does not match
        assertFalse(DiscoverLogic.genreMatches(cand("2", true, Genre.ACTION), GenreChoice.ACTION))
    }

    @Test fun anyGenreMatchesEveryTitle() {
        assertTrue(DiscoverLogic.genreMatches(cand("3", true), null))
        assertTrue(DiscoverLogic.genreMatches(cand("4"), null))
    }

    @Test fun choiceWithGenreRoundTrips() {
        val c = L.Choice(Mood.FUNNY, TimeSlot.UP_TO_90, ContentType.MOVIES, GenreChoice.COMEDY)
        assertEquals("funny,u90,movies,comedy", L.encodeChoice(c))
        assertEquals(c, L.decodeChoice(L.encodeChoice(c)))
    }

    @Test fun choiceWithoutGenreKeepsThreePartForm() {
        val c = L.Choice(Mood.FUNNY, TimeSlot.UP_TO_90, ContentType.MOVIES)
        assertEquals("funny,u90,movies", L.encodeChoice(c))
        // A value stored before the genre existed still reads, with any genre
        assertEquals(c, L.decodeChoice("funny,u90,movies"))
        assertNull(L.decodeChoice("funny,u90,movies,nope"))
    }

    @Test fun widenDropsGenreAfterTimeAndType() {
        val c = L.Choice(Mood.ACTION, TimeSlot.ANY, ContentType.BOTH, GenreChoice.HORROR)
        val w = L.widen(c)!!
        assertNull(w.first.genre)
        assertEquals(L.WIDEN_GENRE, w.second)
        assertNull(L.widen(w.first))
        val timeFirst = L.widen(L.Choice(Mood.ACTION, TimeSlot.UP_TO_60, ContentType.MOVIES, GenreChoice.HORROR))!!
        assertEquals(L.WIDEN_TIME, timeFirst.second)
        assertEquals(GenreChoice.HORROR, timeFirst.first.genre)
    }

    @Test fun genreNeighboursShareKindAndGenre() {
        val seed = cand("s", false, Genre.HORROR, Genre.THRILLER)
        val pool = listOf(seed, cand("a", false, Genre.HORROR), cand("b", false, Genre.COMEDY), cand("c", true, Genre.HORROR))
        assertEquals(setOf("a"), L.genreNeighbours(seed, pool))
    }

    @Test fun genreNeighboursEmptyWithoutGenres() {
        assertTrue(L.genreNeighbours(cand("e", false), listOf(cand("x", false, Genre.HORROR))).isEmpty())
    }

    @Test fun everyPickerGenreHasLabelAndUniqueKey() {
        assertEquals(GenreChoice.values().size, GenreChoice.values().map { it.key }.toSet().size)
        for (g in GenreChoice.values()) assertTrue(g.name, L.genreText(g) in L.GENRE_LABELS)
        assertEquals(GenreChoice.values().size, L.GENRE_LABELS.toSet().size)
        assertEquals("Egal", L.genreText(null))
    }

    @Test fun profileGenreRowsUseNamesAndPercent() {
        val rows = L.genreRows(mapOf(35 to 1.0, 27 to -0.5, 99999 to 0.9))
        assertEquals(listOf(L.genreText(DiscoverLogic.GenreChoice.COMEDY) to 100, L.genreText(DiscoverLogic.GenreChoice.HORROR) to -50), rows)
        assertNull(L.genreName(99999))
    }

    @Test fun profileMoodRowsMostPickedFirst() {
        assertEquals(listOf(L.moodText(Mood.SCARY) to 4, L.moodText(Mood.FUNNY) to 2), L.moodRows(mapOf("funny" to 2, "scary" to 4, "unknown" to 9)))
    }

    @Test fun undoRemovesTitleFromLikedAndDisliked() {
        val p = DiscoverPrefsLogic.Profile(liked = listOf(DiscoverPrefsLogic.Signal("m:1")), disliked = listOf(DiscoverPrefsLogic.Signal("m:2")))
        assertEquals(emptyList<DiscoverPrefsLogic.Signal>(), DiscoverPrefsLogic.undo(p, "m:1", true).liked)
        assertEquals(emptyList<DiscoverPrefsLogic.Signal>(), DiscoverPrefsLogic.undo(p, "m:2", true).disliked)
        assertEquals(p, DiscoverPrefsLogic.undo(p, "m:1", false))
    }

    @Test fun genreRowShowsShortListUntilExpanded() {
        val (short, more) = L.genreRow(false, null)
        assertEquals(L.GENRE_SHOWN + 1, short.size)
        assertTrue(more)
        assertNull(short.first())
        val (all, moreAll) = L.genreRow(true, null)
        assertEquals(GenreChoice.values().size + 1, all.size)
        assertFalse(moreAll)
        // A hidden genre chosen (stored choice) opens the whole row
        val (hidden, moreHidden) = L.genreRow(false, GenreChoice.DOCUMENTARY)
        assertEquals(all.size, hidden.size)
        assertFalse(moreHidden)
    }
}
