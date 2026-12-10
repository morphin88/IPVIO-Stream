package com.ipvio.stream

/**
 * T-175 (issue #255, topic 3): the display title of an #EXTINF line. The title starts after the first comma that is not inside
 * a quoted attribute (`tvg-name="A, B"`), so a title that contains commas stays whole ("Twilight, chapitre 2 : Tentation").
 * No Android imports.
 */
object M3uNameLogic {
    /** Text after the first comma outside double quotes, trimmed; null when there is no such comma or the text is empty. */
    fun titleOf(info: String): String? {
        var inQuote = false
        for (i in info.indices) {
            val c = info[i]
            if (c == '"') inQuote = !inQuote
            else if (c == ',' && !inQuote) return info.substring(i + 1).trim().ifEmpty { null }
        }
        return null
    }

    /** Title for display: the whole text after the first unquoted comma, otherwise [old] (the text after the last comma). */
    fun displayTitle(info: String, old: String): String = titleOf(info) ?: old
}
