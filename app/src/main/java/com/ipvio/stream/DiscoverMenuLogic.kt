package com.ipvio.stream

/**
 * T-275e: the menu entry "Discover" (menu area [MenuLogic.DISCOVER]) and the state of the Discover screen, pure part
 * (no Android imports, JVM-testable). The sidebar and `DiscoverScreen.kt` draw what these functions decide.
 *
 * The entry is not hidden through `menu_hidden` / [MenuLogic.DEFAULT_HIDDEN]: that list is the user's own choice under
 * Settings > Menu and stays untouched. Discover adds its own gate on top (decision D4): on = shown; off = hidden, or shown
 * dimmed with "Off" when the user switched on "Show the menu entry when Discover is off" (stored `menuOff` = false).
 *
 * Every text here is a German dictionary key (`DictT275.kt`), translated where it is drawn.
 */
object DiscoverMenuLogic {

    enum class Entry { SHOWN, DIMMED, GONE }

    enum class Screen { NO_KEY, OFF, READY }

    /** Menu entry for the effective main switch [on] ([DiscoverSettingsLogic.effectiveOn]) and the stored `menuOff`. */
    fun entry(on: Boolean, menuOff: Boolean): Entry = when {
        on -> Entry.SHOWN
        menuOff -> Entry.GONE
        else -> Entry.DIMMED
    }

    /** The visible menu ids ([visible], after `menu_hidden`) without Discover when its entry is [Entry.GONE]. */
    fun gate(visible: List<Int>, entry: Entry): List<Int> =
        if (entry == Entry.GONE) visible.filter { it != MenuLogic.DISCOVER } else visible

    /**
     * What the Discover screen shows. Without a working TMDB key Discover sends nothing and asks for a key first
     * (plan section 9, criterion 1), even when the stored main switch is on.
     */
    fun screen(keyWorks: Boolean, on: Boolean): Screen = when {
        !keyWorks -> Screen.NO_KEY
        !on -> Screen.OFF
        else -> Screen.READY
    }

    // ---- Texts of the screen states (German dictionary keys) ----

    const val NO_KEY_TITLE = "Kein TMDB-Schlüssel"
    const val NO_KEY_TEXT = "Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen."
    const val NO_KEY_ACTION = "TMDB-Schlüssel hinzufügen"
    const val OFF_TITLE = "Discover ist aus"
    const val OFF_TEXT = "Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben."

    /** Existing dictionary keys reused here: the "Turn on" button, the "Settings" pill and the "Off" mark of a dimmed entry. */
    const val TURN_ON = "Einschalten"
    const val SETTINGS = "Einstellungen"
    const val OFF_MARK = "Aus"

    /** The new texts of this step: each needs a row in `DictT275.kt` (test). */
    fun newTexts(): List<String> = listOf(NO_KEY_TITLE, NO_KEY_TEXT, NO_KEY_ACTION, OFF_TITLE, OFF_TEXT)
}
