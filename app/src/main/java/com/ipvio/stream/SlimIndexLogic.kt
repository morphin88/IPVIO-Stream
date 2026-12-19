package com.ipvio.stream

/**
 * T-307b: reads one line of the stored TMDB slim index (`_slim.idx`) without building a `JSONObject` per title, and shares equal
 * strings (genre names, country codes, language codes, years) between all titles. The file format and its writer
 * (`MetaRepo.saveIndex`) are unchanged: every line is `key TAB {flat JSON object}`. No Android imports, so JVM tests cover it.
 *
 * Unknown keys are skipped; a value that is an object or an array makes the line invalid (the writer never produces one).
 * Behaviour of the former `JSONObject` reader kept: a blank string reads as missing, a missing `ts` reads as 0, a missing `ui` as "de".
 */
object SlimIndexLogic {
    /** The fields of one line. [Row.isMiss] lines (`tmdbId` -1) only carry [version] and [ts]. */
    class Row {
        var ts = 0L
        var tmdbId: Int? = null
        var isTv: Boolean? = null
        var poster: String? = null
        var backdrop: String? = null
        var rating: Double? = null
        var year: String? = null
        var genres: List<String> = emptyList()
        var runtime: Int? = null
        var extended = false
        var imdb: String? = null
        var rt: String? = null
        var genreIds: List<Int> = emptyList()
        var lang: String? = null
        var votes = 0
        var countries: List<String> = emptyList()
        var uiLang = "de"
        var checked = false
        var version = 0
        val isMiss: Boolean get() = tmdbId == -1
    }

    /** Shares equal strings for the length of one index load (create one per load and drop it afterwards). */
    class Interner {
        private val map = HashMap<String, String>(256)
        fun of(s: String): String = map.getOrPut(s) { s }
    }

    /** Parses [s] from [from] (the `{`). Returns null when the line is not a flat JSON object this reader understands. */
    fun parse(s: String, from: Int, interner: Interner): Row? {
        val r = Row()
        var i = skipWs(s, from)
        if (i >= s.length || s[i] != '{') return null
        i = skipWs(s, i + 1)
        if (i < s.length && s[i] == '}') return r
        while (i < s.length) {
            if (s[i] != '"') return null
            val keyEnd = stringEnd(s, i)
            if (keyEnd < 0) return null
            val key = unescape(s, i + 1, keyEnd)
            i = skipWs(s, keyEnd + 1)
            if (i >= s.length || s[i] != ':') return null
            i = skipWs(s, i + 1)
            if (i >= s.length) return null
            val c = s[i]
            if (c == '"') {
                val end = stringEnd(s, i)
                if (end < 0) return null
                setString(r, key, unescape(s, i + 1, end), interner)
                i = end + 1
            } else if (c == '{' || c == '[') {
                return null
            } else {
                var e = i
                while (e < s.length && s[e] != ',' && s[e] != '}') e++
                if (e >= s.length) return null
                setLiteral(r, key, s.substring(i, e).trim())
                i = e
            }
            i = skipWs(s, i)
            if (i >= s.length) return null
            if (s[i] == '}') return r
            if (s[i] != ',') return null
            i = skipWs(s, i + 1)
        }
        return null
    }

    private fun setString(r: Row, key: String, v: String, n: Interner) {
        if (v.isBlank() && key != "ui") return   // a blank text reads as missing, as before
        when (key) {
            "poster" -> r.poster = v
            "backdrop" -> r.backdrop = v
            "year" -> r.year = n.of(v)
            "genres" -> r.genres = split(v, '|', n)
            "imdb" -> r.imdb = n.of(v)
            "rt" -> r.rt = n.of(v)
            "gids" -> r.genreIds = v.split(',').mapNotNull { it.toIntOrNull() }
            "lang" -> r.lang = n.of(v)
            "countries" -> r.countries = split(v, ',', n)
            "ui" -> if (v.isNotBlank()) r.uiLang = n.of(v)
        }
    }

    private fun setLiteral(r: Row, key: String, v: String) {
        if (v == "null") return
        when (key) {
            "ts" -> r.ts = num(v)?.toLong() ?: 0L
            "tmdbId" -> r.tmdbId = num(v)?.toInt()
            "v" -> r.version = num(v)?.toInt() ?: 0
            "isTv" -> r.isTv = bool(v)
            "rating" -> r.rating = num(v)
            "runtime" -> r.runtime = num(v)?.toInt()
            "ext" -> r.extended = bool(v) ?: false
            "votes" -> r.votes = num(v)?.toInt() ?: 0
            "chk" -> r.checked = bool(v) ?: false
        }
    }

    private fun num(v: String): Double? = v.toLongOrNull()?.toDouble() ?: v.toDoubleOrNull()
    private fun bool(v: String): Boolean? = when (v) { "true" -> true; "false" -> false; else -> null }

    private fun split(v: String, sep: Char, n: Interner): List<String> {
        if (v.isEmpty()) return emptyList()
        val out = ArrayList<String>(4)
        var start = 0
        while (start <= v.length) {
            var e = v.indexOf(sep, start)
            if (e < 0) e = v.length
            val part = v.substring(start, e)
            if (part.isNotBlank()) out.add(n.of(part))
            start = e + 1
        }
        return out
    }

    private fun skipWs(s: String, from: Int): Int {
        var i = from
        while (i < s.length && s[i].isWhitespace()) i++
        return i
    }

    /** Index of the closing quote of the string that opens at [open], or -1. */
    private fun stringEnd(s: String, open: Int): Int {
        var i = open + 1
        while (i < s.length) {
            val c = s[i]
            if (c == '\\') i += 2 else if (c == '"') return i else i++
        }
        return -1
    }

    private fun unescape(s: String, from: Int, to: Int): String {
        if (s.indexOf('\\', from).let { it < 0 || it >= to }) return s.substring(from, to)
        val b = StringBuilder(to - from)
        var i = from
        while (i < to) {
            val c = s[i]
            if (c != '\\' || i + 1 >= to) { b.append(c); i++; continue }
            when (val x = s[i + 1]) {
                'n' -> { b.append('\n'); i += 2 }
                't' -> { b.append('\t'); i += 2 }
                'r' -> { b.append('\r'); i += 2 }
                'b' -> { b.append('\b'); i += 2 }
                'f' -> { b.append('\u000C'); i += 2 }
                'u' -> {
                    val h = if (i + 6 <= to) s.substring(i + 2, i + 6).toIntOrNull(16) else null
                    if (h != null) { b.append(h.toChar()); i += 6 } else { b.append(x); i += 2 }
                }
                else -> { b.append(x); i += 2 }   // \" \\ \/
            }
        }
        return b.toString()
    }
}
