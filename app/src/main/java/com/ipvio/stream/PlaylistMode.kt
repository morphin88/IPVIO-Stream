package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Content mode per playlist (Wishbox): Live TV + VOD, Live TV only, or VOD only. Saved per playlist address.
 * T-371: Live TV, Movies and Series are three independent switches ([PlaylistModeLogic]); the mode code of the screens
 * (0 all, 1 Live TV only, 2 movies and series only, 3 to 6 the other combinations) is the same setting in one number.
 * Applied when the shown list is built (PlaylistStore.rebuild), so a change takes effect at once without a new download.
 * Fewer titles in the shown list also means less work for search, home screen and genre detection.
 */
object PlaylistMode {
    const val ALL = 0
    const val LIVE_ONLY = 1
    const val VOD_ONLY = 2

    /** Labels in the order of the constants above. */
    val labels = listOf("Live TV + Filme & Serien", "Nur Live TV", "Nur Filme & Serien")

    /** Raised on every change (screens that show the mode redraw). */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("ipvio_plmode", Context.MODE_PRIVATE)
    private fun hash(url: String) = (PlaylistLogic.normalizeUrl(url) ?: url.trim()).hashCode()
    private fun key(url: String) = "m_" + hash(url)
    /** T-371: the type mask (new key; the old key above keeps the nearest old value). */
    private fun typesKey(url: String) = "t_" + hash(url)

    /** The type mask ([PlaylistModeLogic.LIVE] | MOVIES | SERIES) of a playlist; without the new key the old mode decides. */
    fun types(c: Context, url: String): Int {
        val p = prefs(c)
        val t = p.getInt(typesKey(url), 0)
        if (t in 1..PlaylistModeLogic.ALL) return t
        return PlaylistModeLogic.maskOf(p.getInt(key(url), ALL).coerceIn(ALL, VOD_ONLY))
    }

    /** The mode code (see [PlaylistModeLogic]) of a playlist. */
    fun get(c: Context, url: String): Int = PlaylistModeLogic.codeOf(types(c, url))

    fun set(c: Context, url: String, mode: Int) = setTypes(c, url, PlaylistModeLogic.maskOf(mode))

    fun setTypes(c: Context, url: String, mask: Int) {
        val m = if (mask in 1..PlaylistModeLogic.ALL) mask else PlaylistModeLogic.ALL
        prefs(c).edit().putInt(key(url), PlaylistModeLogic.legacyCode(m)).putInt(typesKey(url), m).apply()
        version++
    }

    /** Text of a mode code for the screens, translated: the three old labels, or the types joined ("Live TV + Series"). */
    fun label(code: Int): String =
        if (code in labels.indices) Lang.tr(labels[code])
        else PlaylistModeLogic.partKeys(PlaylistModeLogic.maskOf(code)).joinToString(" + ") { Lang.tr(it) }

    /** Hidden languages of a playlist plus its content mode as pseudo codes (used while loading, see LangTagLogic.hides). */
    fun withMode(c: Context, url: String, hidden: Set<String>): Set<String> {
        val h = hidden + PlaylistModeLogic.pseudoCodes(types(c, url))
        val m = if (AppSettings.mergeSeasons) h + LangTagLogic.MERGE_SEASONS else h   // #151
        // T-109c: the categories this playlist's content choice leaves out (a stored choice applies even with the switch off)
        val cut = ContentChoiceStore.get(c, url)?.let { CategoryCut.register(it) }
        return if (cut != null) m + cut else m
    }

    /** The items of one playlist as its mode allows (same list object when nothing is removed). */
    fun filter(c: Context, url: String, items: List<Item>): List<Item> {
        val mask = types(c, url)
        return if (mask == PlaylistModeLogic.ALL) items else items.filter { PlaylistModeLogic.allows(mask, it.kind) }
    }
}
