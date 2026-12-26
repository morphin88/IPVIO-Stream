package com.ipvio.stream

/**
 * T-370 (issue #437): order of the language versions of a movie on the detail page. No Android imports, covered by JVM tests.
 *
 * The language of a version is the audio language its provider tagged (see [LangTagLogic]); the app cannot know the subtitle
 * languages of a stream without opening it. So the subtitle language only decides the order: versions in an audio language
 * first, then versions in a subtitle language, then the rest. Nothing here changes which version search or the lists show.
 */
object SubtitleVersionLogic {
    private const val SUB_BASE = 100
    private const val REST = 1000

    /** Position of [lang] in the order: audio languages, then subtitle languages, then the rest. */
    fun rank(lang: String, audio: List<String>, subs: List<String>): Int {
        val a = audio.indexOf(lang)
        if (a >= 0) return a
        val s = subs.indexOf(lang)
        return if (s >= 0) SUB_BASE + s else REST
    }

    /** [list] ordered by [rank] of its language; entries of one rank keep their order (stable). */
    fun <T> order(list: List<T>, lang: (T) -> String, audio: List<String>, subs: List<String>): List<T> =
        if (subs.isEmpty()) list else list.sortedBy { rank(lang(it), audio, subs) }

    /**
     * Language Play starts when no source was chosen: null keeps the shown version. The shown language [shown] in an audio
     * language keeps it. Otherwise the first audio language that has a version (T-356), else the first subtitle language
     * that has one (T-370), else null.
     */
    fun playLang(shown: String, versions: List<String>, audio: List<String>, subs: List<String>): String? {
        if (shown in audio) return null
        audio.firstOrNull { it in versions }?.let { return it }
        if (shown in subs) return null
        return subs.firstOrNull { it in versions }
    }
}
