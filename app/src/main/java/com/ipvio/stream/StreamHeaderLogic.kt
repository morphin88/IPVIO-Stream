package com.ipvio.stream

/**
 * T-379a: HTTP headers a playlist asks for per channel. Public lists (for example iptv-org) mark many channels with
 * `#EXTVLCOPT:http-user-agent=` and `#EXTVLCOPT:http-referrer=`; the servers answer 403 without them. Pure logic, no Android.
 *
 * The headers travel with the address as a normalized pipe suffix: `url|User-Agent=<encoded>&Referer=<encoded>`.
 * The id of an item stays the hash of the address as the playlist wrote it (the parser builds the id before the suffix is added).
 * Only [NAMES] are accepted, values are cleaned and limited (CLAUDE.md section 10). Values are never logged; use [namesOf].
 * T-680: the same suffix also carries the ClearKey parameters of [ClearKeyLogic] (names starting with [ClearKeyLogic.PREFIX]).
 * They are not headers: [split] and [headersOf] leave them out, [clean] cuts them off with the rest of the suffix.
 */
object StreamHeaderLogic {
    const val MAX_VALUE = 512
    const val MAX_HEADERS = 4

    /** The accepted header names, in the order the suffix is written. */
    val NAMES = listOf("User-Agent", "Referer", "Origin", "Cookie")

    private val PAIR_NAME = Regex("^[A-Za-z][A-Za-z0-9_-]*$")

    /** Canonical name of [raw] (case-insensitive, also "Referrer"), null for any name that is not accepted. */
    fun canonical(raw: String): String? = when (raw.trim().lowercase()) {
        "user-agent", "http-user-agent" -> "User-Agent"
        "referer", "referrer", "http-referer", "http-referrer" -> "Referer"
        "origin", "http-origin" -> "Origin"
        "cookie" -> "Cookie"
        else -> null
    }

    /** True when [v] may be sent: not empty, at most [MAX_VALUE] characters, no control characters (CR, LF, NUL, ...). */
    fun validValue(v: String): Boolean = v.isNotEmpty() && v.length <= MAX_VALUE && v.none { it.code < 0x20 || it.code == 0x7f }

    /** Accepted headers of [raw]: known names only, valid values only, at most [MAX_HEADERS], in the order of [NAMES]. Later duplicates win. */
    fun sanitize(raw: Map<String, String>): Map<String, String> {
        val found = HashMap<String, String>()
        for ((k, v0) in raw) {
            val name = canonical(k) ?: continue
            val v = v0.trim()
            if (validValue(v)) found[name] = v
        }
        val out = LinkedHashMap<String, String>()
        for (n in NAMES) found[n]?.let { if (out.size < MAX_HEADERS) out[n] = it }
        return out
    }

    // ---- percent encoding (own, so "+" stays a plus sign and a space becomes %20) ----

    fun encode(v: String): String {
        val sb = StringBuilder(v.length + 8)
        for (b in v.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xff
            if ((c in 'a'.code..'z'.code) || (c in 'A'.code..'Z'.code) || (c in '0'.code..'9'.code) || c == '-'.code || c == '.'.code || c == '_'.code || c == '~'.code) {
                sb.append(c.toChar())
            } else {
                sb.append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 15])
            }
        }
        return sb.toString()
    }

    /** Decodes %XX sequences (UTF-8); a broken sequence is kept as written. */
    fun decode(v: String): String {
        if (v.indexOf('%') < 0) return v
        val out = java.io.ByteArrayOutputStream(v.length)
        var i = 0
        while (i < v.length) {
            if (v[i] == '%' && i + 2 < v.length && hex(v[i + 1]) >= 0 && hex(v[i + 2]) >= 0) {
                out.write(hex(v[i + 1]) * 16 + hex(v[i + 2]))
                i += 3
            } else {
                var j = i + 1
                while (j < v.length && v[j] != '%') j++
                val bytes = v.substring(i, j).toByteArray(Charsets.UTF_8)
                out.write(bytes, 0, bytes.size)
                i = j
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    private fun hex(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }

    // ---- the pipe suffix ----

    /** `k=v&k=v` pairs (percent-encoded values) as a map of raw (not yet sanitized) names to decoded values. */
    fun parsePairs(text: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (part in text.split('&')) {
            val eq = part.indexOf('=')
            if (eq <= 0) continue
            val name = part.substring(0, eq).trim()
            if (!PAIR_NAME.matches(name)) continue
            out[name] = decode(part.substring(eq + 1))
        }
        return out
    }

    private val OTHER_NAMES = setOf("accept", "accept-language", "accept-encoding", "authorization", "host", "connection")

    /**
     * True when [tail] (the text after the first "|" of an address) starts with a header name: one of [NAMES] or another common
     * request header (those are cut off and not sent). A "|" inside a normal address (for example `?a=1|b=2`) stays untouched.
     */
    private fun looksLikeHeaders(tail: String): Boolean {
        val eq = tail.indexOf('=')
        if (eq <= 0) return false
        val name = tail.substring(0, eq).trim()
        if (!PAIR_NAME.matches(name)) return false
        val low = name.lowercase()
        return canonical(name) != null || low in OTHER_NAMES || low.startsWith("x-")
    }

    /** The address without its header suffix; an address without a suffix is returned unchanged (same object). */
    fun clean(url: String): String {
        val bar = url.indexOf('|')
        if (bar < 0) return url
        return if (looksLikeHeaders(url.substring(bar + 1))) url.substring(0, bar) else url
    }

    /** The address split into the clean address and its accepted headers. An address without a suffix gives itself and no headers. */
    fun split(url: String): Pair<String, Map<String, String>> {
        val bar = url.indexOf('|')
        if (bar < 0) return url to emptyMap()
        val tail = url.substring(bar + 1)
        if (!looksLikeHeaders(tail)) return url to emptyMap()
        return url.substring(0, bar) to sanitize(parsePairs(tail))
    }

    /** Accepted headers of [url] (empty when none). */
    fun headersOf(url: String): Map<String, String> = split(url).second

    /** The normalized suffix for [headers] (already sanitized or not), "" when none are accepted. */
    fun suffixOf(headers: Map<String, String>): String {
        val h = sanitize(headers)
        if (h.isEmpty()) return ""
        return h.entries.joinToString("&", prefix = "|") { it.key + "=" + encode(it.value) }
    }

    /** T-680: the ClearKey parameters of the suffix of [url], as written ("" when none). */
    fun drmPart(url: String): String {
        val bar = url.indexOf('|')
        if (bar < 0) return ""
        val tail = url.substring(bar + 1)
        if (!looksLikeHeaders(tail)) return ""
        return tail.split('&').filter { it.startsWith(ClearKeyLogic.PREFIX) }.joinToString("&")
    }

    /** [base] with the header suffix and the ClearKey parameters [drm]. */
    private fun join(base: String, headers: Map<String, String>, drm: String): String {
        val s = suffixOf(headers)
        return if (drm.isEmpty()) base + s else base + s + (if (s.isEmpty()) "|" else "&") + drm
    }

    /** [url] (without a suffix) with [headers] attached; unchanged when none are accepted. */
    fun withHeaders(url: String, headers: Map<String, String>): String = clean(url) + suffixOf(headers)

    /** [url] with the suffix of [suffix] added; headers already in [url] win over those of [suffix]. [suffix] null: [url] unchanged. */
    fun merge(url: String, suffix: String?): String {
        if (suffix == null || suffix.isEmpty()) return url
        val (base, own) = split(url)
        if (own.isEmpty() && base.length == url.length) return url + suffix
        val fromTags = split("x$suffix").second
        val all = LinkedHashMap<String, String>(fromTags)
        all.putAll(own)
        return join(base, all, drmPart("x$suffix").ifEmpty { drmPart(url) })
    }

    /**
     * Headers of a stream for one request to [requestHost]: a Cookie only when the request goes to the stream's own host
     * [streamHost] (both lower case); the other headers always. Unknown hosts get no Cookie.
     */
    fun forRequest(headers: Map<String, String>, streamHost: String?, requestHost: String?): Map<String, String> {
        if (!headers.containsKey("Cookie")) return headers
        if (streamHost != null && streamHost == requestHost) return headers
        return headers.filterKeys { it != "Cookie" }
    }

    /** Names only, for the report ("User-Agent, Referer"); never the values. */
    fun namesOf(headers: Map<String, String>): String = headers.keys.joinToString(", ")

    /** Address and headers of [from] applied to a new address [to] (for example the archive address of a channel). */
    fun carry(from: String, to: String): String {
        val h = headersOf(from)
        val drm = drmPart(from)
        return if (h.isEmpty() && drm.isEmpty()) to else join(clean(to), h, drm)
    }

    // ---- JSON object of "#EXTHTTP:" ----

    /** Flat JSON object with string values; anything else (nesting, broken text) gives an empty map. Non-string values are skipped. */
    fun parseJsonObject(text: String): Map<String, String> {
        val s = text.trim()
        if (s.length < 2 || s[0] != '{' || s[s.length - 1] != '}') return emptyMap()
        val out = LinkedHashMap<String, String>()
        var i = 1
        val end = s.length - 1
        fun skipWs() { while (i < end && s[i].isWhitespace()) i++ }
        fun readString(): String? {
            if (i >= end || s[i] != '"') return null
            i++
            val sb = StringBuilder()
            while (i < end) {
                val c = s[i]
                when {
                    c == '"' -> { i++; return sb.toString() }
                    c == '\\' && i + 1 < end -> {
                        val e = s[i + 1]
                        when (e) {
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000c')
                            'u' -> {
                                if (i + 5 >= s.length) return null
                                val code = s.substring(i + 2, i + 6).toIntOrNull(16) ?: return null
                                sb.append(code.toChar()); i += 4
                            }
                            else -> sb.append(e)
                        }
                        i += 2
                    }
                    else -> { sb.append(c); i++ }
                }
            }
            return null
        }
        while (true) {
            skipWs()
            if (i >= end) break
            val key = readString() ?: return emptyMap()
            skipWs()
            if (i >= end || s[i] != ':') return emptyMap()
            i++
            skipWs()
            if (i < end && s[i] == '"') {
                val v = readString() ?: return emptyMap()
                out[key] = v
            } else {
                // number, true, false, null: skipped; an object or array means "not flat"
                if (i < end && (s[i] == '{' || s[i] == '[')) return emptyMap()
                while (i < end && s[i] != ',') i++
            }
            skipWs()
            if (i < end && s[i] == ',') i++ else if (i < end) return emptyMap()
        }
        return out
    }

    // ---- collecting the tags of one entry ----

    /**
     * Collects the header tags that stand before an address line. One instance per parse; [take] gives the suffix for the
     * address line just read and resets the collected tags (like the group of `#EXTGRP:`).
     */
    class Collector {
        private var tags: LinkedHashMap<String, String>? = null
        private var info: LinkedHashMap<String, String>? = null
        // T-680: ClearKey of `inputstream.adaptive.drm` and of `...drm_legacy`
        private var drm: ClearKeyLogic.Config? = null
        private var legacy: ClearKeyLogic.Config? = null

        private fun tagMap() = tags ?: LinkedHashMap<String, String>().also { tags = it }

        /** An `#EXTINF` line: its `http-user-agent="…"` and `http-referrer="…"` attributes (they replace those of the previous line). */
        fun info(line: String) {
            info = null
            if (!line.contains("http-", ignoreCase = true)) return
            for (a in INFO_ATTRS) {
                val v = attr(line, a) ?: continue
                val name = canonical(a) ?: continue
                (info ?: LinkedHashMap<String, String>().also { info = it })[name] = v
            }
        }

        /** Any other line starting with "#". Lines that are not a header tag are ignored quickly. */
        fun tag(line: String) {
            if (line.length < 9) return
            if (line.startsWith("#EXTVLCOPT:", ignoreCase = true)) {
                val body = line.substring(11)
                val eq = body.indexOf('=')
                if (eq <= 0) return
                val name = canonical(body.substring(0, eq)) ?: return
                tagMap()[name] = body.substring(eq + 1).trim().removeSurrounding("\"")
            } else if (line.startsWith("#KODIPROP:", ignoreCase = true)) {
                val body = line.substring(10)
                val eq = body.indexOf('=')
                if (eq <= 0) return
                val key = body.substring(0, eq).trim().lowercase()
                if (key == "inputstream.adaptive.stream_headers" || key == "inputstream.adaptive.common_headers") {
                    tagMap().putAll(parsePairs(body.substring(eq + 1).trim()))
                } else if (key == "inputstream.adaptive.drm") {
                    drm = ClearKeyLogic.parseDrm(body.substring(eq + 1))
                } else if (key == "inputstream.adaptive.drm_legacy") {
                    legacy = ClearKeyLogic.parseLegacy(body.substring(eq + 1))
                }
            } else if (line.startsWith("#EXTHTTP:", ignoreCase = true)) {
                tagMap().putAll(parseJsonObject(line.substring(9)))
            }
        }

        /** The normalized suffix for the next address (tags win over `#EXTINF` attributes), null when none; resets the tags. */
        fun take(): String? {
            val t = tags
            val a = info
            val key = drm ?: legacy   // "drm" wins over "drm_legacy"
            tags = null
            info = null
            drm = null
            legacy = null
            if (t == null && a == null && key == null) return null
            val all = LinkedHashMap<String, String>()
            if (a != null) all.putAll(a)
            if (t != null) {
                // tag names are canonicalized by sanitize; map keys of the pairs may be in any case
                for ((k, v) in t) canonical(k)?.let { all[it] = v }
            }
            val headers = suffixOf(all)
            if (key == null) return headers.ifEmpty { null }
            return headers + (if (headers.isEmpty()) "|" else "&") + ClearKeyLogic.params(key)
        }

        private fun attr(line: String, key: String): String? {
            val at = line.indexOf("$key=\"", ignoreCase = true)
            if (at < 0) return null
            val from = at + key.length + 2
            val end = line.indexOf('"', from)
            return if (end < 0) null else line.substring(from, end)
        }

        private companion object {
            val INFO_ATTRS = listOf("http-user-agent", "http-referrer", "http-referer", "http-origin")
        }
    }
}
