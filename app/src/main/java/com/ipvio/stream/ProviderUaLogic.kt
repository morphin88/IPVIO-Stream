package com.ipvio.stream

import okhttp3.Interceptor
import okhttp3.Response

/**
 * S4-13 (T-600): guide, catch-up, account and title information requests carry the identifier (User-Agent) chosen for the
 * playlist they belong to, as the list itself does. An address that belongs to no playlist stays as it was. No Android imports.
 */
object ProviderUaLogic {
    /** The identifier for [url], given the stored playlists and their backup servers [sources]; null = none of them. */
    fun uaFor(url: String, sources: List<PlayerUaLogic.Source>, appVersion: String): String? {
        val playlist = ProviderCallLogic.playlistOf(url, sources.map { it.url }) ?: return null
        val src = sources.first { it.url == playlist }
        return PlaylistUaLogic.pick(src.native, appVersion, src.custom)
    }

    /** A provider that refuses the identifier is asked once more as before (without one, so with OkHttp's own). */
    class Identify(private val appVersion: String, private val sources: () -> List<PlayerUaLogic.Source>) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val asked = chain.request()
            val ua = (if (asked.header("User-Agent") == null) uaFor(asked.url.toString(), sources(), appVersion) else null)
                ?: return chain.proceed(asked)
            val r = chain.proceed(asked.newBuilder().header("User-Agent", ua).build())
            if (!ProviderCallLogic.refused(r.code)) return r
            r.close()
            return chain.proceed(asked)
        }
    }
}
