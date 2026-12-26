package com.ipvio.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * T-567: comparison forms of the show titles for one open search in the TV guide. They were kept in the cache of the channel
 * names, which is emptied completely when it is full: a large guide pushed the channel names out again and again. This one
 * belongs to the search window and goes away with it. Full = further titles are worked out each time, nothing is thrown away.
 */
class ShowTitleKeys(private val max: Int = 200_000) {
    private val map = ConcurrentHashMap<String, String>()   // an ended search can still run for a moment next to the new one
    val size: Int get() = map.size

    fun of(title: String): String {
        map[title]?.let { return it }
        val k = ChannelSearch.normNow(title)
        if (map.size < max) map[title] = k
        return k
    }
}
