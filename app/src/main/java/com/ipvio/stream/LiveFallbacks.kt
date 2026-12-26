package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** T-532: the viewer's own fallback channels per live channel (IDs, in the order chosen), per profile. */
object LiveFallbacks {
    /** Changes with every edit, so a running player reads the list again. */
    var version by mutableIntStateOf(0)
        private set

    /** The channel a fallback is being chosen for (ID and title); not stored. */
    var choosing by mutableStateOf<Pair<String, String>?>(null)

    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_fallbacks")

    /** ID and title of each fallback; one line per entry, "id TAB title" (the title is only shown in the menu). */
    fun entries(c: Context, channel: String): List<Pair<String, String>> =
        prefs(c).getString(channel, null)?.split('\n')?.filter { it.isNotEmpty() }
            ?.map { it.substringBefore('\t') to it.substringAfter('\t', "") }.orEmpty()

    fun of(c: Context, channel: String): List<String> = entries(c, channel).map { it.first }

    fun add(c: Context, channel: String, id: String, title: String) {
        val now = entries(c, channel)
        val ids = now.map { it.first }
        if (LiveFallbackLogic.add(ids, channel, id) != ids) put(c, channel, now + (id to title.replace('\n', ' ').replace('\t', ' ')))
    }

    fun remove(c: Context, channel: String, id: String) = put(c, channel, entries(c, channel).filter { it.first != id })

    private fun put(c: Context, channel: String, list: List<Pair<String, String>>) {
        val e = prefs(c).edit()
        if (list.isEmpty()) e.remove(channel) else e.putString(channel, list.joinToString("\n") { it.first + "\t" + it.second })
        e.apply()
        version++
    }
}
