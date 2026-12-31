package com.ipvio.stream

import java.util.Locale

/** T-703 (#619): which logo of the open collection belongs to a channel. No logo is better than a wrong one. Pure logic. */
object LogoLogic {
    const val OFF = 0
    const val MISSING = 1
    const val ALL = 2

    /** A channel of the collection with the one logo chosen for it. */
    class Entry(val id: String, val country: String, val url: String, val names: List<String>)

    /** A logo the collection offers for a channel. */
    class Logo(val url: String, val inUse: Boolean, val format: String, val width: Int)

    private val QUALITY = setOf("hd", "fhd", "uhd", "sd", "hq", "4k", "8k", "hevc", "h264", "h265", "raw", "vip", "backup", "1080p", "720p", "2160p", "50fps", "60fps")
    private val PREFIX = Regex("""^\s*(?:\[([A-Za-z]{2,3})]|\(([A-Za-z]{2,3})\)|([A-Z]{2,3})\s*[|:▎┃]|([A-Z]{2})\s+-\s)\s*""")
    private val BRACKETS = Regex("""\[[^\]]*]|\([^)]*\)""")
    private val TAG_COUNTRY = mapOf("uk" to "gb", "usa" to "us", "ger" to "de", "tur" to "tr")

    /** (compare key, country code or "") of a provider's channel name. */
    fun clean(name: String): Pair<String, String> {
        val m = PREFIX.find(name)
        val tag = m?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }?.lowercase(Locale.ROOT).orEmpty()
        val rest = if (m != null) name.substring(m.range.last + 1) else name
        val tokens = WatchListLogic.tokens(BRACKETS.replace(rest, " ").replace("+", " plus ")).filter { it !in QUALITY }
        val country = TAG_COUNTRY[tag] ?: tag.takeIf { it.length == 2 }.orEmpty()
        return tokens.joinToString("") to country
    }

    /** The best picture for a list row: one still in use, not SVG (the app cannot draw it), about 500 pixels wide. */
    fun choose(logos: List<Logo>): Logo? = logos
        .filter { (it.url.startsWith("https://") || it.url.startsWith("http://")) && !it.format.equals("SVG", true) && !it.url.substringBefore('?').endsWith(".svg", true) }
        .minWithOrNull(compareBy({ !it.inUse }, { if (it.width <= 0) 10_000 else kotlin.math.abs(it.width - 500) }))

    class Index(entries: List<Entry>) {
        private val byId = HashMap<String, Entry>(entries.size * 2)
        private val byName = HashMap<String, MutableList<Entry>>(entries.size * 2)

        init {
            for (e in entries) {
                byId[e.id.lowercase(Locale.ROOT)] = e
                for (key in e.names.map { clean(it).first }.toSet()) if (key.length >= 2) byName.getOrPut(key) { ArrayList(1) }.add(e)
            }
        }

        val size: Int get() = byId.size

        /** By guide ID first, then by the cleaned name: only when exactly one channel fits (in the named country, if any). */
        fun find(tvgId: String?, name: String): String? {
            if (!tvgId.isNullOrBlank()) byId[tvgId.trim().lowercase(Locale.ROOT).substringBefore('@')]?.let { return it.url }
            val (key, country) = clean(name)
            var hits: List<Entry> = byName[key] ?: return null
            if (country.isNotEmpty()) hits = hits.filter { it.country == country }
            return hits.singleOrNull()?.url
        }
    }

    /** The logo to show: the user's own one, else by the setting the known one, else the one of the playlist or the guide. */
    fun pick(mode: Int, own: String?, current: String?, known: () -> String?): String? {
        if (!own.isNullOrBlank()) return own
        if (mode == ALL) return known() ?: current
        if (mode == MISSING && current.isNullOrBlank()) return known() ?: current
        return current
    }

    fun encodeIndex(e: Entry): String =
        listOf(e.id, e.country, e.url, e.names.joinToString("|") { it.replace('|', ' ') }).joinToString("\t") { it.replace('\n', ' ') }

    fun decodeIndex(line: String): Entry? {
        val p = line.split('\t')
        return if (p.size != 4) null else Entry(p[0], p[1], p[2], p[3].split('|'))
    }

    /** True for an address a logo can be loaded from. */
    fun isAddress(url: String): Boolean = (url.startsWith("http://") || url.startsWith("https://")) && url.length > 10 && url.none { it.isWhitespace() }

    fun encodeOwn(own: Map<String, String>): String = own.entries.joinToString("\n") { it.key.replace('\t', ' ') + "\t" + it.value }

    fun decodeOwn(s: String?): Map<String, String> = s.orEmpty().split('\n').mapNotNull { line ->
        val i = line.lastIndexOf('\t')
        if (i <= 0 || !isAddress(line.substring(i + 1))) null else line.substring(0, i) to line.substring(i + 1)
    }.toMap()
}
