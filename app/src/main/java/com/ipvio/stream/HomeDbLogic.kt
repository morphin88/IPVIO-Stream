package com.ipvio.stream

/**
 * T-108 (E19): the steps the Home data takes on the in-memory list (`buildHome` in `HomeScreen.kt`), for a part of the
 * playlist read from the database. Pure logic, no Android imports, covered by JVM tests (`HomeDbLogicTest`).
 *
 * Every step works per title group (`Item.mk`) and keeps the playlist order, so applied to *complete* groups (every entry of
 * a title in every language and quality, [Catalog.byMks]) in playlist order it gives exactly the whole list's result
 * restricted to those titles. That is how the Top lists and the trending row see the whole database: only titles with
 * metadata (Top lists) or with a trending title (trending row) can be in them, and those are read with their whole group.
 */
object HomeDbLogic {
    /**
     * The movies or series Home rows work on (`rm` / `rs` of `buildHome`): movies keep the first entry per title and language
     * ([PlaylistLogic.firstPerKey]), private categories are left out ([private]), one card per title across languages
     * ([LangMergeLogic.merge] with [pref]), and with [noAdult] no adult titles. [list] = entries already filtered as the
     * in-memory list (shown languages, parental control, broken titles, ignored categories), in playlist order.
     */
    fun rows(
        list: List<Item>, movies: Boolean, private: (List<Item>) -> List<Item>, pref: List<String>,
        noAdult: Boolean, isAdult: (Item) -> Boolean
    ): List<Item> {
        val a = if (movies) PlaylistLogic.firstPerKey(list) { it.mk + "|" + it.lang } else list
        val b = LangMergeLogic.merge(private(a), { it.mk }, { it.lang }, pref)
        return if (noAdult) b.filterNot(isAdult) else b
    }

    /**
     * The trending row: titles of [m] then [s] whose title is in [trend], once per kind and title. `Trending.norm` and
     * [LibMatch.norm] are the same function (lower case, letters and digits); [LibMatch] has no network imports, so the
     * JVM tests can use it.
     */
    fun trendOf(m: List<Item>, s: List<Item>, trend: Set<String>): List<Item> =
        if (trend.isEmpty()) emptyList() else (m.asSequence() + s.asSequence()).filter { LibMatch.norm(it.title) in trend }
            .distinctBy { it.kind.name + "|" + LibMatch.norm(it.title) }.toList()

    /**
     * Automatic genres in the database mode: the memory mode allows them up to [Classifier.MAX_TITLES] movies and series of the
     * whole list; the database mode counts the whole list ([dbTotal], the playlist's real counts), not the window.
     */
    fun genresAllowed(windowCount: Int, dbTotal: Int?, max: Int): Boolean = (dbTotal ?: windowCount) <= max
}
