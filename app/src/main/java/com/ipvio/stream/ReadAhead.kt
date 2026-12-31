package com.ipvio.stream

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SharedMemory
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.nio.ByteBuffer

/**
 * T-719 (#586): "Larger read-ahead for movies (beta)", off by default. A data source between the player and the network:
 * one connection, a thread that reads on into a ring outside the Java heap, the player reads from the ring
 * ([ReadAheadPipe]). Only the file of a movie or episode over http or https with a known length, and only in the largest
 * memory class ([ReadAheadLogic]). Nothing is written to storage.
 *
 * With the switch off [factory] hands out the data sources of the factory behind it, unwrapped.
 *
 * A jump outside the player's own buffer behaves as without the switch: Media3 closes the data source and opens it at the
 * new place, and `close` ends thread, connection and ring.
 */
@OptIn(UnstableApi::class)
object ReadAhead {
    private val lock = Any()

    /** The one ring of the app, so a queued next episode never holds a second one. */
    private var current: ReadAheadPipe? = null

    @Volatile private var possible = false
    @Volatile private var ringMb = 0
    @Volatile private var startedAt = 0L
    @Volatile private var givenBack = false

    fun supported(ctx: Context): Boolean = ReadAheadLogic.supported(Build.VERSION.SDK_INT, Mem.tier(ctx))

    /** [movie] is asked at each open: true for a movie or episode. */
    fun factory(ctx: Context, inner: DataSource.Factory, movie: () -> Boolean): DataSource.Factory {
        val app = ctx.applicationContext
        possible = supported(app)
        return DataSource.Factory {
            val upstream = inner.createDataSource()
            if (PlaybackPrefs.readAhead && possible) ReadAheadDataSource(app, upstream, movie) else upstream
        }
    }

    /** Memory is short ([Mem.trim]): the ring is freed, playback goes on with a new request at the same place. */
    fun giveBack() {
        val pipe = synchronized(lock) { current } ?: return
        givenBack = true
        pipe.giveBack()
    }

    /** For the movie's report line: what the read-ahead did for a playback that began at [since] (elapsed realtime). */
    fun report(since: Long): String = when {
        !PlaybackPrefs.readAhead -> "off"
        !possible -> "not on this device"
        startedAt < since -> "not used"
        else -> "$ringMb MB" + (if (givenBack) ", given back" else "")
    }

    /** The pipe made by [create] when no other one runs, else null. */
    internal fun claim(create: () -> ReadAheadPipe?): ReadAheadPipe? = synchronized(lock) {
        if (current != null) null else create()?.also { current = it }
    }

    internal fun started(bytes: Int) {
        ringMb = bytes / (1024 * 1024)
        startedAt = SystemClock.elapsedRealtime()
        givenBack = false
    }

    internal fun finished(pipe: ReadAheadPipe) = synchronized(lock) { if (current === pipe) current = null }
}

/** The ring's memory: shared memory of the system, mapped into the app, not part of the Java heap. */
@RequiresApi(Build.VERSION_CODES.O_MR1)
private class SharedRing private constructor(private val shared: SharedMemory, val buffer: ByteBuffer) {
    fun free() {
        runCatching { SharedMemory.unmap(buffer) }
        runCatching { shared.close() }
    }

    companion object {
        /** Null when the system does not give the memory. */
        fun allocate(bytes: Int): SharedRing? = runCatching {
            val shared = SharedMemory.create("ipvio-read-ahead", bytes)
            try {
                SharedRing(shared, shared.mapReadWrite())
            } catch (t: Throwable) {
                shared.close()
                throw t
            }
        }.getOrNull()
    }
}

/**
 * [upstream] with a ring behind it once one open has run long enough. The loader thread calls this class; while a pipe runs,
 * only the pipe's thread calls [upstream], so address and response headers are kept from before.
 */
@OptIn(UnstableApi::class)
private class ReadAheadDataSource(
    private val context: Context, private val upstream: DataSource, private val movie: () -> Boolean
) : DataSource {
    private var spec: DataSpec? = null
    private var length = C.LENGTH_UNSET.toLong()
    private var delivered = 0L
    private var mayStart = false
    private var pipe: ReadAheadPipe? = null
    private var pipedUri: Uri? = null
    private var pipedHeaders: Map<String, List<String>> = emptyMap()

    override fun addTransferListener(transferListener: TransferListener) = upstream.addTransferListener(transferListener)

    override fun open(dataSpec: DataSpec): Long {
        mayStart = false
        // Errors of the open (and the backup servers behind it) stay as they are: this runs on the loader thread
        val n = upstream.open(dataSpec)
        spec = dataSpec
        length = n
        delivered = 0L
        mayStart = n != C.LENGTH_UNSET.toLong() &&
            ReadAheadLogic.isMovieFile(movie(), dataSpec.uri.scheme, dataSpec.httpRequestHeaders.keys)
        return n
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val p = pipe
        if (p != null) {
            val n = p.read(buffer, offset, length)
            if (n != ReadAheadPipe.GIVEN_BACK) {
                if (n > 0) delivered += n
                return if (n == ReadAheadPipe.END) C.RESULT_END_OF_INPUT else n
            }
            if (!openAgain(p)) return C.RESULT_END_OF_INPUT
        }
        val n = upstream.read(buffer, offset, length)
        if (n > 0) {
            delivered += n
            if (mayStart && delivered >= ReadAheadLogic.START_AFTER_BYTES) start()
        }
        return n
    }

    private fun start() {
        mayStart = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        val remaining = length - delivered
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        val bytes = ReadAheadLogic.ringBytes(remaining, info.availMem - info.threshold, info.lowMemory)
        if (bytes == 0) return
        pipe = ReadAhead.claim { pipeOf(manager, bytes, remaining) }
    }

    /** A running pipe over [upstream], or null when memory or thread are not to be had; [upstream] is then untouched. */
    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun pipeOf(manager: ActivityManager, bytes: Int, remaining: Long): ReadAheadPipe? {
        val ring = SharedRing.allocate(bytes) ?: return null
        pipedUri = upstream.uri
        pipedHeaders = upstream.responseHeaders
        val from = object : ReadAheadUpstream {
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int = upstream.read(buffer, offset, length)
            override fun close() = upstream.close()
        }
        val info = ActivityManager.MemoryInfo()
        val pipe = ReadAheadPipe(ring.buffer, from, remaining, ring::free, { manager.getMemoryInfo(info); info.lowMemory })
        ReadAhead.started(bytes)
        return try {
            pipe.start()
            pipe
        } catch (e: OutOfMemoryError) {
            ring.free()
            null
        }
    }

    /**
     * The ring was given back: end the pipe (which closes its connection), then ask for the rest at the same place and read it
     * directly. false = nothing is left to ask for.
     */
    private fun openAgain(p: ReadAheadPipe): Boolean {
        end(p)
        Diag.note("Read-ahead: memory is short, given back")
        if (delivered >= length) return false
        upstream.open(spec!!.subrange(delivered))
        return true
    }

    private fun end(p: ReadAheadPipe) {
        pipe = null
        try {
            p.close()
        } finally {
            ReadAhead.finished(p)
        }
    }

    override fun getUri(): Uri? = if (pipe != null) pipedUri else upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = if (pipe != null) pipedHeaders else upstream.responseHeaders

    override fun close() {
        mayStart = false
        val p = pipe
        if (p != null) end(p) else upstream.close()   // a pipe's thread has closed the connection itself
    }
}
