package com.ipvio.stream

import com.ipvio.stream.SmartCatLogic.Mark
import com.ipvio.stream.SmartCatPrefsLogic.MarkKey
import com.ipvio.stream.SmartCatPrefsLogic.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276b: settings and marks of the smart categories. */
class SmartCatPrefsLogicTest {
    private val L = SmartCatPrefsLogic

    @Test
    fun everythingIsOffUntilTheUserSwitchesItOn() {
        val s = Settings()
        assertFalse(s.active(true) || s.animeHub(true) || s.kidsHub(true) || s.mayLoad(true))
        val on = s.copy(on = true)
        assertTrue(on.collOn("slasher"))
        // T-276g: the Kids hub needs both consents, like the Anime hub
        assertFalse(on.kidsHub(true) || on.copy(consent = true).kidsHub(true) || on.copy(consentKids = true).kidsHub(true))
        val kids = on.copy(consent = true, consentKids = true)
        assertTrue(kids.kidsHub(true))
        assertFalse(kids.kidsHub(false) || kids.copy(on = false).kidsHub(true) || kids.copy(kids = false).kidsHub(true))
        // T-276f: the Anime hub needs both consents; who agreed before it existed does not get it
        assertFalse(on.animeHub(true) || on.copy(consent = true).animeHub(true) || on.copy(consentAnime = true).animeHub(true))
        val hub = on.copy(consent = true, consentAnime = true)
        assertTrue(hub.animeHub(true))
        assertFalse(hub.animeHub(false) || hub.copy(on = false).animeHub(true) || hub.copy(anime = false).animeHub(true))
        assertFalse(on.mayLoad(true))                          // no request without consent
        assertTrue(on.copy(consent = true).mayLoad(true))
        assertFalse(on.copy(consent = true).mayLoad(false))    // no TMDB key
        assertFalse(on.animeHub(false))
        assertFalse(s.hideAnime || s.hideKids || s.kidsUnrated)
        assertEquals(6, s.kidsAge)
    }

    @Test
    fun aStoredAgeNeverBecomesHigher() {
        for (a in SmartCatLogic.AGE_STEPS) assertEquals(a, L.age(a))
        assertEquals(6, L.age(11))
        assertEquals(16, L.age(99))
        assertEquals(0, L.age(-5))
    }

    @Test
    fun switchedOffCollectionsRoundTrip() {
        assertEquals(setOf("slasher", "heist"), L.decodeOff(L.encodeOff(setOf("slasher", "heist"))))
        assertTrue(L.decodeOff(null).isEmpty() && L.decodeOff(" , ").isEmpty())
        assertFalse(Settings(off = setOf("slasher")).collOn("slasher"))
    }

    @Test
    fun onlyLooseningAsksForThePin() {
        val s = Settings(kidsAge = 6)
        assertTrue(L.loosensKids(s, s.copy(kidsAge = 12)))
        assertTrue(L.loosensKids(s, s.copy(kidsUnrated = true)))
        assertFalse(L.loosensKids(s, s.copy(kidsAge = 0)))
        assertFalse(L.loosensKids(s.copy(kidsUnrated = true), s))
        assertFalse(L.loosensKids(s, s))
    }

    @Test
    fun marksRoundTrip() {
        val m = mapOf(MarkKey(L.T_KIDS, "MOVIE|a\tb|1999") to Mark.OUT, MarkKey("slasher", "SERIES|scream|0") to Mark.IN)
        assertEquals(m, L.decodeMarks(L.encodeMarks(m)))
        assertTrue(L.decodeMarks(null).isEmpty())
        assertTrue(L.decodeMarks("x\nkids\t9\tMOVIE|a|1\nkids\tz\tb\n\t1\ta\nkids\t1\t").isEmpty())
    }

    @Test
    fun setMark() {
        val k = MarkKey(L.T_ANIME, "MOVIE|a|1")
        val one = L.setMark(emptyMap(), k, Mark.IN)!!
        assertEquals(Mark.OUT, L.setMark(one, k, Mark.OUT)!![k])
        assertTrue(L.setMark(one, k, Mark.AUTO)!!.isEmpty())
        assertNull(L.setMark(one, MarkKey("a\tb", "x"), Mark.IN))
        assertNull(L.setMark(one, MarkKey("kids", "x\ny"), Mark.IN))
    }

    @Test
    fun aFullListRefusesNewMarksButKeepsAndChangesOldOnes() {
        val full = (1..L.MARKS_MAX).associate { MarkKey("kids", "MOVIE|$it|1") to Mark.IN }
        assertNull(L.setMark(full, MarkKey("kids", "MOVIE|new|1"), Mark.IN))
        assertEquals(L.MARKS_MAX, L.setMark(full, MarkKey("kids", "MOVIE|7|1"), Mark.OUT)!!.size)
    }
}
