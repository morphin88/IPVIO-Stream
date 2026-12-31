package com.ipvio.stream

/** T-707 (#616): recordings planned from the TV guide. Pure logic. Times in seconds. */
object PlannedRecLogic {
    val MINUTES = listOf(0, 2, 5, 10, 15, 30)
    const val MAX = 40
    /** A failed or missed entry stays this long in the list. */
    const val KEEP_SEC = 24 * 3600L
    /** The alarm rings this long before the recording starts. */
    const val LEAD_SEC = 30L

    enum class State { PLANNED, STARTED, FAILED, MISSED }

    /** [url] is the encrypted stream address. [start] and [end] are those of the show; [before] and [after] in minutes. */
    data class Entry(
        val chId: String, val channel: String, val title: String, val start: Long, val end: Long,
        val before: Int, val after: Int, val url: String, val state: State = State.PLANNED
    ) {
        val begin: Long get() = start - before * 60L
        val until: Long get() = end + after * 60L
        val key: String get() = "$chId@$start"
    }

    /** Only a show that has not started yet can be planned. */
    fun canPlan(start: Long, now: Long): Boolean = start > now + LEAD_SEC

    /** Waiting or running entries whose time cuts across [e]: a second connection to the provider would be needed. */
    fun overlapping(list: List<Entry>, e: Entry): List<Entry> =
        list.filter { it.key != e.key && (it.state == State.PLANNED || it.state == State.STARTED) && it.begin < e.until && e.begin < it.until }

    fun add(list: List<Entry>, e: Entry): List<Entry> = (list.filter { it.key != e.key } + e).sortedBy { it.begin }.take(MAX)

    /** To start now: planned, its time has come and the show is not over. */
    fun due(list: List<Entry>, now: Long): List<Entry> =
        list.filter { it.state == State.PLANNED && it.begin - LEAD_SEC <= now && now < it.until }

    /** Planned entries whose time passed unused become missed; old failed, missed and finished ones are dropped. */
    fun tidy(list: List<Entry>, now: Long): List<Entry> = list.mapNotNull {
        when {
            it.state == State.STARTED && now >= it.until -> null
            it.state == State.PLANNED && now >= it.until -> it.copy(state = State.MISSED).takeIf { e -> now - e.until < KEEP_SEC }
            (it.state == State.FAILED || it.state == State.MISSED) && now - it.until >= KEEP_SEC -> null
            else -> it
        }
    }

    /** When the next alarm has to ring, or null. */
    fun nextAlarm(list: List<Entry>, now: Long): Long? =
        list.filter { it.state == State.PLANNED && now < it.until }.minOfOrNull { maxOf(it.begin - LEAD_SEC, now + 5) }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')

    fun encode(list: List<Entry>): String = list.joinToString("\n") {
        listOf(clean(it.chId), clean(it.channel), clean(it.title), it.start, it.end, it.before, it.after, clean(it.url), it.state.name).joinToString("\t")
    }

    fun decode(s: String?): List<Entry> = s.orEmpty().split('\n').mapNotNull { line ->
        val p = line.split('\t')
        if (p.size != 9) return@mapNotNull null
        val start = p[3].toLongOrNull(); val end = p[4].toLongOrNull()
        val before = p[5].toIntOrNull(); val after = p[6].toIntOrNull()
        val state = State.entries.firstOrNull { it.name == p[8] }
        if (start == null || end == null || before == null || after == null || state == null) null
        else Entry(p[0], p[1], p[2], start, end, before, after, p[7], state)
    }
}
