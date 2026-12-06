package com.ipvio.desktop

import java.net.HttpURLConnection
import java.net.URL

/**
 * When VLC refuses an address, asks the server once itself and says what it answered (status, redirect, type, the start of
 * an error text), with host, login and token hidden. libVLC only reports "could not play"; this shows the real reason.
 */
object StreamProbe {
    fun hide(s: String): String = s
        .replace(Regex("(?i)(https?://)[^/\\s]+"), "$1HOST")
        .replace(Regex("(?i)\\b(play_token|token|mac|key|sig|signature|pass\\w*|user\\w*)=[^&\\s\"']+"), "$1=…")
        .replace(Regex("(?i)/(movie|series|live)/[^/\\s]+/[^/\\s]+/"), "/$1/USER/PASS/")

    /** Asks [url] and follows up to 4 redirects by hand, one short report per step: "302 → /movie/USER/PASS/… | 206 video/mp4". */
    fun describe(url: String, userAgent: String?, headers: Map<String, String> = emptyMap()): String {
        val steps = ArrayList<String>()
        var cur = url
        for (hop in 0..4) {
            try {
                val c = URL(cur).openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false
                c.connectTimeout = 7000; c.readTimeout = 7000
                userAgent?.let { c.setRequestProperty("User-Agent", it) }
                headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
                c.setRequestProperty("Range", "bytes=0-0")
                val code = c.responseCode
                val loc = c.getHeaderField("Location")
                val type = c.contentType?.let { " $it" } ?: ""
                val text = if (code >= 400) runCatching { c.errorStream?.bufferedReader()?.readText()?.take(120)?.replace(Regex("\\s+"), " ") }.getOrNull()?.takeIf { it.isNotBlank() }?.let { " \"" + hide(it) + "\"" } ?: "" else ""
                steps.add("$code" + (loc?.let { " → " + hide(it).removePrefix("http://HOST").removePrefix("https://HOST").let { s -> if (loc.startsWith("http", true) && !sameHost(cur, loc)) "OTHER-HOST$s" else s } } ?: "") + type + text)
                if (code in 300..399 && loc != null) { cur = URL(URL(cur), loc).toString(); continue }
                break
            } catch (e: Exception) {
                steps.add("no answer (" + (e.message ?: e.javaClass.simpleName) + ")")
                break
            }
        }
        return steps.joinToString(" | ")
    }

    private fun sameHost(a: String, b: String): Boolean = runCatching { URL(a).host.equals(URL(b).host, true) }.getOrDefault(true)
}
