package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-473: the same game on several channels stands once; different games, women, youth, repeats and summaries stay apart. Invented names. */
class SportShowGroupLogicTest {
    private val t0 = 1_000_000L
    private val h = 3600L
    private fun s(title: String, start: Long = t0, desc: String = "", sport: Int? = null) = SportShowGroupLogic.Show(title, desc, start, start + 2 * h, sport)
    private fun sizes(vararg shows: SportShowGroupLogic.Show) = SportShowGroupLogic.group(shows.toList()).map { it.members.size }
    private fun game(key: String, home: String, away: String, start: Long = t0) =
        SportShowGroupLogic.Game(key, start, SportMatchLogic.keys(home, home), SportMatchLogic.keys(away, away))

    private fun teams(title: String) = SportShowGroupLogic.pair(title)?.let { it.home + "|" + it.away }

    @Test fun readsTheTeamsOfTheUsualSpellings() {
        assertEquals("FC Halvern|SV Grauwacht", teams("Fußball live: FC Halvern gegen SV Grauwacht"))
        assertEquals("Halvern|Grauwacht", teams("Halvern - Grauwacht"))
        assertEquals("Halvern|Grauwacht", teams("Halvern – Grauwacht"))
        assertEquals("Halvern|Grauwacht", teams("Halvern vs. Grauwacht, Serie A"))
        assertEquals("Halvern|Grauwacht", teams("Serie A: Halvern v Grauwacht"))
        assertEquals("Halvern|Grauwacht", teams("Nordliga - Halvern - Grauwacht (HD)"))
        assertEquals("Halvern|Grauwacht", teams("LIVE Halvern gegen Grauwacht - Das Topspiel"))
        assertEquals("Halvern|Grauwacht", teams("Fußball, 3. Spieltag: Halvern - Grauwacht"))
        assertEquals("Halvern|Grauwacht", teams("Halvern - Grauwacht, 2. Halbfinale HD"))
    }

    @Test fun titlesWithoutTwoTeamsGiveNone() {
        assertNull(teams("Sport Aktuell"))
        assertNull(teams("Bundesliga - Highlights"))
        assertNull(teams("Handball: Die Konferenz"))
        assertNull(teams("Tour - Etappe 3 - Zielsprint"))
        assertNull(teams("Fußball live"))
    }

    @Test fun readsTeamsInOtherScripts() {
        assertEquals("Зенит|Рубин", teams("Футбол: Зенит - Рубин"))
        assertNotNull(SportShowGroupLogic.pair("الهلال ضد النصر"))
        assertNotNull(SportShowGroupLogic.pair("北辰队 对阵 南港队"))
    }

    @Test fun sevenChannelsOneEntry() {
        val g = SportShowGroupLogic.group(listOf(
            s("Fußball live: Inter Mailand gegen Lazio Rom"), s("Inter Mailand - Lazio Rom"), s("Inter vs. Lazio, Serie A"),
            s("Serie A: Inter Milan - Lazio", t0 - 15 * 60), s("Inter - Lazio Roma HD"), s("Fußball: Inter Mailand - SS Lazio", t0 - h), s("LIVE: Inter Milano v Lazio", t0 + 10 * 60)
        ))
        assertEquals(1, g.size)
        assertEquals(7, g[0].members.size)
        assertEquals(t0, g[0].start)
    }

    @Test fun otherScriptsAreGroupedToo() {
        assertEquals(listOf(2), sizes(s("Зенит - Рубин"), s("Футбол: Зенит против Рубин", t0 - 10 * 60)))
        assertEquals(listOf(1, 1), sizes(s("Зенит - Рубин"), s("Зенит - Урал")))
    }

    @Test fun swappedSidesAtTheSameTimeAreTheSameGame() =
        assertEquals(listOf(2), sizes(s("Halvern - Grauwacht"), s("Grauwacht - Halvern")))

    @Test fun differentGamesStayApart() {
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Ostermoor")))
        assertEquals(listOf(1, 1), sizes(s("Inter Milan - Grauwacht"), s("AC Milan - Grauwacht")))
        assertEquals(listOf(1, 1), sizes(s("Inter Mailand - Grauwacht"), s("Inter Miami - Grauwacht")))
        assertEquals(listOf(1, 1), sizes(s("Lindwarder United - Grauwacht"), s("Halvern United - Grauwacht")))
    }

    @Test fun returnLegIsAnotherEntry() =
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Grauwacht - Halvern", t0 + 7 * 24 * h)))

    @Test fun startTooFarApartIsAnotherEntry() =
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Grauwacht", t0 + 3 * h)))

    @Test fun womenYouthAndSecondTeamStayApart() {
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Frauen: Halvern - Grauwacht")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern (W) - Grauwacht (W)")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("U19: Halvern - Grauwacht")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern II - Grauwacht II")))
    }

    @Test fun repeatsSummariesAndTalkStayApart() {
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Grauwacht (Wdh.)")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Grauwacht", desc = "Wiederholung vom Vortag.")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Grauwacht: Zusammenfassung")))
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht"), s("Halvern - Grauwacht Pressekonferenz")))
        assertEquals(listOf(2), sizes(s("Halvern - Grauwacht Highlights"), s("Highlights: Halvern - Grauwacht")))
    }

    @Test fun twoSportsOfOneClubStayApart() =
        assertEquals(listOf(1, 1), sizes(s("Halvern - Grauwacht", sport = 0), s("Halvern - Grauwacht", sport = 3)))

    @Test fun showsWithoutTeamsJoinOnlyWithTheSameSpecificTitleAndTime() {
        assertEquals(listOf(2), sizes(s("Grand Prix von Halvern"), s("Grand Prix von Halvern HD")))
        assertEquals(listOf(1, 1), sizes(s("Tennis live"), s("Tennis live")))
        assertEquals(listOf(1, 1), sizes(s("Grand Prix von Halvern"), s("Grand Prix von Halvern", t0 + h)))
    }

    @Test fun theServiceGameJoinsOtherSpellings() {
        val games = listOf(game("g1", "FC Cologne", "Bayern Munich"))
        val g = SportShowGroupLogic.group(listOf(s("Topspiel", desc = "1. FC Köln empfängt Bayern München."), s("Köln - Bayern", t0 - 20 * 60), s("Fußball: 1. FC Köln gegen FC Bayern")), games)
        assertEquals(1, g.size)
        assertEquals("g1", g[0].game)
        assertEquals(t0, g[0].start)
    }

    @Test fun aLateShowIsNotTheGameOfTheService() {
        val g = SportShowGroupLogic.group(listOf(s("Halvern - Grauwacht"), s("Halvern - Grauwacht", t0 + 3 * h)), listOf(game("g1", "Halvern", "Grauwacht")))
        assertEquals(listOf("g1", null), g.map { it.game })
    }

    @Test fun twoServiceGamesNeverJoin() {
        val games = listOf(game("g1", "Halvern", "Grauwacht"), game("g2", "Ostermoor", "Kniephafen"))
        assertEquals(2, SportShowGroupLogic.group(listOf(s("Halvern - Grauwacht"), s("Ostermoor - Kniephafen")), games).size)
    }

    @Test fun everyShowIsInExactlyOneEntry() {
        val shows = (0 until 300).map { s("Team${it % 20}xx - Team${it % 7}yy", t0 + (it % 5) * h) }
        val g = SportShowGroupLogic.group(shows)
        assertEquals((0 until 300).toList(), g.flatMap { it.members }.sorted())
    }

    @Test fun favoriteFirstThenWatchedThenQuality() {
        val r = SportShowGroupLogic.channelOrder(listOf("sd", "uhd", "seen", "fav"), { it == "fav" }, { if (it == "seen") 0 else -1 }, { if (it == "uhd") 4 else 1 })
        assertEquals(listOf("fav", "seen", "uhd", "sd"), r)
    }

    @Test fun searchFindsTeamLeagueAndChannelInAnySpelling() {
        val hay = SportShowGroupLogic.haystack(listOf("Inter Milan - Lazio", "Serie A", "Arena Sport 1"))
        for (q in listOf("lazio", "Mailand", "milan", "serie a", "arena 1", "inter laz", "", "  ")) assertTrue(q, SportShowGroupLogic.matches(q, hay))
        for (q in listOf("juve", "inter 2", "arena 9")) assertTrue(q, !SportShowGroupLogic.matches(q, hay))
        assertTrue(SportShowGroupLogic.matches("зенит", SportShowGroupLogic.haystack(listOf("Зенит - Рубин"))))
    }

    /** Many channels: the whole grouping must stay a matter of a background moment (generous limit, it runs on a build server). */
    @Test fun fiveThousandShowsAreGroupedQuickly() {
        val shows = (0 until 5000).map { s("Fußball live: Verein${it % 90} Ufer gegen Klub${it % 90} Strand", t0 + (it % 40) * 30 * 60L) }
        val began = System.currentTimeMillis()
        val g = SportShowGroupLogic.group(shows, (0 until 90).map { game("g$it", "Verein$it Ufer", "Klub$it Strand") })
        val ms = System.currentTimeMillis() - began
        println("grouping 5000 shows: $ms ms, ${g.size} entries")
        assertEquals(5000, g.sumOf { it.members.size })
        assertTrue("took $ms ms", ms < 20_000)
    }
}
