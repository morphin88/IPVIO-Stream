package com.ipvio.stream

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/**
 * Live buffer for ONE channel (see [TapLogic]): one connection to the provider, the data lands in pieces on
 * the storage. Player and recording read from it. If the connection drops, it reconnects and keeps writing.
 *
 * Lifetime via counters: [acquire]/[release]. When nobody is attached any more (player closed, no recording), it is closed
 * and the folder deleted.
 */
class LiveTap(
    val id: Int, url: String, private val dir: File, private val maxBytes: Long, ua: String,
    /** T-546: the portal channel ("stalker://…") the address was made for, null without a portal. */
    val item: String? = null,
    /** T-546: a new address of [item] from the portal, null = it gave none. Blocks. */
    private val fresh: (String) -> String? = { null },
    /** T-546: a recording reads from this buffer. */
    private val recording: (LiveTap) -> Boolean = { false },
    /** T-527a: chosen rewind time in minutes, 0 = by size. */
    val rewindMin: Int = 0,
    /** T-527a: with a rewind time: bytes the buffer may hold, asked at every new piece with the bytes held. null = by size. */
    private val room: ((Long) -> Long)? = null,
    /** The shown playlists, for the repeat after a 403 (T-508) and the portal's cookie. */
    private val sources: () -> List<PlayerUaLogic.Source> = { emptyList() }
) {
    private class Target(val url: String, val ua: String)
    @Volatile private var target = Target(url, ua)
    /** Address of the next connection; a portal channel can get a newer one ([renew]). */
    val url: String get() = target.url

    private val lock = Object()
    @Volatile var written = 0L
        private set
    /** First byte position still present (older pieces are deleted). */
    @Volatile var start = 0L
        private set
    @Volatile var closed = false
        private set
    /** Final error (e.g. login rejected); then the buffer stops writing. */
    @Volatile var failure: String? = null
        private set
    /** Number of reconnects (for the hint in the player). */
    @Volatile var reconnects = 0
        private set
    /** T-527a: true while the free space, not the chosen rewind time, cuts the buffer. */
    @Volatile var spaceLimited = false
        private set
    /** T-674: the last answer was a refusal that may be a used-up connection limit (the player then says so). */
    @Volatile var limited = false
        private set
    private var limit = maxBytes
    val index = TapLogic.TimeIndex()
    /** Start of the buffer: clock time (for show times from the TV guide) and monotonic time (for the distance). */
    val startedWall = System.currentTimeMillis()
    private val startedMono = System.nanoTime()
    private var refs = 0
    private var thread: Thread? = null

    private val client: OkHttpClient = Net.base.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(TlsFallback.interceptor())
        // T-546 (S4-09): the cookie of the portal login, as the player sends it (B-267). Asked per hop: another host gets none.
        .addNetworkInterceptor { chain ->
            val r = chain.request()
            val cookie = if (r.header("Cookie") != null) null else StalkerStreamLogic.cookieFor(r.url.toString(), sources().map { it.url }, item)
            chain.proceed(if (cookie == null) r else r.newBuilder().header("Cookie", cookie).build())
        }
        .build()

    /** Milliseconds since the start of the buffer. */
    fun nowMs(): Long = (System.nanoTime() - startedMono) / 1_000_000

    /** Time (ms since start) of the oldest data still present. */
    fun oldestMs(): Long = index.msAt(start)

    fun acquire(): LiveTap { synchronized(lock) { refs++ }; return this }

    /** true if nobody uses the buffer afterwards (it is then closed). */
    fun release(): Boolean {
        val last = synchronized(lock) { refs = (refs - 1).coerceAtLeast(0); refs == 0 }
        if (last) close()
        return last
    }

    fun users(): Int = synchronized(lock) { refs }

    private fun chunkFile(idx: Long) = File(dir, "c$idx.ts")

    fun begin() {
        dir.mkdirs()
        val t = Thread({ run() }, "LiveTap-$id")
        t.isDaemon = true
        thread = t
        t.start()
    }

    /** Rebuild the connection immediately (player thinks it hangs). */
    fun kick() { runCatching { call?.cancel() } }

    /**
     * T-546 (S4-10): a newer address of the same portal channel. The buffer keeps its one connection: it takes the address for the next
     * one, and only when no data comes right now it connects again at once.
     */
    fun renew(url: String) {
        if (url == target.url || !TapLogic.tappable(url)) return
        target = targetOf(url)
        if (receiving && nowMs() - lastData < LiveTapLogic.STUCK_MS) return
        kick()
        synchronized(lock) { hurry = true; lock.notifyAll() }
    }

    private fun targetOf(url: String) = Target(url, PlayerUaLogic.forStream(url, sources(), BuildConfig.VERSION_NAME))

    /** Waits [ms]. true = [renew] brought a new address: no more waiting. */
    private fun pause(ms: Long): Boolean = synchronized(lock) {
        val until = nowMs() + ms
        while (!closed && !hurry) {
            val left = until - nowMs()
            if (left <= 0) break
            lock.wait(left)
        }
        hurry.also { hurry = false }
    }

    private var hurry = false
    @Volatile private var receiving = false
    @Volatile private var lastData = 0L

    @Volatile private var call: okhttp3.Call? = null

    private var out: OutputStream? = null
    /** Opens a piece for appending; tests replace it to imitate a full disk. */
    internal var openStream: (File) -> OutputStream = { FileOutputStream(it, true) }
    private var outIdx = -1L
    private var lastSample = -1000L

    /**
     * Append received data to the buffer (piece by piece), note the time, delete old pieces.
     * false = the storage does not take any more data ([failure] is set).
     */
    internal fun append(buf: ByteArray, n: Int): Boolean {
        var done = 0
        while (done < n) {
            val pos = written
            val idx = TapLogic.chunkOf(pos)
            if (idx != outIdx) {
                trim()   // what the last limit no longer allows goes first, or the buffer grew by one piece each time
                closeOut()
                outIdx = idx
                // The free space is read again for every piece (on the buffer's thread)
                if (room != null) limit = maxOf(room.invoke(pos - start), 3 * TapLogic.CHUNK)   // T-527a: with a rewind time
                else limit = TapLogic.limit(maxBytes, pos - start, dir.usableSpace)   // T-575 (S7-04)
                outIdx = idx
                // T-527a: the free space is read again for every piece (on the buffer's thread)
                room?.let { limit = maxOf(it(written - start), 3 * TapLogic.CHUNK) }
            }
            val off = TapLogic.offsetIn(pos)
            val k = minOf((TapLogic.CHUNK - off).toInt(), n - done)
            val ok = TapLogic.writeRetrying(
                write = { (out ?: openPiece(idx)).write(buf, done, k) },
                cut = { closeOut(); cutPiece(idx, off) },
                free = { dir.isDirectory && dropOldest(idx) }
            )
            if (!ok) { failure = "Zu wenig freier Speicher für den Live-Puffer"; return false }
            done += k
            synchronized(lock) { written = pos + k; lock.notifyAll() }
        }
        val now = nowMs()
        lastData = now
        if (now - lastSample >= 500) { lastSample = now; index.add(now, written) }
        trim()
        return true
    }

    private fun openPiece(idx: Long): OutputStream {
        if (!closed) dir.mkdirs()
        return openStream(chunkFile(idx)).also { out = it }
    }

    private fun closeOut() {
        runCatching { out?.close() }
        out = null
    }

    /** Back to [length] bytes, so a repeated write does not store anything twice. */
    private fun cutPiece(idx: Long, length: Long) {
        val f = chunkFile(idx)
        if (f.length() != length) RandomAccessFile(f, "rw").use { it.setLength(length) }
    }

    /** Disk full: the oldest piece goes. false = only the piece being written ([writing]) is left. */
    private fun dropOldest(writing: Long): Boolean {
        val i = TapLogic.chunkOf(start)
        if (closed || i >= writing) return false
        dropTo((i + 1) * TapLogic.CHUNK)
        limit = minOf(limit, written - start)   // no room to grow until the space is read again
        if (rewindMin > 0) spaceLimited = true
        return true
    }

    private fun run() {
        var failures = 0   // T-546: rounds in a row without a good connection
        var refusals = 0   // T-546: answers 401 or 403 in a row
        var noted = 0      // the last status in the log
        var trial: String? = null   // T-508: Android's identifier while the one repeat after a 403 runs
        val buf = ByteArray(64 * 1024)
        try {
            while (!closed) {
                // Taken before the request: when the connection breaks during the repeat, the normal waiting time applies
                val tried = trial
                trial = null
                val now = target
                // T-379a: the address without the playlist's header suffix; those headers win over the app's User-Agent
                val (reqUrl, reqHeaders) = StreamHeaderLogic.split(now.url)
                val host = PlayerUaLogic.hostOf(reqUrl)
                // OkHttp throws on an address it cannot read (T-546)
                val address = reqUrl.toHttpUrlOrNull() ?: run { failure = "Invalid address"; return }
                var refused = -1L   // T-546: pause after a refusal that may pass
                try {
                    val rb = Request.Builder().url(address).header("User-Agent", tried ?: BrowserUa.get(host) ?: now.ua)
                    for ((hn, hv) in reqHeaders) runCatching { rb.header(hn, hv) }   // OkHttp refuses non-ASCII values: skipped
                    val c = client.newCall(rb.build())
                    call = c
                    if (closed) return   // closed a moment ago: [close] did not see this call
                    c.execute().use { r ->
                        if (tried != null && host != null) {
                            if (r.isSuccessful) DeviceUaLogic.worked(host, tried)
                            else if (r.code == 403) DeviceUaLogic.refused(host, System.currentTimeMillis())
                        }
                        if (!r.isSuccessful) {
                            // T-508 (#478): refused with the playlist's identifier: ask once more with Android's own, at once
                            val own = reqHeaders.keys.any { it.equals("User-Agent", true) }
                            if (DeviceUaLogic.shouldTry(r.code, host, host, own, sources(), System.currentTimeMillis())) {
                                trial = DeviceUaLogic.value(System.getProperty("http.agent"))
                                if (trial != null) return@use
                            }
                            if (r.code != noted) { noted = r.code; Diag.note("Live buffer: the server answers HTTP " + r.code + " (" + StreamAccessLogic.hostTag(host) + ")") }
                            // T-546 (S6-09): many providers refuse while they still count the old connection of the login (B-396)
                            refused = LiveTapLogic.refusedPauseMs(r.code, refusals, item != null || StreamAccessLogic.isProviderHost(reqUrl, sources()), recording(this))
                            limited = refused >= 0
                            if (refused < 0 && isPermanentHttp(r.code)) { failure = PlaylistLogic.httpError(r.code); return }
                            throw IOException("HTTP " + r.code)
                        }
                        val ins = r.body?.byteStream() ?: throw IOException("leer")
                        val since = nowMs(); val from = written
                        while (!closed) {
                            val n = ins.read(buf)
                            if (n < 0) break   // server ended the stream: reconnect
                            if (n > 0) {
                                if (!append(buf, n)) {
                                    // Not the network: the buffer cannot be written, connecting again would not help
                                    if (!closed) Diag.note("Live buffer stopped: storage")
                                    return
                                }
                                receiving = true
                                refusals = 0
                                limited = false
                                if (LiveTapLogic.good(nowMs() - since, written - from)) failures = 0   // T-546 (S6-14)
                            }
                        }
                    }
                } catch (e: IOException) {
                    if (closed) break
                } finally {
                    receiving = false
                }
                if (closed || failure != null) break
                if (trial != null) continue
                reconnects++
                failures++
                if (refused >= 0) refusals++
                synchronized(lock) { lock.notifyAll() }
                val renewed = try { pause(if (refused >= 0) refused else LiveTapLogic.pauseMs(failures)) } catch (e: InterruptedException) { break }
                if (renewed) refusals = 0
                // T-546: a portal address is valid only briefly; the buffer has no connection now, so this adds none
                else if (item != null && !closed && target === now && LiveTapLogic.asksPortal(refused >= 0, failures, recording(this))) {
                    val url = fresh(item)
                    if (url != null && TapLogic.tappable(url) && target === now) target = targetOf(url)
                }
            }
        } finally {
            closeOut()
            call = null
            synchronized(lock) { lock.notifyAll() }
        }
    }

    /** Delete older pieces as soon as there are too many bytes or (T-527a) they are older than the rewind time. */
    private fun trim() {
        val sizeKeep = TapLogic.keepFrom(written, limit)
        val timeKeep = TapLogic.keepFromTime(index, nowMs(), rewindMin)
        spaceLimited = TapLogic.spaceLimited(spaceLimited, rewindMin, sizeKeep, timeKeep, start, written - start, limit)
        val keep = maxOf(sizeKeep, timeKeep)
        if (keep > start) dropTo(keep)
    }

    private fun dropTo(keep: Long) {
        var i = TapLogic.chunkOf(start)
        while (i < TapLogic.chunkOf(keep)) { chunkFile(i).delete(); i++ }
        start = keep
        index.trimBefore(keep)
    }

    /**
     * Reads from [at][0] (counted on). Waits until data is there. If the position lies before the buffer (deleted),
     * it continues from the oldest available position. -1 = buffer ended.
     * T-575 (S7-01): with [waitMs] it returns 0 when no data came for that long, so that a recording can look at its end time.
     * The player gives none and waits as long as it takes.
     */
    fun read(at: LongArray, buf: ByteArray, off: Int, len: Int, raf: Array<RandomAccessFile?>, rafIdx: LongArray, waitMs: Long = Long.MAX_VALUE): Int {
        if (at[0] < start) at[0] = start
        synchronized(lock) {
            val until = if (waitMs == Long.MAX_VALUE) waitMs else nowMs() + waitMs
            while (at[0] >= written) {
                if (closed || (failure != null && thread?.isAlive != true)) return -1
                val left = until - nowMs()
                if (left <= 0) return 0
                try { lock.wait(minOf(250L, left)) } catch (e: InterruptedException) { Thread.currentThread().interrupt(); throw InterruptedIOException() }
            }
        }
        if (at[0] < start) at[0] = start
        val pos = at[0]
        val idx = TapLogic.chunkOf(pos)
        if (rafIdx[0] != idx || raf[0] == null) {
            runCatching { raf[0]?.close() }
            raf[0] = try { RandomAccessFile(chunkFile(idx), "r") } catch (e: IOException) {
                return skipMissing(at, raf, rafIdx)
            }
            rafIdx[0] = idx
        }
        val inChunk = TapLogic.offsetIn(pos)
        val avail = minOf(written - pos, TapLogic.CHUNK - inChunk).toInt()
        val r = raf[0]!!
        r.seek(inChunk)
        val n = r.read(buf, off, minOf(len, avail))
        if (n <= 0) return skipMissing(at, raf, rafIdx)
        at[0] = pos + n
        return n
    }

    /**
     * T-527a: the data at [at] is not there (piece deleted by the trim or by the system): go on at the next piece
     * that exists, without one wait for new data. The position only moves forward, so callers never spin.
     */
    private fun skipMissing(at: LongArray, raf: Array<RandomAccessFile?>, rafIdx: LongArray): Int {
        runCatching { raf[0]?.close() }
        raf[0] = null; rafIdx[0] = -1
        if (closed) return -1
        val end = written
        at[0] = maxOf(start, TapLogic.nextPiece(at[0], end) { chunkFile(it).isFile } ?: end)
        return 0
    }

    /** Estimated data rate (bytes per second) of the recent time, 0 = unknown. */
    fun rate(): Long {
        val t1 = index.lastMs(); val t0 = maxOf(index.firstMs(), t1 - 60_000)
        if (t1 - t0 < 2000) return 0
        return (index.byteAt(t1) - index.byteAt(t0)) * 1000 / (t1 - t0)
    }

    fun close() {
        if (closed) return
        closed = true
        runCatching { call?.cancel() }
        thread?.interrupt()
        synchronized(lock) { lock.notifyAll() }
        Thread {
            runCatching { thread?.join(3000) }
            runCatching { dir.deleteRecursively() }
        }.apply { isDaemon = true }.start()
    }
}

/** All running live buffers (one per channel; player and recording share it). */
object LiveTaps {
    private val taps = HashMap<Int, LiveTap>()
    private var next = 1
    private var leftoversCleared = false
    /** Part of the folder names of this run, so the clean-up never meets a buffer in use. */
    private val session = System.currentTimeMillis()

    /** T-527b: places for the buffer: the internal cache first, then USB sticks and SD cards. */
    fun places(c: android.content.Context): List<File> =
        // The first external entry is the internal storage again
        listOf(c.cacheDir) + runCatching { c.externalCacheDirs.drop(1).filterNotNull() }.getOrDefault(emptyList())

    /** Folder of the buffers in the chosen place; internal storage when that place cannot be used. */
    private fun root(c: android.content.Context): File {
        val stored = LiveSettings.bufferDir
        if (stored > 0) {
            val all = places(c)
            val i = TapLogic.pickDir(stored, all.size) { File(all[it], "livetap").run { mkdirs(); isDirectory && canWrite() } }
            if (i > 0) return File(all[i], "livetap")
        }
        return File(c.cacheDir, "livetap").also { it.mkdirs() }
    }

    /** Leftovers after a crash, in every place: once per app start, in the background (T-054). */
    @Synchronized fun clearLeftovers(c: android.content.Context) {
        if (leftoversCleared) return
        leftoversCleared = true
        val app = c.applicationContext
        Thread {
            for (place in places(app)) runCatching {
                File(place, "livetap").listFiles()?.filter { TapLogic.isLeftover(it.name, session) }?.forEach { it.deleteRecursively() }
            }
        }.apply { isDaemon = true }.start()
    }

    @Synchronized fun get(id: Int): LiveTap? = taps[id]?.takeIf { !it.closed }

    /**
     * T-546 (S4-10): whether [t] already holds the connection of [url]: the same address, or the same portal channel ([item]), whose
     * address is a new one each time. A buffer that failed or was closed is never taken again.
     */
    internal fun serves(t: LiveTap, url: String, item: String?): Boolean =
        !t.closed && t.failure == null && (t.url == url || (item != null && t.item == item))

    /** T-623: whether a running buffer serves [url] (see [serves]). */
    @Synchronized fun holds(url: String): Boolean = StalkerStreamLogic.itemOf(url).let { item -> taps.values.any { serves(it, url, item) } }

    /** Take the existing buffer for this address or start a new one. null = too little memory. */
    @Synchronized fun open(c: android.content.Context, url: String): LiveTap? {
        val item = StalkerStreamLogic.itemOf(url)
        taps.values.firstOrNull { serves(it, url, item) }?.let { it.renew(url); return it.acquire() }
        taps.entries.removeAll { it.value.closed }
        // Closed buffers delete their own folder in the background
        clearLeftovers(c)
        val root = root(c)
        // A buffer that runs only for a recording (rewinding off) never grows by time
        val minutes = TapLogic.effectiveRewindMin(LiveSettings.timeshift, LiveSettings.rewindMin)
        val mb = LiveSettings.bufferMb
        val budget = TapLogic.room(minutes, mb, 0L, root.usableSpace)
        if (budget <= 0) return null
        // T-235: the channel's playlist identifier (PlayerUaLogic), as the player sends it; UA was used for every channel
        val ua = PlayerUaLogic.forStream(url, PlayerUaHttp.sources(c), BuildConfig.VERSION_NAME)
        val app = c.applicationContext
        val dir = File(root, "t$session-$next")
        val room: ((Long) -> Long)? = if (minutes > 0) ({ held: Long -> TapLogic.room(minutes, mb, held, root.usableSpace) }) else null
        val t = LiveTap(next++, url, dir, budget, ua, item,
            fresh = { runCatching { runBlocking { StalkerApi.resolve(app, it) } }.getOrNull() }, recording = { LiveTimeshift.recording(it) },
            rewindMin = minutes, room = room) { PlayerUaHttp.sources(app) }
        taps[t.id] = t
        t.acquire()
        t.begin()
        return t
    }

    @Synchronized fun all(): List<LiveTap> = taps.values.filter { !it.closed }
}
