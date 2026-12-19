package com.ipvio.stream

/**
 * T-342b (b1): rules of the channel-open timing line (logcat tag [StartPerfLogic.TAG]). Pure logic, no Android imports,
 * covered by JVM tests. Times are uptime milliseconds ([android.os.SystemClock.uptimeMillis]).
 *
 * One open runs through these stages, in this order: OK pressed, player built, address resolved, first load completed
 * (the playlist or the first byte answer), first media load completed, first frame. A stage may be missing (for example
 * no resolve step for a direct address); the summary then shows `-` for it and the next delta counts from the last stage seen.
 */
object ChannelOpenPerfLogic {
    const val OK = "ok"
    const val BUILT = "built"
    const val RESOLVED = "resolved"
    const val LOAD = "load"
    const val MEDIA = "media"
    const val FRAME = "frame"

    /** All stages in time order; [OK] is the base of the open. */
    val ORDER = listOf(OK, BUILT, RESOLVED, LOAD, MEDIA, FRAME)

    /** Home is tab 0 and Live TV tab 3 (`MenuLogic`); any other tab is named by its number. */
    fun source(tab: Int): String = when (tab) {
        0 -> "home"
        3 -> "live"
        else -> "tab$tab"
    }

    /**
     * The marks of one open. The first mark of a stage wins; a mark before the OK time or after the open ended is dropped
     * (a second player or an old listener must not change the numbers).
     */
    class Trace(val source: String, okAt: Long) {
        /** Which player the open used: `new`, `handover` (the Home preview became the player) or `kept` (the player kept after Back). */
        var path: String = PlayerHandoverLogic.PATH_NEW

        private val marks = HashMap<String, Long>().apply { put(OK, okAt) }

        /** True when the mark was taken. */
        fun mark(stage: String, t: Long): Boolean {
            if (stage !in ORDER || stage in marks || t < (marks[OK] ?: 0L) || FRAME in marks) return false
            marks[stage] = t
            return true
        }

        val finished: Boolean get() = FRAME in marks

        /**
         * `channel-open from=<source> path=<new|handover|kept> total=<ms OK to first frame> built=+a resolved=+b load=+c media=+d frame=+e`: each value is
         * the time since the last stage before it that was seen, `-` for a stage that was not seen. Without a first frame the
         * line says `total=-` (the open did not finish).
         */
        fun summary(): String {
            var prev = marks[OK] ?: 0L
            val sb = StringBuilder("channel-open from=").append(source).append(" path=").append(path)
            val end = marks[FRAME]
            sb.append(" total=").append(if (end == null) "-" else (end - (marks[OK] ?: 0L)).toString())
            for (s in ORDER.drop(1)) {
                val t = marks[s]
                sb.append(' ').append(s).append('=')
                if (t == null) sb.append('-') else { sb.append('+').append(t - prev); prev = t }
            }
            return sb.toString()
        }
    }

    /** The value after `<key>=+` in a summary [line], or null (script and tests read the numbers back the same way). */
    fun delta(line: String, key: String): Long? =
        Regex("(?:^| )" + Regex.escape(key) + "=\\+(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull()

    /** The path of a summary [line] (`new`, `handover`, `kept`), or null. */
    fun path(line: String): String? = Regex("(?:^| )path=(\\w+)").find(line)?.groupValues?.get(1)

    /** The total of a summary [line], or null when the open did not finish. */
    fun total(line: String): Long? = Regex("(?:^| )total=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull()
}
