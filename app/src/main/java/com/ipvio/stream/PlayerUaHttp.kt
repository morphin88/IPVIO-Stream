package com.ipvio.stream

import android.content.Context
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource

/**
 * T-235 (#104, #108): Media3 HTTP requests (player, second picture, live preview, media info, downloads) carry the
 * User-Agent of the stream's playlist (PlayerUaLogic) instead of the Android default. The wrapped factory must not
 * have its own User-Agent set, because that would win over the request header.
 */
object PlayerUaHttp {

    /** The shown playlists with their identifier choice and their backup servers (HostFailover), read now. */
    fun sources(ctx: Context): List<PlayerUaLogic.Source> = PlayerUaLogic.withBackups(
        PlaylistStore.shownUrls(ctx).map { PlayerUaLogic.Source(it, PlaylistStore.nativeUa(ctx, it), PlaylistStore.customUa(ctx, it)) },
        HostFailover.groups()
    )

    /**
     * [http] with a User-Agent header per request; [sources] is asked per request. A header already set is kept.
     * #309: a stream on the host of a stored Stalker login also gets that login's MAC cookie (see [StalkerStreamLogic]).
     * T-379a: [holder] carries the headers the playlist asked for (`#EXTVLCOPT` and the like) for the stream the player plays now.
     * They go with EVERY request of that player (playlist, segments, keys, also on other hosts), as VLC does, and win over the
     * app's User-Agent and the Stalker cookie. A header Media3 set itself is kept.
     */
    fun wrap(http: DataSource.Factory, holder: StreamHeaderHolder? = null, sources: () -> List<PlayerUaLogic.Source>): DataSource.Factory {
        val named = withHeaders(http, holder, sources)
        return DataSource.Factory { DeviceUaDataSource(named.createDataSource(), holder, sources) }   // T-508
    }

    private fun withHeaders(http: DataSource.Factory, holder: StreamHeaderHolder?, sources: () -> List<PlayerUaLogic.Source>): DataSource.Factory =
        ResolvingDataSource.Factory(http) { spec ->
            val headers = HashMap<String, String>()
            // A playlist Cookie goes only to the stream's own host, never to other hosts the player asks (CDN, subtitles)
            val own = holder?.let { h -> StreamHeaderLogic.forRequest(h.headers, h.host, PlayerUaLogic.hostOf(spec.uri.toString())) }.orEmpty()
            for ((name, value) in own) {
                if (spec.httpRequestHeaders.keys.none { it.equals(name, true) }) headers[name] = value
            }
            val shown = sources()
            if (!own.containsKey("User-Agent") && spec.httpRequestHeaders.keys.none { it.equals("User-Agent", true) }) {
                // T-379b: a browser value that worked (or is tried) for this third-party host wins over the VLC default
                headers["User-Agent"] = BrowserUa.get(PlayerUaLogic.hostOf(spec.uri.toString()))
                    ?: PlayerUaLogic.forStream(spec.uri.toString(), shown, BuildConfig.VERSION_NAME)
            }
            if (!own.containsKey("Cookie") && spec.httpRequestHeaders.keys.none { it.equals("Cookie", true) }) {
                // T-546 (S4-14): several logins on one portal: the login of the channel. The parts of a stream (HLS) belong to it as well.
                val item = StalkerStreamLogic.itemOf(spec.uri.toString())?.also { holder?.item = it } ?: holder?.item
                StalkerStreamLogic.cookieFor(spec.uri.toString(), shown.map { it.url }, item)?.let { headers["Cookie"] = it }
            }
            if (headers.isEmpty()) spec else spec.withAdditionalHeaders(headers)
        }

    /** For a player or probe that lives for one stream: the playlists are read once, when it is built. */
    fun wrap(ctx: Context, http: DataSource.Factory, holder: StreamHeaderHolder? = null): DataSource.Factory {
        val snapshot = sources(ctx)
        return wrap(http, holder) { snapshot }
    }
}

/** T-508 (#478): repeats a request the provider refuses with 403 once with Android's own identifier, see [DeviceUaLogic]. */
private class DeviceUaDataSource(
    private val inner: DataSource, private val holder: StreamHeaderHolder?, private val sources: () -> List<PlayerUaLogic.Source>
) : DataSource by inner {
    // A default method of the Java interface: "by" does not pass it on
    override fun getResponseHeaders(): Map<String, List<String>> = inner.responseHeaders

    override fun open(dataSpec: DataSpec): Long = try {
        inner.open(dataSpec)
    } catch (e: HttpDataSource.InvalidResponseCodeException) {
        val host = PlayerUaLogic.hostOf(dataSpec.uri.toString())
        val ownUa = (dataSpec.httpRequestHeaders.keys + holder?.headers?.keys.orEmpty()).any { it.equals("User-Agent", true) }
        val ua = DeviceUaLogic.value(System.getProperty("http.agent"))
        if (ua == null || host == null || !DeviceUaLogic.shouldTry(e.responseCode, host, holder?.host, ownUa, sources(), System.currentTimeMillis())) throw e
        again(dataSpec, host, ua, e)
    }

    private fun again(spec: DataSpec, host: String, ua: String, first: HttpDataSource.InvalidResponseCodeException): Long {
        runCatching { inner.close() }
        val n = try {
            inner.open(spec.withAdditionalHeaders(mapOf("User-Agent" to ua)))
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            DeviceUaLogic.refused(host, System.currentTimeMillis())
            throw first
        }
        DeviceUaLogic.worked(host, ua)
        Diag.note("HTTP 403: the provider refuses the VLC identifier for streams, Android's own identifier works (" + StreamAccessLogic.hostTag(host) + ")")
        return n
    }
}

/** T-379a: the playlist headers of the stream one player plays now; read per request by [PlayerUaHttp.wrap]. */
class StreamHeaderHolder {
    @Volatile var headers: Map<String, String> = emptyMap()
    /** Host of the stream the headers belong to (lower case, null = unknown); a Cookie is sent only there. */
    @Volatile var host: String? = null
    /** T-546: the portal channel or title of the stream, once its address was asked; null = unknown. */
    @Volatile var item: String? = null
}

/**
 * T-379a: which [StreamHeaderHolder] belongs to which player, so that [openStream] can set the headers of the stream it opens.
 * Weak keys: a released player takes its entry with it. A player without an entry (for example a probe) sends no playlist headers.
 */
object StreamHeaders {
    private val holders = java.util.Collections.synchronizedMap(java.util.WeakHashMap<Any, StreamHeaderHolder>())

    /** Registers [holder] for [player] (the same one that was given to [PlayerUaHttp.wrap]). */
    fun bind(player: Any, holder: StreamHeaderHolder) { holders[player] = holder }

    /** Sets the headers of the stream [player] opens next (empty = none); no-op for a player without a holder. */
    fun apply(player: Any, headers: Map<String, String>, host: String? = null) {
        val h = holders[player] ?: return
        h.item = null
        h.host = host
        h.headers = headers
    }
}
