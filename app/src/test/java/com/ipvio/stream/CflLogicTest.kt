package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CflLogicTest {
    private val teams = """[{"abbreviation":"MTL","name":"Alouettes","primary_color":"#123456"},{"abbreviation":"BC","name":"Lions"}]"""

    private fun game(id: Int, status: String) = """{"id":$id,"date":"2026-07-0${id}T23:30:00Z","status":"$status",
        "homeSquad":{"id":1,"shortName":"MTL","name":"Montreal","score":24},
        "awaySquad":{"id":2,"shortName":"BC","name":"BC","score":17}}"""

    private fun season(vararg games: String) =
        CflLogic.season("""[{"type":"REG","tournaments":[${games.joinToString(",")}]}]""", teams)

    @Test
    fun finishedGameScoresAndCountsInTheRecord() {
        val s = season(game(1, "complete"), game(2, "scheduled"))!!
        assertEquals(2026, s.year)
        assertEquals(2, s.games[0].state)
        assertEquals("24", s.games[0].home.score)
        assertEquals("1-0", s.games[1].home.record)
        assertNull(s.games[1].home.score)
        assertEquals("123456", s.games[0].home.color)
    }

    @Test
    fun unusableFeedsGiveNull() {
        assertNull(CflLogic.season("{}", "[]"))
        assertNull(season())
    }

    @Test
    fun standingsSkipTheAllLeagueTable() {
        val s = season(game(1, "complete"))!!
        val t = """{"standings":[{"abbreviation":"BC","place":1,"points_for":10,"points_against":4}]}"""
        val groups = CflLogic.standings("""{"data":{"divisions":{"west":$t,"unified":$t}}}""", s)
        assertEquals(listOf("West Division"), groups.map { it.name })
        assertEquals("+6", groups[0].rows[0].stats["pointDifferential"])
    }

    @Test
    fun epochReadsZonesAndPlainUtc() {
        assertEquals(0L, SportExtraLogic.epoch("1970-01-01T00:00:00"))
        assertEquals(0L, SportExtraLogic.epoch("1970-01-01T01:00:00+01:00"))
        assertEquals(listOf("1969-12-31", "1970-01-01"), SportExtraLogic.utcDates(-3600, 82_800))
    }
}
