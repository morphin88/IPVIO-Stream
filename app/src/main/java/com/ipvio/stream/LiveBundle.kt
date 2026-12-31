package com.ipvio.stream

/**
 * Bundles the quality variants of one live channel ("Das Erste 8K", "Das Erste 4K", "Das Erste FHD", "Das Erste HD", "Das Erste SD")
 * into a single list row. Pure logic, no Android.
 *
 * Two channels are the same channel only if their names are equal after removing the country prefix and quality words AND they have
 * the same language tag, so "RTL" is never merged with "Super RTL" and "DE: Sport1 HD" is never merged with "TR: Sport1".
 * T-535: and not two different countries: "UK: ESPN" and "US: ESPN" are both English, but two programmes.
 */
object LiveBundleLogic {
    /** Quality words and resolution tags that are not part of the channel name. */
    private val QUALITY = Regex("""(?i)(?<![\p{L}0-9])(8k|4k|uhd|fhd|full\s?hd|hevc|h\.?26[45]|raw|sd|hd|\d{3,4}\s?p|\d{2}\s?fps)(?![\p{L}0-9])""")
    /** Country / language prefix such as "DE:", "|DE|", "[DE]", "DE |" or "DE -" at the start. */
    private val PREFIX = Regex("""^\s*[\[(|]?\s*[A-Za-z]{2,4}\s*[\])|]\s*|^\s*[A-Za-z]{2,4}\s*[:]\s+""")
    private val SEPARATORS = Regex("""[^\p{L}0-9]+""")

    // Normalized names per title: computed once, so bundling another category (or the same one again) costs only map lookups
    private val baseCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Normalized channel name used as bundle key (without language). */
    fun baseName(title: String): String {
        baseCache[title]?.let { return it }
        val r = baseNameNow(title)
        if (baseCache.size > 200_000) baseCache.clear()
        baseCache[title] = r
        return r
    }

    private fun baseNameNow(title: String): String {
        // "DE - Das Erste" only for known language codes (a plain 3-letter prefix like "ZDF - neo" is part of the name)
        var t = LangTagLogic.stripDashTag(title)
        PREFIX.find(t)?.let { m -> if (m.range.last + 1 < t.length) t = t.substring(m.range.last + 1) }
        t = QUALITY.replace(t, " ")
        return t.lowercase().replace(SEPARATORS, " ").trim()
    }

    private val R8K = Regex("""(?<![\p{L}0-9])(8k|4320p?)(?![\p{L}0-9])""")
    private val R4K = Regex("""(?<![\p{L}0-9])(4k|uhd|2160p?)(?![\p{L}0-9])""")
    private val RFHD = Regex("""(?<![\p{L}0-9])(fhd|full\s?hd|1080p?)(?![\p{L}0-9])""")
    private val RHD = Regex("""(?<![\p{L}0-9])(hd|720p?)(?![\p{L}0-9])""")
    private val RSD = Regex("""(?<![\p{L}0-9])(sd|480p?|576p?)(?![\p{L}0-9])""")

    /** Higher = better picture. Unmarked channels count as between SD and HD. */
    fun rank(title: String, quality: String?): Int {
        val t = (title + " " + quality.orEmpty()).lowercase()
        return when {
            R8K.containsMatchIn(t) -> 8
            R4K.containsMatchIn(t) -> 7
            RFHD.containsMatchIn(t) -> 5
            RHD.containsMatchIn(t) -> 4
            RSD.containsMatchIn(t) -> 2
            else -> 3
        }
    }

    class Result(
        /** One item per channel: the best variant, in order of first appearance. */
        val list: List<Item>,
        /** Best variant id → all variants (best first), only for channels with more than one variant. */
        val variants: Map<String, List<Item>>
    )

    // Bundling a big list (all channels) takes noticeable time: results of the last lists are kept (same list object = same result)
    private val cache = ListResults<Item, Result>(max = 6)

    /** T-569: frees the results of earlier lists ([ScreenCaches]); those of the list in use stay. */
    internal val kept: ListResults<Item, *> get() = cache

    /**
     * T-277: one bundling pass at a time for the big lists; the cache is locked only for the look-up and the store, so a
     * caller with a small list (Boomer tiles, a category on the UI thread) never waits for the pass over all channels that
     * Home prepares in the background. Lists of up to [CACHE_MIN] channels are not cached and need no lock.
     */
    fun bundle(items: List<Item>): Result {
        if (items.size <= CACHE_MIN) return bundleNow(items)
        cached(items)?.let { return it }
        synchronized(computeLock) {
            cached(items)?.let { return it }
            val r = bundleNow(items)
            cache.put(items, r)
            return r
        }
    }

    /** The stored result for this list object, or null. Never bundles: safe while composing (T-277). */
    fun cached(items: List<Item>): Result? = cache.get(items)

    /** Lists up to this size are bundled at once (cheap) and not kept in the cache. */
    const val CACHE_MIN = 300

    private val computeLock = Any()

    /** Country of a channel: its own tag, otherwise the one of its category; null = none named. [cache]: per category name. */
    private fun country(i: Item, cache: HashMap<String, String?>): String? =
        CountryTagLogic.ofTitle(i.title) ?: cache.getOrPut(i.group) { CountryTagLogic.iso(CountryTagLogic.keyOf(i.group, "")) }

    /**
     * T-535: splits channels of one name and language by country, in order of first appearance. A channel without a country
     * stays with the others while they name at most one; with two or more it is not clear where it belongs, so it stands alone.
     */
    private fun byCountry(g: List<Item>, cache: HashMap<String, String?>): List<List<Item>> {
        if (g.size < 2) return listOf(g)
        val parts = g.groupBy { country(it, cache)?.let { c -> if (c == "GB") "UK" else c } }
        return if (parts.keys.count { it != null } < 2) listOf(g) else parts.values.toList()
    }

    /** [me] and its other qualities in [all], best first: the same rule as in the channel list. */
    fun qualities(me: Item, all: List<Item>): List<Item> {
        val base = baseName(me.title)
        if (base.isEmpty()) return listOf(me)
        val same = all.filter { it.lang == me.lang && baseName(it.title) == base }
        return (byCountry(same, HashMap()).firstOrNull { p -> p.any { it.id == me.id } } ?: listOf(me)).sortedByDescending { rank(it.title, it.quality) }
    }

    /**
     * T-718 (#612): the quality entries of the channel menu of [me]. [here] are its variants in the open category (empty when it
     * has none), [all] every channel the viewer can see. The other categories add theirs by the rule of [qualities], except those
     * in a [hidden] category. Best first; of two equally good ones the one of the open category stays in front.
     */
    fun menuQualities(me: Item, here: List<Item>, all: List<Item>, hidden: Set<String> = emptySet()): List<Item> {
        val own = here.ifEmpty { listOf(me) }
        val have = own.mapTo(HashSet()) { it.id }
        val more = qualities(me, all.filterTo(ArrayList(own)) { it.id !in have && it.group !in hidden }).filter { it.id !in have }
        return if (more.isEmpty()) own else (own + more).sortedByDescending { rank(it.title, it.quality) }
    }

    /**
     * T-718: the list to zap through after [picked] was chosen in the menu of [row]. A variant from another category takes the
     * place of its row, so Up and Down stay in [list]; otherwise [list] itself.
     */
    fun zapList(list: List<Item>, row: Item, picked: Item, here: List<Item>): List<Item> =
        if (picked.id == row.id || here.any { it.id == picked.id } || list.any { it.id == picked.id }) list
        else list.map { if (it.id == row.id) picked else it }

    private fun bundleNow(items: List<Item>): Result {
        val groups = LinkedHashMap<String, ArrayList<Item>>()
        for (i in items) {
            val base = baseName(i.title)
            // Names that normalize to nothing stay alone
            val key = if (base.isEmpty()) "id:" + i.id else base + "|" + i.lang
            groups.getOrPut(key) { ArrayList() }.add(i)
        }
        val out = ArrayList<Item>(groups.size)
        val variants = HashMap<String, List<Item>>()
        val countries = HashMap<String, String?>()
        for (g in groups.values.flatMap { byCountry(it, countries) }) {
            if (g.size == 1) { out.add(g[0]); continue }
            val sorted = g.sortedByDescending { rank(it.title, it.quality) }
            out.add(sorted[0])
            variants[sorted[0].id] = sorted
        }
        return Result(out, variants)
    }
}
