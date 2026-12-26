package com.ipvio.stream

import com.ipvio.stream.SmartCatLogic.Mark
import com.ipvio.stream.SmartCatPrefsLogic as L
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCatMarksTest {
    private fun key(mk: String, target: String = L.T_KIDS) = L.MarkKey(target, mk)

    @Test fun markedTitlesAreRemovedAndAddedOnce() {
        assertEquals(listOf("a", "c", "d"), SmartCatLogic.marked(listOf("a", "b", "c"), listOf("d", "a", "d"), setOf("b")) { it })
        assertEquals(listOf("a"), SmartCatLogic.marked(listOf("a"), emptyList(), emptySet()) { it })
        assertEquals(emptyList<String>(), SmartCatLogic.marked(emptyList(), listOf("x"), setOf("x")) { it })
    }

    @Test fun aPressStepsThroughTheThreeStates() {
        assertEquals(listOf(Mark.IN, Mark.OUT, Mark.AUTO), listOf(Mark.AUTO, Mark.IN, Mark.OUT).map(L::nextMark))
    }

    @Test fun onlyOpeningTheKidsHubNeedsThePin() {
        assertTrue(L.markNeedsPin(L.T_KIDS, Mark.IN))
        assertTrue(L.markNeedsPin(L.T_KIDS, Mark.AUTO))
        assertFalse(L.markNeedsPin(L.T_KIDS, Mark.OUT))
        assertFalse(L.markNeedsPin(L.T_ANIME, Mark.IN))
    }

    @Test fun aRestoreOnAProfileWithAPinDoesNotOpenTheKidsHub() {
        val local = mapOf(key("gone") to Mark.OUT, key("kept") to Mark.IN)
        val restored = mapOf(key("new") to Mark.IN, key("kept") to Mark.IN, key("gone") to Mark.IN, key("x", L.T_ANIME) to Mark.IN)
        val after = L.marksAfterRestore(local, restored)
        assertEquals(mapOf(key("kept") to Mark.IN, key("x", L.T_ANIME) to Mark.IN, key("gone") to Mark.OUT), after)
    }

    @Test fun theConsentNeverTravelsAndAlwaysStays() {
        for (k in L.CONSENT_KEYS) {
            assertTrue(SyncLogic.deviceOnlyKey(L.FILE, k))
            assertTrue(SyncLogic.deviceOnlyKey(L.FILE + "_p2", k))
        }
        for (k in listOf(L.K_ON, L.K_ANIME, L.K_KIDS, L.K_KIDS_AGE, L.K_MARKS)) assertFalse(SyncLogic.deviceOnlyKey(L.FILE, k))
        assertTrue(SyncLogic.travels(L.FILE))
    }

    @Test fun theMarksOfOneTarget() {
        val marks = mapOf(key("a") to Mark.IN, key("b") to Mark.OUT, key("c", "slasher") to Mark.IN)
        assertEquals(setOf("a"), L.marked(marks, L.T_KIDS, Mark.IN))
        assertEquals(setOf("c"), L.marked(marks, "slasher", Mark.IN))
    }
}

class HubHideSettingsTest {
    private val both = L.Settings(on = true, consent = true, consentAnime = true, consentKids = true)

    @org.junit.Test fun titlesAreHiddenOnlyWhileTheHubIsOn() {
        org.junit.Assert.assertFalse(both.hidesAnime(true) || both.hidesKids(true))
        val hide = both.copy(hideAnime = true, hideKids = true)
        org.junit.Assert.assertTrue(hide.hidesAnime(true) && hide.hidesKids(true))
        org.junit.Assert.assertFalse(hide.copy(anime = false).hidesAnime(true))
        org.junit.Assert.assertFalse(hide.copy(consentKids = false).hidesKids(true))
        org.junit.Assert.assertFalse(hide.copy(on = false).hidesKids(true))
        org.junit.Assert.assertFalse(hide.hidesAnime(false))
    }
}
