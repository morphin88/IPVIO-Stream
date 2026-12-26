package com.ipvio.stream

/**
 * User-Agent for playlist and Xtream requests (#90). Default stays the VLC value that existing playlists use.
 * A playlist can opt into the app's own identifier, because some providers reject the VLC value (HTTP 403).
 * Pure logic, no Android, testable.
 */
object PlaylistUaLogic {
    const val VLC = "VLC/3.0.21 LibVLC/3.0.21"

    /** User-Agent for a request. [custom] = the playlist's own text (#507), else [native] = the app identifier, else VLC. */
    fun pick(native: Boolean, appVersion: String, custom: String = ""): String =
        custom.ifEmpty { if (native) "IPVIOStream/" + appVersion.ifBlank { "unknown" } else VLC }

    const val MAX = 200

    /** T-628: what may be sent as a header: printable ASCII only (OkHttp throws on anything else), at most [MAX] signs. */
    fun clean(raw: String): String = raw.filter { it in ' '..'~' }.trim().take(MAX).trim()

    /** Key in the `ipvio` preferences for the own identifier of one playlist. */
    fun customKey(urlKey: Int): String = "ua_custom_$urlKey"

    /** Key in the `ipvio` preferences for one playlist address (urlKey = PlaylistStore's key of the address). */
    fun prefKey(urlKey: Int): String = "ua_native_$urlKey"
}
