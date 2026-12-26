package com.ipvio.stream

/** T-588: when the detail page and the person page load something, and where their cursor goes. Pure logic, no Android, testable. */
object DetailLoadLogic {
    /** A person page that is still loading waits this long before a tab gets the cursor, so a stored person opens on its first title at once. */
    const val TAB_WAIT_MS = 400L

    /**
     * The first title of a person takes the cursor when it arrives, but not from a user who went on: [placedAt] = number of key
     * presses when the page gave the cursor to a tab (-1 = it did not), [now] = number now.
     */
    fun firstTitleTakesCursor(placedAt: Long, now: Long): Boolean = placedAt < 0 || placedAt == now

    /** The info of [season] has to be loaded. False also ends the "loading" text of a season that was left while it loaded. */
    fun seasonNeeded(series: Boolean, isTv: Boolean, tmdbId: Int?, season: Int, stored: Boolean): Boolean =
        series && isTv && tmdbId != null && tmdbId > 0 && season >= 0 && !stored

    /**
     * MDBList is asked once per title: with the IMDb ID when it is known, otherwise after the details have been asked for it
     * ([detailsDone]), then with the TMDB ID.
     */
    fun askRatings(imdbId: String?, tmdbId: Int?, detailsDone: Boolean): Boolean =
        imdbId != null || (detailsDone && tmdbId != null && tmdbId > 0)

    /**
     * New sections (the TMDB seasons arrived) while the cursor is on the episode at position [cursor] of the season (-1 = not on
     * an episode): true when its row is drawn anew and would lose the cursor. [oldFrom] = start of the section it was in.
     */
    fun cursorMoves(cursor: Int, oldFrom: Int, groups: List<EpisodeLogic.Group>, anchor: Int): Boolean {
        if (cursor < 0) return false
        val open = groups.getOrNull(EpisodeLogic.groupOf(groups, anchor)) ?: return false
        return open.from != oldFrom || cursor !in open
    }
}
