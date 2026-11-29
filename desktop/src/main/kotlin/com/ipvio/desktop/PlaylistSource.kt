package com.ipvio.desktop

import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import com.ipvio.stream.M3uParser
import com.ipvio.stream.PlaylistLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Reads an M3U list from an address or a file and parses it with the parser shared with the Android app. */
object PlaylistSource {
    private val http: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    fun isUrl(s: String): Boolean = s.trim().startsWith("http://", true) || s.trim().startsWith("https://", true)

    fun parse(text: String): List<Item> = M3uParser.parse(text)

    /** Items of one kind whose title contains [query] (empty = all), at most [limit] of them. */
    fun filter(items: List<Item>, kind: Kind, query: String, limit: Int = 2000): List<Item> =
        items.asSequence().filter { it.kind == kind && (kind == Kind.SERIES || it.url.isNotBlank()) && (query.isBlank() || it.title.contains(query.trim(), ignoreCase = true)) }
            .take(limit).toList()

    suspend fun load(source: String): List<Item> = withContext(Dispatchers.IO) {
        val s = source.trim()
        val text = if (isUrl(s)) fetch(PlaylistLogic.normalizeUrl(s) ?: s) else File(s.trim('"')).readText()
        parse(text)
    }

    private fun fetch(url: String): String {
        val req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(90))
            .header("User-Agent", "IPVIO-Desktop").GET().build()
        val r = http.send(req, HttpResponse.BodyHandlers.ofString())
        if (r.statusCode() !in 200..299) throw IOException(PlaylistLogic.httpError(r.statusCode()))
        return r.body()
    }
}
