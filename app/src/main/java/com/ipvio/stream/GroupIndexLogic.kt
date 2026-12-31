package com.ipvio.stream

/**
 * T-264 (R3): pure logic for the Live TV group index. No Android imports, covered by JVM tests.
 *
 * Idea from VesperTV (`_liveChannelsOfGroup`, `liveGroupCountShown`, `dev-notes/tv-guide-speed.md`), written for this code base:
 * the channels of each group are collected once per list and kept until the list (or the category order) changes. Opening a
 * group, counting a group or switching the playlist source then never walks the whole channel list again.
 */

/**
 * Channels per group of one list, in the order the categories are shown. [groups] keeps the playlist order inside a group.
 * The count of a group is the size of its list, so it is never recounted from the channels.
 */
class GroupIndex<T> private constructor(val groups: Map<String, List<T>>) {
    /** Channels of [group], empty for an unknown group. */
    fun channels(group: String): List<T> = groups[group].orEmpty()

    /** Number of channels in [group]. Same number as counting the channels of the whole list that carry this group. */
    fun count(group: String): Int = groups[group]?.size ?: 0

    // Source filters of this index, most recent last. A few entries: the source chooser steps through All, 1, 2, ...
    private val bySources = LinkedHashMap<Set<Int>, Map<String, List<T>>>()

    /**
     * The groups restricted to the channels whose source is in [keys]: groups without a channel of these sources are left out,
     * the order of the groups and of the channels stays. Computed once per set of sources, then handed out again.
     * An empty [keys] means all sources and gives [groups] itself.
     */
    @Synchronized
    fun forSources(keys: Set<Int>, srcOf: (T) -> Int): Map<String, List<T>> {
        if (keys.isEmpty()) return groups
        bySources.remove(keys)?.let { bySources[keys] = it; return it }
        val out = GroupIndexLogic.filterGroups(groups, keys, srcOf)
        bySources[keys] = out
        while (bySources.size > MAX_SOURCE_SETS) bySources.remove(bySources.keys.first())
        return out
    }

    companion object {
        const val MAX_SOURCE_SETS = 3

        /** One pass over [items]: channels per group, then the groups in the user's category [order] (see [GroupIndexLogic.byGroup]). */
        fun <T> build(items: List<T>, groupOf: (T) -> String, order: Map<String, Int>): GroupIndex<T> =
            GroupIndex(GroupIndexLogic.byGroup(items, groupOf, order))

        /** Wraps groups that already exist (the provider categories of the home data), no pass over any channel. */
        fun <T> of(groups: Map<String, List<T>>): GroupIndex<T> = GroupIndex(groups)
    }
}

/**
 * Key for `remember` that compares by object identity. A map or list of channels as a plain key is compared by content
 * (`Item` is a data class), which would walk every channel on every recomposition when the object is not the same one.
 */
class IdentityKey(private val ref: Any) {
    override fun equals(other: Any?): Boolean = other is IdentityKey && other.ref === ref
    override fun hashCode(): Int = System.identityHashCode(ref)
}

object GroupIndexLogic {
    /** Groups without a position in the category order come after all the others. */
    private const val NO_POSITION = 1_000_000

    /**
     * Channels per group. Same result as `items.groupBy(groupOf)` followed by a stable sort of the groups by [order]
     * (a group missing in [order] goes to the end, groups of the same position keep the order of their first channel);
     * with an empty [order] the groups stay in the order of their first channel.
     */
    fun <T> byGroup(items: List<T>, groupOf: (T) -> String, order: Map<String, Int>): Map<String, List<T>> {
        val g = LinkedHashMap<String, ArrayList<T>>()
        for (i in items) g.getOrPut(groupOf(i)) { ArrayList() }.add(i)
        if (order.isEmpty()) return g
        return g.entries.sortedBy { order[it.key] ?: NO_POSITION }.associate { it.key to it.value }
    }

    /** [groups] reduced to the channels of [keys] (by [srcOf]); empty groups are dropped, everything else keeps its order. */
    fun <T> filterGroups(groups: Map<String, List<T>>, keys: Set<Int>, srcOf: (T) -> Int): Map<String, List<T>> {
        val m = LinkedHashMap<String, List<T>>()
        for ((g, l) in groups) { val f = l.filter { srcOf(it) in keys }; if (f.isNotEmpty()) m[g] = f }
        return m
    }
}

/**
 * The category column of Live TV: which rows exist and in which order. It depends on the groups, the genre rows, the favourite
 * and hidden categories, the own channel lists and the category order, not on the selected row, so it is built once and reused
 * while the selection moves (the column recomposes for every highlighted row).
 */
object LiveCatLayoutLogic {
    /** [orderKeys] = genre rows, favourite categories, provider groups (before the user's order); [moveKeys] = all of them and the hidden groups. */
    class Layout(val orderKeys: List<String>, val moveKeys: List<String>, val names: List<String>, val anyHiddenShown: Boolean)

    /**
     * @param genreKeys every genre row that exists for this list (hidden ones included)
     * @param genresOn switch "genre categories in Live TV"
     * @param catFavs the favourite provider categories, in the order the user starred them
     * @param hidden the hidden categories (provider groups and genre rows)
     * @param groups provider groups of the shown list (only the keys count)
     * @param allGroupKeys provider groups of the whole playlist, also those a source filter leaves out
     * @param ownListKeys keys of the user's own channel lists, in their order
     * @param multiPlaylist more than one playlist: first row chooses the playlist
     * @param hasRecordings the recordings row exists
     * @param hasNew there are channels the provider added (T-632)
     * @param hasEvents channel names carry events (T-700)
     * @param sort the user's category order ([CatOrder.sorted] for Live TV)
     */
    fun build(
        genreKeys: Collection<String>, genresOn: Boolean, catFavs: List<String>, hidden: List<String>,
        groups: Map<String, Any?>, allGroupKeys: Collection<String>, ownListKeys: List<String>,
        multiPlaylist: Boolean, hasRecordings: Boolean, sort: (List<String>) -> List<String>, hasNew: Boolean = false, hasEvents: Boolean = false
    ): Layout {
        val hiddenSet = HashSet(hidden)
        val genreRows = if (genresOn) genreKeys.filter { it !in hiddenSet } else emptyList()
        val favCats = catFavs.filter { it in groups && it !in hiddenSet }
        val orderKeys = (genreRows + favCats + groups.keys.toList()).distinct()
        val moveKeys = (orderKeys + allGroupKeys.toList()).distinct()
        val anyHiddenShown = hidden.any { it in groups || it in genreKeys }
        // Internal rows start with '#'; a provider group whose name is a reserved key (an internal row, a genre key, an
        // own list key or in the '#' namespace) gets an escaped row key. Its raw name stays in orderKeys/moveKeys for CatOrder,
        // HiddenCats and CatFavs. A genre row keeps its key, also when a provider group has the same name.
        val sortedKeys = sort(orderKeys).filter { it !in hiddenSet }
        val names = (if (multiPlaylist) listOf(LIVE_PL) else emptyList()) + listOf(LIVE_HOME, LIVE_GUIDE, LIVE_SEARCH, LIVE_MULTI, FAV_CAT) +
            (if (hasRecordings) listOf(LIVE_REC) else emptyList()) + ownListKeys + listOf(LIVE_NEW_ROW, LIVE_ALL) +
            (if (hasNew) listOf(NEW_CAT) else emptyList()) +
            (if (hasEvents) listOf(EVENTS_CAT) else emptyList()) +
            sortedKeys.flatMap { k ->
                val genre = k in genreRows
                val group = k in groups
                when {
                    genre && group -> listOf(k, liveGroupKey(k)).distinct()
                    group -> listOf(liveGroupKey(k))
                    else -> listOf(k)
                }
            } + (if (anyHiddenShown) listOf(LIVE_HIDDEN) else emptyList())
        return Layout(orderKeys, moveKeys, names, anyHiddenShown)
    }
}
