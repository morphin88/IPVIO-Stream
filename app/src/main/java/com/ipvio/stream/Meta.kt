package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext

data class Meta(
    val tmdbId: Int,
    val isTv: Boolean,
    val poster: String?,
    val backdrop: String?,
    val overview: String?,
    val rating: Double?,
    val year: String?,
    val genres: List<String> = emptyList(),
    val runtime: Int? = null,
    val trailerKey: String? = null,
    val imdbId: String? = null,
    val imdbRating: String? = null,
    val rtRating: String? = null,
    val extended: Boolean = false,
    val genreIds: List<Int> = emptyList(),
    val lang: String? = null,
    val votes: Int = 0,
    val countries: List<String> = emptyList(),
    /** Language in which description and genres were loaded */
    val uiLang: String = "de",
    /** Match checked when opening the detail page (name/seasons, see [MatchLogic]). */
    val checked: Boolean = false,
    /** Age rating as shown, e.g. "FSK 12" or "PG-13 (US)", see [AgeRatingLogic]. */
    val age: String? = null,
    /** The age rating was asked for (also true when none exists), so older cache entries load it once. */
    val ageChecked: Boolean = false,
    /** Language of the trailer video (TMDB iso_639_1), null = unknown. */
    val trailerLang: String? = null
) {
    /** Rating for sorting and filtering (0 to 10): first IMDb, then Rotten Tomatoes, then TMDB, last the provider's value. */
    fun score(): Double? =
        imdbRating?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0 }
            ?: rtRating?.trim()?.removeSuffix("%")?.toDoubleOrNull()?.takeIf { it > 0 }?.let { it / 10.0 }
            ?: rating
}

data class EpMeta(
    val num: Int, val name: String?, val overview: String?, val still: String?,
    val rating: Double?, val imdb: String?, val runtime: Int?, val air: String?
)

private fun JSONObject.str(k: String): String? =
    if (!has(k) || isNull(k)) null else getString(k).ifBlank { null }

private fun JSONObject.dbl(k: String): Double? =
    if (!has(k) || isNull(k)) null else getDouble(k)

object MetaRepo {
    private val client = Net.base
    /**
     * Cache in two levels so large playlists do not fill the working memory:
     * - [mem]: only the most recently used complete entries (with description, trailer, ratings)
     * - [slim]: for EVERY title only the slim part (cover, genres, country, rating, year) – sorting by genre needs that.
     * The complete data lies on the device and is reloaded from there on demand.
     */
    private const val FULL_CAP = 400
    /** T-587: seasons in memory (texts of all episodes; not stored on the device). */
    private const val SEASON_CAP = 100
    private val mem = object : LinkedHashMap<String, Meta>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Meta>?) = size > FULL_CAP
    }
    private val slim = MetaMap()
    /** T-553: goes up when the genres or countries of a title change (no Compose state). Provider info has neither. */
    val choiceChanges: Int get() = slim.changes
    private val misses: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun slimOf(m: Meta) = m.copy(overview = null, trailerKey = null, imdbId = null)
    private fun memGet(k: String): Meta? = synchronized(mem) { mem[k] }
    /** [fetched] = false: read back from the stored file, the time of the fetch stays. */
    private fun memPut(k: String, m: Meta, fetched: Boolean = true) {
        synchronized(mem) { mem[k] = m }; slim[k] = slimOf(m); if (fetched) slimTs[k] = System.currentTimeMillis(); dirty = true
    }
    /** Time at which the slim entry came from TMDB (T-511: decides when it is due, never whether it is shown) */
    private val slimTs = ConcurrentHashMap<String, Long>()
    /** T-307a: number of slim entries in memory (Diagnostics line "Memory after Home"). */
    fun slimCount(): Int = slim.size
    private val missTs = ConcurrentHashMap<String, Long>()
    @Volatile private var dirty = false
    private val indexLoaded = java.util.concurrent.atomic.AtomicBoolean(false)
    /** T-093: a second caller (genre detection) waits for a load that is still running instead of going on without the index. */
    private val indexLock = Mutex()
    /** T-093: true once the stored index is in memory (the home screen then takes the covers, ratings and genres at once). */
    var indexReady by androidx.compose.runtime.mutableStateOf(false)
        private set

    /**
     * Slim overall index on the device (one file instead of thousands of single files). Without it the app re-read the single file for
     * every title at EVERY start to know genre/country/rating. With the index this is there in seconds, and with an
     * updated playlist only really new titles are queried at TMDB.
     */
    suspend fun loadIndex(c: Context) = withContext(Dispatchers.IO) { indexLock.withLock { loadIndexLocked(c) } }

    private fun loadIndexLocked(c: Context) {
        if (!indexLoaded.compareAndSet(false, true)) return
        val t0 = SpeedLog.now()
        try {
            val f = File(dir(c), "_slim.idx")
            if (!f.exists()) return
            val interner = SlimIndexLogic.Interner()
            f.bufferedReader().useLines { lines ->
                for (line in lines) {
                    val t = line.indexOf('\t')
                    if (t <= 0) continue
                    val k = line.substring(0, t)
                    try {
                        // T-307b: own flat reader and shared strings instead of one JSONObject per title (same file, same writer)
                        val r = SlimIndexLogic.parse(line, t + 1, interner) ?: continue
                        val ts = r.ts
                        val id = r.tmdbId ?: continue
                        if (id == -1) {
                            if (MatchLogic.missStands(k, r.version, MATCH_V)) { misses.add(k); missTs[k] = ts }
                            continue
                        }
                        slim[k] = Meta(
                            id, r.isTv ?: continue, r.poster, r.backdrop, null,
                            r.rating, r.year, r.genres, r.runtime,
                            null, null, r.imdb, r.rt, r.extended, r.genreIds,
                            r.lang, votes = r.votes,
                            countries = r.countries,
                            uiLang = r.uiLang, checked = r.checked
                        )
                        slimTs[k] = ts
                    } catch (e: Exception) {
                    }
                }
            }
        } catch (e: Exception) {
            indexIncomplete = true   // T-587: a read error too: the rest of the file was not read
        } catch (e: OutOfMemoryError) {
            indexIncomplete = true   // T-381: never write a partly read index over the stored one
        } finally {
            // T-093: new version first, so a screen that reacts to [indexReady] already sees it
            if (slim.isNotEmpty()) Classifier.version++
            indexReady = true
            SpeedLog.since("S1", "stored covers read", t0, slim.size)   // T-285d
            SpeedLog.sinceStart("S1", "stored covers ready", slim.size)
        }
    }

    @Volatile private var indexIncomplete = false
    /** T-381: one writer at a time (the detection and leaving the app). */
    private val saveLock = Mutex()
    private val saveScope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)

    /** T-381: keeps what was found when the viewer leaves the app; the system may end it there. */
    fun saveInBackground(c: Context) { val app = c.applicationContext; saveScope.launch { saveIndex(app) } }

    suspend fun saveIndex(c: Context) = withContext(Dispatchers.IO) { saveLock.withLock { saveIndexLocked(c) } }

    private fun saveIndexLocked(c: Context) {
        // before the index is read, the memory holds only a few titles
        if (!dirty || !indexReady || indexIncomplete) return
        dirty = false
        try {
            val tmp = File(dir(c), "_slim.tmp")
            tmp.bufferedWriter().use { w ->
                for ((k, m) in slim) {
                    if (k.indexOf('\t') >= 0 || k.indexOf('\n') >= 0 || k.indexOf('\r') >= 0) continue
                    val j = JSONObject()
                    j.put("ts", slimTs[k] ?: System.currentTimeMillis())
                    j.put("tmdbId", m.tmdbId); j.put("isTv", m.isTv)
                    j.put("poster", m.poster); j.put("backdrop", m.backdrop)
                    j.put("rating", m.rating); j.put("year", m.year)
                    j.put("genres", m.genres.joinToString("|")); j.put("runtime", m.runtime)
                    j.put("ext", m.extended); j.put("imdb", m.imdbRating); j.put("rt", m.rtRating)
                    j.put("gids", m.genreIds.joinToString(",")); j.put("lang", m.lang); j.put("votes", m.votes)
                    j.put("countries", m.countries.joinToString(",")); j.put("ui", m.uiLang); j.put("chk", m.checked)
                    w.write(k); w.write("\t"); w.write(j.toString()); w.write("\n")
                }
                for (k in misses) {
                    if (k.indexOf('\t') >= 0 || k.indexOf('\n') >= 0 || k.indexOf('\r') >= 0) continue
                    w.write(k); w.write("\t")
                    w.write("{\"tmdbId\":-1,\"v\":$MATCH_V,\"ts\":${missTs[k] ?: System.currentTimeMillis()}}\n")
                }
            }
            // T-587: written through before it takes the place of the old index (a power cut left an empty one)
            if (!StoredFileLogic.replace(tmp, File(dir(c), "_slim.idx"))) dirty = true
        } catch (e: Exception) {
            dirty = true
        }
    }
    private val seasons = LruCache<String, List<EpMeta>>(SEASON_CAP)
    private val gate = Semaphore(6)
    private const val IMG = "https://image.tmdb.org/t/p/"
    /** State of the match search. "Not found" from older states is retried with the better search. */
    private const val MATCH_V = 3

    fun enabled() = !DemoMode.active && Config.TMDB_KEY.isNotBlank()

    /** Info exists for this title: via TMDB (key entered) or directly from the Xtream provider. */
    fun usable(i: Item): Boolean = enabled() || ProviderLogic.supports(i)

    /** T-587: two levels like [mem] and [slim]: the texts of the last titles, and of every title what sorting and the lists need. */
    private val provMem = LruCache<String, Meta>(FULL_CAP)
    private val provSlim = ConcurrentHashMap<String, Meta>()
    private fun provPut(k: String, m: Meta) { provMem[k] = m; provSlim[k] = slimOf(m) }
    private val provFail = LruCache<String, Long>(FULL_CAP)

    /** Info from the provider (without a TMDB key). Remembered on the device, separate from the TMDB cache. */
    suspend fun providerMeta(ctx: Context, i: Item, needAge: Boolean = false): Meta? {
        if (i.kind == Kind.LIVE || !ProviderLogic.supports(i)) return null
        val k = "P|" + key(i)
        provMem[k]?.let { return withOmdbTitle(ctx, k, i, it, needAge) }
        provFail[k]?.let { if (System.currentTimeMillis() - it < 120_000L) return null }
        load(ctx, k)?.let { provPut(k, it); return withOmdbTitle(ctx, k, i, it, needAge) }
        val m = ProviderInfo.fetch(ctx, i)
        if (m == null) { provFail[k] = System.currentTimeMillis(); return null }
        provPut(k, m)
        save(ctx, k, m)
        return withOmdbTitle(ctx, k, i, m, needAge)
    }

    /** T-587: with a limit, but not part of [trim]: these are only keys, and a forgotten title would be asked again. */
    private val omdbTried: MutableSet<String> = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(
        object : LinkedHashMap<String, Boolean>() {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?) = size > 4_000
        }))
    private val omdbPause = OmdbPause()
    /** T-587: title key to the time OMDb answered for it in this app run, see [OmdbLogic.needed]. */
    private val omdbAnswered = LruCache<String, Long>(FULL_CAP)

    /** T-587: one OMDb request; null = no answer, or none was sent because of [omdbPause]. */
    private suspend fun omdb(query: String): String? {
        val key = Config.OMDB_KEY
        if (omdbPause.active(key, System.currentTimeMillis())) return null
        val (code, body) = request("https://www.omdbapi.com/?apikey=$key&$query")
        omdbPause.answered(key, code, System.currentTimeMillis())
        return body
    }

    /**
     * IMDb and Rotten Tomatoes rating (and the US age rating) also without TMDB: OMDb is then asked by title (and year).
     * Only once per title and app start; a hit is remembered on the device together with the provider info.
     */
    private suspend fun withOmdbTitle(ctx: Context, k: String, i: Item, m: Meta, needAge: Boolean = false): Meta {
        // Ratings already stored: ask again only on the detail page for a missing age rating (see [extended])
        val hasRating = m.imdbRating != null || m.rtRating != null
        if (Config.OMDB_KEY.isBlank() || (hasRating && (m.ageChecked || !needAge)) ||
            omdbPause.active(Config.OMDB_KEY, System.currentTimeMillis()) ||   // T-587: before the title is noted as asked
            // Own entry for the age check: a title asked while browsing is asked once more when it is opened
            !omdbTried.add(if (needAge) "$k|age" else k)) return m
        return offMain { omdbByTitle(ctx, k, i, m, needAge) }
    }

    private suspend fun omdbByTitle(ctx: Context, k: String, i: Item, m: Meta, needAge: Boolean): Meta {
        val q = URLEncoder.encode(MatchLogic.searchTitle(i.title), "UTF-8")
        val yr = (m.year ?: i.year?.toString())?.takeIf { it.length == 4 && i.kind == Kind.MOVIE }?.let { "&y=$it" } ?: ""
        val type = if (i.kind == Kind.SERIES) "series" else "movie"
        val body = omdb("t=$q&type=$type$yr") ?: return m
        return try {
            val o = JSONObject(body)
            if (o.optString("Response") != "True") return m
            val ir = o.str("imdbRating")?.takeIf { it != "N/A" }
            var rt: String? = null
            o.optJSONArray("Ratings")?.let { ra ->
                for (x in 0 until ra.length()) {
                    val r = ra.getJSONObject(x)
                    if (r.optString("Source") == "Rotten Tomatoes") rt = r.optString("Value")
                }
            }
            // Age rating only when the title was opened (detail page), see [extended]
            val age = if (needAge) AgeRatingLogic.omdb(o.str("Rated"), AgeRatingLogic.country(Lang.tmdb())) else null
            if (ir == null && rt == null && age == null) return m
            val nm = m.copy(imdbRating = ir ?: m.imdbRating, rtRating = rt ?: m.rtRating, imdbId = m.imdbId ?: o.str("imdbID"),
                age = m.age ?: age, ageChecked = m.ageChecked || needAge)
            provPut(k, nm)
            save(ctx, k, nm)
            nm
        } catch (e: Exception) {
            m
        }
    }
    private fun key(i: Item) = i.mk
    /** When memory is tight: empty the cache in working memory (data still lies on the device). */
    fun trim() { synchronized(mem) { mem.clear() }; seasons.clear(); provMem.clear(); tvSeasonMem.clear() }

    fun cached(i: Item): Meta? = cachedKey(key(i))
    /** [cached] for a title key ([Item.mk]), e.g. one of [knownKeys]. */
    fun cachedKey(k: String): Meta? =
        memGet(k) ?: slim[k] ?: (if (!enabled() || k in misses) provMem["P|$k"] ?: provSlim["P|$k"] else null)   // provider info only without a TMDB hit
    fun missed(i: Item): Boolean = key(i) in misses

    /**
     * T-108 (E19): every title key ([Item.mk]) [cached] can give metadata for (working memory, the slim index, provider info).
     * The database mode reads only these titles for the Top lists: a title without metadata is never in them.
     */
    fun knownKeys(): Set<String> {
        val s = HashSet<String>(slim.keys)
        synchronized(mem) { s.addAll(mem.keys) }
        for (k in provSlim.keys) if (k.startsWith("P|")) s.add(k.substring(2))
        return s
    }

    /** T-233: TMDB requests sent since the app started (the genre detection logs how many a pass used). */
    val tmdbRequests = java.util.concurrent.atomic.AtomicInteger()
    /** T-381: TMDB requests without a usable answer (no connection, 429, server error) since the app started. */
    val transientFailures = java.util.concurrent.atomic.AtomicInteger()
    /** T-381: the last TMDB answer refused the key. */
    @Volatile var keyRejected = false

    /**
     * T-587: reading the answers and matching the titles is no work for the thread of a screen. The genre detection stays on its
     * own threads, which run with low priority.
     */
    private suspend fun <T> offMain(block: suspend () -> T): T =
        withContext(if (currentCoroutineContext()[ContinuationInterceptor] === BgWork.io) EmptyCoroutineContext else Dispatchers.Default) { block() }

    /** HTTP status (0 = no answer) and body of a successful answer. A cancelled request is not counted as a failure. */
    private suspend fun request(url: String): Pair<Int, String?> = withContext(Dispatchers.IO) {
        val tmdb = url.startsWith("https://api.themoviedb.org/")
        if (tmdb) tmdbRequests.incrementAndGet()
        try {
            client.newCall(Request.Builder().url(url).build()).readCancellable { r ->
                if (tmdb) {
                    if (ClassifierLogic.transientStatus(r.code)) transientFailures.incrementAndGet()
                    keyRejected = ClassifierLogic.keyRejected(r.code)
                }
                r.code to (if (r.isSuccessful) r.body?.string() else null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: java.io.IOException) {
            if (tmdb) transientFailures.incrementAndGet()
            0 to null
        } catch (e: Exception) {
            0 to null
        }
    }

    private suspend fun get(url: String): String? = gate.withPermit { request(url).second }

    private suspend fun getNow(url: String): String? = request(url).second

    /**
     * T-276c: one page of a TMDB list ([CollectionRules.discoverPath]). Says why there is no answer, so a failed request is never
     * taken for an empty list. It keeps its own result and does not touch the counters the genre detection reads (T-381).
     */
    suspend fun discoverPage(path: String): SmartCatFetchLogic.Answer = withContext(Dispatchers.IO) {
        gate.withPermit {
            tmdbRequests.incrementAndGet()
            try {
                client.newCall(Request.Builder().url("https://api.themoviedb.org$path&api_key=${Config.TMDB_KEY}").build()).readCancellable { r ->
                    val body = if (r.isSuccessful) r.body?.string() else null
                    if (body == null) return@readCancellable SmartCatFetchLogic.failure(r.code)
                    val o = JSONObject(body)
                    val a = o.getJSONArray("results")
                    SmartCatFetchLogic.Answer.Page(o.getInt("total_pages"), (0 until a.length()).map { x ->
                        val t = a.getJSONObject(x)
                        val g = t.optJSONArray("genre_ids")
                        SmartCatFetchLogic.Title(t.getInt("id"), if (g == null) emptyList() else (0 until g.length()).map { g.getInt(it) })
                    })
                }
            } catch (e: java.io.IOException) {
                SmartCatFetchLogic.Answer.Retry
            } catch (e: org.json.JSONException) {
                SmartCatFetchLogic.Answer.Retry   // e.g. the login page of a public Wi-Fi
            }
        }
    }

    /**
     * T-276g: the age ratings of one title, for the Kids hub. Like [discoverPage] a failed request is told apart from "no
     * rating", and it does not touch the counters of the genre detection.
     */
    suspend fun ageRatings(tmdbId: Int, isTv: Boolean): SmartCatFetchLogic.AgeAnswer = withContext(Dispatchers.IO) {
        gate.withPermit {
            tmdbRequests.incrementAndGet()
            val path = if (isTv) "tv/$tmdbId/content_ratings" else "movie/$tmdbId/release_dates"
            try {
                client.newCall(Request.Builder().url("https://api.themoviedb.org/3/$path?api_key=${Config.TMDB_KEY}").build()).readCancellable { r ->
                    val body = if (r.isSuccessful) r.body?.string() else null
                    if (body == null) return@readCancellable SmartCatFetchLogic.ageFailure(r.code)
                    val o = JSONObject(body)
                    o.getJSONArray("results")   // anything else is not an answer of this address
                    val wrapped = JSONObject().put(if (isTv) "content_ratings" else "release_dates", o)
                    SmartCatFetchLogic.AgeAnswer.Ratings(ageByCountry(wrapped, isTv))
                }
            } catch (e: java.io.IOException) {
                SmartCatFetchLogic.AgeAnswer.Retry
            } catch (e: org.json.JSONException) {
                SmartCatFetchLogic.AgeAnswer.Retry
            }
        }
    }

    private fun dir(c: Context): File = File(c.filesDir, "meta3").also { it.mkdirs() }

    private suspend fun save(c: Context, k: String, m: Meta) = withContext(Dispatchers.IO) {
        try {
            val j = JSONObject()
            j.put("ts", System.currentTimeMillis())
            j.put("k", k)
            j.put("tmdbId", m.tmdbId); j.put("isTv", m.isTv)
            j.put("poster", m.poster); j.put("backdrop", m.backdrop); j.put("overview", m.overview)
            j.put("rating", m.rating); j.put("year", m.year)
            j.put("genres", m.genres.joinToString("|")); j.put("runtime", m.runtime)
            j.put("trailer", m.trailerKey); j.put("trailerLang", m.trailerLang); j.put("imdbId", m.imdbId)
            j.put("imdbRating", m.imdbRating); j.put("rt", m.rtRating); j.put("ext", m.extended)
            j.put("gids", m.genreIds.joinToString(",")); j.put("lang", m.lang); j.put("votes", m.votes)
            j.put("countries", m.countries.joinToString(",")); j.put("ui", m.uiLang)
            j.put("chk", m.checked); j.put("v", MATCH_V)
            j.put("age", m.age); j.put("agec", m.ageChecked)
            File(dir(c), k.hashCode().toString()).writeText(j.toString())
        } catch (e: Exception) {
        }
    }

    private suspend fun load(c: Context, k: String): Meta? = withContext(Dispatchers.IO) {
        try {
            val f = File(dir(c), k.hashCode().toString())
            if (!f.exists()) return@withContext null
            val j = JSONObject(f.readText())
            // The file name is only a 32-bit hash: in a large library two titles can share it (older files carry no title and are used)
            if (!MetaFileLogic.belongs(if (j.has("k")) j.getString("k") else null, k)) return@withContext null
            // Not found earlier (often because of "DE - " before the title): try again with the improved search
            if (j.getInt("tmdbId") == -1 && !MatchLogic.missStands(k, j.optInt("v"), MATCH_V)) return@withContext null
            // T-511: the time of the fetch comes back with the entry
            val ts = j.optLong("ts")
            if (j.getInt("tmdbId") == -1) missTs[k] = ts else slimTs[k] = ts
            Meta(
                j.getInt("tmdbId"), j.getBoolean("isTv"), j.str("poster"), j.str("backdrop"), j.str("overview"),
                j.dbl("rating"), j.str("year"),
                (j.str("genres") ?: "").split("|").filter { it.isNotBlank() },
                if (j.has("runtime") && !j.isNull("runtime")) j.getInt("runtime") else null,
                j.str("trailer"), j.str("imdbId"), j.str("imdbRating"), j.str("rt"), j.optBoolean("ext"),
                (j.str("gids") ?: "").split(",").mapNotNull { it.toIntOrNull() },
                j.str("lang"), votes = j.optInt("votes"),
                countries = (j.str("countries") ?: "").split(",").filter { it.isNotBlank() },
                uiLang = j.optString("ui", "de"),
                checked = j.optBoolean("chk"),
                age = j.str("age"), ageChecked = j.optBoolean("agec"), trailerLang = j.str("trailerLang")
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun basic(ctx: Context, i: Item): Meta? = basic(ctx, i, again = false)

    /** [again] = T-511: a due "not found" title is searched although it is stored; without an answer it stays as it is. */
    private suspend fun basic(ctx: Context, i: Item, again: Boolean): Meta? {
        if (!enabled() || i.kind == Kind.LIVE) return null
        val k = key(i)
        if (!again) {
            memGet(k)?.let { return it }
            if (k in misses) return null
            load(ctx, k)?.let {
                if (it.tmdbId == -1) { misses.add(k); dirty = true; return null }
                memPut(k, it, fetched = false); return it
            }
        }
        return offMain { find(ctx, i, k) }
    }

    /** Searches the title at TMDB and stores the hit, or that there is none. */
    private suspend fun find(ctx: Context, i: Item, k: String): Meta? {
        val tv = i.kind == Kind.SERIES
        var results = search(i, tv) ?: return null
        if (results.length() == 0) {
            // #218: "Tulsa King 2022" finds nothing at TMDB: search again without the year at the end
            MatchLogic.trailingYear(MatchLogic.searchTitle(i.title))?.let { (base, y) ->
                // T-381: a failed second search is no answer: do not store "not found"
                val again = search(i, tv, base, y) ?: return null
                if (again.length() > 0) results = again
            }
        }
        // T-539: still nothing: the name without "dubbed"/"subtitled", then one language of a two-language name
        var retried: MatchLogic.Candidate? = null
        if (results.length() == 0) {
            val retries = MatchLogic.retries(i.title)
            for (r in retries) {
                // T-381: a failed retry is no answer either
                val hits = search(i, tv, r.title, r.year) ?: return null
                val hit = try { MatchLogic.pickRetry(retries, r, if (tv) null else i.year, candidates(hits, tv)) } catch (e: Exception) { null }
                if (hit != null) { results = hits; retried = hit; break }
            }
        }
        try {
            if (results.length() == 0) {
                misses.add(k); missTs[k] = System.currentTimeMillis(); dirty = true
                save(ctx, k, Meta(-1, tv, null, null, null, null, null))
                return null
            }
            // Do not blindly take the first hit: one with the same name wins (see MatchLogic)
            val cands = candidates(results, tv)
            // T-233: results but none of them is this title: stored as "not found" like an empty answer. Before, the title
            // was searched again at every pass and by every card that showed it. A higher MATCH_V retries it.
            val best = retried ?: MatchLogic.pick(i.title, if (tv) null else i.year, cands) ?: run {
                misses.add(k); missTs[k] = System.currentTimeMillis(); dirty = true
                save(ctx, k, Meta(-1, tv, null, null, null, null, null))
                return null
            }
            val m = metaOf(results.getJSONObject(cands.indexOf(best)), tv)
            misses.remove(k); missTs.remove(k)
            memPut(k, m)
            save(ctx, k, m)
            return m
        } catch (e: Exception) {
            return null
        }
    }

    /** TMDB search with a cleaned title (without "DE - " & co.); null = no response. */
    private suspend fun search(i: Item, tv: Boolean, title: String? = null, yearOf: Int? = null): org.json.JSONArray? {
        val q = URLEncoder.encode(title ?: MatchLogic.searchTitle(i.title), "UTF-8")
        // #218: second try without the year at the end of the title: the year then narrows the search
        val yr = if (yearOf != null) (if (tv) "&first_air_date_year=$yearOf" else "&year=$yearOf")
            else if (!tv && i.year != null) "&year=${i.year}" else ""
        val body = get(
            "https://api.themoviedb.org/3/search/${if (tv) "tv" else "movie"}" +
                "?api_key=${Config.TMDB_KEY}&language=${Lang.tmdb()}&query=$q$yr"
        ) ?: return null
        return try { JSONObject(body).getJSONArray("results") } catch (e: Exception) { null }
    }

    private fun candidates(r: org.json.JSONArray, tv: Boolean): List<MatchLogic.Candidate> =
        (0 until r.length()).map { x ->
            val o = r.getJSONObject(x)
            MatchLogic.Candidate(
                o.optInt("id"), o.str(if (tv) "name" else "title"), o.str(if (tv) "original_name" else "original_title"),
                o.str(if (tv) "first_air_date" else "release_date")?.take(4), o.optInt("vote_count")
            )
        }

    private fun metaOf(o: JSONObject, tv: Boolean): Meta {
        val gids = ArrayList<Int>()
        o.optJSONArray("genre_ids")?.let { g -> for (x in 0 until g.length()) gids.add(g.getInt(x)) }
        val countries = ArrayList<String>()
        if (tv) o.optJSONArray("origin_country")?.let { g -> for (x in 0 until g.length()) countries.add(g.getString(x)) }
        return Meta(
            o.getInt("id"), tv,
            o.str("poster_path")?.let { IMG + "w500" + it },
            o.str("backdrop_path")?.let { IMG + "w1280" + it },
            o.str("overview"),
            o.dbl("vote_average")?.takeIf { it > 0 },
            o.str(if (tv) "first_air_date" else "release_date")?.take(4),
            genreIds = gids, lang = o.str("original_language"), votes = o.optInt("vote_count"),
            countries = countries, uiLang = Lang.code()
        )
    }

    /**
     * Stored match does not fit (different name, fewer seasons than in the playlist): search again and only switch to a
     * hit with the same name. Returns the new entry or null if there is no better one.
     */
    private suspend fun rematch(ctx: Context, i: Item, wrongId: Int): Meta? {
        val tv = i.kind == Kind.SERIES
        val r = search(i, tv) ?: return null
        return try {
            val cands = candidates(r, tv).filter { it.id != wrongId && MatchLogic.sameTitle(i.title, it.name, it.original) }
            val y = if (tv) null else i.year?.toString()
            val best = (cands.filter { y != null && it.year == y }.ifEmpty { cands }).maxByOrNull { it.votes } ?: return null
            val all = candidates(r, tv)
            val m = metaOf(r.getJSONObject(all.indexOfFirst { it.id == best.id }), tv)
            memPut(key(i), m)
            save(ctx, key(i), m)
            m
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** T-511: drops titles that left the playlist from the index ([MetaRefreshLogic.gone]); their files stay. Returns how many. */
    suspend fun dropGone(present: Set<String>, now: Long): Int = withContext(Dispatchers.IO) {
        val stamps = HashMap<String, Long>(slimTs)
        stamps.putAll(missTs)
        val gone = MetaRefreshLogic.gone(stamps, present, now)
        if (gone.isEmpty()) return@withContext 0
        for (k in gone) {
            slim.remove(k); slimTs.remove(k); misses.remove(k); missTs.remove(k)
            synchronized(mem) { mem.remove(k) }
        }
        dirty = true
        gone.size
    }

    /** T-511: when this title last came from TMDB, null = never. */
    fun stamp(i: Item): Long? = key(i).let { if (it in misses) missTs[it] else slimTs[it] }

    /**
     * T-511: fetches a due title again. A found title takes one details request and keeps what a search cannot give
     * back (description, trailer, IMDb and Rotten Tomatoes ratings, age rating, a corrected match). A "not found" title
     * is searched again. True when something a list shows changed.
     */
    suspend fun refresh(ctx: Context, i: Item): Boolean {
        if (!enabled() || i.kind == Kind.LIVE) return false
        val k = key(i)
        if (k in misses) return basic(ctx, i, again = true) != null
        val old = memGet(k) ?: load(ctx, k) ?: slim[k]?.copy(extended = false) ?: return false
        if (old.tmdbId <= 0) return false
        val type = if (old.isTv) "tv" else "movie"
        val (code, body) = gate.withPermit { request("https://api.themoviedb.org/3/$type/${old.tmdbId}?api_key=${Config.TMDB_KEY}&language=${Lang.tmdb()}") }
        if (code == 404) {   // gone at TMDB: forget it, the next pass searches it as new
            synchronized(mem) { mem.remove(k) }; slim.remove(k); slimTs.remove(k); dirty = true
            withContext(Dispatchers.IO) { File(dir(ctx), k.hashCode().toString()).delete() }
            return true
        }
        if (body == null) return false
        // the title may have been opened while the request ran: merge into the newest entry, and not into another match
        val cur = memGet(k) ?: load(ctx, k) ?: old
        if (cur.tmdbId != old.tmdbId) return false
        return try {
            val o = JSONObject(body)
            val ids = ArrayList<Int>()
            val names = ArrayList<String>()
            o.optJSONArray("genres")?.let { g ->
                for (x in 0 until g.length()) g.getJSONObject(x).let { ids.add(it.getInt("id")); names.add(it.getString("name")) }
            }
            val countries = ArrayList<String>()
            if (cur.isTv) o.optJSONArray("origin_country")?.let { a -> for (x in 0 until a.length()) countries.add(a.getString(x)) }
            else o.optJSONArray("production_countries")?.let { a -> for (x in 0 until a.length()) countries.add(a.getJSONObject(x).getString("iso_3166_1")) }
            val m = cur.copy(
                rating = o.dbl("vote_average")?.takeIf { it > 0 } ?: cur.rating,
                votes = o.optInt("vote_count", cur.votes),
                genreIds = ids.ifEmpty { cur.genreIds },
                genres = if (cur.uiLang == Lang.code() && names.isNotEmpty() && cur.genres.isNotEmpty()) names else cur.genres,
                countries = countries.ifEmpty { cur.countries.ifEmpty { listOf("--") } },
                poster = cur.poster ?: o.str("poster_path")?.let { IMG + "w500" + it },
                backdrop = cur.backdrop ?: o.str("backdrop_path")?.let { IMG + "w1280" + it },
            )
            memPut(k, m)
            save(ctx, k, m)
            m.genreIds != cur.genreIds || m.countries != cur.countries || (m.votes >= 300) != (cur.votes >= 300)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fillCountry(ctx: Context, i: Item) {
        val k = key(i)
        // Take the full entry, so the description stays on the device. T-233: when its file is missing or expired, the slim
        // entry (same TMDB id) is used; before, such a title returned here and came up again at every start, for ever.
        // The slim entry has no description: marked as not extended, so opening the title still loads it.
        val m = memGet(k) ?: load(ctx, k) ?: slim[k]?.copy(extended = false) ?: return
        if (m.tmdbId <= 0) return
        if (m.countries.isNotEmpty()) {
            // Country is already on the device but missing in the slim cache: add it there (otherwise the title would come up again at every start)
            if (slim[k]?.countries.isNullOrEmpty()) { slim[k] = slimOf(m); dirty = true }
            return
        }
        val type = if (m.isTv) "tv" else "movie"
        val body = get("https://api.themoviedb.org/3/$type/${m.tmdbId}?api_key=${Config.TMDB_KEY}&language=${Lang.tmdb()}") ?: return
        try {
            val o = JSONObject(body)
            val list = ArrayList<String>()
            if (m.isTv) o.optJSONArray("origin_country")?.let { a -> for (x in 0 until a.length()) list.add(a.getString(x)) }
            else o.optJSONArray("production_countries")?.let { a -> for (x in 0 until a.length()) list.add(a.getJSONObject(x).getString("iso_3166_1")) }
            val nm = m.copy(countries = if (list.isEmpty()) listOf("--") else list)
            memPut(k, nm)
            save(ctx, k, nm)
        } catch (e: Exception) {
        }
    }

    /**
     * [needAge] = true only on the detail page (the title was opened): only then is the age rating asked for. In 1.4.4
     * it was asked for every title that got the focus (slideshow, billboard, rows, search), and every detail stored before
     * counted as outdated, which made browsing slow. Elsewhere the details come without the age rating.
     */
    suspend fun extended(ctx: Context, i: Item, rematched: Boolean = false, needAge: Boolean = false): Meta? {
        if (!enabled()) return providerMeta(ctx, i, needAge)
        val b = basic(ctx, i) ?: return providerMeta(ctx, i, needAge)
        if (MetaFreshLogic.fresh(b.extended, b.uiLang == Lang.code(), b.checked, b.ageChecked, needAge)) return b
        return offMain { details(ctx, i, b, rematched, needAge) }
    }

    /** Asks TMDB and OMDb for the details of [b] and stores them. */
    private suspend fun details(ctx: Context, i: Item, b: Meta, rematched: Boolean, needAge: Boolean): Meta? {
        val type = if (b.isTv) "tv" else "movie"
        // The age rating parts of the TMDB answer only when the title was opened
        val ratings = if (!needAge) "" else if (b.isTv) ",content_ratings" else ",release_dates"
        val country = AgeRatingLogic.country(Lang.tmdb())
        val body = getNow(
            "https://api.themoviedb.org/3/$type/${b.tmdbId}?api_key=${Config.TMDB_KEY}" +
                "&language=${Lang.tmdb()}&append_to_response=external_ids,videos$ratings&include_video_language=${Lang.code()},en,null"
        ) ?: return b
        var m = b
        try {
            val o = JSONObject(body)
            // Check the match: for series with more seasons in the playlist than at TMDB or a different name it was often
            // a wrong match (e.g. a popular spin-off instead of "Game of Thrones"). Then search again.
            if (!rematched) {
                val maxSeason = i.episodes.maxOfOrNull { it.season } ?: 0
                val nameOk = MatchLogic.sameTitle(
                    i.title, o.str(if (b.isTv) "name" else "title"), o.str(if (b.isTv) "original_name" else "original_title")
                )
                val seasonsOk = !b.isTv || MatchLogic.seasonsFit(maxSeason, o.optInt("number_of_seasons"))
                if (!nameOk || !seasonsOk) {
                    val better = rematch(ctx, i, b.tmdbId)
                    if (better != null && better.tmdbId != b.tmdbId) return extended(ctx, i, rematched = true, needAge = needAge)
                }
            }
            val genres = ArrayList<String>()
            o.optJSONArray("genres")?.let { g ->
                for (x in 0 until g.length()) genres.add(g.getJSONObject(x).getString("name"))
            }
            val runtime: Int? = if (b.isTv)
                o.optJSONArray("episode_run_time")?.let { if (it.length() > 0) it.getInt(0) else null }
            else o.optInt("runtime").takeIf { it > 0 }
            val imdb = if (b.isTv) o.optJSONObject("external_ids")?.str("imdb_id") else o.str("imdb_id")
            // Trailer in the app language if TMDB has one, otherwise English, otherwise any (TrailerLogic.pick)
            val vids = ArrayList<TrailerLogic.Video>()
            o.optJSONObject("videos")?.optJSONArray("results")?.let { v ->
                for (x in 0 until v.length()) {
                    val e = v.getJSONObject(x)
                    vids.add(TrailerLogic.Video(e.optString("key"), e.optString("site"), e.optString("type"),
                        e.optString("iso_639_1").takeIf { it.isNotBlank() && it != "null" }, e.optBoolean("official")))
                }
            }
            val chosen = TrailerLogic.pick(vids, Lang.code())
            val trailer: String? = chosen?.key
            var ov = o.str("overview")?.takeIf { it.isNotBlank() }
            if (ov == null && Lang.code() != "en") {
                // #211: the text may exist for another region of the same language (ar-AE, ar-EG, pt-PT ...): ask the translations
                ov = getNow("https://api.themoviedb.org/3/$type/${b.tmdbId}/translations?api_key=${Config.TMDB_KEY}")
                    ?.let { TranslationPickLogic.overview(it, Lang.code(), Lang.tmdb().substringAfter('-', "")) }
            }
            if (ov == null && Lang.code() != "en") {
                // TMDB has no text in this language: fetch the English text as a fallback (never keep the text of another language)
                ov = getNow("https://api.themoviedb.org/3/$type/${b.tmdbId}?api_key=${Config.TMDB_KEY}&language=en-US")
                    ?.let { runCatching { JSONObject(it).str("overview") }.getOrNull() }?.takeIf { it.isNotBlank() }
            }
            val age = if (needAge) AgeRatingLogic.pick(ageByCountry(o, b.isTv), country) else b.age
            // T-233: the countries come with this answer; kept, so an opened title needs no extra request for them
            val countries = ArrayList<String>()
            if (b.isTv) o.optJSONArray("origin_country")?.let { a -> for (x in 0 until a.length()) countries.add(a.getString(x)) }
            else o.optJSONArray("production_countries")?.let { a -> for (x in 0 until a.length()) countries.add(a.getJSONObject(x).getString("iso_3166_1")) }
            m = b.copy(countries = if (countries.isNotEmpty()) countries else b.countries.ifEmpty { listOf("--") },
                overview = ov ?: b.overview.takeIf { b.uiLang == Lang.code() }, genres = genres, runtime = runtime,
                trailerKey = trailer, trailerLang = chosen?.lang, imdbId = imdb, uiLang = Lang.code(), checked = true, age = age, ageChecked = needAge || b.ageChecked)
        } catch (e: CancellationException) {
            throw e   // T-587: left half-way: not stored as complete
        } catch (e: Exception) {
        }
        val imdbId = m.imdbId
        // T-587: browsed first, then opened: the rating is there already
        if (Config.OMDB_KEY.isNotBlank() && imdbId != null && OmdbLogic.needed(m.imdbRating != null && imdbId == b.imdbId,
                omdbAnswered[key(i)]?.let { System.currentTimeMillis() - it }, needAge, m.age != null)) {
            val ob = omdb("i=$imdbId")
            try {
                if (ob != null) {
                    omdbAnswered[key(i)] = System.currentTimeMillis()
                    val o = JSONObject(ob)
                    val ir = o.str("imdbRating")?.takeIf { it != "N/A" }
                    var rt: String? = null
                    o.optJSONArray("Ratings")?.let { ra ->
                        for (x in 0 until ra.length()) {
                            val r = ra.getJSONObject(x)
                            if (r.optString("Source") == "Rotten Tomatoes") rt = r.optString("Value")
                        }
                    }
                    m = m.copy(imdbRating = ir, rtRating = rt, age = m.age ?: if (needAge) AgeRatingLogic.omdb(o.str("Rated"), country) else null)
                }
            } catch (e: Exception) {
            }
        }
        m = m.copy(extended = true)
        memPut(key(i), m)
        save(ctx, key(i), m)
        return m
    }

    /**
     * Age ratings per country from a TMDB detail answer: "content_ratings" for series, "release_dates" for movies.
     * Unknown or broken parts are skipped.
     */
    private fun ageByCountry(o: JSONObject, tv: Boolean): Map<String, String> {
        val out = HashMap<String, String>()
        val res = o.optJSONObject(if (tv) "content_ratings" else "release_dates")?.optJSONArray("results") ?: return out
        for (x in 0 until res.length()) {
            val r = res.optJSONObject(x) ?: continue
            val cc = r.optString("iso_3166_1").uppercase()
            if (cc.isEmpty()) continue
            val cert = if (tv) r.optString("rating") else {
                val dates = ArrayList<Pair<Int, String>>()
                r.optJSONArray("release_dates")?.let { d ->
                    for (y in 0 until d.length()) d.optJSONObject(y)?.let { dates.add(it.optInt("type") to it.optString("certification")) }
                }
                AgeRatingLogic.movieCert(dates)
            }
            if (!cert.isNullOrBlank()) out[cc] = cert
        }
        return out
    }

    private val tvSeasonMem = LruCache<String, List<EpisodeLogic.TmdbSeason>>(FULL_CAP)

    /**
     * Seasons of a series according to TMDB (number, episode count, name) – for long seasons like One Piece,
     * which the provider delivers as a single season. Remembered on the device for 3 days (running series get new episodes).
     */
    suspend fun tvSeasons(ctx: Context, tmdbId: Int): List<EpisodeLogic.TmdbSeason> {
        if (tmdbId <= 0 || !enabled()) return emptyList()
        val k = "$tmdbId|${Lang.code()}"
        tvSeasonMem[k]?.let { return it }
        val f = File(dir(ctx), "tvs_" + k.hashCode())
        fun parse(body: String): List<EpisodeLogic.TmdbSeason> {
            val out = ArrayList<EpisodeLogic.TmdbSeason>()
            JSONObject(body).optJSONArray("seasons")?.let { a ->
                for (x in 0 until a.length()) {
                    val o = a.getJSONObject(x)
                    out.add(EpisodeLogic.TmdbSeason(o.optInt("season_number"), o.optInt("episode_count"), o.str("name")))
                }
            }
            return out
        }
        val cached = withContext(Dispatchers.IO) {
            runCatching { if (f.exists() && System.currentTimeMillis() - f.lastModified() < 3L * 24 * 3600 * 1000) parse(f.readText()) else null }.getOrNull()
        }
        if (cached != null) { tvSeasonMem[k] = cached; return cached }
        val body = getNow("https://api.themoviedb.org/3/tv/$tmdbId?api_key=${Config.TMDB_KEY}&language=${Lang.tmdb()}") ?: return emptyList()
        val res = offMain { runCatching { parse(body) }.getOrDefault(emptyList()) }
        if (res.isNotEmpty()) {
            tvSeasonMem[k] = res
            withContext(Dispatchers.IO) { runCatching { f.writeText(body) } }
        }
        return res
    }

    suspend fun season(tmdbId: Int, season: Int, imdbId: String?): List<EpMeta> {
        val k = "$tmdbId|$season|${imdbId ?: ""}|${Lang.code()}"
        seasons[k]?.let { return it }
        return offMain { loadSeason(k, tmdbId, season, imdbId) }
    }

    private suspend fun loadSeason(k: String, tmdbId: Int, season: Int, imdbId: String?): List<EpMeta> {
        val body = getNow("https://api.themoviedb.org/3/tv/$tmdbId/season/$season?api_key=${Config.TMDB_KEY}&language=${Lang.tmdb()}")
            ?: return emptyList()
        val out = ArrayList<EpMeta>()
        try {
            val arr = JSONObject(body).optJSONArray("episodes")
            if (arr != null) for (x in 0 until arr.length()) {
                val ep = arr.getJSONObject(x)
                out.add(
                    EpMeta(
                        ep.optInt("episode_number"), ep.str("name"), ep.str("overview"),
                        ep.str("still_path")?.let { IMG + "w300" + it },
                        ep.dbl("vote_average")?.takeIf { it > 0 }, null,
                        if (ep.has("runtime") && !ep.isNull("runtime")) ep.getInt("runtime") else null,
                        ep.str("air_date")
                    )
                )
            }
        } catch (e: Exception) {
        }
        if (Lang.code() != "en" && out.any { it.overview.isNullOrBlank() }) {
            // fill in missing episode texts from English
            val eb = getNow("https://api.themoviedb.org/3/tv/$tmdbId/season/$season?api_key=${Config.TMDB_KEY}&language=en-US")
            val en = HashMap<Int, String>()
            try {
                val arr = JSONObject(eb ?: "{}").optJSONArray("episodes")
                if (arr != null) for (x in 0 until arr.length()) {
                    val ep = arr.getJSONObject(x); val t = ep.str("overview")
                    if (!t.isNullOrBlank()) en[ep.optInt("episode_number")] = t
                }
            } catch (e: Exception) {
            }
            for (x in out.indices) if (out[x].overview.isNullOrBlank()) en[out[x].num]?.let { out[x] = out[x].copy(overview = it) }
        }
        var res: List<EpMeta> = out
        if (Config.OMDB_KEY.isNotBlank() && imdbId != null && out.isNotEmpty()) {
            val ob = omdb("i=$imdbId&Season=$season")
            try {
                if (ob != null) {
                    val arr = JSONObject(ob).optJSONArray("Episodes")
                    val map = HashMap<Int, String>()
                    if (arr != null) for (x in 0 until arr.length()) {
                        val ep = arr.getJSONObject(x)
                        val n = ep.optString("Episode").toIntOrNull()
                        val r = ep.optString("imdbRating")
                        if (n != null && r.isNotBlank() && r != "N/A") map[n] = r
                    }
                    res = out.map { it.copy(imdb = map[it.num]) }
                }
            } catch (e: Exception) {
            }
        }
        if (res.isNotEmpty()) seasons[k] = res
        return res
    }
}
