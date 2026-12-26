package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.withContext

/**
 * T-276d: the smart collections with the titles of the playlist, for the rows on Home, Movies and Series and for the categories
 * page. Compares TMDB ids on the device; no request is made here. While the smart categories are off the result is empty and
 * nothing is read.
 */
internal object SmartCatTitles {
    /** Collection key to titles, best known first, in the order of [CollectionRules.GENERAL]; only collections with enough titles. */
    class Lists(val movies: Map<String, List<Item>>, val series: Map<String, List<Item>>) {
        fun of(kind: Kind) = if (kind == Kind.MOVIE) movies else series
        /** Home: movies and series of a collection in one row. */
        val both: Map<String, List<Item>> by lazy {
            CollectionRules.GENERAL.map { it.key }.filter { it in movies || it in series }
                .associateWith { SmartCatLogic.mix(movies[it].orEmpty(), series[it].orEmpty()) }
        }
        val isEmpty: Boolean get() = movies.isEmpty() && series.isEmpty()
    }
    val EMPTY = Lists(emptyMap(), emptyMap())

    /** Everything the result depends on besides the Home data, which is compared as an object and held weakly (T-585). */
    private data class Key(val profile: Int, val settings: Int, val fetch: Int, val noAdult: Boolean)
    private class Entry(val madeFor: SmartCatKeepLogic.MadeFor, val key: Key, val filters: List<Any?>, val lists: Lists)
    @Volatile private var last: Entry? = null

    /** T-498: what was built last and its inputs, and the titles of the database already read for it. */
    private class Built(val inputs: List<Any?>, val lists: Lists)
    private var built: Built? = null
    private class Read(val context: List<Any?>) {
        val metas = HashMap<Kind, List<Pair<String, Meta>>>()
        val titles = HashMap<Kind, SmartCatRefreshLogic.ById<Item>>()
    }
    @Volatile private var read: Read? = null

    /** Low memory: the titles read from the database are dropped; they are read again at the next change. */
    fun trim() { read = null }

    /** Movies and series of the playlist with a TMDB id, and all of them; null = not counted (database mode). */
    @Volatile var coverage: Pair<Int, Int>? = null
        private set

    private fun key(fetch: Int, noAdult: Boolean) = Key(Profiles.active, SmartCatSettings.version, fetch, noAdult)

    /** The last result when nothing changed, so a Home screen that is built again shows the rows at once. */
    fun cached(data: Any, fetch: Int, noAdult: Boolean): Lists? = last?.takeIf { it.madeFor.isFor(data) && it.key == key(fetch, noAdult) }?.lists

    /** T-498: the result shown last, as long as the settings and the filters are the same (also for a newer Home data). */
    fun latest(noAdult: Boolean): Lists? = last?.takeIf { it.filters == filters(noAdult) }?.lists

    private fun filters(noAdult: Boolean): List<Any?> = listOf(SmartCatSettings.version, ViewFilters.now(noAdult))

    /** [data]: the Home data object [movies] and [series] belong to (its rows without private and, with [noAdult], adult titles). */
    suspend fun get(ctx: Context, data: Any, movies: List<Item>, series: List<Item>, noAdult: Boolean, fetch: Int = SmartCatFetch.version): Lists {
        cached(data, fetch, noAdult)?.let { return it }
        val k = key(fetch, noAdult)
        val s = SmartCatSettings.settings(ctx)
        // Without the consent (e.g. after a restore) nothing of the smart categories is shown (T-276h)
        if (!s.mayLoad(MetaRepo.enabled())) return EMPTY
        return withContext(BgWork.io) { runCatching { build(ctx, s, data, movies, series, noAdult) }.getOrNull() }?.also { last = Entry(SmartCatKeepLogic.MadeFor(data), k, filters(noAdult), it) } ?: EMPTY
    }

    /** The titles a result is matched with: the database, or the list in memory. */
    private fun titlesNow(cat: Catalog?, movies: List<Item>, series: List<Item>): SmartCatKeepLogic.Titles =
        if (cat != null) SmartCatKeepLogic.Titles(cat) else SmartCatKeepLogic.Titles(System.identityHashCode(PlaylistStore.channels), stamp(movies), stamp(series))

    /** T-585: a hub matched with another list is never shown again; its titles go, also when that hub is not opened any more. */
    private fun dropOldHubs(data: Any, now: SmartCatKeepLogic.Titles) {
        lastHub.entries.removeAll { (_, e) -> SmartCatKeepLogic.outdated(e.madeFor.isFor(data), e.inputs.firstOrNull() as? SmartCatKeepLogic.Titles, now) }
    }

    /** A stamp of the titles in memory: the same titles give the same stamp, also when the Home data was built again. */
    private fun stamp(list: List<Item>): Long = list.fold(list.size.toLong()) { h, i -> 31 * h + i.id.hashCode() }

    /**
     * T-498: nothing is matched again (and no diagnostics line is written) while the titles, the filters, the metadata and the
     * ids of the shown collections are the same. In the database mode the titles of an id are read from the database once.
     */
    @Synchronized
    private fun build(ctx: Context, s: SmartCatPrefsLogic.Settings, data: Any, movies: List<Item>, series: List<Item>, noAdult: Boolean): Lists {
        val t0 = SpeedLog.now()
        val colls = CollectionRules.GENERAL.filter { s.collOn(it.key) }
        val store = SmartCatStore.get(ctx)
        val marks = SmartCatSettings.marks(ctx)   // T-276h
        val cat = if (PlaylistStore.dbKey != null) PlaylistStore.catalogNow() else null
        val known = if (cat != null) MetaRepo.knownKeys() else emptySet()
        val titlesNow = titlesNow(cat, movies, series)
        dropOldHubs(data, titlesNow)
        val context = listOf(titlesNow, ViewFilters.now(noAdult), known.size, Classifier.version, MetaRepo.indexReady)
        val kept = read?.takeIf { it.context == context } ?: Read(context).also { read = it }

        /** What one kind needs: the metadata, the ids of every collection and the marks by hand. */
        class Wanted(val metas: List<Pair<String, Meta>>, val ranked: Map<String, List<Int>>, val added: Map<String, Set<String>>, val removed: Map<String, Set<String>>)
        fun wanted(kind: Kind, memory: List<Item>): Wanted {
            val isTv = kind == Kind.SERIES
            val prefix = kind.name + "|"
            val metas = kept.metas.getOrPut(kind) {
                (if (cat != null) known.filter { it.startsWith(prefix) } else memory.map { it.mk })
                    .mapNotNull { k -> MetaRepo.cachedKey(k)?.takeIf { it.tmdbId > 0 }?.let { k to it } }
            }
            val ranked = LinkedHashMap<String, List<Int>>()
            for (c in colls) {
                val rule = c.rule(isTv) ?: continue
                ranked[c.key] = if (c.local) SmartCatLogic.localIds(metas, rule, { it.second.tmdbId }, { it.second.genreIds }, { it.second.votes })
                    else store.ids(c.list, isTv)
            }
            // T-276h: titles added by hand to a collection that exists for this type
            val added = colls.filter { it.rule(isTv) != null }
                .associate { it.key to SmartCatPrefsLogic.marked(marks, it.key, SmartCatLogic.Mark.IN).filter { k -> k.startsWith(prefix) }.toSet() }
            val removed = colls.associate { it.key to SmartCatPrefsLogic.marked(marks, it.key, SmartCatLogic.Mark.OUT) }
            return Wanted(metas, ranked, added, removed)
        }
        val wm = wanted(Kind.MOVIE, movies)
        val wt = wanted(Kind.SERIES, series)
        val inputs = listOf(context, colls.map { it.key }, wm.ranked, wm.added, wm.removed, wt.ranked, wt.added, wt.removed)
        built?.takeIf { it.inputs == inputs }?.let { return it.lists }
        var withId = 0

        fun of(kind: Kind, memory: List<Item>, w: Wanted): Map<String, List<Item>> {
            val isTv = kind == Kind.SERIES
            val wanted = HashSet<Int>()
            w.ranked.values.forEach { wanted.addAll(it) }
            val addedAll = w.added.values.flatten().toSet()
            if (wanted.isEmpty() && addedAll.isEmpty()) return emptyMap()
            val byTmdb = HashMap<Int, ArrayList<Item>>()
            val byKey = HashMap<String, Item>()
            fun take(i: Item) {
                if (i.mk in addedAll) byKey[i.mk] = i
                val id = idOf(i)
                if (id <= 0) return
                withId++
                if (id in wanted) byTmdb.getOrPut(id) { ArrayList(1) }.add(i)
            }
            if (cat == null) memory.forEach { take(it) } else {
                // Database mode: memory holds only a part of the playlist, so the titles with these ids are read from the database
                val found = kept.titles.getOrPut(kind) { SmartCatRefreshLogic.ById() }.get(wanted) { ids ->
                    val mks = HashSet<String>(cat.mksByTmdb(ids, kind))
                    w.metas.forEach { (k, m) -> if (m.tmdbId in ids) mks.add(k) }
                    fromDb(cat, mks, kind, noAdult).groupBy { idOf(it) }
                }
                // T-276i: the general collections are part of Movies and Series
                found.values.forEach { l -> HubHide.filter(l).forEach { take(it) } }
                if (addedAll.isNotEmpty()) HubHide.filter(fromDb(cat, addedAll, kind, noAdult)).forEach { if (it.mk in addedAll) byKey[it.mk] = it }
            }
            val out = LinkedHashMap<String, List<Item>>()
            for (c in colls) {
                if (c.rule(isTv) == null) continue
                val auto = SmartCatLogic.titles(w.ranked[c.key].orEmpty(), byTmdb) { it.mk }
                val l = SmartCatLogic.marked(auto, w.added[c.key].orEmpty().mapNotNull { byKey[it] }, w.removed[c.key].orEmpty()) { it.mk }
                if (SmartCatLogic.shown(l.size)) out[c.key] = l
            }
            return out
        }

        val m = of(Kind.MOVIE, movies, wm)
        val t = of(Kind.SERIES, series, wt)
        coverage = if (cat == null && withId > 0) withId to movies.size + series.size else null   // 0: nothing was compared yet
        runCatching { Diag.note("Smart categories: ${m.size} with movies, ${t.size} with series, matched in ${SpeedLog.now() - t0} ms") }
        // The same titles in the same rows: the same object, so nothing on screen is drawn again
        val previous = built?.lists?.takeIf { same(it.movies, m) && same(it.series, t) }
        return (previous ?: Lists(m, t)).also { built = Built(inputs, it) }
    }

    private fun same(a: Map<String, List<Item>>, b: Map<String, List<Item>>): Boolean =
        a.keys.toList() == b.keys.toList() && a.all { (k, l) -> val o = b.getValue(k); l.size == o.size && l.indices.all { l[it] === o[it] } }

    /** The titles [mks] of the database as the lists in memory hold them: without private and, with [noAdult], adult titles. */
    private fun fromDb(cat: Catalog, mks: Collection<String>, kind: Kind, noAdult: Boolean): List<Item> {
        val rows = HomeDbLogic.rows(cat.byMks(mks).filter(PlaylistStore.shownFilter()).filter { it.kind == kind }, kind == Kind.MOVIE,
            { PrivateCats.filter(it) }, LangVersions.pref(), noAdult) { ParentalLogic.isAdult(it.group, it.title) }
        return LangVersions.merge(rows)
    }

    private fun idOf(i: Item): Int = if (i.tmdb > 0) i.tmdb else MetaRepo.cached(i)?.tmdbId?.coerceAtLeast(0) ?: 0

    private fun isAnime(m: Meta?, inList: Boolean): Boolean =
        AnimeHubLogic.isAnime(m?.genreIds.orEmpty(), m?.lang, m?.countries.orEmpty(), inList)

    /** T-276f/g: the titles of a hub and its categories (collection key to titles, best known first), movies and series apart. */
    class Hub(
        val movies: List<Item>, val series: List<Item>, val movieColls: Map<String, List<Item>>, val seriesColls: Map<String, List<Item>>,
        private val other: (Item) -> Boolean
    ) {
        private val keys: Set<String> = HashSet<String>().also { s -> movies.forEach { s.add(it.mk) }; series.forEach { s.add(it.mk) } }
        /** Is [i] a title of this hub? Also for a title of the history that is not one of the lists (another language version). */
        fun has(i: Item): Boolean = i.kind != Kind.LIVE && (i.mk in keys || other(i))
    }
    private val NO_HUB = Hub(emptyList(), emptyList(), emptyMap(), emptyMap()) { false }

    /** [extra]: what only one hub depends on (the Kids hub: country and age ratings). */
    private class HubEntry(val madeFor: SmartCatKeepLogic.MadeFor, val key: Key, val extra: String, val indexReady: Boolean, val inputs: List<Any?>, val hub: Hub)
    private val lastHub = java.util.concurrent.ConcurrentHashMap<Int, HubEntry>()

    private fun extra(id: Int): String = if (id == MenuLogic.KIDS) SmartCatFetch.country() + "|" + SmartCatFetch.ageVersion else ""

    private fun on(s: SmartCatPrefsLogic.Settings, id: Int): Boolean =
        if (id == MenuLogic.KIDS) s.kidsHub(MetaRepo.enabled()) else s.animeHub(MetaRepo.enabled())

    /** T-498: was the kept hub built with the present settings and filters? Then it may wait while nobody sees it. */
    fun hubCurrent(id: Int, noAdult: Boolean): Boolean = lastHub[id]?.inputs?.getOrNull(1) == filters(noAdult)

    fun cachedHub(id: Int, data: Any, fetch: Int, noAdult: Boolean): Hub? = lastHub[id]?.takeIf {
        it.madeFor.isFor(data) && it.key == key(fetch, noAdult) && it.extra == extra(id) && it.indexReady == MetaRepo.indexReady
    }?.hub

    /** The hub of the menu id [id]; null while it is off. The other arguments are those of [get]. */
    suspend fun hub(ctx: Context, id: Int, data: Any, movies: List<Item>, series: List<Item>, noAdult: Boolean, fetch: Int = SmartCatFetch.version): Hub? {
        cachedHub(id, data, fetch, noAdult)?.let { return it }
        val k = key(fetch, noAdult)
        val e = extra(id)
        val indexReady = MetaRepo.indexReady
        val s = SmartCatSettings.settings(ctx)
        if (!on(s, id)) return null
        var inputs: List<Any?> = emptyList()
        val built = withContext(BgWork.io) {
            runCatching {
                inputs = hubInputs(ctx, s, id, movies, series, noAdult)
                // T-498: the same inputs as last time: the hub stays, nothing is matched and no line is written
                lastHub[id]?.takeIf { it.inputs == inputs }?.hub
                    ?: if (id == MenuLogic.KIDS) buildKids(ctx, s, movies, series, noAdult) else buildAnime(ctx, s, movies, series, noAdult)
            }.onFailure { Diag.note("Hub $id: matching failed (${it.javaClass.simpleName})") }.getOrNull()
        }
        // A failure shows an empty page instead of a skeleton for ever; it is not kept, so the next visit tries again
        return built?.also { lastHub[id] = HubEntry(SmartCatKeepLogic.MadeFor(data), k, e, indexReady, inputs, it) } ?: NO_HUB
    }

    /** Everything [buildAnime] or [buildKids] reads. */
    private fun hubInputs(ctx: Context, s: SmartCatPrefsLogic.Settings, id: Int, movies: List<Item>, series: List<Item>, noAdult: Boolean): List<Any?> {
        val kids = id == MenuLogic.KIDS
        val store = SmartCatStore.get(ctx)
        val cat = if (PlaylistStore.dbKey != null) PlaylistStore.catalogNow() else null
        val titles = titlesNow(cat, movies, series)
        val colls = (if (kids) CollectionRules.KIDS else CollectionRules.ANIME).filter { s.collOn(it.key) }
        val names = colls.filter { !it.local }.map { it.list }.toMutableList()
        names.add(CollectionRules.ANIME_LIST)
        if (kids) names.add(CollectionRules.ADULT_ANIMATION_LIST)
        val country = if (kids) SmartCatFetch.country() else ""
        return listOf(
            titles, filters(noAdult), if (cat != null) MetaRepo.knownKeys().size else 0, Classifier.version, MetaRepo.indexReady,
            colls.map { it.key }, listOf(false, true).map { tv -> names.map { store.ids(it, tv) } }, SmartCatSettings.marks(ctx), country,
            if (kids) listOf(false, true).map { store.ages(it, country) } else null,
            if (kids) store.states().filter { it.key == CollectionRules.ADULT_ANIMATION_LIST && it.pagesDone > 0 }.map { it.isTv }.toSet() else null
        )
    }

    private fun buildAnime(ctx: Context, s: SmartCatPrefsLogic.Settings, movies: List<Item>, series: List<Item>, noAdult: Boolean): Hub {
        val t0 = SpeedLog.now()
        val store = SmartCatStore.get(ctx)
        val cat = if (PlaylistStore.dbKey != null) PlaylistStore.catalogNow() else null
        val known = if (cat != null) MetaRepo.knownKeys() else emptySet()
        val colls = CollectionRules.ANIME.filter { s.collOn(it.key) }
        val marks = SmartCatSettings.marks(ctx)
        val inn = SmartCatPrefsLogic.marked(marks, SmartCatPrefsLogic.T_ANIME, SmartCatLogic.Mark.IN)
        val out_ = SmartCatPrefsLogic.marked(marks, SmartCatPrefsLogic.T_ANIME, SmartCatLogic.Mark.OUT)

        fun of(kind: Kind, memory: List<Item>): Triple<List<Item>, Map<String, List<Item>>, Set<Int>> {
            val isTv = kind == Kind.SERIES
            val list = store.ids(CollectionRules.ANIME_LIST, isTv).toHashSet()
            val titles = if (cat == null) memory else {
                val mks = HashSet<String>(cat.mksByTmdb(list, kind))
                val prefix = kind.name + "|"
                for (k in known) if (k.startsWith(prefix)) MetaRepo.cachedKey(k)?.let { if (isAnime(it, it.tmdbId in list)) mks.add(k) }
                inn.forEach { if (it.startsWith(prefix)) mks.add(it) }
                fromDb(cat, mks, kind, noAdult)
            }
            // T-276h: a removed title also takes its other language versions with it
            val outIds = titles.filter { it.mk in out_ }.mapTo(HashSet()) { idOf(it) }.also { it.remove(0) }
            val anime = ArrayList<Item>()
            val metas = ArrayList<Pair<Int, Meta>>()
            val byTmdb = HashMap<Int, ArrayList<Item>>()
            for (i in titles) {
                val id = idOf(i)
                val m = MetaRepo.cached(i)
                if (i.mk in out_ || id in outIds) continue
                if (i.mk !in inn && !isAnime(m, id > 0 && id in list)) continue
                anime.add(i)
                if (id <= 0) continue
                byTmdb.getOrPut(id) { ArrayList(1) }.add(i)
                if (m != null) metas.add(id to m)
            }
            val out = LinkedHashMap<String, List<Item>>()
            for (c in colls) {
                val rule = c.rule(isTv) ?: continue
                val ids = if (c.local) SmartCatLogic.localIds(metas, rule, { it.first }, { it.second.genreIds }, { it.second.votes })
                    else store.ids(c.list, isTv)
                SmartCatLogic.titles(ids, byTmdb) { it.mk }.let { if (it.isNotEmpty()) out[c.key] = it }
            }
            return Triple(anime, out, list)
        }

        val m = of(Kind.MOVIE, movies)
        val t = of(Kind.SERIES, series)
        runCatching { Diag.note("Anime hub: ${m.first.size} movies, ${t.first.size} series, matched in ${SpeedLog.now() - t0} ms") }
        val movieList = m.third
        val seriesList = t.third
        return Hub(m.first, t.first, m.second, t.second) { i ->
            i.mk !in out_ && isAnime(MetaRepo.cached(i), idOf(i).let { it > 0 && it in if (i.kind == Kind.SERIES) seriesList else movieList })
        }
    }

    /**
     * T-276g: the Kids hub. A title is in it only with a TMDB id, a genre of the rule and a stored rating within the setting
     * ([KidsHubLogic.allows]). Adult titles are out whatever the parental setting says. Genres, id and rating are those of the
     * same TMDB record (the one the genre detection found).
     */
    private fun buildKids(ctx: Context, s: SmartCatPrefsLogic.Settings, movies: List<Item>, series: List<Item>, noAdult: Boolean): Hub {
        val t0 = SpeedLog.now()
        val store = SmartCatStore.get(ctx)
        val cat = if (PlaylistStore.dbKey != null) PlaylistStore.catalogNow() else null
        val known = if (cat != null) MetaRepo.knownKeys() else emptySet()
        val country = SmartCatFetch.country()
        val colls = CollectionRules.KIDS.filter { s.collOn(it.key) }
        val marks = SmartCatSettings.marks(ctx)
        val inn = SmartCatPrefsLogic.marked(marks, SmartCatPrefsLogic.T_KIDS, SmartCatLogic.Mark.IN)
        val out_ = SmartCatPrefsLogic.marked(marks, SmartCatPrefsLogic.T_KIDS, SmartCatLogic.Mark.OUT)
        val loaded = store.states().filter { it.key == CollectionRules.ADULT_ANIMATION_LIST && it.pagesDone > 0 }.map { it.isTv }.toSet()

        fun of(kind: Kind, memory: List<Item>): Triple<List<Item>, Map<String, List<Item>>, Set<Int>> {
            val isTv = kind == Kind.SERIES
            val ages = store.ages(isTv, country)
            val adultAnim = store.ids(CollectionRules.ADULT_ANIMATION_LIST, isTv).toHashSet()
            val anime = store.ids(CollectionRules.ANIME_LIST, isTv).toHashSet()
            fun allowed(i: Item, m: Meta?): Boolean = m != null && m.tmdbId > 0 && KidsHubLogic.allows(
                m.genreIds, ages[m.tmdbId], s.kidsAge, s.kidsUnrated,
                m.tmdbId in adultAnim || i.tmdb in adultAnim || ParentalLogic.isAdult(i.group, i.title), isTv in loaded
            )
            val titles = if (cat == null) memory else {
                val prefix = kind.name + "|"
                val mks = HashSet<String>()
                val ids = HashSet<Int>()
                for (k in known) if (k.startsWith(prefix)) MetaRepo.cachedKey(k)?.let {
                    if (it.tmdbId > 0 && KidsHubLogic.allows(it.genreIds, ages[it.tmdbId], s.kidsAge, s.kidsUnrated, it.tmdbId in adultAnim, isTv in loaded)) {
                        mks.add(k); ids.add(it.tmdbId)
                    }
                }
                mks.addAll(cat.mksByTmdb(ids, kind))
                inn.forEach { if (it.startsWith(prefix)) mks.add(it) }
                fromDb(cat, mks, kind, noAdult)
            }
            val outIds = titles.filter { it.mk in out_ }.mapTo(HashSet()) { MetaRepo.cached(it)?.tmdbId ?: 0 }.also { it.remove(0) }
            val kids = ArrayList<Item>()
            val metas = ArrayList<Pair<Int, Meta>>()
            val byTmdb = HashMap<Int, ArrayList<Item>>()
            for (i in titles) {
                val m = MetaRepo.cached(i)
                if (i.mk in out_ || (m != null && m.tmdbId in outIds)) continue
                // T-276h: added by hand wins over genre and age; adult titles stay out all the same
                if (!allowed(i, m) && !(i.mk in inn && !ParentalLogic.isAdult(i.group, i.title))) continue
                kids.add(i)
                if (m == null || m.tmdbId <= 0) continue
                byTmdb.getOrPut(m.tmdbId) { ArrayList(1) }.add(i)
                metas.add(m.tmdbId to m)
            }
            val out = LinkedHashMap<String, List<Item>>()
            for (c in colls) {
                val rule = c.rule(isTv) ?: continue
                val pool = if (c.animeOnly) metas.filter { isAnime(it.second, it.first in anime) } else metas
                val ids = if (c.local) SmartCatLogic.localIds(pool, rule, { it.first }, { it.second.genreIds }, { it.second.votes })
                    else store.ids(c.list, isTv)
                SmartCatLogic.titles(ids, byTmdb) { it.mk }.let { if (it.isNotEmpty()) out[c.key] = it }
            }
            return Triple(kids, out, byTmdb.keys.toHashSet())
        }

        val m = of(Kind.MOVIE, movies)
        val t = of(Kind.SERIES, series)
        runCatching { Diag.note("Kids hub: ${m.first.size} movies, ${t.first.size} series, matched in ${SpeedLog.now() - t0} ms") }
        val movieIds = m.third
        val seriesIds = t.third
        return Hub(m.first, t.first, m.second, t.second) { i ->
            val id = MetaRepo.cached(i)?.tmdbId ?: 0
            i.mk !in out_ && id > 0 && id in (if (i.kind == Kind.SERIES) seriesIds else movieIds) && !ParentalLogic.isAdult(i.group, i.title)
        }
    }

    /** Named rows of today: another part of the collections every day, all of them when there are at most [n]. */
    fun today(lists: Map<String, List<Item>>, n: Int, now: Long = System.currentTimeMillis()): List<Pair<String, List<Item>>> {
        val day = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
        return SmartCatLogic.dailyRows(lists.keys.toList(), day, n).map { SmartCatTexts.name(it) to lists.getValue(it) }
    }
}
