package com.ipvio.stream

/**
 * "Last modified" of Xtream series (field `last_modified` of `get_series`, seconds): the provider updates it when a
 * series gets new episodes. Stored per playlist as a small text file next to the playlist ([SeriesMod]); this is the
 * pure part (file format, key, sort order). No Android imports.
 */
object SeriesModLogic {
    /** Index of "Zuletzt geändert" in the Browse sort list (`SORTS` in `BrowseScreen.kt`): the last one, so stored indexes keep their meaning. */
    const val SORT_INDEX = 9

    /** T-551: the sort a list opens with: movies have no "last modified" date, so the global default falls back to "Neu hinzugefügt", as in the categories ([CatSortLogic.effective]). */
    fun sortFor(sort: Int, hasDates: Boolean): Int = if (sort == SORT_INDEX && !hasDates) CatSortLogic.NEWEST else sort

    /** Key of one series: server address + series ID (the same ID can exist on two servers). */
    fun key(base: String, seriesId: String): String = base.trimEnd('/') + "|" + seriesId

    /** Value of `last_modified`; 0 when missing, not a number or not positive. */
    fun parse(v: String?): Long = v?.trim()?.toLongOrNull()?.takeIf { it > 0 } ?: 0L

    /** File content: first line the server address, then "seriesId<TAB>seconds" per series that has a value. */
    fun encode(base: String, entries: List<Pair<String, Long>>): String {
        val sb = StringBuilder(base.trimEnd('/')).append('\n')
        for ((id, t) in entries) if (t > 0 && id.isNotEmpty() && '\t' !in id && '\n' !in id) sb.append(id).append('\t').append(t).append('\n')
        return sb.toString()
    }

    /** Reads [encode]'s format into [into] (key → seconds). Broken lines are skipped. */
    fun decode(text: String, into: MutableMap<String, Long>) {
        val lines = text.lineSequence().iterator()
        if (!lines.hasNext()) return
        val base = lines.next().trim().takeIf { it.isNotEmpty() } ?: return
        for (l in lines) {
            val tab = l.indexOf('\t')
            if (tab <= 0) continue
            val t = parse(l.substring(tab + 1))
            if (t > 0) into[key(base, l.substring(0, tab))] = t
        }
    }

    /**
     * The date "last modified" sorts by: the stored value ([mod]), else the provider's added date of the title. Lists loaded
     * through the API carry "last_modified" as the added date (#434); the cards of the database mode have no address, so
     * [SeriesMod.of] cannot look their series ID up there (#479).
     */
    fun sortDate(mod: Long, added: Long): Long = if (mod > 0) mod else added.coerceAtLeast(0L)

    /**
     * Sort order "last modified": newest change first. Titles without a value keep the "recently added" order
     * of [RecentSortLogic.newestFirst] (provider's added date, else newest in the playlist first) behind the dated ones.
     */
    fun <T> sortNewestFirst(items: List<T>, added: (T) -> Long, modOf: (T) -> Long): List<T> {
        // T-551: the date is looked up once per title, not on every comparison
        val dated = RecentSortLogic.newestFirst(items, added).map { it to modOf(it) }
        return dated.sortedByDescending { it.second }.map { it.first }
    }

    /** "Server" part of the keys for series matched by name (playlists loaded via get.php have no series IDs). */
    const val BY_NAME = "#name"

    private val PREFIX = Regex("""^\s*[A-Za-z]{2,3}\s*[|:]\s*""")
    private val BRACKETS = Regex("""[\(\[][^\)\]]*[\)\]]""")

    /**
     * Comparable form of a series name, the same for the provider's series list and the title the app shows:
     * without language prefix ("EN | ", "EN - "), without brackets (year), only letters and digits, lower case.
     */
    fun nameKey(name: String): String {
        val t = LangTagLogic.stripDashTag(name.replace(PREFIX, "")).replace(BRACKETS, "")
        return t.lowercase().filter { it.isLetterOrDigit() }
    }

    /** Entries by name for [encode] with [BY_NAME]; the same name twice keeps the newest change. */
    fun byName(entries: List<Pair<String, Long>>): List<Pair<String, Long>> {
        val m = LinkedHashMap<String, Long>()
        for ((n, t) in entries) {
            val k = nameKey(n)
            if (k.isNotEmpty() && t > 0 && t > (m[k] ?: 0L)) m[k] = t
        }
        return m.toList()
    }
}

