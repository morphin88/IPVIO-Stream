package com.ipvio.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * T-379b: rules for an HTTP 401 or 403 on a stream. Pure logic, no Android, covered by StreamAccessLogicTest.
 *
 * A provider's own server (a host of a shown playlist or of its backup servers) answers 401/403 while an old connection of
 * the login is still counted: those are retried quietly (LiveRecoverLogic). A third-party host (public lists such as iptv-org)
 * answers 403 because of a missing header or a country block: no 28 s loop, one retry with a browser User-Agent, then an honest text.
 */
object StreamAccessLogic {
    /** The browser value of the one automatic retry after a 403 (a current Chrome on Android, no device data). */
    const val BROWSER_UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    /** True when the host of [streamUrl] is the host of one of [sources] (shown playlists plus their backup servers, see PlayerUaLogic.withBackups). */
    fun isProviderHost(streamUrl: String, sources: List<PlayerUaLogic.Source>): Boolean {
        val host = PlayerUaLogic.hostOf(streamUrl) ?: return false
        return sources.any { PlayerUaLogic.hostOf(it.url) == host }
    }

    /**
     * Whether a 403 gets the one automatic retry with [BROWSER_UA]: only a third-party host, only when neither the list nor
     * the user gave a User-Agent for the channel, only once per host (a host that already has a browser value, or a retry
     * already made for this stream, gets none).
     */
    fun shouldBrowserRetry(status: Int, providerHost: Boolean, listHasUserAgent: Boolean, host: String?, alreadyTried: Boolean): Boolean =
        status == 403 && !providerHost && !listHasUserAgent && host != null && !alreadyTried && BrowserUa.get(host) == null

    /** Where the User-Agent of a request came from, for the report: "list", "browser retry", "playlist" (provider host) "device default" (T-508) or "default". */
    fun uaSource(listHasUserAgent: Boolean, host: String?, providerHost: Boolean): String = when {
        listHasUserAgent -> "list"
        host != null && BrowserUa.get(host) != null -> if (providerHost) "device default" else "browser retry"
        providerHost -> "playlist"
        else -> "default"
    }

    /** A short, not reversible-by-eye tag of a host for the report (no address in the report). 8 hex digits. */
    fun hostTag(host: String?): String = if (host == null) "none" else String.format("%08x", host.lowercase().hashCode())

    /** One report line for a final failed open: status, playlist host, User-Agent source, header names of the list; the host only as a tag. */
    fun reportLine(status: Int, providerHost: Boolean, uaSource: String, headerNames: String, host: String?): String =
        "Open failed: " + (if (status > 0) "HTTP $status" else "no HTTP status") +
            ", playlist host: " + (if (providerHost) "yes" else "no") +
            ", User-Agent: " + uaSource +
            ", list headers: " + headerNames.ifEmpty { "none" } +
            ", host " + hostTag(host)
}

/** T-379b: the browser User-Agent that worked (or is being tried) per host, for the running session only. Never stored. */
object BrowserUa {
    private val byHost = ConcurrentHashMap<String, String>()

    fun get(host: String?): String? = if (host == null) null else byHost[host.lowercase()]
    fun set(host: String, ua: String) { byHost[host.lowercase()] = ua }
    fun clear(host: String?) { if (host != null) byHost.remove(host.lowercase()) }
    fun clearAll() = byHost.clear()
}
