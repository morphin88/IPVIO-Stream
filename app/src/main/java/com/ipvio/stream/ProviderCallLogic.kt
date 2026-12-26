package com.ipvio.stream

import okhttp3.Dispatcher
import java.io.File

/** T-580: requests to a playlist's provider and the files they leave. No Android imports. */
object ProviderCallLogic {
    /**
     * S4-13: the playlist in [playlists] that the Xtream API request [request] belongs to: the one with the same login, otherwise the
     * first one on the same server. null = none. Its identifier (User-Agent) is the one the provider accepts.
     */
    fun playlistOf(request: String, playlists: List<String>): String? {
        val login = XtreamLogic.fromUrl(request)
        if (login != null) playlists.firstOrNull { XtreamLogic.fromUrl(it) == login }?.let { return it }
        val host = PlayerUaLogic.hostOf(request) ?: return null
        return playlists.firstOrNull { !StalkerLogic.isSource(it) && PlayerUaLogic.hostOf(it) == host }
    }

    /** S4-13: does an answer with this status mean that another identifier may help? Not for "too many requests" and server errors. */
    fun refused(status: Int): Boolean = status in 400..499 && status != 429

    /**
     * S4-21: ends the API requests that are running to the Stalker portals among [playlists]. Returns their number. The load notices the
     * cancel only between two requests. Streams (no "X-User-Agent", see [StalkerApi]) and requests for a play address go on.
     */
    fun endPortalCalls(dispatcher: Dispatcher, playlists: List<String>): Int {
        val hosts = playlists.filter { StalkerLogic.isSource(it) }.mapNotNullTo(HashSet()) { PlayerUaLogic.hostOf(it) }
        if (hosts.isEmpty()) return 0
        val mine = dispatcher.runningCalls().filter { val r = it.request()
            r.header("X-User-Agent") != null && r.url.host.lowercase() in hosts && r.url.queryParameter("action") != "create_link" }
        mine.forEach { it.cancel() }
        return mine.size
    }

    private const val DAY_MS = 86_400_000L

    /** S4-24: temporary files of an Xtream load in [dir] that are older than a day: the app was ended during that load. */
    fun dropOldParts(dir: File?, now: Long = System.currentTimeMillis()) {
        dir?.listFiles { f -> (f.name.startsWith(MOVIES) || f.name.startsWith(SERIES)) && f.name.endsWith(PART) }
            ?.forEach { if (now - it.lastModified() > DAY_MS) it.delete() }
    }

    const val MOVIES = "ipvio_vod"
    const val SERIES = "ipvio_ser"
    const val PART = ".part"
}
