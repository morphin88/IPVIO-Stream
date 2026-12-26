package com.ipvio.stream

import android.content.Context

/**
 * T-109c: the content choice of one playlist: the categories the user left out when the playlist was added (or later changed).
 * Stored per playlist in the existing `ipvio` preferences under `pl_choice_<hash of the address>` (new keys only; nothing
 * renamed). No entry = no choice = the playlist loads as before. The pure part is in [ContentChoiceLogic].
 */
object ContentChoiceStore {
    private fun prefs(c: Context) = c.getSharedPreferences("ipvio", Context.MODE_PRIVATE)
    private fun key(url: String) = "pl_choice_" + (PlaylistLogic.normalizeUrl(url) ?: url.trim()).hashCode()

    // withMode asks for every build and cache read: decode a stored text once
    @Volatile private var memo: Pair<String, Set<String>>? = null

    /** The categories left out for [url], or null when the playlist has no choice. */
    fun get(c: Context, url: String): Set<String>? {
        val raw = prefs(c).getString(key(url), null) ?: return null
        memo?.let { if (it.first == raw) return it.second }
        val set = ContentChoiceLogic.decode(raw)
        memo = raw to set
        return set
    }

    /**
     * Stores the choice and the names of all categories seen ([seen], one per line in a small file next to the stored list), so
     * a later look at the list can tell which categories are new. An empty [excluded] is "keep everything": no choice stored.
     */
    fun set(c: Context, url: String, excluded: Set<String>, seen: Collection<String> = emptyList(), onlyChosen: Boolean = false) {
        if (seen.isNotEmpty()) runCatching { seenFile(c, url).writeText(seen.joinToString("\n")) }
        if (excluded.isEmpty()) { prefs(c).edit().remove(key(url)).remove(key(url) + "_only").apply(); return }
        prefs(c).edit().putString(key(url), ContentChoiceLogic.encode(excluded)).putBoolean(key(url) + "_only", onlyChosen).apply()
    }

    /** T-109d: this choice was made before the download and the stored list holds only the chosen categories. */
    fun onlyChosen(c: Context, url: String): Boolean = prefs(c).getBoolean(key(url) + "_only", false)

    /** Category names seen when the choice was made (empty when unknown). */
    fun seen(c: Context, url: String): Set<String> =
        runCatching { seenFile(c, url).readLines().filter { it.isNotEmpty() }.toHashSet() }.getOrDefault(emptySet())

    /**
     * S16-14: copies the choice of [from], with its list of seen categories, to [to]: before the list of the new address is
     * read. Returns the step that takes the copy back (the new address did not load), or null when [from] has no choice.
     */
    fun carry(c: Context, from: String, to: String): (() -> Unit)? {
        val p = prefs(c)
        val a = key(from)
        val b = key(to)
        val choice = p.getString(a, null) ?: return null
        if (a == b) return null
        val before = p.getString(b, null)
        val beforeOnly = p.getBoolean(b + "_only", false)
        val seenBefore = runCatching { seenFile(c, to).takeIf { it.exists() }?.readText() }.getOrNull()
        p.edit().putString(b, choice).putBoolean(b + "_only", onlyChosen(c, from)).apply()
        runCatching { seenFile(c, from).takeIf { it.exists() }?.copyTo(seenFile(c, to), overwrite = true) }
        return {
            val e = p.edit()
            if (before == null) e.remove(b).remove(b + "_only") else e.putString(b, before).putBoolean(b + "_only", beforeOnly)
            e.apply()
            runCatching { if (seenBefore == null) seenFile(c, to).delete() else seenFile(c, to).writeText(seenBefore) }
        }
    }

    fun clear(c: Context, url: String) {
        prefs(c).edit().remove(key(url)).remove(key(url) + "_only").apply()
        runCatching { seenFile(c, url).delete() }
    }

    private fun seenFile(c: Context, url: String) = java.io.File(c.filesDir, key(url) + ".cats")
}
