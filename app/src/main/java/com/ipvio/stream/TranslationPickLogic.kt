package com.ipvio.stream

import org.json.JSONObject

/**
 * Issue #211: TMDB stores a text per language AND region (ar-SA, ar-AE, ar-EG ...). A request for one region returns an empty
 * text when only another region of the same language has one. This picks such a text from the "translations" answer of a
 * title. Pure logic (org.json only).
 */
object TranslationPickLogic {
    /**
     * The overview of the "translations" answer [json] in the language [lang] (ISO 639-1, "ar"): the text of [region] ("SA") if it
     * has one, otherwise the first text of any region of that language. Null = none, or the answer cannot be read.
     */
    fun overview(json: String, lang: String, region: String): String? {
        val arr = try { JSONObject(json).optJSONArray("translations") } catch (e: Exception) { null } ?: return null
        var any: String? = null
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            if (!t.optString("iso_639_1").equals(lang, ignoreCase = true)) continue
            val text = t.optJSONObject("data")?.optString("overview")?.trim().orEmpty()
            if (text.isEmpty()) continue
            if (t.optString("iso_3166_1").equals(region, ignoreCase = true)) return text
            if (any == null) any = text
        }
        return any
    }
}
