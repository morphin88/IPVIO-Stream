package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-617 (audit W-02, W-03): menu paths in texts name pages that exist. */
class DictT617Test {
    @Before
    fun load() = Lang.registerDictionaries()

    private fun tr(s: String, code: String) = I18nCore.translate(s, I18nCore.CODES.indexOf(code))

    private val question = "Wähle die Sprachen, die du sprichst – dann zeigt dir die App nur Filme, Serien und Sender in diesen Sprachen. " +
        "Das Laden geht deutlich schneller und braucht weniger Speicher. Ändern kannst du das jederzeit unter Einstellungen > Playlists > Sprachen der Inhalte."

    @Test
    fun languageQuestionNamesTheContentLanguagesPathInEveryLanguage() {
        for (code in I18nCore.CODES - "de") {
            val text = tr(question, code)
            val path = listOf("Einstellungen", "Playlists", "Sprachen der Inhalte").joinToString(" > ") { tr(it, code) }
            assertTrue("$code: $text", text.contains(path))
        }
    }

    @Test
    fun storagePageAndWorkingMemoryHaveDifferentNames() {
        assertEquals("Storage", tr("Speicher", "en"))
        assertEquals("Almacenamiento", tr("Speicher", "es"))
        assertEquals("Memory", tr("Arbeitsspeicher", "en"))
        for (code in I18nCore.CODES - "de") assertTrue(code, tr("Arbeitsspeicher", code) != "Arbeitsspeicher")
    }

    @Test
    fun textsThatSendTheUserToStorageUseTheTileName() {
        val reset = "Setzt alle Einstellungen auf die Standardwerte zurück: Ansicht, Design, Menü, Player, Ton, Genres, Live TV und mehr. " +
            "Playlists, Favoriten, Verlauf, Fortsetzen-Positionen und die PIN der Kindersicherung bleiben erhalten. Den Cache leerst du unter Speicher."
        assertTrue(tr(reset, "en").endsWith("under " + tr("Speicher", "en") + "."))
    }
}
