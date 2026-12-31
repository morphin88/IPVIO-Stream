package com.ipvio.stream

import java.net.URLEncoder

/** T-710 (#623): addresses of a WebDAV folder. Pure logic. */
object WebDavLogic {
    /** The folder as typed, ending in "/"; null when it is no http(s) address of a server or carries a login or query. */
    fun folder(typed: String): String? {
        val s = typed.trim()
        if (!(s.startsWith("http://", true) || s.startsWith("https://", true)) || s.any { it.isWhitespace() }) return null
        val rest = s.substringAfter("://")
        val host = rest.substringBefore('/')
        if (host.isEmpty() || '@' in host || '?' in s || '#' in s) return null
        return s.trimEnd('/') + "/"
    }

    fun fileUrl(folder: String, name: String): String = folder + URLEncoder.encode(name, "UTF-8").replace("+", "%20")

    /** A PUT that stored the file. */
    fun stored(code: Int): Boolean = code == 200 || code == 201 || code == 204

    /** A PROPFIND that found the folder. */
    fun reachable(code: Int): Boolean = code == 207 || code == 200

    /** Worth another try later: the server or the way to it, not the login or the address. */
    fun retry(code: Int, attempt: Int): Boolean = (code == 0 || code == 408 || code == 423 || code == 429 || code >= 500) && code != 507 && attempt < 4
}
