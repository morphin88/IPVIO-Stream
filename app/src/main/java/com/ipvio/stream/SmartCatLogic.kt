package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Genre as G

/**
 * T-276a: decisions of the smart categories: what is anime, what belongs into the Kids hub, marks by hand, which titles of
 * the playlist are in a collection, and which TMDB page is loaded next. Pure logic, no Android imports, covered by
 * `SmartCatLogicTest`. Used by `SmartCatTitles.kt` and the loader (`SmartCatFetch.kt`). The collections themselves are in
 * [CollectionRules].
 */
object SmartCatLogic {

    // ---- Anime ----

    /**
     * Anime = Animation genre and one of: original language Japanese, Japan as the only country, on TMDB's list for the
     * keyword "anime" ([inAnimeList]). Japan next to other countries is not enough: Western cartoons drawn in Japan have that too.
     * Live action is never anime.
     */
    fun isAnime(genres: Collection<Int>, lang: String?, countries: Collection<String>, inAnimeList: Boolean): Boolean {
        if (G.ANIMATION !in genres) return false
        return inAnimeList || lang == "ja" || (countries.isNotEmpty() && countries.all { it == "JP" })
    }

    // ---- Kids ----

    /** Steps of the age setting of the Kids hub. */
    val AGE_STEPS: List<Int> = listOf(0, 6, 12, 16)
    const val AGE_DEFAULT = 6
    private const val AGE_ADULT = 18

    private val US = mapOf(
        "G" to 0, "TV-G" to 0, "TV-Y" to 0, "PG" to 6, "TV-Y7" to 6, "TV-Y7-FV" to 6, "PG-13" to 12, "TV-PG" to 12,
        "R" to 16, "TV-14" to 16, "NC-17" to 18, "TV-MA" to 18
    )
    private val LETTERS = mapOf("GB" to mapOf("U" to 0, "PG" to 6), "FR" to mapOf("U" to 0, "TP" to 0))

    /** The next step that is at least [n], so a rating between two steps counts as the stricter one ("7" = 12). */
    private fun stepUp(n: Int): Int = AGE_STEPS.firstOrNull { it >= n } ?: AGE_ADULT

    /** Age of one certification, null when it is unknown or not a rating ("NR"). */
    fun ageOf(country: String, cert: String?): Int? {
        val c = cert?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return null
        if (country == "US") return US[c]
        LETTERS[country]?.get(c)?.let { return it }
        // "12", "12A", "16+", "-12", "FSK 12"; anything else is unknown
        val n = NUMBER.matchEntire(c)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return if (n in 0..21) stepUp(n) else null
    }
    private val NUMBER = Regex("""(?:FSK\s*|-)?(\d{1,2})[A+]?""")

    /** Age from the ratings per country: the user's own [country] first, then the US one; null = no usable rating. */
    fun age(byCountry: Map<String, String>, country: String): Int? =
        ageOf(country, byCountry[country]) ?: ageOf("US", byCountry["US"])

    /** Could the title be in the Kids hub at all? Only for these titles an age rating is asked for. */
    fun kidsCandidate(genres: Collection<Int>): Boolean =
        genres.any { it == G.TV_KIDS || it == G.FAMILY || it == G.ANIMATION } && G.HORROR !in genres

    /**
     * Kids hub: a candidate whose [age] is within [limit]. No rating ([age] null) = out, unless the user switched on
     * [showUnrated]. [blocked]: adult by category or title (`ParentalLogic.isAdult`) or on TMDB's "adult animation" list.
     */
    fun isKids(genres: Collection<Int>, age: Int?, limit: Int, showUnrated: Boolean, blocked: Boolean): Boolean =
        !blocked && kidsCandidate(genres) && (if (age == null) showUnrated else age <= limit)

    // ---- Marks by hand ----

    /** Mark of one title for one hub or collection. [code] is stored (never change it). */
    enum class Mark(val code: Int) {
        AUTO(0), IN(1), OUT(2);
        companion object { fun of(code: Int): Mark = values().firstOrNull { it.code == code } ?: AUTO }
    }

    /** A mark by hand always wins over the rule. */
    fun effective(auto: Boolean, mark: Mark): Boolean = when (mark) { Mark.AUTO -> auto; Mark.IN -> true; Mark.OUT -> false }

    /** T-276h: the titles of a rule with the marks by hand: without [removed], with [added] at the end. Each title key once. */
    fun <T> marked(auto: List<T>, added: List<T>, removed: Set<String>, keyOf: (T) -> String): List<T> {
        if (added.isEmpty() && removed.isEmpty()) return auto
        val seen = HashSet<String>(removed)
        return (auto + added).filter { seen.add(keyOf(it)) }
    }

    // ---- Titles of a collection ----

    /** A collection with fewer titles in the playlist is not shown. */
    const val MIN_TITLES = 8
    fun shown(count: Int): Boolean = count >= MIN_TITLES

    /**
     * The playlist titles of a TMDB list, best known first, each title once. [ranked]: TMDB ids of **one** type (movies and
     * series share numbers); [byTmdb]: playlist titles of the same type; [keyOf]: same key = same title (other quality or language).
     */
    fun <T> titles(ranked: List<Int>, byTmdb: Map<Int, List<T>>, keyOf: (T) -> String): List<T> {
        val seen = HashSet<String>()
        val out = ArrayList<T>()
        for (id in ranked) for (t in byTmdb[id].orEmpty()) if (seen.add(keyOf(t))) out.add(t)
        return out
    }

    /**
     * T-276d: the list of a collection that is decided on the device ([CollectionRules.Coll.local]): TMDB ids of the titles whose
     * genres fit [rule], most votes first, as long as a TMDB list can get. A title without a TMDB id is left out.
     */
    fun <M> localIds(metas: List<M>, rule: CollectionRules.Rule, idOf: (M) -> Int, genresOf: (M) -> Collection<Int>, votesOf: (M) -> Int): List<Int> =
        metas.filter { idOf(it) > 0 && CollectionRules.genresFit(rule, genresOf(it)) }.sortedByDescending(votesOf)
            .map(idOf).distinct().take(LIST_MAX)

    /** One row with movies and series: in turns, then the rest of the longer list. */
    fun <T> mix(a: List<T>, b: List<T>): List<T> {
        val out = ArrayList<T>(a.size + b.size)
        for (i in 0 until maxOf(a.size, b.size)) { a.getOrNull(i)?.let(out::add); b.getOrNull(i)?.let(out::add) }
        return out
    }

    /** Collections of the Home rows on [epochDay]: another set every day, every collection gets its turn. */
    fun dailyRows(keys: List<String>, epochDay: Long, n: Int = 5): List<String> {
        if (keys.size <= n) return keys
        val start = Math.floorMod(epochDay * n, keys.size.toLong()).toInt()
        return List(n) { keys[(start + it) % keys.size] }
    }

    // ---- Loading the lists ----

    /** Pages of the first round, so that every collection has titles soon, and of a complete list (20 titles per page). */
    const val FIRST_PAGES = 5
    const val MAX_PAGES = 25
    const val REFRESH_MS = 30L * 24 * 3600 * 1000

    /** Most titles of one list: [MAX_PAGES] pages of 20. */
    const val LIST_MAX = MAX_PAGES * 20

    /** Stored state of one list. [totalPages] null = not known yet; [fetchedAt] = time of the last loaded page. */
    data class ListState(
        val key: String, val isTv: Boolean, val version: Int, val pagesDone: Int = 0, val totalPages: Int? = null, val fetchedAt: Long = 0L
    )

    /** The next request. [restart] = the list is loaded anew: replace the old titles only after the first page has arrived. */
    data class Step(val key: String, val isTv: Boolean, val page: Int, val restart: Boolean)

    /** A list with zero titles is complete after its first (empty) page. */
    private fun complete(s: ListState): Boolean =
        s.totalPages != null && s.pagesDone >= s.totalPages.coerceIn(1, MAX_PAGES)

    /** False after a rule change or when a complete list is older than [REFRESH_MS]: the list starts again at page 1. */
    private fun valid(s: ListState, version: Int, now: Long): Boolean =
        s.version == version && !(complete(s) && now - s.fetchedAt >= REFRESH_MS)

    /**
     * What to load next, null = everything is there. First the [FIRST_PAGES] pages of every list, then the rest. A failed
     * request must not change the stored state, so it comes up again. [skip]: lists (key, series?) TMDB cannot answer for good;
     * they are left out of this pass.
     *
     * [beforeAges] (T-661): only what the age ratings of the Kids hub wait for: the first round of every list and all pages of
     * the "adult animation" list, which keeps titles out of the hub. null = the ratings can be asked now.
     */
    fun next(
        states: Collection<ListState>, now: Long, lists: List<CollectionRules.Coll> = CollectionRules.LISTS, skip: Set<Pair<String, Boolean>> = emptySet(),
        beforeAges: Boolean = false
    ): Step? {
        val byKey = states.associateBy { it.key to it.isTv }
        for (limit in listOf(FIRST_PAGES, MAX_PAGES)) for (c in lists) for (isTv in listOf(false, true)) {
            if (c.rule(isTv) == null || (c.key to isTv) in skip) continue
            if (beforeAges && limit == MAX_PAGES && c.key != CollectionRules.ADULT_ANIMATION_LIST) continue
            val old = byKey[c.key to isTv]
            val s = old?.takeIf { valid(it, c.version, now) }
            if (s != null && (complete(s) || s.pagesDone >= limit)) continue
            return Step(c.key, isTv, (s?.pagesDone ?: 0) + 1, restart = s == null && old != null)
        }
        return null
    }

    /** For the settings page: lists that can be used (first round loaded, or complete) and all lists. */
    fun progress(states: Collection<ListState>, lists: List<CollectionRules.Coll>): Pair<Int, Int> {
        val byKey = states.associateBy { it.key to it.isTv }
        val all = lists.flatMap { c -> listOf(false, true).filter { c.rule(it) != null }.map { c to it } }
        val ready = all.count { (c, tv) -> byKey[c.key to tv]?.let { it.version == c.version && (complete(it) || it.pagesDone >= FIRST_PAGES) } == true }
        return ready to all.size
    }

    /** Most requests a complete load can need; shown to the user before the start. */
    fun maxRequests(lists: List<CollectionRules.Coll> = CollectionRules.LISTS): Int =
        lists.sumOf { c -> listOf(c.movie, c.tv).count { it != null } } * MAX_PAGES
}
