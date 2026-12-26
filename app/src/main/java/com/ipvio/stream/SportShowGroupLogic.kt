package com.ipvio.stream

import java.text.Normalizer
import java.util.Locale

/**
 * T-473: puts the sports shows of the TV guide together so that one game stands once, however many channels carry it. Pure logic,
 * no Android imports (`SportShowGroupLogicTest`).
 *
 * Two shows are the same game when the hub's own match of games to shows says so (the games of the results service, the rule of
 * [SportMatchLogic]), or when both titles name the same two teams ("A gegen B", "A - B", "A vs. B, Serie A"). In both cases they
 * must start close together ([START_TOLERANCE_SEC], pre-game shows included) and be of the same kind: women, youth, second teams,
 * repeats, highlights and talk shows never join the game itself, and two different sports never join. In doubt two entries stay two.
 * Shows without two teams join only with the very same specific title at the same time.
 */
object SportShowGroupLogic {
    /** Latest minus earliest start inside one entry: a pre-game show of one channel and the kick-off on another. */
    const val START_TOLERANCE_SEC = 75 * 60L
    /** A show belongs to a game of the service only when it starts from this long before the kick-off … */
    const val GAME_EARLY_SEC = 90 * 60L
    /** … to this long after it; later it is a repeat. */
    const val GAME_LATE_SEC = 30 * 60L
    /** Shows without teams join only when they start this close together. */
    private const val SAME_TITLE_SEC = 5 * 60L

    /** A show of the guide: [sport] = the sport its title names, null = unknown. */
    class Show(val title: String, val desc: String, val start: Long, val end: Long, val sport: Int? = null)

    /** A game of the results service with its match keys (folded with [SportMatchLogic.norm]). */
    class Game(val key: String, val start: Long, val home: List<String>, val away: List<String>)

    /** The two teams of a title as written there. */
    class Pair2(val home: String, val away: String, internal val h: Set<String>, internal val a: Set<String>)

    /** One entry: [members] = positions in the list of shows, [game] = key of the service game, [pair] = the teams from a title. */
    class Group(val members: List<Int>, val game: String?, val pair: Pair2?, val start: Long, val variant: Set<Variant>)

    enum class Variant { WOMEN, YOUTH, RESERVE, REPEAT, HIGHLIGHTS, TALK }

    // ───────── folding ─────────

    private val RX_ACCENTS = Regex("[\\u0300-\\u036f]+")
    private val RX_OTHER = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    /** Lower case, accents removed, other signs → space, German ae/oe/ue folded. Every script is kept (other than [SportMatchLogic.norm]). */
    fun fold(s: String): String {
        val t = Normalizer.normalize(s.lowercase(Locale.ROOT).replace("ß", "ss"), Normalizer.Form.NFD).replace(RX_ACCENTS, "")
            .replace(RX_OTHER, " ").trim()
        return t.replace("ae", "a").replace("oe", "o").replace("ue", "u")
    }

    private fun words(s: String) = fold(s).split(' ').filter { it.isNotEmpty() }

    // ───────── names ─────────

    /** Spelling of a city → one spelling ("mailand", "milano" → "milan"). */
    private val cityOf: Map<String, String> = buildMap {
        for (g in SportMatchLogic.cityGroups) {
            val to = g.first()
            for (w in g) put(w, to)
        }
    }
    private val cityWords: Set<String> = cityOf.values.flatMapTo(HashSet()) { it.split(' ') }

    private fun cityFold(name: String): String {
        var t = " $name "
        for ((from, to) in cityOf) if (from != to && t.contains(" $from ")) t = t.replace(" $from ", " $to ")
        return t.trim()
    }

    /** Whole team names → one name ("man utd" → "manchester united"). */
    private val teamOf: Map<String, String> = buildMap {
        for (g in SportMatchLogic.teamGroups) {
            val first = g.first().let { if (it == "internazionale") "inter milan" else it }
            for (w in g) put(cityFold(w), cityFold(first))
        }
    }

    /** The words that name a team: club words ("FC", "1899") left out, one spelling for cities and for known short forms. */
    fun nameWords(name: String): Set<String> {
        val all = words(name)
        val core = all.filter { it !in SportMatchLogic.clubWords && !it.all(Char::isDigit) }.ifEmpty { all }
        val joined = cityFold(core.joinToString(" "))
        return (teamOf[joined] ?: teamOf[cityFold(all.joinToString(" "))] ?: joined).split(' ').filterTo(LinkedHashSet()) { it.isNotEmpty() && it !in SportMatchLogic.clubWords }
    }

    /** Same team: the same words, or one name only adds a city ("Lazio" and "Lazio Rom", but not "Milan" and "Inter Milan"). */
    fun sameName(x: Set<String>, y: Set<String>): Boolean {
        if (x.isEmpty() || y.isEmpty()) return false
        if (x == y) return true
        val (small, big) = if (x.size <= y.size) x to y else y to x
        return big.containsAll(small) && big.all { it in small || it in cityWords }
    }

    private fun samePair(p: Pair2, q: Pair2) =
        (sameName(p.h, q.h) && sameName(p.a, q.a)) || (sameName(p.h, q.a) && sameName(p.a, q.h))

    // ───────── kind of a show ─────────

    private fun rx(p: String) = Regex("(?<![\\p{L}\\p{N}])(?:$p)(?![\\p{L}\\p{N}])")

    private const val WOMEN = "frauen|frauenfussball|damen|women|womens|woman|femenino|femenina|feminino|feminin|feminine|femminile|kobiet|kadinlar|kadin|wsl|nwsl|женщины|женский|سيدات|السيدات|女子|נשים"
    private const val REPEAT = "wiederholung|wdh|wh|aufzeichnung|replay|relive|re live|rerun|repeat|encore|recorded|tekrar|powtorka|repeticion|rediffusion|replica|повтор|запись|إعادة|重播|録画"
    private const val HIGHLIGHTS = "highlights|highlight|zusammenfassung|kompakt|best of|resumen|resume|sintesi|ozet|skrot|rückblick|recap|alle tore|goals|обзор|ملخص|集锦"
    private const val TALK = "pressekonferenz|interview|interviews|doku|dokumentation|talk|analyse|analysis"

    /** A word list in the folded form of the titles ("frauen" is folded like every title). */
    private fun folded(list: String) = list.split('|').joinToString("|") { fold(it) }

    private val VARIANTS: List<kotlin.Pair<Variant, Regex>> by lazy {
        listOf(
            Variant.WOMEN to rx(folded(WOMEN)),
            Variant.YOUTH to rx("u ?1[3-9]|u ?2[0-3]|" + folded("youth|junior|juniors|junioren|jugend|primavera|juvenil|молодежка")),
            Variant.RESERVE to rx("ii|reserve|reserves|amateure|b team"),
            Variant.REPEAT to rx(folded(REPEAT)),
            Variant.HIGHLIGHTS to rx(folded(HIGHLIGHTS)),
            Variant.TALK to rx(folded(TALK))
        )
    }
    /** Words that say what kind of show it is; they are no part of a team name. */
    private val KIND_WORDS: Set<String> by lazy { listOf(WOMEN, REPEAT, HIGHLIGHTS, TALK).flatMapTo(HashSet()) { l -> folded(l).split('|').filter { ' ' !in it } } }
    private val RX_PAREN_W = Regex("\\((?:w|f|frauen|women)\\)", RegexOption.IGNORE_CASE)

    /** The kind of a show from its title; a description that starts with "repeat" marks a repeat too. */
    fun variants(title: String, desc: String = ""): Set<Variant> {
        val t = fold(title)
        val out = HashSet<Variant>()
        for ((v, r) in VARIANTS) if (r.containsMatchIn(t)) out.add(v)
        if (RX_PAREN_W.containsMatchIn(title)) out.add(Variant.WOMEN)
        if (desc.isNotEmpty()) {
            val d = fold(desc.take(24))
            if (d.startsWith("wiederholung") || d.startsWith("aufzeichnung") || d.startsWith("repeat") || d.startsWith("replay")) out.add(Variant.REPEAT)
        }
        return out
    }

    // ───────── the two teams of a title ─────────

    private val RX_BRACKETS = Regex("\\([^()]*\\)|\\[[^\\[\\]]*]")
    private val RX_TAGS = Regex("(?i)(?<![\\p{L}\\p{N}])(?:u?hd|fhd|4k|sd|hevc|live|ppv|neu|new)(?![\\p{L}\\p{N}])\\+?|\\p{So}|\\*")
    private val RX_SEGMENTS = Regex(":\\s|：|\\||,|;|•|·|»")
    private val RX_VERSUS = Regex("(?i)\\s+(?:gegen|vs\\.?|v\\.?|contre|contra|contro|против|проти|ضد|נגד)\\s+|\\s*(?:对阵|對陣|対|\\bVS\\b)\\s*")
    private val RX_DASH = Regex("\\s+[-–—]\\s+|\\s*[–—]\\s*|\\s+-(?=\\p{L})|(?<=\\p{L})-\\s+")
    private val NOISE: Set<String> by lazy { listOf(
        "live", "spieltag", "matchday", "runde", "round", "finale", "final", "halbfinale", "semifinal", "viertelfinale", "achtelfinale", "gruppe", "group",
        "liga", "league", "lig", "pokal", "cup", "copa", "coupe", "coppa", "topspiel", "spiel", "match", "konferenz", "vorbericht", "vorberichte", "countdown",
        "preview", "nachberichte", "highlights", "etappe", "stage", "teil", "folge", "episode", "magazin", "show", "sport", "sports", "aktuell", "uefa", "fifa",
        "dfl", "dfb", "serie", "bundesliga", "der", "die", "das", "the", "von", "aus", "of", "season", "saison", "playoffs", "playoff", "men", "herren", "männer",
        "frauen", "women", "damen"
    ).mapTo(HashSet()) { fold(it) } }
    private val COMPETITION_END = listOf("liga", "league", "pokal")

    /** A piece that names a competition or a sport, not a team ("Serie A", "3. Spieltag", "Fußball live"). */
    private fun noise(piece: String): Boolean = noiseSeen.getOrPut(piece) { isNoise(piece) }
    private val noiseSeen = object : java.util.LinkedHashMap<String, Boolean>(256, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Boolean>?) = size > 2000
    }.let { java.util.Collections.synchronizedMap(it) }

    private fun isNoise(piece: String): Boolean {
        var t = piece
        for (c in SportLogic.CATS) t = c.re.replace(t, " ")
        val w = words(t)
        // "Nordliga", "Inselpokal": a competition the list above does not know
        if (w.size == 1 && COMPETITION_END.any { w[0].endsWith(it) }) return true
        return w.all { it in NOISE || it in KIND_WORDS || it.all(Char::isDigit) || it.length == 1 }
    }

    private fun team(piece: String): kotlin.Pair<String, Set<String>>? {
        val shown = piece.trim().split(' ').filter { fold(it).let { f -> f.isEmpty() || f !in KIND_WORDS } }.joinToString(" ").trim('-', '–', '—', '.', '!', '?', ' ')
        if (shown.isEmpty() || shown.length > 40 || noise(shown)) return null
        val w = nameWords(shown)
        if (w.isEmpty() || w.size > 6 || w.all { it.all(Char::isDigit) }) return null
        return shown to w
    }

    private fun pairOf(home: String, away: String): Pair2? {
        val h = team(home) ?: return null
        val a = team(away) ?: return null
        return if (sameName(h.second, a.second)) null else Pair2(h.first, a.first, h.second, a.second)
    }

    /** The two teams [title] names, or null. */
    fun pair(title: String): Pair2? {
        val clean = title.replace(RX_BRACKETS, " ").replace(RX_TAGS, " ").replace(Regex("\\s+"), " ").trim()
        val segments = clean.split(RX_SEGMENTS).map { it.trim() }.filter { it.isNotEmpty() }
        for (s in segments) {
            val m = RX_VERSUS.find(s) ?: continue
            val left = s.substring(0, m.range.first).split(RX_DASH).last()
            val right = s.substring(m.range.last + 1).split(RX_DASH).first()
            pairOf(left, right)?.let { return it }
        }
        for (s in segments) {
            val pieces = s.split(RX_DASH).map { it.trim() }.filter { it.isNotEmpty() }
            val names = pieces.indices.filter { !noise(pieces[it]) }
            // The two names stand next to each other ("Tour - Stage 3 - Sprint" is no game)
            if (names.size == 2 && names[1] == names[0] + 1) pairOf(pieces[names[0]], pieces[names[1]])?.let { return it }
        }
        return null
    }

    // ───────── grouping ─────────

    private class Info(val i: Int, val s: Show, val variant: Set<Variant>, val pair: Pair2?, val game: String?, val titleKey: String?)

    private class Cluster(first: Info) {
        val members = arrayListOf(first)
        val variant = first.variant
        var game = first.game
        var sport = first.s.sport
        var min = first.s.start
        var max = first.s.start

        fun add(x: Info) {
            members.add(x)
            if (game == null) game = x.game
            if (sport == null) sport = x.s.sport
            min = minOf(min, x.s.start); max = maxOf(max, x.s.start)
        }

        fun takes(x: Info): Boolean {
            if (x.variant != variant) return false
            if (x.s.sport != null && sport != null && x.s.sport != sport) return false
            if (x.game != null && game != null && x.game != game) return false
            if (maxOf(max, x.s.start) - minOf(min, x.s.start) > START_TOLERANCE_SEC) return false
            if (x.game != null && x.game == game) return true
            val p = x.pair
            if (p != null) {
                var seen = false
                for (m in members) { val q = m.pair ?: continue; if (!samePair(p, q)) return false; seen = true }
                return seen
            }
            return x.titleKey != null && members.all { it.titleKey == x.titleKey && kotlin.math.abs(it.s.start - x.s.start) <= SAME_TITLE_SEC }
        }
    }

    private fun gameOf(s: Show, pair: Pair2?, games: List<Game>): String? {
        if (games.isEmpty()) return null
        var title: String? = null
        var all: String? = null
        var best: Game? = null
        for (g in games) {
            if (s.start < g.start - GAME_EARLY_SEC || s.start > g.start + GAME_LATE_SEC) continue
            val t = title ?: SportMatchLogic.norm(s.title).also { title = it }
            // The description counts only for a title without two teams ("Topspiel"): it may name other games otherwise
            val hit = SportMatchLogic.both(t, g.home, g.away) ||
                (pair == null && s.desc.isNotEmpty() && SportMatchLogic.both(all ?: SportMatchLogic.norm(s.title + " " + s.desc).also { all = it }, g.home, g.away))
            if (hit && (best == null || kotlin.math.abs(s.start - g.start) < kotlin.math.abs(s.start - best.start))) best = g
        }
        return best?.key
    }

    /** Key of a show without teams that may join an equal one: a title of three words or more, or the same title and description. */
    private fun titleKey(s: Show): String? {
        val w = words(s.title.replace(RX_TAGS, " "))
        if (w.size >= 3) return w.joinToString(" ")
        val d = fold(s.desc)
        return if (w.isNotEmpty() && d.length >= 20) w.joinToString(" ") + "|" + d else null
    }

    /** The entries of [shows], each show in exactly one, ordered by start and then by the first member. */
    fun group(shows: List<Show>, games: List<Game> = emptyList()): List<Group> {
        // The same title stands on many channels: its teams are read once
        val pairs = HashMap<String, Pair2?>()
        val infos = shows.mapIndexed { i, s ->
            val p = pairs.getOrPut(s.title) { pair(s.title) }
            val g = gameOf(s, p, games)
            Info(i, s, variants(s.title, s.desc), p, g, if (p == null && g == null) titleKey(s) else null)
        }
        val clusters = ArrayList<Cluster>()
        val byGame = HashMap<String, ArrayList<Cluster>>()
        val byWord = HashMap<String, ArrayList<Cluster>>()
        val byTitle = HashMap<String, ArrayList<Cluster>>()
        // Shows the service match knows come first, so the others can join them; then by start
        for (x in infos.sortedWith(compareBy({ if (it.game != null) 0 else 1 }, { it.s.start }, { it.i }))) {
            var found: Cluster? = null
            x.game?.let { g -> found = byGame[g]?.firstOrNull { it.takes(x) } }
            val p = x.pair
            if (found == null && p != null) for (w in p.h) { found = byWord[w]?.firstOrNull { it.takes(x) }; if (found != null) break }
            if (found == null) x.titleKey?.let { k -> found = byTitle[k]?.firstOrNull { it.takes(x) } }
            val c = found ?: Cluster(x).also { clusters.add(it) }
            if (found != null) c.add(x)
            x.game?.let { g -> byGame.getOrPut(g) { ArrayList() }.let { if (c !in it) it.add(c) } }
            if (p != null) for (w in p.h + p.a) byWord.getOrPut(w) { ArrayList() }.let { if (c !in it) it.add(c) }
            x.titleKey?.let { k -> byTitle.getOrPut(k) { ArrayList() }.let { if (c !in it) it.add(c) } }
        }
        val gameStart = games.associate { it.key to it.start }
        return clusters.map { c ->
            val common = c.members.groupingBy { it.s.start }.eachCount()
            val start = c.game?.let { gameStart[it] } ?: common.entries.maxWith(compareBy({ it.value }, { it.key })).key
            Group(c.members.map { it.i }.sorted(), c.game, c.members.firstNotNullOfOrNull { it.pair }, start, c.variant)
        }.sortedWith(compareBy({ it.start }, { it.members.first() }))
    }

    // ───────── channels of an entry ─────────

    /**
     * The order in which the channels of an entry are offered: favorites first, then the ones watched lately ([recent] = place in
     * the history, -1 = never), then the better quality, then the order of the list.
     */
    fun <T> channelOrder(channels: List<T>, fav: (T) -> Boolean, recent: (T) -> Int, quality: (T) -> Int): List<T> =
        channels.sortedWith(compareBy<T>({ if (fav(it)) 0 else 1 }, { recent(it).let { r -> if (r < 0) Int.MAX_VALUE else r } }).thenByDescending { quality(it) })

    // ───────── search ─────────

    /** Searchable form of texts: folded, cities in one spelling; both spellings stay, so a part of the written word is found too. */
    fun haystack(texts: List<String>): String {
        val f = texts.joinToString(" ") { fold(it) }
        val c = cityFold(f)
        return if (c == f) f else "$f $c"
    }

    /** True when every word of [query] stands in [haystack] (made with [haystack]); an empty query matches everything. */
    fun matches(query: String, haystack: String): Boolean = matcher(query)(haystack)

    /** [matches] with the words of [query] read once, for long lists (T-490: every channel of the playlist). */
    fun matcher(query: String): (String) -> Boolean {
        val wanted = words(query).map { it to cityOf[it] }
        return { haystack -> wanted.all { (w, city) -> haystack.contains(w) || (city != null && haystack.contains(city)) } }
    }
}
