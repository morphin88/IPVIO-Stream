package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * T-099: the language versions of every movie and series that exists in more than one language ([LangMergeLogic.versions]),
 * for the current list. Built once per list in the background (MainActivity). Lists show one version per title
 * ([LangMergeLogic.merge]); the detail page and the language filter of Movies/Series reach the others through this index.
 */
object LangVersions {
    // T-569: the list itself is not held, only its titles with several versions
    private val none: Map<String, List<Item>> = HashMap()   // T-553: an object of its own, so an index without any versions counts as built
    private val built = ListIndex<Item, Map<String, List<Item>>>(none)
    private val index: Map<String, List<Item>> get() = built.value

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

    /**
     * T-356: versions found on a Stalker portal after the first load ([StalkerFind]), by title key. Kept apart from [index]
     * because the database mode reads versions from the database, which does not hold titles added later.
     */
    private val found = java.util.concurrent.ConcurrentHashMap<String, List<Item>>()

    /** T-356: raised when versions were found on the portal, so open detail pages read their versions again. */
    var foundTick by mutableIntStateOf(0)
        private set

    /** T-356: remembers titles found on the portal as versions of the titles with the same key. */
    fun addFound(items: List<Item>) {
        if (items.isEmpty()) return
        for ((k, l) in items.groupBy { LangMergeLogic.normKey(it.mk) }) found.merge(k, l) { a, b -> (a + b).distinctBy { it.id } }
        foundTick++
    }

    /** T-358: ids of the titles found on the portal after the first load (not in the database). */
    fun foundIds(): Set<String> = found.values.flatMapTo(HashSet()) { l -> l.map { it.id } }

    /** T-356: new list: forget the titles found on the portal and the versions picked by hand. */
    fun clearFound() { found.clear(); chosen.clear() }

    /** T-356: series versions the user picked by hand in this session (item ids): they are never switched. */
    private val chosen: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** T-356: the user picked [i] by hand (the language choice of the series page). */
    fun choose(i: Item) { chosen.add(i.id) }

    /**
     * T-356: the version a series page shows instead of [i]: the one in the first preferred language, when [i] is in
     * another language and was not picked by hand. Episode progress does not keep a version: a series started in the
     * wrong language because of the bug this fixes would otherwise stay in it. Null keeps [i].
     */
    fun preferredSeries(i: Item): Item? {
        if (i.kind != Kind.SERIES) return null
        val vs = versionsOf(i) ?: return null
        val lang = LangMergeLogic.preferredVersionLang(i.lang, vs.map { it.lang }, pref(), i.id in chosen) ?: return null
        return vs.firstOrNull { it.lang == lang && it.kind == Kind.SERIES }
    }

    /** Versions of [i]: by its identity key first (other titles with the same TMDB id), then by its title key (T-099). */
    private fun versionsOf(i: Item): List<Item>? {
        val base = dbIndex[i.mk]?.takeIf { it.isNotEmpty() } ?: idKey(i)?.let { index[it] } ?: index[LangMergeLogic.normKey(i.mk)]
        val f = found[LangMergeLogic.normKey(i.mk)] ?: return base
        // T-356: one entry per language, the known versions first
        val all = ((base ?: listOf(i)) + f.filter { it.kind == i.kind }).distinctBy { it.lang }
        return if (all.size > 1) all else base
    }

    /** T-553: an index is there. An open title list counts its language choices again when it arrives. */
    var ready by mutableStateOf(false)
        private set

    @Synchronized private fun noteReady() { ready = built.value !== none }

    /** T-553: one build at a time: a list that needs the index now waits for a build that already runs. */
    private val buildLock = Any()

    /**
     * T-553: builds the index now when there is none yet. After the start it is built last, behind Home, search and the genres;
     * a language filter would leave out every title whose shown version is in another language until then. Off the main thread.
     */
    fun ensure() {
        if (built.value !== none) return
        val all = PlaylistStore.channels
        if (all.isNotEmpty()) runCatching { build(all) }
    }

    /** Call off the main thread. Does nothing when the index was already built for this list object. */
    fun build(all: List<Item>) = synchronized(buildLock) { buildNow(all) }

    private fun buildNow(all: List<Item>) {
        if (built.isFor(all)) return
        val url = PlaylistStore.shownUrl
        runCatching { ScreenCaches.dropOld(all) }   // T-569: once per new list, in the background
        dbIndex.clear()
        val vod = all.filter { it.kind != Kind.LIVE }
        val v = LangMergeLogic.versions(vod, { it.mk }, { it.lang }, ::idKey)
        val next = if (v.isEmpty()) v else {
            // T-227a: titles without an id of their own are found by their title key, which points to the group they joined
            val groups = LangMergeLogic.grouper(vod, { it.mk }, ::idKey)
            val m = HashMap(v)
            for ((i, x) in vod.withIndex()) {
                if (!groups.byId[i] || idKey(x) != null) continue   // only titles that joined an id group without an id of their own
                v[groups.keys[i]]?.let { m[LangMergeLogic.normKey(x.mk)] = it }
            }
            m
        }
        built.set(all, url, next)
        dropOther()   // the playlist was deleted or changed meanwhile (also sets [ready])
    }

    /**
     * T-569: frees the index of a playlist that is no longer shown. A new list of the same playlist keeps the old index until its
     * own is ready: an open page and the language filter still find the versions.
     */
    fun dropOther() { built.dropUnlessOf(PlaylistStore.shownUrl, empty = PlaylistStore.unfilteredChannels().isEmpty()); noteReady() }

    /** T-569: a reload in the database mode took the movies and series out of memory: their index goes too, unless it is the one of [shown]. */
    fun dropUnlessFor(shown: List<Item>) { built.dropUnlessFor(shown); noteReady() }

    /** Languages preferred for the shown version: audio language, second audio language, app language (T-356). */
    fun pref(): List<String> = LangMergeLogic.pref(AppSettings.audioLang, AppSettings.audioLang2, Lang.code())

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
