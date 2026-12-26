package com.ipvio.stream

/** T-633 (#526): the "Live TV" row of the start page shows a channel once, like the Live TV list. No Android imports. */
object HomeLiveRowLogic {
    /** The row shows fewer cards; more are not looked at, so grouping stays cheap enough for the main thread. */
    const val MAX = LiveBundleLogic.CACHE_MIN

    /** Channels of the row for someone without favourites and history: the first ones of the playlist. */
    const val FIRST = 20

    /**
     * [own]: favourite channels, then the watched ones. With [bundle] each channel stands once, as the version that comes first
     * in [own]: the favourite, otherwise the one watched last. The player still offers the other qualities.
     */
    fun own(own: List<Item>, bundle: Boolean): List<Item> {
        val list = own.distinctBy { it.id }
        if (!bundle) return list
        val r = LiveBundleLogic.bundle(list.take(MAX))
        return r.list.map { best -> r.variants[best.id]?.let { v -> val ids = v.mapTo(HashSet()) { it.id }; list.first { it.id in ids } } ?: best }
    }

    /** [live]: the start of the playlist. Nobody chose a version here, so it is the best one, as in the Live TV list. */
    fun first(live: List<Item>, bundle: Boolean): List<Item> = (if (bundle) LiveBundleLogic.bundle(live.take(MAX)).list else live).take(FIRST)

    /** Cards of a row on the Home page of Live TV. */
    const val GENRE = 40

    /** Channels looked at for them: four versions of each, so a row stays cheap enough for the main thread. */
    const val GENRE_LOOK = GENRE * 4

    /** T-640: the start of a genre row of Live TV: grouped before it is cut, each channel as its best version, as in the list. */
    fun genre(channels: List<Item>, bundle: Boolean): List<Item> =
        (if (bundle) LiveBundleLogic.bundle(channels.take(GENRE_LOOK)).list else channels).take(GENRE)
}
