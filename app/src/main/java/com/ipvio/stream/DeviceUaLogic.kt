package com.ipvio.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * T-508 (#478): some providers refuse the VLC identifier for streams (HTTP 403), although they accept it for the playlist.
 * Until 1.5.7 streams went out with Android's own identifier and played there. A stream on the provider's server that is
 * refused is therefore asked once more with that identifier; when it works, [BrowserUa] keeps it for the host until the app
 * ends. The VLC value stays the first choice, because other providers accept only that one (#104, #108).
 * Pure logic, no Android, covered by DeviceUaLogicTest.
 */
object DeviceUaLogic {
    /** After a second refusal the host is not asked twice again for this long (a used-up connection limit is a 403 too). */
    const val PAUSE_MS = 30_000L

    private val refusedAt = ConcurrentHashMap<String, Long>()

    /** Android's own identifier, as streams carried it until 1.5.7; null when the system has none that can be sent. */
    fun value(httpAgent: String?): String? = httpAgent?.trim()?.takeIf { StreamHeaderLogic.validValue(it) && it.all { c -> c.code < 0x7f } }

    /** Host of a shown playlist or backup server that is not a Stalker portal (a portal needs the identifier of its box). */
    fun providerHost(host: String?, sources: List<PlayerUaLogic.Source>): Boolean {
        val src = sources.firstOrNull { host != null && PlayerUaLogic.hostOf(it.url) == host.lowercase() } ?: return false
        return !StalkerLogic.isSource(src.url)
    }

    /**
     * Whether a refused request to [host] is repeated with Android's identifier. [streamHost] is the host of the stream it
     * belongs to (HLS parts can lie on another server). [ownUa]: the playlist gave the channel an identifier, that one counts.
     */
    fun shouldTry(status: Int, host: String?, streamHost: String?, ownUa: Boolean, sources: List<PlayerUaLogic.Source>, nowMs: Long): Boolean {
        if (status != 403 || ownUa || host == null || BrowserUa.get(host) != null) return false
        if (!providerHost(host, sources) && !providerHost(streamHost, sources)) return false
        if (PlayerUaLogic.usesCustom("http://$host", sources)) return false   // T-628: the user's own identifier counts
        val last = refusedAt[host.lowercase()] ?: return true
        return nowMs - last >= PAUSE_MS
    }

    /** The repeated request was answered: streams of [host] carry [ua] from now on. */
    fun worked(host: String, ua: String) { BrowserUa.set(host, ua); refusedAt.remove(host.lowercase()) }

    /** The repeated request was refused as well: the identifier is not the reason. */
    fun refused(host: String, nowMs: Long) { refusedAt[host.lowercase()] = nowMs }

    fun clear() = refusedAt.clear()
}
