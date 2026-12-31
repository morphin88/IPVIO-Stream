package com.ipvio.stream

/**
 * Channels by genre (1.2): "Sports", "Movies", "Documentaries", "Kids", "News", "Music".
 * Detected from the playlist's category and channel name – not perfect, but no effort for you.
 */
object LiveGenre {
    class Genre(val key: String, val label: String, val re: Regex?)

    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    val ALL = listOf(
        Genre("GEN:sport", "Sport", null),   // sport is detected by SportLogic
        Genre("GEN:movies", "Filme", rx("""\b(films?|movies?|cinema\w*|kino|cine\w*|sinema\w*|filmovi|premiere|cinemax|hbo|serien|series|serije|dizi)\b""")),
        Genre("GEN:doku", "Dokumentationen", rx("""documentar\w*|\bdoku\w*|discovery|nat\s?geo|national\s?geographic|\bhistory\b|animal\s?planet|\bdmax\b|nautilus|explore|\bscience\b|dokumentar\w*""")),
        Genre("GEN:kids", "Kinder", rx("""\bkids?\b|kinder|children|cartoon\w*|\bnick\w*|disney|junior|\bbaby\w*|toon\w*|boomerang|ragazzi|çocuk|djeca|dječji|\bkika\b|jetix|\bpogo\b""")),
        Genre("GEN:news", "Nachrichten", rx("""\bnews\b|nachrichten|\bn-?tv\b|\bcnn\b|euronews|al\s?jazeera|tagesschau|\bwelt\b|haber|vijesti|noticias|\bnotizie\b|\binfo(rmation)?\b|\brtl\s?aktuell\b""")),
        Genre("GEN:music", "Musik", rx("""\bmusic\w*|musik|\bmtv\b|\bvh1\b|\bviva\b|\bklubbing\b|\bradio\b|\bmuzik\w*"""))
    )

    fun byKey(k: String): Genre? = ALL.firstOrNull { it.key == k }

    fun isGenreKey(k: String) = k.startsWith("GEN:")

    fun matches(g: Genre, i: Item): Boolean =
        if (g.re == null) SportLogic.isSportChannel(i) || known(g, i) else g.re.containsMatchIn(i.group) || g.re.containsMatchIn(i.title) || known(g, i)

    /** T-712: the open channel data, when it is on, puts the channel in this genre. */
    private fun known(g: Genre, i: Item): Boolean = ChannelDataLogic.inGenre(KnownChannels.facts(i), g.key)

    /**
     * Channels per genre; empty genres are missing. A pattern pass over every channel: T-277 (ANR with 56,632 channels) it
     * runs only in the background; while composing, read [cached]. One pass per list at a time (a second caller for the same
     * list waits and gets the stored result); the cache itself is locked only for the look-up and the store, so [cached] on
     * the UI thread never waits for a running pass.
     */
    fun split(live: List<Item>): LinkedHashMap<String, List<Item>> {
        // The same list is asked again and again (every visit, every tab): remember the last results
        cached(live)?.let { return it }
        synchronized(computeLock) {
            cached(live)?.let { return it }
            var r: LinkedHashMap<String, List<Item>>
            do { val g = gen; r = compute(live) } while (g != gen)   // [clear] came while it ran
            // Three results: a filtered source in Live TV no longer evicts the prepared result of all channels
            last.put(live, r)
            return r
        }
    }

    /** The stored result for this list object, or null. Never runs the pass: safe while composing (T-277). */
    fun cached(live: List<Item>): LinkedHashMap<String, List<Item>>? =
        last.get(live)

    /** T-712: other facts about the channels: every stored result is made again. */
    fun clear() { gen++; last.clear() }
    @Volatile private var gen = 0

    private val computeLock = Any()
    private val last = ListResults<Item, LinkedHashMap<String, List<Item>>>(max = 3)

    /** T-569: frees the results of earlier lists ([ScreenCaches]); those of the list in use stay. */
    internal val kept: ListResults<Item, *> get() = last

    /** [matches] on a category or channel name alone ([g] without a pattern is the sports genre). */
    private fun matchesName(g: Genre, name: String): Boolean = g.re?.containsMatchIn(name) ?: SportLogic.isSportName(name)

    /**
     * T-516: one pass over the channels for all genres; the category is matched once per category, the title only for the
     * genres the category does not already give. Same genres and order as [matches] per genre.
     */
    private fun compute(live: List<Item>): LinkedHashMap<String, List<Item>> {
        val found = List(ALL.size) { ArrayList<Item>() }
        val byGroup = HashMap<String, BooleanArray>()
        for (i in live) {
            val group = byGroup.getOrPut(i.group) { BooleanArray(ALL.size) { matchesName(ALL[it], i.group) } }
            val facts = KnownChannels.facts(i)   // T-712
            for (n in ALL.indices) {
                val g = ALL[n]
                if (g.re == null && i.kind != Kind.LIVE) continue   // sport: channels only
                if (group[n] || matchesName(g, i.title) || ChannelDataLogic.inGenre(facts, g.key)) found[n].add(i)
            }
        }
        val out = LinkedHashMap<String, List<Item>>()
        for (n in ALL.indices) if (found[n].isNotEmpty()) out[ALL[n].key] = found[n]
        return out
    }
}
