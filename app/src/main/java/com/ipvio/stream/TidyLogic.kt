package com.ipvio.stream

/** T-705 (#620): what the guided clean-up finds in a playlist and what it would change. Pure logic. */
object TidyLogic {
    /** A Live TV category: [country] is the key of [CountryTagLogic.keyOf], "" = none found (such a category is always kept). */
    class Category(val name: String, val country: String, val channels: Int, val dividers: Int)

    enum class Step { COUNTRIES, EMPTY, NAMES, DUPLICATES, EVENTS, LOGOS }

    /** What the playlist has. The flags say that a setting is on already, so its step is left out. */
    class Found(
        val categories: List<Category>, val duplicates: Int, val prefixed: Int, val events: Int, val noLogo: Int,
        val bundleOn: Boolean, val prefixesHidden: Boolean, val eventsOn: Boolean, val logosOn: Boolean
    )

    private const val DIVIDER_SIGNS = "#=*•★☆~_|▬─═■◆●▶◀<>-"

    /** A list entry that only separates: "### SPORT ###", "=== DE ===", "★★★★★". */
    fun isDivider(title: String): Boolean {
        val t = title.trim()
        if (t.length < 3) return false
        fun sign(c: Char) = c in DIVIDER_SIGNS
        return t.all { sign(it) || it == ' ' } ||
            (t.takeWhile { sign(it) }.length >= 3) ||
            (t.takeWhile { sign(it) }.length >= 2 && t.takeLastWhile { sign(it) }.length >= 2)
    }

    /** Countries of the list with their number of categories, the largest first. */
    fun countries(categories: List<Category>): List<Pair<String, Int>> =
        categories.filter { it.country.isNotEmpty() }.groupingBy { it.country }.eachCount().toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

    /** Categories that hold nothing but dividers, or nothing at all. */
    fun empty(categories: List<Category>): List<Category> = categories.filter { it.channels == it.dividers }

    /** The steps that apply to this playlist. */
    fun steps(f: Found): List<Step> = buildList {
        if (countries(f.categories).size >= 2) add(Step.COUNTRIES)
        if (empty(f.categories).isNotEmpty()) add(Step.EMPTY)
        if (!f.prefixesHidden && f.prefixed > 0) add(Step.NAMES)
        if (!f.bundleOn && f.duplicates > 0) add(Step.DUPLICATES)
        if (!f.eventsOn && f.events > 0) add(Step.EVENTS)
        if (!f.logosOn && f.noLogo > 0) add(Step.LOGOS)
    }

    /** Names of the categories to hide: those of the countries left out, and the empty ones when chosen. */
    fun toHide(categories: List<Category>, leftOut: Set<String>, hideEmpty: Boolean): List<String> =
        categories.filter { (it.country.isNotEmpty() && it.country in leftOut) || (hideEmpty && it.channels == it.dividers) }.map { it.name }

    /** What the clean-up changed, kept to undo it: the categories it hid and the switches it turned on. */
    class Done(val hidden: List<String>, val switches: Set<Step>)

    fun encode(d: Done): String = d.switches.joinToString(",") { it.name } + "\n" + d.hidden.joinToString("\n")

    fun decode(s: String?): Done? {
        if (s.isNullOrEmpty()) return null
        val lines = s.split('\n')
        val switches = lines[0].split(',').mapNotNull { n -> Step.entries.firstOrNull { it.name == n } }.toSet()
        val hidden = lines.drop(1).filter { it.isNotBlank() }
        return if (switches.isEmpty() && hidden.isEmpty()) null else Done(hidden, switches)
    }
}
