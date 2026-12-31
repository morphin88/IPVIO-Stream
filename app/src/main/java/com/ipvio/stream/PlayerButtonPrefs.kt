package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * T-062: the buttons of the Live TV player the user chose (Settings > Live TV), per profile, file `ipvio_playerbtns`
 * (new, additive). The list logic is in [PlayerButtonsLogic]; a broken stored value falls back to the default.
 * T-420: stored under "live2"; the former key "live" is only read (and removed by a reset).
 */
object PlayerButtonPrefs {
    /** The shown buttons, in order. */
    var live by mutableStateOf(PlayerButtonsLogic.DEFAULT)
        private set
    /** T-714: left, centred or right ([PlayerButtonsLogic.START] ...), key "align"; missing = left as before. */
    var align by mutableStateOf(PlayerButtonsLogic.START)
        private set
    /** T-724: the row "Recently watched" above the buttons, key "recent"; missing = shown as before. */
    var recent by mutableStateOf(true)
        private set
    private var inited = false
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_playerbtns")

    fun init(c: Context) {
        if (inited) return
        inited = true
        val p = prefs(c)
        live = PlayerButtonsLogic.resolve(p.getString("live2", null), p.getString("live", null))
        align = PlayerButtonsLogic.side(p.getInt("align", PlayerButtonsLogic.START))
        recent = p.getBoolean("recent", true)
    }

    fun setRecent(c: Context, on: Boolean) {
        init(c)
        recent = on
        prefs(c).edit().putBoolean("recent", on).apply()
    }

    fun setAlign(c: Context, side: Int) {
        init(c)
        align = PlayerButtonsLogic.side(side)
        prefs(c).edit().putInt("align", align).apply()
    }

    fun set(c: Context, list: List<String>) {
        init(c)
        live = list
        prefs(c).edit().putString("live2", PlayerButtonsLogic.encode(list)).apply()
    }

    fun reset(c: Context) {
        init(c)
        live = PlayerButtonsLogic.DEFAULT
        align = PlayerButtonsLogic.START
        recent = true
        prefs(c).edit().remove("live").remove("live2").remove("align").remove("recent").apply()
    }

    /** German UI text of a button (the translation key; same text as on the button in the player). */
    fun label(id: String): String = when (id) {
        PlayerButtonsLogic.BACKLIVE -> "Zurück zu Live"
        PlayerButtonsLogic.REC -> "Aufnehmen"
        PlayerButtonsLogic.FROMSTART -> "Von Anfang an"
        PlayerButtonsLogic.ARCHIVE -> "Archiv: verpasste Sendungen"
        PlayerButtonsLogic.FAV -> "Favoriten"
        PlayerButtonsLogic.TRACKS -> "Audio & Untertitel"
        PlayerButtonsLogic.QUALITY -> "Qualität"
        PlayerButtonsLogic.SCORE -> "Score-Overlay"
        PlayerButtonsLogic.ASPECT -> "Bildformat"
        PlayerButtonsLogic.SECOND -> "Zusatzbild"
        PlayerButtonsLogic.EXTERNAL -> "Extern öffnen"
        else -> id
    }
}

/** Settings > Live TV: which buttons the Live TV player shows and in which order. */
@Composable
internal fun PlayerButtonsSection(ctx: Context) {
    PlayerButtonPrefs.init(ctx)
    val shown = PlayerButtonPrefs.live
    SectionTitle("Player-Tasten (Live TV)")
    Hint("Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.")
    PlayerButtonEditorEntry(ctx)   // T-716
    val sides = listOf("Links", "Mittig", "Rechts")
    SelectRow("Position der Tasten", sides[PlayerButtonPrefs.align], sides, PlayerButtonPrefs.align) { PlayerButtonPrefs.setAlign(ctx, it) }
    ToggleRow("„Zuletzt gesehen“ zeigen", "Die Reihe mit den letzten Sendern über den Tasten des Live-TV-Players.", PlayerButtonPrefs.recent) { PlayerButtonPrefs.setRecent(ctx, it) }
    for (id in PlayerButtonsLogic.ALL) {
        ToggleRow(PlayerButtonPrefs.label(id), null, id in shown) { PlayerButtonPrefs.set(ctx, PlayerButtonsLogic.toggle(shown, id)) }
    }
    if (shown.size > 1) {
        SectionTitle("Reihenfolge der Tasten")
        val positions = shown.indices.map { (it + 1).toString() }
        for ((i, id) in shown.withIndex()) {
            SelectRow(PlayerButtonPrefs.label(id), (i + 1).toString(), positions, i) { PlayerButtonPrefs.set(ctx, PlayerButtonsLogic.move(shown, id, it)) }
        }
    }
}
