package com.ipvio.stream

import org.json.JSONObject

/**
 * T-680 (#347): ClearKey DRM of an M3U entry, from `#KODIPROP:inputstream.adaptive.drm` (JSON) and
 * `#KODIPROP:inputstream.adaptive.drm_legacy`
 * (https://github.com/xbmc/inputstream.adaptive/wiki/Integration-DRM). Only the key system `org.w3.clearkey`. Pure logic, no Android.
 *
 * The configuration travels with the address as further parameters of the header suffix (see [StreamHeaderLogic]). Their names
 * start with "x-", so app versions without ClearKey cut them off like other header parameters. The stream address itself and
 * with it the id of an item stay unchanged.
 *
 * Keys are secrets of the stream: no `toString` shows them, and nothing here is ever written to a log or to the diagnostics
 * (CLAUDE.md section 10).
 */
object ClearKeyLogic {
    const val SYSTEM = "org.w3.clearkey"
    const val MAX_KEYS = 32
    private const val MAX_URL = 2048
    private const val MAX_HEADERS = 8

    /** Prefix of all suffix parameters of this feature. */
    const val PREFIX = "x-ipvio-clearkey"
    private const val PARAM_URL = "x-ipvio-clearkey-url"
    private const val PARAM_HEADERS = "x-ipvio-clearkey-headers"

    /** Value of [PREFIX] when the playlist gives no keys (license server, or an address named in the manifest). */
    private const val NO_KEYS = "server"

    /** One key; [kid] and [key] are 32 lower case hex digits. */
    class Key(val kid: String, val key: String) {
        override fun toString() = "Key(hidden)"
    }

    /**
     * [keys] given by the playlist; when empty, the player asks a license server: [licenseUrl], or the one the manifest names
     * when null. [headers] go to that server only.
     */
    class Config(val keys: List<Key>, val licenseUrl: String? = null, val headers: Map<String, String> = emptyMap()) {
        override fun toString() = "ClearKey(keys=" + keys.size + ", server=" + (licenseUrl != null) + ")"
    }

    // ---- the two playlist properties ----

    /** Value of `inputstream.adaptive.drm`; null when it has no usable ClearKey entry. */
    fun parseDrm(value: String): Config? {
        val root = runCatching { JSONObject(value.trim()) }.getOrNull() ?: return null
        val system = root.optJSONObject(SYSTEM) ?: return null
        val license = system.optJSONObject("license") ?: return Config(emptyList())
        val headers = headersOf(license.optString("req_headers"))
        val ids = license.optJSONObject("keyids")
        if (ids != null) {
            val keys = ArrayList<Key>()
            for (kid in ids.keys()) keyOf(kid, ids.optString(kid))?.let { if (keys.size < MAX_KEYS) keys.add(it) }
            if (keys.isNotEmpty()) return Config(keys)
        }
        val server = license.optString("server_url").trim()
        // keys that cannot be read and no server: nothing to play with
        if (server.isEmpty()) return if (ids != null) null else Config(emptyList(), null, headers)
        return fromServer(server, headers)
    }

    /** Value of `inputstream.adaptive.drm_legacy`: `key system | keys or license address | headers`; null when not ClearKey. */
    fun parseLegacy(value: String): Config? {
        val parts = value.trim().split('|')
        if (!parts[0].trim().equals(SYSTEM, ignoreCase = true)) return null
        val second = parts.getOrNull(1)?.trim().orEmpty()
        val headers = headersOf(parts.getOrNull(2).orEmpty())
        if (second.isEmpty()) return Config(emptyList(), null, headers)
        if (isHttp(second) || second.startsWith("data:", ignoreCase = true)) return fromServer(second, headers)
        val keys = ArrayList<Key>()
        for (pair in second.split(',')) {
            val colon = pair.indexOf(':')
            if (colon <= 0) continue
            keyOf(pair.substring(0, colon), pair.substring(colon + 1))?.let { if (keys.size < MAX_KEYS) keys.add(it) }
        }
        return if (keys.isEmpty()) null else Config(keys)
    }

    /** A license address: http(s) stays an address, a `data:` URI carries the license itself. */
    private fun fromServer(server: String, headers: Map<String, String>): Config? {
        if (isHttp(server)) {
            return if (server.length <= MAX_URL && server.none { it.code <= 0x20 }) Config(emptyList(), server, headers) else null
        }
        if (!server.startsWith("data:", ignoreCase = true)) return null
        val comma = server.indexOf(',')
        if (comma < 0) return null
        val body = server.substring(comma + 1)
        val text = if (server.substring(0, comma).endsWith(";base64", ignoreCase = true)) {
            String(base64Decode(body) ?: return null, Charsets.UTF_8)
        } else StreamHeaderLogic.decode(body)
        val list = runCatching { JSONObject(text).getJSONArray("keys") }.getOrNull() ?: return null
        val keys = ArrayList<Key>()
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val kid = base64Decode(o.optString("kid")) ?: continue
            val key = base64Decode(o.optString("k")) ?: continue
            if (kid.size == 16 && key.size == 16 && keys.size < MAX_KEYS) keys.add(Key(hex(kid), hex(key)))
        }
        return if (keys.isEmpty()) null else Config(keys)
    }

    private fun isHttp(s: String) = s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)

    private val HEX32 = Regex("^[0-9a-f]{32}$")

    /** 32 hex digits, a KID also in the UUID form with dashes. */
    private fun keyOf(kid: String, key: String): Key? {
        val i = kid.trim().replace("-", "").lowercase()
        val k = key.trim().lowercase()
        return if (HEX32.matches(i) && HEX32.matches(k)) Key(i, k) else null
    }

    private fun headersOf(text: String): Map<String, String> {
        if (text.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for ((name, value) in StreamHeaderLogic.parsePairs(text.trim())) {
            if (out.size < MAX_HEADERS && StreamHeaderLogic.validValue(value)) out[name] = value
        }
        return out
    }

    // ---- the suffix parameters ----

    /** [config] as suffix parameters, without the leading "|" or "&". */
    fun params(config: Config): String {
        val enc = StreamHeaderLogic::encode
        val sb = StringBuilder(PREFIX).append('=')
        if (config.keys.isEmpty()) sb.append(NO_KEYS) else sb.append(enc(config.keys.joinToString(",") { it.kid + ":" + it.key }))
        config.licenseUrl?.let { sb.append('&').append(PARAM_URL).append('=').append(enc(it)) }
        if (config.headers.isNotEmpty()) {
            val h = config.headers.entries.joinToString("&") { it.key + "=" + enc(it.value) }
            sb.append('&').append(PARAM_HEADERS).append('=').append(enc(h))
        }
        return sb.toString()
    }

    /** The ClearKey configuration of an address as the parser stored it; null for every other address. */
    fun of(url: String): Config? {
        val text = StreamHeaderLogic.drmPart(url)
        if (text.isEmpty()) return null
        val p = StreamHeaderLogic.parsePairs(text)
        val value = p[PREFIX] ?: return null
        val keys = if (value == NO_KEYS) emptyList() else value.split(',').mapNotNull {
            keyOf(it.substringBefore(':'), it.substringAfter(':', ""))
        }
        if (value != NO_KEYS && keys.isEmpty()) return null
        return Config(keys, p[PARAM_URL]?.takeIf { isHttp(it) }, headersOf(p[PARAM_HEADERS].orEmpty()))
    }

    /** The license the player hands to the platform for [keys] (W3C Clear Key JSON). */
    fun license(keys: List<Key>): String = keys.joinToString(",", prefix = "{\"keys\":[", postfix = "],\"type\":\"temporary\"}") {
        "{\"kty\":\"oct\",\"kid\":\"" + base64Url(unhex(it.kid)) + "\",\"k\":\"" + base64Url(unhex(it.key)) + "\"}"
    }

    // ---- hex and base64 (own: java.util.Base64 needs Android 8, android.util.Base64 is not there in JVM tests) ----

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun unhex(s: String): ByteArray = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private fun base64Url(b: ByteArray): String {
        val sb = StringBuilder()
        var bits = 0
        var n = 0
        for (x in b) {
            bits = (bits shl 8) or (x.toInt() and 0xff); n += 8
            while (n >= 6) { n -= 6; sb.append(ALPHABET[(bits shr n) and 63]) }
        }
        if (n > 0) sb.append(ALPHABET[(bits shl (6 - n)) and 63])
        return sb.toString()
    }

    /** Standard and URL alphabet, with or without padding; null for other characters. */
    private fun base64Decode(s: String): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        var bits = 0
        var n = 0
        for (c in s.trim().trimEnd('=')) {
            val v = when (c) { '+' -> 62; '/' -> 63; else -> ALPHABET.indexOf(c) }
            if (v < 0) return null
            bits = (bits shl 6) or v; n += 6
            if (n >= 8) { n -= 8; out.write((bits shr n) and 0xff) }
        }
        return out.toByteArray()
    }
}
