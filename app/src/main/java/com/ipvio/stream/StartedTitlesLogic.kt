package com.ipvio.stream

/**
 * T-563: the titles started last, so a writer that only knows the id (history, resume point, episode progress) can ask for the
 * category of a title that is not in the in-memory list. The rule is [PrivateLogic.isPrivate] with the private categories of the
 * moment of the question. Holds only what the rule reads: no episodes, no addresses.
 */
class StartedTitles(private val max: Int = 32) {
    private val byId = object : LinkedHashMap<String, Item>(16, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Item>?): Boolean = size > max
    }

    @Synchronized
    fun note(i: Item) { byId[i.id] = Item(i.id, i.kind, i.title, null, "", null, i.group, tvgId = i.tvgId) }

    /** T-706: title and category of [id] (no address), null when it was not started lately. */
    @Synchronized
    fun find(id: String): Item? = byId[id]

    @Synchronized
    fun isPrivate(id: String, keys: Set<String>, parental: Boolean): Boolean {
        if (keys.isEmpty() && !parental) return false
        return byId[id]?.let { PrivateLogic.isPrivate(it, keys, parental) } == true
    }
}
