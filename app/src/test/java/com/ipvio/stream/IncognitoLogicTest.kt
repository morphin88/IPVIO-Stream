package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-720 (B-1126) */
class IncognitoLogicTest {
    @Test fun offRecordsEverything() {
        val s = IncognitoLogic()
        assertTrue(s.started("a")); assertTrue(s.records("a"))
    }

    @Test fun onRecordsNothing() {
        val s = IncognitoLogic().apply { on = true }
        assertFalse(s.started("a")); assertFalse(s.records("b"))
    }

    @Test fun aTitleWatchedInTheModeStaysUnrecordedUntilItIsStartedAgain() {
        val s = IncognitoLogic().apply { on = true }
        s.started("a"); s.records("b")
        s.on = false
        // The player's 5-second save after switching off must not bring the title back
        assertFalse(s.records("a")); assertFalse(s.records("b")); assertTrue(s.records("c"))
        assertTrue(s.started("a")); assertTrue(s.records("a"))
    }

    @Test fun thePlayerMenuOffersItEverywhereButInTheKidsProfile() {
        val rows = PlayerMenuLogic.film(true)
        assertEquals(rows + PlayerMenuLogic.INCOGNITO, PlayerMenuLogic.withIncognito(rows, kids = false))
        assertEquals(rows, PlayerMenuLogic.withIncognito(rows, kids = true))
        assertTrue(PlayerMenuLogic.isSwitch(PlayerMenuLogic.INCOGNITO))
    }
}
