package com.ipvio.stream

/**
 * T-519: channels by id and by category of one list object, built once and shared by the screens that look channels up.
 * [warm] builds both off the main thread. Until then [find], [lookup] and [group] go over the list once instead, so a look-up
 * on the main thread never costs more than one pass. Pure logic, no Android, covered by ChannelIndexLogicTest.
 */
class ChannelIndex(val list: List<Item>) {
    @Volatile private var ids: Map<String, Item>? = null
    @Volatile private var groups: Map<String, List<Item>>? = null
    /** The first channel of every id that occurs twice (mostly empty); set before [ids] is. */
    private var firstOfTwice: Map<String, Item> = emptyMap()

    /** All channels by id (an id that occurs twice gives its last channel, as `associateBy`); builds the map when it is missing. */
    fun byId(): Map<String, Item> {
        ids?.let { return it }
        // Built outside the lock: the main thread must never wait for the build of a background thread
        val map = list.associateBy { it.id }
        val first = HashMap<String, Item>()
        if (map.size != list.size) for (i in list) if (map[i.id] !== i) first.putIfAbsent(i.id, i)
        return synchronized(this) { ids ?: map.also { firstOfTwice = first; ids = it } }
    }

    /** Channels per category, categories in the order of their first channel; builds the map when it is missing. */
    fun byGroup(): Map<String, List<Item>> {
        groups?.let { return it }
        val map = list.groupBy { it.group }
        return synchronized(this) { groups ?: map.also { groups = it } }
    }

    /** Builds both maps. Off the main thread. */
    fun warm() { byId(); byGroup() }

    /** The channels of [wanted] that are in the list, by id (the map may hold more). */
    fun lookup(wanted: Collection<String>): Map<String, Item> = ids ?: ScreenCacheLogic.byIds(wanted, list) { it.id }

    /** The first channel with [id] in the list, or null. */
    fun find(id: String): Item? {
        val map = ids ?: return list.firstOrNull { it.id == id }
        return firstOfTwice[id] ?: map[id]
    }

    /** The first of [wanted] (in their order) that is in the list, or null; its first channel, as [find]. */
    fun firstKnown(wanted: List<String>): Item? {
        ids?.let { map -> return wanted.firstNotNullOfOrNull { firstOfTwice[it] ?: map[it] } }
        val found = ScreenCacheLogic.byIds(wanted, list.asReversed()) { it.id }
        return wanted.firstNotNullOfOrNull { found[it] }
    }

    /** The channels of [group] in list order. */
    fun group(group: String): List<Item> = groups?.let { it[group].orEmpty() } ?: list.filter { it.group == group }
}

/** T-519: the indexes of the last used lists (by object identity); emptied with the other screen caches. */
object ChannelIndexes {
    private val cache = LastResults<ChannelIndex>(max = 3)
    fun of(list: List<Item>): ChannelIndex = cache.get(list) { ChannelIndex(list) }
    fun clear() = cache.clear()
}
