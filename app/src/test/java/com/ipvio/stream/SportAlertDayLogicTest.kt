package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-593: a game that runs past midnight is still asked for, and a picked game that ended meanwhile is found once. */
class SportAlertDayLogicTest {
    private val now = 1_800_000_000L
    private val d23 = "20261223"
    private val d24 = "20261224"
    private val d25 = "20261225"
    private fun g(key: String, state: Int, start: Long = now - 3600) = SportAlertDayLogic.Seen(key, state, start)
    private val none = emptyList<String>()

    @Test fun aRunningGameIsAskedAfterMidnightUntilItIsOver() {
        val m = SportAlertDayLogic.Memory<String>()
        m.note("nba", d24, d24, d23, listOf(g("nba|1", 1)), none, true, now)
        assertFalse(m.asksYesterday("nba", d24, d23, none, listOf("nba|1"), true))
        // midnight
        assertTrue(m.asksYesterday("nba", d25, d24, none, none, true))
        assertFalse(m.asksYesterday("nhl", d25, d24, none, none, true))
        m.note("nba", d25, d25, d24, emptyList(), none, true, now)
        m.note("nba", d24, d25, d24, listOf(g("nba|1", 1)), none, true, now)
        assertTrue(m.asksYesterday("nba", d25, d24, none, none, true))
        // no answer: goes on asking
        m.note("nba", d24, d25, d24, emptyList(), none, false, now)
        assertTrue(m.asksYesterday("nba", d25, d24, none, none, false))
        m.note("nba", d24, d25, d24, listOf(g("nba|1", 2)), none, true, now)
        assertFalse(m.asksYesterday("nba", d25, d24, none, none, true))
    }

    @Test fun aGameAboutToStartAtMidnightIsKeptAnEndedOrFarOneIsNot() {
        val m = SportAlertDayLogic.Memory<String>()
        m.note("a", d24, d24, d23, listOf(g("a|1", 0, now + 60)), none, true, now)
        m.note("b", d24, d24, d23, listOf(g("b|1", 2)), none, true, now)
        m.note("c", d24, d24, d23, listOf(g("c|1", 0, now + 7200)), none, true, now)
        assertEquals(listOf(true, false, false), listOf("a", "b", "c").map { m.asksYesterday(it, d25, d24, none, none, true) })
    }

    @Test fun aPickedGameThatIsNotOnTodaysListIsLookedForOnceADay() {
        val m = SportAlertDayLogic.Memory<String>()
        val picked = listOf("nba|7")
        assertFalse(m.asksYesterday("nba", d25, d24, picked, listOf("nba|7"), true))
        assertFalse(m.asksYesterday("nba", d25, d24, picked, none, false))   // no answer for today: not two failing requests per round
        assertTrue(m.asksYesterday("nba", d25, d24, picked, none, true))
        m.note("nba", d24, d25, d24, emptyList(), picked, false, now)
        assertTrue(m.asksYesterday("nba", d25, d24, picked, none, true))
        m.note("nba", d24, d25, d24, emptyList(), picked, true, now)         // a game of tomorrow
        assertFalse(m.asksYesterday("nba", d25, d24, picked, none, true))
        assertTrue(m.asksYesterday("nba", d25, d24, picked + "nba|8", none, true))
        assertTrue(m.asksYesterday("nba", "20261226", d25, picked, none, true))
    }

    @Test fun aDayOlderThanYesterdayIsForgotten() {
        val m = SportAlertDayLogic.Memory<String>()
        m.note("nba", d23, d23, "20261222", listOf(g("nba|1", 1)), none, true, now)
        m.note("nba", d25, d25, d24, emptyList(), none, true, now)
        assertFalse(m.asksYesterday("nba", d25, d24, none, none, true))
        m.note("nba", d25, d25, d24, listOf(g("nba|1", 1)), none, true, now)
        m.reset()
        assertFalse(m.asksYesterday("nba", "20261226", d25, none, none, true))
    }
}
