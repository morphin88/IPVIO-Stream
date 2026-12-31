package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.Writer
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

/**
 * Connection to a Stalker/Ministra portal (see [StalkerLogic]): login with the MAC address, channels, movies and
 * series as a list, play address at start. Series appear as placeholders in the list; [episodeList] fetches their episodes
 * only when a series is opened.
 */
object StalkerApi {
    private val client: OkHttpClient = Net.base.newBuilder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).addInterceptor(TlsFallback.interceptor()).build()

    /** Logged-in session: API and token, reused for a few minutes. */
    private class Session(val src: StalkerLogic.Source, val endpoint: String, val token: String, val at: Long)
    private val sessions = HashMap<Int, Session>()
    private val gates = HashMap<Int, ReentrantLock>()
    /** API address that answered last time, per source: tried first, so a new login costs only a few requests. */
    private val knownEndpoint = HashMap<Int, String>()
    /** Reason the portal itself gave for blocking this login ("subscription expired 2024-02-01"), per portal; guarded by [sessions]. */
    private val blockedWhy = HashMap<Int, String>()
    /** T-542: API addresses at which a login gave up without an answer, per source: tried last, so the next login gets further. */
    private val silentEndpoints = HashMap<Int, Set<String>>()
    private const val SESSION_MS = 10 * 60_000L
    private const val MAX_CHANNELS = 30000
    /** Pages per step when a category is opened or scrolled further (~14 titles per page), see [loadChunk]. */
    private const val LOAD_CHUNK = 4
    /** Short pause between two pages so the portal does not block (one request per category while loading). */
    private const val PAGE_PAUSE_MS = 120L
    /** This many categories in a row without an answer: wait [COOLDOWN_MS], at most [MAX_COOLDOWNS] times. */
    private const val GIVE_UP_AFTER = 3
    private const val MAX_COOLDOWNS = 2
    private const val COOLDOWN_MS = 30_000L
    /**
     * T-542: a viewer waits for a play address. After this time a request without a connection is the last one, instead of up to
     * eight more that each wait for the same time-out. A portal that answers, however slowly, is asked as before.
     */
    private const val LINK_PATIENCE_MS = 25_000L
    private fun now() = System.nanoTime() / 1_000_000

    /** Last response of the portal in short form (only code and kind, never address or MAC) for understandable error texts. */
    @Volatile private var note = ""

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun req(src: StalkerLogic.Source, url: String, token: String?): Request {
        val b = Request.Builder().url(url)
            .header("User-Agent", StalkerLogic.UA)
            .header("X-User-Agent", StalkerModelLogic.xUserAgent(src.model))
            .header("Accept", "*/*")
            .header("Referer", src.portal)
            .header("Cookie", StalkerLogic.cookie(src.mac))
        if (token != null) b.header("Authorization", "Bearer $token")
        return b.build()
    }

    /** JSON from a response; portals sometimes send a BOM or text before the JSON. */
    private fun jsonOf(body: String): JSONObject? {
        val i = body.indexOf('{')
        if (i < 0) return null
        return runCatching { JSONObject(body.substring(i)) }.getOrNull()
    }

    /**
     * One request: HTTP code and body. On "429 Too Many Requests" waits as the portal asks (at most a few seconds)
     * and tries once more – portals that limit requests otherwise lock the box out for a while. null = no connection.
     */
    private fun call(src: StalkerLogic.Source, url: String, token: String?, retry429: Boolean = true): Pair<Int, String>? {
        for (round in 0 until (if (retry429) 2 else 1)) {
            val res = try {
                client.newCall(req(src, url, token)).execute().use { r ->
                    val wait = if (r.code == 429) (r.header("Retry-After")?.trim()?.toLongOrNull() ?: 2L).coerceIn(1L, 6L) else 0L
                    Triple(r.code, r.body?.string().orEmpty(), wait)
                }
            } catch (e: Exception) {
                return null
            }
            if (res.first == 429 && round == 0 && retry429) { Thread.sleep(res.third * 1000); continue }
            return res.first to res.second
        }
        return null
    }

    /** The portal no longer accepts the session (token taken over by another box, expired or locked). */
    private fun authFailed(body: String) = body.contains("Authorization failed", ignoreCase = true)

    /** Response as the "js" part, null on error (the reason is then in [note]). */
    private fun js(src: StalkerLogic.Source, url: String, token: String?): Any? = answer(src, url, token).js

    /** T-541: [js] of a response; [lost] = the request failed for the moment (HTTP [code], 0 = no connection), not an answer about the content. */
    private class Answer(val js: Any?, val lost: Boolean = false, val code: Int = 0)

    private fun answer(src: StalkerLogic.Source, url: String, token: String?): Answer {
        val (code, body) = call(src, url, token) ?: run { note = "no connection"; return Answer(null, true) }
        if (code !in 200..299) { note = "HTTP $code"; return Answer(null, StalkerKeepLogic.failed(code), code) }
        if (authFailed(body)) { note = "Authorization failed"; return Answer(null, true, code) }
        val o = jsonOf(body) ?: run { note = "no valid response"; return Answer(null) }
        note = ""
        return Answer(o.opt("js"))
    }

    /**
     * Log in: find the API, get the token, fetch the profile (some portals only unlock with it). [until]: from this time on
     * ([now]) a request without a connection ends the search for the API.
     */
    // T-738: the whole login is compared: the choice for empty fields is not part of the key
    private fun login(src: StalkerLogic.Source, force: Boolean = false, until: Long = Long.MAX_VALUE): Session {
        val before = synchronized(sessions) {
            val s = sessions[src.key]
            if (!force && s != null && s.src == src && System.currentTimeMillis() - s.at < SESSION_MS) return s
            s
        }
        // S4-06: one login per portal at a time, a second one can end the first one's token. Who waited takes the session the
        // other one got. The wait has an end: behind a portal that does not answer, this caller asks on its own, as before.
        val gate = synchronized(sessions) { gates.getOrPut(src.key) { ReentrantLock() } }
        val held = gate.tryLock((until - now()).coerceIn(0L, LINK_PATIENCE_MS), TimeUnit.MILLISECONDS)
        try {
            val other = synchronized(sessions) { sessions[src.key] }
            if (other != null && other !== before && other.src == src) return other
            return logIn(src, until)
        } finally {
            if (held) gate.unlock()
        }
    }

    private fun logIn(src: StalkerLogic.Source, until: Long): Session {
        var seen = ""
        val known = synchronized(sessions) { knownEndpoint[src.key] }
        val silent = synchronized(sessions) { silentEndpoints[src.key].orEmpty() }
        val eps = StalkerLogic.endpoints(src.portal).let { l -> if (known != null) listOf(known) + (l - known) else l.sortedBy { it in silent } }
        for (ep in eps) {
            // First with, then without "prehash" (old portals do not know it)
            var hs: JSONObject? = null
            var gone = false
            for (extra in listOf("&token=&prehash=0", "&token=")) {
                val a = answer(src, StalkerLogic.api(ep, "stb", "handshake", extra), null)
                hs = a.js as? JSONObject
                if (hs?.optString("token").isNullOrBlank()) hs = null else break
                if (note.isNotEmpty()) seen = note
                gone = a.lost && a.code == 0 && now() >= until
                if (note == "HTTP 429" || gone) break
            }
            if (hs == null && gone) {
                synchronized(sessions) { silentEndpoints[src.key] = if (silent.size + 1 < eps.size) silent + ep else setOf(ep) }
                break
            }
            // The portal is there but limits requests: the other addresses would only make it worse
            if (hs == null && seen == "HTTP 429") break
            val token = hs?.optString("token")?.takeIf { it.isNotBlank() } ?: continue
            // Profile as current firmware sends it; a portal that blocks it (status 1) gets the old form once. The portal's own
            // reason ("Device conflict - device_id mismatch", ...) goes into the diagnostics, never an address or MAC.
            var prof = js(src, StalkerLogic.api(ep, "stb", "get_profile", StalkerLogic.profileExtra(src, hs?.optString("random").orEmpty())), token) as? JSONObject
            if (prof?.optInt("status") == 1) {
                val why = prof.optString("msg")
                prof = js(src, StalkerLogic.api(ep, "stb", "get_profile", StalkerLogic.profileExtra(src)), token) as? JSONObject
                if (prof?.optInt("status") == 1) Diag.note("Stalker profile refused: " + prof.optString("msg").ifBlank { why }.take(80))
            }
            val s = Session(src, ep, token, System.currentTimeMillis())
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val why = StalkerLogic.expiredNote(prof?.optInt("status") ?: 0, prof?.optString("expirydate").orEmpty(), today)
            synchronized(sessions) {
                sessions[src.key] = s; knownEndpoint[src.key] = ep; silentEndpoints.remove(src.key)
                if (why != null) blockedWhy[src.key] = why else blockedWhy.remove(src.key)
            }
            return s
        }
        Diag.note(StalkerModelLogic.failNote(src.model, seen))
        throw PlaylistError(
            if (seen.isNotEmpty()) "Das Portal antwortet nicht richtig ($seen). Adresse und MAC-Adresse prüfen."
            else "Das Portal hat die Anmeldung abgelehnt. Adresse und MAC-Adresse prüfen."
        )
    }

    /** Categories by ID; [lost] = the request failed (T-541), empty without it = the portal has none. */
    private class Cats(val names: Map<String, String>, val lost: Boolean)

    private fun categories(s: Session, type: String, action: String): Cats {
        val out = LinkedHashMap<String, String>()
        val r = answer(s.src, StalkerLogic.api(s.endpoint, type, action), s.token)
        val a = r.js as? JSONArray ?: return Cats(out, r.lost)
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.opt("id")?.toString().orEmpty()
            val t = o.optString("title").ifBlank { o.optString("name") }
            if (id.isNotEmpty() && t.isNotBlank()) out[id] = t.trim()
        }
        return Cats(out, false)
    }

    private fun fields(o: JSONObject): Map<String, String> {
        val f = HashMap<String, String>()
        for (k in o.keys()) { val v = o.opt(k); if (v is String || v is Number) f[k] = v.toString() }
        return f
    }

    /** [ok] = at least one page arrived; [lost] = pages are missing because a request failed (T-541). */
    private class Pages(val ok: Boolean, val lost: Boolean)

    /**
     * Fetch all pages of a list ([extra] = parameters), [each] per entry. Stops at [maxItems], an empty page or
     * a repeating page.
     */
    private fun paged(s: Session, type: String, extra: String, maxItems: Int, check: () -> Unit, each: (JSONObject) -> Unit): Pages {
        var page = 1
        var pages = 1
        var got = 0
        var ok = false
        var lost = false
        var sized = false
        var lastFirst: String? = null
        var total = 0
        var per = 14
        while (page <= pages && got < maxItems) {
            check()
            val r = answer(s.src, StalkerLogic.api(s.endpoint, type, "get_ordered_list", "$extra&p=$page"), s.token)
            val o = r.js as? JSONObject
            // Without a total count a server error can also be the end of the list: nobody knows how many pages there are
            if (o == null) { lost = r.lost && (page == 1 || sized || r.code < 500); break }
            ok = true
            val a = o.optJSONArray("data") ?: break
            if (a.length() == 0) break
            val first = a.optJSONObject(0)?.let { it.opt("id")?.toString() ?: it.opt("name")?.toString() }
            if (first != null && first == lastFirst) break
            lastFirst = first
            total = o.optInt("total_items", 0)
            per = o.optInt("max_page_items", 14).coerceAtLeast(1)
            // Without a total count just keep paging until a page is empty
            sized = total > 0
            pages = if (total > 0) ((total + per - 1) / per).coerceIn(1, StalkerLogic.PAGE_LIMIT) else (page + 1).coerceAtMost(StalkerLogic.PAGE_LIMIT)
            for (i in 0 until a.length()) { a.optJSONObject(i)?.let { each(it); got++ } }
            page++
        }
        if (StalkerLogic.cutAtPageLimit(page, got, maxItems, total, per))
            Diag.note("Stalker: a list ($type) was cut at ${StalkerLogic.PAGE_LIMIT} pages, $got entries read" + if (total > 0) " of $total" else "")
        return Pages(ok, lost)
    }

    /**
     * Write the list to [out] (M3U): all channels, plus only the first page (newest titles) of every movie and series
     * category, fast like IPTVnator. Categories with more titles go to [onCats]; their further pages come when the
     * category is opened or scrolled ([loadChunk], [StalkerMore]). [onPhase] = progress, [check] throws on abort.
     * T-541: a part whose request failed is taken over from the [stored] list (see [StalkerKeepLogic]); when that list cannot be
     * read the load ends with an error, so it is not replaced by a shorter one. [cooldownMs]: shorter in tests only.
     * Return value: number of entries.
     */
    fun write(
        src: StalkerLogic.Source, out: Writer, onPhase: (String) -> Unit, check: () -> Unit,
        stored: StalkerKeepLogic.Stored? = null, cooldownMs: Long = COOLDOWN_MS,
        onCats: (List<StalkerLogic.CatRef>) -> Unit = {}
    ): Int {
        onPhase("Zugang wird geprüft …")
        val s = login(src, force = true)
        var n = 0
        out.write("#EXTM3U\n")
        val keep = StalkerKeepLogic.Keep(src.key, stored)
        fun put(entry: String) { out.write(entry); out.write("\n"); keep.wrote(entry); n++ }
        var kept = 0
        /** Stored entries of the parts the portal did not answer; ends the load when they are there but cannot be read. */
        fun takeOver(types: Set<String>, groups: Set<Pair<String, String>>) {
            val k = keep.take(types, groups, check) { out.write(it); out.write("\n") }
            if (k == null) types.firstOrNull(keep::had)?.let { throw PlaylistError(PlaylistStore.MSG_INCOMPLETE, incomplete = true) }
            kept += k ?: 0
        }

        // ---- Channels
        onPhase("Sender werden geladen …")
        val genres = categories(s, "itv", "get_genres")
        val groupOf = if (genres.lost) keep.channelGroups(check) else null
        val seenGenres = HashSet<String>()
        fun channel(o: JSONObject): String? {
            val f = fields(o)
            f["tv_genre_id"]?.let { seenGenres.add(it) }
            val old = groupOf?.invoke(StalkerLogic.itemUrl(src.key, "live", f["cmd"].orEmpty().trim()))
            return StalkerLogic.liveEntry(src, f, if (old != null) mapOf(f["tv_genre_id"].orEmpty() to old) else genres.names)
        }
        var live = 0
        val all = answer(src, StalkerLogic.api(s.endpoint, "itv", "get_all_channels"), s.token)
        val data = (all.js as? JSONObject)?.optJSONArray("data") ?: (all.js as? JSONArray)
        if (data != null) for (i in 0 until data.length()) {
            val o = data.optJSONObject(i) ?: continue
            channel(o)?.let { put(it); live++ }
            if (i % 1000 == 0) check()
        }
        var liveLost = false
        if (live == 0) {
            // Fallback: many portals block "all channels at once" and deliver only page by page
            val r = paged(s, "itv", "&genre=*&force_ch_link_check=&fav=0&sortby=number&hd=0", MAX_CHANNELS, check) { o ->
                channel(o)?.let { put(it); live++ }
                if (live % 400 == 0) onPhase("Sender werden geladen ($live) …")
            }
            liveLost = r.lost || (all.lost && !r.ok)
            if (liveLost) takeOver(setOf("itv"), emptySet())
        }

        // Some portals leave whole genres (typically an adult one) out of "all channels": ask for each genre without a channel on its own
        if (!genres.lost && live > 0 && !liveLost) {
            for (gid in StalkerLogic.genresWithoutChannels(genres.names.keys, seenGenres).take(60)) {
                check()
                paged(s, "itv", "&genre=$gid&force_ch_link_check=&fav=0&sortby=number&hd=0", MAX_CHANNELS, check) { o ->
                    // a portal that ignores the genre filter would send everything again: keep only the channels of this genre
                    if (fields(o)["tv_genre_id"] == gid) channel(o)?.let { put(it); live++ }
                }
            }
        }

        // ---- Movies and series: only the first page (newest titles) per category, the rest on opening ([loadChunk])
        onPhase("Kategorien werden geladen …")
        val em = Emitter(src) { put(it) }
        val lostTypes = LinkedHashSet<String>()
        val cats = listOf("vod", "series").flatMap { type ->
            val r = categories(s, type, "get_categories")
            if (r.lost) lostTypes.add(type)
            r.names.filterKeys { it != "*" }.map { type to it }
        }
        // Categories without an answer so far
        val lostCats = LinkedHashSet<Pair<String, Map.Entry<String, String>>>()
        val more = ArrayList<StalkerLogic.CatRef>()
        val skipped = ArrayList<Pair<String, Map.Entry<String, String>>>()
        var failedInRow = 0
        var cooldowns = 0
        fun wait() { var w = 0L; while (w < cooldownMs) { check(); Thread.sleep(1000); w += 1000 } }
        fun load(c: Pair<String, Map.Entry<String, String>>): Paged {
            val (type, cat) = c
            val (cid, cname) = cat
            val r = firstPage(src, type, cid, cname, check, em)
            if (r.lost) lostCats.add(c) else lostCats.remove(c)
            if (r.more && r.last > 0) more.add(StalkerLogic.CatRef(type, cid, StalkerLogic.groupName(cname), r.total, r.last))
            return r
        }
        for ((idx, c) in cats.withIndex()) {
            // Portal stops answering several times in a row: pause briefly, then continue
            if (failedInRow >= GIVE_UP_AFTER && cooldowns < MAX_COOLDOWNS) {
                cooldowns++; failedInRow = 0
                onPhase("Portal antwortet nicht, neuer Versuch in ${COOLDOWN_MS / 1000} s …")
                wait()
            }
            if (failedInRow >= GIVE_UP_AFTER) { skipped.add(c); lostCats.add(c); continue }
            val r = load(c)
            failedInRow = if (r.ok) 0 else failedInRow + 1
            // Without a single title the category would not appear at all: try again at the end
            if (!r.ok && r.last == 0) skipped.add(c)
            if (idx % 10 == 0) onPhase("Kategorien werden geladen (${idx + 1}/${cats.size}) …")
        }
        if (skipped.isNotEmpty()) {
            onPhase("Kategorien werden erneut versucht …")
            wait()
            var inRow = 0
            for (c in skipped) {
                if (inRow >= GIVE_UP_AFTER) break
                inRow = if (load(c).ok) 0 else inRow + 1
            }
        }
        if (n > 0 && (genres.lost || liveLost || lostTypes.isNotEmpty() || lostCats.isNotEmpty())) {
            if (lostTypes.isNotEmpty() || lostCats.isNotEmpty()) {
                takeOver(lostTypes, lostCats.mapTo(HashSet()) { (type, cat) -> type to StalkerLogic.groupName(cat.value) })
                more.addAll(keep.refs(lostTypes, lostCats.mapTo(HashSet()) { (type, cat) -> type to cat.key }))
            }
            val parts = listOfNotNull(
                "channel groups".takeIf { genres.lost }, "channels".takeIf { liveLost }, "movies".takeIf { "vod" in lostTypes },
                "series".takeIf { "series" in lostTypes }, "${lostCats.size} categories".takeIf { lostCats.isNotEmpty() },
            )
            Diag.note("Stalker: no answer for ${parts.joinToString()}; $kept entries of the stored list kept")
        }
        onCats(more)
        out.flush()
        if (n == 0) {
            // The portal's own reason (ended subscription) is clearer than the bare "Authorization failed" of the later requests
            val given = synchronized(sessions) { blockedWhy[s.src.key] }
            val shown = if (given != null && (note.isEmpty() || note == "Authorization failed")) given else note
            val why = if (shown.isNotEmpty()) " ($shown)" else ""
            Diag.note(StalkerModelLogic.failNote(s.src.model, note, "no channels"))
            throw PlaylistError("Das Portal hat keine Sender geliefert$why. MAC-Adresse und Abo beim Anbieter prüfen.")
        }
        return n
    }

    /**
     * Result of a run over pages: [total] entries according to the portal (-1 = unknown), [last] = last page loaded, [lost] = the
     * page that did not come failed for the moment (T-541; false = the portal refused it).
     */
    private class Paged(val ok: Boolean, val total: Int, val last: Int, val more: Boolean, val lost: Boolean = false)

    /**
     * Pages [from] .. [from]+[max]-1 of a list to [each]. Stops at an empty or repeating page. [Paged.more] = the portal
     * has further pages; [Paged.ok] false = a page did not come even after logging in again.
     */
    private fun pageRange(
        src: StalkerLogic.Source, type: String, extra: String, from: Int, max: Int, check: () -> Unit, each: (JSONObject) -> Unit
    ): Paged {
        var page = from
        var pages = from
        var total = -1
        var lastFp: String? = null
        while (page <= pages && page < from + max) {
            check()
            var o: JSONObject? = null
            var lost = false
            for (attempt in 0 until 2) {
                val s = runCatching { login(src, force = attempt > 0) }.getOrNull()
                if (s == null) { lost = true; break }
                val r = answer(src, StalkerLogic.api(s.endpoint, type, "get_ordered_list", "$extra&p=$page"), s.token)
                o = r.js as? JSONObject
                lost = r.lost
                if (o != null) break
            }
            if (o == null) return Paged(false, total, page - 1, true, lost)
            val a = o.optJSONArray("data") ?: return Paged(true, total, page - 1, false)
            if (a.length() == 0) return Paged(true, total, page - 1, false)
            val fp = a.optJSONObject(0)?.opt("id")?.toString() + "|" + a.optJSONObject(a.length() - 1)?.opt("id")?.toString() + "|" + a.length()
            if (fp == lastFp) return Paged(true, total, page - 1, false)
            lastFp = fp
            total = o.optInt("total_items", -1).takeIf { it > 0 } ?: total
            val per = o.optInt("max_page_items", a.length()).coerceAtLeast(1)
            pages = StalkerLogic.pageCount(total, per, page + 1).coerceAtLeast(page)
            for (i in 0 until a.length()) a.optJSONObject(i)?.let(each)
            page++
            if (page < from + max && page <= pages) Thread.sleep(PAGE_PAUSE_MS)
        }
        return Paged(true, total, page - 1, page <= pages)
    }

    /** Writes movies and series as M3U lines (each movie ID and series name only once). */
    private class Emitter(val src: StalkerLogic.Source, val put: (String) -> Unit) {
        private val movies = HashSet<String>()
        private val series = HashSet<String>()

        fun video(o: JSONObject, type: String, cid: String, cname: String) {
            val f = fields(o)
            if (type == "series" || o.optString("is_series") == "1") {
                val nm = (f["name"] ?: f["title"] ?: "").trim().lowercase()
                if (nm.isNotEmpty() && series.add(nm))
                    StalkerLogic.seriesEntry(src, f, cid, cname, if (type == "series") "s" else "v")?.let(put)
            } else if (movies.add(f["id"] ?: f["cmd"] ?: return)) {
                StalkerLogic.movieEntry(src, f, cname)?.let(put)
            }
        }
    }

    private fun catExtra(cid: String) = "&category=${enc(cid)}&sortby=added"

    /** First page of a category. The portal sends the newest first; the app reads "new" from the end of the list: write oldest first. */
    private fun firstPage(src: StalkerLogic.Source, type: String, cid: String, cname: String, check: () -> Unit, em: Emitter): Paged {
        val rows = ArrayList<JSONObject>()
        val r = pageRange(src, type, catExtra(cid), 1, 1, check) { rows.add(it) }
        for (i in rows.indices.reversed()) em.video(rows[i], type, cid, cname)
        return r
    }

    /** One step loaded on demand: new M3U lines, new state, [done] = no further pages, [ok] false = portal does not answer. */
    class Chunk(val m3u: String, val ref: StalkerLogic.CatRef, val done: Boolean, val ok: Boolean)

    /** The next [LOAD_CHUNK] pages of a category after page [StalkerLogic.CatRef.pages] (on opening or scrolling). */
    fun loadChunk(src: StalkerLogic.Source, ref: StalkerLogic.CatRef, check: () -> Unit): Chunk {
        val sb = StringBuilder()
        val em = Emitter(src) { sb.append(it).append('\n') }
        val rows = ArrayList<JSONObject>()
        val r = pageRange(src, ref.type, catExtra(ref.id), ref.pages + 1, LOAD_CHUNK, check) { rows.add(it) }
        // Oldest first (see [firstPage]); these titles are older than everything loaded so far and go in front
        for (i in rows.indices.reversed()) em.video(rows[i], ref.type, ref.id, ref.name)
        val cur = ref.copy(pages = maxOf(ref.pages, r.last), total = if (r.total > 0) r.total else ref.total)
        return Chunk(sb.toString(), cur, r.ok && !r.more, r.ok)
    }

    /** T-356: one page of a category sorted by name; null = no answer or the request budget [left] is used up. */
    private class NamePage(val rows: List<JSONObject>, val total: Int, val per: Int) {
        val names: List<String> get() = rows.map { it.optString("name").ifBlank { it.optString("title") } }
    }

    /**
     * T-356: name-sorted pages read in this session. Typing a word starts one search per prefix ("mic", "mich", ...), and
     * they read mostly the same pages: from here they cost no request. Small (pages hold full rows), cleared with
     * [clearNamePages] when a new list loads.
     */
    private val namePages = object : LinkedHashMap<String, NamePage>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NamePage>?) = size > NAME_PAGES_MAX
    }
    private const val NAME_PAGES_MAX = 150

    fun clearNamePages() = synchronized(namePages) { namePages.clear() }

    private fun namePage(src: StalkerLogic.Source, type: String, cid: String, p: Int, left: IntArray): NamePage? {
        val key = "${src.key}|$type|$cid|$p"
        synchronized(namePages) { namePages[key] }?.let { return it }
        if (left[0] <= 0) return null
        left[0]--
        Thread.sleep(PAGE_PAUSE_MS)
        var o: JSONObject? = null
        for (attempt in 0 until 2) {
            val s = runCatching { login(src, force = attempt > 0) }.getOrNull() ?: break
            o = js(src, StalkerLogic.api(s.endpoint, type, "get_ordered_list", "&category=${enc(cid)}&genre=*&sortby=name&p=$p"), s.token) as? JSONObject
            if (o != null || note == "HTTP 429") break
        }
        val obj = o ?: return null
        val a = obj.optJSONArray("data") ?: return NamePage(emptyList(), 0, 14)
        val rows = (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        val pg = NamePage(rows, obj.optInt("total_items", rows.size), obj.optInt("max_page_items", rows.size).coerceAtLeast(1))
        synchronized(namePages) { namePages[key] = pg }
        return pg
    }

    /**
     * Result of [findTitle]: new M3U lines, portal requests used, categories that ignore sorting by name, categories skipped
     * for the budget, and whether the caller stopped the search early ([findTitle]'s `keepGoing`).
     */
    class Found(val m3u: String, val requests: Int, val unsorted: Int, val skipped: Int = 0, val stopped: Boolean = false)

    /**
     * T-356: titles whose name starts with [title] in the categories [cats] (best first, see [StalkerFindLogic.candidates]),
     * found by name-sorted paging and a binary search over the pages ([StalkerFindLogic.startPage]). At most [budget]
     * requests in all; a category is skipped when the rest of the budget cannot cover it. Portals that ignore
     * `sortby=name` cost two requests per category and are counted in [Found.unsorted]. [keepGoing] is asked before each
     * request; when it answers false the search ends and returns what it found so far ([Found.stopped]). With
     * [stopAtFirst] the search ends after the first category that has a match (detail page: one version is enough).
     */
    fun findTitle(
        src: StalkerLogic.Source, cats: List<StalkerFindLogic.Cat>, title: String, budget: Int, prefix: Boolean = false,
        stopAtFirst: Boolean = false, keepGoing: () -> Boolean = { true },
    ): Found {
        val left = intArrayOf(budget)
        val sb = StringBuilder()
        val em = Emitter(src) { sb.append(it).append('\n') }
        var unsorted = 0
        var skipped = 0
        var stopped = false
        fun go(): Boolean = keepGoing().also { if (!it) stopped = true }
        fun take(pg: NamePage, c: StalkerFindLogic.Cat) =
            pg.rows.forEach { r -> if (StalkerFindLogic.matches(r.optString("name"), title, prefix)) em.video(r, c.type, c.id, c.name) }
        for (c in cats) {
            if (!go()) break
            if (left[0] < StalkerFindLogic.cost(c.total, 14)) { skipped++; continue }
            val first = namePage(src, c.type, c.id, 1, left) ?: continue
            val pages = ((first.total + first.per - 1) / first.per).coerceAtLeast(1)
            if (pages == 1) { take(first, c); if (stopAtFirst && sb.isNotEmpty()) break; continue }
            if (!go()) break
            val last = namePage(src, c.type, c.id, pages, left) ?: continue
            val order = StalkerFindLogic.order(first.names, last.names)
            if (order == StalkerFindLogic.Order.UNSORTED) { unsorted++; continue }
            val cache = hashMapOf(1 to first, pages to last)
            fun page(p: Int): NamePage? = cache[p] ?: if (!go()) null else namePage(src, c.type, c.id, p, left)?.also { cache[p] = it }
            val start = StalkerFindLogic.startPage(pages, title, order, first.names.firstOrNull().orEmpty(), last.names.firstOrNull().orEmpty()) { p ->
                page(p)?.names?.firstOrNull()
            } ?: continue
            var p = start
            while (p <= pages) {
                val pg = page(p) ?: break
                take(pg, c)
                if (!StalkerFindLogic.continuesAfter(pg.names, title, order)) break
                p++
            }
            if (stopped || (stopAtFirst && sb.isNotEmpty())) break
        }
        return Found(sb.toString(), budget - left[0], unsorted, skipped, stopped)
    }

    /**
     * T-365: result of [searchCategory]: new M3U lines, requests made, the portal ignored `search=` ([ignored], judged from the
     * first page, see [StalkerFindLogic.serverSearched]), more matches than [StalkerFindLogic.SERVER_SEARCH_PAGES] pages
     * ([beyond]), no answer ([failed]), the portal answered "429 Too Many Requests" ([limited]), and the caller's [take]
     * refused a request before the category was searched to the end ([interrupted]).
     */
    class Searched(
        val m3u: String, val requests: Int, val ignored: Boolean = false, val beyond: Boolean = false, val failed: Boolean = false,
        val limited: Boolean = false, val interrupted: Boolean = false, val morePages: Int = 0,
    ) {
        // morePages (T-365): pages of matches after the last one read, up to StalkerFindLogic.SERVER_SEARCH_PAGES
        /** The category was searched to the end (its matches up to the page cap are in [m3u]). */
        val finished: Boolean get() = !ignored && !failed && !limited && !interrupted
    }

    /** T-365: one search page: the answer, or the HTTP code of a failed request (429 = slow down), read per request, not from [note]. */
    private class SearchAnswer(val obj: JSONObject?, val code: Int)

    private fun searchRequest(src: StalkerLogic.Source, s: Session, url: String): SearchAnswer {
        // No retry of a 429 here: the caller slows all parallel searches down instead
        val (code, body) = call(src, url, s.token, retry429 = false) ?: return SearchAnswer(null, 0)
        if (code !in 200..299 || authFailed(body)) return SearchAnswer(null, code)
        return SearchAnswer(jsonOf(body)?.opt("js") as? JSONObject, code)
    }

    /**
     * T-365: the portal's own search inside one category, as its STB web page asks for it (category, `search=`, the other
     * filters set to "all"). Reads up to [StalkerFindLogic.SERVER_SEARCH_PAGES] pages of matches. [take] books one request
     * before each page and answers false when the caller wants no further request. Safe to call from several threads once a
     * session exists: each call has its own rows; only a call with [relogin] (one running alone) logs in again after a failed
     * page, because parallel logins would push each other's token out on a portal that allows one device.
     */
    fun searchCategory(
        src: StalkerLogic.Source, c: StalkerFindLogic.Cat, text: String, relogin: Boolean, take: () -> Boolean,
        from: Int = 1, to: Int = 1,
    ): Searched {
        // Pages [from]..[to]; page 1 decides whether the portal searched and how many pages of matches there are
        val sb = StringBuilder()
        val em = Emitter(src) { sb.append(it).append('\n') }
        val q = StalkerFindLogic.serverText(text)
        var requests = 0
        var pages = to
        var beyond = false
        var more = 0
        var p = from
        while (p <= pages) {
            if (!take()) return Searched(sb.toString(), requests, beyond = beyond, interrupted = true)
            requests++
            var ans = SearchAnswer(null, 0)
            for (attempt in 0 until (if (relogin) 2 else 1)) {
                val s = runCatching { login(src, force = attempt > 0) }.getOrNull() ?: break
                val extra = "&category=${enc(c.id)}&genre=*&abc=*&search=${enc(q)}&sortby=added&fav=0&hd=0&not_ended=0&p=$p"
                ans = searchRequest(src, s, StalkerLogic.api(s.endpoint, c.type, "get_ordered_list", extra))
                if (ans.obj != null || ans.code == 429) break
            }
            val obj = ans.obj ?: return Searched(sb.toString(), requests, beyond = beyond, failed = ans.code != 429, limited = ans.code == 429)
            val a = obj.optJSONArray("data")
            val rows = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }
            val total = obj.optInt("total_items", rows.size)
            if (p == 1) {
                val names = rows.map { it.optString("name").ifBlank { it.optString("title") } }
                if (!StalkerFindLogic.serverSearched(names, total, c.total, q)) return Searched("", requests, ignored = true)
                val per = obj.optInt("max_page_items", rows.size)
                val all = StalkerFindLogic.searchPages(total, per)
                beyond = per > 0 && total > all * per
                more = (all - to).coerceAtLeast(0)
                pages = minOf(to, all)
            }
            rows.forEach { em.video(it, c.type, c.id, c.name) }
            if (rows.isEmpty()) { more = 0; break }
            p++
        }
        return Searched(sb.toString(), requests, beyond = beyond, morePages = more)
    }

    /**
     * T-385: one page of a category for the title index, newest first (as the first load reads it). [rows]: each title as an
     * index row with its M3U entry; null = no answer, [limited] = the portal answered "429 Too Many Requests". One request,
     * no retry inside: the index waits and asks again later. Logs in again once after a failed answer (the index runs alone).
     */
    class IndexPage(val rows: List<CatalogIndexLogic.Row>?, val total: Int, val per: Int, val limited: Boolean = false)

    fun indexPage(src: StalkerLogic.Source, type: String, cid: String, cname: String, p: Int): IndexPage {
        var ans = SearchAnswer(null, 0)
        for (attempt in 0 until 2) {
            val s = runCatching { login(src, force = attempt > 0) }.getOrNull() ?: break
            ans = searchRequest(src, s, indexUrl(s, type, cid, p))
            if (ans.obj != null || ans.code == 429) break
        }
        return indexRows(src, type, cid, cname, ans)
    }

    /**
     * T-684: the pages [pages] of a category at the same time, in the given order, all with one session. No login in between
     * (a second one would end the token the other request uses); a page without an answer is left to [indexPage] later.
     */
    suspend fun indexPages(src: StalkerLogic.Source, type: String, cid: String, cname: String, pages: List<Int>): List<IndexPage> {
        val s = withContext(Dispatchers.IO) { runCatching { login(src) }.getOrNull() } ?: return pages.map { IndexPage(null, 0, 0) }
        return coroutineScope {
            pages.map { p -> async(Dispatchers.IO) { indexRows(src, type, cid, cname, searchRequest(src, s, indexUrl(s, type, cid, p))) } }.awaitAll()
        }
    }

    private fun indexUrl(s: Session, type: String, cid: String, p: Int) =
        StalkerLogic.api(s.endpoint, type, "get_ordered_list", catExtra(cid) + "&p=$p")

    private fun indexRows(src: StalkerLogic.Source, type: String, cid: String, cname: String, ans: SearchAnswer): IndexPage {
        val obj = ans.obj ?: return IndexPage(null, 0, 0, limited = ans.code == 429)
        val a = obj.optJSONArray("data")
        val list = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        val rows = list.mapNotNull { o ->
            val sb = StringBuilder()
            Emitter(src) { sb.append(it) }.video(o, type, cid, cname)
            val entry = sb.toString().takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val id = o.optString("id").ifBlank { return@mapNotNull null }
            CatalogIndexLogic.Row(
                id, type, cid, o.optString("year"), o.optString("added"),
                o.optString("name").ifBlank { o.optString("title") }, entry,
            )
        }
        return IndexPage(rows, obj.optInt("total_items", list.size), obj.optInt("max_page_items", list.size))
    }

    private val probed = HashSet<Int>()
    private val probeScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO + BgWork.guard)

    /**
     * T-083, diagnostics only: asks the portal once per session for its programme guide (type itv, action get_epg_info)
     * and writes the shape of the answer to Settings > Diagnostics > Log. Nothing is shown from it yet: the guide is only
     * used after its answer has been checked on a real portal.
     */
    fun probeEpg(url: String) {
        val src = StalkerLogic.parse(url) ?: return
        synchronized(probed) { if (!probed.add(src.key)) return }
        probeScope.launch {
            val line = try {
                val s = login(src)
                // T-542: only the start of the answer; the guide of a whole portal can be very large
                client.newCall(req(src, StalkerLogic.api(s.endpoint, "itv", "get_epg_info", "&period=3"), s.token)).execute().use { r ->
                    if (r.isSuccessful) StalkerLink.answerShape(r.peekBody(PROBE_BYTES).string(), r.body?.contentLength() ?: -1L)
                    else "no usable answer (HTTP ${r.code})"
                }
            } catch (e: Exception) {
                "failed: " + (e.message ?: e.javaClass.simpleName)
            }
            Diag.note("Stalker EPG probe: $line")
        }
    }

    /**
     * Next shows of a channel ([url] = its "stalker://…/live/…" address) from the portal's own guide (type itv, action
     * get_short_epg). Blocking. Empty when the portal has no guide for the channel or does not answer; nothing else is
     * changed by this call.
     */
    fun shortEpg(url: String, size: Int = 10): List<EpgEntry> {
        val ref = StalkerLogic.itemRef(url) ?: return emptyList()
        val id = StalkerLogic.channelId(ref.cmd) ?: return emptyList()
        val src = sourceOf(ref.key) ?: return emptyList()
        return try {
            val s = login(src)
            StalkerLogic.epgEntries(js(src, StalkerLogic.api(s.endpoint, "itv", "get_short_epg", "&ch_id=$id&size=$size"), s.token))
        } catch (e: Exception) { emptyList() }
    }

    /** Short description of an answer: type, size and the first part of the content (no address, no login). */
    private fun describeAnswer(raw: Any?): String? = when (raw) {
        null -> null
        is JSONObject -> "object with ${raw.length()} keys, sample: " + raw.toString().take(240)
        is org.json.JSONArray -> "array with ${raw.length()} entries, sample: " + raw.toString().take(240)
        else -> "other: " + raw.toString().take(120)
    }

    private const val PROBE_BYTES = 2048L

    private fun sourceOf(key: Int): StalkerLogic.Source? =
        StalkerLogic.sourceOf(key, PlaylistStore.lists.toList().map { it.url }, PlaylistStore.lists.getOrNull(PlaylistStore.active)?.url)

    /**
     * Play command of the first file of a movie/episode with its own files ("/media/file_<file ID>.mpg"), as the MAG box
     * asks for it when the title is opened. [listType] "vod" or "series", [extra] = movie_id (+ season_id, episode_id).
     */
    private fun fileCmd(src: StalkerLogic.Source, s: Session, listType: String, extra: String): String? {
        val o = js(src, StalkerLogic.api(s.endpoint, listType, "get_ordered_list", "$extra&p=1"), s.token)
        val a = (o as? JSONObject)?.optJSONArray("data") ?: (o as? JSONArray) ?: return null
        val items = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::fields) }
        val total = (o as? JSONObject)?.optInt("total_items", items.size) ?: items.size
        return StalkerLink.fileCmd(items, total)
    }

    /**
     * What the portal answered at the last failed start of a movie/episode, with MAC, tokens, server addresses and
     * account details hidden (see [StalkerLink.mask]). Shown under the error so the cause can be found. Empty = nothing.
     */
    @Volatile var lastDetail = ""

    /**
     * One create_link request: the "js" part (or null) and a short, masked description for [lastDetail].
     * [stop] = more requests now cannot help: no connection (each further form would wait for the same timeout), or still
     * "429 Too Many Requests" after the wait in [call] (each further form would make the limit worse).
     */
    private class LinkAnswer(val js: Any?, val what: String, val authFailed: Boolean, val stop: Boolean = false, val code: Int = 0)

    private fun linkCall(src: StalkerLogic.Source, url: String, token: String): LinkAnswer {
        val (code, body) = call(src, url, token) ?: return LinkAnswer(null, "no connection", false, stop = true)
        if (authFailed(body)) return LinkAnswer(null, "Authorization failed", true)
        if (code == 429) return LinkAnswer(null, "HTTP 429", false, stop = true, code = code)
        val o = if (code in 200..299) jsonOf(body) else null
        val what = if (code !in 200..299) "HTTP $code" else o?.opt("js")?.toString() ?: ("no JSON: " + body.take(80))
        return LinkAnswer(o?.opt("js"), StalkerLink.mask(what, src.mac, token), false, code = code)
    }

    /** T-542: the last line of the log per kind of item: the same line again says nothing new (every retry asks for a link). */
    private val linkNotes = HashMap<String, String>()

    /** T-542 (#504): how a play address came about, for the log: no address, no name, no login. */
    private fun noteLink(type: String, what: String) {
        synchronized(linkNotes) { if (linkNotes.put(type, what) == what) return }
        Diag.note("Stalker link (${if (type == "itv") "channel" else "title"}): $what")
    }

    /** Real play address for "stalker://…" (freshly generated by the portal). null = not possible. */
    suspend fun resolve(c: Context, url: String): String? = link(url, ::sourceOf)?.also { StalkerStreamLogic.remember(it, url) }

    /** [resolve] with the login of a key from [source] and the time [patienceMs] (see [LINK_PATIENCE_MS]). */
    internal suspend fun link(
        url: String, source: (Int) -> StalkerLogic.Source?, patienceMs: Long = LINK_PATIENCE_MS
    ): String? = withContext(Dispatchers.IO) {
        val until = now() + patienceMs
        val trace = ArrayList<String>()
        /** What the portal said, for the log only: fixed words and codes (see [StalkerLink.reason]). */
        val said = ArrayList<String>()
        fun reasons() = said.joinToString().ifEmpty { "nothing" }
        fun fail(why: String): String? {
            trace.add(why)
            lastDetail = trace.joinToString(" | ").take(500)
            return null
        }
        lastDetail = ""
        // S4-06: a start that was left (zapping) sends no further request
        val job = coroutineContext[Job]
        val ref = StalkerLogic.itemRef(url) ?: return@withContext fail("bad item address")
        val src = source(ref.key) ?: return@withContext fail("portal login not found")
        val item = StalkerLink.Play.of(ref.type, ref.cmd, ref.series)

        /**
         * create_link in its request forms. Address, or null; [rejected] = the portal rejected the session,
         * [stopped] = the portal cannot give an address right now (no connection, request limit, stream limit), because of
         * the request limit when [limited], of the connection when [gone]. [denied] = a request was answered with 401 or 403:
         * another form may still work, otherwise the session can be the reason.
         */
        var rejected = false
        var stopped = false
        var limited = false
        var gone = false
        var denied = false
        fun ask(s: Session, cmd: String, series: String?, tag: String): String? {
            for ((i, link) in StalkerLink.requests(s.endpoint, item.linkType, cmd, series).withIndex()) {
                job?.ensureActive()
                val a = linkCall(src, link, s.token)
                trace.add("$tag.${i + 1}: ${a.what}")
                val f = when (val r = a.js) {
                    is JSONObject -> fields(r)
                    is String -> mapOf("cmd" to r)
                    else -> null
                }
                said.add(if (f != null) StalkerLink.reason(f) else if (a.code in 200..299) "no link" else a.what)
                // Session no longer accepted: other request forms would fail the same way
                if (a.authFailed) { rejected = true; return null }
                if (a.stop) { stopped = true; limited = a.code == 429; gone = a.code == 0; return null }
                if (a.code == 401 || a.code == 403) denied = true
                if (f == null) continue
                StalkerLink.address(s.endpoint, src.mac, f, item.linkType, cmd)?.let { return it }
                // Stream limit of the account reached: every other form gets the same answer
                if (StalkerLink.isFinal(StalkerLink.error(f))) { stopped = true; return null }
            }
            return null
        }

        // Channels: one new login after any failure, without a pause, as before (zapping stays as it was).
        // Movies/episodes: a new login only after the portal rejected the session, with a short pause so a request
        // limit can recover.
        val live = ref.type == "itv"
        fun found(s: Session, address: String, n: Int): String {
            lastDetail = ""
            noteLink(ref.type, "from the portal, " + StalkerLink.shape(address, s.endpoint) + (if (n > 1) ", attempt $n after: ${reasons()}" else ""))
            return address
        }
        for (attempt in 0 until (if (live) 2 else 3)) {
            if (attempt > 0 && !live) delay(1500)
            // T-542: still "too many requests" after the wait: ask once more, but a new login would only add to the requests
            val relogin = attempt > 0 && !limited
            rejected = false
            stopped = false
            limited = false
            gone = false
            job?.ensureActive()
            val s = runCatching { login(src, force = relogin, until = until) }.getOrNull() ?: run {
                noteLink(ref.type, "none, login failed ($note), before: ${reasons()}")
                return@withContext fail("login failed ($note)")
            }
            val n = attempt + 1
            // 1. The command from the list (not for movies that are known to need their file)
            if (item.cmd != null) {
                ask(s, item.cmd, item.series, "$n")?.let { return@withContext found(s, it, n) }
                if (gone && now() >= until) break   // T-542: a new login would wait for the same time-outs again
                // S4-07: the stream limit of the account: a new login and another request cannot help, for a channel neither
                if (live && stopped && !gone && !limited) break
                if (live) continue
                if (stopped) break
                if (rejected) continue
            }
            // 2. Movie/episode with its own files (Ministra video club, "nothing_to_play" above): ask for its first file
            if (item.lookup != null) {
                job?.ensureActive()
                val fc = fileCmd(src, s, item.lookupType, item.lookup)
                trace.add("$n.file: ${fc ?: "none ($note)"}")
                if (note == "HTTP 401" || note == "HTTP 403") denied = true
                if (fc != null) ask(s, fc, null, "$n.F")?.let { return@withContext found(s, it, n) }
                if (stopped) break
                if (rejected || note == "Authorization failed") continue
            }
            // T-542: some portals answer an expired session with 401 or 403: one new login, then it is the answer
            if (denied && attempt == 0 && now() < until) continue
            break
        }
        // Some portals already deliver a directly playable address in the channel
        if (ref.type == "itv") StalkerLogic.stripCmd(ref.cmd)?.takeIf { !it.contains("localhost") }?.let {
            noteLink(ref.type, "address of the channel list, ${StalkerLink.shape(it, src.portal)}, the portal said: ${reasons()}")
            return@withContext it
        }
        noteLink(ref.type, "none, the portal said: ${reasons()}")
        fail("item cmd: " + StalkerLink.mask(ref.cmd.take(80), src.mac, ""))
    }

    /**
     * Seasons and episodes of a series ([url] = placeholder "stalker://…/series/…"). null = portal does not answer;
     * empty list = series without episodes. Two portal constructions are recognized: seasons with episode numbers ("series" list)
     * and seasons that deliver their episodes as separate entries.
     */
    fun episodeList(url: String): List<Episode>? {
        lastSeriesDetail = ""
        val trace = ArrayList<String>()
        fun done(l: List<Episode>?, why: String? = null): List<Episode>? {
            why?.let { trace.add(it) }
            if (l.isNullOrEmpty()) lastSeriesDetail = trace.joinToString(" | ").take(500)
            return l
        }
        val ref = StalkerLogic.seriesRef(url) ?: return done(null, "bad series address")
        val src = sourceOf(ref.key) ?: return done(null, "portal login not found")
        // Own series area first ("series"), the video club ("vod") as the second try – portals file series differently
        val types = if (ref.mode == "v") listOf("vod", "series") else listOf("series", "vod")
        for (attempt in 0 until 2) {
            val s = runCatching { login(src, force = attempt > 0) }.getOrNull()
                ?: return done(null, "login failed ($note)")
            var rejected = false
            for (type in types) {
                val l = episodesOf(s, src, ref, type, trace)
                if (!l.isNullOrEmpty()) return l
                if (note == "Authorization failed") { rejected = true; break }
            }
            // Session no longer accepted (e.g. taken over by another box): log in again once
            if (!rejected) break
        }
        return done(null)
    }

    /** Episodes of [ref] read as [type] ("series"/"vod"). null = no answer; [trace] gets a masked summary. */
    private fun episodesOf(s: Session, src: StalkerLogic.Source, ref: StalkerLogic.SeriesRef, type: String, trace: MutableList<String>): List<Episode>? {
        val seen = HashSet<Long>()
        val out = ArrayList<Episode>()

        fun add(season: Int, num: Int, cmd: String, series: String?, seasonId: String = "", episodeId: String = "") {
            // Without a command an episode can still be played via its file (needs season and episode ID)
            if (cmd.isBlank() && episodeId.isEmpty()) return
            if (!seen.add((season.toLong() shl 32) or num.toLong())) return
            // Single episode of a season: keep where it sits, so its file can be looked up at play time if needed
            val u = if (series == null && episodeId.isNotEmpty())
                StalkerLogic.itemUrl(src.key, "efile", StalkerLink.Play.episode(cmd, type, ref.id, seasonId, episodeId))
            else StalkerLogic.itemUrl(src.key, "movie", cmd, series)
            out.add(Episode(season, num, EpTitles.of(num), u))
        }

        /** Entries of a season: episode numbers or single episodes. true = something found. */
        fun fill(o: JSONObject, season: Int, fallbackNum: Int, seasonId: String = ""): Boolean {
            val cmd = o.optString("cmd").trim().takeIf { it != "null" }.orEmpty()
            val nums = o.optJSONArray("series")
            if (nums != null && nums.length() > 0 && cmd.isNotEmpty()) {
                var any = false
                for (i in 0 until nums.length()) {
                    val n = nums.opt(i)?.toString()?.trim()?.toIntOrNull() ?: continue
                    add(season, n, cmd, n.toString()); any = true
                }
                if (any) return true
            }
            if (isSeason(o)) return false
            val eid = if (seasonId.isNotEmpty()) o.opt("id")?.toString()?.trim().orEmpty() else ""
            if (cmd.isNotEmpty() || eid.isNotEmpty()) {
                val before = out.size
                add(season, StalkerLogic.episodeNumber(fields(o), fallbackNum), cmd, null, seasonId, eid)
                return out.size > before
            }
            return false
        }

        val base = "&movie_id=${enc(ref.id)}&category=${enc(ref.cat)}&fav=0&sortby=added&hd=0&not_ended=0"
        val level1 = ArrayList<JSONObject>()
        val ok = paged(s, type, "$base&season_id=0&episode_id=0", 600, {}) { level1.add(it) }.ok
        trace.add("$type: " + if (!ok) "no answer ($note)" else "${level1.size} entries" + (level1.firstOrNull()?.let { " e.g. " + StalkerLink.mask(shape(it), src.mac, s.token) } ?: ""))
        if (!ok) return null
        var idx = 0
        for (o in level1) {
            idx++
            val f = fields(o)
            val season = if (level1.size == 1 && !isSeason(o)) 1 else StalkerLogic.seasonNumber(f, idx)
            if (fill(o, season, idx)) continue
            // Season without own episodes: fetch its episodes individually
            val sid = o.opt("id")?.toString()?.trim().orEmpty()
            if (sid.isEmpty()) continue
            var k = 0
            var first: JSONObject? = null
            paged(s, type, "$base&season_id=${enc(sid)}&episode_id=0", 1000, {}) { e ->
                k++
                if (first == null) first = e
                fill(e, season, k, sid)
            }
            if (idx == 1) trace.add("season 1: $k entries" + (first?.let { " e.g. " + StalkerLink.mask(shape(it), src.mac, s.token) } ?: " ($note)"))
        }
        out.sortWith(compareBy({ it.season }, { it.num }))
        return out
    }

    /** Short form of a portal entry for [lastSeriesDetail]: the fields that decide how it is read. */
    private fun shape(o: JSONObject): String {
        val keys = listOf("id", "name", "cmd", "is_season", "is_episode", "is_file", "is_series", "has_files", "series", "season_id", "series_number")
        return keys.filter { o.has(it) }.joinToString(",", "{", "}") { k -> "$k=" + "${o.opt(k)}".take(40) }
    }

    /** Why the episodes of a series could not be loaded (masked like [lastDetail]). Empty = nothing. */
    @Volatile var lastSeriesDetail = ""

    private fun isSeason(o: JSONObject): Boolean {
        val v = o.opt("is_season")
        if (v == true || v == 1 || v == "1" || v == "true") return true
        val nm = o.optString("name")
        return o.optJSONArray("series")?.length() == 0 && Regex("""(?i)(season|staffel|sezon|saison|temporada|stagione)""").containsMatchIn(nm)
    }
}
