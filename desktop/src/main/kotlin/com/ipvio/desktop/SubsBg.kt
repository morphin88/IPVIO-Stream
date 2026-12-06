package com.ipvio.desktop

import org.json.JSONObject

/**
 * subsbg.com as a source of Bulgarian subtitles. The site publishes its whole catalog as one JSON document
 * (`api.php?action=catalog`: titles with `title`, `bg`, `year`, `type` "movie"/"tv", and `releases` with `season`,
 * `episode`, `language`, `published`, `demo`, `downloads` and a `url`); a release URL returns a plain SRT file (no archive,
 * no sign-in). This object only reads that JSON; the download is in [BgSubtitles].
 */
object SubsBgLogic {
    const val BASE = "https://subsbg.com/"
    const val CATALOG = BASE + "api.php?action=catalog"

    /** Letters and digits only, lower case, a leading "the" dropped: "The Man with the Bag" and "man with the bag" match. */
    fun norm(s: String): String {
        val t = s.lowercase().replace(Regex("[^\\p{L}\\p{Nd}]+"), " ").trim().removePrefix("the ").replace(" ", "")
        return t
    }

    /**
     * The address of the best subtitle for [titles] (cleaned title candidates, the first that matches wins).
     * [season] > 0 = an episode of a series, otherwise a movie. A year that differs by more than one rejects an entry.
     * Null = nothing found.
     */
    fun find(catalogJson: String, titles: List<String>, year: Int?, season: Int, episode: Int): String? {
        val all = runCatching { JSONObject(catalogJson).getJSONArray("titles") }.getOrNull() ?: return null
        val wantTv = season > 0
        for (t in titles) {
            val n = norm(t)
            if (n.isEmpty()) continue
            var best: Pair<Int, String>? = null   // downloads to url
            for (i in 0 until all.length()) {
                val e = all.optJSONObject(i) ?: continue
                if ((e.optString("type") == "tv") != wantTv) continue
                if (norm(e.optString("title")) != n && norm(e.optString("bg")) != n) continue
                val y = e.optInt("year", 0)
                if (year != null && y != 0 && kotlin.math.abs(y - year) > 1) continue
                val rel = e.optJSONArray("releases") ?: continue
                for (j in 0 until rel.length()) {
                    val r = rel.optJSONObject(j) ?: continue
                    if (!r.optBoolean("published", true) || r.optBoolean("demo", false)) continue
                    if (r.optString("language", "bg") != "bg") continue
                    if (wantTv && (r.optInt("season") != season || r.optInt("episode") != episode)) continue
                    val url = r.optString("url")
                    if (url.isEmpty()) continue
                    val d = r.optInt("downloads", 0)
                    if (best == null || d > best.first) best = d to url
                }
            }
            if (best != null) return BASE + best.second.removePrefix("/")
        }
        return null
    }
}
