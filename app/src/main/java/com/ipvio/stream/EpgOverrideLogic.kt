package com.ipvio.stream

/**
 * T-153: user control over the XMLTV guide. Pure logic (no Android), covered by EpgOverrideLogicTest.
 *
 * - Own guide addresses: the "own XMLTV address" field may hold several addresses, separated by spaces or line breaks.
 * - Order of the guide files: the playlist's guides first (own guide only fills the gaps) or the own guide first.
 * - Manual choice per channel: a live channel can be tied to any guide channel by hand, even when names and IDs differ,
 *   or kept away from the XMLTV guide ([NONE]). A manual choice always wins over the tvg-id and the automatic match.
 * - Channel logos from the guide (`<icon src>` of a `<channel>`): used when the channel has no logo, or always when the
 *   user prefers guide logos.
 */
object EpgOverrideLogic {
    /** Stored value of a channel that gets no program from the XMLTV guide. */
    const val NONE = "-"

    /**
     * Guide addresses of the own-guide field: split at whitespace only (a comma can be part of an address, e.g.
     * "?ids=a,b"), only http(s), no duplicates.
     */
    fun splitUrls(field: String?): List<String> =
        (field ?: "").split(Regex("""\s+""")).map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") }.distinct()

    /** All guide addresses in load order: the playlist's first, unless [ownFirst]. Earlier files win the automatic match. */
    fun orderUrls(playlist: List<String>, own: List<String>, ownFirst: Boolean): List<String> =
        (if (ownFirst) own + playlist else playlist + own).filter { it.startsWith("http") }.distinct()

    /**
     * Guide ID (lower case) whose program a channel shows, or null for none.
     * [manual] = stored manual choice of the channel (null = automatic, [NONE] = no XMLTV program);
     * [tvgKey] = the channel's tvg-id after the redirect of the automatic match (null = no tvg-id);
     * [byName] = guide ID the automatic match found by name for a channel without tvg-id.
     */
    fun resolve(manual: String?, tvgKey: String?, byName: String?): String? = when {
        manual == NONE -> null
        !manual.isNullOrBlank() -> manual.lowercase()
        tvgKey != null -> tvgKey
        else -> byName
    }

    /** Logo to show for a live channel: the playlist's, the guide's as fallback, or the guide's first when [preferGuide]. */
    fun logo(own: String?, guide: String?, preferGuide: Boolean): String? {
        val o = own?.takeIf { it.isNotBlank() }
        val g = guide?.takeIf { it.isNotBlank() }
        return if (preferGuide) g ?: o else o ?: g
    }

    // ---------------------------------------------------------------------------------------------- manual choices

    /** Manual choices as stored: one "channel ID TAB guide ID" per line. Broken lines are skipped. */
    fun decode(s: String?): Map<String, String> {
        if (s.isNullOrEmpty()) return emptyMap()
        val out = HashMap<String, String>()
        for (line in s.split('\n')) {
            val tab = line.indexOf('\t')
            if (tab <= 0 || tab == line.length - 1) continue
            out[line.substring(0, tab)] = line.substring(tab + 1).trim().lowercase()
        }
        return out
    }

    fun encode(m: Map<String, String>): String =
        m.entries.filter { it.key.isNotEmpty() && '\n' !in it.key && '\t' !in it.key && it.value.isNotBlank() }
            .sortedBy { it.key }.joinToString("\n") { it.key + "\t" + it.value.trim().lowercase() }

    /** Sets ([guideId] = guide ID or [NONE]) or removes ([guideId] = null, back to automatic) the choice of [ids]. */
    fun with(m: Map<String, String>, ids: Collection<String>, guideId: String?): Map<String, String> {
        val out = HashMap(m)
        for (id in ids) if (guideId.isNullOrBlank()) out.remove(id) else out[id] = guideId.trim().lowercase()
        return out
    }

    /** Key of the manual choices for the guide's channel key ([EpgCacheLogic.channelSig]): a new choice means loading again. */
    fun sig(m: Map<String, String>): Long {
        var h = 7L
        for (p in m.entries.map { it.key + "\u0001" + it.value }.sorted()) for (ch in p) h = 31 * h + ch.code
        return h
    }

    // ----------------------------------------------------------------------------------------------- guide channels

    /**
     * A channel of a guide file, as the channel picker lists it. [id] in lower case. [source] = host of the guide address the
     * channel was read from (T-188, issue #103); empty for a list stored before that.
     */
    data class GuideChannel(val id: String, val name: String, val icon: String?, val source: String = "")

    /** Host of a guide address for the picker ("epg.example.com"); empty when the address has none. Never the path or query. */
    fun hostOf(url: String): String = runCatching { java.net.URI(url.trim()).host.orEmpty() }.getOrDefault("")

    /** Second line of a picker row: the guide ID, and the source host when the list mixes several ([multi]). */
    fun subLine(g: GuideChannel, multi: Boolean): String = if (multi && g.source.isNotEmpty()) g.id + " · " + g.source else g.id

    /** true when the channels come from more than one guide address. */
    fun mixesSources(all: List<GuideChannel>): Boolean = all.asSequence().map { it.source }.filter { it.isNotEmpty() }.distinct().take(2).count() > 1

    /**
     * Channels for the picker: [query] matches the guide ID or name (accents, case and quality words ignored, like the
     * automatic match). Channels whose name equals the channel's own name come first, then the rest by name.
     */
    fun search(all: List<GuideChannel>, query: String, channelName: String?, limit: Int = 300): List<GuideChannel> {
        val q = EpgMatchLogic.normName(query)
        val raw = query.trim().lowercase()
        val own = EpgMatchLogic.normName(channelName)
        val hits = if (q.isEmpty() && raw.isEmpty()) all else all.filter {
            (q.isNotEmpty() && (EpgMatchLogic.normName(it.name).contains(q) || EpgMatchLogic.normId(it.id).contains(q))) ||
                (raw.isNotEmpty() && (it.id.contains(raw) || it.name.lowercase().contains(raw)))
        }
        return hits.sortedWith(compareBy<GuideChannel>({ if (own.isNotEmpty() && EpgMatchLogic.normName(it.name) == own) 0 else 1 }, { it.name.lowercase() }, { it.id }))
            .take(limit)
    }
}
