package com.ipvio.stream

/**
 * T-099: the language versions of every movie and series that exists in more than one language ([LangMergeLogic.versions]),
 * for the current list. Built once per list in the background (MainActivity). Lists show one version per title
 * ([LangMergeLogic.merge]); the detail page and the language filter of Movies/Series reach the others through this index.
 */
object LangVersions {
    @Volatile private var index: Map<String, List<Item>> = emptyMap()
    @Volatile private var builtFor: List<Item>? = null

    /**
     * T-108e (E17): database mode: the versions of titles opened on a detail page, read from the database ([loadDb]); the
     * in-memory [index] only knows the window. Small (one entry per opened title), cleared with every new list.
     */
    private val dbIndex = java.util.concurrent.ConcurrentHashMap<String, List<Item>>()

    /** T-108e (E17): reads the versions of [i] from the database in the database mode (background thread); no-op otherwise. */
    fun loadDb(c: android.content.Context, i: Item) {
        if (PlaylistStore.dbKey == null || i.kind == Kind.LIVE || dbIndex.containsKey(i.mk)) return
        val cat = PlaylistStore.catalog(c) ?: return
        // T-108 (F10): a database with every language also holds the hidden ones: they are not offered
        val langs = PlaylistStore.hiddenLangs()
        val v = runCatching { cat.versions(i.mk) }.getOrNull()?.filter { it.lang !in langs } ?: return
        if (dbIndex.size > 300) dbIndex.clear()
        dbIndex[i.mk] = if (v.map { it.lang }.distinct().size > 1) v else emptyList()
    }

    /** T-227a: TMDB identity key of a title (the provider's id, T-227g adds trusted cached ids), or null. */
    private fun idKey(i: Item): String? = TitleKeyLogic.tmdbKeyOf(i.kind == Kind.SERIES, i.tmdb)

    /** Versions of [i]: by its identity key first (other titles with the same TMDB id), then by its title key (T-099). */
    private fun versionsOf(i: Item): List<Item>? =
        dbIndex[i.mk]?.takeIf { it.isNotEmpty() } ?: idKey(i)?.let { index[it] } ?: index[LangMergeLogic.normKey(i.mk)]

    /** Call off the main thread. Does nothing when the index was already built for this list object. */
    fun build(all: List<Item>) {
        if (builtFor === all) return
        dbIndex.clear()
        val vod = all.filter { it.kind != Kind.LIVE }
        val v = LangMergeLogic.versions(vod, { it.mk }, { it.lang }, ::idKey)
        if (v.isEmpty()) index = v else {
            // T-227a: titles without an id of their own are found by their title key, which points to the group they joined
            val groups = LangMergeLogic.grouper(vod, { it.mk }, ::idKey)
            val m = HashMap(v)
            for ((i, x) in vod.withIndex()) {
                if (!groups.byId[i] || idKey(x) != null) continue   // only titles that joined an id group without an id of their own
                v[groups.keys[i]]?.let { m[LangMergeLogic.normKey(x.mk)] = it }
            }
            index = m
        }
        builtFor = all
    }

    /** Languages preferred for the shown version: the app language. */
    fun pref(): List<String> = LangMergeLogic.pref(Lang.code())

    /** Merges the language versions of a list for display (one entry per title, see [LangMergeLogic.merge]). */
    fun merge(list: List<Item>): List<Item> = LangMergeLogic.merge(list, { it.mk }, { it.lang }, pref(), ::idKey)

    /**
     * T-243 follow-up (12 Dec): like [merge], but one entry per title by [key] (the title key of [TitleYearLogic], normalized
     * name and year) instead of [Item.mk]. The index of [others], [inLang] and [langsOf] still uses [Item.mk].
     */
    fun mergeByTitle(list: List<Item>, key: (Item) -> String): List<Item> = LangMergeLogic.merge(list, key, { it.lang }, pref(), ::idKey)

    /** The same title in the other languages (not [i]'s language), one entry per language. */
    fun others(i: Item): List<Item> = versionsOf(i)?.filter { it.lang != i.lang } ?: emptyList()

    /** The version of [i] in [lang], or null when there is none. */
    fun inLang(i: Item, lang: String): Item? = if (i.lang == lang) i else versionsOf(i)?.firstOrNull { it.lang == lang }

    /** Every language [i] exists in (its own when it has no other version). */
    fun langsOf(i: Item): List<String> = versionsOf(i)?.map { it.lang } ?: listOf(i.lang)
}
