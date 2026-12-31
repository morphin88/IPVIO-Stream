package com.ipvio.stream

/** T-659: the playlist choice ([AreaSource.version]) and the shown playlists a categories page was built from. */
data class CatStamp(val areaVersion: Int, val sources: List<String>)

/** T-659: when the categories page has to be built again. Pure logic, no Android imports, covered by JVM tests. */
object CatRebuildLogic {
    /**
     * The request was built for another playlist choice or other shown playlists. false for a request without a stamp, and while
     * no playlist is shown (the list is being replaced): the page keeps what it has until the new one is there.
     */
    fun stale(builtFor: CatStamp?, areaVersion: Int, sources: List<String>): Boolean =
        builtFor != null && sources.isNotEmpty() && builtFor != CatStamp(areaVersion, sources)

    /** T-732: after a rebuild the next one waits this long, as Home does; the first genres of an empty page come sooner. */
    const val EVERY_MS = 45_000L
    const val FIRST_EVERY_MS = 10_000L

    /**
     * T-732: the page shows less than there is now: the playlist was replaced, or (only while the automatic genres are shown, [auto])
     * genres were recognised or smart collections loaded. false without a stamp (hubs) and while the list is empty ([now].list 0).
     */
    fun outdated(made: CatContent?, now: CatContent, auto: Boolean): Boolean =
        made != null && now.list != 0 && (made.list != now.list || auto && (made.genres != now.genres || made.colls != now.colls))

    /** T-732: time without a key before the page changes. An empty page ([first]) has nothing that could move under the cursor. */
    fun quietMs(first: Boolean): Long = if (first) CalmLogic.QUIET_MS else CalmLogic.HOME_QUIET_MS

    /** T-732: may the page change now? [sinceMs] = since its last rebuild, null = none yet; [busy] = a playlist loads or the cursor is on a poster. */
    fun mayRebuild(first: Boolean, sinceMs: Long?, calm: Boolean, busy: Boolean): Boolean =
        calm && !busy && (sinceMs == null || sinceMs >= if (first) FIRST_EVERY_MS else EVERY_MS)

    /** T-732: row of the category [name] after a rebuild; when it is gone, the row that took the place [at]. */
    fun follow(names: List<String>, name: String?, at: Int): Int =
        names.indexOf(name).takeIf { it >= 0 } ?: at.coerceIn(0, maxOf(names.lastIndex, 0))

    /** T-732: "New info" reads the category again: always for an automatic one, for a provider category only after a reload of the playlist. */
    fun reread(from: BrowseFrom?, list: Int): Boolean = from != null && list != 0 && (from.auto || from.list != list)

    /** T-732: the titles of an opened category now; null = it is gone. Never the other source: both can have a category of this name. */
    fun <T> titles(auto: Boolean, name: String, genres: Map<String, T>, provider: Map<String, T>): T? =
        if (auto) genres[name] else provider[name]
}

/** T-732: what a categories page was made from: step of the genre detection, step of the smart collections, the list (identity, 0 = none). */
data class CatContent(val genres: Int, val colls: Int, val list: Int)

/** T-732: where an opened title list comes from, so "New info" can read it again: area ([tab] 1 movies, 2 series), category, [list] as in [CatContent]. */
data class BrowseFrom(val tab: Int, val name: String, val auto: Boolean, val list: Int)
