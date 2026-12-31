package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred

/** T-666: lets others wait until the newest pass of a background job has ended, also when a new pass replaces it meanwhile. */
class PassSignal {
    @Volatile private var current = CompletableDeferred(Unit)

    /** A new pass starts. Complete the result when this pass has ended, however it ended. */
    fun begin(): CompletableDeferred<Unit> = CompletableDeferred<Unit>().also { current = it }

    /** Returns when the newest pass has ended; at once when none was started. Cancellable. */
    suspend fun await() {
        do {
            val pass = current
            pass.await()
        } while (pass !== current)
    }
}

/**
 * T-233: which titles the genre detection ([Classifier]) still has to work on, and the counts it reports. Pure logic,
 * no Android imports.
 *
 * A title is finished in one step: genres (search) and countries (details) together. Before, the countries came in a
 * second pass that only started after the whole first pass, so on a large list it rarely ran (6,638 of 10,725 titles had
 * no country five days after install).
 */
object ClassifierLogic {
    /** State of one title in the TMDB cache. */
    enum class State { NEW, NOT_FOUND, NO_COUNTRY, DONE }

    /**
     * [hasMeta] = a TMDB entry exists, [missed] = stored as "not found", [countriesEmpty] = the entry has no country yet
     * ("--" counts as a country: TMDB has none).
     */
    fun state(hasMeta: Boolean, missed: Boolean, countriesEmpty: Boolean): State = when {
        hasMeta && countriesEmpty -> State.NO_COUNTRY
        hasMeta -> State.DONE
        missed -> State.NOT_FOUND
        else -> State.NEW
    }

    /** Whether the pass has to touch the title: new titles and titles that still lack a country. */
    fun needsWork(s: State): Boolean = s == State.NEW || s == State.NO_COUNTRY

    /** T-381: the stored index is written after this many finished titles (before: every 2,400). */
    const val SAVE_EVERY = 500
    /** T-381: but not more often than this: each write holds the whole library (about 13 MB for 48,000 titles). */
    const val SAVE_MIN_MS = 60_000L
    fun saveDue(sinceSave: Int, msSinceSave: Long): Boolean = sinceSave >= SAVE_EVERY && msSinceSave >= SAVE_MIN_MS

    /** T-381: attempts for a batch while TMDB does not answer. After the last one the open titles wait for the next pass. */
    const val MAX_ATTEMPTS = 6
    /** Wait before attempt [attempt] + 1: 5 s, doubled each time, at most 5 minutes. */
    fun retryDelayMs(attempt: Int): Long = minOf(5_000L shl (attempt - 1).coerceIn(0, 16), 300_000L)

    /** T-381: an answer that may be different later: too many requests or a server error. */
    fun transientStatus(code: Int): Boolean = code == 429 || code >= 500
    fun keyRejected(code: Int): Boolean = code == 401

    class Step<T>(val finished: Int, val retry: List<T>)

    /**
     * T-381: what a batch achieved. Without a failed request every title counts (as before, also one TMDB cannot answer
     * for good). With a failed request only the titles that are no longer [stillOpen] count; the others are tried again.
     */
    fun <T> settle(batch: List<T>, requestFailed: Boolean, stillOpen: (T) -> Boolean): Step<T> {
        if (!requestFailed) return Step(batch.size, emptyList())
        val open = batch.filter(stillOpen)
        return Step(batch.size - open.size, open)
    }

    data class Counts(val total: Int, val done: Int, val noCountry: Int, val notFound: Int, val new: Int)

    fun counts(states: List<State>): Counts = Counts(
        total = states.size,
        done = states.count { it == State.DONE },
        noCountry = states.count { it == State.NO_COUNTRY },
        notFound = states.count { it == State.NOT_FOUND },
        new = states.count { it == State.NEW },
    )

    /** One line for Settings > Diagnostics and the log; [requests] = TMDB requests sent by the pass. */
    fun line(stage: String, c: Counts, requests: Int? = null, ms: Long? = null): String =
        "Genre detection $stage: ${c.total} titles, ${c.done} done, ${c.new} without genres, ${c.noCountry} without country, " +
            "${c.notFound} not found" + (requests?.let { ", $it TMDB requests" } ?: "") + (ms?.let { ", ${it / 1000} s" } ?: "")

    /**
     * T-291b: most newest movies and series the detection works on for a list above [Classifier.MAX_TITLES] (the titles the user
     * refers to come on top). A proposal: the TMDB request rate and the key's daily limit are unverified, and the Fire TV
     * measurement G1 (the "end" line of [line]) may change it.
     */
    const val GENRE_TARGET = 6_000

    /** T-291b: does the list get a bounded target? [dbTotal] = movies and series of the whole database list, null = unknown (memory mode). */
    fun bounded(dbTotal: Int?, max: Int): Boolean = dbTotal != null && dbTotal > max

    /**
     * T-291b: the titles the detection works on. Up to [max] movies and series ([dbTotal] null or not above it): [items] as they
     * are ("every title", unchanged). Above it: every title whose id is in [refIds] plus the newest [limit] of the others
     * (`Item.added` descending, 0 = unknown last, equal values keep the list order). The result is newest first inside each kind;
     * [kindRank] orders the kinds (the caller passes series before movies, as the detection always did).
     */
    fun <T> target(
        items: List<T>, dbTotal: Int?, max: Int, limit: Int, refIds: Set<String>,
        idOf: (T) -> String, addedOf: (T) -> Long, kindRank: (T) -> Int,
    ): List<T> {
        if (!bounded(dbTotal, max)) return items
        val refs = items.filter { idOf(it) in refIds }
        val newest = items.filter { idOf(it) !in refIds }.sortedByDescending(addedOf).take(limit.coerceAtLeast(0))
        return (refs + newest).sortedWith(compareBy<T> { kindRank(it) }.thenByDescending(addedOf))
    }

    /** T-291b: Diagnostics line (numbers only) with the target of a pass above the limit and the TMDB requests of the pass so far. */
    fun targetLine(dbTotal: Int, target: Int, requests: Int): String =
        "Genre detection target: $target of $dbTotal titles, $requests TMDB requests so far"
}
