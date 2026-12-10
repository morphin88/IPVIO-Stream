package com.ipvio.stream

/**
 * #216 / T-165: the provider groups of the TV guide in the category order of Live TV ([CatOrder]).
 * Pure logic, no Android imports, so it can be tested on the JVM.
 */
object GuideGroupLogic {
    /**
     * Groups of [all] (by [Item.group], first appearance), in the order [order] gives them. Empty when there is at most one group.
     */
    fun groups(all: List<Item>, order: (List<String>) -> List<String>): List<Pair<String, List<Item>>> {
        val byGroup = LinkedHashMap<String, ArrayList<Item>>()
        for (item in all) byGroup.getOrPut(item.group) { ArrayList() }.add(item)
        if (byGroup.size <= 1) return emptyList()
        return order(byGroup.keys.toList()).mapNotNull { g -> byGroup[g]?.let { g to it } }
    }
}
