package com.ipvio.stream

/**
 * T-368: the channel list of the live player (Left in the player) follows the playlists chosen for Live TV,
 * like the Live TV tab does. An empty selection means "all playlists" and returns the list unchanged.
 */
object PlayerOverlayFilterLogic {
    fun <T> filter(all: List<T>, sources: Set<Int>, sourceOf: (T) -> Int): List<T> =
        if (sources.isEmpty()) all else all.filter { sourceOf(it) in sources }

    /**
     * T-375: position of the selected category row in the category column of the channel list (rows: favorites, own lists, all channels,
     * then the categories). The column is lazy: a row far down is not composed, so focus cannot be put on it until the column is scrolled there.
     */
    fun catRowIndex(chanCat: String, favKey: String, listKeys: List<String>, catNames: List<String>): Int = when {
        chanCat == favKey -> 0
        chanCat in listKeys -> 1 + listKeys.indexOf(chanCat)
        chanCat == LIVE_ALL -> 1 + listKeys.size
        else -> catNames.indexOf(chanCat).let { if (it < 0) 0 else 2 + listKeys.size + it }
    }
}

/**
 * T-525: the player's filtered channel list is kept per list object and source selection, so it is the same object at every
 * opening of the player and what was built from it (channel index, guide categories) can be used again. Emptied by `ScreenCaches`.
 */
object PlayerOverlayLists {
    private val cache = LastResults<List<Item>>(max = 2)

    fun get(all: List<Item>, sources: Set<Int>): List<Item> =
        if (sources.isEmpty()) all else cache.get(all, sources) { PlayerOverlayFilterLogic.filter(all, sources) { it.src } }

    fun clear() = cache.clear()
}
