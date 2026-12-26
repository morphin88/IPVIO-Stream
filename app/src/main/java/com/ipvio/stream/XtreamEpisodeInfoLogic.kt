package com.ipvio.stream

/** T-387: what the provider itself says about an episode (get_series_info); every part can be missing. */
data class EpInfo(
    val title: String? = null, val plot: String? = null, val image: String? = null,
    val minutes: Int? = null, val air: String? = null, val rating: Double? = null
)

/**
 * T-387 (#373): episode title, description, image, length, date and rating from an Xtream provider. The series page shows them
 * where TMDB has nothing, for example for a series without a TMDB match. Pure Kotlin, no Android imports.
 */
object XtreamEpisodeInfoLogic {
    /** Fields read from the episode itself, on top of [XtreamFieldsLogic]. */
    private val OWN = setOf("title", "plot")
    /** Fields read from the episode's "info" object; they arrive with the prefix [PRE]. */
    private val INFO = setOf(
        "movie_image", "cover_big", "plot", "overview", "description", "duration_secs", "duration",
        "releasedate", "release_date", "releaseDate", "air_date", "rating"
    )
    const val PRE = "info."
    private const val MAX_TITLE = 200
    private const val MAX_PLOT = 2_000

    fun wanted(key: String): Boolean = key in OWN
    fun wantedInfo(key: String): Boolean = key in INFO

    /** "Show S01E05", "Show - 1x05" at the start of a title; what follows is the episode's own name. */
    private val MARK = Regex("""^.*?\b(?:S\d{1,2}\s*[._-]?\s*E\d{1,4}|\d{1,2}x\d{1,4})\b[\s\-–—:|._]*""", RegexOption.IGNORE_CASE)

    private fun text(s: String?, max: Int): String? =
        s?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", true) && !it.equals("n/a", true) }?.take(max)

    /** The episode's own name: without the series name and the season and episode mark; null = nothing is left. */
    fun title(raw: String?): String? = text(raw?.let { MARK.replaceFirst(it, "") }, MAX_TITLE)

    /** Length in minutes from "duration_secs", else from "HH:MM:SS"; null = unknown. */
    fun minutes(secs: String?, duration: String?): Int? {
        val s = secs?.trim()?.toDoubleOrNull()?.toLong()?.takeIf { it > 0 } ?: run {
            val p = duration?.trim()?.split(':')?.map { it.toLongOrNull() ?: return null } ?: return null
            if (p.size != 3) return null
            p[0] * 3600 + p[1] * 60 + p[2]
        }
        return ((s + 30) / 60).takeIf { it in 1..1440 }?.toInt()
    }

    /** [f] = the episode's fields as [XtreamApi] reads them; null = the provider says nothing about it. */
    fun of(f: Map<String, String>): EpInfo? {
        fun i(vararg k: String, max: Int) = k.firstNotNullOfOrNull { text(f[PRE + it], max) }
        val info = EpInfo(
            title = title(f["title"]),
            plot = i("plot", "overview", "description", max = MAX_PLOT) ?: text(f["plot"], MAX_PLOT),
            image = i("movie_image", "cover_big", max = MAX_PLOT)?.takeIf { it.startsWith("http://") || it.startsWith("https://") },
            minutes = minutes(f[PRE + "duration_secs"], f[PRE + "duration"]),
            air = i("releasedate", "release_date", "releaseDate", "air_date", max = 10)?.takeIf { DATE.matches(it) },
            rating = f[PRE + "rating"]?.trim()?.toDoubleOrNull()?.takeIf { it > 0 && it <= 10 }
        )
        return info.takeIf { it != EpInfo() }
    }

    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")

    /** Some providers put the series name in every episode title: a title that all episodes share says nothing and is dropped. */
    fun dropSharedTitle(eps: List<Episode>): List<Episode> {
        val t = eps.firstOrNull()?.info?.title ?: return eps
        if (eps.size < 2 || eps.any { it.info?.title != t }) return eps
        return eps.map { e -> e.copy(info = e.info?.copy(title = null)?.takeIf { it != EpInfo() }) }
    }

    /** TMDB's [em] with the gaps filled from the provider's [info]; null = neither knows anything. */
    fun fill(em: EpMeta?, info: EpInfo?, num: Int): EpMeta? {
        if (info == null) return em
        val m = em ?: EpMeta(num, null, null, null, null, null, null, null)
        return m.copy(
            name = m.name ?: info.title, overview = m.overview?.ifBlank { null } ?: info.plot, still = m.still ?: info.image,
            rating = m.rating ?: info.rating, runtime = m.runtime?.takeIf { it > 0 } ?: info.minutes, air = m.air ?: info.air
        )
    }
}
