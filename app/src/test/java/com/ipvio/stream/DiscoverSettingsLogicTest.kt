package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverPrefsLogic as P
import com.ipvio.stream.DiscoverSettingsLogic as L

/** T-275d: Settings > Discover (rows, stored values, main switch, explanation texts and their dictionary rows). */
class DiscoverSettingsLogicTest {

    /** German keys that already had a dictionary row before T-275d and are reused as they are. */
    private val reused = setOf("Automatisch aktualisieren")

    private fun rowsOf(block: String): Map<String, List<String>> =
        block.lineSequence().filter { it.isNotBlank() && '¦' in it }
            .associate { line -> line.split('¦').let { it[0].trim() to it.map(String::trim) } }

    @Test fun everyStoredSwitchHasExactlyOneRow() {
        val keys = (listOf(L.MAIN) + L.ROWS).map { it.key }
        assertEquals(keys.toSet().size, keys.size)
        assertEquals(
            setOf(P.K_ON, P.K_MENU_OFF, P.K_PICKER, P.K_PERSONAL, P.K_LEARN, P.K_EXPLAIN, P.K_AUTO_UPDATE, P.K_USE_HISTORY),
            keys.toSet()
        )
        assertEquals(P.K_ON, L.MAIN.key)
    }

    @Test fun defaultsAsInPlan_menuEntryHiddenWhenOff() {
        val d = P.Settings()
        val shown = L.ROWS.associate { it.key to L.shown(it, d, on = false) }
        assertFalse(shown.getValue(P.K_MENU_OFF))   // stored menuOff = true means "hide", so "show the entry" is off
        assertTrue(shown.getValue(P.K_PICKER))
        assertTrue(shown.getValue(P.K_PERSONAL))
        assertTrue(shown.getValue(P.K_LEARN))
        assertTrue(shown.getValue(P.K_EXPLAIN))
        assertFalse(shown.getValue(P.K_AUTO_UPDATE))
        assertTrue(shown.getValue(P.K_USE_HISTORY))
    }

    @Test fun invertedRowStoresTheOpposite() {
        val menu = L.ROWS.first { it.key == P.K_MENU_OFF }
        assertTrue(menu.inverted)
        assertFalse(L.toStore(menu, shownValue = true))   // "show the entry" on → menuOff = false
        assertTrue(L.toStore(menu, shownValue = false))
        val learn = L.ROWS.first { it.key == P.K_LEARN }
        assertTrue(L.toStore(learn, true))
        assertFalse(L.toStore(learn, false))
        // round trip: what is stored is what is shown again
        for (row in L.ROWS) for (v in listOf(true, false)) {
            val stored = L.toStore(row, v)
            val s = when (row.key) {
                P.K_MENU_OFF -> P.Settings(menuOff = stored)
                P.K_PICKER -> P.Settings(picker = stored)
                P.K_PERSONAL -> P.Settings(personal = stored)
                P.K_LEARN -> P.Settings(learn = stored)
                P.K_EXPLAIN -> P.Settings(explain = stored)
                P.K_AUTO_UPDATE -> P.Settings(autoUpdate = stored)
                else -> P.Settings(useHistory = stored)
            }
            assertEquals(row.key, v, L.shown(row, s, on = true))
        }
    }

    @Test fun mainSwitch_storedChoiceWins_otherwiseKeyDecides() {
        assertTrue(L.effectiveOn(null, keyWorks = true))
        assertFalse(L.effectiveOn(null, keyWorks = false))
        assertFalse(L.effectiveOn(false, keyWorks = true))
        assertTrue(L.effectiveOn(true, keyWorks = false))
        assertTrue(L.shown(L.MAIN, P.Settings(), on = true))
        assertFalse(L.shown(L.MAIN, P.Settings(on = true), on = false))   // the row shows the effective value
    }

    @Test fun poolStopsOnlyWhenSwitchedFromOnToOff() {
        assertTrue(L.stopsPool(before = true, after = false))
        assertFalse(L.stopsPool(before = false, after = true))
        assertFalse(L.stopsPool(before = true, after = true))
        assertFalse(L.stopsPool(before = false, after = false))
    }

    @Test fun everyReasonHasItsOwnText_andKeysResolve() {
        val texts = DiscoverLogic.Reason.values().map { L.reasonText(it) }
        assertEquals(texts.size, texts.toSet().size)
        for (r in DiscoverLogic.Reason.values()) assertEquals(L.reasonText(r), L.reasonTextOf(r.key))
        assertNull(L.reasonTextOf("discover.reason.unknown"))
    }

    @Test fun everyTextHasADictionaryRowInAllFifteenLanguages() {
        val main = rowsOf(DictT275)
        val columns = listOf(DictT275Nl, DictT275Ar, DictT275Pl, DictT275Zh, DictT275Pt, DictT275He, DictT275Uk).map { rowsOf(it) }
        for (t in L.allTexts().filter { it !in reused }) {
            val row = main[t]
            assertTrue("no row for '$t'", row != null)
            assertEquals("columns of '$t'", 9, row!!.size)
            for (i in 1 until 9) {
                assertTrue("empty column $i of '$t'", row[i].isNotEmpty())
                assertNotEquals("German copy in column $i of '$t'", t, row[i])
            }
            for (c in columns) {
                val v = c[t]
                assertTrue("missing language column for '$t'", v != null && v.size == 2 && v[1].isNotEmpty())
                assertNotEquals("German copy for '$t'", t, v!![1])
                assertNotEquals("English copy for '$t'", row[1], v[1])
            }
        }
        // no orphan rows: every dictionary row belongs to a text of the page or of the Discover screen (T-275e, T-275f, T-275g)
        assertEquals(main.keys, (L.allTexts().filter { it !in reused } + DiscoverMenuLogic.newTexts() + DiscoverScreenLogic.newTexts() +
            DiscoverIntroLogic.newTexts()).toSet())
        for (c in columns) assertEquals(main.keys, c.keys)
    }

    @Test fun translatesThroughTheDictionaryCore() {
        I18nCore.load(DictT275)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT275Uk)
        val en = I18nCore.CODES.indexOf("en")
        assertEquals("Use Discover", I18nCore.translate(L.MAIN.title, en))
        assertEquals("Reset recommendation profile", I18nCore.translate(L.RESET_PROFILE, en))
        assertEquals("Clear recommendation history", I18nCore.translate(L.CLEAR_HISTORY, en))
        assertEquals("Fits your mood", I18nCore.translate(L.reasonText(DiscoverLogic.Reason.FITS_MOOD), en))
        assertEquals("Скинути профіль рекомендацій", I18nCore.translate(L.RESET_PROFILE, I18nCore.CODES.indexOf("uk")))
        // Croatian falls back to Bosnian only when empty; here it has its own text
        assertEquals("Poništi profil preporuka", I18nCore.translate(L.RESET_PROFILE, I18nCore.CODES.indexOf("hr")))
    }

    @Test fun pageIndexFollowsTheExistingPages() {
        assertEquals(22, L.PAGE)   // 0..21 are the existing pages and Donate; Discover comes after them
    }
}
