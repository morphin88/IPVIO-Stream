package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.GenreChoice
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.Parts
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverLogic.TimeSlot
import com.ipvio.stream.DiscoverScreenLogic.Choice
import com.ipvio.stream.DiscoverScreenLogic.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverFlowLogic as F

/** T-377: the guided Discover flow (Back, step rail, never twice in one visit, welcome posters, texts). */
class DiscoverFlowLogicTest {

    private fun cand(id: String, title: String, tv: Boolean = false, genre: Int = 28, rating: Double? = 7.0, votes: Int = 100) =
        Candidate(itemId = id, tmdbKey = (if (tv) "t:" else "m:") + id, isTv = tv, genreIds = listOf(genre), rating = rating, votes = votes, title = title)

    private fun scored(c: Candidate, score: Double = 1.0) = Scored(c, Parts(score, 0.0, 0.0, 0.0, 0.0, 0.0))

    // ---- Back ----

    @Test fun back_walksTheFlowBackwards() {
        assertEquals(F.Target(Stage.PICKER, 3), F.back(Stage.RESULTS, 0, picker = true))
        assertEquals(F.Target(Stage.PICKER, 2), F.back(Stage.PICKER, 3, picker = true))
        assertEquals(F.Target(Stage.PICKER, 0), F.back(Stage.PICKER, 1, picker = true))
        assertEquals(F.Target(Stage.WELCOME, 0), F.back(Stage.PICKER, 0, picker = true))
    }

    @Test fun back_leavesFromWelcomeAndFromResultsWithoutPicker() {
        assertNull(F.back(Stage.WELCOME, 0, picker = true))
        assertNull(F.back(Stage.RESULTS, 0, picker = false))
    }

    @Test fun startStage_isWelcomeWithPicker() {
        assertEquals(Stage.WELCOME, DiscoverScreenLogic.startStage(picker = true))
        assertEquals(Stage.RESULTS, DiscoverScreenLogic.startStage(picker = false))
    }

    // ---- Step rail ----

    @Test fun rail_showsAnswersOfDoneStepsAndTitlesOfTheRest() {
        val c = Choice(Mood.EXCITING, TimeSlot.UP_TO_90, ContentType.MOVIES, GenreChoice.CRIME)
        assertEquals(F.RailState.DONE, F.railState(0, 2))
        assertEquals(F.RailState.CURRENT, F.railState(2, 2))
        assertEquals(F.RailState.NEXT, F.railState(3, 2))
        assertEquals("Krimi", F.railLabel(0, 2, c))
        assertEquals("Spannend", F.railLabel(1, 2, c))
        assertEquals("Zeit", F.railLabel(2, 2, c))
        assertEquals("Typ", F.railLabel(3, 2, c))
    }

    @Test fun summary_hasTheFourAnswersInStepOrder() {
        val c = Choice(Mood.SURPRISE, TimeSlot.ANY, ContentType.BOTH, null)
        assertEquals(listOf("Egal", "Überrasch mich", "Egal", "Filme und Serien"), F.summary(c))
    }

    @Test fun questions_oneForEveryStep() {
        assertEquals(DiscoverScreenLogic.STEPS, F.QUESTIONS.size)
        assertEquals(F.QUESTIONS.size, F.QUESTIONS.toSet().size)
    }

    // ---- Never twice ----

    @Test fun titleKey_ignoresCaseBracketsLanguageTagsAndPunctuation() {
        assertEquals("fullmetalalchemistbrotherhood", F.titleKey("Fullmetal Alchemist: Brotherhood"))
        assertEquals(F.titleKey("Fullmetal Alchemist: Brotherhood"), F.titleKey("DE - Fullmetal Alchemist Brotherhood (2009) [4K]"))
        assertEquals(F.titleKey("Interstellar"), F.titleKey("EN | Interstellar"))
        assertEquals("", F.titleKey("(2009)"))
    }

    @Test fun distinctTitles_dropsSecondLanguageVersionAndShownTitles() {
        val a = scored(cand("1", "Sailor Moon", tv = true))
        val a2 = scored(cand("2", "DE - Sailor Moon", tv = true))
        val movie = scored(cand("3", "Sailor Moon", tv = false))
        val b = scored(cand("4", "Elfen Lied", tv = true))
        assertEquals(listOf(a, movie, b), F.distinctTitles(listOf(a, a2, movie, b)))
        val shown = F.shownTitleKeys(listOf(b.candidate))
        assertEquals(listOf(a, movie), F.distinctTitles(listOf(a, a2, movie, b), shown))
    }

    @Test fun distinctTitles_neverDropsEmptyKeys() {
        val x = scored(cand("1", "(2020)"))
        val y = scored(cand("2", "[4K]"))
        assertEquals(listOf(x, y), F.distinctTitles(listOf(x, y)))
    }

    @Test fun startOver_onlyForANewChoiceThatFoundNothingAfterShowingTitles() {
        assertTrue(F.startOver(found = 0, shownCount = 5, moreLikeThis = false))
        assertFalse(F.startOver(found = 0, shownCount = 0, moreLikeThis = false))
        assertFalse(F.startOver(found = 3, shownCount = 5, moreLikeThis = false))
        // "More like this" never starts over: this is what ends the old two-title loop
        assertFalse(F.startOver(found = 0, shownCount = 5, moreLikeThis = true))
    }

    /** The old loop: "More like this" on A gave B, on B gave A again. With the shown titles left out, B gives nothing. */
    @Test fun moreLikeThis_doesNotReturnToATitleAlreadyShown() {
        val a = cand("A", "Title A")
        val b = cand("B", "Title B")
        val shownIds = setOf("A", "B")
        val similarOfB = listOf(a)
        val ex = DiscoverLogic.Exclusions(itemIds = shownIds + "B")
        val ranked = F.distinctTitles(
            DiscoverLogic.rank(similarOfB, DiscoverLogic.Request(Mood.SURPRISE, TimeSlot.ANY, ContentType.BOTH), DiscoverLogic.Taste(), ex),
            F.shownTitleKeys(listOf(a, b))
        )
        assertTrue(ranked.isEmpty())
    }

    @Test fun replacementFromFreshRanking_skipsEveryShownTitle() {
        val all = (1..8).map { scored(cand("$it", "Title $it", genre = 10 + it), score = 10.0 - it) }
        val onScreen = all.take(5)
        val shownBefore = setOf("6")   // shown earlier in this visit, then replaced
        val fresh = F.distinctTitles(all, F.shownTitleKeys(listOf(all[5].candidate)))
        val next = DiscoverScreenLogic.replacement(fresh, onScreen, 0, shownBefore + "1")
        assertEquals("7", next?.candidate?.itemId)
    }

    // ---- Welcome posters ----

    @Test fun welcomePicks_wellKnownVariedAndStable() {
        val pool = listOf(
            cand("a", "A", genre = 1, rating = 8.5, votes = 900),
            cand("b", "B", genre = 1, rating = 8.9, votes = 800),
            cand("c", "C", genre = 2, rating = 7.0, votes = 700),
            cand("d", "D", genre = 3, rating = null, votes = 0),
            cand("e", "DE - B", genre = 4, rating = 6.0, votes = 600)
        )
        val picks = F.welcomePicks(pool, n = 3)
        assertEquals(listOf("b", "c", "a"), picks)
        assertEquals(picks, F.welcomePicks(pool.reversed(), n = 3))
        assertFalse("d" in F.welcomePicks(pool, n = 7))
        // "DE - B" is the same title as "B": only one of them
        assertFalse("e" in F.welcomePicks(pool, n = 7))
    }

    @Test fun pickForSlot_bestPickInTheMiddleThenAlternating() {
        assertEquals(listOf(5, 3, 1, 0, 2, 4, 6), (0 until 7).map { F.pickForSlot(it, 7) })
        assertEquals(0, F.pickForSlot(0, 1))
    }

    @Test fun posterAlpha_fullInTheMiddleFadingOut() {
        assertEquals(1f, F.posterAlpha(3, 7), 0.001f)
        assertTrue(F.posterAlpha(0, 7) < F.posterAlpha(1, 7))
        assertEquals(F.posterAlpha(0, 7), F.posterAlpha(6, 7), 0.001f)
        assertTrue(F.posterAlpha(0, 7) >= 0.28f)
        assertEquals(1f, F.posterAlpha(0, 1), 0.001f)
    }

    @Test fun resultShade_runsTopToBottomAndEndsAlmostSolid() {
        val ys = F.RESULT_SHADE.map { it.first }
        assertEquals(ys.sorted(), ys)
        assertEquals(0f, ys.first(), 0f)
        assertEquals(1f, ys.last(), 0f)
        assertTrue(F.RESULT_SHADE.last().second >= 0.95f)
    }

    // ---- Texts ----

    @Test fun everyNewTextHasARowWithAllLanguages() {
        val rows = DictT377.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
        val keys = rows.map { it[0] }
        for (t in F.newTexts()) assertTrue("missing row: $t", t in keys)
        assertEquals(F.newTexts().size, rows.size)
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
