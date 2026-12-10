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

    /** Serialised list, as stored before encryption. */
    fun toJson(entries: List<Entry>): String {
        val a = JSONArray()
        for (e in entries) a.put(JSONObject().put("name", e.name).put("url", e.url))
        return a.toString()
    }
}
