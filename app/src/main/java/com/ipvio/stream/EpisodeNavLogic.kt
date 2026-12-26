package com.ipvio.stream

/**
 * T-402: keys and the big focused row of the episode list on the detail page. Pure Kotlin without Android imports, so a JVM test
 * covers it.
 */
object EpisodeNavLogic {
    /** What Left does in the episode list. Right always goes on: next section, at the end of the season the next season. */
    enum class Left { PREVIOUS_SECTION, PREVIOUS_SEASON, SEASONS }

    /**
     * Left goes back a section as before. On the first episode of a season (where Right lands) it goes back a season, the mirror
     * of Right. Everywhere else, and in the first season, it goes to the season buttons as before.
     */
    fun left(sectionIndex: Int, rowInSection: Int, seasonIndex: Int): Left = when {
        sectionIndex > 0 -> Left.PREVIOUS_SECTION
        rowInSection == 0 && seasonIndex > 0 -> Left.PREVIOUS_SEASON
        else -> Left.SEASONS
    }

    /** A row without a description has nothing more to show and keeps its height. */
    fun canExpand(overview: String?): Boolean = !overview.isNullOrBlank()

    /** T-474: the marked row is big at once; only while Up or Down is held ([held]) do rows stay small. */
    fun opens(focused: Boolean, compact: Boolean, overview: String?, held: Boolean): Boolean =
        focused && compact && !held && canExpand(overview)

    /** T-474: the first visible row for a cursor on [row]: the cursor stays on the second place of the list. */
    fun topRow(row: Int): Int = (row - 1).coerceAtLeast(0)

    /** Key (dictionary) of the second part of the key hint: what Right does here; null = nothing to go to. */
    fun rightHint(sections: Int, seasons: Int): String? = when {
        sections > 1 -> "Rechts: nächster Abschnitt"
        seasons > 1 -> "Rechts: nächste Staffel"
        else -> null
    }
}
