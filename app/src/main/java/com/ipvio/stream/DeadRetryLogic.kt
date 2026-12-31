package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * T-684 (#558): weekly retry of the Live TV channels marked as broken ([DeadLinks]). A channel hidden by "Hide broken titles"
 * cannot be opened from the lists, so without a retry it stays hidden even when the provider has repaired it.
 * Only marked channels, one at a time, at most [MAX_PER_RUN] per run, and nothing while the account is in use. A failed try
 * never changes the mark: it is only taken off a channel that answers. Pure logic, no Android.
 */
object DeadRetryLogic {
    /** A marked channel is tried again this long after its last failure or try. */
    const val EVERY_MS = 7 * 24 * 60 * 60 * 1000L

    /** Most channels one run tries. */
    const val MAX_PER_RUN = 20

    /** Time between two tries. */
    const val GAP_MS = 5_000L

    /** A run that ended normally (or at an account limit) is followed by the next one after this long. */
    const val RUN_EVERY_MS = 24 * 60 * 60 * 1000L

    /** This many refused (401, 403) or unanswered tries in a row end the run. */
    const val GIVE_UP_AFTER = 3

    /** A channel of the loaded list: the hash [DeadLinks] stores, and its address. */
    class Channel(val key: Int, val url: String)

    /** Result of one try. [status] 0 = no answer. */
    data class Answer(val alive: Boolean, val status: Int = 0)

    /** Due at [now]: never tried this week. A time far in the future (a wrong clock once) does not block for good. */
    fun due(since: Long, now: Long): Boolean = now - since >= EVERY_MS || since - now > EVERY_MS

    /**
     * The channels to try now: those of [live] (addresses of the loaded Live TV channels) that are marked ([failedAt] has
     * their hash) and due, longest waiting first, at most [max]. [triedAt]: last retry per hash.
     */
    fun candidates(
        live: Sequence<String>, failedAt: Map<Int, Long>, triedAt: Map<Int, Long>, now: Long, max: Int = MAX_PER_RUN,
        probeable: (String) -> Boolean,
    ): List<Channel> {
        if (failedAt.isEmpty()) return emptyList()
        val found = LinkedHashMap<Int, String>()
        for (url in live) {
            val key = url.hashCode()
            val failed = failedAt[key] ?: continue
            if (key !in found && due(maxOf(failed, triedAt[key] ?: 0L), now) && probeable(url)) found[key] = url
        }
        return found.entries.sortedBy { maxOf(failedAt[it.key] ?: 0L, triedAt[it.key] ?: 0L) }.take(max).map { Channel(it.key, it.value) }
    }

    /** The portal or server says the account is at a limit: no further try now. */
    fun limit(status: Int): Boolean = status == 429 || status == 458 || status == 509

    enum class End {
        /** Every candidate was tried. */
        DONE,
        /** The account is used, the app is not in front, or there is no internet: go on later. */
        INTERRUPTED,
        /** Request limit, access refused or no answer: wait until the next day. */
        REFUSED,
    }

    class Result(val end: End, val tried: Int, val revived: Int)

    /**
     * One run over [channels]. [blocked]: the account is in use or nothing can be said (offline); asked before and after each
     * try. [probe] may be cancelled by the caller when [blocked] turns true (it then throws [Interrupted]). [revive]: the
     * channel answered. [tried]: remember the try, so it waits a week. An interrupted try is not remembered.
     */
    suspend fun run(
        channels: List<Channel>,
        blocked: suspend () -> Boolean,
        probe: suspend (Channel) -> Answer,
        revive: (Channel) -> Unit,
        tried: (Channel) -> Unit,
        gapMs: Long = GAP_MS,
    ): Result {
        var count = 0
        var revived = 0
        var refused = 0
        var silent = 0
        for ((i, ch) in channels.withIndex()) {
            if (i > 0) delay(gapMs)
            if (blocked()) return Result(End.INTERRUPTED, count, revived)
            val a = try { probe(ch) } catch (e: Interrupted) {
                return Result(End.INTERRUPTED, count, revived)
            } catch (e: CancellationException) { throw e } catch (e: Exception) { Answer(false) }
            // An answer that arrives when something just started says nothing: the failure can come from that stream
            if (!a.alive && blocked()) return Result(End.INTERRUPTED, count, revived)
            count++
            tried(ch)
            if (a.alive) { revive(ch); revived++; refused = 0; silent = 0; continue }
            if (limit(a.status)) return Result(End.REFUSED, count, revived)
            refused = if (a.status == 401 || a.status == 403) refused + 1 else 0
            silent = if (a.status == 0) silent + 1 else 0
            if (refused >= GIVE_UP_AFTER || silent >= GIVE_UP_AFTER) return Result(End.REFUSED, count, revived)
        }
        return Result(End.DONE, count, revived)
    }

    /** The try was stopped because something else needs the account. */
    class Interrupted : Exception()

    /** The line for Settings > Diagnostics > Log (no names, no addresses). */
    fun logLine(r: Result): String = "T-684 retry of broken channels: ${r.tried} tried, ${r.revived} answered again" + when (r.end) {
        End.DONE -> ""
        End.INTERRUPTED -> " (stopped: the app or the account is in use)"
        End.REFUSED -> " (stopped: the provider refuses or does not answer)"
    }
}
