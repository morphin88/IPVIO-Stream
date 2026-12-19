package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate

/**
 * T-275c: rules of the Discover candidate pool. Pure logic, no Android imports, JVM-testable. The Android side is
 * [DiscoverPool].
 *
 * The pool is the list of playlist titles Discover may pick from: every movie and series of the shown playlist that has
 * TMDB metadata in the slim index, one entry per TMDB title, at most [MAX_POOL] entries. It is built in the background
 * only when Discover asks for it (never at app start), and in the database mode it is cached in one small file per
 * playlist ([fileName]) so the next opening does not read the database again.
 */
object DiscoverPoolLogic {

    /** At most this many titles in the pool (memory bound on a Fire TV stick; about 2 MB in memory). */
    const val MAX_POOL = 12_000

    /** Title keys read from the database in one step (the database read and the cancel check run per step). */
    const val CHUNK = 400

    /** Runtime top-up: at most this many detail requests per Discover request (plan T-275, section 3.3). */
    const val TOP_UP_MAX = 30

    /** The pool is built again when the titles with metadata grew by this share since it was built ... */
    const val REBUILD_GROWTH = 0.10

    /** ... or by at least this many titles (whichever is smaller). */
    const val REBUILD_GROWTH_ABS = 1_000

    /** Version of the cache file format. A file of another version is ignored and built again. */
    const val FORMAT = 1

    /** Folder under the app's files folder that holds the pool file (new, nothing else is stored there). */
    const val DIR = "discover"

    /** Cache file of the playlist with key [playlistKey] (`PlaylistStore.key`). Only one such file is kept. */
    fun fileName(playlistKey: Int): String = "pool_${playlistKey.toUInt()}.tsv"

    /** True for a pool file name ([fileName]); the clean-up removes such files of other playlists. */
    fun isPoolFile(name: String): Boolean = name.startsWith("pool_") && name.endsWith(".tsv")

    /** Discover may build or read its pool only when the main switch is on and a TMDB key works (plan T-275, D2). */
    fun mayBuild(on: Boolean, keyWorks: Boolean): Boolean = on && keyWorks

    /** Title keys (`Item.mk`) of movies and series; live channels and anything else are left out. */
    fun vodKeys(keys: Collection<String>): List<String> = keys.filter { it.startsWith("MOVIE|") || it.startsWith("SERIES|") }

    /**
     * One candidate from a playlist title and its slim metadata, or null when the title cannot be recommended: no TMDB
     * match ([tmdbId] not positive) or no genre (the score needs genres). [isTv] is TMDB's type of the match.
     */
    fun candidate(
        itemId: String, tmdbId: Int, isTv: Boolean, genreIds: List<Int>, runtime: Int?, rating: Double?, votes: Int,
        group: String, title: String
    ): Candidate? {
        if (tmdbId <= 0 || genreIds.isEmpty() || itemId.isEmpty()) return null
        return Candidate(
            itemId = itemId,
            tmdbKey = DiscoverLogic.tmdbKey(tmdbId, isTv),
            isTv = isTv,
            genreIds = genreIds,
            runtime = runtime?.takeIf { it > 0 },
            rating = rating,
            votes = votes.coerceAtLeast(0),
            group = group,
            title = title
        )
    }

    /**
     * Collects candidates in playlist order with one entry per TMDB title (the same title in several languages or
     * qualities gives one card, as on Home). The first entry of a title wins unless a later one has a better language
     * rank ([langRank]: lower is better, e.g. the index in `LangVersions.pref()`).
     */
    class Collector(private val langRank: (String) -> Int) {
        private val byKey = LinkedHashMap<String, Pair<Candidate, Int>>()

        val size: Int get() = byKey.size

        fun add(c: Candidate, lang: String) {
            val r = langRank(lang)
            val old = byKey[c.tmdbKey]
            if (old == null || r < old.second) byKey[c.tmdbKey] = c to r
        }

        fun result(): List<Candidate> = byKey.values.map { it.first }
    }

    /** Language rank for [Collector]: the position in [pref], every other language after it. */
    fun langRank(pref: List<String>): (String) -> Int = { l -> pref.indexOf(l).let { if (it < 0) pref.size else it } }

    /**
     * Bounds the pool to [max] titles. A larger pool keeps the titles with the best weighted rating (the same measure the
     * score uses, so few votes do not win), in their playlist order.
     */
    fun cap(all: List<Candidate>, max: Int = MAX_POOL): List<Candidate> {
        if (all.size <= max) return all
        val keep = all.indices.sortedByDescending { DiscoverLogic.ratingShare(all[it].rating, all[it].votes) }.take(max).toHashSet()
        return all.filterIndexed { i, _ -> i in keep }
    }

    // ---- Validity ----

    /**
     * What a pool was built from. [source] names the playlist and its state: in the database mode the playlist key and
     * the stamp of its database (changes with every new playlist content); [filters] the filters the titles passed
     * (hidden languages, parental control, ignored categories); [metaCount] the number of titles with metadata then.
     */
    data class Stamp(val source: String, val filters: String, val metaCount: Int)

    /** The filter part of a [Stamp]: same filters give the same text, whatever the order of the hidden languages. */
    fun filters(hiddenLangs: Collection<String>, adultHidden: Boolean, ignoredVersion: Int): String =
        hiddenLangs.sorted().joinToString(",") + ";" + (if (adultHidden) "a" else "-") + ";" + ignoredVersion

    /**
     * True when a pool built at [built] no longer fits [now]: other playlist content or filters, or clearly more titles
     * with metadata (the genre detection went on: [REBUILD_GROWTH] or [REBUILD_GROWTH_ABS], whichever is smaller).
     * Fewer titles with metadata (an expired cache entry) do not force a rebuild.
     */
    fun stale(built: Stamp?, now: Stamp): Boolean {
        if (built == null) return true
        if (built.source != now.source || built.filters != now.filters) return true
        val grown = now.metaCount - built.metaCount
        if (grown <= 0) return false
        val need = minOf(REBUILD_GROWTH_ABS, maxOf(1, (built.metaCount * REBUILD_GROWTH).toInt()))
        return grown >= need
    }

    // ---- Cache file ----

    /**
     * The cache file: a header line `ipvio-discover-pool <FORMAT> <metaCount> <source> <filters>` (tab separated), then one
     * line per candidate: item id, `t` or `m`, TMDB id, genre ids (comma separated), runtime, rating, votes, group, title.
     * Empty runtime or rating = unknown. Tabs and line breaks inside group or title become spaces, so a line never breaks;
     * a title whose item id holds one is left out (the item id is the play id and is never changed).
     */
    fun encode(stamp: Stamp, pool: List<Candidate>): String = StringBuilder(64 + pool.size * 80).also { encodeTo(it, stamp, pool) }.toString()

    /** [encode] written straight to [sb] (the cache file writer), without one large string in memory. */
    fun encodeTo(sb: Appendable, stamp: Stamp, pool: List<Candidate>) {
        sb.append(MAGIC).append('\t').append(FORMAT.toString()).append('\t').append(stamp.metaCount.toString()).append('\t')
            .append(clean(stamp.source)).append('\t').append(clean(stamp.filters)).append('\n')
        for (c in pool) {
            // An item id is never changed (it is the play id): a title whose id would break the line is left out
            if (clean(c.itemId) !== c.itemId) continue
            val id = c.tmdbKey.substringAfter(':', "")
            sb.append(c.itemId).append('\t').append(if (c.isTv) 't' else 'm').append('\t').append(id).append('\t')
                .append(c.genreIds.joinToString(",")).append('\t').append(c.runtime?.toString() ?: "").append('\t')
                .append(c.rating?.toString() ?: "").append('\t').append(c.votes.toString()).append('\t')
                .append(clean(c.group)).append('\t').append(clean(c.title)).append('\n')
        }
    }

    /** The stamp of a cache file from its first line, or null for another format or a damaged header. */
    fun decodeStamp(header: String?): Stamp? {
        val p = header?.split('\t') ?: return null
        if (p.size != 5 || p[0] != MAGIC || p[1].toIntOrNull() != FORMAT) return null
        val n = p[2].toIntOrNull() ?: return null
        return Stamp(p[3], p[4], n)
    }

    /**
     * One candidate line of the cache file, or null when it is damaged (wrong field count, bad numbers, no genre). The
     * reader skips such lines instead of failing.
     */
    fun decodeLine(line: String): Candidate? {
        val p = line.split('\t')
        if (p.size != 9) return null
        val isTv = when (p[1]) { "t" -> true; "m" -> false; else -> return null }
        val tmdbId = p[2].toIntOrNull() ?: return null
        val gids = p[3].split(',').mapNotNull { it.toIntOrNull() }
        val runtime = if (p[4].isEmpty()) null else p[4].toIntOrNull() ?: return null
        val rating = if (p[5].isEmpty()) null else p[5].toDoubleOrNull() ?: return null
        val votes = p[6].toIntOrNull() ?: return null
        return candidate(p[0], tmdbId, isTv, gids, runtime, rating, votes, p[7], p[8])
    }

    /** All candidate lines of a cache file body (without the header), at most [max]. */
    fun decodeLines(lines: Sequence<String>, max: Int = MAX_POOL): List<Candidate> {
        val out = ArrayList<Candidate>()
        for (l in lines) {
            if (out.size >= max) break
            decodeLine(l)?.let { out.add(it) }
        }
        return out
    }

    private const val MAGIC = "ipvio-discover-pool"

    private fun clean(s: String): String =
        if (s.indexOf('\t') < 0 && s.indexOf('\n') < 0 && s.indexOf('\r') < 0) s
        else s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    // ---- Runtime top-up ----

    /**
     * Item ids of the titles in [ranked] (best first) whose runtime is unknown, at most [max]: only these get a detail
     * request (cached by the metadata cache; a title asked once is not asked again while the cache holds it).
     */
    fun topUpIds(ranked: List<Candidate>, max: Int = TOP_UP_MAX): List<String> =
        ranked.asSequence().filter { it.runtime == null }.map { it.itemId }.distinct().take(max.coerceAtLeast(0)).toList()

    /** [pool] with the runtimes of [runtimes] (item id to minutes) filled in; other entries unchanged, same order. */
    fun withRuntimes(pool: List<Candidate>, runtimes: Map<String, Int>): List<Candidate> {
        if (runtimes.isEmpty()) return pool
        return pool.map { c -> runtimes[c.itemId]?.takeIf { it > 0 && c.runtime == null }?.let { c.copy(runtime = it) } ?: c }
    }

    // ---- Diagnostics ----

    /** Diagnostics line after a build (English, like every log line). */
    fun buildLine(db: Boolean, keys: Int, pool: Int, ms: Long): String =
        "Discover pool: $pool titles from $keys titles with metadata (${if (db) "database" else "memory"}) in $ms ms"

    /** Diagnostics line when a request came while Discover was off (acceptance criterion 5 of the plan). */
    const val OFF_LINE = "Discover off, skipped"
}
