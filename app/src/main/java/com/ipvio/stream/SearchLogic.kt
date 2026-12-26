package com.ipvio.stream

/** Search index: title lowercased once and without accents/special characters so "Amelie" also finds "Amélie". */
class SearchIndex(val all: List<Item>) {
    val keys: Array<String> = Array(all.size) { norm(all[it].title) }
    // No id map here any more: with very large playlists it cost memory for every title, and the search only needed it for
    // the few history entries (see SearchScreen, resolved in one pass there)

    /** T-584: [stop] is called every [STOP_CHECK_EVERY] titles and may throw, so a pass ends when the typing went on. */
    fun find(q: String, stop: () -> Unit = {}): Triple<List<Item>, List<Item>, List<Item>> {
        val n = norm(q)
        val m = ArrayList<Item>(); val s = ArrayList<Item>(); val l = ArrayList<Item>()
        if (n.isEmpty()) return Triple(m, s, l)
        for (i in all.indices) {
            if (i % STOP_CHECK_EVERY == 0) stop()
            if (!keys[i].contains(n)) continue
            val it = all[i]
            when (it.kind) { Kind.MOVIE -> m.add(it); Kind.SERIES -> s.add(it); Kind.LIVE -> l.add(it) }
        }
        // Few hits: forgive typos (movies and series, not channels)
        if (m.size + s.size < FUZZY_BELOW && n.length >= 4) {
            val k = maxErrors(n.length)
            val hits = ArrayList<Pair<Int, Int>>()
            for (i in all.indices) {
                if (i % STOP_CHECK_EVERY == 0) stop()
                val kind = all[i].kind
                if (kind == Kind.LIVE) continue
                val key = keys[i]
                if (key.length < n.length - k || key.contains(n)) continue
                val d = approxDist(n, key)
                if (d <= k) hits.add(d to i)
            }
            hits.sortedWith(compareBy({ it.first }, { keys[it.second].length })).take(FUZZY_MAX).forEach { (_, i) ->
                val it = all[i]
                if (it.kind == Kind.MOVIE) m.add(it) else s.add(it)
            }
        }
        return Triple(m, s, l)
    }

    companion object {
        const val FUZZY_BELOW = 3
        const val FUZZY_MAX = 40

        /** T-584: after this many titles a pass looks whether it is still wanted. */
        const val STOP_CHECK_EVERY = 1024

        /**
         * T-509: titles that contain [q] before the typo matches, each group in its order. Needed where hits of several searches
         * are put together: each of them has its typo matches at its end, so they would stand before the next one's exact titles.
         */
        fun exactFirst(items: List<Item>, q: String): List<Item> = exactFirst(items, q) { }

        /** T-584: the same with [stop] as in [find]: a short text can have most of the list as hits. */
        fun exactFirst(items: List<Item>, q: String, stop: () -> Unit): List<Item> {
            val n = norm(q)
            if (n.isEmpty()) return items
            var seen = 0
            val (exact, typo) = items.partition {
                if (seen++ % STOP_CHECK_EVERY == 0) stop()
                norm(it.title).contains(n)
            }
            return if (typo.isEmpty()) items else exact + typo
        }

        /** Allowed typos per search length: 4–5 characters = 1, from 6 = 2. */
        fun maxErrors(len: Int): Int = if (len >= 6) 2 else 1

        /** Smallest distance (insert/delete/replace) between [p] and any place in [t] (Sellers algorithm). */
        fun approxDist(p: String, t: String): Int {
            val m = p.length
            if (m == 0) return 0
            val col = IntArray(m + 1) { it }
            var best = m
            for (c in t) {
                var diag = col[0]
                col[0] = 0
                for (i in 1..m) {
                    val up = col[i]
                    col[i] = minOf(col[i] + 1, col[i - 1] + 1, diag + (if (p[i - 1] == c) 0 else 1))
                    diag = up
                }
                if (col[m] < best) best = col[m]
            }
            return best
        }

        private val MARKS = Regex("""\p{Mn}+""")

        /**
         * Search key of a title or of a typed text. T-368: besides lower case and removed accents, every character that is not a
         * letter, digit or part of a letter (punctuation, symbols, spaces) is left out, so "Spider-Man", "Spider Man" and
         * "spiderman", "Mission: Impossible" and "mission impossible", "Schindler's List" and "schindlers list" are one key; "&"
         * counts as "and". Letters that NFD keeps whole are folded by [FOLD] (ø, æ, œ, ł, đ, ı).
         *
         * T-620: decorative letters count as plain ones: full width, mathematical bold and italic, superscript letters and
         * ligatures (NFKD), letters in a circle or a square, small capitals and white letters on a dark square. Symbols are left
         * out **before** NFKD, so a trademark sign does not become "tm" and a small raised 3 stays left out, as before.
         * Look-alike letters of other alphabets are not folded.
         */
        fun norm(t: String): String {
            val lower = t.lowercase()
            // plain ASCII has no accents to take apart (saves a decomposition and a regular expression per title)
            if (lower.all { it.code < 0x80 }) return fold(lower)
            val key = fold(java.text.Normalizer.normalize(lower, java.text.Normalizer.Form.NFD).replace(MARKS, "").replace("ß", "ss"))
            if (java.text.Normalizer.isNormalized(key, java.text.Normalizer.Form.NFKD)) return key
            val plain = java.text.Normalizer.normalize(key, java.text.Normalizer.Form.NFKD)
            // lower case again: a bold capital has none of its own and comes out of NFKD as a capital
            return fold(lowerEach(plain).replace(MARKS, ""))
        }

        /** Keeps letters, digits and parts of letters of [s]; "&" becomes "and", [FOLD] and dark squares become plain letters. */
        private fun fold(s: String): String {
            val sb = StringBuilder(s.length)
            var i = 0
            while (i < s.length) {
                val c = s[i++]
                if (c == '&') { sb.append("and"); continue }
                if (c.code >= 0x80) {
                    val f = FOLD[c]
                    if (f != null) { sb.append(f); continue }
                    if (c == DARK_HIGH && i < s.length) {
                        val d = darkLetter(s[i])
                        if (d != null) { sb.append(d); i++; continue }
                    }
                }
                // letters in a circle count as symbols in Java: let through, NFKD makes them plain letters
                if (Character.isLetterOrDigit(c) || isMark(c) || Character.isSurrogate(c) || c in CIRCLED) sb.append(c)
            }
            return sb.toString()
        }

        /** Lower case one character at a time: no special form for a letter at the end of the text (Greek sigma). */
        private fun lowerEach(s: String): String {
            val sb = StringBuilder(s.length)
            var i = 0
            while (i < s.length) {
                val cp = s.codePointAt(i)
                sb.appendCodePoint(Character.toLowerCase(cp))
                i += Character.charCount(cp)
            }
            return sb.toString()
        }

        /** White letters on a dark circle (U+1F150–U+1F169) or square (U+1F170–U+1F189): no decomposition in Unicode. */
        private fun darkLetter(low: Char): Char? = when (low) {
            in '\uDD50'..'\uDD69' -> 'a' + (low - '\uDD50')
            in '\uDD70'..'\uDD89' -> 'a' + (low - '\uDD70')
            else -> null
        }

        /** First half of the UTF-16 pair of the letters of [darkLetter]. */
        private const val DARK_HIGH = '\uD83C'

        /** Circled Latin letters, capital and small. */
        private val CIRCLED = '\u24B6'..'\u24E9'

        /** Letters that no decomposition takes apart; from T-620 also the small capitals (written as codes, many look alike). */
        private val FOLD: Map<Char, String> = mapOf('ø' to "o", 'æ' to "ae", 'œ' to "oe", 'ł' to "l", 'đ' to "d", 'ı' to "i") + mapOf(
            '\u1D00' to "a", '\u0299' to "b", '\u1D04' to "c", '\u1D05' to "d", '\u1D07' to "e", '\uA730' to "f", '\u0262' to "g",
            '\u029C' to "h", '\u026A' to "i", '\u1D0A' to "j", '\u1D0B' to "k", '\u029F' to "l", '\u1D0D' to "m", '\u0274' to "n",
            '\u1D0F' to "o", '\u1D18' to "p", '\uA7AF' to "q", '\u0280' to "r", '\uA731' to "s", '\u1D1B' to "t", '\u1D1C' to "u",
            '\u1D20' to "v", '\u1D21' to "w", '\u028F' to "y", '\u1D22' to "z"
        )

        private fun isMark(c: Char): Boolean = when (Character.getType(c)) {
            Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt() -> true
            else -> false
        }
    }
}

/**
 * Word suggestions for the search: all words (3+ letters) of the titles, sorted, with how often they occur.
 * [suggest] returns the most common words that start with what is typed so far.
 */
class WordSuggest(items: List<Item>) {
    private val words: Array<String>
    private val counts: IntArray

    init {
        val m = HashMap<String, Int>()
        val sep = Regex("[^\\p{L}\\p{N}]+")
        for (it in items) for (w in it.title.lowercase(java.util.Locale.ROOT).split(sep)) {
            if (w.length >= 3 && !w.all { c -> c.isDigit() }) m[w] = (m[w] ?: 0) + 1
        }
        val keys = m.keys.sorted()
        words = keys.toTypedArray()
        counts = IntArray(keys.size) { m[keys[it]] ?: 0 }
    }

    /** Up to [n] words starting with [prefix] (at least 2 characters), most common first; the exact word itself is left out. */
    fun suggest(prefix: String, n: Int = 6): List<String> {
        val p = prefix.lowercase(java.util.Locale.ROOT)
        if (p.length < 2) return emptyList()
        var lo = 0; var hi = words.size
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (words[mid] < p) lo = mid + 1 else hi = mid }
        val hits = ArrayList<Int>()
        var i = lo
        while (i < words.size && words[i].startsWith(p)) { if (words[i] != p) hits.add(i); i++ }
        return hits.sortedByDescending { counts[it] }.take(n).map { words[it] }
    }

    companion object {
        /** Replaces the last word of [query] with [word] and adds a space. */
        fun apply(query: String, word: String): String {
            val cut = query.trimEnd().lastIndexOf(' ')
            val head = if (cut >= 0) query.substring(0, cut + 1) else ""
            return (head + word + " ").take(60)
        }

        /** The word being typed (after the last space), empty if the query ends with a space. */
        fun lastWord(query: String): String = if (query.endsWith(" ")) "" else query.substringAfterLast(' ')
    }
}
