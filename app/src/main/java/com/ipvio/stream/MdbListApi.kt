package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * T-211 phase A: extra ratings from MDBList (https://api.mdblist.com) for the detail screen. Logic in [MdbListLogic].
 *
 * The key is entered by the user (Settings > API keys) and stored encrypted with [Secrets] in its own file
 * "ipvio_mdblist". It is deliberately not in "ipvio_keys": that file travels in backups and syncs ([Backup]) and is
 * filled from the phone page. "ipvio_mdblist" is device-wide (not per profile, like "ipvio_keys" and "ipvio_trakt"),
 * is not in the backup list and is not read by the phone remote pages. Without a keystore nothing is stored.
 * No BuildConfig fallback: empty key = feature off.
 *
 * Every failure (no key, no network, HTTP error, daily limit) gives an empty list; nothing is thrown.
 * The key never goes into logs: [Diag] lines carry the HTTP status only.
 */
object MdbListApi {
    private const val PREFS = "ipvio_mdblist"
    private const val KEY = "key"
    private const val CACHE_DIR = "mdblist"

    /** True when a key is stored (drives the detail line and the settings row). */
    var hasKey by mutableStateOf(false)
        private set
    @Volatile private var inited = false
    @Volatile private var key: String? = null
    /** No calls before this time (wrong key or limit reached), see [MdbListLogic.pausesAll]. */
    @Volatile private var pausedUntil = 0L
    private val mem = ConcurrentHashMap<String, MdbListLogic.CacheEntry>()

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Reads only whether a key exists (no decryption). Cheap after the first call. */
    fun init(c: Context) {
        if (inited) return
        inited = true
        hasKey = !prefs(c).getString(KEY, null).isNullOrEmpty()
    }

    private fun loadKey(c: Context): String {
        key?.let { return it }
        val enc = prefs(c).getString(KEY, null) ?: return ""
        val k = MdbListLogic.cleanKey(Secrets.decrypt(enc).orEmpty())
        key = k
        return k
    }

    /**
     * Stores the key encrypted. Returns false when the device cannot encrypt it (then nothing is stored).
     * An empty key removes it ([clearKey]). Does not touch the TMDB or OMDb keys.
     */
    fun saveKey(c: Context, raw: String): Boolean {
        val k = MdbListLogic.cleanKey(raw)
        if (k.isEmpty()) { clearKey(c); return true }
        val enc = Secrets.encrypt(k) ?: return false
        if (!prefs(c).edit().putString(KEY, enc).commit()) return false
        key = k; hasKey = true; inited = true; pausedUntil = 0L
        clearCache(c)
        return true
    }

    /** Removes the key and the cached ratings. Does not touch the TMDB or OMDb keys. T-211: also removes the MDBList lists. */
    fun clearKey(c: Context) {
        prefs(c).edit().remove(KEY).commit()
        key = null; hasKey = false; inited = true; pausedUntil = 0L
        clearCache(c)
        MdbListLists.clearAll(c)
    }

    // ---- T-211 phase B: shared by [MdbListLists] ----

    /** The decrypted key ("" = none). Never logged. */
    internal fun currentKey(c: Context): String { init(c); return if (hasKey) loadKey(c) else "" }

    /** True while calls are paused after a wrong key or the daily limit. */
    internal fun paused(nowMs: Long): Boolean = nowMs < pausedUntil

    /** Pauses all calls for [MdbListLogic.NEGATIVE_MS] when [o] is a wrong key or the limit. */
    internal fun pauseFor(o: MdbListLogic.Outcome, nowMs: Long) {
        if (MdbListLogic.pausesAll(o)) pausedUntil = nowMs + MdbListLogic.NEGATIVE_MS
    }

    /** One GET (blocking, call on IO): HTTP status and body (body only on success). null = no connection. */
    internal fun get(url: String): Pair<Int, String>? = try {
        Net.base.newCall(Request.Builder().url(url).header("User-Agent", "IPVIO Stream/" + BuildConfig.VERSION_NAME).build())
            .execute().use { r -> r.code to (if (r.isSuccessful) r.body?.string().orEmpty() else "") }
    } catch (e: Exception) {
        null
    }

    private fun cacheDir(c: Context) = File(c.applicationContext.cacheDir, CACHE_DIR)

    private fun clearCache(c: Context) {
        mem.clear()
        runCatching { cacheDir(c).listFiles()?.forEach { if (it.name.startsWith(MdbListLogic.FILE_PREFIX)) it.delete() } }
    }

    /** Settings check with one real call (counts against the daily quota). null = key works, otherwise a status text key. */
    suspend fun check(rawKey: String): String? = withContext(Dispatchers.IO) {
        val url = MdbListLogic.url(MdbListLogic.Request("imdb", "movie", "tt0111161"), rawKey) ?: return@withContext null
        try {
            Net.base.newCall(Request.Builder().url(url).header("User-Agent", "IPVIO Stream/" + BuildConfig.VERSION_NAME).build()).execute().use { r ->
                when (MdbListLogic.outcome(r.code)) {
                    MdbListLogic.Outcome.OK, MdbListLogic.Outcome.NO_DATA -> null
                    MdbListLogic.Outcome.KEY_REJECTED -> "Schlüssel ungültig"
                    else -> "Fehler ${r.code}"
                }
            }
        } catch (e: Exception) {
            "Keine Verbindung zum Server."
        }
    }

    /** Ratings of a title (all sources MDBList returned; filter with [MdbListLogic.shown]). Empty on any failure. */
    suspend fun ratings(c: Context, imdbId: String?, tmdbId: Int?, isTv: Boolean): List<MdbListLogic.Rating> = withContext(Dispatchers.IO) {
        try {
            init(c)
            if (!hasKey) return@withContext emptyList()
            val req = MdbListLogic.request(imdbId, tmdbId, isTv) ?: return@withContext emptyList()
            val name = MdbListLogic.cacheName(req)
            val now = System.currentTimeMillis()
            val file = File(cacheDir(c), name)
            val cached = mem[name] ?: runCatching { if (file.isFile) MdbListLogic.decode(file.readText()) else null }.getOrNull()
            if (cached != null && MdbListLogic.fresh(cached, now)) { mem[name] = cached; return@withContext cached.ratings }
            if (now < pausedUntil) return@withContext emptyList()
            val url = MdbListLogic.url(req, loadKey(c)) ?: return@withContext emptyList()
            val (code, body) = Net.base.newCall(Request.Builder().url(url).header("User-Agent", "IPVIO Stream/" + BuildConfig.VERSION_NAME).build())
                .execute().use { r -> r.code to (if (r.isSuccessful) r.body?.string().orEmpty() else "") }
            val outcome = MdbListLogic.outcome(code)
            val parsed = if (outcome == MdbListLogic.Outcome.OK) MdbListLogic.parse(body) else null
            if (parsed == null) {
                Diag.note("MDBList: HTTP $code, no ratings")
                if (MdbListLogic.pausesAll(outcome)) pausedUntil = now + MdbListLogic.NEGATIVE_MS
            }
            // Success for 7 days, failure only as a short negative entry (1 hour)
            val entry = MdbListLogic.CacheEntry(now, parsed != null, parsed.orEmpty())
            mem[name] = entry
            runCatching { cacheDir(c).mkdirs(); file.writeText(MdbListLogic.encode(entry)) }
            entry.ratings
        } catch (e: Exception) {
            // No network: no cache entry, the next opening asks again
            emptyList()
        }
    }
}
