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

    fun describe(url: String, userAgent: String?, headers: Map<String, String> = emptyMap()): String = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = false
        c.connectTimeout = 7000; c.readTimeout = 7000
        userAgent?.let { c.setRequestProperty("User-Agent", it) }
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        c.setRequestProperty("Range", "bytes=0-0")
        val code = c.responseCode
        val loc = c.getHeaderField("Location")?.let { " → " + hide(it) } ?: ""
        val type = c.contentType?.let { " · $it" } ?: ""
        val text = if (code >= 400) runCatching { c.errorStream?.bufferedReader()?.readText()?.take(160)?.replace(Regex("\\s+"), " ") }.getOrNull()?.takeIf { it.isNotBlank() }?.let { " · \"" + hide(it) + "\"" } ?: "" else ""
        "HTTP $code$loc$type$text"
    } catch (e: Exception) {
        "no answer (" + (e.message ?: e.javaClass.simpleName) + ")"
    }
}
