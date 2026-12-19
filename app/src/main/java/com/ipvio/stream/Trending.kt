package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import okhttp3.Request
import org.json.JSONObject

object Trending {
    private val client = Net.base
    @Volatile private var cache: Set<String>? = null
    /** T-285e: when [cache] was fetched (0 = never) */
    @Volatile private var savedAt = 0L
    private const val FILE = "trending_v1.txt"

    fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    /**
     * T-285e: reads the stored trending list (launch thread, before the first screen), so the home page has it at its first
     * frame. A list older than [TrendingLogic.MAX_AGE_MS] or a damaged file is not used.
     */
    @Synchronized fun loadStored(c: Context) {
        if (cache != null) return
        runCatching {
            val f = File(c.filesDir, FILE)
            if (!f.exists()) return
            val d = TrendingLogic.decode(f.readText()) ?: return
            if (TrendingLogic.usable(d.first, System.currentTimeMillis())) { savedAt = d.first; cache = d.second }
        }
    }

    private val refreshClaimed = java.util.concurrent.atomic.AtomicBoolean(false)

    /** T-285e: the list in memory without waiting (empty without a TMDB key or before anything was stored or fetched). */
    fun known(): Set<String> = if (MetaRepo.enabled()) cache ?: emptySet() else emptySet()

    /**
     * T-285e: true once per app process when the list in memory is old and should be fetched again in the background, for the
     * next start (one try per process, also when it fails).
     */
    fun claimRefresh(): Boolean = MetaRepo.enabled() && cache != null &&
        TrendingLogic.needsRefresh(savedAt, System.currentTimeMillis()) && refreshClaimed.compareAndSet(false, true)

    /**
     * The trending titles: the list in memory or on the device at once; only when there is none, fetched from TMDB (and
     * stored). The same set object is returned each time, so the screens do not rebuild for an unchanged list.
     */
    suspend fun titles(c: Context): Set<String> {
        if (!MetaRepo.enabled()) return emptySet()
        cache ?: withContext(Dispatchers.IO) { loadStored(c) }
        cache?.let { return it }
        fetch(c, adopt = true)
        return cache ?: emptySet()
    }

    /** T-285e: fetches the list again and stores it for the next start; the running session keeps the list it has. */
    suspend fun refresh(c: Context) {
        if (MetaRepo.enabled()) fetch(c, adopt = false)
    }

    /**
     * The six requests (movies and series, three pages each). Stored on the device only when all six answered (a page with
     * fewer or no results counts); [adopt] = the result becomes the list in memory (also a partial one, then not stored).
     */
    private suspend fun fetch(c: Context, adopt: Boolean) {
        val out = HashSet<String>()
        var ok = 0
        withContext(Dispatchers.IO) {
            for (type in listOf("movie", "tv")) for (page in 1..3) {
                try {
                    val url = "https://api.themoviedb.org/3/trending/$type/week?api_key=${Config.TMDB_KEY}&language=de-DE&page=$page"
                    val body = client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                        if (r.isSuccessful) r.body?.string() else null
                    } ?: continue
                    val a = JSONObject(body).optJSONArray("results") ?: continue
                    ok++
                    for (x in 0 until a.length()) {
                        val o = a.getJSONObject(x)
                        for (k in listOf("title", "name", "original_title", "original_name")) {
                            val t = o.optString(k)
                            if (t.isNotBlank()) out.add(norm(t))
                        }
                    }
                } catch (e: Exception) {
                }
            }
        }
        if (out.isEmpty()) return
        val now = System.currentTimeMillis()
        if (adopt) synchronized(this) { if (cache == null) { savedAt = now; cache = out } }
        if (ok == 6) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(c.filesDir, FILE)
                    val t = File(c.filesDir, "$FILE.tmp")
                    t.writeText(TrendingLogic.encode(now, out))
                    if (!t.renameTo(f)) { f.delete(); t.renameTo(f) }
                }
            }
        }
    }
}
