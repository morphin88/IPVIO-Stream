package com.ipvio.stream

import com.ipvio.stream.ContentChoiceLogic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-109a: folders, search, selection and storage of the content choice. */
class ContentChoiceLogicTest {

    @Test fun ordnerNachSeparatorUndErstemWort() {
        val names = listOf("4K| SPORTS", "4K| MOVIES", "NETFLIX MOVIES", "NETFLIX SERIES", "24/7: KIDS", "NEWS")
        val (folders, single) = ContentChoiceLogic.folders(names)
        assertEquals(listOf("4K", "NETFLIX"), folders.map { it.label })
        assertEquals(listOf("4K| SPORTS", "4K| MOVIES"), folders[0].members)
        // "24/7" and "NEWS" stay single rows (one category each)
        assertEquals(listOf("24/7: KIDS", "NEWS"), single)
    }

    @Test fun einzelneKategorienBleibenEinzeln() {
        val (folders, single) = ContentChoiceLogic.folders(listOf("ALPHA ONE", "BETA TWO"))
        assertTrue(folders.isEmpty())
        assertEquals(listOf("ALPHA ONE", "BETA TWO"), single)
    }

    @Test fun suchePrueftJedesWortOhneAkzente() {
        assertTrue(ContentChoiceLogic.matches("24/7: KIDS", "24/7"))
        assertTrue(ContentChoiceLogic.matches("Kínder Kanal", "kinder"))
        assertTrue(ContentChoiceLogic.matches("Sport  HD", "  sport hd "))
        assertFalse(ContentChoiceLogic.matches("Sport", "sport news"))
        assertTrue(ContentChoiceLogic.matches("irgendwas", ""))
    }

    @Test fun ordnerZustandAusMitgliedern() {
        val members = listOf("a", "b", "c")
        assertEquals(State.ALL, ContentChoiceLogic.folderState(members) { true })
        assertEquals(State.NONE, ContentChoiceLogic.folderState(members) { false })
        assertEquals(State.SOME, ContentChoiceLogic.folderState(members) { it == "a" })
    }

    @Test fun auswahlWirdAlsAusgeschlossenGespeichert() {
        val sel = ContentChoiceLogic.Selection()
        val all = listOf("DE | News", "AR | Films", "4K| SPORTS")
        assertTrue(sel.isKept("AR | Films"))
        sel.selectNone(listOf("AR | Films", "4K| SPORTS"))
        assertFalse(sel.isKept("AR | Films"))
        assertEquals(1, sel.keptCount(all))
        sel.selectAll(listOf("AR | Films"))
        assertEquals(2, sel.keptCount(all))
        sel.toggle("DE | News")
        assertFalse(sel.isKept("DE | News"))
    }

    @Test fun gespeicherteAuswahlUeberlebtKommasUndUmlaute() {
        val excluded = setOf("NEWS, live", "Kínder & Co", "PLAIN")
        val back = ContentChoiceLogic.decode(ContentChoiceLogic.encode(excluded))
        assertEquals(excluded, back)
        assertEquals(emptySet<String>(), ContentChoiceLogic.decode(null))
        assertEquals(emptySet<String>(), ContentChoiceLogic.decode(""))
    }
}
