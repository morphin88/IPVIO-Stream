package com.ipvio.stream

/** Timing rules for the first seconds after a cold start (T-047). Pure logic, no Android imports, covered by JVM tests. */
object StartupLogic {
    /** Wait before the archive details of an Xtream server are fetched (they are only needed for catch-up). */
    const val CATCHUP_DELAY_MS = 5_000L

    /**
     * T-069: wait before the search index of a newly shown list is built in the background. The home rows are built from the
     * same list in the same moment and the first scrolling happens then; the index (a pass over every title with many
     * allocations) no longer competes with them for the CPU. Opening the search earlier builds the index itself, as before T-056.
     */
    const val SEARCH_INDEX_DELAY_MS = 3_000L

    /** T-069c: wait before the movie source index of a newly shown list is built (after the home rows, before the search index). */
    const val SOURCES_INDEX_DELAY_MS = 2_000L

    /**
     * T-096: fixed order of the jobs nobody waits for, counted from the start (each one also waits for a calm moment without
     * keys, [CalmLogic.START_QUIET_MS], at most [CalmLogic.START_WAIT_MAX_MS]): movie source index, search index, genre
     * detection (own delay in [DevicePerfLogic]), sports alerts, Trakt sync, update check, other playlists' refresh.
     * Before, the update check ran after 3 s, in the same moment as the search index.
     */
    const val SPORT_ALERTS_DELAY_MS = 10_000L
    const val TRAKT_DELAY_MS = 12_000L
    const val UPDATE_CHECK_DELAY_MS = 15_000L
    const val OTHER_PLAYLISTS_DELAY_MS = 20_000L

    /**
     * T-307f: on a weak device the start jobs run one after the other. [WEAK_INDEX_MAX_WAIT_MS]: the TMDB cover index waits for
     * the stored list read to end, but at most this long (the first Home rows wait for the index only a short time, so
     * it must not be held back for good). T-318c: the updater jobs (WorkManager setup) are part of the start queue
     * now ([StartQueueLogic]), on every device.
     */
    const val WEAK_INDEX_MAX_WAIT_MS = 6_000L

    /** Poll step while the cover index waits for the list read. */
    const val WEAK_WAIT_STEP_MS = 100L

    /** T-307f: does the cover index still wait? Only on a weak device, while the list read runs, and not longer than [WEAK_INDEX_MAX_WAIT_MS]. */
    fun indexKeepsWaiting(weak: Boolean, listRead: Boolean, waitedMs: Long): Boolean =
        weak && !listRead && waitedMs < WEAK_INDEX_MAX_WAIT_MS

    /** The start jobs in their order (for the test that keeps the order). */
    val ORDER = listOf(
        SOURCES_INDEX_DELAY_MS, SEARCH_INDEX_DELAY_MS, DevicePerfLogic.GENRE_DELAY_MS,
        SPORT_ALERTS_DELAY_MS, TRAKT_DELAY_MS, UPDATE_CHECK_DELAY_MS, OTHER_PLAYLISTS_DELAY_MS
    )

    // T-318d: the silent refresh no longer starts 4 s after the stored list; see [RefreshCalmLogic].

    /**
     * T-285a: a cold start with a saved playlist is "pending" from the first frame until its start-up load returns. Until then
     * "loading" is not set yet (the load starts after the first frame), and the home screen showed "No channels yet" with
     * "Add playlist" for a moment although a playlist was saved. Not pending while an interrupted add is resumed (the
     * add screen continues that load).
     */
    fun startupPending(hasSaved: Boolean, resumeAdd: Boolean): Boolean = hasSaved && !resumeAdd

    /**
     * T-285b: the home rows are still being built when the list has entries but the rows on screen were built from none: the
     * first build ran on the empty list before the start-up load, and that result stays until the real rows are built. Rows
     * built from a list always hold its entries, so this ends with the first real build. Includes the old rule (nothing built
     * yet and nothing kept: the rows on screen are the empty placeholder).
     */
    fun homeComputing(listEmpty: Boolean, rowsEmpty: Boolean): Boolean = !listEmpty && rowsEmpty

    /**
     * T-285a: the loading skeleton of the home screen. Before: only while a load runs with nothing on screen, or while the home
     * rows are computed the first time. Now also while the start-up load is pending with nothing on screen; a load error is
     * never hidden behind it.
     */
    fun showSkeleton(loading: Boolean, startupPending: Boolean, hasError: Boolean, empty: Boolean, computing: Boolean): Boolean =
        ((loading || (startupPending && !hasError)) && empty) || computing

    /**
     * T-172 (issue #233): whether the start counts the day as refreshed. [loadReturned] is also true when the download
     * failed and only the stored list is on screen (the load then sets [refreshError]). A successful download marks the
     * refresh itself, so the start marks only when nothing failed. [skipped] = the refresh was not due.
     */
    fun shouldMarkRefreshed(loadReturned: Boolean, skipped: Boolean, refreshError: String?): Boolean =
        loadReturned && !skipped && refreshError == null
}

/** T-307f: set when the stored list read at the start has ended (also when there was nothing to read). Memory only. */
object StartGate {
    @Volatile var listRead = false

    /** T-313: this device is weak (the rule of the small start window); set once at the start. */
    @Volatile var weak = false

    /** T-313: Home showed its first rows in this process (milestone U1). Stays true; a later reload does not wait again. */
    @Volatile var homeShown = false

    /** T-318b: uptime of that moment (0 = not yet); the Home slideshow starts 20 s later. */
    @Volatile var homeShownAtMs = 0L
}
