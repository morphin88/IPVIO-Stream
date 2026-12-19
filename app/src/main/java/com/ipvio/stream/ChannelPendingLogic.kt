package com.ipvio.stream

/**
 * T-337: when the channel match of the Sports Hub is "pending" (the sports channels are still filtered or their word index is
 * still built), the hub shows no "no channel" text, because the search is not finished. No Android imports (JVM tests).
 */
object ChannelPendingLogic {
    /**
     * The channel match of a live list is settled: its word index is built ([indexReady]), or the build ended without an index
     * ([tried], the match then runs as a full scan). Until then [SportWatch.hitsShown] starts no blocking job.
     */
    fun settled(indexReady: Boolean, tried: Boolean): Boolean = indexReady || tried

    /** A "no channel" text (hero hint, "no channel" label in the rows) is shown only for a finished search with zero channels. */
    fun showNone(channels: Int, pending: Boolean): Boolean = channels <= 0 && !pending
}
