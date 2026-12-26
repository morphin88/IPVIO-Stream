package com.ipvio.stream

/** T-049d, T-390, T-403: tabs and overview sections of the Sports Hub (pure logic, no Android imports, covered by JVM tests). */
object SportHubLogic {
    /** Number of stored tab indices (protected: `ipvio_sportset` keys `start` and `hidden`). */
    const val TAB_COUNT = 8

    /**
     * T-403: the eight tabs. [index] is the value stored in `ipvio_sportset` (the same meaning as in every earlier version),
     * [id] a fixed name for settings that order or hide tabs.
     */
    enum class Tab(val index: Int, val id: String) {
        OVERVIEW(0, "overview"), LIVE(1, "live"), SCHEDULE(2, "schedule"), LEAGUES(3, "leagues"), TEAMS(4, "teams"),
        FAVORITES(5, "favorites"), CHANNELS(6, "channels"), ARCHIVE(7, "archive")
    }

    /** Screen order of the tabs. */
    val TABS: List<Tab> = listOf(Tab.OVERVIEW, Tab.LIVE, Tab.SCHEDULE, Tab.LEAGUES, Tab.TEAMS, Tab.FAVORITES, Tab.CHANNELS, Tab.ARCHIVE)

    /** T-403: the parts of the overview, in screen order, each with a fixed [id]. */
    enum class Section(val id: String) { FEATURED("featured"), LIVE("live"), UPCOMING("upcoming"), FINALS("finals"), NEWS("news") }

    val SECTIONS: List<Section> = Section.entries

    /** The tab of a stored index; an unknown one opens the overview. */
    fun tabOf(index: Int): Tab = Tab.entries.firstOrNull { it.index == index } ?: Tab.OVERVIEW

    /** Tabs that are shown, in the chosen [order]. At least one stays: if all were hidden, all are shown. */
    fun visible(hidden: Set<Int>, order: List<Tab> = TABS): List<Tab> = order.filter { it.index !in hidden }.ifEmpty { order }

    /** The tab to open: [tab] if it is shown, otherwise the first shown one. */
    fun resolve(tab: Tab, hidden: Set<Int>, order: List<Tab> = TABS): Tab = visible(hidden, order).let { if (tab in it) tab else it.first() }

    /** The tab row: the shown tabs, plus [open] while a link inside the hub has opened a hidden one (it needs a tab for the focus). */
    fun tabRow(hidden: Set<Int>, open: Tab, order: List<Tab> = TABS): List<Tab> = visible(hidden, order).let { v -> order.filter { it in v || it == open } }

    /** May the tab be switched off? The last shown one stays. */
    fun canHide(hidden: Set<Int>, tab: Tab): Boolean = tab.index in hidden || visible(hidden).size > 1

    /** The stored set after switching [tab] on or off. */
    fun withTab(hidden: Set<Int>, tab: Tab, shown: Boolean): Set<Int> = if (shown) hidden - tab.index else hidden + tab.index

    fun encode(hidden: Set<Int>): String = hidden.filter { it in 0 until TAB_COUNT }.sorted().joinToString(",")

    fun decode(text: String?): Set<Int> =
        (text ?: "").split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 0 until TAB_COUNT }.toSet()

    /** What Back does inside the Sports Hub (T-322 maintainer request, same idea as Movies and Series: one level up at a time). */
    enum class Back { PASS, TO_TAB }

    /**
     * Back while the focus is in the hub: from the content first to the chosen tab at the top ([Back.TO_TAB]); from the tab row, or when
     * the focus is not in the hub, or a page, a menu or the quick settings are open, the hub does nothing ([Back.PASS]) and Home handles it.
     */
    fun back(hubFocused: Boolean, inTabRow: Boolean, pageOpen: Boolean, quickOpen: Boolean): Back = when {
        !hubFocused || pageOpen || quickOpen || inTabRow -> Back.PASS
        else -> Back.TO_TAB
    }

    /** Is the sport (key) one the user follows? An empty selection means all sports. */
    fun sportShown(selected: Set<String>, sport: String): Boolean = selected.isEmpty() || sport in selected

    // ───────── T-404: the user's own layout ─────────

    /** Size of everything on the tabs of the hub; [id] is the stored value. */
    enum class Density(val id: Int, val scale: Float) { COMPACT(0, 1f), NORMAL(1, 1.15f), LARGE(2, 1.3f) }

    fun densityOf(id: Int): Density = Density.entries.firstOrNull { it.id == id } ?: Density.COMPACT

    /**
     * Everything the user arranges in "Customize Sports Hub", as one value (undo, reset, preview). The defaults are the hub as it was
     * before. [tabOrder] and [sectionOrder] are complete lists, [hidden] holds tab indices, [sectionsOff] section ids.
     */
    data class Layout(
        val tabOrder: List<Tab> = TABS,
        val hidden: Set<Int> = emptySet(),
        val start: Int = 0,
        val sectionOrder: List<Section> = SECTIONS,
        val sectionsOff: Set<String> = emptySet(),
        /** "Today for you" beside the featured game. */
        val yours: Boolean = true,
        val density: Int = 0,
        val crests: Boolean = true,
        val channel: Boolean = true,
        val league: Boolean = true
    ) {
        /** The tab the hub opens with. */
        val startTab: Tab get() = resolve(tabOf(start), hidden, tabOrder)
        val tabs: List<Tab> get() = visible(hidden, tabOrder)
        /** The parts of the overview that are shown, in order. */
        val sections: List<Section> get() = sectionOrder.filter { it.id !in sectionsOff }
    }

    /**
     * A stored order: the known ids of [text] in their order, unknown ones (a newer version) are dropped, and every missing one (an older
     * backup, a new entry) goes behind the entry that stands before it by default, or to the front.
     */
    fun <T : Any> order(text: String?, all: List<T>, id: (T) -> String): List<T> {
        val out = (text ?: "").split(',').mapNotNull { n -> all.firstOrNull { id(it) == n.trim() } }.distinct().toMutableList()
        all.forEachIndexed { i, x -> if (x !in out) out.add(if (i == 0) 0 else out.indexOf(all[i - 1]) + 1, x) }
        return out
    }

    fun tabOrder(text: String?): List<Tab> = order(text, TABS) { it.id }

    fun sectionOrder(text: String?): List<Section> = order(text, SECTIONS) { it.id }

    fun sectionsOff(text: String?): Set<String> = (text ?: "").split(',').map { it.trim() }.filter { n -> SECTIONS.any { it.id == n } }.toSet()

    /** Where a row of the studio points the preview: a tab, a part of the overview or the start tab. */
    fun tabKey(t: Tab): String = "tab:" + t.id
    fun sectionKey(s: Section): String = "sec:" + s.id
    const val START_KEY = "start"

    /** The tab the preview shows for the marked row: that tab (or the first shown one if it is off), else the overview. */
    fun previewTab(key: String?, l: Layout): Tab = when {
        key == null || key.startsWith("sec:") -> Tab.OVERVIEW
        key == START_KEY -> l.startTab
        else -> resolve(Tab.entries.firstOrNull { tabKey(it) == key } ?: Tab.OVERVIEW, l.hidden, l.tabOrder)
    }

    // ───────── T-403: choice of several sports ─────────

    /**
     * The choice after a press on one sport. Empty = "All sports", its own state: from there the first sport is the only one, more are
     * added, removing the last returns to all, and ticking every sport of [all] is "All sports" again.
     */
    fun toggleSport(selected: Set<String>, sport: String, all: Collection<String>): Set<String> {
        val next = if (sport in selected) selected - sport else selected + sport
        return if (all.isNotEmpty() && next.containsAll(all)) emptySet() else next
    }

    /** Stored value of the sport choice (key `sports`); empty = all. */
    fun encodeSports(selected: Set<String>): String = selected.sorted().joinToString(",")

    /** A single sport written alone is read as a choice of one; unknown names are dropped. */
    fun decodeSports(text: String?, known: Collection<String>): Set<String> =
        (text ?: "").split(',').map { it.trim() }.filter { it in known }.toSet()

    /**
     * The sports a channel stands under in "All sports channels": the one its name or group says and the ones of its shows; [other] only
     * when neither names one, so every channel is found somewhere.
     */
    fun channelSports(named: String, shows: Collection<String>, other: String): Set<String> =
        (shows + named).filter { it != other }.toSet().ifEmpty { setOf(other) }
}
