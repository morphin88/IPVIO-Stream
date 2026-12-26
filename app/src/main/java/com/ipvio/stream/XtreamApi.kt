package com.ipvio.stream

import android.util.JsonReader
import android.util.JsonToken
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.Writer

/**
 * Loads an Xtream login via player_api.php and writes a list in get.php format from it (see [XtreamLogic]).
 * Large responses (tens of thousands of movies) are read entry by entry and written immediately, never completely in memory.
 */
class XtreamApi(private val client: OkHttpClient, private val uaOf: (String) -> String) {
    /** The same identifier for every request (a load of one playlist). T-580: otherwise [uaOf] gives the one for an address. */
    constructor(client: OkHttpClient, ua: String) : this(client, { ua })

    private companion object {
        /** T-109d: up to this many chosen categories of one kind are asked for one by one; more: the whole list is read and filtered. */
        const val PER_CATEGORY_MAX = 60
    }

    /**
     * T-273: `max_connections` of the login from the `user_info` that [verify] reads; 0 = unknown. A number only, never logged
     * together with login data.
     */
    @Volatile var maxConnections = 0
        private set

    /** Requests that failed or were refused and were asked again (category retry, part asked again alone); for Diagnostics. */
    private val refused = java.util.concurrent.atomic.AtomicInteger()
    /** Parallel requests of the running [write] (1 to 3, see [XtreamWorkersLogic.workers]). */
    @Volatile private var workers = XtreamWorkersLogic.MAX_WORKERS
    /** Holds one permit per allowed connection while [write] runs; null outside [write] (no limit). */
    @Volatile private var gate: java.util.concurrent.Semaphore? = null
    /** Threads for the extra categories of a round (workers - 1); null when only one request may run. */
    @Volatile private var helpers: java.util.concurrent.ExecutorService? = null

    /** Progress: text for the loading screen. */
    var onPhase: (String) -> Unit = {}
    /** Called regularly and throws on abort. */
    var check: () -> Unit = {}
    /**
     * Growth (or, negative, removal) of the characters in the temporary files of movies and series. The loading screen adds them
     * to the bytes of the list; without them the display stood still at the size of the channel list until everything was there.
     * Called from the download threads.
     */
    var onTempBytes: (Long) -> Unit = {}

    private fun req(url: String) = Request.Builder().url(url)
        .header("User-Agent", uaOf(url))
        .header("Accept", "*/*")
        .header("Accept-Language", "en-US,en;q=0.9,de;q=0.8")
        .header("Connection", "keep-alive")
        .build()

    /** R-15: a text request (login check, category list) also takes a permit of the load's gate, like [stream]. */
    private fun text(url: String): String = XtreamWorkersLogic.withPermit(gate) { textNow(url) }

    private fun textNow(url: String): String {
        client.newCall(req(url)).execute().use { r ->
            if (!r.isSuccessful) throw PlaylistError(PlaylistLogic.httpError(r.code), status = r.code)
            return r.body?.string() ?: ""
        }
    }

    /** Checks the login. Throws an understandable message if the login is rejected. */
    fun verify(a: XtreamLogic.Acct) {
        val body = text(XtreamLogic.api(a))
        val o = runCatching { JSONObject(body) }.getOrNull() ?: throw PlaylistError("Die Schnittstelle des Anbieters antwortet nicht wie erwartet.")
        val ui = o.optJSONObject("user_info")
        val ok = XtreamLogic.authOk(ui?.opt("auth")?.toString(), ui?.optString("status"))
        if (ok == false) throw PlaylistError("Zugang abgelehnt. Benutzername, Passwort oder Abo prüfen.")
        maxConnections = XtreamWorkersLogic.parseMaxConnections(ui?.opt("max_connections"))
    }

    /** #286: the subscription end of the login (one small request); null = the provider gave no user_info or did not answer. */
    fun expiry(a: XtreamLogic.Acct): XtreamExpiryLogic.Expiry? = try { XtreamExpiryLogic.parse(text(XtreamLogic.api(a))) } catch (e: Exception) { null }

    /** Names of the live categories (small request), to check a list from get.php for completeness. Empty on error. */
    fun liveCategoryNames(a: XtreamLogic.Acct): Collection<String> = categories(a, "get_live_categories").values

    /** Names of the movie categories (small request), to check a list from get.php for completeness. Empty on error. */
    fun vodCategoryNames(a: XtreamLogic.Acct): Collection<String> = categories(a, "get_vod_categories").values

    /** Names of the series categories (small request). Empty on error. */
    fun seriesCategoryNames(a: XtreamLogic.Acct): Collection<String> = categories(a, "get_series_categories").values

    /**
     * T-109e: every category of the login (live, movies, series) for the content choice, before anything is downloaded: three
     * small requests. The name is written as the list will carry it as group-title. The entry counts are not known (0). Empty on error.
     */
    fun categoryChoices(a: XtreamLogic.Acct): List<ContentChoiceLogic.Category> {
        val out = LinkedHashMap<String, ContentChoiceLogic.Category>()
        fun add(names: Collection<String>, kind: Kind) {
            for (raw in names) {
                val n = XtreamLogic.attr(raw)
                if (n.isEmpty() || out.containsKey(n)) continue
                out[n] = ContentChoiceLogic.Category(n, kind, 0, LangTagLogic.of(n, "", kind == Kind.LIVE))
            }
        }
        add(categories(a, "get_live_categories").values, Kind.LIVE)
        add(categories(a, "get_vod_categories").values, Kind.MOVIE)
        add(categories(a, "get_series_categories").values, Kind.SERIES)
        return out.values.toList()
    }

    /** Does the provider list movie or series categories (two small requests)? false on error. */
    fun hasVodCategories(a: XtreamLogic.Acct): Boolean =
        categories(a, "get_vod_categories").isNotEmpty() || categories(a, "get_series_categories").isNotEmpty()

    private fun categories(a: XtreamLogic.Acct, action: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val arr = runCatching { JSONArray(text(XtreamLogic.api(a, action))) }.getOrNull() ?: return out
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.opt("category_id")?.toString()?.trim().orEmpty()
            val n = o.optString("category_name").trim()
            if (id.isNotEmpty() && n.isNotEmpty()) out[id] = n
        }
        return out
    }

    /**
     * Reads a flat JSON object (texts and numbers; for lists only the first value, e.g. "category_ids").
     * T-308: only the keys [XtreamFieldsLogic.wanted] are kept; every other value is skipped without making a text of it.
     * T-387: with [details] (only when one series is opened) also the episode's title and its "info" object ([XtreamEpisodeInfoLogic]).
     */
    private fun flat(r: JsonReader, details: Boolean = false): Map<String, String> {
        val f = HashMap<String, String>(XtreamFieldsLogic.TABLE)
        r.beginObject()
        while (r.hasNext()) {
            val n = r.nextName()
            if (details && n == "info" && r.peek() == JsonToken.BEGIN_OBJECT) { infoFields(r, f); continue }
            if (!XtreamFieldsLogic.wanted(n) && !(details && XtreamEpisodeInfoLogic.wanted(n))) { r.skipValue(); continue }
            when (r.peek()) {
                JsonToken.STRING, JsonToken.NUMBER -> f[n] = r.nextString()
                JsonToken.BOOLEAN -> f[n] = r.nextBoolean().toString()
                JsonToken.BEGIN_ARRAY -> {
                    r.beginArray()
                    var first: String? = null
                    while (r.hasNext()) {
                        if (first == null && (r.peek() == JsonToken.STRING || r.peek() == JsonToken.NUMBER)) first = r.nextString() else r.skipValue()
                    }
                    r.endArray()
                    if (first != null && !f.containsKey(n)) f[n] = first
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        // Some providers name the category only in category_ids
        if (f["category_id"].isNullOrBlank()) f["category_ids"]?.let { f["category_id"] = it }
        return f
    }

    /**
     * Goes through a (large) list entry by entry. Return value false = the provider did not answer with a list
     * (error object, empty body, …) – the caller decides whether that is an error (see [write]).
     */
    private fun stream(url: String, each: (Map<String, String>) -> Unit): Boolean {
        // T-273: never more requests at the same time than the account allows
        return XtreamWorkersLogic.withPermit(gate) { streamNow(url, each) }
    }

    private fun streamNow(url: String, each: (Map<String, String>) -> Unit): Boolean {
        client.newCall(req(url)).execute().use { r ->
            if (!r.isSuccessful) throw PlaylistError(PlaylistLogic.httpError(r.code), status = r.code)
            val body = r.body ?: return false
            JsonReader(body.charStream()).use { jr ->
                jr.isLenient = true
                if (jr.peek() != JsonToken.BEGIN_ARRAY) return false
                jr.beginArray()
                var k = 0
                while (jr.hasNext()) {
                    if (jr.peek() == JsonToken.BEGIN_OBJECT) each(flat(jr)) else jr.skipValue()
                    if (++k % 1000 == 0) check()
                }
                jr.endArray()
                return true
            }
        }
    }

    /** Short reason of the last failed get_series_info (a code, no address), for the diagnostics line. */
    @Volatile private var lastWhy = ""

    /**
     * Goes through the episodes of a series and reports each to [sink] (episode as flat fields, season from the key).
     * "episodes" is, depending on the provider, an object (season → list) or a list. false = error (after a second attempt).
     */
    private fun walkEpisodes(
        a: XtreamLogic.Acct, seriesId: String, sink: (Map<String, String>, Int?) -> Unit, reset: () -> Unit, details: Boolean = false,
    ): Boolean {
        for (attempt in 0 until 2) {
            lastWhy = ""
            try {
                var ok = true
                client.newCall(req(XtreamLogic.api(a, "get_series_info", "&series_id=$seriesId"))).execute().use { r ->
                    if (!r.isSuccessful) { ok = false; lastWhy = "HTTP ${r.code}"; return@use }
                    val body = r.body ?: run { ok = false; lastWhy = "empty answer"; return@use }
                    JsonReader(body.charStream()).use { jr ->
                        jr.isLenient = true
                        if (jr.peek() != JsonToken.BEGIN_OBJECT) { ok = false; lastWhy = "not an object"; return@use }
                        jr.beginObject()
                        while (jr.hasNext()) {
                            if (jr.nextName() != "episodes") { jr.skipValue(); continue }
                            when (jr.peek()) {
                                JsonToken.BEGIN_OBJECT -> {
                                    jr.beginObject()
                                    while (jr.hasNext()) {
                                        val season = jr.nextName().trim().toIntOrNull()
                                        epList(jr, season, sink, details)
                                    }
                                    jr.endObject()
                                }
                                JsonToken.BEGIN_ARRAY -> epList(jr, null, sink, details)
                                else -> jr.skipValue()
                            }
                        }
                        jr.endObject()
                    }
                }
                return ok
            } catch (e: IOException) {
                reset(); lastWhy = "connection error"
                if (attempt == 1) return false
            } catch (e: Exception) {
                lastWhy = "unreadable answer"
                return false
            }
        }
        return false
    }

    /** The wanted texts and numbers of an episode's "info" object into [f] (key with [XtreamEpisodeInfoLogic.PRE]). */
    private fun infoFields(r: JsonReader, f: HashMap<String, String>) {
        r.beginObject()
        while (r.hasNext()) {
            val n = r.nextName()
            val t = r.peek()
            if (XtreamEpisodeInfoLogic.wantedInfo(n) && (t == JsonToken.STRING || t == JsonToken.NUMBER)) f[XtreamEpisodeInfoLogic.PRE + n] = r.nextString()
            else r.skipValue()
        }
        r.endObject()
    }

    private fun epList(jr: JsonReader, season: Int?, sink: (Map<String, String>, Int?) -> Unit, details: Boolean) {
        if (jr.peek() != JsonToken.BEGIN_ARRAY) { jr.skipValue(); return }
        jr.beginArray()
        while (jr.hasNext()) {
            when (jr.peek()) {
                JsonToken.BEGIN_OBJECT -> sink(flat(jr, details), season)
                // Some providers nest one level deeper
                JsonToken.BEGIN_ARRAY -> epList(jr, season, sink, details)
                else -> jr.skipValue()
            }
        }
        jr.endArray()
    }

    /** Episodes of a series as finished lines; empty on error. */
    private fun episodes(a: XtreamLogic.Acct, s: XtreamLogic.Series): String {
        val sb = StringBuilder()
        val ok = walkEpisodes(a, s.id, { f, season -> XtreamLogic.episodeEntry(a, s, f, season)?.let { sb.append(it).append('\n') } }, { sb.setLength(0) })
        return if (ok) sb.toString() else ""
    }

    /**
     * Load episodes of a series on opening (see [LazySeries]). null = provider does not answer; empty list = series without episodes.
     * Several entries with the same season/episode (duplicates at the provider) are merged, the first address counts.
     */
    fun episodeList(a: XtreamLogic.Acct, seriesId: String): List<Episode>? {
        val seen = HashSet<Long>()
        var out = ArrayList<Episode>()
        val ok = walkEpisodes(a, seriesId, { f, season ->
            XtreamLogic.episodeParts(a, f, season)?.let { (se, n, url) ->
                if (seen.add((se.toLong() shl 32) or n.toLong())) out.add(Episode(se, n, EpTitles.of(n), url, emptyList(), null, XtreamEpisodeInfoLogic.of(f)))
            }
        }, { seen.clear(); out = ArrayList() }, details = true)
        if (!ok) { Diag.note(XtreamLogic.episodeFailNote(lastWhy.ifEmpty { "no answer" })); return null }
        out.sortWith(compareBy({ it.season }, { it.num }))
        Diag.note(XtreamLogic.episodeNote(out.map { it.url }, out.map { it.season }.distinct().size))
        return XtreamEpisodeInfoLogic.dropSharedTitle(out)
    }

    /** Ids of the categories whose name is in [cut] (names passed through [LoadLogic.normGroup]); empty without [cut]. */
    private fun dropIds(cats: Map<String, String>, cut: Set<String>?): Set<String> =
        if (cut == null) emptySet() else cats.filterValues { LoadLogic.normGroup(XtreamLogic.attr(it)) in cut }.keys

    /**
     * T-109d: one kind of entries (an action such as get_vod_streams) without the dropped categories. With few chosen
     * categories each is asked for on its own (`&category_id=`), so only those arrive; otherwise the whole list is read and the
     * dropped categories are skipped on the way. A provider that ignores `category_id` still gives the right result (the same
     * skipping applies). false = the provider did not answer with a list.
     */
    private fun streamKind(a: XtreamLogic.Acct, action: String, cats: Map<String, String>, cut: Set<String>?, each: (Map<String, String>) -> Unit): Boolean {
        val drop = dropIds(cats, cut)
        if (drop.isEmpty()) return stream(XtreamLogic.api(a, action), each)
        val keep = cats.keys - drop
        if (keep.isEmpty()) return true   // nothing of this kind was chosen: no request
        val filtered: (Map<String, String>) -> Unit = { f ->
            val id = f["category_id"]?.trim()
            if (id == null || id !in drop) each(f)
        }
        if (keep.size > PER_CATEGORY_MAX) return stream(XtreamLogic.api(a, action), filtered)
        // T-273: in rounds of up to [workers] categories. The first of a round is read on this thread straight into [each];
        // the others are read into buffers on helper threads and handed over afterwards in the same order as before.
        val ids = keep.toList()
        val pool = helpers
        var any = false
        var i = 0
        while (i < ids.size) {
            check()
            val k = if (pool == null) 1 else XtreamWorkersLogic.round(workers, ids.size - i)
            val round = ids.subList(i, i + k)
            i += k
            val rest = round.drop(1).map { id ->
                pool!!.submit<ArrayList<Map<String, String>>?> {
                    val buf = ArrayList<Map<String, String>>()
                    if (ask(XtreamLogic.api(a, action, "&category_id=$id")) { buf.add(it) }) buf else null
                }
            }
            try {
                if (ask(XtreamLogic.api(a, action, "&category_id=${round[0]}"), filtered)) any = true
                for (f in rest) {
                    val buf = try { f.get() } catch (e: java.util.concurrent.ExecutionException) { throw e.cause ?: e }
                    if (buf != null) { any = true; for (m in buf) filtered(m) }
                }
            } finally {
                for (f in rest) f.cancel(true)
            }
        }
        return any
    }

    /**
     * T-273: one category request. A failed request (network error, error code, answer without a list) is asked again at most
     * [XtreamWorkersLogic.MAX_RETRIES] times, after a short pause, and only while no entry of it has been delivered yet. R-17: not
     * after an answer that will not change (401, 403, 404, 410, 451: login, subscription or address are wrong).
     * Returns false when the last answer was no list; throws when the last attempt failed.
     */
    private fun ask(url: String, each: (Map<String, String>) -> Unit): Boolean {
        var failures = 0
        while (true) {
            var delivered = 0
            try {
                if (stream(url) { delivered++; each(it) }) return true
                failures++
                refused.incrementAndGet()
                if (!XtreamWorkersLogic.retry(failures, delivered)) return false
            } catch (e: IOException) {
                failures++
                refused.incrementAndGet()
                if (!XtreamWorkersLogic.retry(failures, delivered)) throw e
            } catch (e: PlaylistError) {
                failures++
                refused.incrementAndGet()
                if (!XtreamWorkersLogic.retry(failures, delivered, e.status)) throw e
            }
            Thread.sleep(XtreamWorkersLogic.backoffMs(failures))
            check()
        }
    }

    /** Answer without a list where the provider does have categories: the list is incomplete (keep the previous one). */
    /** [msg] stays a complete German text: it is the translation key (dictionaries). */
    private fun incomplete(msg: String) = PlaylistError(msg, incomplete = true)

    /** Movies as finished lines into [w]; returns their number. Throws an incomplete error if the film list is missing. */
    private fun writeMovies(a: XtreamLogic.Acct, w: Writer, cut: Set<String>? = null): Int {
        var n = 0
        val vodCats = categories(a, "get_vod_categories")
        val listed = streamKind(a, "get_vod_streams", vodCats, cut) { f ->
            XtreamLogic.movieEntry(a, f, vodCats)?.let { w.write(it); w.write("\n"); n++ }
        }
        // The provider lists film categories but delivers no film list: loading would end without any film
        // (not when the choice left every movie category out)
        if (n == 0 && (vodCats.isNotEmpty() || !listed) && (cut == null || vodCats.keys.any { it !in dropIds(vodCats, cut) })) throw incomplete("Der Anbieter hat die Filmliste nicht geliefert. Die bisherige Liste bleibt erhalten – bitte später erneut versuchen.")
        check()
        return n
    }

    /** Name and "last_modified" of every series (for lists loaded via get.php, see [SeriesMod.fetchByName]). */
    fun seriesLastModified(a: XtreamLogic.Acct): List<Pair<String, Long>> {
        val out = ArrayList<Pair<String, Long>>()
        stream(XtreamLogic.api(a, "get_series")) { f ->
            val t = SeriesModLogic.parse(f["last_modified"])
            val n = f["name"]
            if (t > 0 && !n.isNullOrBlank()) out.add(n to t)
        }
        return out
    }

    /** "last_modified" per series ID from the last [writeSeries] (for the sort order "Zuletzt geändert", see [SeriesMod]). */
    @Volatile var seriesMod: List<Pair<String, Long>> = emptyList()

    /** Series (one placeholder per series, the episodes come on opening via LazySeries) into [w]; returns their number. */
    private fun writeSeries(a: XtreamLogic.Acct, w: Writer, cut: Set<String>? = null): Int {
        val serCats = categories(a, "get_series_categories")
        val series = ArrayList<XtreamLogic.Series>()
        val listed = streamKind(a, "get_series", serCats, cut) { f -> XtreamLogic.seriesOf(f, serCats)?.let { series.add(it) } }
        if (series.isEmpty() && (serCats.isNotEmpty() || !listed) && (cut == null || serCats.keys.any { it !in dropIds(serCats, cut) })) throw incomplete("Der Anbieter hat die Serienliste nicht geliefert. Die bisherige Liste bleibt erhalten – bitte später erneut versuchen.")
        seriesMod = series.map { it.id to it.lastMod }
        for (s in series) { w.write(XtreamLogic.lazyEntry(a, s)); w.write("\n") }
        return series.size
    }

    /**
     * Writes the whole list to [out]. Return value: number of entries (channels + movies + series).
     * For series only a placeholder arrives; [LazySeries] fetches the episodes only when a series is opened.
     * Movies and series are fetched at the same time as the channels (into temporary files, appended in the old order):
     * the three downloads do not wait for each other, which is the biggest part of the first setup (restored in 1.4.5,
     * 1.4.4 loaded them one after the other). Some providers refuse parallel requests (own error codes such as 884/885,
     * or an error object instead of the list): a part that failed in parallel is fetched again on its own, after the
     * channels, so such providers still load completely.
     */
    fun write(a: XtreamLogic.Acct, out: Writer, cut: Set<String>? = null): Int {
        onPhase("Zugang wird geprüft …")
        verify(a)
        var n = 0
        out.write(XtreamLogic.header(a)); out.write("\n")

        val vodFile = java.io.File.createTempFile(ProviderCallLogic.MOVIES, ProviderCallLogic.PART)
        val serFile = java.io.File.createTempFile(ProviderCallLogic.SERIES, ProviderCallLogic.PART)
        runCatching { ProviderCallLogic.dropOldParts(vodFile.parentFile) }   // T-580 (S4-24): left by an app that was ended during a load
        // T-273: parallel requests follow the account limit (1 to 3, 3 when unknown). The channels run on this thread, movies and
        // series on the pool: with one connection nothing runs in parallel, with two one of them runs next to the channels.
        val w = XtreamWorkersLogic.workers(maxConnections)
        workers = w
        refused.set(0)
        gate = java.util.concurrent.Semaphore(w, true)
        helpers = if (w > 1) java.util.concurrent.Executors.newFixedThreadPool(w - 1) else null
        val pool = if (w > 1) java.util.concurrent.Executors.newFixedThreadPool(w - 1) else null
        val vodCount = java.util.concurrent.atomic.AtomicLong()
        val serCount = java.util.concurrent.atomic.AtomicLong()
        try {
            // Writes one temporary file and reports its growth for the progress display. A repeated attempt starts the file
            // again, so what the earlier attempt reported is taken back first.
            fun fill(file: java.io.File, count: java.util.concurrent.atomic.AtomicLong, work: (Writer) -> Int): Int {
                onTempBytes(-count.getAndSet(0))
                return file.bufferedWriter(Charsets.UTF_8).use { w ->
                    val cw = TempCounter(w) { k -> count.addAndGet(k); onTempBytes(k) }
                    work(cw).also { cw.flush() }
                }
            }
            fun job(file: java.io.File, count: java.util.concurrent.atomic.AtomicLong, work: (Writer) -> Int) =
                pool!!.submit<Int> { fill(file, count, work) }
            fun jobOrNull(file: java.io.File, count: java.util.concurrent.atomic.AtomicLong, work: (Writer) -> Int) =
                if (pool == null) null else job(file, count, work)
            val vodJob = jobOrNull(vodFile, vodCount) { writeMovies(a, it, cut) }
            val serJob = jobOrNull(serFile, serCount) { writeSeries(a, it, cut) }

            onPhase("Sender werden geladen …")
            val liveCats = categories(a, "get_live_categories")
            var live = 0
            val liveList = streamKind(a, "get_live_streams", liveCats, cut) { f ->
                XtreamLogic.liveEntry(a, f, liveCats)?.let { out.write(it); out.write("\n"); n++; live++ }
            }
            if (live == 0 && (liveCats.isNotEmpty() || !liveList) && (cut == null || liveCats.keys.any { it !in dropIds(liveCats, cut) })) throw incomplete("Der Anbieter hat die Senderliste nicht geliefert. Die bisherige Liste bleibt erhalten – bitte später erneut versuchen.")
            check()

            fun take(f: java.util.concurrent.Future<Int>?, file: java.io.File, tmp: java.util.concurrent.atomic.AtomicLong, again: (Writer) -> Int): Int {
                // No job (one connection): the part is fetched here, after the channels, on its own
                val count = if (f == null) fill(file, tmp, again) else try { f.get() } catch (e: java.util.concurrent.ExecutionException) {
                    val c = e.cause
                    // Cancelled by the user: pass on. Anything else (network, refused parallel request, error object
                    // instead of the list) is tried once more on its own; if that fails too, its error passes on.
                    if (c is java.util.concurrent.CancellationException) throw c
                    check()
                    refused.incrementAndGet()
                    fill(file, tmp, again)
                }
                // From here the same characters are counted as part of the list: no longer count them as temporary
                onTempBytes(-tmp.getAndSet(0))
                file.reader(Charsets.UTF_8).use { it.copyTo(out) }
                return count
            }
            onPhase("Filme werden geladen …")
            n += take(vodJob, vodFile, vodCount) { writeMovies(a, it, cut) }
            check()
            onPhase("Serien werden geladen …")
            n += take(serJob, serFile, serCount) { writeSeries(a, it, cut) }
            out.flush()
            Diag.note(XtreamWorkersLogic.note(w, maxConnections, refused.get()))
            return n
        } finally {
            gate = null
            helpers?.shutdownNow(); helpers = null
            pool?.shutdownNow()
            runCatching { vodFile.delete() }
            runCatching { serFile.delete() }
        }
    }

}

/** Counts the characters written (about the bytes of the mostly ASCII list) and reports the growth every 64 K and on flush. */
private class TempCounter(w: Writer, private val onGrow: (Long) -> Unit) : java.io.FilterWriter(w) {
    private var n = 0L
    private var last = 0L
    override fun write(c: Int) { out.write(c); add(1) }
    override fun write(cbuf: CharArray, off: Int, len: Int) { out.write(cbuf, off, len); add(len.toLong()) }
    override fun write(str: String, off: Int, len: Int) { out.write(str, off, len); add(len.toLong()) }
    private fun add(k: Long) { n += k; if (n - last >= 65_536) report() }
    private fun report() { if (n > last) { onGrow(n - last); last = n } }
    override fun flush() { report(); super.flush() }
}
