package com.ipvio.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * T-603: keeps the result of a pure text function, so the sports lists do not work out the same titles and channels again at every
 * new reading of the guide. At most [max] results; a full store starts over. [make] must depend on the key only.
 */
class SportTextMemo<K : Any, V : Any>(private val max: Int, private val make: (K) -> V) {
    private val kept = ConcurrentHashMap<K, V>()

    val size: Int get() = kept.size

    operator fun get(key: K): V = kept[key] ?: make(key).also {
        if (kept.size >= max) kept.clear()
        kept[key] = it
    }
}

/**
 * T-603: [SportLogic.categoryOf] with its answers kept: the show title first, then the channel name with its category. Both are kept
 * on their own, so a title that stands on many channels, and a channel with many shows, are read once.
 */
object SportCategoryMemo {
    private val titles = SportTextMemo<String, Int>(40_000) { SportLogic.categoryOf(it, "") }
    private val channels = SportTextMemo<String, Int>(40_000) { SportLogic.categoryOf("", it) }

    fun of(title: String, chText: String): Int = titles[title].let { if (it != SportLogic.OTHER) it else channels[chText] }
}
