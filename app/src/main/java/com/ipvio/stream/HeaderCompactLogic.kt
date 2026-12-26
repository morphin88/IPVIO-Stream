package com.ipvio.stream

/**
 * T-375: how much the top header of Movies, Series and Live TV has to shrink so its buttons are not squeezed. With several playlists the
 * playlist pill and the clock take much room next to the search field and the tabs; the tabs then lost their width (the last ones were cut).
 * Levels, each step adds to the one before: 0 = as designed, 1 = search is only its magnifier, 2 = the playlist pill is narrower,
 * 3 = the tabs show only their icon. All widths are design pixels (see `dpx`). Pure Kotlin without Android imports.
 */
object HeaderCompactLogic {
    const val SEARCH_FULL_WITH_TABS = 330
    const val SEARCH_FULL_ALONE = 467
    const val SEARCH_ICON = 62
    const val PLAYLIST_FULL = 280
    const val PLAYLIST_NARROW = 190
    const val CLOCK = 150
    const val RIGHT_GROUP = 150
    /** The quick settings button inside the group of the right icons. */
    const val VIEW_BUTTON = 48
    const val GAP = 14
    const val PADDING = 74   // start 38 + end 36

    /** Tabs show only their icon: the name appears on focus, so never on touch, where the row scrolls sideways instead. */
    fun tabIcons(level: Int, touch: Boolean): Boolean = level >= 3 && !touch

    /** Estimated width of one tab with its label. */
    fun tabWidth(labelChars: Int, iconOnly: Boolean): Int = if (iconOnly) 62 else 63 + 10 * labelChars

    /**
     * Width the header needs at [level]. [tabChars] holds the label length of each tab (empty = no tabs). The first [labelled]
     * tabs keep their label at every level (T-276f: a switch is not readable as icons).
     */
    fun need(level: Int, tabChars: List<Int>, showSearch: Boolean, playlist: Boolean, clock: Boolean, view: Boolean, labelled: Int = 0): Int {
        var w = PADDING
        if (showSearch) w += if (level >= 1) SEARCH_ICON else if (tabChars.isEmpty()) SEARCH_FULL_ALONE else SEARCH_FULL_WITH_TABS
        if (tabChars.isNotEmpty()) w += 22 + tabChars.withIndex().sumOf { (i, n) -> tabWidth(n, level >= 3 && i >= labelled) } + 8 * (tabChars.size - 1)
        w += GAP
        if (view) w += VIEW_BUTTON
        if (playlist) w += (if (level >= 2) PLAYLIST_NARROW else PLAYLIST_FULL) + GAP
        if (clock) w += CLOCK + GAP
        return w + RIGHT_GROUP
    }

    /** T-387: room for the name next to the icon of the quick settings button (touch), without shrinking anything else. */
    fun quickText(availableDesignPx: Float, tabChars: List<Int>, showSearch: Boolean, playlist: Boolean, clock: Boolean, nameChars: Int): Boolean =
        need(0, tabChars, showSearch, playlist, clock, true) + 41 + 10 * nameChars <= availableDesignPx

    /** The lowest level whose need fits [availableDesignPx]; the highest level when nothing fits. */
    fun level(availableDesignPx: Float, tabChars: List<Int>, showSearch: Boolean, playlist: Boolean, clock: Boolean, view: Boolean, labelled: Int = 0): Int {
        for (l in 0..3) if (need(l, tabChars, showSearch, playlist, clock, view, labelled) <= availableDesignPx) return l
        return 3
    }
}
