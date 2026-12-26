package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportsDbLogicTest {
    private fun parse(event: String, sport: String = "soccer", kind: Int = SportSourceLogic.TEAM) =
        SportsDbLogic.parse("""{"events":[$event]}""", sport, kind, 1_900_000_000L)

    private val match = """{"idEvent":"1","strHomeTeam":"Hapoel Tel Aviv BC","strAwayTeam":"Virtus","strTimestamp":"2026-10-18T13:00:00",
        "strStatus":"FT","intHomeScore":"2","intAwayScore":"1","idHomeTeam":"7"}"""

    @Test
    fun finishedGameHasScoresAndShortName() {
        val g = parse(match).single()
        assertEquals(2, g.state)
        assertEquals("Hapoel Tel Aviv", g.home.short)
        assertEquals("2", g.home.score)
        assertEquals("7", g.home.id)
        assertEquals("2026-10-18", SportExtraLogic.utcDate(g.start))
    }

    @Test
    fun upcomingGameHidesScoresAndPostponedIsMarked() {
        assertNull(parse(match.replace("\"FT\"", "\"NS\"")).single().home.score)
        val p = parse(match.replace("\"FT\"", "\"PST\"")).single()
        assertEquals("STATUS_POSTPONED", p.status)
    }

    @Test
    fun brokenAnswersGiveNothing() {
        assertTrue(SportsDbLogic.parse("<html>", "soccer", 0, 0).isEmpty())
        assertTrue(SportsDbLogic.parse("""{"events":null}""", "soccer", 0, 0).isEmpty())
        assertTrue(parse("""{"idEvent":"1"}""").isEmpty())
    }

    @Test
    fun boxingSplitsNamedBoutsAndKeepsShows() {
        fun fight(title: String, sport: String) =
            parse("""{"idEvent":"1","strEvent":"$title","strTimestamp":"2026-10-18T20:00:00"}""", sport, SportSourceLogic.FIGHT).single()
        assertEquals("Usyk", fight("Title night: Usyk vs Fury", "boxing").home.name)
        assertEquals("Davis", fight("BKFC 70 Hollywood FL Palomino vs Davis", "boxing").away.name)
        assertTrue(fight("WWE Raw", "wrestling").solo)
    }

    @Test
    fun motoGpKeepsRaceSessionsOnly() {
        assertEquals("Japan" to "Rennen", SportsDbLogic.racingSession("Japan Grand Prix"))
        assertEquals("Japan" to "Qualifying", SportsDbLogic.racingSession("Japan Qualifying 2"))
        assertNull(SportsDbLogic.racingSession("Japan Practice 1"))
    }

    @Test
    fun fullDayAsksTheRound() {
        val e = """{"intRound":"5","strSeason":"2026-2027"}"""
        assertEquals(1, SportsDbLogic.roundUrls("4546", """{"events":[$e,$e,$e]}""").size)
        assertTrue(SportsDbLogic.roundUrls("4546", """{"events":[$e]}""").isEmpty())
    }

    @Test
    fun oneGameIsEnoughForTheLeaguePageRound() {
        val body = """{"events":[{"intRound":"20","strSeason":"2026-2027"}]}"""
        assertTrue(SportsDbLogic.roundUrls("4546", body, 1).single().endsWith("eventsround.php?id=4546&r=20&s=2026-2027"))
    }

    @Test
    fun noPicturesAreTakenButAnAbbreviation() {
        val g = parse(match.replace("\"idHomeTeam\"", "\"strHomeTeamBadge\":\"https://x/a.png\",\"idHomeTeam\"")).single()
        assertNull(g.home.logo)
        assertEquals("HTA", g.home.abbr)
        assertEquals("VIR", g.away.abbr)
        assertTrue(SportSourceLogic.LEAGUES.none { "thesportsdb" in it.logo })
    }

    @Test
    fun bucketLimitsAndBlocks() {
        val b = SportsDbLogic.Bucket()
        repeat(SportsDbLogic.Bucket.BURST) { assertEquals(0L, b.take(1000)) }
        assertTrue(b.take(1000) > 0)
        assertEquals(0L, b.take(1000 + SportsDbLogic.Bucket.REFILL_MS))
        b.block(10_000, 30)
        assertEquals(-1L, b.take(20_000))
        assertFalse(b.take(100_000) < 0)
    }

    @Test
    fun tableIsSortedByRank() {
        val g = SportsDbLogic.table(
            """{"table":[{"strTeam":"B","intRank":"2"},{"strTeam":"A","intRank":"1","intGoalDifference":"3"}]}""", "League"
        ).single()
        assertEquals("League", g.name)
        assertEquals("A", g.rows[0].team.name)
        assertEquals("+3", g.rows[0].stats["pointDifferential"])
    }

    @Test
    fun leagueListHasUniquePathsAndNames() {
        val l = SportSourceLogic.LEAGUES
        assertEquals(57, l.size)
        assertEquals(l.size, l.map { it.path }.toSet().size)
        assertEquals(l.size, l.map { it.name }.toSet().size)
    }

    @Test
    fun alertsAskExtraLeaguesOnlyForFavoritesAndPickedGames() {
        // (name, comes from ESPN); all switched on
        val all = listOf("espn" to true, "extraFav" to false, "extra" to false, "picked" to false)
        val got = SportAlertLeagueLogic.leagues(all, true, { it.second }, { it.first == "extraFav" }, listOf(all[3]))
        assertEquals(listOf("espn", "extraFav", "picked"), got.map { it.first })
    }
}
