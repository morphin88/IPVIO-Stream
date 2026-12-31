package com.ipvio.stream

/**
 * T-049e: checks of a WireGuard configuration file before it is stored (pure logic, no Android imports).
 * The library parses it again when connecting; this only keeps obviously wrong or huge files out and builds the text shown in the settings.
 * The private key is never shown or logged.
 */
object VpnLogic {
    const val MAX_BYTES = 16 * 1024

    /** T-735: the first network load of the start waits at most this long for the VPN. */
    const val START_WAIT_MS = 8_000L

    /** T-735: what "Connect when the app starts" does at a start. */
    enum class AtStart { SKIP, CONNECT, NOT_POSSIBLE }

    /**
     * T-735: the decision at the start. [permitted] = the app may bring the tunnel up without a system window and without
     * pushing another VPN app aside. [busy] = connected or connecting. [tried] and [stoppedByHand] belong to this process.
     */
    fun atStart(switchOn: Boolean, stored: Boolean, permitted: Boolean, busy: Boolean, tried: Boolean, stoppedByHand: Boolean): AtStart =
        when {
            !switchOn || !stored || busy || tried || stoppedByHand -> AtStart.SKIP
            !permitted -> AtStart.NOT_POSSIBLE
            else -> AtStart.CONNECT
        }

    /** T-735: true while a load still waits for the VPN. [sinceStartMs] counts from the start of the automatic connect. */
    fun keepWaiting(connecting: Boolean, sinceStartMs: Long): Boolean = connecting && sinceStartMs < START_WAIT_MS

    /** T-736: what the warning window says. [GONE] = the tunnel ended by itself, [SILENT] = it is up but the server does not answer. */
    enum class Warning { GONE, SILENT }

    /** T-736: a server that never answered counts as silent this long after connecting, when data was sent. */
    const val FIRST_HANDSHAKE_MS = 20_000L
    /** T-736: and after data has been waiting for an answer at least this long. */
    const val FIRST_ANSWER_MS = 10_000L
    /** T-736: WireGuard renews the handshake about every two minutes while data is sent; older than this is not normal. */
    const val STALE_HANDSHAKE_MS = 200_000L
    /** T-736: one lost packet or a renewal on its way is not silence: data has to stay unanswered at least this long. */
    const val UNANSWERED_MS = 30_000L
    /** T-736: samples further apart than this (standby, app not in front) are not compared for silence. */
    const val SAMPLE_GAP_MS = 45_000L
    const val CHECK_MS = 15_000L
    const val CHECK_FIRST_MS = 5_000L

    /**
     * T-736: the tunnel is down without the user. [wanted] as in T-735; [connected] is false after "Disconnect" and while an
     * own connect or reconnect runs.
     */
    fun droppedByItself(wanted: Boolean, connected: Boolean): Boolean = wanted && connected

    /** T-736: one reading of the tunnel. [now] is a monotonic clock with standby; [handshake] is the library's value, 0 = never. */
    data class Sample(val now: Long, val rx: Long, val tx: Long, val handshake: Long)

    /**
     * T-736: what the readings say about the server. [since] = connected (or looked at again after a pause), [handshakeAt] = when
     * the newest handshake was first seen, [waitingSince] = when data was sent that nothing has answered yet. [answered] = this
     * reading shows a sign of life.
     */
    data class Health(
        val since: Long, val last: Sample? = null, val handshakeAt: Long? = null, val waitingSince: Long? = null,
        val silent: Boolean = false, val answered: Boolean = false,
    )

    /** T-736: the next state from a reading. The age of a handshake is measured by [Sample.now], not by the wall clock. */
    fun health(h: Health, s: Sample): Health {
        val last = h.last
        if (last == null) {
            return h.copy(
                last = s, handshakeAt = if (s.handshake > 0) s.now else null,
                waitingSince = if (s.handshake == 0L && s.tx > 0 && s.rx == 0L) s.now else null,
                silent = false, answered = s.handshake > 0,
            ).judged(s, sending = false)
        }
        val newHandshake = s.handshake > 0 && s.handshake != last.handshake
        val answered = newHandshake || s.rx > last.rx
        val handshakeAt = if (newHandshake) s.now else h.handshakeAt
        // After a pause the old readings say nothing about the last seconds: start waiting anew
        if (s.now - last.now > SAMPLE_GAP_MS) {
            return h.copy(since = s.now, last = s, handshakeAt = handshakeAt, waitingSince = null, silent = false, answered = answered)
        }
        val sending = s.tx > last.tx
        val waiting = if (answered) null else h.waitingSince ?: if (sending) s.now else null
        return h.copy(last = s, handshakeAt = handshakeAt, waitingSince = waiting, silent = h.silent && !answered, answered = answered)
            .judged(s, sending)
    }

    private fun Health.judged(s: Sample, sending: Boolean): Health {
        val waiting = waitingSince ?: return this
        val dead = if (s.handshake == 0L) s.now - since >= FIRST_HANDSHAKE_MS && s.now - waiting >= FIRST_ANSWER_MS
        else sending && s.now - waiting >= UNANSWERED_MS && s.now - (handshakeAt ?: s.now) >= STALE_HANDSHAKE_MS
        return if (dead) copy(silent = true) else this
    }

    /** T-736: how long until the next reading. Faster until the first handshake of a new connection. */
    fun nextCheckMs(h: Health, now: Long): Long =
        if ((h.last?.handshake ?: 0L) == 0L && now - h.since < FIRST_HANDSHAKE_MS) CHECK_FIRST_MS else CHECK_MS

    /**
     * T-737: the kill switch blocks the app's internet. [up] = the state is ON; every other state, also an unknown one, is
     * not. [lifted] = "Continue without VPN".
     */
    fun blocked(switchOn: Boolean, stored: Boolean, up: Boolean, lifted: Boolean): Boolean = switchOn && stored && !up && !lifted

    /** T-737: false for sources on the device itself. */
    fun networkScheme(scheme: String?): Boolean = when (scheme?.lowercase()) {
        null, "", "file", "content", "asset", "data", "rawresource", "android.resource", "tap" -> false
        else -> true
    }

    /**
     * T-737: may Media3 open this address while blocked? Never over http or https, also not to a private address: its HTTP
     * source follows redirects itself and a local server can send it anywhere (there is no check per hop). Everything else
     * as in [localHost].
     */
    fun mediaRefused(scheme: String?, host: String?): Boolean =
        networkScheme(scheme) && (scheme.equals("http", true) || scheme.equals("https", true) || !localHost(host))

    /**
     * T-737: does this configuration send all traffic of the app [packageName] through the tunnel? As `GoBackend` builds it
     * (1.0.20260102): per family the whole range must be routed, unless there is exactly one peer with a default route and
     * the family is not configured at all (Android then blocks it). The app must not be left out by the lists of apps.
     */
    fun coversApp(text: String, packageName: String): Boolean {
        var section = ""
        var peers = 0
        val allowed = ArrayList<String>()
        val own = ArrayList<String>()
        val included = ArrayList<String>()
        val excluded = ArrayList<String>()
        for (raw in text.lines()) {
            val line = raw.substringBefore('#').trim()
            if (line.startsWith("[")) {
                section = line.lowercase()
                if (section == "[peer]") peers++
                continue
            }
            val i = line.indexOf('=')
            if (i <= 0) continue
            val key = line.substring(0, i).trim().lowercase()
            val values = line.substring(i + 1).split(',').map { it.trim() }.filter { it.isNotEmpty() }
            when {
                section == "[peer]" && key == "allowedips" -> allowed += values
                section != "[interface]" -> Unit
                key == "address" || key == "dns" -> own += values
                key == "includedapplications" -> included += values
                key == "excludedapplications" -> excluded += values
            }
        }
        if (packageName in excluded || (included.isNotEmpty() && packageName !in included)) return false
        val routes = allowed.mapNotNull { a ->
            val mask = a.substringAfter('/', "").trim().toIntOrNull() ?: return@mapNotNull null
            a.substringBefore('/').trim() to mask
        }
        val blocksUnused = peers == 1 && routes.any { it.second == 0 }
        fun covered(v6: Boolean): Boolean {
            val family = routes.filter { (':' in it.first) == v6 }
            if (family.any { it.second == 0 }) return true
            val halves = family.filter { it.second == 1 }.mapNotNull { upperHalf(it.first) }
            if (true in halves && false in halves) return true
            // A name in "DNS =" is a search domain and configures no family
            val used = own.map { it.substringBefore('/') }.any { if (v6) ':' in it else ipv4(it) != null }
            return blocksUnused && !used && allowed.none { (':' in it) == v6 }
        }
        return covered(false) && covered(true)
    }

    /** True for the upper half of the address range, false for the lower, null when [address] is no number. */
    private fun upperHalf(address: String): Boolean? {
        ipv4(address)?.let { return it[0] >= 128 }
        if (':' !in address || address.any { it !in "0123456789abcdefABCDEF:." }) return null
        val b = runCatching { java.net.InetAddress.getByName(address).address }.getOrNull() ?: return null
        return (b[0].toInt() and 0x80) != 0
    }

    /**
     * T-737: true for the device itself and for private addresses given as numbers; these stay reachable while blocked.
     * A name is never local (it would have to be looked up).
     */
    fun localHost(host: String?): Boolean {
        val h = host?.removePrefix("[")?.removeSuffix("]")?.substringBefore('%')?.lowercase() ?: return false
        if (h == "localhost") return true
        ipv4(h)?.let { return privateV4(it) }
        // Only a number can contain a colon here, so nothing is looked up
        if (':' !in h || h.any { it !in "0123456789abcdef:." }) return false
        val a = runCatching { java.net.InetAddress.getByName(h) }.getOrNull() ?: return false
        val b = a.address
        if (b.size == 4) return privateV4(IntArray(4) { b[it].toInt() and 0xFF })
        return a.isLoopbackAddress || a.isLinkLocalAddress || (b[0].toInt() and 0xFE) == 0xFC
    }

    private fun ipv4(h: String): IntArray? {
        val parts = h.split('.')
        if (parts.size != 4) return null
        return IntArray(4) { i ->
            val p = parts[i]
            // A leading zero is read differently by different stacks (octal): not treated as a known number
            if (p.isEmpty() || p.length > 3 || p.any { it !in '0'..'9' } || (p.length > 1 && p[0] == '0') || p.toInt() > 255) return null
            p.toInt()
        }
    }

    private fun privateV4(a: IntArray): Boolean =
        a[0] == 10 || a[0] == 127 || (a[0] == 172 && a[1] in 16..31) || (a[0] == 192 && a[1] == 168) || (a[0] == 169 && a[1] == 254)

    /** T-737: which window is shown: none, the blocked app, or the warning of T-736. */
    enum class Window { NONE, BLOCKED, WARNING }

    /** T-737: [connecting] = a connect runs or the one of the start is about to; [dismissed] = the blocked window was closed. */
    fun window(blocked: Boolean, connecting: Boolean, dismissed: Boolean, warning: Warning?): Window = when {
        blocked -> if (connecting || dismissed) Window.NONE else Window.BLOCKED
        warning != null -> Window.WARNING
        else -> Window.NONE
    }

    /** null = looks like a WireGuard configuration, otherwise the reason (German settings text). */
    fun check(text: String?): String? {
        if (text.isNullOrBlank()) return "Die Datei ist leer."
        if (text.length > MAX_BYTES) return "Die Datei ist zu groß für eine WireGuard-Konfiguration."
        val lines = text.lines().map { it.trim() }
        if (lines.none { it.equals("[Interface]", ignoreCase = true) }) return "Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt."
        if (lines.none { it.equals("[Peer]", ignoreCase = true) }) return "Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt."
        if (value(lines, "PrivateKey") == null) return "Der PrivateKey fehlt in der Konfiguration."
        if (value(lines, "Endpoint") == null) return "Der Endpoint (Server) fehlt in der Konfiguration."
        return null
    }

    private fun value(lines: List<String>, key: String): String? =
        lines.firstNotNullOfOrNull { l ->
            val i = l.indexOf('=')
            if (i > 0 && l.substring(0, i).trim().equals(key, ignoreCase = true)) l.substring(i + 1).trim().takeIf { it.isNotEmpty() } else null
        }

    /** The server of the first peer without the port, for the settings page (for example "se-sto.example.net"). */
    fun serverName(text: String): String? {
        val ep = value(text.lines().map { it.trim() }, "Endpoint") ?: return null
        val host = if (ep.startsWith("[")) ep.substringBefore(']').removePrefix("[") else ep.substringBeforeLast(':', ep)
        return host.takeIf { it.isNotBlank() }
    }
}
