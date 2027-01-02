package com.ipvio.desktop

import com.ipvio.stream.BgSubLogic
import com.ipvio.stream.Item
import com.ipvio.stream.Net
import com.ipvio.stream.SubSearchLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Bulgarian subtitles on the desktop: searches subsbg.com, subsunacs.net and subs.sab.bz with the same shared logic as the Android app
 * ([BgSubLogic], [SubSearchLogic]), downloads the best match and saves it as UTF-8 text for libVLC.
 * Differences from the Android twin (SubSearch.kt): no API keys, no TMDB titles, no RAR/7z archives (needs a library
 * for the desktop; subsunacs.net files are fetched one by one, so most hits do not need an archive).
 */
object BgSubtitles {
    private const val BROWSER_UA = "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"
    private const val MAX_ARCHIVE = 8_000_000L
    private const val PACK = "pack"
    private val client = Net.base.newBuilder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    class Found(val file: File, val label: String)
    class Outcome(val found: Found?, val message: String)
    private class Fail(message: String) : Exception(message)

    fun defaultDir(): File {
        val base = System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: System.getProperty("user.home")
        return File(File(base, "IPVIO Stream Desktop"), "subs")
    }

    /** The search question for a list entry: cleaned title, year from the title or from the list, release words kept. */
    fun query(item: Item, season: Int = 0, episode: Int = 0): SubSearchLogic.Query {
        val q = SubSearchLogic.query(item.title, item.tmdb, season, episode, "bg", "en")
        return if (q.year == null && item.year != null) q.copy(year = item.year) else q
    }

    /** Local file name of a saved subtitle: stable per entry address, the extension only from the known text formats. */
    fun localName(url: String, sourceName: String): String {
        val ext = sourceName.substringAfterLast('.', "srt").lowercase().takeIf { it in setOf("srt", "vtt", "ass", "ssa") } ?: "srt"
        return "s" + Integer.toHexString(url.hashCode()) + "_bg." + ext
    }

    /** [season]/[episode] > 0 for an episode of a series ([item] is then the series); [key] names the saved file (the played address). */
    suspend fun find(item: Item, dir: File, season: Int = 0, episode: Int = 0, key: String = item.url, source: String = "auto"): Outcome = withContext(Dispatchers.IO) {
        try {
            val q = query(item, season, episode)
            // subsbg.com first: one catalog, plain SRT files, no archives. A problem there never stops the other sites.
            val subsBgTried = source == "auto" || source == "subsbg"
            (if (subsBgTried) subsBg(q, season, episode) else null)?.let { (name, data) ->
                dir.mkdirs()
                val f = File(dir, localName(key, name))
                f.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + BgSubLogic.decode(data, true).removePrefix("\uFEFF").toByteArray(Charsets.UTF_8))
                return@withContext Outcome(Found(f, "SubsBG"), "Bulgarian subtitles: SubsBG")
            }
            var tried = q.title
            var notes = emptyList<String>()
            var hits = emptyList<SubSearchLogic.Hit>()
            for (title in BgSubLogic.titles(q.title).take(3)) {
                tried = title
                val results = coroutineScope {
                    listOf(BgSubLogic.UNACS to { unacsRows(title, q) }, BgSubLogic.SAB to { sabRows(title, q) })
                        .filter { source == "auto" || (source == "unacs" && it.first == BgSubLogic.UNACS) || (source == "sab" && it.first == BgSubLogic.SAB) }.map { (name, f) ->
                        async {
                            // Throwable: a problem with one site must not take the other one down
                            name to try { f().let { it.first.map(::hit) to it.second } } catch (e: Throwable) { emptyList<SubSearchLogic.Hit>() to errName(e) }
                        }
                    }.awaitAll()
                }
                notes = listOfNotNull(if (subsBgTried) "SubsBG: 0" else null) +
                    results.map { (name, r) -> siteName(name) + ": " + r.first.size + (r.second?.let { " ($it)" } ?: "") }
                hits = results.flatMap { it.second.first }
                if (hits.isNotEmpty()) break
            }
            if (hits.isEmpty() && source == "subsbg") return@withContext Outcome(null, "SubsBG has no Bulgarian subtitles for „${q.title}“")
            if (hits.isEmpty()) return@withContext Outcome(null, "no Bulgarian subtitles found for „$tried“ (${notes.joinToString(" · ")})")

            var why = ""
            for (h in SubSearchLogic.rank(hits, q, false).take(4)) {
                try {
                    val (name, data) = bgFile(h, season, episode)
                    dir.mkdirs()
                    val f = File(dir, localName(key, name))
                    f.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + BgSubLogic.decode(data, true).removePrefix("\uFEFF").toByteArray(Charsets.UTF_8))
                    return@withContext Outcome(Found(f, SubSearchLogic.label(h)), "Bulgarian subtitles: " + SubSearchLogic.label(h))
                } catch (e: Fail) {
                    why = e.message ?: "download failed"
                }
            }
            Outcome(null, "Bulgarian subtitles found but not usable ($why)")
        } catch (e: Throwable) {
            Outcome(null, "Bulgarian subtitles: " + errName(e))
        }
    }

    /** One Bulgarian subtitle of SubsUnacs or Sab.bz that the user can pick by hand. */
    class Candidate(val hit: SubSearchLogic.Hit, val label: String)

    /** All matches of a title typed by the user (no ranking away, no guessing): the list of the subtitle downloader. */
    suspend fun search(title: String, year: Int?): Pair<List<Candidate>, String> = withContext(Dispatchers.IO) {
        val q = SubSearchLogic.query(title, 0, 0, 0, "bg", "en").let { if (year != null && it.year == null) it.copy(year = year) else it }
        val out = ArrayList<Candidate>()
        var err = ""
        for (t in BgSubLogic.titles(q.title).take(3)) {
            val results = coroutineScope {
                listOf(BgSubLogic.UNACS to { unacsRows(t, q) }, BgSubLogic.SAB to { sabRows(t, q) }).map { (name, f) ->
                    async { name to try { f().let { it.first.map(::hit) to it.second } } catch (e: Throwable) { emptyList<SubSearchLogic.Hit>() to errName(e) } }
                }.awaitAll()
            }
            results.forEach { (name, r) -> r.first.forEach { out.add(Candidate(it, siteName(name) + " · " + SubSearchLogic.label(it))) }; r.second?.let { err = siteName(name) + ": " + it } }
            if (out.isNotEmpty()) break
        }
        out.toList() to (if (out.isEmpty()) "Nothing found" + (if (err.isNotEmpty()) " ($err)" else "") else "${out.size} found")
    }

    /** Downloads the chosen [c] and saves it for the entry [key]. */
    suspend fun download(c: Candidate, dir: File, key: String): Outcome = withContext(Dispatchers.IO) {
        try {
            val (name, data) = bgFile(c.hit, 0, 0)
            dir.mkdirs()
            val f = File(dir, localName(key, name))
            f.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + BgSubLogic.decode(data, true).removePrefix("\uFEFF").toByteArray(Charsets.UTF_8))
            Outcome(Found(f, c.label), "Bulgarian subtitles: " + c.label)
        } catch (e: Fail) { Outcome(null, e.message ?: "download failed") } catch (e: Throwable) { Outcome(null, errName(e)) }
    }

    @Volatile private var catalog: Pair<Long, String>? = null

    /** The catalog of subsbg.com, kept for an hour (about 230 KB). Null when the site cannot be reached. */
    private fun subsBgCatalog(): String? {
        catalog?.let { if (System.currentTimeMillis() - it.first < 3_600_000) return it.second }
        val body = runCatching {
            client.newCall(Request.Builder().url(SubsBgLogic.CATALOG).header("User-Agent", BROWSER_UA).build()).execute().use { r ->
                if (r.isSuccessful) r.body?.string() else null
            }
        }.getOrNull() ?: return null
        catalog = System.currentTimeMillis() to body
        return body
    }

    /** File name and bytes of the subsbg.com subtitle for the question, or null (not listed, site down, bad answer). */
    private fun subsBg(q: SubSearchLogic.Query, season: Int, episode: Int): Pair<String, ByteArray>? = runCatching {
        val cat = subsBgCatalog() ?: return@runCatching null
        val url = SubsBgLogic.find(cat, BgSubLogic.titles(q.title), q.year, season, episode) ?: return@runCatching null
        client.newCall(Request.Builder().url(url).header("User-Agent", BROWSER_UA).header("Referer", SubsBgLogic.BASE).build()).execute().use { r ->
            val data = if (r.isSuccessful) r.body?.bytes() else null
            if (data == null || data.size < 50 || data.size > 3_000_000) null else "subsbg.srt" to data
        }
    }.getOrNull()

    private fun siteName(site: String) = if (site == BgSubLogic.SAB) "SabBz" else "SubsUnacs"

    private fun errName(e: Throwable) = when (e) {
        is java.net.UnknownHostException -> "DNS"
        is java.net.SocketTimeoutException -> "Timeout"
        else -> e.javaClass.simpleName
    }

    private fun hit(r: BgSubLogic.Row) = SubSearchLogic.Hit(
        r.site, r.path, "bg", BgSubLogic.release(r), false, if (r.pack) 0 else r.downloads, if (r.pack) PACK else "archive", pack = r.pack, fps = r.fps
    )

    private fun page(r: Request): Pair<String?, String?> = client.newCall(r).execute().use { resp ->
        if (!resp.isSuccessful) null to "${resp.code}"
        else String(resp.body?.bytes() ?: ByteArray(0), charset(BgSubLogic.PAGE_CHARSET)) to null
    }

    /** The sites filter by the exact year; a playlist year that is one off would find nothing, so the year is optional. */
    private fun unacsRows(title: String, q: SubSearchLogic.Query): Pair<List<BgSubLogic.Row>, String?> {
        fun run(year: Int?): Pair<List<BgSubLogic.Row>, String?> {
            val form = BgSubLogic.unacsForm(title, year, q.season, q.episode) ?: return emptyList<BgSubLogic.Row>() to null
            val (html, err) = page(
                Request.Builder().url(BgSubLogic.UNACS_SEARCH).header("User-Agent", BROWSER_UA)
                    .header("Referer", BgSubLogic.UNACS_BASE + "/index.php")
                    .post(form.toRequestBody("application/x-www-form-urlencoded".toMediaType())).build()
            )
            return (html?.let { BgSubLogic.pick(BgSubLogic.unacsRows(it), title, q.year, q.season, q.episode) } ?: emptyList()) to err
        }
        val first = run(q.year)
        return if (first.first.isEmpty() && first.second == null && q.year != null && !q.isEpisode) run(null) else first
    }

    private fun sabRows(title: String, q: SubSearchLogic.Query): Pair<List<BgSubLogic.Row>, String?> {
        fun run(year: Int?): Pair<List<BgSubLogic.Row>, String?> {
            val url = BgSubLogic.sabUrl(title, year, q.isEpisode) ?: return emptyList<BgSubLogic.Row>() to null
            val (html, err) = page(Request.Builder().url(url).header("User-Agent", BROWSER_UA).header("Referer", BgSubLogic.SAB_BASE + "/").build())
            return (html?.let { BgSubLogic.pick(BgSubLogic.sabRows(it), title, q.year, q.season, q.episode) } ?: emptyList()) to err
        }
        val first = run(q.year)
        return if (first.first.isEmpty() && first.second == null && q.year != null && !q.isEpisode) run(null) else first
    }

    /** Bytes of [url]; both sites want a Referer from the site, subsunacs.net details pages want none. */
    private fun fetchBytes(url: String, referer: String?, site: String, max: Long): ByteArray {
        val rb = Request.Builder().url(url).header("User-Agent", BROWSER_UA)
        if (referer != null) rb.header("Referer", referer)
        return client.newCall(rb.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw Fail("$site: HTTP ${resp.code}")
            val b = resp.body ?: throw Fail("$site: empty answer")
            if (b.contentLength() > max) throw Fail("$site: file too big")
            val s = b.source()
            s.request(max + 1)
            if (s.buffer.size > max) throw Fail("$site: file too big")
            s.buffer.readByteArray()
        }
    }

    /** subsunacs.net: the details page lists the files and each can be downloaded alone, so no archive is needed. */
    private fun unacsEntryFile(h: SubSearchLogic.Hit, season: Int, episode: Int): Pair<String, ByteArray>? {
        val path = BgSubLogic.unacsPath(h.ref) ?: throw Fail("SubsUnacs: bad link")
        val html = String(fetchBytes(BgSubLogic.UNACS_BASE + path, null, "SubsUnacs", 2_000_000), charset(BgSubLogic.PAGE_CHARSET))
        val left = BgSubLogic.unacsEntries(html).toMutableList()
        if (left.isEmpty()) return null
        val total = left.size
        var tries = 0
        while (left.isNotEmpty() && tries++ < 3) {
            val name = BgSubLogic.pickEntry(left.map { it.second }, season, episode, h.format == PACK) ?: break
            val e = left.removeAt(left.indexOfFirst { it.second == name })
            val bytes = fetchBytes(BgSubLogic.UNACS_BASE + e.first, null, "SubsUnacs", 4_000_000)
            BgSubLogic.normalize(name, bytes, h.fps)?.let { return "sub." + it.first to it.second }
        }
        throw Fail("SubsUnacs: no usable subtitle file ($total files listed)")
    }

    private fun bgFile(h: SubSearchLogic.Hit, season: Int, episode: Int): Pair<String, ByteArray> {
        val site = if (h.provider == BgSubLogic.SAB) "subs.sab.bz" else "SubsUnacs"
        if (h.provider != BgSubLogic.SAB) unacsEntryFile(h, season, episode)?.let { return it }
        val bytes = if (h.provider == BgSubLogic.SAB) {
            fetchBytes(BgSubLogic.sabDownload(h.ref) ?: throw Fail("$site: bad link"), BgSubLogic.SAB_BASE + "/", site, MAX_ARCHIVE)
        } else {
            fetchBytes(BgSubLogic.UNACS_BASE + (BgSubLogic.unacsPath(h.ref) ?: throw Fail("$site: bad link")), BgSubLogic.UNACS_SEARCH, site, MAX_ARCHIVE)
        }
        val kind = BgSubLogic.kind(bytes)
        if (kind == BgSubLogic.Kind.PLAIN) {
            return BgSubLogic.normalize("sub.srt", bytes, h.fps)?.let { "sub." + it.first to it.second }
                ?: throw Fail("$site: the site sent no subtitle file")
        }
        if (kind != BgSubLogic.Kind.ZIP) throw Fail("$site: ${kind.name} archives are not supported on the desktop yet")
        val files = BgSubLogic.zipSubtitles(bytes).toMutableList()
        if (files.isEmpty()) throw Fail("$site: the ZIP archive could not be read")
        val total = files.size
        while (files.isNotEmpty()) {
            val name = BgSubLogic.pickEntry(files.map { it.first }, season, episode, h.format == PACK) ?: break
            val i = files.indexOfFirst { it.first == name }
            BgSubLogic.normalize(name, files[i].second, h.fps)?.let { return "sub." + it.first to it.second }
            files.removeAt(i)
        }
        throw Fail("$site: no usable subtitle file in the archive ($total files)")
    }
}
