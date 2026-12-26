package com.ipvio.stream

import com.ipvio.stream.ImportFlowLogic.Act
import com.ipvio.stream.ImportFlowLogic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-392: progress per type, the next step after an error, the result. */
class ImportFlowLogicTest {
    private val all = PlaylistModeLogic.ALL
    private fun acts(m: String) = ImportFlowLogic.help(m).acts

    @Test fun stagesFollowThePhaseTexts() {
        assertEquals(listOf(0, 1, 1, 2, 3), listOf("Zugang wird geprüft …", "Sender werden geladen …", "Sender werden geladen (400) …", "Filme werden geladen …", "Serien werden geladen …").map { ImportFlowLogic.stage(it) })
        assertEquals(ImportFlowLogic.MIXED, ImportFlowLogic.stage("Kategorien werden geladen (31/120) …"))
        assertEquals(5, ImportFlowLogic.stage("Playlist wird gespeichert …"))
        // One single file has no parts
        assertNull(ImportFlowLogic.stage("Playlist wird heruntergeladen …")); assertNull(ImportFlowLogic.stage("")); assertNull(ImportFlowLogic.stage("Kategorien werden gelesen …"))
    }

    /** The phases are written in the sources of the load: when one is renamed there, the lines on the loading screen would stop. */
    @Test fun thePhaseTextsExistInTheLoad() {
        val dir = java.io.File("src/main/java/com/ipvio/stream").takeIf { it.exists() } ?: error("source not found")
        val code = listOf("XtreamApi.kt", "StalkerApi.kt", "PlaylistStore.kt").joinToString("") { java.io.File(dir, it).readText() }
        for (p in listOf("Zugang wird geprüft", "Sender werden geladen", "Filme werden geladen", "Serien werden geladen", "Kategorien werden geladen", "Kategorien werden erneut versucht", "Kategorien werden sortiert", "Playlist wird gespeichert"))
            assertTrue(p, code.contains("\"$p"))
    }

    @Test fun statesPerType() {
        assertEquals(listOf(State.WAIT, State.WAIT, State.WAIT), ImportFlowLogic.states(0, all))
        assertEquals(listOf(State.DONE, State.RUN, State.WAIT), ImportFlowLogic.states(2, all))
        assertEquals(listOf(State.DONE, State.RUN, State.RUN), ImportFlowLogic.states(ImportFlowLogic.MIXED, all))
        assertEquals(listOf(State.DONE, State.DONE, State.DONE), ImportFlowLogic.states(5, all))
        assertEquals(listOf(State.RUN, State.OFF, State.WAIT), ImportFlowLogic.states(1, PlaylistModeLogic.LIVE or PlaylistModeLogic.SERIES))
    }

    @Test fun loginErrorsLeadToTheDetails() {
        for (m in listOf(PlaylistLogic.httpError(401), PlaylistLogic.httpError(403), "Zugang abgelehnt. Benutzername, Passwort oder Abo prüfen.",
            "Das Portal hat die Anmeldung abgelehnt. Adresse und MAC-Adresse prüfen.", "Das Portal hat keine Sender geliefert. MAC-Adresse und Abo beim Anbieter prüfen.")) {
            assertEquals(m, ImportFlowLogic.LOGIN, ImportFlowLogic.help(m).next); assertEquals(m, Act.EDIT, acts(m).first())
        }
    }

    @Test fun addressErrorsLeadToTheDetails() {
        for (m in listOf(PlaylistLogic.httpError(404), PlaylistLogic.friendlyError(java.net.UnknownHostException()), PlaylistLogic.friendlyError(IllegalArgumentException()),
            "Der Server hat keine gültige Playlist geliefert.")) {
            assertEquals(m, ImportFlowLogic.ADDRESS, ImportFlowLogic.help(m).next); assertEquals(m, Act.EDIT, acts(m).first())
        }
        assertEquals("the message names the provider already", null, ImportFlowLogic.help(PlaylistLogic.httpError(512)).next)
    }

    @Test fun serverErrorsOfferAnotherTry() {
        for (m in listOf(PlaylistLogic.httpError(429), PlaylistLogic.httpError(503), PlaylistLogic.httpError(418), PlaylistStore.MSG_INCOMPLETE,
            PlaylistLogic.friendlyError(java.net.SocketTimeoutException()), PlaylistLogic.friendlyError(java.net.ConnectException()), PlaylistLogic.friendlyError(java.io.IOException("reset")))) {
            assertEquals(m, ImportFlowLogic.SERVER, ImportFlowLogic.help(m).next); assertEquals(m, Act.RETRY, acts(m).first())
        }
    }

    @Test fun otherCases() {
        assertEquals(listOf(Act.LANGUAGES), acts(PlaylistStore.MSG_TOO_BIG)); assertEquals(listOf(Act.LANGUAGES), acts(PlaylistLogic.TOO_BIG_HINT))
        assertEquals(listOf(Act.RETRY), acts(PlaylistLogic.NO_SPACE))
        assertEquals(Act.CHOICE, acts("Keine Sender in der Playlist gefunden.").first())
        assertEquals(listOf(Act.EDIT), acts("Angaben unvollständig: Server, Benutzername und Passwort nötig."))
        assertTrue(ImportFlowLogic.help(PlaylistStore.MSG_CANCEL).calm); assertEquals(Act.RETRY, acts(PlaylistStore.MSG_CANCEL).first())
        assertTrue("no playlist address involved", acts(BackupFlowLogic.NO_PICKER).isEmpty())
        assertTrue(acts("Keine gültige Sicherung gefunden.").isEmpty())
        assertEquals(ImportFlowLogic.FILE, ImportFlowLogic.help("Das ist keine gültige M3U-Datei.").next)
        assertFalse(ImportFlowLogic.help(PlaylistLogic.httpError(403)).calm)
    }

    @Test fun typesAreStoredOnlyWhenTheyMatter() {
        val all = PlaylistModeLogic.ALL; val live = PlaylistModeLogic.LIVE
        assertTrue(ImportFlowLogic.storesTypes(live, all, isNew = true, reset = false))
        assertFalse(ImportFlowLogic.storesTypes(all, all, isNew = true, reset = false))
        assertTrue(ImportFlowLogic.storesTypes(all, live, isNew = true, reset = false))    // switched on again after a failed try
        assertFalse(ImportFlowLogic.storesTypes(all, live, isNew = false, reset = false))  // a saved playlist keeps its own setting
        assertTrue(ImportFlowLogic.storesTypes(all, live, isNew = false, reset = true))    // "Change selection"
    }
}
