package com.ipvio.stream

/**
 * T-099: the same movie or series in several languages is shown once. Pure logic, no Android imports, covered by JVM tests.
 *
 * Providers list a title once per audio language ("DE - Inception", "EN - Inception", "TR - Inception"). Parsing already
 * removes the tag from the title, so the versions share [Item.mk] (kind, cleaned title, year) and differ in [Item.lang].
 * Before, every language was its own card, so rows, categories and "Popular" showed the same title many times.
 *
 * Only the display is merged: every version stays in the playlist with its own id (history, progress, "My list" and
 * stored choices keep working). The other languages are reached from the detail page.
 */
object LangMergeLogic {
    /**
     * T-227a: title key for grouping. Hyphen, en dash and em dash count as one dash and runs of spaces as one space, so
     * "Avatar - Der Herr der Elemente" and "Avatar – Der Herr der Elemente" are the same title. Only used for grouping;
     * `Item.mk`, ids and the database `merge_key` are not changed. No other name rule (subtitles, punctuation, years):
     * different names merge only by TMDB id. One pass without regex; a key that needs no change is returned as the same object
     * (hot path: 60,000+ titles per merge call).
     */
    fun normKey(mk: String): String {
        var sb: StringBuilder? = null
        var prevSpace = false
        for (i in mk.indices) {
            val c = mk[i]
            val dash = c in '\u2010'..'\u2015' || c == '\u2212'
            val space = c.isWhitespace()
            val keep = !(dash || (space && (c != ' ' || prevSpace)))
            if (keep) { sb?.append(c) } else {
                if (sb == null) sb = StringBuilder(mk.length).append(mk, 0, i)
                if (dash) sb.append('-') else if (!prevSpace) sb.append(' ')
            }
            prevSpace = space
        }
        return sb?.toString() ?: mk
    }

    /** Group of every entry of the list, by list index (computed once per call): key and whether the group is identity based. */
    class Groups(val keys: Array<String>, val byId: BooleanArray)

    /**
     * T-227a: the group a title belongs to. A title with an identity key ([idKey], e.g. "movie:238") is in the group of that key,
     * so "Der Pate" and "The Godfather" with the same TMDB id share one. A title without one is in the group of its title key
     * [key] ("mk"); when another title with the same [key] has an identity key, it joins that group, so a language version
     * without an id still merges with its siblings. Computed once per call for every entry.
     */
    fun <T> grouper(list: List<T>, key: (T) -> String, idKey: (T) -> String?): Groups {
        val n = list.size
        val nks = arrayOfNulls<String>(n)
        val ids = arrayOfNulls<String>(n)
        val byMk = HashMap<String, String>()
        for ((i, x) in list.withIndex()) {
            val nk = normKey(key(x)); nks[i] = nk
            val id = idKey(x); ids[i] = id
            if (id != null) byMk.putIfAbsent(nk, id)
        }
        val keys = Array(n) { "" }
        val byId = BooleanArray(n)
        for (i in 0 until n) {
            val id = ids[i] ?: byMk[nks[i]!!]
            if (id != null) { keys[i] = id; byId[i] = true } else keys[i] = nks[i]!!
        }
        return Groups(keys, byId)
    }

    /**
     * Language shown for each title: the first of [pref] that has a version, otherwise the language of the first version in
     * list order. Titles that share an identity key ([idKey], T-227a) collapse to one entry, also within one language.
     * Titles known only by [key] keep every entry in the chosen language (two series with the same name, T-067), entries in
     * the other languages are left out. Order of [list] is kept. Without anything to merge the same list object is returned.
     */
    fun <T> merge(list: List<T>, key: (T) -> String, lang: (T) -> String, pref: List<String>, idKey: (T) -> String? = { null }): List<T> {
        if (list.size < 2) return list
        val groups = grouper(list, key, idKey)
        val langs = HashMap<String, Any>(list.size)   // group -> language String, or LinkedHashSet of languages
        val idCount = HashMap<String, Int>()          // identity groups: entries seen
        var multi = false
        for ((i, x) in list.withIndex()) {
            val k = groups.keys[i]
            val l = lang(x)
            if (groups.byId[i]) { val n = (idCount[k] ?: 0) + 1; idCount[k] = n; if (n == 2) multi = true }
            when (val cur = langs[k]) {
                null -> langs[k] = l
                is String -> if (cur != l) { langs[k] = linkedSetOf(cur, l); multi = true }
                is LinkedHashSet<*> -> @Suppress("UNCHECKED_CAST") (cur as LinkedHashSet<String>).add(l)
            }
        }
        if (!multi) return list   // nothing to merge: same list object, so caches keyed on it stay valid
        val chosen = HashMap<String, String>()
        for ((k, v) in langs) {
            if (v is String) { if ((idCount[k] ?: 0) > 1) chosen[k] = v; continue }
            @Suppress("UNCHECKED_CAST") val set = v as LinkedHashSet<String>
            chosen[k] = pref.firstOrNull { it in set } ?: set.first()
        }
        val taken = HashSet<String>()
        val out = ArrayList<T>(list.size)
        for ((i, x) in list.withIndex()) {
            val k = groups.keys[i]
            val c = chosen[k]
            if (c == null || (c == lang(x) && (!groups.byId[i] || taken.add(k)))) out.add(x)
        }
        return out
    }

    /**
     * Titles that exist in more than one language: group key ([grouper]) -> one entry per language (the first of each language,
     * list order). Titles in one language only are not stored (saves memory with 100,000+ titles).
     */
    fun <T> versions(list: List<T>, key: (T) -> String, lang: (T) -> String, idKey: (T) -> String? = { null }): Map<String, List<T>> {
        val groups = grouper(list, key, idKey)
        val first = HashMap<String, Any>(list.size)
        for ((i, x) in list.withIndex()) {
            val k = groups.keys[i]
            when (val cur = first[k]) {
                null -> first[k] = x as Any
                is ArrayList<*> -> {
                    @Suppress("UNCHECKED_CAST") val l = cur as ArrayList<T>
                    if (l.none { lang(it) == lang(x) }) l.add(x)
                }
                else -> {
                    @Suppress("UNCHECKED_CAST") val y = cur as T
                    if (lang(y) != lang(x)) first[k] = arrayListOf(y, x)
                }
            }
        }
        val out = HashMap<String, List<T>>()
        for ((k, v) in first) if (v is ArrayList<*>) @Suppress("UNCHECKED_CAST") out.put(k, v as List<T>)
        return out
    }

    /** Preferred languages for the shown version: the app language. */
    fun pref(appLang: String): List<String> = listOf(appLang)

    /**
     * T-356: preferred languages for the shown version: the audio language, then the second audio language, then the app
     * language. Empty settings ("Automatic", "None") are skipped, each language once. Before, only the app language counted,
     * so a user with English audio and German menus got the first version in list order (often French or Hindi).
     */
    fun pref(audio: String, audio2: String, appLang: String): List<String> =
        listOf(audio, audio2, appLang).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    /**
     * T-356: cache key of one language version of a title. Series versions on a Stalker portal share their id (the id
     * leaves the language out, so progress and lists are shared); their loaded episodes must not be.
     */
    fun versionKey(id: String, lang: String): String = if (lang.isEmpty()) id else "$id|$lang"

    /**
     * T-356: the language a series page switches to: the first preferred language ([pref]) one of its versions has, when
     * the shown version ([shown]) is not in a preferred language. Null keeps the shown version, also when the user picked
     * it by hand ([chosen]) or no version is in a preferred language.
     */
    fun preferredVersionLang(shown: String, versions: List<String>, pref: List<String>, chosen: Boolean): String? =
        if (chosen || shown in pref) null else pref.firstOrNull { it != shown && it in versions }
}
