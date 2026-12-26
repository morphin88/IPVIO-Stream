package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportAlertLeagueLogicTest {
    private val all = listOf("home", "on", "off", "cup")
    private val on: (String) -> Boolean = { it == "on" }
    private val home: (String) -> Boolean = { it == "home" }

    @Test fun nothingIsAskedWhileLiveResultsAreOff() {
        assertFalse(SportAlertLeagueLogic.asks(resultsOn = false, wanted = true, hasFavs = true, hasPicked = true))
        assertTrue(SportAlertLeagueLogic.asks(resultsOn = true, wanted = true, hasFavs = true, hasPicked = false))
        assertTrue(SportAlertLeagueLogic.asks(resultsOn = true, wanted = true, hasFavs = false, hasPicked = true))
        assertFalse(SportAlertLeagueLogic.asks(resultsOn = true, wanted = false, hasFavs = true, hasPicked = true))
        assertFalse(SportAlertLeagueLogic.asks(resultsOn = true, wanted = true, hasFavs = false, hasPicked = false))
    }

    @Test fun switchedOffLeaguesAreNotAsked() {
        assertEquals(listOf("home", "on"), SportAlertLeagueLogic.leagues(all, true, on, home, emptyList()))
    }

    @Test fun theLeagueOfAPickedGameIsAsked() {
        assertEquals(listOf("home", "on", "cup"), SportAlertLeagueLogic.leagues(all, true, on, home, listOf("cup", "on")))
        assertEquals(listOf("cup"), SportAlertLeagueLogic.leagues(all, false, on, home, listOf("cup")))
    }

    @Test fun inASwitchedOffLeagueOnlyTeamsAtHomeThereCount() {
        assertTrue(SportAlertLeagueLogic.favCounts(true, "soccer/x", null, null))
        assertTrue(SportAlertLeagueLogic.favCounts(false, "soccer/x", "soccer/x", null))
        assertTrue(SportAlertLeagueLogic.favCounts(false, "soccer/x", null, "soccer/x"))
        assertFalse(SportAlertLeagueLogic.favCounts(false, "soccer/x", "soccer/y", null))
        assertFalse(SportAlertLeagueLogic.favCounts(false, "soccer/x", null, null))
    }
}
