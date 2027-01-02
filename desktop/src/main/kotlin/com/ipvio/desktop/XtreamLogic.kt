package com.ipvio.desktop

import java.net.URLDecoder
import java.net.URLEncoder

/** Xtream Codes logins (server, user name, password) and the M3U address that the server offers for them. */
object XtreamLogic {
    class Login(val server: String, val user: String, val pass: String)

    /** "smartbox.example:80", "http://host:80/c/" or a full get.php address give "http://host:80"; null for an empty or broken entry. */
    fun normalizeServer(raw: String): String? {
        var s = raw.trim()
        if (s.isEmpty()) return null
        if (!s.contains("://")) s = "http://$s"
        val u = runCatching { java.net.URI(s) }.getOrNull() ?: return null
        val host = u.host?.takeIf { it.isNotBlank() } ?: return null
        val scheme = u.scheme?.lowercase()?.takeIf { it == "http" || it == "https" } ?: return null
        return scheme + "://" + host + (if (u.port > 0) ":" + u.port else "")
    }

    /** The address of the M3U list of an Xtream server (live channels and movies). Null when something is missing. */
    fun m3uUrl(server: String, user: String, pass: String): String? {
        val base = normalizeServer(server) ?: return null
        if (user.isBlank() || pass.isBlank()) return null
        fun e(x: String) = URLEncoder.encode(x.trim(), "UTF-8")
        return "$base/get.php?username=${e(user)}&password=${e(pass)}&type=m3u_plus&output=ts"
    }

    /** Reads the fields back from an address made by [m3uUrl] (null for any other address). */
    fun parse(url: String): Login? {
        val u = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return null
        if (u.path?.endsWith("/get.php") != true) return null
        val q = u.rawQuery.orEmpty().split('&').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to URLDecoder.decode(it[1], "UTF-8") } }.toMap()
        val user = q["username"].orEmpty(); val pass = q["password"].orEmpty()
        val server = normalizeServer(url) ?: return null
        return if (user.isBlank() || pass.isBlank()) null else Login(server, user, pass)
    }
}
