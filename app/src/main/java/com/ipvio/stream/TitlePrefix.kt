package com.ipvio.stream

/** T-652: the shown form of a title with the settings of "Clean up titles". Reading it in a composition redraws on a change. */
object TitlePrefix {
    private class Cache(val own: String) {
        val list = TitlePrefixLogic.own(own)
        val map = java.util.concurrent.ConcurrentHashMap<String, String>()
    }

    @Volatile private var cache = Cache("")

    fun shown(title: String): String {
        if (!AppSettings.hidePrefixes) return title
        val own = AppSettings.ownPrefixes
        var c = cache
        if (c.own != own) { c = Cache(own); cache = c }
        if (c.map.size > 20_000) c.map.clear()
        return c.map.getOrPut(title) { TitlePrefixLogic.strip(title, c.list) }
    }
}

/** The title as the screen shows it; [Item.title] stays the stored one. */
val Item.shownTitle: String get() = TitlePrefix.shown(title)
