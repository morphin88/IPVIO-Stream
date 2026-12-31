package com.ipvio.stream

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wireguard.android.backend.BackendException
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream

/**
 * T-049e: VPN with WireGuard (official `com.wireguard.android:tunnel` library). The user imports the `.conf` file of their VPN provider
 * (Settings > General > VPN); it is stored encrypted with the device's key store and never shown. While the VPN is on, all traffic of
 * the device that goes through the app's VPN service (this includes the video stream) leaves through the tunnel.
 * T-735: optionally connects at every app start ([autoConnect]).
 * T-736: says when the tunnel ends without the user ([warning] = GONE) or its server stops answering (SILENT).
 * T-737: the kill switch ([NetGate]) blocks this app's internet while the state is not ON.
 * Not built here: no start with the device, no per-app routing. Device support (Fire OS) is **unverified**.
 */
object AppVpn {
    enum class St { OFF, CONNECTING, ON, ERROR }

    /** T-736: how long the library's service may still be ending after a "down". */
    private const val SERVICE_END_MS = 1_000L
    private const val VPN_FAILED = "Verbindung fehlgeschlagen"

    private var stateValue by mutableStateOf(St.OFF)
    /** T-737: the gate of the kill switch closes before another state shows, and opens only after ON shows. */
    var state: St
        get() = stateValue
        private set(value) {
            if (value != St.ON) NetGate.tunnel(false)
            stateValue = value
            if (value == St.ON) NetGate.tunnel(true)
        }
    var message by mutableStateOf<String?>(null)
        private set
    /** Counts every stored configuration, so the settings page refreshes after an import from the phone. */
    var configVersion by mutableStateOf(0)
        private set

    /** T-735: the user wants the VPN: true after a connect, false after "Disconnect" and after removing the configuration. */
    @Volatile var wanted = false
        private set

    /** T-736: the drop the user has not closed yet; the window or the notification shows it. */
    var warning by mutableStateOf<VpnLogic.Warning?>(null)
        private set
    /** T-736: connected, but the server does not answer. */
    var silent by mutableStateOf(false)
        private set
    /** T-736: the activity is started (in front, or in the small picture window). */
    var inFront by mutableStateOf(false)
        private set

    /** T-736: readings of the current connection (guarded by [gate]). */
    private var health: VpnLogic.Health? = null
    /** T-736: the silent server was reported and has not answered since (guarded by [gate]). */
    private var silentTold = false
    private var watch: Job? = null
    @Volatile private var appContext: Context? = null
    /** T-736: an own call changes the tunnel; its state reports are not a drop. */
    @Volatile private var ownCall = false
    @Volatile private var downAt = 0L

    private var backend: GoBackend? = null
    /** Connect and disconnect run here, so leaving the settings page or a recreated activity does not cut them off. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Every call into the tunnel library runs under this lock: the library itself is not safe against two calls at once. */
    private val backendLock = Mutex()
    private val gate = Any()
    /** Newest connect or disconnect (guarded by [gate]); an older one that runs late changes nothing. */
    private var newest = 0
    private var stoppedByHand = false
    private var triedAtStart = false
    /** T-735: true while the automatic connect of the start runs. */
    var connectingAtStart by mutableStateOf(false)
        private set
    /** T-737: the kill switch blocks the app's internet ([NetGate.blocked] for the screen). */
    var blocked by mutableStateOf(NetGate.blocked)
        private set
    /** T-737: the window of the blocked app was closed; it comes again with the next connect or drop. */
    var blockDismissed by mutableStateOf(false)
        private set
    @Volatile private var startedAt = 0L

    init {
        // Read again, so a late report of an older change cannot leave a wrong value
        NetGate.observe { blocked = NetGate.blocked }
        blocked = NetGate.blocked
    }

    private val tunnel = object : Tunnel {
        override fun getName(): String = "ipvio"
        override fun onStateChange(newState: Tunnel.State) {
            // Reports during an own connect or disconnect are ignored: that call sets the state itself. An outside end in that
            // moment is found by the comparison after the call (checkStillUp) and by the check every 15 seconds
            if (ownCall) return
            if (newState == Tunnel.State.UP) { state = St.ON; return }
            lost()
            if (state != St.ERROR && state != St.CONNECTING) state = St.OFF
        }
    }

    /** T-736: the tunnel is down and nobody here asked for it. */
    private fun lost() {
        synchronized(gate) {
            if (!VpnLogic.droppedByItself(wanted, state == St.ON)) return
            state = St.OFF; silent = false; health = null
            warning = VpnLogic.Warning.GONE
            blockDismissed = false
        }
        notifyIfAway(VpnLogic.Warning.GONE)
    }

    private fun notifyIfAway(w: VpnLogic.Warning) {
        if (inFront && !Pip.active) return
        appContext?.let { VpnNotice.show(it, w) }
    }

    /** T-736: compares with the library's own state, for an end of the tunnel that was not reported. */
    private fun checkStillUp(app: Context) {
        if (state == St.ON && !ownCall && runCatching { backend(app).getState(tunnel) != Tunnel.State.UP }.getOrDefault(false)) lost()
    }

    /** T-736: the window was closed. It comes again only after the next successful connection or answer. */
    fun dismissWarning() { warning = null }

    /** T-737: Back in the window of the blocked app: it closes, the app stays blocked. */
    fun dismissBlocked() { warning = null; blockDismissed = true }

    /** T-737: "Continue without VPN". */
    fun continueWithout(c: Context) {
        warning = null
        NetGate.lift()
        VpnNotice.cancel(c.applicationContext)
    }

    /** T-737: "Kill switch" (a setting of this device). */
    fun killOn(c: Context): Boolean = prefs(c).getBoolean("kill", false)

    /** T-737: switched on without a connection, the app connects right away. */
    fun setKill(c: Context, on: Boolean) {
        val app = c.applicationContext
        prefs(app).edit().putBoolean("kill", on).apply()
        blockDismissed = false
        NetGate.configure(on, hasConfig(app))
        if (on) beginConnect(app)
    }

    /** Device-level file, not part of the backup (it holds a private key). */
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio_vpn", Context.MODE_PRIVATE)

    fun hasConfig(c: Context): Boolean = prefs(c).getString("cfg", null) != null

    /** T-735: "Connect when the app starts" (a setting of this device). */
    fun autoOn(c: Context): Boolean = prefs(c).getBoolean("auto", false)

    fun setAuto(c: Context, on: Boolean) = prefs(c).edit().putBoolean("auto", on).apply()

    private fun text(c: Context): String? = prefs(c).getString("cfg", null)?.let { Secrets.decrypt(it) }

    /** The server of the stored configuration, for the settings page. */
    fun server(c: Context): String? = text(c)?.let { VpnLogic.serverName(it) }

    /** T-737: the stored configuration leaves traffic of the app outside the tunnel (the kill switch cannot see that). */
    fun partial(c: Context): Boolean = text(c)?.let { !VpnLogic.coversApp(it, c.packageName) } ?: false

    /** Stores a configuration after checking it. null = stored, otherwise the reason (German settings text). */
    fun save(c: Context, conf: String): String? {
        VpnLogic.check(conf)?.let { return it }
        try { Config.parse(ByteArrayInputStream(conf.toByteArray(Charsets.UTF_8))) } catch (e: Exception) { return "Die WireGuard-Konfiguration ist ungültig." }
        // The private key is never stored in plain text: without a secure key store the file is refused
        val enc = Secrets.encrypt(conf) ?: return "Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert."
        prefs(c).edit().putString("cfg", enc).apply()
        message = null
        configVersion++
        NetGate.configure(killOn(c), true)
        return null
    }

    /** Removes the configuration, ends the tunnel and switches "Connect when the app starts" and the kill switch off. */
    fun remove(c: Context) {
        // T-737: first, so removing never blocks: nobody locks themselves out
        NetGate.configure(false, false)
        disconnect(c)
        prefs(c).edit().remove("cfg").remove("auto").remove("kill").apply()
        configVersion++
    }

    /** null = the app may connect; otherwise the system asks the user once (start it with startActivityForResult). */
    fun consentIntent(c: Context): Intent? = VpnService.prepare(c.applicationContext)

    @Synchronized
    private fun backend(c: Context): GoBackend = backend ?: GoBackend(c.applicationContext).also { backend = it }

    private val busy: Boolean get() = state == St.ON || state == St.CONNECTING

    /** Connects; does nothing when already connected or connecting. */
    suspend fun connect(c: Context) { beginConnect(c.applicationContext)?.join() }

    private fun beginConnect(app: Context, atStart: Boolean = false): Job? {
        val id = synchronized(gate) {
            // The automatic connect never overrides a "Disconnect" pressed meanwhile
            if (busy || (atStart && stoppedByHand)) return null
            state = St.CONNECTING; message = null; stoppedByHand = false; warning = null; blockDismissed = false
            ++newest
        }
        return scope.launch {
            backendLock.withLock { bringUp(app, id) }
            checkStillUp(app)
        }
    }

    /**
     * T-736: "Reconnect" of the warning window. With a silent server the tunnel is still up, so it is taken down first: the
     * server's name must not be looked up through the dead tunnel. A short message gives the result.
     */
    fun reconnect(c: Context) {
        val app = c.applicationContext
        val id = synchronized(gate) {
            if (state == St.CONNECTING) return
            state = St.CONNECTING; message = null; stoppedByHand = false; warning = null; silent = false; health = null
            blockDismissed = false
            ++newest
        }
        scope.launch {
            backendLock.withLock {
                if (synchronized(gate) { id != newest }) return@withLock
                takeDown(app)
                bringUp(app, id)
            }
            checkStillUp(app)
            if (synchronized(gate) { id != newest }) return@launch
            val ok = state == St.ON
            val text = if (ok) Lang.tr("VPN verbunden")
            // The tunnel is down now: say so, because the window of a silent server said something else
            else Lang.tr(message ?: VPN_FAILED).trimEnd('.', '。') + ". " + Lang.tr(if (NetGate.blocked) VPN_BLOCKED_TEXT else VPN_GONE_TEXT)
            withContext(Dispatchers.Main) { AppToast.show(app, text, long = !ok) }
        }
    }

    /** Takes the tunnel down (under [backendLock]). The library ends its service after this call, not during it. */
    private fun takeDown(app: Context) {
        ownCall = true
        try {
            val b = backend(app)
            if (b.getState(tunnel) == Tunnel.State.UP) downAt = SystemClock.elapsedRealtime()
            b.setState(tunnel, Tunnel.State.DOWN, null)
        } catch (e: Exception) {
        } finally { ownCall = false }
    }

    private suspend fun bringUp(app: Context, id: Int) {
        if (synchronized(gate) { id != newest }) return
        appContext = app
        // T-602: the key store is read off the main thread
        val conf = text(app)
        var error: String? = "Keine Konfiguration gespeichert."
        if (conf != null) {
            // T-736: right after a "down" the old service can still be ending; it would take the new tunnel with it
            val recent = SystemClock.elapsedRealtime() - downAt < SERVICE_END_MS
            if (recent) delay(SERVICE_END_MS)
            error = up(app, conf)
            if (recent && error == null) {
                delay(SERVICE_END_MS)
                if (runCatching { backend(app).getState(tunnel) != Tunnel.State.UP }.getOrDefault(true)) error = up(app, conf)
            }
        }
        synchronized(gate) {
            // Disconnected meanwhile: the queued disconnect takes the tunnel down again
            if (id != newest) return
            if (error == null) {
                state = St.ON; wanted = true
                silent = false; silentTold = false; warning = null
                health = VpnLogic.Health(SystemClock.elapsedRealtime())
            } else { state = St.ERROR; message = error }
        }
        if (error == null) VpnNotice.cancel(app)
    }

    /** One "up" call. null = the tunnel is up, otherwise the reason (German settings text). */
    private fun up(app: Context, conf: String): String? {
        ownCall = true
        return try {
            val cfg = Config.parse(ByteArrayInputStream(conf.toByteArray(Charsets.UTF_8)))
            val b = backend(app)
            b.setState(tunnel, Tunnel.State.UP, cfg)
            if (b.getState(tunnel) == Tunnel.State.UP) null else VPN_FAILED
        } catch (e: BackendException) {
            when (e.reason) {
                BackendException.Reason.DNS_RESOLUTION_FAILURE -> VPN_NO_SERVER_NAME
                BackendException.Reason.VPN_NOT_AUTHORIZED -> "Die VPN-Berechtigung wurde nicht erteilt."
                else -> VPN_FAILED
            }
        } catch (e: Exception) {
            VPN_FAILED
        } finally { ownCall = false }
    }

    /** Disconnects, also while a connect is still running. */
    fun disconnect(c: Context) {
        val app = c.applicationContext
        val id = synchronized(gate) {
            wanted = false; stoppedByHand = true; state = St.OFF; message = null
            warning = null; silent = false; health = null; blockDismissed = false
            ++newest
        }
        VpnNotice.cancel(app)
        scope.launch {
            backendLock.withLock {
                if (synchronized(gate) { id == newest }) takeDown(app)
            }
        }
    }

    /** T-736: the activity came to the front: the server is looked at every few seconds while connected. */
    fun onStart(c: Context) {
        val app = c.applicationContext
        appContext = app
        inFront = true
        if (watch?.isActive == true) return
        watch = scope.launch {
            var next = 0L
            while (isActive) {
                delay(VpnLogic.CHECK_FIRST_MS)
                if (state != St.ON) { next = 0L; continue }
                if (SystemClock.elapsedRealtime() >= next) next = SystemClock.elapsedRealtime() + check(app)
            }
        }
    }

    /** T-736: nothing is checked while the app is not visible. */
    fun onStop() {
        inFront = false
        watch?.cancel(); watch = null
    }

    /** T-736: one reading of the tunnel. Returns how long to wait for the next one. */
    private suspend fun check(app: Context): Long {
        // A connect or disconnect runs: look again shortly
        if (!backendLock.tryLock()) return VpnLogic.CHECK_FIRST_MS
        val id = synchronized(gate) { newest }
        var down = false
        var sample: VpnLogic.Sample? = null
        try {
            val b = backend(app)
            if (b.getState(tunnel) != Tunnel.State.UP) down = true
            else {
                val st = b.getStatistics(tunnel)
                val handshake = st.peers().maxOfOrNull { st.peer(it)?.latestHandshakeEpochMillis() ?: 0L } ?: 0L
                sample = VpnLogic.Sample(SystemClock.elapsedRealtime(), st.totalRx(), st.totalTx(), handshake)
            }
        } catch (e: Exception) {
        } finally { backendLock.unlock() }
        if (down) { lost(); return VpnLogic.CHECK_MS }
        val s = sample ?: return VpnLogic.CHECK_MS
        // Without a network of its own the device is offline, which is not the server's silence
        val online = hasNetwork(app)
        var tell = false
        var answeredAgain = false
        val next = synchronized(gate) {
            if (state != St.ON || id != newest) return VpnLogic.CHECK_FIRST_MS
            val before = health ?: VpnLogic.Health(s.now)
            val h = if (online) VpnLogic.health(before, s) else VpnLogic.Health(s.now)
            health = h
            silent = h.silent
            if (h.answered) {
                silentTold = false
                if (warning == VpnLogic.Warning.SILENT) { warning = null; answeredAgain = true }
            }
            if (h.silent && !silentTold) { silentTold = true; warning = VpnLogic.Warning.SILENT; tell = true }
            VpnLogic.nextCheckMs(h, s.now)
        }
        if (answeredAgain) VpnNotice.cancel(app)
        if (tell) notifyIfAway(VpnLogic.Warning.SILENT)
        return next
    }

    private fun hasNetwork(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        cm.allNetworks.any {
            val caps = cm.getNetworkCapabilities(it)
            caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }.getOrDefault(true)

    /**
     * T-735: called at the start of the app; acts once per process and only with the switch on. No system window: without the
     * permission, or while another VPN app is active, a message says that the VPN could not connect.
     */
    fun autoConnect(c: Context) {
        val app = c.applicationContext
        synchronized(gate) {
            val d = VpnLogic.atStart(autoOn(app), hasConfig(app), true, busy, triedAtStart, stoppedByHand)
            triedAtStart = true
            if (d == VpnLogic.AtStart.SKIP) return
            startedAt = SystemClock.elapsedRealtime()
            connectingAtStart = true
        }
        scope.launch {
            try {
                var other = otherVpnActive(app)
                // The tunnel of a process that just ended (profile change) can still be listed for a moment
                if (other) { delay(1000); other = otherVpnActive(app) }
                // Android's prepare() takes the VPN away from another app without asking when this app was allowed before
                val permitted = !other && runCatching { consentIntent(app) == null }.getOrDefault(false)
                when (VpnLogic.atStart(autoOn(app), hasConfig(app), permitted, busy, false, stoppedByHand)) {
                    VpnLogic.AtStart.SKIP -> Unit
                    VpnLogic.AtStart.NOT_POSSIBLE -> tellFailed(app)
                    VpnLogic.AtStart.CONNECT -> {
                        beginConnect(app, atStart = true)?.join()
                        if (state == St.ERROR) tellFailed(app)
                    }
                }
            } finally { connectingAtStart = false }
        }
    }

    /** T-735: waits while the automatic connect of the start runs, at most [VpnLogic.START_WAIT_MS] after it began. */
    suspend fun awaitStart() {
        while (VpnLogic.keepWaiting(connectingAtStart && !synchronized(gate) { stoppedByHand }, SystemClock.elapsedRealtime() - startedAt)) delay(100)
    }

    private suspend fun tellFailed(app: Context) = withContext(Dispatchers.Main) {
        AppToast.show(app, Lang.tr(VPN_START_FAILED), long = true)
    }

    private fun otherVpnActive(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
    }.getOrDefault(false)
}
