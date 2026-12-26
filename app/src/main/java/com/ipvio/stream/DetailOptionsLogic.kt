package com.ipvio.stream

/**
 * T-216 (finding F9 of the styles plan): when the series page shows its options row (quality, source and the hint
 * "applies to all episodes"). Pure Kotlin without Android imports, so a JVM test can cover it.
 */
object DetailOptionsLogic {
    /**
     * The row is shown only when some episode has several versions ([multi]) and at least one of its dropdowns has a choice
     * (more than one quality or source; the languages are behind the "Language" button, T-633). Before, a series with several versions but one choice in each dropdown
     * showed the hint alone, with nothing it applied to.
     */
    fun showOptionsRow(multi: Boolean, qualityCount: Int, sourceCount: Int): Boolean =
        multi && (qualityCount > 1 || sourceCount > 1)

    /**
     * T-362: whether the playback options (quality, source) start open on a title page. Closed unless the user
     * switched on "Always show playback options"; the button "Hide options" still closes them for this page.
     */
    fun openAtStart(alwaysShow: Boolean): Boolean = alwaysShow

    /**
     * T-364: hold the trailer that starts by itself, so the playback options are seen (they are hidden while it plays). Only
     * with "Always show playback options" on ([alwaysShow]), only for a title that has choices ([hasChoices]; a title with one
     * source keeps its trailer), and never once the user started or stopped the trailer on this page ([byUser]).
     */
    fun holdTrailer(alwaysShow: Boolean, hasChoices: Boolean, byUser: Boolean): Boolean = alwaysShow && hasChoices && !byUser
}
