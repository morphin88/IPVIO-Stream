package com.ipvio.stream

/**
 * Matching a playlist title with TMDB hits (without Android, testable).
 *
 * Formerly the first hit was always taken. But TMDB also sorts by popularity: for "Game of Thrones" a popular
 * spin-off with a single season can be at the front – then the series shows wrong images and nothing at all from season 2.
 * Now a hit with exactly the same name wins; if there is none, the first TMDB hit remains.
 */
object MatchLogic {
    /** A search hit from TMDB (series or movie). */
    data class Candidate(val id: Int, val name: String?, val original: String?, val year: String?, val votes: Int)

    private val MARKS = Regex("""\p{Mn}+""")
    private val NON_ALNUM = Regex("""[^\p{L}\p{N}]+""")

    /** Comparison form: lowercase, without accents and punctuation, "&" = "and". */
    fun norm(t: String?): String {
        if (t.isNullOrBlank()) return ""
        val s = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(MARKS, "")
            .replace("&", " and ").replace("ß", "ss")
        return s.replace(NON_ALNUM, " ").trim()
    }

    /** Same title (name or original name)? A year at the end of the playlist title is ignored as a second try (#218). */
    fun sameTitle(title: String, name: String?, original: String? = null): Boolean {
        val st = searchTitle(title)
        val n = norm(st)
        if (n.isNotEmpty() && (n == norm(name) || n == norm(original))) return true
        val nb = trailingYear(st)?.first?.let { norm(it) } ?: return false
        return nb.isNotEmpty() && (nb == norm(name) || nb == norm(original))
    }

    private val YEAR_END = Regex("""^(.*\S)\s+[\(\[]?\s*((?:19|20)\d{2})\s*[\)\]]?$""")

    /**
     * "Tulsa King 2022" gives ("Tulsa King", 2022): a year (1900 to 2029) at the end of a title that has more in front of it (#218).
     * Only for a second try: a title can really end in a number ("Wonder Woman 1984"), so the full title is searched first.
     */
    fun trailingYear(title: String): Pair<String, Int>? {
        val m = YEAR_END.matchEntire(title.trim()) ?: return null
        val y = m.groupValues[2].toInt()
        if (y > 2029) return null
        val base = m.groupValues[1].trim().trim('-', '|', ':', ' ')
        return if (base.isBlank()) null else base to y
    }

    // Language/country tag at the start: "DE - ", "DE: ", "|DE| ", "[DE] ", "(GER) ", "DE | "
    private val LEAD = Regex("""^\s*[\[(|]?\s*([A-Za-z]{2,4})\s*(?:[\])|]\s*[-–|:]?|\s*[-–|:])\s*""")

    /**
     * Title for the TMDB search: without the provider's language tag at the start (also "DE - ", which stays in the displayed title).
     * "DE - Game of Thrones" otherwise found other series at TMDB.
     */
    // T-067: country added to tell two series of the same name apart ("The Office (UK)"); TMDB names them without it
    private val COUNTRY_END = Regex("""\s*[\(\[]\s*(?:US|UK|AU|NZ|CA)\s*[\)\]]\s*$""", RegexOption.IGNORE_CASE)

    fun searchTitle(title: String): String {
        var t = title.trim().replace(COUNTRY_END, "").ifEmpty { title.trim() }
        repeat(2) {
            val m = LEAD.find(t) ?: return@repeat
            if (LangTagLogic.detect(m.groupValues[1]) == null) return@repeat
            val rest = t.substring(m.range.last + 1).trim()
            if (rest.isNotEmpty()) t = rest
        }
        return stripEndCode(t)
    }

    private val END_CODE = Regex("""^(.*\S)\s+([A-Z]{2,4})$""")
    private val END_SEPARATORS = charArrayOf('-', '–', '|', ':', ' ')

    /**
     * T-227e: "The Godfather DE" is searched as "The Godfather" (and so can meet "Der Pate"). Only a bare, upper case,
     * known language code (`LangTagLogic.isCode`) at the end is removed, and only when
     *  - the title has more than one word (a title that is only "DE" stays),
     *  - the rest is not all upper case ("AMONG US" stays, "KILL BILL IT" too: no way to tell a tag from a word),
     *  - something is left after the removal.
     * Word-like codes (IT, US, AT, UK, DE, ES) are treated like the others, but only in upper case, so "Among Us" and
     * "Stranger Things It" are never cut. Known cost: a real title that ends in an upper case code word ("Stephen King's IT")
     * loses it for the search only; the title shown and `Models.clean` are not touched.
     */
    private fun stripEndCode(t: String): String {
        val m = END_CODE.matchEntire(t) ?: return t
        if (!LangTagLogic.isCode(m.groupValues[2])) return t
        val rest = m.groupValues[1].trimEnd(*END_SEPARATORS)
        if (rest.isEmpty()) return t
        val letters = rest.filter { it.isLetter() }
        if (letters.isEmpty() || letters == letters.uppercase()) return t
        return rest
    }

    /** T-539: one more search for a title TMDB does not know by its full name; [half] = one side of a two-language name. */
    data class Retry(val title: String, val year: Int?, val half: Boolean = false)

    private fun isArabic(c: Char) = c in '\u0621'..'\u064A' || c in '\u066E'..'\u06D3'

    /** A Latin letter, accented ones included (Turkish names). */
    private fun isLatin(c: Char) = c.isLetter() && c <= '\u024F'

    // "dubbed" / "subtitled" at the end of an Arabic playlist name, with the words that usually follow it
    private val DUB_NOTE = Regex(
        """(?<!\p{L})(?:غير\s+)?(?:مترجم|مترجمة|مدبلج|مدبلجة|دبلجة)""" +
            """(?:\s+(?:بالعامية|بالعاميه|العامية|للعامية|بالفصحى|بالفصحي|فصحى|فصحي|مصري|المصرية|للمصرية|باللهجة|السعودية|""" +
            """السورية|اللبنانية|بالانجليزية|بالإنجليزية|بالعربية|بالعربي|للعربية|عربي|نسخة|سبيستون|كارتون|نتورك|كاملة))*""" +
            """[\s\-–|.)\]]*$"""
    )
    private val EDGES = charArrayOf(' ', '-', '–', '—', '|', ':', '/', '(', '[')

    /** "squid game - مترجم" gives "squid game". A title that is only such a note stays. */
    fun withoutDubNote(title: String): String = title.replace(DUB_NOTE, "").trim(*EDGES).ifEmpty { title }

    /**
     * The two sides of a name in Latin and Arabic letters ("mr. magoo -السيد ماجو"), Latin first. Only when the script changes
     * exactly once: a name that mixes them more often is one name, not two. Empty otherwise.
     */
    fun halves(title: String): List<String> {
        var first: Boolean? = null   // true = Arabic
        var cut = -1
        for ((x, c) in title.withIndex()) {
            val arabic = if (isArabic(c)) true else if (isLatin(c)) false else continue
            if (first == null) first = arabic
            else if (cut < 0) { if (arabic != first) cut = x }
            else if (arabic == first) return emptyList()
        }
        if (cut < 0) return emptyList()
        val a = title.substring(0, cut).trim(*EDGES)
        val b = title.substring(cut).trim(*EDGES)
        if (a.count { it.isLetter() } < 2 || b.count { it.isLetter() } < 2) return emptyList()
        return if (first == true) listOf(b, a) else listOf(a, b)
    }

    /**
     * T-539 (#373): what to search after the full title found nothing, in this order: the name without its dubbed or subtitled
     * note, then each side of a two-language name. Only for names with Arabic letters.
     */
    fun retries(title: String): List<Retry> {
        val full = searchTitle(title)
        if (full.none(::isArabic)) return emptyList()
        val outer = trailingYear(full)
        val noYear = outer?.first ?: full
        val cleaned = withoutDubNote(noYear)
        val out = ArrayList<Retry>()
        if (cleaned != noYear) {
            out.add(Retry(cleaned, outer?.second))
            trailingYear(cleaned)?.let { (base, y) -> out.add(Retry(base, y)) }
        }
        for (h in halves(cleaned)) {
            val own = trailingYear(h)
            out.add(Retry(own?.first ?: h, own?.second ?: outer?.second, half = true))
        }
        return out.distinct()
    }

    /**
     * The hit for a retry. One side of a two-language name is a weaker clue than a whole name, so there only a hit called
     * like one of the two sides counts; null = try the next one.
     */
    fun pickRetry(all: List<Retry>, retry: Retry, year: Int?, results: List<Candidate>): Candidate? {
        val sides = all.filter { it.half }.map { it.title }
        val fit = if (!retry.half) results else results.filter { c -> sides.any { sameTitle(it, c.name, c.original) } }
        return pick(retry.title, retry.year ?: year, fit)
    }

    /**
     * Does a stored "not found" still count? Yes when it is from the current search, or from the one before and the current
     * search would ask nothing new for it (so only titles with a [retries] entry are searched again). [key] = [Item.mk].
     */
    fun missStands(key: String, version: Int, current: Int): Boolean =
        version >= current || (version == current - 1 && retries(key.substringAfter('|').substringBeforeLast('|')).isEmpty())

    /**
     * Best hit: exactly the same name (for movies with a matching year preferred), among several equal ones the one with the most
     * votes. Without a hit of the same name the first TMDB hit (as before).
     */
    fun pick(title: String, year: Int?, results: List<Candidate>): Candidate? {
        if (results.isEmpty()) return null
        val exact = results.filter { sameTitle(title, it.name, it.original) }
        if (exact.isEmpty()) return results.first()
        val y = year?.toString()
        val sameYear = if (y != null) exact.filter { it.year == y } else emptyList()
        return (sameYear.ifEmpty { exact }).maxByOrNull { it.votes }
    }

    /**
     * Does a stored hit still fit? No if the playlist has more seasons than the series at TMDB
     * (typical for a wrong hit), or if neither name nor original name matches the title and there is a better one.
     */
    fun seasonsFit(playlistMaxSeason: Int, tmdbSeasons: Int): Boolean =
        playlistMaxSeason <= 0 || tmdbSeasons <= 0 || playlistMaxSeason <= tmdbSeasons
}
