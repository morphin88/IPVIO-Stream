package com.ipvio.stream

import org.json.JSONObject

/**
 * T-169 (issue #226): login data of an Xtream playlist from a small JSON file on a LAN or at a URL, for example
 * `{"type":"xtream","xtream_server":"http://example.com","xtream_user":"user","xtream_pass":"pass"}`. Pure rules, no Android
 * imports: what the file may contain, which addresses may be read and when the login counts as changed. Values of the file
 * are never logged (use [mask]).
 */
object RemoteConfigLogic {
    /** Size limit of the file in bytes (input from the network is validated, CLAUDE.md section 10). */
    const val MAX_BYTES = 4096
    private const val MAX_FIELD = 512

    sealed class Result {
        data class Ok(val login: XtreamLogic.Acct) : Result()
        data class Bad(val reason: String) : Result()
    }

    /** Reads the file. Only `type`, `xtream_server`, `xtream_user` and `xtream_pass` are used, every other key is ignored. */
    fun parse(text: String?): Result {
        if (text == null) return Result.Bad("empty")
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return Result.Bad("too large")
        val o = try { JSONObject(text.trim()) } catch (e: Exception) { return Result.Bad("not json") }
        val type = o.optString("type", "xtream").trim().lowercase()
        if (type != "xtream") return Result.Bad("type")
        val server = o.optString("xtream_server", "").trim()
        val user = o.optString("xtream_user", "").trim()
        val pass = o.optString("xtream_pass", "").trim()
        if (server.isEmpty() || user.isEmpty() || pass.isEmpty()) return Result.Bad("missing field")
        if (server.length > MAX_FIELD || user.length > MAX_FIELD || pass.length > MAX_FIELD) return Result.Bad("field too long")
        val url = PlaylistLogic.xtreamUrl(server, user, pass) ?: return Result.Bad("server")
        val acct = XtreamLogic.fromUrl(url) ?: return Result.Bad("server")
        return Result.Ok(acct)
    }

    enum class Policy { OK, NEEDS_CONFIRM, REFUSED }

    /**
     * Which addresses may be read: https always; http only for a private network address (home network) and only after the
     * user allowed it ([NEEDS_CONFIRM]); http to any other host and every other scheme is refused.
     */
    fun policy(address: String): Policy {
        val a = address.trim()
        if (a.startsWith("https://", true) && hostOf(a).isNotEmpty()) return Policy.OK
        if (a.startsWith("http://", true)) return if (isPrivateHost(hostOf(a))) Policy.NEEDS_CONFIRM else Policy.REFUSED
        return Policy.REFUSED
    }

    /** Whether a read of [address] may go ahead: [policy] is OK, or NEEDS_CONFIRM and the user [allowedHttp]. */
    fun mayRead(address: String, allowedHttp: Boolean): Boolean = when (policy(address)) {
        Policy.OK -> true
        Policy.NEEDS_CONFIRM -> allowedHttp
        Policy.REFUSED -> false
    }

    fun hostOf(address: String): String {
        val rest = address.trim().substringAfter("://", "")
        val auth = rest.substringBefore('/').substringBefore('?').substringBefore('#').substringAfterLast('@')
        return (if (auth.startsWith("[")) auth.substringBefore(']') + "]" else auth.substringBefore(':')).lowercase()
    }

    /** Home network: loopback, private and link-local IPv4 ranges, `localhost`, `.local` names and single-label names. */
    fun isPrivateHost(host: String): Boolean {
        val h = host.lowercase()
        if (h.isEmpty()) return false
        if (h.startsWith("[")) return h == "[::1]" || h.startsWith("[fe80") || h.startsWith("[fc") || h.startsWith("[fd")
        val p = h.split('.')
        if (p.size == 4 && p.all { it.isNotEmpty() && it.all(Char::isDigit) && it.length <= 3 }) {
            val n = p.map { it.toInt() }
            if (n.any { it > 255 }) return false
            return n[0] == 10 || n[0] == 127 || (n[0] == 172 && n[1] in 16..31) || (n[0] == 192 && n[1] == 168) || (n[0] == 169 && n[1] == 254)
        }
        if (h == "localhost" || h.endsWith(".local")) return true
        return !h.contains('.')   // a single-label name such as "nas" is resolved inside the home network only
    }

    /** The address of the playlist with the login of the file; null when the login is the one it has now. */
    fun changedAddress(currentUrl: String, fresh: XtreamLogic.Acct): String? {
        val cur = XtreamLogic.fromUrl(currentUrl) ?: return null
        if (cur.base == fresh.base.trimEnd('/') && cur.user == fresh.user && cur.pass == fresh.pass) return null
        return XtreamLogic.withLogin(currentUrl, fresh.base, fresh.user, fresh.pass)
    }

    /** Text for logs and messages: never the value itself. */
    fun mask(s: String): String = if (s.isEmpty()) "" else "••••"

    /** Stored form of the setting of one playlist: address and the permission for plain http in the home network. */
    data class Setting(val address: String, val allowHttp: Boolean)

    fun encode(s: Setting): String = JSONObject().put("a", s.address).put("h", s.allowHttp).toString()

    fun decode(text: String?): Setting? {
        if (text == null) return null
        return try {
            val o = JSONObject(text)
            val a = o.optString("a", "").trim()
            if (a.isEmpty()) null else Setting(a, o.optBoolean("h", false))
        } catch (e: Exception) { null }
    }
}
