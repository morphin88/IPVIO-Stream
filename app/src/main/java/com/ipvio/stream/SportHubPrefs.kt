package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf

/**
 * T-049d: settings of the Sports Hub (Settings > Sports Hub), per profile, file `ipvio_sportset` (new, additive).
 * Which leagues are on lives in [SportLeagues]; favourite sports in [SportHubFavs].
 */
object SportHubPrefs {
    /** OK on a goal or kick-off alert jumps to a channel that shows the game. */
    var jumpOnAlert by mutableStateOf(true)
        private set
    /** Stored index of the tab that is shown when the hub is opened for the first time in a session ([SportHubLogic.tabOf]). */
    var startTab by mutableStateOf(0)
        private set
    val hiddenTabs = mutableStateListOf<Int>()
    /** T-404: the user's own order, parts, size and line content (new keys, all additive; see [SportHubLogic.Layout]). */
    var tabOrder by mutableStateOf(SportHubLogic.TABS)
        private set
    var sectionOrder by mutableStateOf(SportHubLogic.SECTIONS)
        private set
    var sectionsOff by mutableStateOf<Set<String>>(emptySet())
        private set
    var yours by mutableStateOf(true)
        private set
    var density by mutableStateOf(0)
        private set
    var rowCrests by mutableStateOf(true)
        private set
    var rowChannel by mutableStateOf(true)
        private set
    var rowLeague by mutableStateOf(true)
        private set
    /** T-262f (D5): "Hide results": finished games show "– : –" instead of the score (new key `hideResults`, additive, off by default). */
    var hideResults by mutableStateOf(false)
        private set
    /** T-713: the drawn field of a running football game (new key `field`, additive, on by default). */
    var showField by mutableStateOf(true)
        private set
    /** T-403: chosen sports of the hub (new key `sports`, additive); empty = all. */
    var sports by mutableStateOf<Set<String>>(emptySet())
        private set
    private var inited = false
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_sportset")

    fun init(c: Context) {
        if (inited) return
        inited = true
        val p = prefs(c)
        jumpOnAlert = p.getBoolean("jump", true)
        hideResults = p.getBoolean("hideResults", false)
        showField = p.getBoolean("field", true)
        startTab = p.getInt("start", 0).coerceIn(0, SportHubLogic.TAB_COUNT - 1)
        hiddenTabs.clear(); hiddenTabs.addAll(SportHubLogic.decode(p.getString("hidden", "")))
        sports = SportHubLogic.decodeSports(p.getString("sports", ""), SPORT_KEYS)
        tabOrder = SportHubLogic.tabOrder(p.getString("taborder", ""))
        sectionOrder = SportHubLogic.sectionOrder(p.getString("sections", ""))
        sectionsOff = SportHubLogic.sectionsOff(p.getString("sectionsOff", ""))
        yours = p.getBoolean("yours", true)
        density = SportHubLogic.densityOf(p.getInt("density", 0)).id
        rowCrests = p.getBoolean("rowCrests", true)
        rowChannel = p.getBoolean("rowChannel", true)
        rowLeague = p.getBoolean("rowLeague", true)
    }

    /** The arrangement as one value. */
    fun layout() = SportHubLogic.Layout(tabOrder, hidden(), startTab, sectionOrder, sectionsOff, yours, density, rowCrests, rowChannel, rowLeague)

    /** T-430: [l] in memory only, for [StudioTrial]; nothing is stored. */
    fun preview(l: SportHubLogic.Layout) {
        tabOrder = l.tabOrder; sectionOrder = l.sectionOrder; sectionsOff = l.sectionsOff; yours = l.yours
        density = l.density; rowCrests = l.crests; rowChannel = l.channel; rowLeague = l.league; startTab = l.start
        hiddenTabs.clear(); hiddenTabs.addAll(l.hidden)
    }

    /** Stores [l]; the keys `start` and `hidden` are the same as before. */
    fun apply(c: Context, l: SportHubLogic.Layout) {
        init(c)
        preview(l)
        forgetHidden()
        prefs(c).edit()
            .putString("taborder", l.tabOrder.joinToString(",") { it.id })
            .putString("sections", l.sectionOrder.joinToString(",") { it.id })
            .putString("sectionsOff", l.sectionsOff.sorted().joinToString(","))
            .putBoolean("yours", l.yours).putInt("density", l.density)
            .putBoolean("rowCrests", l.crests).putBoolean("rowChannel", l.channel).putBoolean("rowLeague", l.league)
            .putInt("start", l.start).putString("hidden", SportHubLogic.encode(l.hidden))
            .apply()
    }

    /** Back to the hub as it comes (sports, leagues, alerts and favorites are not touched). */
    fun resetLayout(c: Context) = apply(c, SportHubLogic.Layout())

    /** A tab that was switched off is not the one the hub comes back to. */
    private fun forgetHidden() { HubMemory.tab?.let { if (it.index in hiddenTabs) HubMemory.tab = null } }

    fun setHideResults(c: Context, v: Boolean) { init(c); hideResults = v; prefs(c).edit().putBoolean("hideResults", v).apply() }
    fun setShowField(c: Context, v: Boolean) { init(c); showField = v; prefs(c).edit().putBoolean("field", v).apply() }
    fun setJump(c: Context, v: Boolean) { init(c); jumpOnAlert = v; prefs(c).edit().putBoolean("jump", v).apply() }
    fun setStart(c: Context, tab: SportHubLogic.Tab) { init(c); startTab = tab.index; prefs(c).edit().putInt("start", startTab).apply() }
    fun startingTab(): SportHubLogic.Tab = layout().startTab
    fun showTab(c: Context, tab: SportHubLogic.Tab, shown: Boolean) {
        init(c)
        val next = SportHubLogic.withTab(hidden(), tab, shown)
        hiddenTabs.clear(); hiddenTabs.addAll(next)
        forgetHidden()
        prefs(c).edit().putString("hidden", SportHubLogic.encode(next)).apply()
    }
    fun pickSports(c: Context, v: Set<String>) { init(c); sports = v; prefs(c).edit().putString("sports", SportHubLogic.encodeSports(v)).apply() }
    fun hidden(): Set<Int> = hiddenTabs.toSet()

    /** Keys a stored sport choice may name: the sports of the results service and "other" (shows of the TV guide). */
    val SPORT_KEYS: List<String> get() = SportData.SPORTS.map { it.key } + SPORT_OTHER
}

/** T-403: key of the sports the results service does not know (TV guide shows and channels). */
internal const val SPORT_OTHER = "other"
