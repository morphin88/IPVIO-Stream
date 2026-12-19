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

    /** The message without its counter. */
    private fun base(s: String): String = counter.replace(s, "")

    /** The counter of a line, 1 when it has none. */
    private fun count(s: String): Int = counter.find(s)?.groupValues?.get(1)?.toIntOrNull() ?: 1
}
