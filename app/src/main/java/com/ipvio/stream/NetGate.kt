package com.ipvio.stream

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** T-737: a request the kill switch refused. An [IOException], so every caller treats it like "no network". */
class NetBlockedException : IOException("VPN kill switch: the app's internet is blocked")

/**
 * T-737: the one gate of the kill switch for all traffic of the app (no Android imports). [blocked] is read on network threads;
 * it closes before [AppVpn] shows a new state and opens after it. With the switch off nothing here has an effect.
 * The layers that ask it: [selector] (default proxy selector, and set on every OkHttp client), [interceptor] (OkHttp),
 * [GatedDataSource] (player, previews, downloads, DRM: Android's `HttpURLConnection` goes on directly when a proxy fails,
 * so the selector does not close it), [AppDns], the trailer's WebView.
 */
object NetGate {
    /** [blocked] after the change; [cut] = connections that exist were made without the VPN and must end. */
    data class Change(val blocked: Boolean, val cut: Boolean)

    private var switchOn = false
    private var stored = false
    private var up = false
    private var lifted = false

    @Volatile var blocked = false
        private set
    /** Counts every [Change.cut]: a stream opened before it must not be read any further. Never changes with the switch off. */
    @Volatile var epoch = 0
        private set

    private val listeners = CopyOnWriteArrayList<(Change) -> Unit>()
    private val clients = CopyOnWriteArrayList<OkHttpClient>()

    /** Ends calls and connections; off the caller's thread (closing a socket on the main thread is not allowed). Tests replace it. */
    internal var background: (() -> Unit) -> Unit = { work -> thread(name = "net-gate") { work() } }

    fun observe(listener: (Change) -> Unit) { listeners.add(listener) }

    /** The switch and whether a configuration is stored. */
    fun configure(switchOn: Boolean, stored: Boolean) = change {
        this.switchOn = switchOn
        this.stored = stored
        if (!switchOn) lifted = false
    }

    /** The tunnel is up (state ON) or anything else. A connection ends "Continue without VPN". */
    fun tunnel(isUp: Boolean) = change {
        up = isUp
        if (isUp) lifted = false
    }

    /** "Continue without VPN": open until the process ends or the VPN is connected again. */
    fun lift() = change { lifted = true }

    private fun change(edit: () -> Unit) {
        val c = synchronized(this) {
            val was = blocked
            val wasLifted = lifted
            edit()
            val now = VpnLogic.blocked(switchOn, stored, up, lifted)
            // Also when the VPN comes up after "Continue without VPN": what runs now went out without it
            val cut = (now && !was) || (switchOn && wasLifted && up)
            if (cut) epoch++
            blocked = now
            if (now == was && !cut) return
            Change(now, cut)
        }
        if (c.cut) {
            // Android can set its own selector again when the system proxy changes
            if (installed) ProxySelector.setDefault(selector)
            background { cutConnections() }
        }
        listeners.forEach { runCatching { it(c) } }
    }

    /** True when a connection to [host] is refused now. */
    fun blocks(host: String?): Boolean = blocked && !VpnLogic.localHost(host)

    /** True when Media3 may not open or read this address now (files and other local sources never). */
    fun blocksMedia(scheme: String?, host: String?): Boolean = blocked && VpnLogic.mediaRefused(scheme, host)

    /** A client whose calls and connections end when the block starts. Derived clients share both. */
    fun watch(client: OkHttpClient): OkHttpClient = client.also { clients.add(it) }

    private fun cutConnections() {
        for (c in clients) runCatching {
            (c.dispatcher.queuedCalls() + c.dispatcher.runningCalls())
                .filter { !VpnLogic.localHost(it.request().url.host) }
                .forEach { it.cancel() }
            c.connectionPool.evictAll()
        }
    }

    /** For OkHttp, as application interceptor (first) and as network interceptor (every redirect and reused connection). */
    val interceptor = Interceptor { chain ->
        if (blocks(chain.request().url.host)) throw NetBlockedException()
        chain.proceed(chain.request())
    }

    /** The client of the image loader: as its default, plus the gate. */
    val imageClient: OkHttpClient by lazy {
        watch(OkHttpClient.Builder().proxySelector(selector).addInterceptor(interceptor).addNetworkInterceptor(interceptor).build())
    }

    /** A closed port of the device itself: a connection to it fails at once and nothing is looked up. */
    internal val sink = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 9))

    @Volatile private var installed = false
    @Volatile internal var original: ProxySelector? = null

    /** While not blocked: exactly the answer of the selector that would be the default without this one. */
    val selector: ProxySelector = object : ProxySelector() {
        private fun previous(): ProxySelector? = getDefault().takeIf { it !== this } ?: original

        override fun select(uri: URI?): List<Proxy> {
            if (uri != null && blocks(uri.host)) return listOf(sink)
            return previous()?.select(uri) ?: listOf(Proxy.NO_PROXY)
        }

        override fun connectFailed(uri: URI?, address: SocketAddress?, failure: IOException?) {
            if (address != sink.address()) previous()?.connectFailed(uri, address, failure)
        }
    }

    /** Makes [selector] the default of the process. Called before anything can build a client. */
    @Synchronized
    fun install() {
        if (installed) return
        original = ProxySelector.getDefault()
        ProxySelector.setDefault(selector)
        installed = true
    }

    /** Tests only. */
    internal fun reset() = synchronized(this) {
        switchOn = false; stored = false; up = false; lifted = false; blocked = false; epoch = 0
        listeners.clear(); clients.clear()
    }
}
