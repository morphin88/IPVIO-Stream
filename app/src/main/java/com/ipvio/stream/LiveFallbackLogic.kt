package com.ipvio.stream

/**
 * T-532: when a live channel moves to another source, and the order of the viewer's own fallback channels.
 * Only used with "Live TV: other quality on stutter". Pure logic (no Android), covered by LiveFallbackLogicTest.
 */
object LiveFallbackLogic {
    /** A picture that stands this long moves to the next source. */
    const val HANG_MS = 5_000L
    /** A channel without any picture after this time moves to the next source. */
    const val START_MS = 10_000L
    /** ... or after this many failed attempts. */
    const val START_TRIES = 3
    /** Own fallback channels per channel. */
    const val MAX_OWN = 3

    /** Whether a channel that never showed a picture has failed often enough after [errors] retries. */
    fun startFailed(readyOnce: Boolean, errors: Int): Boolean = !readyOnce && errors >= START_TRIES

    /** [list] with [id] appended as fallback of [channel]; unchanged for the channel itself, a double or a full list. */
    fun add(list: List<String>, channel: String, id: String): List<String> =
        if (id == channel || id in list || list.size >= MAX_OWN) list else list + id

    /** The first own fallback address that was not tried yet and does not play now, or null. */
    fun nextOwn(own: List<String>, current: String, tried: Set<String>): String? =
        own.firstOrNull { it != current && it !in tried }
}
