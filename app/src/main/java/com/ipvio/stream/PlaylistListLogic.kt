package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * T-175 (issue #255, topic 2): reading, merging and keeping the stored playlist list when the Android keystore is not ready
 * right after a box start. Uses org.json only (available in JVM tests through the test dependency; no Android classes).
 */
object PlaylistListLogic {
    /** Name and address of one stored playlist. */
    data class Entry(val name: String, val url: String)

    /** Entries of a stored list. A damaged entry is skipped, the entries after it are kept. A damaged array gives an empty list. */
    fun parse(json: String?): List<Entry> {
        if (json == null) return emptyList()
        val a = try { JSONArray(json) } catch (e: Exception) { return emptyList() }
        val out = ArrayList<Entry>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val name = o.optString("name", "")
            val url = o.optString("url", "")
            if (url.isNotBlank()) out.add(Entry(name.ifBlank { url }, url))
        }
        return out
    }

    /** [current] followed by the recovered entries whose address is not in it yet (same address = same playlist). */
    fun merge(current: List<Entry>, recovered: List<Entry>): List<Entry> {
        val seen = HashSet<String>()
        current.forEach { seen.add(it.url.trim()) }
        val out = ArrayList(current)
        for (r in recovered) if (seen.add(r.url.trim())) out.add(r)
        return out
    }

    /** Stored copies that could not be read: a JSON array of tokens. */
    fun stashTokens(stash: String?): List<String> {
        if (stash == null) return emptyList()
        val a = try { JSONArray(stash) } catch (e: Exception) { return emptyList() }
        return (0 until a.length()).mapNotNull { a.optString(it, "").ifEmpty { null } }
    }

    /** [token] added to the stash text; a token that is in it already is not added twice. */
    fun stashAdd(stash: String?, token: String): String {
        val l = stashTokens(stash)
        return JSONArray(if (token in l) l else l + token).toString()
    }

    /** The stash text without [token]; null when nothing is left. */
    fun stashRemove(stash: String?, token: String): String? {
        val l = stashTokens(stash).filter { it != token }
        return if (l.isEmpty()) null else JSONArray(l).toString()
    }

    /**
     * T-548 (#367): index of the active playlist after recovered playlists joined. [current] = the list in memory before that. When it
     * has entries, its active playlist stays ([active]). When it was empty (keystore late at the start), the stored choice counts:
     * [storedActive] is an index into [stored], the list saved last. Before, it was cut to 0 and the first playlist became the active one.
     */
    fun activeAfterRecovery(current: List<Entry>, active: Int, stored: List<Entry>, storedActive: Int, merged: List<Entry>): Int {
        val old = if (current.isNotEmpty()) current.getOrNull(active) else stored.getOrNull(storedActive)
        val at = if (old == null) -1 else merged.indexOfFirst { it.url.trim() == old.url.trim() }
        return if (at >= 0) at else (if (current.isNotEmpty()) active else storedActive).coerceIn(0, maxOf(merged.size - 1, 0))
    }

    /** Is playlist [i] on screen next to the main one? Then the screen has to be rebuilt when it changes or goes. */
    fun <K> shownBesideMain(i: Int, active: Int, key: K, shown: Set<K>): Boolean = i != active && key in shown

    /**
     * T-548: index of the active playlist after entry [removed] was taken out and [left] playlists are left. The same playlist stays
     * active; when it was the removed one, the next one follows (the last one when there is none).
     */
    fun activeAfterRemoval(active: Int, removed: Int, left: Int): Int =
        (if (removed < active) active - 1 else active).coerceIn(0, maxOf(left - 1, 0))

    /** T-548: does [PlaylistStore.retryUnreadable] try again? [done] = every copy was read or none is left, [long] = the retries of the start. */
    fun retryAgain(done: Boolean, long: Boolean, tries: Int): Boolean = !done && long && tries < RETRIES

    /** Tries at the start, 5 s apart. */
    const val RETRIES = 12

    /** Serialised list, as stored before encryption. */
    fun toJson(entries: List<Entry>): String {
        val a = JSONArray()
        for (e in entries) a.put(JSONObject().put("name", e.name).put("url", e.url))
        return a.toString()
    }
}
