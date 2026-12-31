package com.ipvio.stream

import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * T-684: does a live stream answer again? Reads only the start of it. An HLS playlist is followed to its newest part, so a
 * playlist whose parts are gone does not count; an error page sent with "200 OK" does not count either. No Android.
 * [cancel] ends the running request at once (something starts playing).
 */
class DeadRetryProbe(private val client: OkHttpClient) {
    @Volatile private var call: Call? = null
    @Volatile private var cancelled = false

    fun cancel() { cancelled = true; call?.cancel() }

    /** One try of [url] with [headers]. Throws [DeadRetryLogic.Interrupted] after [cancel]. */
    fun probe(url: String, headers: Map<String, String>): DeadRetryLogic.Answer {
        val answer = follow(url, headers, 0)
        if (cancelled) throw DeadRetryLogic.Interrupted()
        return answer
    }

    private fun follow(url: String, headers: Map<String, String>, depth: Int): DeadRetryLogic.Answer {
        if (cancelled) throw DeadRetryLogic.Interrupted()
        val request = runCatching {
            Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()
        }.getOrNull() ?: return DeadRetryLogic.Answer(false)
        var next: String? = null
        val answer = try {
            val c = client.newCall(request).also { call = it }
            if (cancelled) c.cancel()
            c.execute().use { r ->
                if (!r.isSuccessful) return@use DeadRetryLogic.Answer(false, r.code)
                val source = r.body?.source() ?: return@use DeadRetryLogic.Answer(false, r.code)
                source.request(HEAD_BYTES)
                val head = source.peek().readByteArray(minOf(source.buffer.size, HEAD_BYTES)).decodeToString()
                val text = head.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                when {
                    text.startsWith("#EXTM3U") -> {
                        source.request(PLAYLIST_BYTES)
                        val list = source.buffer.snapshot().utf8()
                        next = part(list)?.let { r.request.url.resolve(it)?.toString() }
                        DeadRetryLogic.Answer(false, r.code)
                    }
                    else -> DeadRetryLogic.Answer(media(text, r.header("Content-Type")), r.code)
                }
            }
        } catch (e: IOException) {
            DeadRetryLogic.Answer(false, 0)
        } finally {
            call = null
        }
        val follow = next?.takeIf { depth < MAX_DEPTH && it.toHttpUrlOrNull() != null } ?: return answer
        return follow(follow, headers, depth + 1)
    }

    companion object {
        private const val HEAD_BYTES = 2048L
        private const val PLAYLIST_BYTES = 256L * 1024
        /** Master playlist, media playlist, part. */
        private const val MAX_DEPTH = 2

        /** The address to ask next: the first variant of a master playlist, else the newest part. null = the list is empty. */
        fun part(playlist: String): String? {
            val lines = playlist.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            val uris = lines.filter { !it.startsWith("#") }
            return if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) uris.firstOrNull() else uris.lastOrNull()
        }

        /** The first bytes [text] of a "200 OK" answer look like a stream and not like an error page. */
        fun media(text: String, contentType: String?): Boolean = when {
            text.isEmpty() -> false
            "<MPD" in text -> true   // DASH manifest
            contentType?.startsWith("text/html", ignoreCase = true) == true -> false
            text.startsWith("<") || text.startsWith("{") -> false
            else -> true
        }
    }
}
