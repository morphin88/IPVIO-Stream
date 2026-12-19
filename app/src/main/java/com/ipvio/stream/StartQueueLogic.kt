package com.ipvio.stream

/**
 * T-318c: the start queue. Background work that nobody waits for runs one job at a time, in a fixed order, on every device
 * (before, T-307f and T-313 did this only on weak devices; on other devices all of it ran next to the first screens).
 * Pure rules, no Android imports, covered by JVM tests ([StartQueue] holds the state and the clock).
 *
 * A job takes part in four steps: (1) it waits until Home shows its first rows ([StartGate.homeShown], milestone U1), at most
 * [homeWaitMaxMs]; (2) it waits for its turn: the job with the lowest rank goes first, equal ranks in arrival order, and only
 * one job holds the slot; (3) it waits for a calm moment ([QUIET_MS] without a key, at most [CALM_MAX_MS]); (4) it runs.
 * The slot is released when the job ends or after its hold time, whichever comes first, so a stuck job never blocks the rest
 * (the job itself is not stopped).
 */
object StartQueueLogic {
    /** Ranks: the order of the plan. Lower runs first. The stored guide copy (early, right after the list) and private categories are not queued. */
    const val RANK_SOURCES = 30      // movie source index
    const val RANK_SEARCH = 31       // search index
    const val RANK_GENRE = 40        // genre detection (starts its own long job)
    const val RANK_LANG = 41         // language versions
    const val RANK_MIGRATE = 50      // database migration of the stored list
    const val RANK_SHRINK = 51       // stored window brought to the right size
    const val RANK_UPDATER = 60      // WorkManager setup: update check, Drive backup timer, expiry
    const val RANK_SPORT = 70        // sports alerts
    const val RANK_TRAKT = 71        // Trakt sync, MDBList lists
    const val RANK_UPDATE_CHECK = 72 // update check on GitHub
    const val RANK_OTHERS = 73       // refresh of the other playlists

    /** The ranks in their order (for the test that keeps the order). */
    val ORDER = listOf(
        RANK_SOURCES, RANK_SEARCH, RANK_GENRE, RANK_LANG, RANK_MIGRATE, RANK_SHRINK,
        RANK_UPDATER, RANK_SPORT, RANK_TRAKT, RANK_UPDATE_CHECK, RANK_OTHERS
    )

    /** A job needs this long without a key before it runs (the plan says 3 s). */
    const val QUIET_MS = 3_000L

    /** A job waits at most this long for a calm moment, then it runs anyway (as before: constant key presses cannot stop it for good). */
    const val CALM_MAX_MS = 60_000L

    /** Hold time of a job that ends itself (it gives the slot back at its end). */
    const val HOLD_MS = 45_000L

    /** Hold time of a job that starts its own long job and returns at once: the slot stays taken for the burst of its start. */
    const val SETTLE_MS = 5_000L

    /** Hold time of the database migration and shrink (a full parse and write takes minutes). */
    const val HOLD_LONG_MS = 120_000L

    const val POLL_MS = 250L
    const val HOME_POLL_MS = 500L

    /** Longest wait for Home's first rows: weak devices as in T-313 (10 minutes), others 3 minutes (Home may never show: player first, add flow). */
    fun homeWaitMaxMs(weak: Boolean): Long = if (weak) 10L * 60 * 1000 else 3L * 60 * 1000

    /** Does a job still wait for the first Home rows? */
    fun homeKeepsWaiting(homeShown: Boolean, waitedMs: Long, weak: Boolean): Boolean =
        !homeShown && waitedMs < homeWaitMaxMs(weak)

    /** A job in line: [id] is its arrival number, [rank] its place in the order. */
    data class Waiting(val id: Long, val rank: Int)

    /** The job that goes next: lowest rank, then earliest arrival. 0 = nobody waits. */
    fun nextId(waiting: List<Waiting>): Long {
        var best: Waiting? = null
        for (w in waiting) {
            val b = best
            if (b == null || w.rank < b.rank || (w.rank == b.rank && w.id < b.id)) best = w
        }
        return best?.id ?: 0L
    }

    /** Is the slot free? It is when nobody holds it or the holder's hold time has run out. [holderId] 0 = nobody. */
    fun slotFree(holderId: Long, takenAtMs: Long, holdMs: Long, nowMs: Long): Boolean =
        holderId == 0L || nowMs - takenAtMs >= holdMs
}
