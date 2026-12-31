package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EspnLogicTest {
    private val host = "https://site.web.api.espn.com/apis/"

    @Test fun `every address uses the host that answers`() {
        assertEquals(host + "site/v2/sports/football/nfl/scoreboard?dates=20261227", EspnLogic.scoreboard("football/nfl", "20261227"))
        assertEquals(host + "site/v2/sports/racing/f1/scoreboard", EspnLogic.scoreboard("racing/f1"))
        assertEquals(host + "v2/scoreboard/header?sport=cricket", EspnLogic.CRICKET)
        assertEquals(host + "v2/sports/soccer/eng.1/standings", EspnLogic.standings("soccer/eng.1"))
        assertEquals(host + "site/v2/sports/soccer/eng.1/statistics", EspnLogic.site("soccer/eng.1", "statistics"))
        assertEquals(host + "common/v3/sports/football/nfl/athletes/7", EspnLogic.athlete("football/nfl", "7"))
    }

    @Test fun `no source file asks the refused host`() {
        val dir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val hits = dir.walkTopDown().filter { it.extension == "kt" && it.readText().contains("https://site.api.espn.com") }.map { it.name }.toList()
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun `top players are asked for soccer only`() {
        assertTrue(EspnLogic.hasLeaders("soccer/eng.1"))
        for (p in listOf("football/nfl", "football/college-football", "hockey/nhl", "basketball/nba", "baseball/mlb")) assertFalse(p, EspnLogic.hasLeaders(p))
    }
}
