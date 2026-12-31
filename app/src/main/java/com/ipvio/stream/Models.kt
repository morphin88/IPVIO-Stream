package com.ipvio.stream

enum class Kind {
    LIVE { override val displayName = "Live TV" },
    MOVIE { override val displayName = "Movies" },
    SERIES { override val displayName = "Series" };

    abstract val displayName: String
}

data class Variant(val url: String, val label: String, val quality: String?, val lang: String?)

data class Episode(
    val season: Int, val num: Int, val title: String, val url: String,
    val variants: List<Variant> = emptyList(), val quality: String? = null,
    /** T-387: the provider's own details, only for episodes loaded when a series is opened (not stored). */
    val info: EpInfo? = null
)

/**
 * Chooses the source of an episode by language, quality and source (user's preference).
 * Without a fixed quality [cap] decides (see [QualityLogic]): the best source the device handles well.
 */
fun pickVariant(ep: Episode, q: String?, lang: String?, label: String?, cap: Int = 4): Variant {
    var c = ep.variants.ifEmpty { listOf(Variant(ep.url, "", ep.quality, null)) }
    if (lang != null) c.filter { it.lang == lang }.takeIf { it.isNotEmpty() }?.let { c = it }
    if (q != null) c.filter { it.quality == q }.takeIf { it.isNotEmpty() }?.let { c = it }
    if (label != null) c.filter { it.label == label }.takeIf { it.isNotEmpty() }?.let { c = it }
    if (q == null && c.size > 1) return c[QualityLogic.order(c.map { it.quality }, cap).first()]
    return c.first()
}

/** "Episode 1" … only once in memory instead of once per episode. */
object EpTitles {
    private val CACHE = arrayOfNulls<String>(2000)
    fun of(n: Int): String {
        if (n < 0 || n >= CACHE.size) return "Episode $n"
        return CACHE[n] ?: "Episode $n".also { CACHE[n] = it }
    }
}

/**
 * The episodes of a series, stored compactly (instead of a database – measured: same effect, without load time):
 * season/episode as numbers, the address only as its end ("12345.mkv") – the common beginning ("http://server/series/user/pass/")
 * is in memory once. An episode ([Episode]) is built only on access. For the rest of the app it is an ordinary list.
 * With large providers ~70 % of all entries are episodes: 581,000 episodes need ~12 MB instead of ~88 MB this way.
 */
class EpisodeTable private constructor(
    /** (season shl 16) or episode */
    private val se: IntArray,
    private val pre: Array<String>,
    /** Beginning per episode (index into [pre]); null = all [pre] 0 */
    private val preIdx: ByteArray?,
    /** Address ends one after another, [sufEnd] = end per episode */
    private val suf: String,
    private val sufEnd: IntArray,
    /** Quality per episode as a code (see [Q]) */
    private val q: ByteArray,
    /** Sources per episode, only for episodes with several sources (otherwise null) */
    private val vars: Array<List<Variant>?>?,
    /** Number of distinct seasons (for the cards, without building all episodes) */
    val seasonCount: Int
) : AbstractList<Episode>(), RandomAccess {
    override val size: Int get() = se.size

    // T-108 (F30): the parts of an episode without building it (the database writer encodes millions of episodes)
    fun seasonAt(index: Int): Int = se[index] ushr 16
    fun numAt(index: Int): Int = se[index] and 0xFFFF
    fun prefixAt(index: Int): String = pre[preIdx?.get(index)?.toInt() ?: 0]
    fun suffixAt(index: Int): String = suf.substring(if (index == 0) 0 else sufEnd[index - 1], sufEnd[index])
    fun qualityAt(index: Int): String? = Q[q[index].toInt()]
    fun variantsAt(index: Int): List<Variant> = vars?.get(index) ?: emptyList()

    override fun get(index: Int): Episode {
        val k = se[index]
        val n = k and 0xFFFF
        val start = if (index == 0) 0 else sufEnd[index - 1]
        val p = pre[preIdx?.get(index)?.toInt() ?: 0]
        return Episode(k ushr 16, n, EpTitles.of(n), p + suf.substring(start, sufEnd[index]), vars?.get(index) ?: emptyList(), Q[q[index].toInt()])
    }

    companion object {
        private val Q = arrayOf(null, "HD", "FHD", "4K")
        private fun qCode(s: String?): Int = Q.indexOf(s)

        /** Beginning of an address up to and including the last "/". */
        fun prefixOf(url: String): String = url.substring(0, url.lastIndexOf('/') + 1)

        /**
         * Compact form of an episode list. If something does not fit the scheme (unusual title, quality, number, provider details,
         * more than 120 distinct address beginnings), the list stays as it is – nothing is lost.
         */
        fun of(list: List<Episode>, pool: StringPool? = null): List<Episode> {
            if (list.isEmpty()) return emptyList()
            if (list is EpisodeTable) return list
            val n = list.size
            val se = IntArray(n)
            val q = ByteArray(n)
            val sufEnd = IntArray(n)
            val sb = StringBuilder(n * 12)
            val pres = ArrayList<String>(2)
            val preIdx = ByteArray(n)
            var vars: Array<List<Variant>?>? = null
            val seasons = HashSet<Int>()
            for (i in 0 until n) {
                val e = list[i]
                if (e.season !in 0..0xFFFF || e.num !in 0..0xFFFF || e.title != EpTitles.of(e.num)) return list
                if (e.info != null) return list   // T-387: the table has no place for the provider's details
                val qc = qCode(e.quality)
                if (qc < 0) return list
                se[i] = (e.season shl 16) or e.num
                q[i] = qc.toByte()
                seasons.add(e.season)
                val p = prefixOf(e.url)
                var pi = pres.indexOf(p)
                if (pi < 0) {
                    if (pres.size >= 120) return list
                    pres.add(pool?.of(p) ?: p); pi = pres.lastIndex
                }
                preIdx[i] = pi.toByte()
                sb.append(e.url, p.length, e.url.length)
                sufEnd[i] = sb.length
                if (e.variants.isNotEmpty()) {
                    if (vars == null) vars = arrayOfNulls(n)
                    vars[i] = e.variants
                }
            }
            return EpisodeTable(se, pres.toTypedArray(), if (pres.size == 1) null else preIdx, sb.toString(), sufEnd, q, vars, seasons.size)
        }
    }
}

/**
 * T-510: whether the seasons and episodes of a series are known. Not for a placeholder (Xtream, Stalker: the episodes are loaded
 * on opening) and not for a series read from the database for a list, which comes without its episodes: a count would say
 * "0 seasons" or "1 episode" there.
 */
fun episodesKnown(item: Item): Boolean =
    item.episodes.isNotEmpty() && !XtreamLogic.hasPlaceholder(item) && !StalkerLogic.isLazy(item)

/** Number of seasons of a series – fast with the compact list (cards show this on every draw). */
fun seasonCount(item: Item): Int = (item.episodes as? EpisodeTable)?.seasonCount ?: item.episodes.map { it.season }.distinct().size

data class Item(
    val id: String,
    val kind: Kind,
    val title: String,
    val year: Int?,
    val url: String,
    val logo: String?,
    val group: String,
    val episodes: List<Episode> = emptyList(),
    val quality: String? = null,
    val tvgId: String? = null,
    /** Language according to the provider's tag (abbreviation from [LangTagLogic], "?" = no tag). */
    val lang: String = LangTagLogic.UNKNOWN,
    /** Source with several playlists shown at once: 0 = main playlist, 1 … = further ones (see [MultiLogic]). */
    val src: Int = 0,
    /** #22: date the provider added the title (Unix seconds, 0 = unknown, e.g. older caches or M3U). */
    val added: Long = 0L,
    /** T-076: TMDB id the provider sends with the title (Xtream "tmdb"); 0 = unknown, e.g. older caches or M3U. */
    val tmdb: Int = 0
) {
    // Key for the metadata cache: computed once per title instead of anew on every sort comparison.
    // Own field instead of "by lazy": saves two helper objects per title with 100,000+ titles.
    private var mkCache: String? = null
    val mk: String get() = mkCache ?: (kind.name + "|" + title.lowercase() + "|" + (year ?: 0)).also { mkCache = it }
}

/**
 * Result of parsing: entries (without hidden languages) plus the EPG addresses named in the head of the list.
 * [counts] = titles per language in the whole list, [bytes] = amount of data per language (for the memory estimate).
 */
class ParsedPlaylist(
    val items: List<Item>, val epgUrls: List<String>,
    val counts: Map<String, Int> = emptyMap(), val bytes: Map<String, Long> = emptyMap(),
    /** Channels with archive (catchup) according to the playlist: channel ID → details. */
    val catchup: Map<String, CatchupInfo> = emptyMap(),
    /** T-067: what parsing left out and why (for the load report on the Diagnostics page). */
    val report: ParseReport = ParseReport(),
    /**
     * T-108 (F10): only for a parse with `allLangs`: the language sets of every series name found in more than one language
     * (distinct sets, see [CatalogModeLogic.servesChoice]); null = not collected or too many to keep.
     */
    val cross: List<Set<String>>? = null
)

/**
 * T-067: entries of a list and where they went. [entries] = address lines with an #EXTINF line, [separators] = skipped
 * divider lines ("##### DE #####"), [hiddenLang] / [hiddenMode] = left out by the language filter or the content mode,
 * [episodes] = series entries (episodes or placeholders) that were combined into [Kind.SERIES] items,
 * [leftOut] = entries of categories the content choice of the playlist leaves out (T-731; before, part of [hiddenMode]).
 */
class ParseReport(
    val entries: Int = 0, val separators: Int = 0, val hiddenLang: Int = 0, val hiddenMode: Int = 0, val episodes: Int = 0,
    val leftOut: Int = 0
)

/** Result of the quick scan pass (without creating titles): titles and amount of data per language. */
class PlaylistScan(val counts: Map<String, Int>, val bytes: Map<String, Long>, val entries: Int)

/** Thrown when parsing should be aborted (memory tight, user cancels). */
class ParseStop(msg: String) : RuntimeException(msg)

/**
 * Stores equal texts only once in memory (categories, labels, languages).
 * Large playlists repeat the same category tens of thousands of times – without a pool every repeat would be its own text.
 */
class StringPool {
    private val map = HashMap<String, String>()
    fun of(s: String): String = map.getOrPut(s) { s }
    fun ofOrNull(s: String?): String? = if (s == null) null else of(s)
}

object M3uParser {
    /** #151: provider series (placeholders) joined by "Combine seasons" in the last parse; for the diagnostics line only. */
    @Volatile var lastSeasonJoins = 0

    /** Language of an entry; the category is examined only once per name. */
    private class LangOf(private val pool: StringPool) {
        private val byGroup = HashMap<String, String>()
        private val vodByGroup = HashMap<String, Boolean>()
        fun of(group: String, name: String, live: Boolean): String {
            val g = byGroup.getOrPut(group) { LangTagLogic.detect(group) ?: "" }
            if (g.isNotEmpty()) return g
            return pool.of(LangTagLogic.of("", name, live))
        }
        /** Does the category name look like films ("VOD", "Kino" …)? Checked once per category, not once per entry. */
        fun vod(group: String): Boolean = vodByGroup.getOrPut(group) { VOD_GROUP.containsMatchIn(group) }
    }

    // Episode up to 4 digits: anime like One Piece have over 1,000 episodes ("S01 E1050" used to become episode 105).
    // T-108 (F58): the pattern was `^(.*?)[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})`; its lazy start tried every place of the
    // name one by one (40 % of the parse time of a list that is mostly episode lines). [seMatch] searches the same rest from
    // the first place a match can start and gives the same groups.
    private val SE_REST = Regex("""[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})""")

    /** Season and episode of a name, groups as the old pattern: 0 = up to the episode number, 1 = the name before, 2, 3. */
    internal class Se(val groupValues: List<String>)

    /**
     * T-108 (F58): the match of `^(.*?)[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})` on [name]. No match can start before the
     * separators in front of the first "S" or "s" that is followed by a digit, so the rest of the pattern is searched from
     * there; the regular expression engine still decides everything else (also on Android, whose `\s` and `\d` may take more
     * characters: the jump counts any digit and any kind of space, so it never skips a place the engine would match).
     */
    internal fun seMatch(name: String): Se? {
        var k = -1
        for (i in 0 until name.length - 1) {
            val c = name[i]
            if ((c == 'S' || c == 's') && Character.isDigit(name.codePointAt(i + 1))) { k = i; break }
        }
        if (k < 0) return null
        var from = k
        while (from > 0 && sepLike(name[from - 1])) from--
        // T-135: plain ASCII from there on is matched without the regular expression (same groups, ParseFastLogicTest)
        val o = IntArray(6)
        val fast = ParseFastLogic.seasonEpisode(name, from, o)
        if (fast == ParseFastLogic.NO) return null
        if (fast == ParseFastLogic.YES) {
            for (j in 0 until o[0]) if (lineBreak(name[j])) return null
            return Se(listOf(name.substring(0, o[1]), name.substring(0, o[0]), name.substring(o[2], o[3]), name.substring(o[4], o[5])))
        }
        val r = SE_REST.find(name, from) ?: return null
        // the old `(.*?)` could not pass a line break character: no match when one stands before (every later one has it too)
        for (j in 0 until r.range.first) if (lineBreak(name[j])) return null
        return Se(listOf(name.substring(0, r.range.last + 1), name.substring(0, r.range.first), r.groupValues[1], r.groupValues[2]))
    }

    /**
     * T-135: the language code at the start of a name (`LANG`, "DE: …", "EN | …"), upper case, or null. Runs for every
     * episode line; plain ASCII is matched without the regular expression.
     */
    internal fun langPrefix(name: String): String? {
        val o = IntArray(2)
        return when (ParseFastLogic.langPrefix(name, o)) {
            ParseFastLogic.YES -> name.substring(o[0], o[1]).uppercase()
            ParseFastLogic.NO -> null
            else -> LANG.find(name)?.groupValues?.get(1)?.uppercase()
        }
    }

    private fun sepLike(c: Char): Boolean = c == '.' || c == '_' || c == '-' || c.isWhitespace() || c == '\u0085'

    /** Characters `.` does not match on Android (ICU line terminators; Java leaves out \u000B and \u000C). */
    private fun lineBreak(c: Char): Boolean =
        c == '\n' || c == '\r' || c == '\u000B' || c == '\u000C' || c == '\u0085' || c == '\u2028' || c == '\u2029'
    private val YEAR = Regex("""[\(\[]((?:19|20)\d{2})[\)\]]""")
    /** T-573: [YEAR] in [s]; the regular expression only runs when there is a bracket. */
    private fun yearIn(s: String): MatchResult? = if (s.indexOf('(') < 0 && s.indexOf('[') < 0) null else YEAR.find(s)
    private val PREFIX = Regex("""^\s*[A-Za-z]{2,3}\s*[|:]\s*""")
    private val LANG = Regex("""^\s*([A-Za-z]{2,3})\s*[|:]""")
    private val BRACKETS = Regex("""[\(\[][^\)\]]*[\)\]]""")
    private val TAGS = Regex("""\b(4K|UHD|FHD|HD|HEVC|H265|1080p|720p|MULTI|GERMAN|DUAL)\b""", RegexOption.IGNORE_CASE)
    private val SPACES = Regex("""\s{2,}""")
    private val VOD_GROUP = Regex("""film|movie|vod|kino|cinema""", RegexOption.IGNORE_CASE)
    /**
     * Address ends in .mp4, .mkv or .avi (case does not matter), optionally followed by a query ("?…").
     * Same result as the regular expression `\.(mp4|mkv|avi)(\?.*)?$`, without scanning the whole address with it.
     * T-108 (F58): the extension can only end at the end of the address or at a "?", so only those places are checked
     * (before: every "." of the address, the host name's included, with three comparisons each).
     */
    internal fun isVideoFile(url: String): Boolean {
        if (videoExtBefore(url, url.length)) return true
        var q = url.indexOf('?')
        while (q >= 0) {
            if (videoExtBefore(url, q)) return true
            q = url.indexOf('?', q + 1)
        }
        return false
    }

    /** ".mp4", ".mkv" or ".avi" (any case) ends at [end] of [url]. */
    private fun videoExtBefore(url: String, end: Int): Boolean {
        val i = end - 4
        return i >= 0 && url[i] == '.' &&
            (url.regionMatches(i + 1, "mp4", 0, 3, ignoreCase = true) ||
             url.regionMatches(i + 1, "mkv", 0, 3, ignoreCase = true) ||
             url.regionMatches(i + 1, "avi", 0, 3, ignoreCase = true))
    }
    private val Q4K = Regex("""\b(4K|UHD|2160p?)\b""", RegexOption.IGNORE_CASE)
    private val QFHD = Regex("""\b(FHD|1080[pi]?)\b""", RegexOption.IGNORE_CASE)
    private val QHD = Regex("""\b(HD|720p?)\b""", RegexOption.IGNORE_CASE)

    /**
     * Cheap necessary condition for a quality word ("4K", "UHD", "2160", "FHD", "1080", "HD", "720"): most names have none,
     * so the three regular expressions only run when this passes (measured: ~25 % of the parse time on large lists).
     */
    internal fun mayHaveQuality(s: String): Boolean {
        val n = s.length
        var i = 0
        while (i < n) {
            when (s[i]) {
                '4' -> if (i + 1 < n && (s[i + 1] == 'k' || s[i + 1] == 'K')) return true
                '2' -> if (s.startsWith("2160", i)) return true
                '7' -> if (s.startsWith("720", i)) return true
                '1' -> if (s.startsWith("1080", i)) return true
                'U', 'u' -> if (i + 2 < n && (s[i + 1] == 'h' || s[i + 1] == 'H') && (s[i + 2] == 'd' || s[i + 2] == 'D')) return true
                'H', 'h' -> if (i + 1 < n && (s[i + 1] == 'd' || s[i + 1] == 'D')) return true
            }
            i++
        }
        return false
    }

    /**
     * [groupMay] = [mayHaveQuality] of [group] (T-108 (F58): the parser keeps it per category instead of per line).
     * T-135: [groupLevel] = [levelOf] of [group], kept per category too (negative: not known yet). The three patterns used
     * to run on "$name $group"; none of them can match across the space, so a pattern matches that text exactly when it
     * matches the name or the category, and the result is the higher of the two levels (ParseFastLogicTest).
     */
    internal fun quality(name: String, group: String, groupMay: Boolean = mayHaveQuality(group), groupLevel: Int = -1): String? {
        if (!groupMay && !mayHaveQuality(name)) return null
        val g = if (groupLevel >= 0) groupLevel else levelOf(group)
        val level = if (g == 3) 3 else maxOf(g, levelOf(name))
        return when (level) { 3 -> "4K"; 2 -> "FHD"; 1 -> "HD"; else -> null }
    }

    /** T-135: 3 = a 4K word, 2 = a full HD word, 1 = an HD word, 0 = none (plain ASCII without the regular expressions). */
    internal fun levelOf(s: String): Int {
        val fast = ParseFastLogic.qualityLevel(s)
        if (fast >= 0) return fast
        return when {
            Q4K.containsMatchIn(s) -> 3
            QFHD.containsMatchIn(s) -> 2
            QHD.containsMatchIn(s) -> 1
            else -> 0
        }
    }

    private fun rank(q: String?) = when (q) { "4K" -> 4; "FHD" -> 3; "HD" -> 2; else -> 1 }

    /**
     * Value of `key="…"` in an #EXTINF line (the first occurrence, as the regular expression `key="([^"]*)"` would find it).
     * Plain text search instead of a regular expression: it runs 3 times for every entry.
     */
    private fun attr(line: String, key: String): String? {
        val tag = key + "=\""
        val at = line.indexOf(tag)
        if (at < 0) return null
        val from = at + tag.length
        val end = line.indexOf('"', from)
        return if (end < 0) null else line.substring(from, end)
    }

    private fun epgFromHeader(first: String?): List<String> {
        if (first == null) return emptyList()
        return listOf("url-tvg", "x-tvg-url").mapNotNull { attr(first, it) }
            .flatMap { it.split(',') }.map { it.trim() }.filter { it.startsWith("http") }
    }

    fun epgUrls(text: String): List<String> =
        epgFromHeader(text.lineSequence().firstOrNull { it.startsWith("#EXTM3U") })

    private fun clean(raw: String): String {
        // T-068: each regular expression only runs when its cheap necessary condition holds (same result, the profile of a
        // 205,000-entry list on the JVM showed clean() as the largest part of parsing)
        var t = if (raw.indexOf('|') >= 0 || raw.indexOf(':') >= 0) removePrefix(raw) else raw
        t = LangTagLogic.stripDashTag(t)
        if (t.indexOf('(') >= 0 || t.indexOf('[') >= 0) t = t.replace(BRACKETS, "")
        if (mayHaveTag(t)) t = t.replace(TAGS, "")
        if (hasDoubleSpace(t)) t = t.replace(SPACES, " ")
        t = trimEnds(t)
        return if (t.isBlank()) raw.trim() else t
    }

    /** T-309: `raw.replace(PREFIX, "")`; plain ASCII is cut without the regular expression (same result, ParseFastLogicTest). */
    internal fun removePrefix(raw: String): String {
        val o = IntArray(1)
        return when (ParseFastLogic.prefixEnd(raw, o)) {
            ParseFastLogic.NO -> raw
            ParseFastLogic.YES -> raw.substring(o[0])
            else -> raw.replace(PREFIX, "")
        }
    }

    /** T-309: `t.trim().trim('-', '|', ':', '.', ' ')` with index limits instead of two copies and a vararg array. */
    internal fun trimEnds(t: String): String {
        var s = 0
        var e = t.length
        while (s < e && t[s].isWhitespace()) s++
        while (e > s && t[e - 1].isWhitespace()) e--
        while (s < e && trimChar(t[s])) s++
        while (e > s && trimChar(t[e - 1])) e--
        return if (s == 0 && e == t.length) t else t.substring(s, e)
    }

    private fun trimChar(c: Char): Boolean = c == '-' || c == '|' || c == ':' || c == '.' || c == ' '

    private val TAG_WORDS = arrayOf("hevc", "h265", "multi", "german", "dual")

    /** Necessary condition for [TAGS]: one of its words' letters ("4k", "hd", "hevc", "h265", "1080", "720", "multi", "german", "dual"). */
    internal fun mayHaveTag(s: String): Boolean {
        if (mayHaveQuality(s)) return true
        return when (ParseFastLogic.containsFold(s, TAG_WORDS)) {
            ParseFastLogic.YES -> true
            ParseFastLogic.NO -> false
            else -> s.contains("hevc", true) || s.contains("h265", true) || s.contains("multi", true) ||
                s.contains("german", true) || s.contains("dual", true)
        }
    }

    /** Necessary condition for [SPACES] (`\s{2,}`): two whitespace characters in a row. */
    internal fun hasDoubleSpace(s: String): Boolean {
        var prev = false
        for (ch in s) {
            val w = ch == ' ' || ch == '\t' || ch == '\n' || ch == '\u000B' || ch == '\u000C' || ch == '\r'
            if (w && prev) return true
            prev = w
        }
        return false
    }

    private fun isSeparator(n: String): Boolean {
        val t = n.trim()
        return t.isEmpty() || t.startsWith("***") || t.startsWith("---") || t.startsWith("===") ||
            t.startsWith("###") || t.startsWith("___")
    }

    fun parse(text: String): List<Item> = parseLines(text.lineSequence()).items

    /**
     * Reads line by line from a Reader. This way the whole list never has to sit in memory as a single String.
     * [sink] (T-108b): also receives every title as it is created (the playlist database writer); null = not used.
     */
    fun parseStream(
        reader: java.io.Reader, hidden: Set<String> = emptySet(), check: (() -> Unit)? = null,
        keep: ((Item) -> Boolean)? = null, allLangs: Boolean = false, spill: SpillCtl? = null,
        live: NewChannelsLogic.Collector? = null, sink: ((Item) -> Unit)? = null
    ): ParsedPlaylist =
        LinePump(reader).use { parseLines(it.lines(), hidden, check, keep, allLangs, spill, live, sink) }

    /** Quick pass without creating titles: how many titles and how much data per language (for the language selection). */
    fun scanStream(reader: java.io.Reader, check: (() -> Unit)? = null): PlaylistScan =
        LinePump(reader).use { pump ->
            val lines = pump.lines()
            val st = Stats()
            val langOf = LangOf(StringPool())
            var n = 0
            entries(lines, check) { e -> n++; classify(e, st, langOf) }
            PlaylistScan(st.counts(), st.bytes, n)
        }

    /**
     * T-109c: one quick pass for the content choice: every category exactly as the parser names it ([Entry.group]), with
     * its number of entries per kind and its language (from the category name, for live channels also from the first
     * channel name). Nothing is collected per entry. Series count their episodes.
     */
    fun scanCategories(reader: java.io.Reader, check: (() -> Unit)? = null): List<ContentChoiceLogic.Category> =
        LinePump(reader).use { pump ->
            val counts = LinkedHashMap<String, IntArray>()   // live, movies, series
            val sample = HashMap<String, String>()
            var lastGroup: String? = null
            var last: IntArray? = null
            entries(pump.lines(), check) { e ->
                if (isSeparator(e.name)) return@entries
                val a = if (e.group == lastGroup) last!! else counts.getOrPut(e.group) { IntArray(3) }.also {
                    lastGroup = e.group; last = it
                    if (!sample.containsKey(e.group)) sample[e.group] = e.name
                }
                if (isLiveUrl(e.url)) a[0]++ else if (e.url.contains("/series/") || (mayBeEpisode(e.name) && seMatch(e.name) != null)) a[2]++ else a[1]++
            }
            counts.map { (g, a) ->
                val kind = if (a[0] >= a[1] && a[0] >= a[2]) Kind.LIVE else if (a[2] > a[1]) Kind.SERIES else Kind.MOVIE
                ContentChoiceLogic.Category(g, kind, a[0] + a[1] + a[2], LangTagLogic.of(g, sample[g] ?: "", kind == Kind.LIVE))
            }
        }

    /** An entry of the list: the #EXTINF line is only split further on demand (logo, tvg-id). */
    private class Entry(val info: String, val name: String, val group: String, val url: String, val hdr: String? = null) {
        /**
         * T-379a: the address the player gets: [url] plus the header tags of the entry as a normalized pipe suffix. [url] itself
         * stays as the playlist wrote it, because the id of an item is its hash (favourites and history keep working).
         */
        fun playUrl(): String = if (hdr == null) url else StreamHeaderLogic.merge(url, hdr)
        /** T-175 (#255): display title of movies and channels (whole text after the first unquoted comma); kind, season and series key still use [name]. */
        fun title(): String = M3uNameLogic.displayTitle(info, name)   // a function, not a stored value: no extra field per entry of a large list
    }

    /** Counts titles and amount of data per language; series count once per language (not every episode). */
    private class Stats {
        val titles = HashMap<String, Int>()
        val bytes = HashMap<String, Long>()
        val series = HashSet<String>()
        fun add(lang: String, size: Int, seriesKey: String?) {
            bytes[lang] = (bytes[lang] ?: 0L) + size
            if (seriesKey == null || series.add(lang + "\u0001" + seriesKey)) titles[lang] = (titles[lang] ?: 0) + 1
        }

        // T-108 (F28): episode lines of one series follow each other; the same name and language again counts nothing new
        private var lastRaw: String? = null
        private var lastLang: String? = null

        /** [add] for a series line whose name (before trim and lower case) is [raw]: the key is built only for a new name. */
        fun addSeries(lang: String, size: Int, raw: String) {
            if (raw == lastRaw && lang == lastLang) { bytes[lang] = (bytes[lang] ?: 0L) + size; return }
            lastRaw = raw; lastLang = lang
            add(lang, size, raw.trim().lowercase())
        }
        fun counts(): Map<String, Int> = titles
    }

    /** What is determined when parsing an entry: kind, language, season/episode. */
    private class Kinded(val kind: Kind, val lang: String, val se: Se?)

    /**
     * T-572: [entries] also calls the check after this many lines without one, so a large file without entries (a web page) can
     * be cancelled. A list with up to nine lines per entry is still checked every 2,000 entries and no more often.
     */
    internal const val CHECK_LINES = 20_000

    /** Goes through the lines and reports each entry individually – nothing is collected. */
    private inline fun entries(lines: Sequence<String>, noinline check: (() -> Unit)?, onHeader: (String) -> Unit = {}, onEntry: (Entry) -> Unit) {
        var info: String? = null
        var name: String? = null
        var group = "Sonstige"
        var extGroup: String? = null   // #145: a "#EXTGRP:" line applies until the next one
        var titleGroup = false
        var header = false
        var k = 0
        val hdrTags = StreamHeaderLogic.Collector()   // T-379a: #EXTVLCOPT / #KODIPROP / #EXTHTTP / #EXTINF attributes of the next address
        var first = true
        var unchecked = 0   // T-572: lines since the last [check]
        for (line in lines) {
            if (++unchecked >= CHECK_LINES) { unchecked = 0; check?.invoke() }
            // T-572: a byte order mark before the first line would hide the header (or the first #EXTINF line)
            val l = if (first) { first = false; line.removePrefix("\uFEFF").trim() } else line.trim()
            if (!header && l.startsWith("#EXTM3U")) { header = true; onHeader(l) }
            if (l.startsWith("#EXTINF")) {
                hdrTags.info(l)
                info = l
                name = l.substringAfterLast(',').trim()
                val g = attr(l, "group-title")?.ifBlank { null } ?: M3uGroupLogic.fromInfo(l)
                titleGroup = g != null
                group = g ?: extGroup ?: "Sonstige"
            } else if (l.startsWith("#EXTGRP:", ignoreCase = true)) {
                extGroup = M3uGroupLogic.fromExtGrp(l)
                if (!titleGroup && info != null) group = extGroup ?: "Sonstige"
            } else if (l.startsWith("#")) {
                hdrTags.tag(l)
            } else if (l.isNotEmpty()) {
                val n = name
                val inf = info
                val hdr = hdrTags.take()   // also resets the tags, so they never reach the next entry
                if (n != null && inf != null) {
                    onEntry(Entry(inf, n, group, l, hdr))
                    if (++k % 2000 == 0) { unchecked = 0; check?.invoke() }
                }
                name = null; info = null; extGroup = null
            }
        }
    }

    /**
     * Address of a live channel: contains "/live/" (Xtream "…/live/user/pass/123.ts", Stalker "stalker://…/live/…")
     * or is the Xtream form without it ("…/user/pass/123", see [LiveUrlLogic.isXtreamLiveTail])
     * and is not a video file (a plain web server folder named "live" with .mp4 files stays a movie).
     */
    internal fun isLiveUrl(url: String): Boolean = !isVideoFile(url) && LiveUrlLogic.isLive(url)

    /** The episode pattern needs an "S" directly followed by a digit; names without it skip the regular expression. */
    internal fun mayBeEpisode(name: String): Boolean {
        var i = name.indexOf('S')
        var j = name.indexOf('s')
        while (i >= 0 || j >= 0) {
            val k = if (i < 0) j else if (j < 0) i else minOf(i, j)
            if (k + 1 < name.length && name[k + 1] in '0'..'9') return true
            if (k == i) i = name.indexOf('S', k + 1) else j = name.indexOf('s', k + 1)
        }
        return false
    }

    /** Kind and language of an entry; counts it in [st]. null = separator, skipped. */
    private fun classify(e: Entry, st: Stats, langOf: LangOf): Kinded? {
        if (isSeparator(e.name)) return null
        val m = if (mayBeEpisode(e.name)) seMatch(e.name) else null
        val isSeriesUrl = e.url.contains("/series/")
        val isMovie = e.url.contains("/movie/") || isVideoFile(e.url) || langOf.vod(e.group)
        // Channels with a live address are always live, even in groups like "ENGLISH | PREMIUM MOVIES" or
        // "EU | DE | Movies and Series" (24/7 movie channels). Before, the category name made them movies, so they
        // were missing from Live TV (and hidden completely with "Live TV only"). Applies to Stalker and Xtream addresses.
        val liveUrl = isLiveUrl(e.url)
        val kind = if (liveUrl) Kind.LIVE else if (m != null || isSeriesUrl) Kind.SERIES else if (isMovie) Kind.MOVIE else Kind.LIVE
        val lang = langOf.of(e.group, e.name, kind == Kind.LIVE)
        if (kind == Kind.SERIES) st.addSeries(lang, e.info.length + e.url.length + 2, m?.groupValues?.get(1) ?: e.name)
        else st.add(lang, e.info.length + e.url.length + 2, null)
        return Kinded(kind, lang, m)
    }

    /** Episode of a series when merging at the end (only for one series at a time in memory). */
    private class EpRaw(val season: Int, val num: Int, val url: String, val label: String, val q: String?, val lang: String?)

    /**
     * Episodes of a series while parsing – without an object per episode: numbers in fields, address ends as bytes
     * one after another, beginnings/labels/languages as references to shared texts. Saves a good 30 MB at the peak when parsing large lists
     * (580,000 episodes).
     */
    private class SeriesAcc(
        val title: String, val logo: String?, val group: String, val q: String?, val lang: String,
        val dist: String? = null, val placeholder: Boolean = false,
        /** T-108 (F22): number of this series in the order first seen (key of its episodes in an [EpisodeSpill]). */
        val id: Int = 0
    ) {
        /** T-227d: the provider's TMDB id, the first non-zero value of the series' entries; 0 = none. */
        var tmdb = 0
        /** T-368 (#434): the provider's date of the series (newest value of its entries); 0 = none. */
        var added = 0L
        /** T-067: split off from the first series of the same name (then its year or country tells them apart). */
        var split = false
        var n = 0
        /** T-572: episodes with room at the start: a placeholder series (Xtream, Stalker) nearly always has just one. */
        private val room = if (placeholder) 1 else 4
        var ss = IntArray(room)
        var nn = IntArray(room)
        var pre = arrayOfNulls<String>(room)
        var lab = arrayOfNulls<String>(room)
        var qq = arrayOfNulls<String>(room)
        var vl = arrayOfNulls<String>(room)
        var sufEnd = IntArray(room)
        var suf = if (placeholder) NO_BYTES else ByteArray(32)
        var sufLen = 0
        var done = false

        fun add(season: Int, num: Int, p: String, url: String, label: String, q: String?, lang: String?) {
            if (n == ss.size) {
                val c = n * 2
                ss = ss.copyOf(c); nn = nn.copyOf(c); pre = pre.copyOf(c); lab = lab.copyOf(c); qq = qq.copyOf(c); vl = vl.copyOf(c); sufEnd = sufEnd.copyOf(c)
            }
            val b = url.substring(p.length).toByteArray(Charsets.UTF_8)
            if (sufLen + b.size > suf.size) suf = suf.copyOf(maxOf(suf.size * 2, sufLen + b.size))
            System.arraycopy(b, 0, suf, sufLen, b.size)
            sufLen += b.size
            ss[n] = season; nn[n] = num
            pre[n] = p; lab[n] = label; qq[n] = q; vl[n] = lang
            sufEnd[n] = sufLen
            n++
        }

        /** All episodes as a simple list (only briefly, when merging this one series). */
        fun raw(): ArrayList<EpRaw> {
            val out = ArrayList<EpRaw>(n)
            for (i in 0 until n) {
                val start = if (i == 0) 0 else sufEnd[i - 1]
                val url = pre[i] + String(suf, start, sufEnd[i] - start, Charsets.UTF_8)
                out.add(EpRaw(ss[i], nn[i], url, lab[i]!!, qq[i], vl[i]))
            }
            return out
        }

        /** T-108 (F22): episodes already written to an [EpisodeSpill]; [total] counts all (the episode number default uses it). */
        var moved = 0
        val total: Int get() = moved + n

        /** T-108 (F22): the episodes collected since the last time handed to [s] as blocks, then the arrays emptied. */
        fun moveTo(s: EpisodeSpill): Int {
            if (n == 0) return 0
            val l = raw()
            s.put(id, l.map { EpisodeSpill.Ep(it.season, it.num, it.url, it.label, it.q, it.lang) })
            moved += n
            n = 0
            ss = IntArray(room); nn = IntArray(room); pre = arrayOfNulls(room); lab = arrayOfNulls(room); qq = arrayOfNulls(room); vl = arrayOfNulls(room); sufEnd = IntArray(room)
            suf = if (placeholder) NO_BYTES else ByteArray(32); sufLen = 0
            return l.size
        }

        fun free() { done = true; n = 0; ss = NO_INTS; nn = NO_INTS; pre = NO_TEXTS; lab = NO_TEXTS; qq = NO_TEXTS; vl = NO_TEXTS; sufEnd = NO_INTS; suf = NO_BYTES }
    }

    // T-572: shared empty arrays instead of eight new ones per series
    private val NO_INTS = IntArray(0)
    private val NO_TEXTS = arrayOfNulls<String>(0)
    private val NO_BYTES = ByteArray(0)

    private fun epTitle(n: Int): String = EpTitles.of(n)

    /**
     * Reads the list in one pass. Hidden languages ([hidden]) are only counted but not created –
     * so a list with 800,000 entries needs only as much memory as the chosen languages.
     * [check] is called every 2,000 entries (progress, abort, memory guard), see also [CHECK_LINES].
     * [sink] (T-108b) gets every title that goes into the result, in the same order (series at the end).
     */
    fun parseLines(
        lines: Sequence<String>, hidden: Set<String> = emptySet(), check: (() -> Unit)? = null,
        // T-108 (F10): [allLangs] stays before [sink], so a trailing lambda of existing callers still means [sink]
        keep: ((Item) -> Boolean)? = null, allLangs: Boolean = false, spill: SpillCtl? = null,
        // T-632: [live] gets every channel of the list, also the ones the language or content choice leaves out
        live: NewChannelsLogic.Collector? = null, sink: ((Item) -> Unit)? = null
    ): ParsedPlaylist {
        // T-108 (F10): [allLangs] (database mode): entries of hidden languages are not left out but handed on as well (the
        // database keeps every language, the caller's window drops them). Their series are grouped per language ("partition"),
        // so the series of the shown languages are exactly those of a parse without [allLangs]; series names found in more
        // than one language are recorded ([ParsedPlaylist.cross]) so a later language change knows when the stored grouping
        // is still exact. Without [allLangs] nothing changes.
        val pool = StringPool()
        val langOf = LangOf(pool)
        val st = Stats()
        val out = ArrayList<Item>()
        // T-108f: [keep] = false leaves a title out of the result (database mode: the sink keeps it); null = keep all
        fun emit(i: Item) { if (keep == null || keep(i)) out.add(i); sink?.invoke(i) }
        val series = LinkedHashMap<String, SeriesAcc>()
        var header: String? = null
        var headCu: CatchupInfo? = null
        val catchup = HashMap<String, CatchupInfo>()
        val mergeSeasons = LangTagLogic.MERGE_SEASONS in hidden   // #151
        val cut = CategoryCut.of(hidden)   // T-109c: categories the user left out (null = none)
        val cross = if (allLangs) CatalogModeLogic.Cross() else null

        var nEntries = 0; var nSep = 0; var nLang = 0; var nMode = 0; var nEp = 0; var nJoin = 0; var nCut = 0
        // T-108 (F22): [spill] (database mode only): once its memory guard asks for it, the collected episodes go to device
        // storage and every later one too; the series are built from it at the end in the same order. Null: as before.
        var spilled: EpisodeSpill? = null
        // T-108 (F28): the last series name and label (episode lines of one series follow each other)
        var memoRaw: String? = null; var memoClean = ""; var memoDist: String? = null
        var memoBaseOf: String? = null; var memoBase = ""
        var memoVl: String? = null; var memoQ: String? = null; var memoGroup: String? = null; var memoLabel = ""
        var qGroupOf: String? = null; var qGroupMay = false   // T-108 (F58): quality word check of the last category
        var qGroupLevel = -1   // T-135: quality level of the last category (-1: not known yet)
        val chk: (() -> Unit)? = if (spill == null) check else ({
            check?.invoke()
            if (spill.want) {
                val s = spilled ?: spill.open().also { spilled = it }
                var moved = 0L
                for (a in series.values) if (!a.done) moved += a.moveTo(s)
                spill.moved += moved
                spill.flushes++
                spill.want = false
            }
        })
        try {
        entries(lines, chk, onHeader = { header = it; headCu = CatchupLogic.fromInfo(it, "") }) { e ->
            nEntries++
            val kd = classify(e, st, langOf) ?: run { nSep++; return@entries }
            if (kd.kind == Kind.LIVE) live?.add(TitleText.decode(e.title()), e.url)
            // T-109c: a category the user left out is not read further (it stays counted in the language numbers above)
            if (cut != null && e.group in cut) { nCut++; return@entries }
            var part = ""
            if (LangTagLogic.hides(hidden, kd.lang, kd.kind)) {
                if (kd.lang in hidden) nLang++ else nMode++
                if (!allLangs || !CatalogModeLogic.onlyLangHidden(hidden, kd.lang, kd.kind)) return@entries
                part = CatalogModeLogic.partOf(kd.lang)
            }
            if (kd.kind == Kind.SERIES && part.isEmpty()) nEp++
            val group = pool.of(e.group)
            if (group !== qGroupOf) { qGroupOf = group; qGroupMay = mayHaveQuality(group); qGroupLevel = -1 }
            val q = if (!qGroupMay && !mayHaveQuality(e.name)) null else {
                if (qGroupLevel < 0) qGroupLevel = levelOf(group)
                quality(e.name, e.group, true, qGroupLevel)
            }
            when (kd.kind) {
                Kind.SERIES -> {
                    val m = kd.se
                    // Key (= series ID) as before from the cleaned name, so Resume/My list are preserved
                    val rawName = m?.groupValues?.get(1) ?: e.name
                    // T-108 (F28): the episode lines of one series repeat its name: clean it (and find its year or country) once
                    if (rawName != memoRaw) { memoRaw = rawName; memoClean = clean(rawName); memoDist = SeriesKeyLogic.distinguisher(rawName) }
                    var cleaned = memoClean
                    var season = m?.groupValues?.get(2)?.toIntOrNull() ?: 1
                    // #151: a provider series that is one season of a show ("Show S02") joins the other seasons of that show
                    var seasonOf = false
                    if (mergeSeasons && e.url.endsWith("." + XtreamLogic.LAZY_EXT)) {
                        SeasonMergeLogic.split(cleaned)?.let { (b, s) -> cleaned = b; season = s; seasonOf = true; nJoin++ }
                    }
                    val base = if (cleaned === memoBaseOf) memoBase else cleaned.lowercase().also { memoBaseOf = cleaned; memoBase = it }
                    if (allLangs) cross?.add(base, kd.lang)
                    // T-067: same name, but another provider series (placeholder in another category, or other year or
                    // country): own key. The first one keeps its key, title and year, so its ID and data stay the same.
                    // A season joined by #151 is never split off again.
                    val dist = memoDist
                    val ph = SeriesKeyLogic.isPlaceholder(e.url)
                    var key = base
                    val first = series[part + base]
                    if (!seasonOf && first != null && SeriesKeyLogic.differs(first.group, first.dist, first.placeholder, group, dist, ph)) {
                        key = SeriesKeyLogic.altKey(base, group, dist, first.group != group)
                    }
                    // T-108 (F28): the title is made only for a new series
                    val acc = series.getOrPut(part + key) {
                        SeriesAcc(TitleText.title(cleaned), attr(e.info, "tvg-logo")?.ifBlank { null }, group, q, kd.lang, dist, ph, series.size)
                            .also { if (key != base) it.split = true }
                    }
                    if (acc.done) return@entries
                    if (acc.tmdb == 0) acc.tmdb = attr(e.info, "tmdb")?.toIntOrNull()?.takeIf { it > 0 } ?: 0
                    attr(e.info, "added")?.toLongOrNull()?.let { if (it > acc.added) acc.added = it }
                    val num = m?.groupValues?.get(3)?.toIntOrNull() ?: (acc.total + 1)
                    val vl = pool.ofOrNull(langPrefix(e.name))
                    val label = if (vl === memoVl && q === memoQ && group === memoGroup) memoLabel
                    else pool.of(listOfNotNull(vl, q, group.take(18)).joinToString(" · ")).also { memoVl = vl; memoQ = q; memoGroup = group; memoLabel = it }
                    acc.add(season, num, pool.of(EpisodeTable.prefixOf(e.url)), e.playUrl(), label, q, vl)
                }
                Kind.MOVIE -> {
                    val title = e.title()
                    val year = (yearIn(e.name) ?: if (title == e.name) null else yearIn(title))?.groupValues?.get(1)?.toIntOrNull()
                    emit(Item(IdAlias.idOf(e.url), Kind.MOVIE, TitleText.title(clean(title)), year, e.playUrl(),
                        attr(e.info, "tvg-logo")?.ifBlank { null }, group, quality = q, lang = kd.lang,
                        added = attr(e.info, "added")?.toLongOrNull() ?: 0L,
                        tmdb = attr(e.info, "tmdb")?.toIntOrNull()?.takeIf { it > 0 } ?: 0))
                }
                Kind.LIVE -> {
                    val id = IdAlias.idOf(e.url)   // T-170 (#227): stays the same when the login of the playlist changes
                    emit(Item(id, Kind.LIVE, TitleText.decode(e.title()), null, e.playUrl(),
                        attr(e.info, "tvg-logo")?.ifBlank { null }, group, quality = q,
                        tvgId = attr(e.info, "tvg-id")?.ifBlank { null }, lang = kd.lang))
                    CatchupLogic.fromInfo(e.info, e.url, headCu)?.let { catchup[id] = it }
                }
            }
        }

        var built = 0
        for ((pkey, acc) in series) {
            if (acc.done) continue
            // T-108 (F23): database mode: the memory guard also runs while the series are built (it can move the episodes of
            // the series not built yet, or make the window smaller)
            if (spill != null && ++built % 200 == 0) chk?.invoke()
            val key = CatalogModeLogic.keyOf(pkey)   // T-108 (F10): without the language partition
            val sp = spilled
            // T-108 (F22): the blocks written to the spill first (collected earlier), then what is still in memory
            val raw = if (sp == null || acc.moved == 0) acc.raw()
            else sp.episodes(acc.id).mapTo(ArrayList()) { EpRaw(it.season, it.num, it.url, it.label, it.q, it.lang) }.also { it.addAll(acc.raw()) }
            acc.free()   // release immediately: episodes are rebuilt series by series
            raw.sortWith(compareBy({ it.season }, { it.num }))
            val eps = ArrayList<Episode>()
            var i = 0
            while (i < raw.size) {
                var j = i + 1
                while (j < raw.size && raw[j].season == raw[i].season && raw[j].num == raw[i].num) j++
                if (j - i == 1) {
                    val r = raw[i]
                    // Only one source: no list of its own (saves a lot of memory with 100,000+ episodes; pickVariant then takes url/quality of the episode)
                    eps.add(Episode(r.season, r.num, epTitle(r.num), r.url, emptyList(), r.q))
                } else {
                    val vars = raw.subList(i, j).sortedByDescending { rank(it.q) }.map { Variant(it.url, it.label, it.q, it.lang) }
                    eps.add(Episode(raw[i].season, raw[i].num, epTitle(raw[i].num), vars[0].url, vars, vars[0].quality))
                }
                i = j
            }
            // T-067: a series split off from the first one of its name: the year goes into the year field, a country into the
            // title ("The Office (UK)"). The first series stays exactly as before.
            val year = if (acc.split) SeriesKeyLogic.yearOf(acc.dist) else null
            val title = if (acc.split && acc.dist != null && year == null) "${acc.title} (${acc.dist})" else acc.title
            emit(Item("s_$key", Kind.SERIES, title, year, "", acc.logo, acc.group, EpisodeTable.of(eps, pool), acc.q, lang = acc.lang, tmdb = acc.tmdb, added = acc.added))
        }
        out.trimToSize()
        lastSeasonJoins = nJoin
        return ParsedPlaylist(out, epgFromHeader(header), st.counts(), st.bytes, catchup, ParseReport(nEntries, nSep, nLang, nMode, nEp, nCut), cross?.sets())
        } finally {
            spilled?.close()   // T-108 (F22): the temporary episode storage is removed in every case
        }
    }
}
