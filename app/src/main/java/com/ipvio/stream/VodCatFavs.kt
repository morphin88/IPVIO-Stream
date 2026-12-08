package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Favorite categories of Movies and Series (like [CatFavs] for Live TV, but a separate store: names can repeat between areas).
 * Store "ipvio_vodcatfavs" (per profile), key "c": one entry per line, `area|name`, newest first.
 */
object VodCatFavs {
    private val list = ArrayList<String>()
    private var inited = false
    /** Changes with every toggle: key for remembered category lists. */
    var version by mutableIntStateOf(0)
        private set
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_vodcatfavs")

    fun init(c: Context) {
        if (inited) return
        inited = true
        list.addAll((prefs(c).getString("c", "") ?: "").split("\n").filter { it.isNotBlank() })
        version++
    }

    /** Marked categories of [area], newest first. */
    fun names(area: String): List<String> {
        val p = "$area|"
        return list.filter { it.startsWith(p) }.map { it.substring(p.length) }
    }

    fun toggle(c: Context, area: String, name: String) {
        init(c)
        val k = CatFavLogic.key(area, name)
        if (!list.remove(k)) list.add(0, k)
        prefs(c).edit().putString("c", list.joinToString("\n")).apply()
        version++
    }
}
