package com.ipvio.stream

/**
 * T-135: hand-written forms of the regular expressions the playlist parser runs for (almost) every entry of a list.
 *
 * On Android every regular expression call goes through ICU: a native matcher is created, the text is copied and the
 * matcher is released later by the runtime. For a list with 1.8 million entries that is several million native calls
 * while parsing. These functions give the same answer without a regular expression, but only for plain ASCII text:
 * Android's `\s`, `\d`, `\w`, `\b` and case folding differ from Java's only outside ASCII. As soon as a function meets any
 * other character where it would have to decide, it answers [UNSURE] and the caller runs the regular expression as
 * before, so the result is always the one of the regular expression on the device. Tested against the expressions
 * (`ParseFastLogicTest`). Pure logic, no Android.
 */
object ParseFastLogic {
    const val NO = 0
    const val YES = 1
    /** The text has a character outside ASCII where it matters: run the regular expression. */
    const val UNSURE = -1

    /** ASCII part of `\s` (the same in Java and ICU): space, tab, line feed, vertical tab, form feed, carriage return. */
    private fun space(c: Char): Boolean = c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\u000C' || c == '\r'
    private fun sep(c: Char): Boolean = space(c) || c == '.' || c == '_' || c == '-'
    private fun digit(c: Char): Boolean = c in '0'..'9'
    private fun letter(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z'
    private fun word(c: Char): Boolean = letter(c) || digit(c) || c == '_'
    private fun ascii(c: Char): Boolean = c.code < 0x80

    /**
     * `[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})` searched in [s] from [from] (the first match, as `Regex.find(s, from)`).
     * YES: [out] = match start, match end (exclusive), group 1 start, end, group 2 start, end.
     */
    fun seasonEpisode(s: String, from: Int, out: IntArray): Int {
        val n = s.length
        for (i in from until n) if (!ascii(s[i])) return UNSURE
        var p = from
        while (p < n) {
            var i = p
            while (i < n && sep(s[i])) i++
            if (i < n && (s[i] == 'S' || s[i] == 's')) {
                i++
                val a = i
                while (i < n && digit(s[i])) i++
                // 1 or 2 digits: with 3 or more, a digit follows whatever `\d{1,2}` takes, and neither a separator nor E matches it
                if (i - a in 1..2) {
                    val ae = i
                    while (i < n && sep(s[i])) i++
                    if (i < n && (s[i] == 'E' || s[i] == 'e')) {
                        i++
                        val b = i
                        while (i < n && i - b < 4 && digit(s[i])) i++
                        if (i > b) {
                            out[0] = p; out[1] = i; out[2] = a; out[3] = ae; out[4] = b; out[5] = i
                            return YES
                        }
                    }
                }
            }
            p++
        }
        return NO
    }

    /** Skips ASCII `\s` from [from]; returns the next index, or -1 when a character outside ASCII comes first. */
    private fun skipSpaces(s: String, from: Int): Int {
        var i = from
        while (i < s.length) {
            val c = s[i]
            if (!ascii(c)) return -1
            if (!space(c)) break
            i++
        }
        return i
    }

    /** Length of the run of ASCII letters from [from]. */
    private fun letters(s: String, from: Int): Int {
        var i = from
        while (i < s.length && letter(s[i])) i++
        return i - from
    }

    /** `^\s*([A-Za-z]{2,3})\s*[|:]` (language code at the start of a name). YES: [out] = group 1 start, end. */
    fun langPrefix(s: String, out: IntArray): Int {
        val a = skipSpaces(s, 0)
        if (a < 0) return UNSURE
        val l = letters(s, a)
        // more than 3 letters: whatever `{2,3}` takes, a letter follows, which neither `\s` nor [|:] matches
        if (l < 2 || l > 3) return NO
        val i = skipSpaces(s, a + l)
        if (i < 0) return UNSURE
        if (i < s.length && (s[i] == '|' || s[i] == ':')) { out[0] = a; out[1] = a + l; return YES }
        return NO
    }

    /**
     * `^\W*([A-Za-z]{2,4})\s*([|:\]]|[-–]\s)` (language tag at the start of a title, [LangTagLogic.detectTagged]).
     * YES: [out] = group 1 start, end, group 2 start, end.
     */
    fun tagStart(s: String, out: IntArray): Int {
        val n = s.length
        var a = 0
        while (a < n) {
            val c = s[a]
            if (!ascii(c)) return UNSURE
            if (word(c)) break
            a++
        }
        val l = letters(s, a)
        if (l < 2 || l > 4) return NO
        val i = skipSpaces(s, a + l)
        if (i < 0) return UNSURE
        if (i >= n) return NO
        val c = s[i]
        if (c == '|' || c == ':' || c == ']') { out[0] = a; out[1] = a + l; out[2] = i; out[3] = i + 1; return YES }
        if (c == '-' && i + 1 < n) {
            val d = s[i + 1]
            if (!ascii(d)) return UNSURE
            if (space(d)) { out[0] = a; out[1] = a + l; out[2] = i; out[3] = i + 2; return YES }
        }
        return NO
    }

    /**
     * `[\[(|]\s*([A-Za-z]{2,4})\s*[\])|]?\s*$` (language tag at the end of a title, the first match as `Regex.find`).
     * YES: [out] = group 1 start, end.
     */
    fun tagEnd(s: String, out: IntArray): Int {
        val n = s.length
        for (p in 0 until n) {
            val o = s[p]
            if (o != '[' && o != '(' && o != '|') continue
            val a = skipSpaces(s, p + 1)
            if (a < 0) return UNSURE
            val l = letters(s, a)
            if (l < 2 || l > 4) continue
            var i = skipSpaces(s, a + l)
            if (i < 0) return UNSURE
            if (i < n && (s[i] == ']' || s[i] == ')' || s[i] == '|')) i++
            i = skipSpaces(s, i)
            if (i < 0) return UNSURE
            if (i == n) { out[0] = a; out[1] = a + l; return YES }
        }
        return NO
    }

    private val Q4K = arrayOf("4k", "uhd", "2160p", "2160")
    private val QFHD = arrayOf("fhd", "1080p", "1080i", "1080")
    private val QHD = arrayOf("hd", "720p", "720")

    /**
     * Quality words of the parser (`\b(4K|UHD|2160p?)\b`, `\b(FHD|1080[pi]?)\b`, `\b(HD|720p?)\b`, any case): 3 = a 4K word,
     * 2 = a full HD word (and no 4K word), 1 = an HD word only, 0 = none; [UNSURE] for text outside ASCII.
     */
    fun qualityLevel(s: String): Int {
        for (c in s) if (!ascii(c)) return UNSURE
        return when {
            hasWord(s, Q4K) -> 3
            hasWord(s, QFHD) -> 2
            hasWord(s, QHD) -> 1
            else -> 0
        }
    }

    /** One of [words] (any case) with a word boundary before and after it. */
    private fun hasWord(s: String, words: Array<String>): Boolean {
        val n = s.length
        for (i in 0 until n) {
            if (i > 0 && word(s[i - 1])) continue
            for (w in words) {
                val e = i + w.length
                if (e <= n && s.regionMatches(i, w, 0, w.length, ignoreCase = true) && (e == n || !word(s[e]))) return true
            }
        }
        return false
    }

    /**
     * T-309: `^\s*[A-Za-z]{2,3}\s*[|:]\s*` (the language prefix `M3uParser.clean` removes). YES: [out] = end of the match
     * (exclusive). The text after the prefix is only looked at as far as the `\s*` runs: a character outside ASCII there
     * could be a space on Android (ICU), so the answer is [UNSURE].
     */
    fun prefixEnd(s: String, out: IntArray): Int {
        val a = skipSpaces(s, 0)
        if (a < 0) return UNSURE
        val l = letters(s, a)
        if (l < 2 || l > 3) return NO
        val i = skipSpaces(s, a + l)
        if (i < 0) return UNSURE
        if (i >= s.length || (s[i] != '|' && s[i] != ':')) return NO
        val e = skipSpaces(s, i + 1)
        if (e < 0) return UNSURE
        out[0] = e
        return YES
    }

    /**
     * T-309: `^\s*([A-Za-z]{2,4})\s*[-–]\s+` (language tag with a dash, [LangTagLogic.stripDashTag]). YES: [out] = group 1
     * start, end, match end (exclusive). The en dash is the one character outside ASCII that is part of the pattern; any
     * other character outside ASCII where `\s` could decide gives [UNSURE].
     */
    fun dashTag(s: String, out: IntArray): Int {
        val n = s.length
        val a = skipSpaces(s, 0)
        if (a < 0) return UNSURE
        val l = letters(s, a)
        if (l < 2 || l > 4) return NO
        var i = a + l
        while (i < n && space(s[i])) i++
        if (i >= n) return NO
        if (s[i] != '-' && s[i] != '\u2013') return if (ascii(s[i])) NO else UNSURE
        val j = i + 1
        if (j >= n) return NO
        if (!ascii(s[j])) return UNSURE
        if (!space(s[j])) return NO
        val e = skipSpaces(s, j)
        if (e < 0) return UNSURE
        out[0] = a; out[1] = a + l; out[2] = e
        return YES
    }

    /** A character outside ASCII that is equal to an ASCII letter when the case is ignored (U+0130, U+0131, U+017F, U+212A). */
    private fun foldsToAscii(c: Char): Boolean =
        c.code >= 0x80 && (Character.toUpperCase(c).code < 0x80 || Character.toLowerCase(c).code < 0x80)

    /**
     * T-309: does [s] contain one of [needles] with the case ignored (what `String.contains(x, true)` answers for each)?
     * [needles] are lower case ASCII. YES and NO are exact; a character outside ASCII that folds to an ASCII letter and no
     * needle found gives [UNSURE] (the caller asks `contains` as before).
     */
    fun containsFold(s: String, needles: Array<String>): Int {
        val n = s.length
        var unsure = false
        for (i in 0 until n) {
            val c = s[i]
            if (c.code >= 0x80) { if (foldsToAscii(c)) unsure = true; continue }
            val lc = if (c in 'A'..'Z') (c.code or 0x20).toChar() else c
            for (w in needles) {
                if (w[0] != lc) continue
                val e = i + w.length
                if (e > n) continue
                var k = 1
                while (k < w.length) {
                    val d = s[i + k]
                    val ld = if (d in 'A'..'Z') (d.code or 0x20).toChar() else d
                    if (ld != w[k]) break
                    k++
                }
                if (k == w.length) return YES
            }
        }
        return if (unsure) UNSURE else NO
    }
}
