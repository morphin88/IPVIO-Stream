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

    private fun versionsOf(mk: String): List<Item>? = dbIndex[mk]?.takeIf { it.isNotEmpty() } ?: index[mk]

    /** Call off the main thread. Does nothing when the index was already built for this list object. */
    fun build(all: List<Item>) {
        if (builtFor === all) return
        dbIndex.clear()
        val vod = all.filter { it.kind != Kind.LIVE }
        index = LangMergeLogic.versions(vod, { it.mk }, { it.lang })
        builtFor = all
    }

    /** Languages preferred for the shown version: the app language. */
    fun pref(): List<String> = LangMergeLogic.pref(Lang.code())

    /** Merges the language versions of a list for display (one entry per title, see [LangMergeLogic.merge]). */
    fun merge(list: List<Item>): List<Item> = LangMergeLogic.merge(list, { it.mk }, { it.lang }, pref())

    /** The same title in the other languages (not [i]'s language), one entry per language. */
    fun others(i: Item): List<Item> = versionsOf(i.mk)?.filter { it.lang != i.lang } ?: emptyList()

    /** The version of [i] in [lang], or null when there is none. */
    fun inLang(i: Item, lang: String): Item? = if (i.lang == lang) i else versionsOf(i.mk)?.firstOrNull { it.lang == lang }

    /** Every language [i] exists in (its own when it has no other version). */
    fun langsOf(i: Item): List<String> = versionsOf(i.mk)?.map { it.lang } ?: listOf(i.lang)
}
