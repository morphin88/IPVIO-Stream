package com.ipvio.stream

import java.io.IOException
import java.io.Reader
import java.io.Writer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * T-274 (T-271 package P4, second attempt): the get.php-format text of an Xtream API load goes from [XtreamApi.write] straight
 * into the parser's reader, without the raw file in between. The text is the single format: [M3uParser], the `.m3u.gz` copy, the
 * byte sizes (`Stats`), the ids and the database writer see the same lines as before. Pure Kotlin, no Android imports.
 *
 * Rollback: set [ENABLED] to false and every load takes the file path again.
 */
object XtreamPipe {
    /** Rollback switch. false = the raw file is always written and read, as before T-274. */
    const val ENABLED = true

    /**
     * Is this load allowed to stream? Every case that needs the raw file keeps the file path: a question pending or requested
     * (language count, content choice), a finished raw file that may be reused, a login that first tries get.php (the list
     * is then a file already), a login without a stored list (no size known for the storage check).
     *
     * @param api the load would go straight to the provider's API (the login is marked for the API, or categories were chosen)
     * @param questionPending the content question of a new playlist ([PlaylistStore] `chooseFor`) is open
     * @param askWanted the language question was requested ([PlaylistStore] `forceAsk` / `askRequested`) and may be asked
     * @param rawReusable a finished raw file of this login is still fresh (reused by the file path)
     * @param storedBytes size of the stored list file (`pl_<key>.m3u.gz`), 0 = none
     * @param storedSigKnown the stored list has a signature (gzip trailer, [ListSignatureLogic.storedSig]): the load goes through the
     *   file, so a refresh that downloads the same text can be skipped (T-303). A streamed load parses while it downloads and cannot
     *   compare first; on the weak-device test (T-300 made every Xtream refresh a streamed one) it parsed 297,008 entries again for 46 minutes.
     */
    fun eligible(api: Boolean, questionPending: Boolean, askWanted: Boolean, rawReusable: Boolean, storedBytes: Long, storedSigKnown: Boolean = false): Boolean =
        ENABLED && api && !questionPending && !askWanted && !rawReusable && storedBytes > 0L && !storedSigKnown

    /**
     * Stand-in for `src.length()` of the file path (storage check, window size), decided before streaming: the stored list
     * is gzip text; the file path itself sizes a stored list as 12 times its compressed size ([PlaylistStore] `buildOnce`,
     * `migrateLater`). Not the real size of this load (unknown until the end); a wrong guess only moves the storage check, the
     * database writer still stops by itself when the storage runs out and the load then takes the file path.
     */
    fun sizeEstimate(storedGzBytes: Long): Long = storedGzBytes.coerceAtLeast(0L) * 12L

    /**
     * R-14: the provider itself refused or did not deliver (login refused, no channel list, no entries): the producer failed with a
     * [PlaylistError], which the consumer sees as [PipeBroken] with that cause. The file path would ask the provider the same
     * questions and fail the same way, with a second round of failed logins (some panels block an address after a few), so the
     * error goes to the user instead of falling back. I/O, parse and storage errors keep the fallback.
     */
    fun isProviderError(e: Throwable): Boolean = e is PipeBroken && e.cause is PlaylistError

    /**
     * Runs a streamed load. Any failure ends the attempt: [stop] frees the producer, [note] reports it (Diagnostics), the result is
     * null and the caller runs the file path. Cancel from the user passes on (after [stop]). [cancelled] is asked once: a failure
     * that comes from a cancel is a cancel. A provider error ([isProviderError]) is passed on (after [stop]) as the producer's own
     * [PlaylistError].
     */
    inline fun <T> orNull(stop: () -> Unit, cancelled: () -> Boolean, note: (Throwable) -> Unit, body: () -> T): T? {
        try {
            return body()
        } catch (e: java.util.concurrent.CancellationException) {
            stop()
            throw e
        } catch (e: Throwable) {
            stop()
            if (cancelled()) throw java.util.concurrent.CancellationException("abgebrochen")
            if (isProviderError(e)) throw e.cause!!
            note(e)
            return null
        }
    }

    /** Diagnostics line for a finished streamed load (numbers only). */
    fun note(entries: Int, chars: Long, ms: Long): String = "Xtream: list streamed into the parser (no raw file), $entries entries, ${chars / 1_000_000} MB, ${ms} ms"

    /** Diagnostics line for a streamed load that stopped: the same load runs again through the file (class name only). */
    fun fallbackNote(why: String): String = "Xtream: streaming stopped ($why), loading through the file"

    /**
     * What [OutputStreamWriter] (UTF-8) followed by an [java.io.InputStreamReader] does to a lone surrogate: it becomes '?'.
     * The file path did this to the text, so the pipe does the same and the parser sees the same characters. [carry] =
     * a high surrogate held back from the end of the last chunk (a pair may be split between two writes).
     * Returns the cleaned characters of [chunk] up to [len] plus the surrogate to hold back (or 0.toChar()).
     */
    internal fun clean(chunk: CharArray, len: Int, carry: Char, last: Boolean): Pair<CharArray, Char> {
        val out = CharArray(len + 1)
        var n = 0
        var pending = carry
        for (i in 0 until len) {
            val ch = chunk[i]
            if (pending != NONE) {
                if (Character.isLowSurrogate(ch)) { out[n++] = pending; out[n++] = ch; pending = NONE; continue }
                out[n++] = '?'; pending = NONE
            }
            when {
                Character.isHighSurrogate(ch) -> pending = ch
                Character.isLowSurrogate(ch) -> out[n++] = '?'
                else -> out[n++] = ch
            }
        }
        if (last && pending != NONE) { out[n++] = '?'; pending = NONE }
        return out.copyOf(n) to pending
    }

    internal const val NONE = '\u0000'
}

/** The producer of a [LinePipe] stopped before the end; the consumer's read throws this (the cause is the producer's error). */
class PipeBroken(cause: Throwable) : IOException("streamed list stopped: " + cause.javaClass.simpleName, cause)

/**
 * A bounded hand-over of text from one producer thread to one consumer thread.
 *
 * - The producer writes through [writer] and ends with [finish] (only after everything is delivered and checked) or [fail].
 * - The consumer reads through [reader]. A producer failure is thrown by the consumer's next `read` ([PipeBroken]), also when
 *   chunks are still queued, so a partial list is never taken for a complete one. End of stream is returned only after [finish].
 * - The consumer calling `close` on the reader unblocks the producer (its next write throws).
 * - [onFirstRead] runs once, on the consumer thread, before the first read: the producer is started only when the parse really
 *   begins, so a load that is turned down before that costs no request.
 *
 * [check] is called by the consumer while it waits (cancel from the loading screen).
 */
class LinePipe(
    private val chunkChars: Int = 64 * 1024,
    capacity: Int = 8,
    private val onFirstRead: () -> Unit = {},
    private val check: () -> Unit = {},
    private val onCount: (Long) -> Unit = {}
) {
    private class Chunk(val chars: CharArray)

    private val queue = ArrayBlockingQueue<Chunk>(capacity)
    @Volatile private var failure: Throwable? = null
    @Volatile private var finished = false
    @Volatile private var consumerClosed = false
    @Volatile private var started = false

    /** Characters handed over so far (about the bytes of the mostly ASCII list). */
    @Volatile var chars = 0L
        private set

    /** The consumer side was started ([onFirstRead] ran). */
    val wasStarted: Boolean get() = started

    fun fail(e: Throwable) { if (failure == null) failure = e }

    /** All text is delivered and the producer's own checks passed: the consumer may see the end of the stream. */
    fun finish() { finished = true }

    val writer: Writer = object : Writer() {
        private var buf = CharArray(chunkChars)
        private var n = 0
        private var carry = XtreamPipe.NONE
        private var reported = 0L
        private var total = 0L

        override fun write(cbuf: CharArray, off: Int, len: Int) {
            var o = off
            var left = len
            while (left > 0) {
                val k = minOf(left, buf.size - n)
                System.arraycopy(cbuf, o, buf, n, k)
                n += k; o += k; left -= k
                if (n == buf.size) push(false)
            }
        }

        private fun push(last: Boolean) {
            if (n == 0 && !last) return
            val (clean, next) = XtreamPipe.clean(buf, n, carry, last)
            carry = next
            n = 0
            if (clean.isNotEmpty()) {
                offer(Chunk(clean))
                total += clean.size
                chars = total
                if (total - reported >= 262_144) { reported = total; onCount(total) }
            }
        }

        private fun offer(c: Chunk) {
            while (!queue.offer(c, 50, TimeUnit.MILLISECONDS)) {
                if (consumerClosed) throw IOException("the parser stopped reading")
                failure?.let { throw IOException("stopped") }
            }
            if (consumerClosed) throw IOException("the parser stopped reading")
        }

        override fun flush() {}

        /** Hands over what is left; the end of the stream is signalled by [finish], not by closing. */
        override fun close() { push(true); onCount(total) }
    }

    val reader: Reader = object : Reader() {
        private var cur: CharArray? = null
        private var pos = 0

        override fun read(cbuf: CharArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!started) { started = true; onFirstRead() }
            while (true) {
                failure?.let { throw PipeBroken(it) }
                val c = cur
                if (c != null && pos < c.size) {
                    val k = minOf(len, c.size - pos)
                    System.arraycopy(c, pos, cbuf, off, k)
                    pos += k
                    return k
                }
                cur = null
                val next = queue.poll(50, TimeUnit.MILLISECONDS)
                if (next != null) { cur = next.chars; pos = 0; continue }
                // nothing queued: end of the stream only when the producer said so and nothing arrived since
                if (finished && queue.isEmpty()) {
                    failure?.let { throw PipeBroken(it) }
                    return -1
                }
                check()
            }
        }

        override fun close() { consumerClosed = true; queue.clear() }
    }

    /** The consumer gives up (parse failed): the producer's next write throws. */
    fun abandon() { consumerClosed = true }

    /** The consumer closed its reader or gave up ([abandon]); the producer may stop. */
    val abandoned: Boolean get() = consumerClosed
}
