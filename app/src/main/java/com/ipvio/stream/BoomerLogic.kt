package com.ipvio.stream

/** Rules of the simple mode (T-389): what the screen shows, sizes, focus, keys. Pure, no Android imports, JVM tests. */
object BoomerLogic {
    /** The three areas of the screen. The ids are those of the stored layout (`ipvio_boomerlayout`) and must not change. */
    const val TV = "ch"
    const val RESUME = "resume"
    const val FILMS = "vod"
    val AREAS = listOf(TV, RESUME, FILMS)

    /** Rows that had a switch of their own before T-389. One that is still switched on in a stored layout adds its titles to [FILMS]. */
    val OLD_FILM_ROWS = listOf("wl", "hist", "newm", "news")

    /** The areas in the stored order. */
    fun order(stored: List<String>): List<String> = stored.filter { it in AREAS }.distinct().let { it + (AREAS - it.toSet()) }

    private fun on(id: String, hidden: Set<String>) = if (id == FILMS) id !in hidden || OLD_FILM_ROWS.any { it !in hidden } else id !in hidden

    /** The areas that are shown. With everything hidden the channels stay, so the screen is never empty by setting. */
    fun shown(stored: List<String>, hidden: Set<String>): List<String> = order(stored).filter { on(it, hidden) }.ifEmpty { listOf(TV) }

    /** The channels always belong to the screen; hidden by an older version they can be switched on again. */
    fun canHide(id: String, stored: List<String>, hidden: Set<String>): Boolean = id != TV || TV !in shown(stored, hidden)

    /** The stored hidden set after an area was switched on or off. */
    fun setShown(id: String, on: Boolean, hidden: Set<String>): Set<String> = when {
        on -> hidden - id
        id == FILMS -> hidden + id + OLD_FILM_ROWS
        else -> hidden + id
    }

    /** The stored order after an area moved by [delta] among the three; the ids of the old rows keep their places. */
    fun move(stored: List<String>, id: String, delta: Int): List<String> {
        val now = order(stored).toMutableList()
        val i = now.indexOf(id); val j = i + delta
        if (i < 0 || j !in now.indices) return stored
        now.removeAt(i); now.add(j, id)
        val next = now.iterator()
        return stored.map { if (it in AREAS && next.hasNext()) next.next() else it } + next.asSequence()
    }

    /**
     * Live favorites in stored order. Without favorites: the most recently watched channels, otherwise the first [max] channels,
     * so the screen is never empty. Channels picked by hand come before all of this.
     */
    fun tiles(
        live: List<Item>, favs: List<String>, hist: List<String>, custom: List<String> = emptyList(), max: Int = 12,
        byId: Map<String, Item> = live.associateBy { it.id }
    ): List<Item> {
        val c = custom.mapNotNull { byId[it] }.distinct()
        if (c.isNotEmpty()) return c
        val f = favs.mapNotNull { byId[it] }.distinct()
        if (f.isNotEmpty()) return f
        val h = hist.mapNotNull { byId[it] }.distinct()
        if (h.isNotEmpty()) return h.take(max)
        return live.asSequence().distinctBy { it.id }.take(max).toList()   // T-395: the id is the key of the tile, twice the same one is a crash
    }

    /** T-395: only series have a page of their own while the mode is [on]; a movie page kept in the background would appear when the mode ends. [kind] null = a person. */
    fun hasPage(on: Boolean, kind: Kind?): Boolean = !on || kind == Kind.SERIES

    /**
     * Movies and series: the ones picked by hand, then the rows that are still switched on from before T-389 ([old], in their order).
     * Without any of these: favorites and the watchlist, and as a last resort the newest titles.
     */
    fun films(picked: List<Item>, old: List<Item>, favs: List<Item>, watch: List<Item>, newest: () -> List<Item>, max: Int = 40): List<Item> {
        fun clean(l: List<Item>) = l.filter { it.kind != Kind.LIVE }.distinctBy { it.id }
        val own = clean(picked)
        val chosen = clean(own + old).take(maxOf(max, own.size))
        if (chosen.isNotEmpty()) return chosen
        return clean(favs + watch).take(max).ifEmpty { clean(newest()).take(max) }
    }

    /** Size: 0 = large, 1 = very large. Without a stored value it follows the tile and text size of older versions (0 to 3 each). */
    fun size(stored: Int?, oldTile: Int, oldText: Int): Int = stored?.coerceIn(0, 1) ?: if (oldTile >= 2 || oldText >= 2) 1 else 0

    /** Tiles of the screen in app dp, text sizes in sp. [columns] = tiles next to each other; [wrap] = they run down instead of sideways. */
    data class Grid(val columns: Int, val wrap: Boolean, val pad: Float, val gap: Float, val tileW: Float, val tileH: Float, val title: Int, val label: Int, val name: Int, val text: Int)

    fun grid(w: Float, h: Float, size: Int): Grid {
        val big = size > 0
        val upright = h > w
        val pad = if (upright) 24f else 48f
        val gap = if (upright) 16f else 22f
        val columns = (if (upright) 2 else 3) - (if (big) 1 else 0)
        // Sideways a piece of the next tile stays in view, so it is clear that the row goes on
        val room = w - 2 * pad - (if (upright) (columns - 1) * gap else columns * gap)
        val tileW = (room / (if (upright) columns.toFloat() else columns + 0.12f)).coerceAtLeast(120f)
        val tileH = (if (upright) tileW * 0.8f else h * (if (big) 0.5f else 0.43f)).coerceIn(140f, 340f)
        return Grid(columns, upright, pad, gap, tileW, tileH, if (big) 40 else 36, if (big) 32 else 28, if (big) 32 else 24, if (big) 26 else 22)
    }

    /** What had the focus last ([key] of a tile). After the player or a series page the cursor is there again. */
    data class Cell(val row: Int, val tile: Int)

    /** Focus at the start: the tile that was opened last; for channels (and at the first start) the channel watched last ([channelKeys] in order). */
    fun startCell(rows: List<Pair<String, List<String>>>, lastKey: String?, channelKeys: List<String>): Cell? {
        val tv = rows.indexOfFirst { it.first == TV }
        val keys = rows.getOrNull(tv)?.second.orEmpty()
        if (lastKey != null && lastKey !in keys) rows.forEachIndexed { r, row ->
            val t = row.second.indexOf(lastKey)
            if (t >= 0) return Cell(r, t)
        }
        val first = rows.indexOfFirst { it.second.isNotEmpty() }
        if (first < 0) return null
        if (tv == first || lastKey in keys) channelKeys.firstNotNullOfOrNull { k -> keys.indexOf(k).takeIf { it >= 0 } }?.let { return Cell(tv, it) }
        return Cell(first, 0)
    }

    /**
     * Episode the big button of the series page plays: the stored place, otherwise the one after the last watched episode, otherwise the
     * first. [episodes] = (season, number) in order. null = no episodes.
     */
    fun nextEpisode(episodes: List<Pair<Int, Int>>, resume: Pair<Int, Int>?, done: (Pair<Int, Int>) -> Boolean): Int? {
        if (episodes.isEmpty()) return null
        episodes.indexOf(resume).takeIf { it >= 0 }?.let { return it }
        val last = episodes.indexOfLast(done)
        return if (last < 0 || last == episodes.lastIndex) 0 else last + 1
    }

    /** Messages of the app that can appear on their own. In the simple mode only those stay that the user asked for or that playback needs. */
    enum class Notice { WHATS_NEW, UPDATE, SPORT, GENRES, DISCOVER, COLOUR_KEYS, REMINDER, SECURITY }

    fun allows(n: Notice, simple: Boolean): Boolean = !simple || n == Notice.REMINDER || n == Notice.SECURITY

    /** Shortcuts of the phone remote: other areas do not exist in the simple mode, playing something does. */
    fun allowsShortcut(a: ColourKeyLogic.Action, simple: Boolean): Boolean =
        !simple || a == ColourKeyLogic.Action.LAST_CHANNEL || a == ColourKeyLogic.Action.CONTINUE || a == ColourKeyLogic.Action.CHANNEL
}

/** Keys of the simple player (T-389). */
object BoomerPlayerLogic {
    enum class Key { LEFT, RIGHT, UP, DOWN, OK, NEXT, PREVIOUS, CHANNEL_UP, CHANNEL_DOWN, PLAY_PAUSE, SEEK, DIGIT, MENU, OTHER }

    /** [NORMAL] = the normal player handles the key, [IGNORE] = nothing happens, [SYSTEM] = not ours (volume, power): the TV gets it. */
    enum class Act { PREVIOUS, NEXT, SHOW_NAME, NORMAL, IGNORE, SYSTEM }

    /** [live] = a channel is playing (not a movie, an episode or the archive). */
    fun act(key: Key, live: Boolean, upIsNext: Boolean): Act = when (key) {
        Key.OTHER -> Act.SYSTEM
        Key.DIGIT -> Act.IGNORE
        Key.MENU -> Act.SHOW_NAME
        Key.LEFT, Key.PREVIOUS, Key.CHANNEL_DOWN -> if (live) Act.PREVIOUS else if (key == Key.LEFT) Act.NORMAL else Act.IGNORE
        Key.RIGHT, Key.NEXT, Key.CHANNEL_UP -> if (live) Act.NEXT else if (key == Key.RIGHT) Act.NORMAL else Act.IGNORE
        Key.UP, Key.DOWN -> if (!live) Act.SHOW_NAME else if (LiveKeyLogic.zapStep(key == Key.UP, upIsNext) > 0) Act.NEXT else Act.PREVIOUS
        Key.OK -> if (live) Act.SHOW_NAME else Act.NORMAL
        Key.PLAY_PAUSE, Key.SEEK -> if (live) Act.IGNORE else Act.NORMAL
    }
}
