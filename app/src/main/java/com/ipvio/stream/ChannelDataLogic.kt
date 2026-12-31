package com.ipvio.stream

import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * T-712: genres and the adult mark the open collection iptv-org/database gives a live channel. They only add to the app's own
 * detection ([LiveGenre], [ParentalLogic]), never take anything away. Pure logic.
 */
object ChannelDataLogic {
    /** Nothing known: no genre, no mark. */
    const val NONE = 0
    const val ADULT = 1 shl 6
    private const val FACTS = 0xff

    /** Genre key of [LiveGenre] → categories of the collection. Animation and family are not "kids": they also hold channels for adults. */
    private val GENRES = linkedMapOf(
        "GEN:sport" to setOf("sports"), "GEN:movies" to setOf("movies", "series"), "GEN:doku" to setOf("documentary", "science"),
        "GEN:kids" to setOf("kids"), "GEN:news" to setOf("news"), "GEN:music" to setOf("music")
    )
    private val KEYS = GENRES.keys.toList()

    /** The facts of a channel with these [categories]. An adult channel is in no genre. */
    fun facts(categories: Collection<String>, nsfw: Boolean): Int =
        if (nsfw || "xxx" in categories) ADULT
        else KEYS.indices.fold(NONE) { f, n -> if (GENRES.getValue(KEYS[n]).any { it in categories }) f or (1 shl n) else f }

    fun inGenre(facts: Int, genreKey: String): Boolean = KEYS.indexOf(genreKey).let { it >= 0 && facts and (1 shl it) != 0 }

    fun isAdult(facts: Int): Boolean = facts and ADULT != 0

    class Entry(val id: String, val country: String, val facts: Int, val names: List<String>)

    fun encode(e: Entry): String =
        listOf(e.id, e.country, e.facts.toString(), e.names.joinToString("|") { it.replace('|', ' ') })
            .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') }

    fun decode(line: String): Entry? {
        val p = line.split('\t')
        if (p.size != 4 || p[0].isBlank()) return null
        return Entry(p[0], p[1], p[2].toIntOrNull() ?: return null, p[3].split('|'))
    }

    /** Small on purpose (32,000 channels on a TV stick): one number per channel, its country above the facts. */
    class Index(entries: Sequence<Entry>) {
        private val byId = HashMap<String, Int>()
        private val byName = HashMap<String, IntArray>()

        init {
            for (e in entries) {
                byId[e.id.lowercase(Locale.ROOT)] = e.facts
                val packed = (country(e.country) shl 8) or (e.facts and FACTS)
                for (key in e.names.mapTo(HashSet()) { LogoLogic.clean(it).first }) {
                    if (key.length >= 2) byName[key] = byName[key]?.plus(packed) ?: intArrayOf(packed)
                }
            }
        }

        val size: Int get() = byId.size

        /** The facts of the channel with this guide ID, null when the collection does not have it. */
        fun ofId(tvgId: String?): Int? =
            if (tvgId.isNullOrBlank()) null else byId[tvgId.trim().lowercase(Locale.ROOT).substringBefore('@')]

        /** By the cleaned name and the named country, if any. Of several channels only what all of them have in common. */
        fun ofName(name: String): Int {
            val (key, country) = LogoLogic.clean(name)
            val hits = byName[key] ?: return NONE
            val wanted = country(country)
            var out = -1
            for (h in hits) if (country.isEmpty() || h ushr 8 == wanted) out = out and h
            return if (out == -1) NONE else out and FACTS
        }

        private fun country(code: String): Int = if (code.length != 2) 0 else (code[0].code and 0xff shl 8) or (code[1].code and 0xff)
    }
}

/** T-712: the facts of the playlist's live channels. Without an index (switch off, not loaded) nothing is known. Pure logic. */
object KnownChannels {
    /** An index with the names already looked up, in one object: nobody mixes the names of one with another. */
    private class State(val index: ChannelDataLogic.Index) { val names = ConcurrentHashMap<String, Int>() }
    @Volatile private var state: State? = null

    val active: Boolean get() = state != null

    /** Puts [index] in use; the names of [live] are looked up before, so the screens find them ready. Null = nothing is known. */
    fun use(index: ChannelDataLogic.Index?, live: List<Item> = emptyList()) {
        state = index?.let { State(it).also { s -> for (i in live) facts(s, i) } }
    }

    /** Looks up [list] ahead. Background only: a pass over every live channel. */
    fun warm(list: List<Item>) { state?.let { s -> for (i in list) facts(s, i) } }

    fun facts(i: Item): Int = state?.let { facts(it, i) } ?: ChannelDataLogic.NONE

    fun isAdult(i: Item): Boolean = ChannelDataLogic.isAdult(facts(i))

    private fun facts(s: State, i: Item): Int {
        if (i.kind != Kind.LIVE) return ChannelDataLogic.NONE
        s.index.ofId(i.tvgId)?.let { return it }
        s.names[i.title]?.let { return it }
        if (s.names.size > MAX_NAMES) s.names.clear()   // names of earlier playlists
        return s.index.ofName(i.title).also { s.names[i.title] = it }
    }

    private const val MAX_NAMES = 150_000
}
