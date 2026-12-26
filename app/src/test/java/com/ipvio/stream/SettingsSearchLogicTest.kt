package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** Back in the settings search and what survives a studio page (T-475, B-597). */
class SettingsSearchLogicTest {
    @Test fun backFromASubPageGoesToTheHitsFirst() {
        assertEquals(SettingsSearchLogic.Back.TO_OVERVIEW, SettingsSearchLogic.back(5, "player"))
    }

    @Test fun backAtTheHitsEmptiesTheSearch() {
        assertEquals(SettingsSearchLogic.Back.CLEAR_SEARCH, SettingsSearchLogic.back(-1, "player"))
    }

    @Test fun backInTheOverviewIsNotOurs() {
        assertEquals(SettingsSearchLogic.Back.NOT_HANDLED, SettingsSearchLogic.back(-1, ""))
    }

    @Test fun backFromTheStudioRestoresTheSearch() {
        val kept = SettingsSearchLogic.Search("karte", 3)
        assertEquals(kept, SettingsSearchLogic.restore(kept, fromStudio = true))
    }

    @Test fun afterLeavingTheSettingsTheSearchIsEmpty() {
        assertEquals(SettingsSearchLogic.Search(), SettingsSearchLogic.restore(SettingsSearchLogic.Search("karte", 3), fromStudio = false))
        assertEquals(SettingsSearchLogic.Search(), SettingsSearchLogic.restore(null, fromStudio = true))
    }
}
