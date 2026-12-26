package com.ipvio.stream

import org.json.JSONObject
import java.net.URLEncoder
import java.util.zip.ZipInputStream

/**
 * Online subtitle search (like Kodi): OpenSubtitles.com and SubDL. Without Android, testable; the requests are in
 * [SubSearch]. Both services need the user's own key (Settings > API keys); no key is shipped with the app.
 *
 * Search order: TMDB ID (exact, also for episodes via season/episode), otherwise the cleaned title and year.
 */
object SubSearchLogic {
    const val OS = "OpenSubtitles"
    const val SD = "SubDL"
    const val OS_API = "https://api.opensubtitles.com/api/v1"
    const val SD_API = "https://api.subdl.com/api/v1/subtitles"
    const val SD_DL = "https://dl.subdl.com"
    /** OpenSubtitles requires an app name with version in the User-Agent. */
    const val UA = "IPVIO v1.2"

    /** What is searched: TMDB ID (0 = unknown) or title/year; [season]/[episode] > 0 for an episode. */
    data class Query(val title: String, val year: Int?, val tmdbId: Int, val season: Int, val episode: Int, val langs: List<String>,
                 /** Title as given by the player, for release words such as "2160p" or "WEB-DL" ([releaseWords]). */
                 val release: String = "") {
        val isEpisode get() = season > 0 && episode > 0
    }

    /**
     * One hit. [ref] = OpenSubtitles file ID, SubDL download path (without key) or subsunacs.net / subs.sab.bz path.
     * [pack] = season pack. [fps] = frame rate named by the site (0.0 = unknown), needed for frame-based MicroDVD files.
     */
    data class Hit(
        val provider: String, val ref: String, val lang: String, val release: String,
        val hi: Boolean, val downloads: Int, val format: String, val pack: Boolean = false, val fps: Double = 0.0
    )

    /** API keys may contain letters, digits, "_" and "-" (SubDL: "subdl_…"), never characters that change an address. */
    fun cleanKey(s: String): String = s.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)

    private val YEAR = Regex("""\((19|20)\d{2}\)|\b(19|20)\d{2}\b""")
    private val SE = Regex("""(?i)\s*S\d{1,3}\s*E\d{1,4}.*$""")
    private val PREFIX = Regex("""^\s*[A-Z]{2,3}\s*[|:\-]\s+""")
    private val TAGS = Regex("""(?i)\[[^]]*]|\b(4k|uhd|fhd|hd|sd|1080p|720p|2160p|multi|sub|dubbed)\b""")

    /** Query from the player's title ("EN - Inception (2010)", "Show S01E02"). [uiLang] = app language as fallback. */
    fun query(title: String, tmdbId: Int, season: Int, episode: Int, subLang: String, uiLang: String): Query =
        query(title, tmdbId, season, episode, langs(subLang, uiLang))

    /** T-238: query with the wanted languages already chosen ([SubLangLogic.searchLangs]). */
    fun query(title: String, tmdbId: Int, season: Int, episode: Int, wanted: List<String>): Query {
        val year = YEAR.find(title)?.value?.filter(Char::isDigit)?.toIntOrNull()
        var t = SE.replace(title, "")
        t = PREFIX.replace(t, "")
        t = YEAR.replace(t, " ")
        t = RELEASE_WORDS.replace(t, " ")
        t = TAGS.replace(t, " ").replace(Regex("""[._]+"""), " ").replace(Regex("""\s+"""), " ").trim(' ', '-', '|', ':')
        return Query(t, year, tmdbId, season, episode, wanted, title)
    }

    private val RELEASE_WORDS = Regex("""(?i)\b(2160p|1080p|720p|480p|4k|uhd|blu-?ray|bdrip|brrip|web-?dl|web-?rip|hdtv|dvdrip|remux|hdr|x265|hevc|x264|h\.?264)\b""")

    /** Release words of a title or release name, normalized ("WEB-DL" = "webdl", "4K" = "2160p", "HEVC" = "x265"). */
    fun releaseWords(s: String): Set<String> = RELEASE_WORDS.findAll(s).map {
        when (val w = it.value.lowercase().replace("-", "").replace(".", "")) {
            "4k", "uhd" -> "2160p"; "hevc" -> "x265"; "h264" -> "x264"; "bluray", "bdrip", "brrip" -> "bluray"; "webrip" -> "webdl"; else -> w
        }
    }.toSet()

    /** How many release words of the hit also appear in the player's title (more = better match). */
    fun releaseMatch(hit: Hit, q: Query): Int = releaseWords(hit.release).intersect(releaseWords(q.release)).size

    /** Text of the search field in the player (issue #557): title, then "S01E02" for an episode or "(2010)" for a movie. */
    fun editText(q: Query): String = (q.title + when {
        q.isEpisode -> " S%02dE%02d".format(java.util.Locale.ROOT, q.season, q.episode)
        q.year != null -> " (${q.year})"
        else -> ""
    }).trim()

    /** "S01E02" or "1x02" as a word of its own ("4x4" is a title, not an episode). */
    private val TYPED_SE = Regex("""(?i)(?<![\p{L}\p{N}])(?:S(\d{1,3})\s*E(\d{1,4})|(\d{1,2})x(\d{2,3}))(?![\p{L}\p{N}])""")
    /** Only a year in brackets is a year here: "1917" or "Blade Runner 2049" are titles. */
    private val TYPED_YEAR = Regex("""\(((?:19|20)\d{2})\)""")

    /**
     * Search for the text the user typed (issue #557). What is in the field is what is searched: with an episode tag that
     * episode, without one a movie. The TMDB ID of [base] stays only while title and year are unchanged (then just the
     * episode was corrected); another name is searched by name. An empty field gives [base] again.
     */
    fun typed(text: String, base: Query): Query {
        if (text.isBlank()) return base
        val tag = TYPED_SE.find(text)
        val season = tag?.let { it.groupValues[1].ifEmpty { it.groupValues[3] }.toInt() } ?: 0
        val episode = tag?.let { it.groupValues[2].ifEmpty { it.groupValues[4] }.toInt() } ?: 0
        // Words after the tag are mostly the episode's own name, which the services do not search for
        var t = if (tag == null) text else text.substring(0, tag.range.first).ifBlank { text.removeRange(tag.range) }
        val year = TYPED_YEAR.find(t)?.groupValues?.get(1)?.toInt()
        t = TYPED_YEAR.replace(t, " ").replace(Regex("""[._]+"""), " ").replace(Regex("""\s+"""), " ").trim(' ', '-', '|', ':')
        if (t.isEmpty()) return base.copy(season = season, episode = episode)
        // An episode has no year in the field, so a missing one is not a change there
        val same = t.equals(base.title, ignoreCase = true) && (year == base.year || (year == null && base.isEpisode))
        return Query(t, if (same) base.year else year, if (same) base.tmdbId else 0, season, episode, base.langs)
    }

    /** Wanted languages: subtitle setting, then app language, then English. ISO 639-1, lowercase, no duplicates. */
    fun langs(subLang: String, uiLang: String): List<String> =
        listOf(subLang, uiLang, "en").map { it.trim().lowercase().take(2) }.filter { it.length == 2 && it.all(Char::isLetter) }.distinct()

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /**
     * Languages for OpenSubtitles (issue #208). OpenSubtitles lists Portugal and Brazil as "pt-pt" and "pt-br"; "pt" probably
     * means Portugal only (from third-party reports, **not confirmed** against the API). With [regional] "pt" asks for both;
     * the caller falls back to the plain codes ([regional] = false) when that finds nothing. Other codes are unchanged.
     */
    fun osLanguages(langs: List<String>, regional: Boolean = true): String =
        langs.flatMap { if (regional && it == "pt") listOf("pt-br", "pt-pt") else listOf(it) }.distinct().joinToString(",")

    /**
     * Search address of OpenSubtitles. The parameters must be sorted alphabetically and lowercase, otherwise the
     * service answers with a redirect (and drops the key).
     */
    fun osSearchUrl(q: Query, regional: Boolean = true): String {
        val p = sortedMapOf<String, String>()
        p["languages"] = osLanguages(q.langs, regional)
        if (q.tmdbId > 0) p[if (q.isEpisode) "parent_tmdb_id" else "tmdb_id"] = q.tmdbId.toString()
        else {
            p["query"] = words(q.title).joinToString(" ")
            if (q.year != null && !q.isEpisode) p["year"] = q.year.toString()
        }
        if (q.isEpisode) { p["season_number"] = q.season.toString(); p["episode_number"] = q.episode.toString() }
        return "$OS_API/subtitles?" + p.entries.joinToString("&") { it.key + "=" + enc(it.value) }
    }

    /**
     * SubDL language codes for the wanted ISO 639-1 [langs]. SubDL lists Portuguese twice: "PT" (Portugal) and
     * "BR_PT" (Brazil), so "pt" asks for both. [sdLang] maps both answers back to "pt". Other codes are only uppercased.
     */
    fun sdLanguages(langs: List<String>): String =
        langs.flatMap { if (it == "pt") listOf("PT", "BR_PT") else listOf(it.uppercase()) }.distinct().joinToString(",")

    fun sdSearchUrl(q: Query, key: String): String {
        val sb = StringBuilder(SD_API).append("?api_key=").append(enc(cleanKey(key)))
        if (q.tmdbId > 0) sb.append("&tmdb_id=").append(q.tmdbId) else {
            sb.append("&film_name=").append(enc(q.title))
            if (q.year != null && !q.isEpisode) sb.append("&year=").append(q.year)
        }
        sb.append("&type=").append(if (q.isEpisode) "tv" else "movie")
        if (q.isEpisode) sb.append("&season_number=").append(q.season).append("&episode_number=").append(q.episode)
        sb.append("&languages=").append(enc(sdLanguages(q.langs))).append("&subs_per_page=30")
        return sb.toString()
    }

    fun osHits(body: String): List<Hit> {
        val a = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: return emptyList()
        val out = ArrayList<Hit>()
        for (i in 0 until a.length()) {
            val at = a.optJSONObject(i)?.optJSONObject("attributes") ?: continue
            val files = at.optJSONArray("files") ?: continue
            if (files.length() != 1) continue // multi-CD subtitles do not fit one stream
            val f = files.optJSONObject(0) ?: continue
            val id = f.opt("file_id")?.toString()?.takeIf { it.isNotBlank() && it.all(Char::isDigit) } ?: continue
            val lang = at.optString("language").lowercase().take(5)
            if (at.optBoolean("machine_translated") || at.optBoolean("ai_translated")) continue
            out.add(Hit(OS, id, lang, at.optString("release").ifBlank { f.optString("file_name") }.trim(), at.optBoolean("hearing_impaired"), at.optInt("download_count"), "srt"))
        }
        return out
    }

    fun sdHits(body: String, q: Query): List<Hit> = sdParse(body, q).hits

    /**
     * Parsed SubDL answer. [raw] = subtitles in the answer before any filter, [error] = the service's own error text
     * ("status": false), already shortened and safe to show; null if the answer was fine.
     */
    data class SdParse(val hits: List<Hit>, val raw: Int, val error: String?)

    fun sdParse(body: String, q: Query): SdParse {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return SdParse(emptyList(), 0, "Antwort ungültig")
        if (!o.optBoolean("status")) return SdParse(emptyList(), 0, sdErrorText(o) ?: "Nichts gefunden")
        val a = o.optJSONArray("subtitles") ?: return SdParse(emptyList(), 0, null)
        val out = ArrayList<Hit>()
        for (i in 0 until a.length()) {
            val s = a.optJSONObject(i) ?: continue
            val path = sdPath(s.optString("url")) ?: continue
            val release = s.optString("release_name").trim()
            val pack = if (q.isEpisode) sdEpisode(s, release, q) ?: continue else false
            out.add(Hit(SD, path, sdLang(s), release, s.optBoolean("hi"), 0, "zip", pack))
        }
        return SdParse(out, a.length(), null)
    }

    /**
     * Does SubDL subtitle [s] cover the wanted episode? false = exactly this episode, true = a pack that contains it
     * ([fromZip] picks the episode file later), null = another episode or season. SubDL often leaves "episode"
     * empty or gives a range ("episode_from"/"episode_end"), so the release name decides when the fields are missing.
     */
    fun sdEpisode(s: JSONObject, release: String, q: Query): Boolean? {
        val season = s.optInt("season", 0)
        if (season > 0 && season != q.season) return null
        val ep = s.optInt("episode", 0)
        if (ep > 0 && !s.optBoolean("full_season")) return if (ep == q.episode) false else null
        val from = s.optInt("episode_from", 0)
        val end = s.optInt("episode_end", 0)
        if (from > 0 && end >= from) return if (q.episode in from..end) (from != end) else null
        val tag = TAG_SE.find(release)
        if (tag != null) {
            val ts = tag.groupValues[1].toInt()
            val te = tag.groupValues[2].toInt()
            return if (ts == q.season && te == q.episode) false else null
        }
        // No episode in fields or name: a season pack (or unknown) – keep it, the ZIP is searched for the episode
        return true
    }

    private val TAG_SE = Regex("""(?i)\bS(\d{1,3})\s*E(\d{1,4})\b""")

    /**
     * Language code of a SubDL subtitle, ISO 639-1 lowercase. "language" is mostly a code ("EN"), sometimes with a
     * region ("BR_PT"); otherwise the English name in "lang" ("english", "brazillian portuguese") is used.
     */
    fun sdLang(s: JSONObject): String {
        val code = s.optString("language").trim().lowercase()
        val parts = code.split('_', '-').filter { it.length == 2 && it.all(Char::isLetter) }
        // "br_pt" (Brazilian Portuguese) → "pt"; "br" alone would read as Breton
        if (parts.size == 2 && parts[0] == "br") return parts[1]
        parts.firstOrNull { it in ISO }?.let { return it }
        return byName(s.optString("lang")) ?: code.take(5)
    }

    private val ISO by lazy { java.util.Locale.getISOLanguages().toSet() }

    private val NAMES by lazy {
        java.util.Locale.getISOLanguages().associateBy { java.util.Locale.forLanguageTag(it).getDisplayLanguage(java.util.Locale.ENGLISH).lowercase() }
    }

    /** "english" → "en", "brazillian portuguese" → "pt" (last word that is a language name). */
    private fun byName(name: String): String? {
        val n = name.trim().lowercase()
        if (n.isEmpty()) return null
        NAMES[n]?.let { return it }
        return n.split(Regex("""[^a-z]+""")).asReversed().firstNotNullOfOrNull { NAMES[it] }
    }

    /** Error text from a SubDL answer ("error" or "message"), at most 80 characters, never anything that looks like a key. */
    fun sdErrorText(o: JSONObject?): String? {
        val t = (o?.optString("error")?.ifBlank { null } ?: o?.optString("message")?.ifBlank { null })?.trim() ?: return null
        return t.replace(Regex("""(?i)subdl_[A-Za-z0-9_-]+|api_key=\S+"""), "…").replace(Regex("""\s+"""), " ").take(80)
    }

    /** Short reason for a failed SubDL request with HTTP [code]; uses the service's text from [body] where there is one. */
    fun sdHttpError(code: Int, body: String): String = when (code) {
        401, 403 -> "Schlüssel ungültig"
        429 -> "Zu viele Anfragen, bitte später erneut versuchen"
        in 500..599 -> "Server-Fehler $code"
        else -> sdErrorText(runCatching { JSONObject(body) }.getOrNull())?.let { "Fehler $code · $it" } ?: "Fehler $code"
    }

    /** "/subtitle/123-456.zip?api_key=…" → "/subtitle/123-456.zip" (the key never goes into lists or caches). */
    fun sdPath(url: String): String? {
        val p = url.substringBefore('?').trim()
        return p.takeIf { Regex("""^/subtitle/[A-Za-z0-9._-]+\.zip$""").matches(it) }
    }

    /**
     * Only wanted languages, best first: language order, release name fits the title ([q]), single episode before
     * season pack, not for the hard of
     * hearing unless [ccPref], more downloads, OpenSubtitles before SubDL.
     */
    fun rank(hits: List<Hit>, q: Query, ccPref: Boolean): List<Hit> {
        fun li(h: Hit) = q.langs.indexOf(h.lang.take(2))
        return hits.distinctBy { it.provider + it.ref }.filter { li(it) >= 0 }.sortedWith(
            compareBy<Hit>({ li(it) }, { if (fits(it.release, q)) 0 else 1 }, { -releaseMatch(it, q) }, { if (it.pack) 1 else 0 }, { if (FORCED.containsMatchIn(it.release)) 1 else 0 }, { if (it.hi == ccPref) 0 else 1 }, { -it.downloads }, { if (it.provider == OS) 0 else 1 })
        )
    }

    /** "Forced" tracks only cover foreign-language lines, so full subtitles come first. */
    private val FORCED = Regex("""(?i)forced""")

    private val EP_TAG = Regex("""(?i)\bS\d{1,3}\s*E\d{1,4}\b|\b\d{1,2}x\d{2}\b""")

    private fun words(s: String) = s.lowercase().split(Regex("""[^\p{L}\p{N}]+""")).filter { it.length >= 2 }

    /**
     * Release name fits the search: no episode tag for a movie, and at least half of the title words occur (services
     * sometimes return other titles, e.g. an episode of another series for a movie). Unknown title or release = fits.
     */
    fun fits(release: String, q: Query): Boolean {
        if (!q.isEpisode && EP_TAG.containsMatchIn(release)) return false
        val t = words(q.title)
        if (t.isEmpty() || release.isBlank()) return true
        val r = words(release).toSet()
        return t.count { it in r } * 2 >= t.size
    }

    /** MIME type for Media3 from the file name. */
    fun mime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "vtt" -> "text/vtt"
        "ass", "ssa" -> "text/x-ssa"
        else -> "application/x-subrip"
    }

    private val SUB_EXT = setOf("srt", "vtt", "ass", "ssa")

    /**
     * Subtitle file from a ZIP (SubDL), at most [max] bytes. Packs hold a whole season or several languages, so the file
     * named after the episode ([season]/[episode] > 0) and the language [lang] wins; otherwise the largest. null = none inside.
     */
    fun fromZip(bytes: ByteArray, season: Int = 0, episode: Int = 0, lang: String = "", max: Int = 4_000_000): Pair<String, ByteArray>? {
        val ep = if (season > 0 && episode > 0) Regex("""(?i)(?:s0*$season\W?e0*$episode|\b0*${season}x0*$episode)(?!\d)""") else null
        val tags = langTags(lang)
        val all = ArrayList<Pair<String, ByteArray>>()
        ZipInputStream(bytes.inputStream()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val name = e.name.substringAfterLast('/')
                if (e.isDirectory || name.substringAfterLast('.', "").lowercase() !in SUB_EXT) continue
                all.add(name to (readUpTo(z, max) ?: continue))
            }
        }
        fun score(n: String): Int {
            val words = n.lowercase().substringBeforeLast('.').split(Regex("""[^a-z]+""")).toSet()
            return (if (ep?.containsMatchIn(n) == true) 4 else 0) + (if (words.any { it in tags }) 2 else if (words.any { it in OTHER_LANG && it !in tags }) -2 else 0)
        }
        return all.maxWithOrNull(compareBy<Pair<String, ByteArray>>({ score(it.first) }, { it.second.size }))
    }

    /** Words that mark a language in file names ("…-por.srt", "….English.srt"). */
    private val OTHER_LANG = setOf(
        "ara", "ar", "por", "pt", "spa", "es", "fre", "fra", "fr", "ger", "deu", "de", "ita", "it", "rus", "ru", "tur", "tr",
        "chi", "zho", "jpn", "kor", "pol", "dut", "nld", "swe", "nor", "dan", "fin", "gre", "ell", "heb", "hun", "cze", "ces",
        "rum", "ron", "bul", "hrv", "srp", "bos", "eng", "en", "english", "portuguese", "spanish", "french", "german", "italian", "arabic"
    )

    private fun langTags(code: String): Set<String> {
        val c = code.take(2).lowercase()
        if (c.length != 2) return emptySet()
        val l = java.util.Locale.forLanguageTag(c)
        return setOfNotNull(c, runCatching { l.isO3Language }.getOrNull(), l.getDisplayLanguage(java.util.Locale.ENGLISH).lowercase().takeIf { it.isNotBlank() }) +
            (when (c) { "de" -> setOf("ger"); "fr" -> setOf("fre"); "nl" -> setOf("dut"); "zh" -> setOf("chi"); "cs" -> setOf("cze"); "ro" -> setOf("rum"); "el" -> setOf("gre"); else -> emptySet() })
    }

    /** Up to [max] bytes of the current entry; null if larger (readNBytes needs a newer Android). */
    private fun readUpTo(z: java.io.InputStream, max: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = z.read(buf)
            if (n < 0) return out.toByteArray()
            out.write(buf, 0, n)
            if (out.size() > max) return null
        }
    }

    /** Text of a subtitle file in UTF-8 (many .srt files are Windows-1252 / Latin-1). */
    fun toUtf8(data: ByteArray): ByteArray {
        val bom = data.size >= 3 && data[0] == 0xEF.toByte() && data[1] == 0xBB.toByte() && data[2] == 0xBF.toByte()
        if (bom) return data.copyOfRange(3, data.size)
        val dec = Charsets.UTF_8.newDecoder()
        return if (runCatching { dec.decode(java.nio.ByteBuffer.wrap(data)) }.isSuccess) data
        else String(data, charset("windows-1252")).toByteArray(Charsets.UTF_8)
    }

    /** Label in the list: "English · Release name". */
    fun label(h: Hit): String = langName(h.lang) + " · " + h.release.ifBlank { h.provider }

    /** Short download count for the list tag (#223): "950", "1.2k", "34k", "1.5M"; empty when the provider gave none (0). */
    fun downloadsShort(n: Int): String = when {
        n <= 0 -> ""
        n < 1000 -> n.toString()
        n < 10_000 -> "%d.%dk".format(n / 1000, n % 1000 / 100)
        n < 1_000_000 -> (n / 1000).toString() + "k"
        else -> "%d.%dM".format(n / 1_000_000, n % 1_000_000 / 100_000)
    }

    fun langName(code: String): String = java.util.Locale.forLanguageTag(code.take(2)).getDisplayLanguage(java.util.Locale.ENGLISH).ifBlank { code.uppercase() }
}
