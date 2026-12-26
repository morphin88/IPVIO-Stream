package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class SportAlertPlanLogicTest {
    private val all = listOf("a", "b", "c")
    private val t0 = 1_800_000_000_000L
    private val sec = t0 / 1000
    private fun minutes(m: Long) = m * 60_000L
    private fun game(state: Int, startInSec: Long) = SportAlertPlanLogic.Watched(state, sec + startInSec)

    private fun planner(vararg watched: Pair<String, SportAlertPlanLogic.Watched>): SportAlertPlanLogic.Planner<String> {
        val p = SportAlertPlanLogic.Planner<String>()
        assertEquals(all, p.next(all, "s", t0))
        all.forEach { l -> p.note(l, watched.filter { it.first == l }.map { it.second }, ok = true) }
        return p
    }

    @Test fun betweenFullRoundsOnlyLeaguesWithAGameNearOrRunningAreAsked() {
        val p = planner("a" to game(1, -3600), "b" to game(0, 3600), "c" to game(2, -7200))
        assertEquals(listOf("a"), p.next(all, "s", t0 + minutes(1)))
    }

    @Test fun aLeagueWithALaterGameIsAskedEveryFiveMinutesAMovedGameShowsThen() {
        val p = planner("b" to game(0, 5 * 3600), "c" to game(2, -3600))
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(4)))
        assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(5)))
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(9)))
        assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(10)))
        // moved to now: from here on it is asked in every round
        p.note("b", listOf(game(0, 11 * 60)), ok = true)
        assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(11)))
    }

    @Test fun aLeagueIsAskedInEveryRoundFromFifteenMinutesBeforeTheStart() {
        val p = planner("b" to game(0, 1200))
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(4)))
        assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(5)))
        assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(25)))
    }

    @Test fun aGameThatNeverStartsIsLeftAfterSixHours() {
        val g = game(0, 0)
        assertEquals(true, SportAlertPlanLogic.isDue(g, sec + SportAlertPlanLogic.AFTER_SEC))
        assertEquals(false, SportAlertPlanLogic.isDue(g, sec + SportAlertPlanLogic.AFTER_SEC + 1))
    }

    @Test fun fullRoundAfterHalfAnHourAndAfterAChange() {
        val p = planner()
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(29)))
        assertEquals(all, p.next(all, "s", t0 + minutes(30)))
        assertEquals(all, p.next(all, "new favorite", t0 + minutes(31)))
        assertEquals(emptyList<String>(), p.next(all, "new favorite", t0 + minutes(32)))
        p.reset()
        assertEquals(all, p.next(all, "new favorite", t0 + minutes(33)))
    }

    @Test fun aLeagueThatDidNotAnswerIsAskedAgainAndKeepsItsGames() {
        val p = planner("b" to game(1, -600))
        p.note("a", emptyList(), ok = false)
        p.note("b", emptyList(), ok = false)
        assertEquals(listOf("a", "b"), p.next(all, "s", t0 + minutes(1)))
        p.note("a", emptyList(), ok = true)
        p.note("b", emptyList(), ok = true)
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(2)))
    }

    @Test fun aLeagueThatNeverAnswersIsAskedLessOftenAfterThreeTries() {
        val p = planner()
        p.note("a", emptyList(), ok = false)
        assertEquals(listOf("a"), p.next(all, "s", t0 + minutes(1)))
        p.note("a", emptyList(), ok = false)
        assertEquals(listOf("a"), p.next(all, "s", t0 + minutes(2)))
        p.note("a", emptyList(), ok = false)
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(3)))
        assertEquals(listOf("a"), p.next(all, "s", t0 + minutes(7)))
        p.note("a", emptyList(), ok = true)
        assertEquals(emptyList<String>(), p.next(all, "s", t0 + minutes(12)))
    }

    @Test fun aLeagueWithARunningGameIsAskedEveryRoundEvenWhenItFails() {
        val p = planner("b" to game(1, -600))
        for (m in 1L..6L) {
            assertEquals(listOf("b"), p.next(all, "s", t0 + minutes(m)))
            p.note("b", emptyList(), ok = false)
        }
    }
}
