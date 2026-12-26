package com.ipvio.stream

import com.ipvio.stream.M3uParser.Se
import com.ipvio.stream.M3uParser.hasDoubleSpace
import com.ipvio.stream.M3uParser.isLiveUrl
import com.ipvio.stream.M3uParser.isVideoFile
import com.ipvio.stream.M3uParser.langPrefix
import com.ipvio.stream.M3uParser.levelOf
import com.ipvio.stream.M3uParser.mayBeEpisode
import com.ipvio.stream.M3uParser.mayHaveQuality
import com.ipvio.stream.M3uParser.mayHaveTag
import com.ipvio.stream.M3uParser.quality
import com.ipvio.stream.M3uParser.removePrefix
import com.ipvio.stream.M3uParser.seMatch
import com.ipvio.stream.M3uParser.trimEnds

/**
 * T-572: the parser as it was before T-572 (commit 085baef9), for [ParserSameOutputTest]. Copied without changes; only the functions
 * T-572 does not touch and that can be reached (patterns, quality, live address) are taken from [M3uParser] itself.
 * When the parser changes on purpose later, make the same change here or delete both files.
 */
internal object OldM3uParser {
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

    private val YEAR = Regex("""[\(\[]((?:19|20)\d{2})[\)\]]""")
    /** T-573: [YEAR] in [s]; the regular expression only runs when there is a bracket. */
    private fun yearIn(s: String): MatchResult? = if (s.indexOf('(') < 0 && s.indexOf('[') < 0) null else YEAR.find(s)
    private val BRACKETS = Regex("""[\(\[][^\)\]]*[\)\]]""")
    private val TAGS = Regex("""\b(4K|UHD|FHD|HD|HEVC|H265|1080p|720p|MULTI|GERMAN|DUAL)\b""", RegexOption.IGNORE_CASE)
    private val SPACES = Regex("""\s{2,}""")
    private val VOD_GROUP = Regex("""film|movie|vod|kino|cinema""", RegexOption.IGNORE_CASE)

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

    private fun isSeparator(n: String): Boolean {
        val t = n.trim()
        return t.isEmpty() || t.startsWith("***") || t.startsWith("---") || t.startsWith("===") ||
            t.startsWith("###") || t.startsWith("___")
    }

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
        for (line in lines) {
            val l = line.trim()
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
                    if (++k % 2000 == 0) check?.invoke()
                }
                name = null; info = null; extGroup = null
            }
        }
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
        var ss = IntArray(4)
        var nn = IntArray(4)
        var pre = arrayOfNulls<String>(4)
        var lab = arrayOfNulls<String>(4)
        var qq = arrayOfNulls<String>(4)
        var vl = arrayOfNulls<String>(4)
        var sufEnd = IntArray(4)
        var suf = ByteArray(32)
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
            ss = IntArray(4); nn = IntArray(4); pre = arrayOfNulls(4); lab = arrayOfNulls(4); qq = arrayOfNulls(4); vl = arrayOfNulls(4); sufEnd = IntArray(4); suf = ByteArray(32); sufLen = 0
            return l.size
        }

        fun free() { done = true; n = 0; ss = IntArray(0); nn = IntArray(0); pre = arrayOfNulls(0); lab = arrayOfNulls(0); qq = arrayOfNulls(0); vl = arrayOfNulls(0); sufEnd = IntArray(0); suf = ByteArray(0) }
    }

    private fun epTitle(n: Int): String = EpTitles.of(n)

    /**
     * Reads the list in one pass. Hidden languages ([hidden]) are only counted but not created –
     * so a list with 800,000 entries needs only as much memory as the chosen languages.
     * [check] is called every 2,000 entries (progress, abort, memory guard).
     * [sink] (T-108b) gets every title that goes into the result, in the same order (series at the end).
     */
    fun parseLines(
        lines: Sequence<String>, hidden: Set<String> = emptySet(), check: (() -> Unit)? = null,
        // T-108 (F10): [allLangs] stays before [sink], so a trailing lambda of existing callers still means [sink]
        keep: ((Item) -> Boolean)? = null, allLangs: Boolean = false, spill: SpillCtl? = null, sink: ((Item) -> Unit)? = null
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

        var nEntries = 0; var nSep = 0; var nLang = 0; var nMode = 0; var nEp = 0; var nJoin = 0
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
            // T-109c: a category the user left out is not read further (it stays counted in the language numbers above)
            if (cut != null && e.group in cut) { nMode++; return@entries }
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
        return ParsedPlaylist(out, epgFromHeader(header), st.counts(), st.bytes, catchup, ParseReport(nEntries, nSep, nLang, nMode, nEp), cross?.sets())
        } finally {
            spilled?.close()   // T-108 (F22): the temporary episode storage is removed in every case
        }
    }
}
