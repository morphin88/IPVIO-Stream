package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-607 (S21-05): the answers of the sports service, as small invented samples in their shape. */
class SportAnswerParseTest {
    private fun league(kind: Int) = SportData.League("Invented League", "invented/$kind", "Cat", "soccer", kind)

    private fun games(kind: Int, json: String) = SportData.parse(json, league(kind))

    private val status = """"status":{"period":2,"displayClock":"67'","type":{"state":"in","shortDetail":"2nd","name":"STATUS_LIVE"}}"""

    @Test fun teamGames() {
        fun side(where: String, name: String, score: String) =
            """{"homeAway":"$where","score":"$score","team":{"id":"$where","displayName":"$name FC","shortDisplayName":"$name","abbreviation":"AB"}}"""
        val g = games(SportData.KIND_TEAM, """{"events":[{"id":"1","date":"2026-04-19T13:30Z",$status,"competitions":[{"venue":{"fullName":"Ground"},
            "competitors":[${side("home", "North", "2")},${side("away", "South", "1")}]}]},{"id":"2","competitions":[]},"junk"]}""").single()
        assertEquals(listOf("North", "2", "South", "1"), listOf(g.home.short, g.home.score, g.away.short, g.away.score))
        assertEquals(listOf(1, "2nd", 2, "Ground"), listOf(g.state, g.detail, g.period, g.venue))
        assertEquals(1776605400L, g.start)
    }

    @Test fun tennisMatches() {
        fun player(order: Int, name: String) = """{"order":$order,"athlete":{"displayName":"$name"},"linescores":[{"value":6,"winner":${order == 1}}]}"""
        val g = games(SportData.KIND_TENNIS, """{"events":[{"name":"Open","groupings":[{"grouping":{"displayName":"Singles"},
            "competitions":[{"id":"7",$status,"competitors":[${player(2, "Bee")},${player(1, "Ay")}]}]}]}]}""").single()
        assertEquals(listOf("Ay", "1", "Bee", "0"), listOf(g.home.name, g.home.score, g.away.name, g.away.score))
        assertEquals(listOf("6"), g.homeLines)
        assertEquals("Open · Singles", g.group)
    }

    @Test fun raceSessions() {
        val g = games(SportData.KIND_RACE, """{"events":[{"id":"9","name":"Grand Prix","circuit":{"fullName":"Ring"},"competitions":[{"type":{"abbreviation":"Race"},$status,
            "competitors":[{"order":2,"athlete":{"displayName":"Second"}},{"order":1,"athlete":{"fullName":"First"}},{"order":3}]}]}]}""").single()
        assertEquals(listOf("First", "Second"), g.field.map { it.name })
        assertEquals(listOf("9Race", "Grand Prix", "Ring"), listOf(g.id, g.title, g.venue))
        assertTrue(g.solo)
    }

    @Test fun fights() {
        val g = games(SportData.KIND_FIGHT, """{"events":[{"name":"Night","date":"2026-04-19T13:30Z","competitions":[{"id":"3",
            "status":{"period":2,"displayClock":"1:10","type":{"state":"post"}},"competitors":[{"order":1,"athlete":{"displayName":"Ay"}},{"order":2,"athlete":{"displayName":"Bee"}}]}]}]}""").single()
        assertEquals(listOf("Ay", "Bee", "R2 1:10", "Night"), listOf(g.home.name, g.away.name, g.detail, g.group))
    }

    @Test fun golfLeaderboard() {
        val g = games(SportData.KIND_GOLF, """{"events":[{"id":"4","name":"Classic","date":"2026-04-19T13:30Z","endDate":"2026-04-22T13:30Z","competitions":[{$status,
            "competitors":[{"order":1,"score":"-5","athlete":{"displayName":"Ay"},"linescores":[{"period":1,"displayValue":"-3"},{"period":2,"displayValue":"-2"}]}]}]}]}""").single()
        assertEquals(listOf("1", "Ay", "-5", "R2 -2"), g.field.single().let { listOf(it.pos, it.name, it.value, it.extra) })
        assertEquals(3 * 86_400L, g.end - g.start)
    }

    @Test fun cricketSeries() {
        val g = games(SportData.KIND_CRICKET, """{"sports":[{"leagues":[{"name":"Tour","events":[{"id":"5","status":"post","fullStatus":{"summary":"North won"},
            "competitors":[{"homeAway":"away","displayName":"South","score":"90"},{"homeAway":"home","displayName":"North","score":"261/4","winner":true}]}]}]}]}""").single()
        assertEquals(listOf("North", "261/4", "South", "North won", "Tour"), listOf(g.home.name, g.home.score, g.away.name, g.detail, g.group))
    }

    @Test fun anAnswerWithoutEventsIsAnEmptyList() {
        for (kind in SportData.KIND_TEAM..SportData.KIND_CRICKET) assertTrue("kind $kind", games(kind, "{}").isEmpty())
    }

    @Test fun tableSortedByRank() {
        fun entry(name: String, rank: Int, points: Int) =
            """{"team":{"displayName":"$name"},"stats":[{"name":"rank","displayValue":"$rank"},{"name":"points","displayValue":"$points"}]}"""
        val g = SportStandings.parse(
            """{"children":[{"name":"Group A","standings":{"entries":[${entry("Second", 2, 40)},${entry("First", 1, 44)}]}}]}""",
            SportData.League("L", "soccer/x", "Cat")
        ).single()
        assertEquals("Group A", g.name)
        assertEquals(listOf("Pkt"), g.cols)
        assertEquals(listOf("First" to listOf("44"), "Second" to listOf("40")), g.rows.map { it.team.name to it.cells })
    }

    private val game = SportData.parse(
        """{"events":[{"id":"1","competitions":[{"competitors":[
            {"homeAway":"home","team":{"id":"10","displayName":"North"}},{"homeAway":"away","team":{"id":"20","displayName":"South"}}]}]}]}""",
        SportData.League("L", "soccer/x", "Cat")
    ).single()

    @Test fun matchDetail() {
        fun player(name: String, place: Int) = """{"athlete":{"displayName":"$name"},"starter":true,"formationPlace":"$place","position":{"abbreviation":"M"}}"""
        val d = SportMatch.parse(
            """{"boxscore":{"teams":[{"homeAway":"away","statistics":[{"label":"Shots","displayValue":"3"}]},
                {"team":{"id":"10"},"statistics":[{"label":"Shots","displayValue":"8"}]}]},
              "rosters":[{"homeAway":"home","formation":"4-4-2","roster":[${player("Second", 2)},${player("First", 1)},{"athlete":{}}]}],
              "keyEvents":[{"type":{"text":"Goal"},"participants":[{"athlete":{"displayName":"Ay"}}],"team":{"displayName":"North"},"clock":{"displayValue":"12'"},"scoringPlay":true}],
              "commentary":[{"text":"Start"},{"text":"Later"}],
              "gameInfo":{"venue":{"fullName":"Ground"},"attendance":0},
              "seasonseries":[{"title":"Series","events":[{"status":"post","competitors":[
                {"homeAway":"home","score":"2","team":{"displayName":"North"}},{"homeAway":"away","score":{"displayValue":"0"},"team":{"displayName":"South"}}]}]}]}""",
            game
        )
        assertEquals(listOf("Shots", "8", "3"), d.stats.single().let { listOf(it.label, it.home, it.away) })
        assertEquals("4-4-2", d.home!!.formation)
        assertEquals(listOf("First", "Second"), d.home!!.players.map { it.name })
        assertEquals(listOf("12'", "Goal Ay (North)"), d.events.single().let { listOf(it.time, it.text) })
        assertEquals(listOf("Later", "Start"), d.comments.map { it.text })
        assertEquals(listOf("Ground", ""), listOf(d.venue, d.attendance))
        assertEquals("2 – 0", d.h2h.single().score)
        assertTrue(d.soccer)
    }

    @Test fun matchDetailWithoutPartsStaysEmpty() {
        val d = SportMatch.parse("{}", game)
        assertTrue(d.stats.isEmpty() && d.events.isEmpty() && d.comments.isEmpty() && d.h2h.isEmpty() && d.form.isEmpty())
        assertTrue(d.home == null && d.away == null)
    }
}
