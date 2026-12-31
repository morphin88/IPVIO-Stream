package com.ipvio.stream

/** T-636: search inside the shown Live TV category (pure logic, no Android). The matching is the one of [ChannelSearch]. */
object LiveListSearchLogic {
    /** The button stands above a channel list: not on the start page, not in the search of the category column, not above an empty list. */
    fun offered(cat: String, size: Int): Boolean = cat != LIVE_HOME && cat != LIVE_SEARCH && size > 0

    /**
     * The channels of [base] that match [query]; a blank query is the whole list. Channels of a [hidden] category are never
     * hits. [check] may throw to end a search nobody waits for any more.
     */
    fun hits(base: List<Item>, query: String, hidden: Set<String> = emptySet(), check: () -> Unit = {}): List<Item> {
        if (query.isBlank()) return base
        val pool = if (hidden.isEmpty()) base else base.filter { it.group !in hidden }
        return ChannelSearch.filter(pool, query, check)
    }
}
