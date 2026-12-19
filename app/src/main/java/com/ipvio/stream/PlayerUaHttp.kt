package com.ipvio.stream

import android.content.Context
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.ResolvingDataSource

/**
 * T-235 (#104, #108): Media3 HTTP requests (player, second picture, live preview, media info, downloads) carry the
 * User-Agent of the stream's playlist (PlayerUaLogic) instead of the Android default. The wrapped factory must not
 * have its own User-Agent set, because that would win over the request header.
 */
object PlayerUaHttp {

    /** The shown playlists with their identifier choice and their backup servers (HostFailover), read now. */
    fun sources(ctx: Context): List<PlayerUaLogic.Source> = PlayerUaLogic.withBackups(
        PlaylistStore.shownUrls(ctx).map { PlayerUaLogic.Source(it, PlaylistStore.nativeUa(ctx, it)) },
        HostFailover.groups()
    )

    /**
     * [http] with a User-Agent header per request; [sources] is asked per request. A header already set is kept.
     * #309: a stream on the host of a stored Stalker login also gets that login's MAC cookie (see [StalkerStreamLogic]).
     */
    fun wrap(http: DataSource.Factory, sources: () -> List<PlayerUaLogic.Source>): DataSource.Factory =
        ResolvingDataSource.Factory(http) { spec ->
            val headers = HashMap<String, String>()
            val shown = sources()
            if (spec.httpRequestHeaders.keys.none { it.equals("User-Agent", true) }) {
                headers["User-Agent"] = PlayerUaLogic.forStream(spec.uri.toString(), shown, BuildConfig.VERSION_NAME)
            }
            if (spec.httpRequestHeaders.keys.none { it.equals("Cookie", true) }) {
                StalkerStreamLogic.cookieFor(spec.uri.toString(), shown.map { it.url })?.let { headers["Cookie"] = it }
            }
            if (headers.isEmpty()) spec else spec.withAdditionalHeaders(headers)
        }

    /** For a player or probe that lives for one stream: the playlists are read once, when it is built. */
    fun wrap(ctx: Context, http: DataSource.Factory): DataSource.Factory {
        val snapshot = sources(ctx)
        return wrap(http) { snapshot }
    }
}
