package com.ipvio.stream

/**
 * T-275d: what the Settings page "Discover" shows, pure part (no Android imports, JVM-testable). The page
 * (`DiscoverSettingsPage.kt`) draws these rows with the shared settings components and stores them through [DiscoverStore].
 *
 * Every text here is a German dictionary key (`DictT275.kt`), translated where it is drawn (`Text` / `Lang.tr`).
 */
object DiscoverSettingsLogic {

    /** Settings page index of "Discover" in the settings overview (index into the tile list of `SettingsHub.kt`). */
    const val PAGE = 22

    /**
     * One switch row. [key] is the stored key in `ipvio_discover` ([DiscoverPrefsLogic]). With [inverted] the row shows the
     * opposite of the stored value (the stored `menuOff` = "hide the entry"; the row asks "show the entry").
     */
    data class Row(val key: String, val title: String, val desc: String, val inverted: Boolean = false)

    /** The main switch, drawn first. */
    val MAIN = Row(
        DiscoverPrefsLogic.K_ON, "Discover verwenden",
        "Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten."
    )

    /** The other switches, in the order of plan section 6. */
    val ROWS: List<Row> = listOf(
        Row(DiscoverPrefsLogic.K_MENU_OFF, "Menüeintrag zeigen, wenn Discover aus ist", "Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.", inverted = true),
        Row(DiscoverPrefsLogic.K_PICKER, "Stimmungsauswahl (MoodPicker)", "Vor den Vorschlägen Stimmung, Zeit und Art wählen."),
        Row(DiscoverPrefsLogic.K_PERSONAL, "Persönliche Vorschläge", "Was dir gefallen hat, bestimmt die Reihenfolge mit."),
        Row(DiscoverPrefsLogic.K_LEARN, "Aus meinen Reaktionen lernen", "Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert."),
        Row(DiscoverPrefsLogic.K_EXPLAIN, "Erklärungen anzeigen", "Ein kurzer Satz, warum ein Titel vorgeschlagen wird."),
        Row(DiscoverPrefsLogic.K_AUTO_UPDATE, "Automatisch aktualisieren", "Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover."),
        Row(DiscoverPrefsLogic.K_USE_HISTORY, "Verlauf und Fortschritt nutzen", "Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.")
    )

    /** Value the row shows for the stored settings [s] and the effective main switch [on]. */
    fun shown(row: Row, s: DiscoverPrefsLogic.Settings, on: Boolean): Boolean {
        val stored = when (row.key) {
            DiscoverPrefsLogic.K_ON -> on
            DiscoverPrefsLogic.K_MENU_OFF -> s.menuOff
            DiscoverPrefsLogic.K_PICKER -> s.picker
            DiscoverPrefsLogic.K_PERSONAL -> s.personal
            DiscoverPrefsLogic.K_LEARN -> s.learn
            DiscoverPrefsLogic.K_EXPLAIN -> s.explain
            DiscoverPrefsLogic.K_AUTO_UPDATE -> s.autoUpdate
            DiscoverPrefsLogic.K_USE_HISTORY -> s.useHistory
            else -> false
        }
        return if (row.inverted) !stored else stored
    }

    /** Value to store when the row is switched to [shownValue]. */
    fun toStore(row: Row, shownValue: Boolean): Boolean = if (row.inverted) !shownValue else shownValue

    /** The main switch went from on to off: the caller stops the candidate pool (`DiscoverPool.off()`, T-275c). */
    fun stopsPool(before: Boolean, after: Boolean): Boolean = before && !after

    /**
     * Effective main switch for the active profile. A stored choice wins. Without one (decision D3, reading **to be
     * confirmed**): on when a TMDB key works. New users get a stored choice from the setup step (T-275g), so a missing
     * choice means an existing user ([DiscoverPrefsLogic.effectiveOn] with `existingUser = true`).
     */
    fun effectiveOn(stored: Boolean?, keyWorks: Boolean): Boolean =
        DiscoverPrefsLogic.effectiveOn(stored, keyWorks, existingUser = true)

    // ---- Data actions (danger style, with confirmation) ----

    const val RESET_PROFILE = "Empfehlungsprofil zurücksetzen"
    const val RESET_PROFILE_HINT = "Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben."
    const val RESET_PROFILE_DONE = "Empfehlungsprofil wurde zurückgesetzt."
    const val CLEAR_HISTORY = "Empfehlungsverlauf löschen"
    const val CLEAR_HISTORY_HINT = "Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben."
    const val CLEAR_HISTORY_DONE = "Empfehlungsverlauf wurde gelöscht."

    /** Section heading of the two data actions. */
    const val DATA_TITLE = "Daten in diesem Profil"

    /** Shown under the main switch when no TMDB key works. */
    const val NO_KEY = "Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel)."

    /** Subtitle of the tile in the settings overview. The tile title "Discover" is a name and stays the same in every language. */
    const val TILE_SUB = "Vorschläge nach Stimmung und Zeit"

    // ---- Explanations of a suggestion (DiscoverLogic.Reason) ----

    /** German dictionary key of the explanation for [r]; the screen (T-275f) translates it with `Lang.tr`. */
    fun reasonText(r: DiscoverLogic.Reason): String = when (r) {
        DiscoverLogic.Reason.LIKED_SIMILAR -> "Weil dir Ähnliches gefallen hat"
        DiscoverLogic.Reason.PERSONAL_TASTE -> "Passt zu deinem Geschmack"
        DiscoverLogic.Reason.FITS_MOOD -> "Passt zu deiner Stimmung"
        DiscoverLogic.Reason.FITS_TIME -> "Passt in deine Zeit"
        DiscoverLogic.Reason.HIGHLY_RATED -> "Sehr gut bewertet"
        DiscoverLogic.Reason.SURPRISE -> "Eine Überraschung für dich"
    }

    /** German text for a stable reason key (`discover.reason.*`), or null for an unknown key. */
    fun reasonTextOf(key: String): String? =
        DiscoverLogic.Reason.values().firstOrNull { it.key == key }?.let { reasonText(it) }

    /** Every German text of this page and of the explanations: each needs a row in `DictT275.kt` (test). */
    fun allTexts(): List<String> =
        (listOf(MAIN) + ROWS).flatMap { listOf(it.title, it.desc) } +
            listOf(RESET_PROFILE, RESET_PROFILE_HINT, RESET_PROFILE_DONE, CLEAR_HISTORY, CLEAR_HISTORY_HINT, CLEAR_HISTORY_DONE, DATA_TITLE, NO_KEY, TILE_SUB) +
            DiscoverLogic.Reason.values().map { reasonText(it) }
}
