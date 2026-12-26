package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-552: the movies the Anime and Kids hub are made of, while hub titles are hidden on Movies and Home (pure, no Android). */
class HubMoviesLogicTest {
    private data class M(val id: Int, val title: String, val year: Int?, val lang: String = "en", val hidden: Boolean = false)

    private fun merge(list: List<M>, key: (M) -> String) = LangMergeLogic.merge(list, key, { it.lang }, listOf("en"))

    private fun hub(every: List<M>, visible: (List<M>) -> List<M> = { it }) =
        HubMoviesLogic.movies(every, { it.title }, { it.year }, { it.lang }, visible, ::merge)

    /** Before the fix all hidden movies had the same empty key, so one per language was left. */
    @Test fun hiddenMovies_allStayInTheHub() {
        val every = (1..500).map { M(it, "Title $it", 1990 + it % 30, if (it % 2 == 0) "de" else "en", hidden = it % 5 != 0) }
        assertEquals(every, hub(every))
    }

    /** The path before the fix: a key function that only knows the shown movies must not make one title of all others. */
    @Test fun keyFnOfTheShownMovies_keepsTheHiddenOnesApart() {
        val every = (1..500).map { M(it, "Title $it", 2000, if (it % 2 == 0) "de" else "en", hidden = it % 5 != 0) }
        val key = TitleYearLogic.keyFn(every.filterNot { it.hidden }, { it.title }, { it.year })
        assertEquals(every, merge(PlaylistLogic.firstPerKey(every) { key(it) + "|" + it.lang }, key))
    }

    /** The year of a hidden title is found among the hidden titles too: one card for its copies, as on the page Movies. */
    @Test fun copiesOfAHiddenMovie_areOneCard() {
        val every = listOf(
            M(1, "Akira", null, "de", hidden = true), M(2, "Akira", 1988, "en", hidden = true), M(3, "Akira", 1988, "en", hidden = true),
            M(4, "Heat", 1995)
        )
        assertEquals(listOf(2, 4), hub(every).map { it.id })
    }

    @Test fun remakes_stayTwoCards() {
        val every = listOf(M(1, "Ghost", 1995, hidden = true), M(2, "Ghost", 2017, hidden = true))
        assertEquals(listOf(1, 2), hub(every).map { it.id })
    }

    /** Private categories are left out before the languages are merged, so a private copy does not take the card. */
    @Test fun titlesLeftOut_doNotTakeTheCard() {
        val every = listOf(M(1, "Akira", 1988, "en", hidden = true), M(2, "Akira", 1988, "de", hidden = true))
        assertEquals(listOf(2), hub(every) { l -> l.filter { it.id != 1 } }.map { it.id })
    }

    /** With nothing hidden the hub's list is the list of the page Movies. */
    @Test fun nothingHidden_isTheListOfMovies() {
        val every = (1..300).map { M(it, "Title ${it % 120}", if (it % 7 == 0) null else 2000 + it % 3, if (it % 2 == 0) "de" else "en") }
        val key = TitleYearLogic.keyFn(every, { it.title }, { it.year })
        assertEquals(merge(PlaylistLogic.firstPerKey(every) { key(it) + "|" + it.lang }, key), hub(every))
    }
}
