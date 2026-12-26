package com.ipvio.stream

/**
 * T-568: when the programme of a channel on screen in Live TV is read again. Before, it was read once per channel, so with the
 * cursor resting "now" and "next" went stale, and a row stayed empty when the guide arrived after it. No Android imports.
 */
object LiveProgramLogic {
    /** Epoch minute of [nowMs]. */
    fun minute(nowMs: Long): Long = Math.floorDiv(nowMs, 60_000L)

    /** Wait until just after the next full minute: shows mostly begin and end on one. */
    fun untilNextMinute(nowMs: Long): Long = 60_000L - Math.floorMod(nowMs, 60_000L) + 50L

    /**
     * End of the show that runs at [nowSec], in a gap the end of the next one: from then on the programme is read again.
     * Null when nothing is left; then only a new guide can bring something.
     */
    fun dueAt(shows: List<EpgEntry>, nowSec: Long): Long? = shows.firstOrNull { it.end > nowSec }?.end

    enum class Why {
        /** Nothing to read. */
        NONE,
        /** Another guide is loaded, or the channel was tied to another guide channel. */
        GUIDE,
        /** The show that ran at the last look is over. */
        ENDED
    }

    /**
     * [guideNew]: the guide changed since the last look. An empty row then always looks again; a filled one only when the guide
     * has ([inGuide]) or had ([wasInGuide]) the channel. Programme from the provider's own query does not depend on the guide.
     */
    fun why(shows: List<EpgEntry>, dueAt: Long?, nowSec: Long, guideNew: Boolean, inGuide: Boolean, wasInGuide: Boolean): Why = when {
        guideNew && (shows.isEmpty() || inGuide || wasInGuide) -> Why.GUIDE
        dueAt != null && nowSec >= dueAt -> Why.ENDED
        else -> Why.NONE
    }

    /**
     * What to show after a look. A failed query (no network) after the end of a show must not take away the shows that are
     * already there and still to come. After a change of the guide the answer always counts, an empty one too.
     */
    fun shown(old: List<EpgEntry>, fresh: List<EpgEntry>, why: Why, nowSec: Long): List<EpgEntry> =
        if (why == Why.ENDED && fresh.none { it.end > nowSec } && old.any { it.end > nowSec }) old else fresh
}
