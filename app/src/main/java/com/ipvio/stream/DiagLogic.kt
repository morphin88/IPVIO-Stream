package com.ipvio.stream

/**
 * History of the diagnostics log (T-032): the last messages with their time, oldest first. Pure, no Android.
 *
 * Three limits keep the log readable (T-352):
 * - entries older than [MAX_AGE_MS] (measured from the newest message) are dropped, so an export shows the last day only;
 * - the same message repeated right after itself is one line with a counter, "text (×12)", not twelve lines;
 * - at most [MAX] lines are kept, the oldest go first.
 */
object DiagLogic {
    const val MAX = 300   // T-108: was 60; a long load and its start no longer roll out of the log
    const val MAX_AGE_MS = 24L * 60 * 60 * 1000   // T-352: one day

    private val counter = Regex(" \\(×(\\d+)\\)$")

    /** [list] plus one entry; the message is cut to 160 characters and only the newest [max] entries are kept. */
    fun append(list: List<Pair<Long, String>>, at: Long, msg: String, max: Int = MAX): List<Pair<Long, String>> {
        val text = msg.take(160)
        val fresh = list.filter { at - it.first <= MAX_AGE_MS }
        val last = fresh.lastOrNull()
        if (last != null && base(last.second) == text) {
            // Same message again, right after the last one: one line with the count
            val n = count(last.second) + 1
            return fresh.dropLast(1) + (at to "$text (×$n)")
        }
        return (fresh + (at to text)).takeLast(max)
    }

    /** T-379g: errors kept for the grouped summary (the newest ones). */
    const val MAX_ERRORS = 500

    /** One error as a kind (see [errorKind]) and the tag of its channel, when it has one. */
    data class Err(val kind: String, val channelTag: String?)

    /**
     * T-379g: the kind of an error message for grouping. "Playback: ERROR_CODE_IO_BAD_HTTP_STATUS (HTTP 403)" is "HTTP 403";
     * decoder and network error codes are "decoder" and "network"; another "Playback: X" is X without its prefix, in lower case; the rest is "other".
     */
    fun errorKind(msg: String): String {
        val status = Regex("\\(HTTP (\\d{3})\\)").find(msg)?.groupValues?.get(1)
        if (status != null) return "HTTP $status"
        val code = Regex("^Playback: ([A-Z0-9_]+)").find(msg)?.groupValues?.get(1) ?: return "other"
        return when {
            code.contains("DECOD") || code.contains("AUDIO_TRACK") -> "decoder"
            code.contains("NETWORK") || code.contains("TIMEOUT") -> "network"
            else -> code.removePrefix("ERROR_CODE_").lowercase().replace('_', ' ')
        }
    }

    /** A short tag of a channel id for the report (8 hex digits, not reversible by eye). */
    fun channelTag(id: String): String = String.format("%08x", id.hashCode())

    /**
     * T-379g: "HTTP 403 ×97 on 23 channels, HTTP 404 ×10 on 4 channels, decoder ×5": the biggest groups first (at most 6, then
     * "+N other"), the number of distinct channel tags only for groups that have some. [total] = errors counted since the start;
     * when it is larger than [errs] (the list keeps the newest [MAX_ERRORS]) the text says so.
     */
    fun summarize(errs: List<Err>, total: Long): String {
        if (errs.isEmpty()) return "none"
        val groups = errs.groupBy { it.kind }.map { (k, v) -> Triple(k, v.size, v.mapNotNull { it.channelTag }.toSet().size) }
            .sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenBy { it.first })
        val shown = groups.take(6).joinToString(", ") { (k, n, ch) -> "$k ×$n" + (if (ch > 0) " on $ch channel" + (if (ch == 1) "" else "s") else "") }
        val rest = groups.drop(6).sumOf { it.second }
        return shown + (if (rest > 0) ", +$rest other" else "") + (if (total > errs.size) " (newest ${errs.size} of $total)" else "")
    }

    /** The message without its counter. */
    private fun base(s: String): String = counter.replace(s, "")

    /** The counter of a line, 1 when it has none. */
    private fun count(s: String): Int = counter.find(s)?.groupValues?.get(1)?.toIntOrNull() ?: 1
}
