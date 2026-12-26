package com.ipvio.stream

/**
 * T-567: search of the guide channel picker for one channel ([EpgOverrideLogic.search] has the rules). The comparison forms are
 * made once per guide channel and the list is sorted once, both at the first search; a letter then only goes through the
 * finished list and stops at the limit. Sorted before filtered gives the same order as filtered before sorted.
 */
class GuideChannelSearch(private val all: List<EpgOverrideLogic.GuideChannel>, private val channelName: String?) {
    private class Row(val g: EpgOverrideLogic.GuideChannel, val norm: String, val lower: String)

    private val rows: List<Row> by lazy {
        val own = EpgMatchLogic.normName(channelName)
        all.map { Row(it, EpgMatchLogic.normName(it.name), it.name.lowercase()) }
            .sortedWith(compareBy<Row>({ if (own.isNotEmpty() && it.norm == own) 0 else 1 }, { it.lower }, { it.g.id }))
    }

    /** Comparison forms of the guide IDs in the order of [rows]; only needed once something is typed. */
    private val ids: List<String> by lazy { rows.map { EpgMatchLogic.normId(it.g.id) } }

    /** [check] is called every few hundred channels and may throw to end a search nobody waits for any more. */
    fun search(query: String, limit: Int = 300, check: () -> Unit = {}): List<EpgOverrideLogic.GuideChannel> {
        val q = EpgMatchLogic.normName(query)
        val raw = query.trim().lowercase()
        val out = ArrayList<EpgOverrideLogic.GuideChannel>()
        for ((i, r) in rows.withIndex()) {
            if (out.size >= limit) break
            if (i % ChannelSearch.CHECK_EVERY == 0) check()
            val hit = (q.isEmpty() && raw.isEmpty()) ||
                (q.isNotEmpty() && (r.norm.contains(q) || ids[i].contains(q))) ||
                (raw.isNotEmpty() && (r.g.id.contains(raw) || r.lower.contains(raw)))
            if (hit) out.add(r.g)
        }
        return out
    }
}
