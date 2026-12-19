package com.ipvio.stream

/**
 * T-225: pure rules for putting the focus (the cursor) back where the user left it. No Android or Compose imports, so the
 * JVM tests cover them.
 */
object FocusReturnLogic {

    /**
     * Settings tab bar (B-180): the focus that comes into the bar from the page below or from the title above goes to the
     * open tab. Left and Right keep the normal search, so the sidebar and the tab next to it are still reached sideways.
     */
    fun tabBarEntersChosen(sideways: Boolean): Boolean = !sideways

    /** What on the detail page was opened last: a cast card, a similar title or a director chip. */
    enum class DetailTarget(val prefix: String) { CAST("c:"), SIMILAR("s:"), DIRECTOR("d:") }

    /** Memory key stored in `DetailFocus.last` before a person page or a similar title opens. */
    fun detailKey(target: DetailTarget, id: String): String = target.prefix + id

    /** Target and id of a memory key; null for no key or an unknown one. */
    fun parseDetailKey(key: String?): Pair<DetailTarget, String>? {
        if (key == null) return null
        val t = DetailTarget.values().firstOrNull { key.startsWith(it.prefix) } ?: return null
        val id = key.substring(t.prefix.length)
        return if (id.isEmpty()) null else t to id
    }

    /** Id the given row restores, or null when the key belongs to another row. */
    fun restoreId(key: String?, target: DetailTarget): String? = parseDetailKey(key)?.takeIf { it.first == target }?.second

    /**
     * T-226 (audit B8): in the Downloads tab Back first closes the open episode list of a series. When the series is gone (its
     * last episode deleted) nothing is open any more and Back works as before.
     */
    fun episodesBackCloses(openKey: String?, seriesShown: Boolean): Boolean = openKey != null && seriesShown
}
