package com.ipvio.stream

/**
 * T-566: the TV guide on screen as one object. It is replaced as a whole, so a look-up meets the guide before or the one
 * after, never a half-filled one.
 */
class GuideData(
    /** Guide ID (lower case) → shows, sorted by start. */
    val progs: Map<String, List<EpgEntry>>,
    /** T-067: tvg-id (lower case) not found in the guide → guide ID matched by normalized ID or name ([EpgMatchLogic]). */
    val redirect: Map<String, String> = emptyMap(),
    /** T-067: channel ID of a channel without tvg-id → guide ID matched by its name. */
    val byItem: Map<String, String> = emptyMap(),
    /** T-153: guide ID (lower case) → logo, for the channels the guide was loaded for. */
    val icons: Map<String, String> = emptyMap()
) {
    /** Guide ID for a tvg-id: the ID itself when the guide has it, else the matched one. */
    fun keyOf(id: String): String { val l = id.lowercase(); return if (progs.containsKey(l)) l else redirect[l] ?: l }

    /** True while at least one channel has a show that is not over. */
    fun isCurrent(nowSec: Long): Boolean = progs.values.any { l -> l.isNotEmpty() && l.last().end > nowSec }

    companion object { val EMPTY = GuideData(emptyMap()) }
}

/**
 * T-566: puts the shows of several guide files, and of a new and the former guide, together without doubles. Pure logic
 * (no Android), covered by EpgMergeLogicTest. "Sorted" means as [tidy] returns it.
 */
object EpgMergeLogic {
    /** Longest show the guide takes ([epgSane]); no show that began earlier can reach into a time. */
    private const val MAX_SHOW_S = 12 * 3600L

    /** Sorted by start, one show per start: the longer one (as [cleanEpg] shows it), of equal ones the first. */
    fun tidy(list: List<EpgEntry>): List<EpgEntry> {
        val s = list.sortedBy { it.start }
        if ((1 until s.size).none { s[it].start == s[it - 1].start }) return s
        val out = ArrayList<EpgEntry>(s.size)
        for (e in s) {
            val last = out.lastOrNull()
            if (last == null || last.start != e.start) out.add(e) else if (e.end > last.end) out[out.lastIndex] = e
        }
        return out
    }

    /** True when the sorted list [have] already has a show at any moment between [start] and [end]. */
    fun covered(have: List<EpgEntry>?, start: Long, end: Long): Boolean {
        if (have.isNullOrEmpty()) return false
        var lo = 0
        var hi = have.size
        while (lo < hi) { val m = (lo + hi) ushr 1; if (have[m].start < end) lo = m + 1 else hi = m }
        var i = lo - 1
        while (i >= 0 && have[i].start > start - MAX_SHOW_S) { if (have[i].end > start) return true; i-- }
        return false
    }

    /** [have] plus the shows of [more] for the times in which [have] has none (both sorted). [have] itself when none fits. */
    fun fill(have: List<EpgEntry>?, more: List<EpgEntry>): List<EpgEntry> {
        if (have.isNullOrEmpty()) return more
        val add = more.filter { !covered(have, it.start, it.end) }
        return if (add.isEmpty()) have else (have + add).sortedBy { it.start }
    }

    /** Result of [complete]: the guide, and how many channels got a show from the former guide that is not over yet. */
    class Completed(val guide: GuideData, val channels: Int)

    /**
     * A download gave only a part of the guide ([part]): the gaps are filled from the guide [before] of the same addresses.
     * Only for the channels wanted now ([tvgIds] in lower case, [itemIds]) and only inside the time the guide keeps (1 h back,
     * [past] days for a channel with archive), so an address that never answers again leaves the guide within its 36 hours.
     */
    fun complete(part: GuideData, before: GuideData, tvgIds: Set<String>, itemIds: Set<String>, past: Map<String, Int>, nowSec: Long): Completed {
        val red = HashMap(part.redirect)
        for ((k, v) in before.redirect) if (k in tvgIds && k !in red) red[k] = v
        val byItem = HashMap(part.byItem)
        for ((k, v) in before.byItem) if (k in itemIds && k !in byItem) byItem[k] = v
        val wanted = HashSet(tvgIds)
        wanted.addAll(red.values); wanted.addAll(byItem.values)
        val progs = HashMap(part.progs)
        val icons = HashMap(part.icons)
        var n = 0
        for ((k, old) in before.progs) {
            if (k !in wanted) continue
            val from = nowSec - (past[k] ?: 0).let { if (it > 0) it * 86_400L else 3_600L }
            val left = old.filter { it.end > from }
            val have = part.progs[k]
            if (left.isEmpty()) continue
            val all = fill(have, left)
            if (all === have) continue
            progs[k] = all
            if (left.any { it.end > nowSec && !covered(have, it.start, it.end) }) n++
        }
        for ((k, v) in before.icons) if (k in wanted && k !in icons) icons[k] = v
        return Completed(GuideData(progs, red, byItem, icons), n)
    }
}
