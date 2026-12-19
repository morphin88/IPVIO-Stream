package com.ipvio.stream

import java.util.Locale

/**
 * T-238: subtitle languages chosen freely, apart from the app language. Pure logic (no Android), covered by SubLangLogicTest.
 *
 * - [CODES]: every language the subtitle services (OpenSubtitles, SubDL) offer with a two-letter code. Before, the choice
 *   was the 16 audio languages only (no Finnish, Swedish, …).
 * - Up to three subtitle languages in order of preference: the first is the stored "sub_lang" (unchanged meaning), the
 *   other two are stored apart ("sub_langs_extra").
 * - "Only my subtitle languages": the subtitle search no longer adds the app language and English.
 */
object SubLangLogic {
    /** ISO 639-1 codes of the subtitle languages that can be chosen. */
    val CODES = listOf(
        "af", "ar", "az", "be", "bg", "bn", "bs", "ca", "cs", "da", "de", "el", "en", "eo", "es", "et", "eu", "fa", "fi",
        "fr", "ga", "gl", "he", "hi", "hr", "hu", "hy", "id", "is", "it", "ja", "ka", "kk", "km", "ko", "ku", "lb", "lt",
        "lv", "mk", "ml", "mn", "ms", "my", "nl", "no", "pl", "pt", "ro", "ru", "si", "sk", "sl", "sq", "sr", "sv", "sw",
        "ta", "te", "th", "tl", "tr", "uk", "ur", "vi", "zh"
    )

    /** Most extra languages besides the first one. */
    const val MAX_EXTRA = 2

    /** Two-letter code in lower case, or "" when [s] is not one. */
    fun norm(s: String?): String {
        val t = (s ?: "").trim().lowercase().take(2)
        return if (t.length == 2 && t.all { it in 'a'..'z' }) t else ""
    }

    /** Codes sorted by their name in [locale] (the app language), each with that name ("fi" → "Finnish" / "suomi"). */
    fun named(locale: Locale, codes: List<String> = CODES): List<Pair<String, String>> =
        codes.map { it to name(it, locale) }.sortedBy { it.second.lowercase(locale) }

    /** Name of a language in [locale], first letter upper case; the code itself if Java does not know it. */
    fun name(code: String, locale: Locale): String {
        val n = Locale.forLanguageTag(code).getDisplayLanguage(locale)
        if (n.isNullOrBlank() || n.equals(code, ignoreCase = true)) return code.uppercase()
        return n.substring(0, 1).uppercase(locale) + n.substring(1)
    }

    /** Stored extra languages ("sv,en") → codes, without the first language, without duplicates, at most [MAX_EXTRA]. */
    fun decodeExtra(s: String?, first: String = ""): List<String> {
        val f = norm(first)
        return (s ?: "").split(',').map { norm(it) }.filter { it.isNotEmpty() && it != f }.distinct().take(MAX_EXTRA)
    }

    fun encodeExtra(list: List<String>): String = list.map { norm(it) }.filter { it.isNotEmpty() }.distinct().take(MAX_EXTRA).joinToString(",")

    /** Sets the extra language at [slot] (0 or 1); "" removes it. Later slots move up when an earlier one is removed. */
    fun setExtra(extra: List<String>, slot: Int, code: String, first: String = ""): List<String> {
        val l = extra.toMutableList()
        val c = norm(code)
        if (slot < l.size) { if (c.isEmpty()) l.removeAt(slot) else l[slot] = c } else if (c.isNotEmpty()) l.add(c)
        return decodeExtra(encodeExtra(l), first)
    }

    /** Subtitle languages in order of preference: the first (empty = app language) and the extra ones. */
    fun chosen(first: String, extra: List<String>, uiLang: String): List<String> =
        (listOf(norm(first).ifEmpty { norm(uiLang) }) + extra.map { norm(it) }).filter { it.isNotEmpty() }.distinct()

    /**
     * Languages the subtitle search asks for: the chosen ones, then the app language and English as before, unless
     * [onlyChosen]. Never empty: falls back to the app language, then English.
     */
    fun searchLangs(first: String, extra: List<String>, uiLang: String, onlyChosen: Boolean): List<String> {
        val c = chosen(first, extra, uiLang)
        val all = if (onlyChosen) c else c + listOf(norm(uiLang), "en")
        return all.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf(norm(uiLang).ifEmpty { "en" }) }
    }
}
