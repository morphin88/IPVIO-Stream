package com.ipvio.stream

import java.net.URLDecoder
import java.net.URLEncoder
import java.text.Normalizer

/**
 * Pure logic of the content choice (T-109a, plan docs/tasks/T-109-playlist-setup-choice.md): folders of category names,
 * the search key, the selection model and the stored form of a choice. No Android, testable on the JVM.
 */
object ContentChoiceLogic {

    /** A folder of categories: its label and the category names inside (in playlist order). */
    data class Folder(val label: String, val members: List<String>)

    /**
     * Folders by common beginning. First the prefix before a separator ("4K| SPORTS", "NETFLIX - MOVIES", see
     * [GroupPatternLogic]); then the first word when at least two categories share it ("NETFLIX MOVIES", "NETFLIX SERIES").
     * A folder needs at least [minSize] categories; the rest are returned as single rows.
     */
    fun folders(names: List<String>, minSize: Int = 2): Pair<List<Folder>, List<String>> {
        val byLabel = LinkedHashMap<String, MutableList<String>>()
        val single = ArrayList<String>()
        for (n in names) {
            val label = GroupPatternLogic.split(n)?.prefix ?: firstWord(n)
            if (label == null) single.add(n) else byLabel.getOrPut(label) { ArrayList() }.add(n)
        }
        val folders = ArrayList<Folder>()
        for ((label, members) in byLabel) {
            if (members.size >= minSize) folders.add(Folder(label, members)) else single.addAll(members)
        }
        // Folders by size, largest first; the order of the single rows stays the playlist order
        folders.sortByDescending { it.members.size }
        val order = names.withIndex().associate { it.value to it.index }
        single.sortBy { order[it] ?: Int.MAX_VALUE }
        return folders to single
    }

    /** The first word of a name when it is a plain word ("4K|" and "24/7:" give "4K" and "24/7"), otherwise null. */
    private fun firstWord(name: String): String? {
        val w = name.trim().substringBefore(' ').trimEnd('|', ':', '-', '–').uppercase()
        if (w.length < 2 || !w.all { it.isLetterOrDigit() || it == '/' }) return null
        return w
    }

    /** Search key: lower case, no accents, single spaces. "Kinder" and "kínder" give the same key. */
    fun searchKey(s: String): String {
        val plain = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        return plain.lowercase().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
    }

    /** True when every word of [query] is part of the search key of [name]. An empty query matches everything. */
    fun matches(name: String, query: String): Boolean {
        val q = searchKey(query)
        if (q.isEmpty()) return true
        val key = searchKey(name)
        return q.split(' ').all { key.contains(it) }
    }

    /** Folder state from the members' selection. */
    enum class State { ALL, SOME, NONE }

    fun folderState(members: List<String>, kept: (String) -> Boolean): State {
        val n = members.count(kept)
        return when {
            n == 0 -> State.NONE
            n == members.size -> State.ALL
            else -> State.SOME
        }
    }

    /**
     * The selection: the categories the user dropped ([excluded]). Everything else is kept (plan decision 3: unknown
     * categories are kept by default). Select all / none act on what is visible ([visible]).
     */
    class Selection(excluded: Set<String> = emptySet()) {
        private val dropped = HashSet(excluded)
        fun isKept(name: String): Boolean = name !in dropped
        fun toggle(name: String) { if (!dropped.remove(name)) dropped.add(name) }
        fun selectAll(visible: List<String>) { visible.forEach { dropped.remove(it) } }
        fun selectNone(visible: List<String>) { dropped.addAll(visible) }
        fun excluded(): Set<String> = HashSet(dropped)
        fun keptCount(all: List<String>): Int = all.count { it !in dropped }
    }

    /** Stored form of the dropped categories: URL-encoded, comma separated (names may contain commas). */
    fun encode(excluded: Set<String>): String =
        excluded.sorted().joinToString(",") { URLEncoder.encode(it, "UTF-8") }

    fun decode(s: String?): Set<String> =
        (s ?: "").split(",").filter { it.isNotEmpty() }.map { URLDecoder.decode(it, "UTF-8") }.toSet()

    // ---- T-109c: the choice made before a load ----

    /** A category of a scanned list: its name as the parser reads it, the main kind, the entries and the detected language. */
    data class Category(val name: String, val kind: Kind, val count: Int, val lang: String)

    /** Languages found in the scan with their number of categories and entries, largest first; "no language" last. */
    class LangRow(val code: String, val categories: Int, val entries: Int)

    fun languageRows(cats: List<Category>): List<LangRow> =
        cats.groupBy { it.lang }
            .map { (l, c) -> LangRow(l, c.size, c.sumOf { it.count }) }
            .sortedWith(compareBy<LangRow>({ it.code == LangTagLogic.UNKNOWN }, { -it.entries }, { it.code }))

    /**
     * Languages that start selected: the app language and English when the list has them; if it has neither, every language
     * (nothing may disappear without the user choosing it).
     */
    fun preselectLanguages(cats: List<Category>, appLang: String): Set<String> {
        val found = cats.map { it.lang }.filter { it != LangTagLogic.UNKNOWN }.toSet()
        val pre = found.filterTo(HashSet()) { it == appLang || it == "en" }
        return if (pre.isEmpty()) found else pre
    }

    /**
     * The categories to leave out: every category whose detected language is not chosen. Categories without a language
     * ([LangTagLogic.UNKNOWN]) are never dropped here (step 2 decides on them); [dropped] are the ones the user unchecked there.
     */
    fun excludedFor(cats: List<Category>, chosenLangs: Set<String>, dropped: Set<String>): Set<String> {
        val out = HashSet<String>(dropped)
        for (c in cats) if (c.lang != LangTagLogic.UNKNOWN && c.lang !in chosenLangs) out.add(c.name)
        return out
    }

    /** One line for the summary: kept categories and entries after the choice. */
    fun keptSummary(cats: List<Category>, excluded: Set<String>): Pair<Int, Int> {
        val k = cats.filter { it.name !in excluded }
        return k.size to k.sumOf { it.count }
    }

    /** Short id of a choice (changes with it): the number part of the pseudo code `~cut:<id>`. */
    fun choiceId(excluded: Set<String>): String = Integer.toHexString(encode(excluded).hashCode()) + "." + excluded.size

    /** Rows of step 2 for one filter: [kind] null = all kinds; the search words must all match. */
    fun visibleNames(cats: List<Category>, kind: Kind?, query: String): List<String> =
        cats.filter { (kind == null || it.kind == kind) && matches(it.name, query) }.map { it.name }

    /**
     * Same as [visibleNames] with the search keys made once ([keys] = name to [searchKey]): used by the screen, so typing
     * filters thousands of names without normalising each name again. Every word of the query must be part of the key;
     * special characters and prefixes ("24/7", "EU | DE", "|") are kept, only case and accents are ignored.
     */
    fun visible(cats: List<Category>, keys: Map<String, String>, kind: Kind?, query: String): List<String> {
        val words = searchKey(query).split(' ').filter { it.isNotEmpty() }
        return cats.filter { c -> (kind == null || c.kind == kind) && words.all { w -> keys[c.name]?.contains(w) == true } }.map { it.name }
    }

    /** Is at least one category of [lang] kept? (The state of a language tile.) */
    fun languageKept(cats: List<Category>, excluded: Set<String>, lang: String): Boolean =
        cats.any { it.lang == lang && it.name !in excluded }

    /** Language tile pressed: a language with kept categories is dropped completely, otherwise all its categories are kept. */
    fun toggleLanguage(cats: List<Category>, excluded: Set<String>, lang: String): Set<String> {
        val names = cats.filter { it.lang == lang }.map { it.name }
        return if (languageKept(cats, excluded, lang)) excluded + names else excluded - names.toSet()
    }

    /** Keep ([keep] = true) or drop the categories [names]. Select all / none act on what the search shows. */
    fun setKept(excluded: Set<String>, names: Collection<String>, keep: Boolean): Set<String> =
        if (keep) excluded - names.toSet() else excluded + names

    /** Categories of a scan that were not in the scan of the last choice ([known]): they are kept until the user drops them. */
    fun newCategories(cats: List<Category>, known: Set<String>): List<Category> =
        if (known.isEmpty()) emptyList() else cats.filter { it.name !in known }
}

/**
 * T-109c: the categories left out of a playlist while it is read (parser, cache, window). The set travels by id inside the
 * hidden-language set as the pseudo code `~cut:<id>` ([LangTagLogic.CUT_PREFIX]), so a changed choice makes stored caches
 * and databases invalid like a changed language does. Only the app registers the sets ([register]); readers ask [of] once
 * per read, never per entry.
 */
object CategoryCut {
    private val byId = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()

    /** The pseudo code for [excluded] (null when nothing is left out); remembers the set for [of]. */
    fun register(excluded: Set<String>): String? {
        if (excluded.isEmpty()) return null
        val id = ContentChoiceLogic.choiceId(excluded)
        byId[id] = HashSet(excluded)
        return LangTagLogic.CUT_PREFIX + id
    }

    /** The categories left out for this hidden set, or null when it carries no choice. One matcher per reader (not shared). */
    fun of(hidden: Set<String>): CutSet? {
        if (hidden.isEmpty()) return null
        for (h in hidden) if (h.startsWith(LangTagLogic.CUT_PREFIX)) return byId[h.substring(LangTagLogic.CUT_PREFIX.length)]?.let { CutSet(it) }
        return null
    }
}

/**
 * T-109e: the category names the user dropped, matched as the parser reads them. The names may come from the provider's
 * category list (before the download) or from the list itself (after it): spelling can differ in case, spaces and quotes, so
 * a name also matches through [LoadLogic.normGroup]. Entries of one category follow each other: the last answer is kept.
 */
class CutSet(val names: Set<String>) {
    private val norm: Set<String> = names.mapTo(HashSet()) { LoadLogic.normGroup(it) }
    private var lastG: String? = null
    private var lastR = false

    operator fun contains(group: String): Boolean {
        if (group == lastG) return lastR
        val r = group in names || LoadLogic.normGroup(group) in norm
        lastG = group; lastR = r
        return r
    }
}
