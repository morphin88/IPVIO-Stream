package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverIntroLogic as I

/** T-275g: first-run intro and setup step of Discover: who is asked, what each answer stores, and the texts. */
class DiscoverIntroLogicTest {

    @Test fun eachAnswerStoresAChoice_skipStoresOff() {
        assertTrue(I.storedOn(I.Answer.TURN_ON))
        assertTrue(I.storedOn(I.Answer.CUSTOMIZE))
        assertFalse(I.storedOn(I.Answer.SKIP))
        // Back on the setup step turns nothing on
        assertFalse(I.storedOn(I.BACK))
        assertTrue(I.opensSettings(I.Answer.CUSTOMIZE))
        assertFalse(I.opensSettings(I.Answer.TURN_ON))
        assertFalse(I.opensSettings(I.Answer.SKIP))
    }

    @Test fun introOnlyWithAWorkingKeyAndNoStoredChoice() {
        assertTrue(I.showIntro(keyWorks = true, stored = null))
        assertFalse(I.showIntro(keyWorks = true, stored = true))
        assertFalse(I.showIntro(keyWorks = true, stored = false))
        // no key: the screen keeps the "No TMDB key" state
        assertFalse(I.showIntro(keyWorks = false, stored = null))
    }

    @Test fun afterAnyAnswerTheIntroIsGone_andTheScreenStateFollowsTheStoredValue() {
        for (a in I.Answer.values()) {
            val stored = I.storedOn(a)
            assertFalse(I.showIntro(true, stored))
            val on = DiscoverSettingsLogic.effectiveOn(stored, keyWorks = true)
            assertEquals(if (a == I.Answer.SKIP) DiscoverMenuLogic.Screen.OFF else DiscoverMenuLogic.Screen.READY, DiscoverMenuLogic.screen(true, on))
        }
    }

    @Test fun setupStepOnlyForNewInstallsAfterTheFirstPlaylist() {
        assertTrue(I.askInSetup(noPlaylistAtStart = true, hasPlaylistNow = true, freshInstall = true, stored = null, keyWorks = true))
        // existing user: started with a playlist (the add screen was opened from the menu)
        assertFalse(I.askInSetup(false, true, true, null, true))
        // existing user who updated and removed every playlist
        assertFalse(I.askInSetup(true, true, freshInstall = false, stored = null, keyWorks = true))
        // add screen left without a playlist
        assertFalse(I.askInSetup(true, false, true, null, true))
        // already answered in this profile
        assertFalse(I.askInSetup(true, true, true, stored = false, keyWorks = true))
        assertFalse(I.askInSetup(true, true, true, stored = true, keyWorks = true))
        // no working TMDB key: no step
        assertFalse(I.askInSetup(true, true, true, null, keyWorks = false))
    }

    @Test fun noSetupStepWhileTheAutomaticDeviceTestRuns() {
        // merge with the optimisation branch: the test's playlist add on a fresh install must end on Home
        assertFalse(I.askInSetup(true, true, true, null, true, autoTest = true))
        assertTrue(I.askInSetup(true, true, true, null, true, autoTest = false))
    }

    @Test fun threeLinesAndThreePills_eachWithARowInAllFifteenLanguages() {
        assertEquals(3, I.LINES.size)
        assertEquals(7, I.newTexts().size)
        assertEquals(7, I.newTexts().toSet().size)
        val main = rows(DictT275)
        val columns = listOf(DictT275Nl, DictT275Ar, DictT275Pl, DictT275Zh, DictT275Pt, DictT275He, DictT275Uk).map { rows(it) }
        for (t in I.newTexts()) {
            val row = main[t]
            assertTrue("no row for '$t'", row != null && row.size == 9)
            for (i in 1 until 9) {
                assertTrue("empty column $i of '$t'", row!![i].isNotEmpty())
                assertNotEquals("German copy in column $i of '$t'", t, row[i])
            }
            for (c in columns) {
                val v = c[t]
                assertTrue("missing language column for '$t'", v != null && v.size == 2 && v[1].isNotEmpty())
                assertNotEquals("German copy for '$t'", t, v!![1])
                assertNotEquals("English copy for '$t'", row!![1], v[1])
            }
        }
        // the menu path in the optional line names the real page in English
        assertEquals("Discover is optional. You can change this any time in Settings > Discover.", main[I.OPTIONAL]!![1])
    }

    private fun rows(block: String): Map<String, List<String>> =
        block.lines().filter { it.isNotBlank() }.associate { l -> l.split('¦').let { it[0] to it } }
}
