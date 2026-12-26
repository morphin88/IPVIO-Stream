package com.ipvio.stream

/**
 * T-584: which channels the programme search asks for their short guide (TV search and phone). Pure logic (no Android), covered by ProgAskLogicTest.
 */
internal object ProgAskLogic {
    /** A channel whose query failed is left out this long. Shorter than for an empty answer: the network may be back in a moment. */
    const val FAILED_MS = 60_000L

    /** Remembers in [failed] that the query [key] failed at [nowMs]; [EmptyAnswers.skip] is true for [FAILED_MS] then. */
    fun <K : Any> noteFailed(failed: EmptyAnswers<K>, key: K, nowMs: Long) = failed.empty(key, nowMs - (EmptyAnswers.EMPTY_MS - FAILED_MS))

    /**
     * The first [ProgSearchLogic.XTREAM_FETCH_PER_REQUEST] of [channels] that [open] (no guide known) and are not [resting] (no answer with shows a
     * moment ago), so channels without programme at the start of the list do not keep the later ones from being asked. [stop] may throw to end the pass.
     */
    fun <T> next(channels: List<T>, stop: () -> Unit = {}, open: (T) -> Boolean, resting: (T) -> Boolean): List<T> {
        val out = ArrayList<T>()
        for ((n, c) in channels.withIndex()) {
            if (out.size >= ProgSearchLogic.XTREAM_FETCH_PER_REQUEST) break
            if (n % ProgSearchLogic.CANCEL_CHECK_EVERY == 0) stop()
            if (open(c) && !resting(c)) out.add(c)
        }
        return out
    }
}
