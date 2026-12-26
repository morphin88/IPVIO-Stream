package com.ipvio.stream

/** T-649: the two filters of "Search channels" in Live TV (pure logic, no Android). Matching as in [ChannelSearch]. */
object LiveSearchFilterLogic {
    /** A category found by "Categories only": its key in the category column, its shown name and how many channels it has. */
    data class Category(val key: String, val name: String, val count: Int)

    /**
     * The channel hits. Without "Catch-up only" as before: a blank query has no hits, except while an own list is filled
     * ([adding]). With it, only channels with an archive ([hasArchive]) are searched, so the limit of hits counts them alone,
     * and a blank query shows them all.
     */
    fun channels(
        live: List<Item>, query: String, adding: Boolean, catchupOnly: Boolean,
        hasArchive: (Item) -> Boolean, check: () -> Unit = {}
    ): List<Item> {
        val pool = if (catchupOnly) live.filter(hasArchive) else live
        return if (query.isBlank() && (adding || catchupOnly)) pool else ChannelSearch.filter(pool, query, check)
    }

    /**
     * "Categories only": the categories [keys] (in the order of the column) whose shown name holds every word of [query]; a
     * blank query shows all. With "Catch-up only" the count is the channels with an archive, and a category without one is left out.
     */
    fun categories(
        keys: List<String>, name: (String) -> String, members: (String) -> List<Item>, query: String,
        catchupOnly: Boolean, hasArchive: (Item) -> Boolean, check: () -> Unit = {}
    ): List<Category> {
        val words = ChannelSearch.normNow(query).split(' ').filter { it.isNotEmpty() }
        return keys.mapNotNull { key ->
            check()
            val shown = name(key)
            val norm = ChannelSearch.norm(shown)
            if (!words.all { it in norm }) return@mapNotNull null
            val count = if (catchupOnly) members(key).count(hasArchive) else members(key).size
            if (catchupOnly && count == 0) null else Category(key, shown, count)
        }
    }
}
