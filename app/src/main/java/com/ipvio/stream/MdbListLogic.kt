package com.ipvio.stream

import org.json.JSONObject
import java.util.Locale

/**
 * T-211 phase A: pure logic for the MDBList ratings on the detail screen (no Android imports, tested by MdbListLogicTest).
 *
 * API: `GET https://api.mdblist.com/{provider}/{type}/{id}/?apikey=KEY` with provider `imdb` or `tmdb` and type
 * `movie` or `show` (source: the API's OpenAPI schema at https://api.mdblist.com/schema/?format=json).
 * The schema names the rating sources (imdb, tmdb, mdblist, tomatoes, popcorn, metacritic, trakt, letterboxd) but does not
 * describe the fields of one rating object. The parser reads `source` and `value`: **unverified**, see
 * docs/tasks/T-211-mdblist-integration.md.
 */
object MdbListLogic {
    const val API_URL = "https://api.mdblist.com"

    /** A title with ratings is asked again after 7 days. */
    const val CACHE_MS = 7L * 24 * 60 * 60 * 1000
    /** A failed answer (no data, wrong key, limit, server error) is remembered for 1 hour only. */
    const val NEGATIVE_MS = 60L * 60 * 1000

    /** File name prefix of the cache entries (own prefix, no existing file uses it). */
    const val FILE_PREFIX = "mdbl_"

    /**
     * Sources shown on the detail screen, in this order, with their English label (brand names, not translated).
     * IMDb and Rotten Tomatoes (critics and audience) are left out on purpose: OMDb already shows them (decision 2 of
     * phase A). TMDB is left out because the app shows the TMDB rating itself. Unknown sources are ignored.
     */
    val SHOWN: List<Pair<String, String>> = listOf(
        "metacritic" to "Metacritic",
        "letterboxd" to "Letterboxd",
        "trakt" to "Trakt",
        "rogerebert" to "Roger Ebert",
        "myanimelist" to "MyAnimeList",
    )

    /** Sources that OMDb (or TMDB) already shows; never shown from MDBList. */
    val HIDDEN: Set<String> = setOf("imdb", "tomatoes", "popcorn", "tmdb")

    data class Rating(val source: String, val value: Double)

    data class Request(val provider: String, val type: String, val id: String)

    /** What a cache file holds: when it was written, whether the call worked, and the ratings (empty when it failed). */
    data class CacheEntry(val savedAtMs: Long, val ok: Boolean, val ratings: List<Rating>)

    enum class Outcome { OK, NO_DATA, KEY_REJECTED, LIMIT, SERVER_ERROR }

    /** Letters and digits only, at most 64 characters (a key must never put other characters into the address). */
    fun cleanKey(s: String): String = s.trim().filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.take(64)

    private val IMDB_ID = Regex("^tt\\d{5,10}$")

    /** Which ID to ask for: the IMDb ID first, then the TMDB ID. null = the title has no usable ID. */
    fun request(imdbId: String?, tmdbId: Int?, isTv: Boolean): Request? {
        val type = if (isTv) "show" else "movie"
        val imdb = imdbId?.trim()
        if (imdb != null && IMDB_ID.matches(imdb)) return Request("imdb", type, imdb)
        if (tmdbId != null && tmdbId > 0) return Request("tmdb", type, tmdbId.toString())
        return null
    }

    /** Request address, or null without a key. The key is cleaned again here. */
    fun url(r: Request, key: String): String? {
        val k = cleanKey(key)
        if (k.isEmpty()) return null
        return "$API_URL/${r.provider}/${r.type}/${r.id}/?apikey=$k"
    }

    /** Cache file name of a title, e.g. `mdbl_imdb_movie_tt0111161.txt`. */
    fun cacheName(r: Request): String = FILE_PREFIX + r.provider + "_" + r.type + "_" + r.id + ".txt"

    /** HTTP status to outcome. 404 = MDBList does not know the title. */
    fun outcome(code: Int): Outcome = when {
        code in 200..299 -> Outcome.OK
        code == 404 -> Outcome.NO_DATA
        code == 401 || code == 403 -> Outcome.KEY_REJECTED
        code == 429 -> Outcome.LIMIT
        else -> Outcome.SERVER_ERROR
    }

    /** Wrong key or limit reached: no more calls for this app run for [NEGATIVE_MS], so the daily quota is not used up. */
    fun pausesAll(o: Outcome): Boolean = o == Outcome.KEY_REJECTED || o == Outcome.LIMIT

    /**
     * Reads the `ratings` array. Returns null when the body is not a JSON object (then nothing is cached as success).
     * Items without a source or without a number value are skipped. Values outside 0..100 are skipped.
     */
    fun parse(body: String): List<Rating>? {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val arr = o.optJSONArray("ratings") ?: return emptyList()
        val out = ArrayList<Rating>(arr.length())
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val src = normSource(r.optString("source", ""))
            if (src.isEmpty()) continue
            val v = (r.opt("value") as? Number)?.toDouble() ?: continue
            if (v.isNaN() || v <= 0.0 || v > 100.0) continue
            out.add(Rating(src, v))
        }
        return out
    }

    private fun normSource(s: String): String = s.lowercase(Locale.ROOT).filter { it in 'a'..'z' }

    /** Only the sources in [SHOWN], in that order, without [HIDDEN] ones and without duplicates. */
    fun shown(ratings: List<Rating>): List<Rating> =
        SHOWN.mapNotNull { (src, _) -> if (src in HIDDEN) null else ratings.firstOrNull { it.source == src } }

    /** Value as text: Trakt is a percentage, whole numbers without decimals, the rest with one decimal. */
    fun format(r: Rating): String {
        val v = r.value
        val txt = if (v == Math.floor(v)) v.toLong().toString() else String.format(Locale.US, "%.1f", v)
        return if (r.source == "trakt") "$txt%" else txt
    }

    /** Label and value of each shown rating, in [SHOWN] order (T-240: drawn as chips in the rating row). */
    fun chips(ratings: List<Rating>): List<Pair<String, String>> =
        shown(ratings).map { r -> (SHOWN.first { it.first == r.source }.second) to format(r) }

    /** One line, e.g. "Metacritic 74 · Letterboxd 3.9 · Trakt 78%". Empty = show nothing. */
    fun line(ratings: List<Rating>): String =
        chips(ratings).joinToString(" · ") { (label, value) -> "$label $value" }

    // ---- Cache file ----

    fun encode(e: CacheEntry): String = buildString {
        append("v1\n").append(e.savedAtMs).append('\n').append(if (e.ok) "ok" else "fail").append('\n')
        for (r in e.ratings) append(r.source).append('\t').append(r.value).append('\n')
    }

    /** null = not a cache entry of this format (the caller then asks the API again). */
    fun decode(text: String): CacheEntry? {
        val lines = text.split('\n')
        if (lines.size < 3 || lines[0] != "v1") return null
        val at = lines[1].toLongOrNull() ?: return null
        val ok = when (lines[2]) { "ok" -> true; "fail" -> false; else -> return null }
        val ratings = lines.drop(3).mapNotNull { l ->
            val p = l.split('\t')
            if (p.size != 2) null else {
                val v = p[1].toDoubleOrNull()
                if (p[0].isEmpty() || v == null) null else Rating(p[0], v)
            }
        }
        return CacheEntry(at, ok, if (ok) ratings else emptyList())
    }

    /** True while the entry may be used: 7 days for a success, 1 hour for a failure. A time in the future is not fresh. */
    fun fresh(e: CacheEntry, nowMs: Long): Boolean {
        val age = nowMs - e.savedAtMs
        if (age < 0) return false
        return age < if (e.ok) CACHE_MS else NEGATIVE_MS
    }
}
