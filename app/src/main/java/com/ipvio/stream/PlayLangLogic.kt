package com.ipvio.stream

/**
 * T-530, T-633: the languages of a movie or series that the provider has in several languages: "Play" and a "Language" button
 * with a list on the detail page. Which languages, in which order, and what each one plays. Pure logic (no Android), covered by PlayLangLogicTest.
 */
object PlayLangLogic {
    /**
     * Languages of the list: [lead] first (the one "Play" starts), then the audio languages, the subtitle
     * languages and the rest in playlist order, untagged versions last. Empty with fewer than two: no "Language" button.
     */
    fun langs(found: List<String>, lead: String, audio: List<String>, subs: List<String>): List<String> {
        val l = found.filter { it.isNotBlank() && it != LangTagLogic.ADULT && !LangTagLogic.isPseudo(it) }.distinct()
        if (l.size < 2) return emptyList()
        return l.sortedWith(compareBy({ it != lead }, { it == LangTagLogic.UNKNOWN }, { SubtitleVersionLogic.rank(it, audio, subs) }))
    }

    /**
     * T-533: the original language of a movie ([tmdb]: `original_language` of TMDB) as a code of [LangTagLogic], when the
     * switch is [on] and a version has it ([versions]). Null: the order stays as without the switch.
     */
    fun original(on: Boolean, tmdb: String?, versions: List<String>): String? {
        if (!on) return null
        val code = tmdb?.trim()?.lowercase() ?: return null
        return (TMDB_CODES[code] ?: code).takeIf { it in versions }
    }

    /** TMDB codes that differ from the ones of [LangTagLogic]: Cantonese, Norwegian. */
    private val TMDB_CODES = mapOf("cn" to "zh", "no" to "nb", "nn" to "nb")

    /**
     * T-633: "Automatic" leads the list of a series whose languages are sources of each episode ([sourceLangs] > 1) once a
     * language or source is remembered. It forgets that choice.
     */
    fun offersAutomatic(series: Boolean, sourceLangs: Int, lang: String?, label: String?): Boolean =
        series && sourceLangs > 1 && (lang != null || label != null)

    /** T-633: text of the main button ([play], translated) with the language, but without "Untagged": that says nothing there. */
    fun mainLabel(play: String, lang: String, name: String): String = if (lang == LangTagLogic.UNKNOWN) play else "$play · $name"

    /**
     * What [lang] plays: the source chosen by hand ([label]) or a source in the chosen quality ([quality]) when
     * this language has it, otherwise the best one for the device ([cap]). Broken sources only when there is no other.
     */
    fun best(vars: List<Variant>, lang: String, quality: String?, label: String?, cap: Int, dead: (String) -> Boolean): Variant? {
        val all = vars.filter { it.lang == lang }
        val c = all.filterNot { dead(it.url) }.ifEmpty { all }
        if (c.isEmpty()) return null
        return (if (label != null) c.firstOrNull { it.label == label } else null)
            ?: (if (quality != null) c.firstOrNull { it.quality == quality } else null)
            ?: c[QualityLogic.order(c.map { it.quality }, cap).first()]
    }

    /**
     * Language code of an episode's source. M3U lists put the same episode of several languages into one series; its source
     * then has the tag of the title ("DE", kept as written) or only the category in its label ("HD · DE | SERIEN").
     */
    fun sourceLang(v: Variant): String = v.lang?.let { LangTagLogic.detect(it) } ?: LangTagLogic.of(v.label, "", false)

    /**
     * What is remembered for a series when [lang] is picked: the language tag of its sources, or, without a
     * tag, the label of the best one. Null when no source has the language.
     */
    fun seriesChoice(vars: List<Variant>, lang: String, quality: String?, cap: Int): Pair<String?, String?>? {
        val v = best(vars.map { it.copy(lang = sourceLang(it)) }, lang, quality, null, cap) { false } ?: return null
        val tag = vars.first { it.url == v.url }.lang
        return if (tag != null) tag to null else null to v.label
    }

    /**
     * Address a movie resumes with: [stored] (played last) when it is still a source in another language than the title's
     * own ([itemLang]), otherwise [itemUrl], for which the quality is chosen as always.
     */
    fun resumeUrl(itemUrl: String, itemLang: String, stored: String, sources: List<Variant>): String =
        if (stored != itemUrl && sources.any { it.url == stored && it.lang != itemLang }) stored else itemUrl

    /** Index of the episode [wanted] (season to number), or -1. */
    fun episodeIndex(episodes: List<Pair<Int, Int>>, wanted: Pair<Int, Int>?): Int = if (wanted == null) -1 else episodes.indexOf(wanted)

    /**
     * A series can be one entry per language. Picking its language opens the page of that version, which then plays by itself:
     * [episode] at [posMs] when the version has it, otherwise what its own Play button does.
     */
    data class Request(val id: String, val lang: String, val episode: Pair<Int, Int>?, val posMs: Long, val at: Long)

    /** The episodes of the version may still have to load; after this the page no longer starts by itself. */
    const val REQUEST_TTL_MS = 60_000L

    fun answers(r: Request?, id: String, lang: String, now: Long): Boolean =
        r != null && r.id == id && r.lang == lang && now - r.at in 0..REQUEST_TTL_MS
}

/** T-530: the pending [PlayLangLogic.Request] between the two pages (main thread). */
object PlayLangRequest {
    private var pending: PlayLangLogic.Request? = null

    fun ask(item: Item, episode: Pair<Int, Int>?, posMs: Long, now: Long) {
        pending = PlayLangLogic.Request(item.id, item.lang, episode, posMs, now)
    }

    /** The request for the page of [item], once. */
    fun take(item: Item, now: Long): PlayLangLogic.Request? =
        pending?.takeIf { PlayLangLogic.answers(it, item.id, item.lang, now) }?.also { pending = null }
}
