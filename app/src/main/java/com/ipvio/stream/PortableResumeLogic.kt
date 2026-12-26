package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * T-622: the stream address of a resume point contains the login of the playlist (Xtream), so it does not leave the device:
 * backups, the Drive backup and the live sync carry it empty, and playback looks it up from the list by id. What is stored on
 * this device stays as it is, and an entry that arrives without an address never takes away the address of the same entry here.
 *
 * The key "u" stays in every entry (older versions of the app require it). No Android imports.
 */
object PortableResumeLogic {
    /** Preference file (without profile suffix) and key of the resume points. */
    private const val FILE = "ipvio_watch"
    private const val KEY = "e"
    private const val URL = "u"

    /** The entries of the preference file [file] as they may leave the device. */
    fun exportable(file: String, all: Map<String, *>): Map<String, *> {
        if (SyncLogic.baseName(file) != FILE) return all
        val stored = all[KEY] as? String ?: return all
        return all + (KEY to strip(stored))
    }

    /** The stored list without addresses. A list that cannot be read is left out as a whole: nothing unchecked leaves. */
    fun strip(list: String): String = runCatching {
        val a = JSONArray(list)
        val out = JSONArray()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { out.put(it.put(URL, "")) }
        out.toString()
    }.getOrDefault("[]")

    /** The logs of one synced list as they go into the live file: every record without its address. */
    fun strip(log: LiveSyncLogic.Log): LiveSyncLogic.Log {
        val items = LinkedHashMap<String, LiveSyncLogic.Rec>()
        for ((id, r) in log.items) {
            val value = runCatching { JSONObject(r.value).put(URL, "").toString() }.getOrNull() ?: continue
            items[id] = LiveSyncLogic.Rec(r.ts, value)
        }
        return LiveSyncLogic.Log(items, log.gone)
    }

    /** Before a restore replaces the list [local] by [incoming]: entries without an address get the one stored here. */
    fun keepAddresses(incoming: String, local: String?): String = runCatching {
        val here = HashMap<String, String>()
        val l = JSONArray(local ?: return incoming)
        for (i in 0 until l.length()) l.optJSONObject(i)?.let { here.putIfAbsent(it.optString("i"), it.toString()) }
        val a = JSONArray(incoming)
        var changed = false
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val filled = fill(o.toString(), here[o.optString("i")])
            if (filled != o.toString()) { a.put(i, JSONObject(filled)); changed = true }
        }
        if (changed) a.toString() else incoming
    }.getOrDefault(incoming)

    /**
     * One entry [value] that is about to replace [local] (the entry with the same id on this device). Without an address it
     * gets the local one, but only for the same episode: the address of another episode would play the wrong one.
     * When nothing but the address differs, [local] itself is returned, so the merge sees no change.
     */
    fun fill(value: String, local: String?): String = runCatching {
        if (local == null) return value
        val v = JSONObject(value)
        val l = JSONObject(local)
        val address = l.optString(URL)
        if (v.optString(URL).isNotBlank() || address.isBlank()) return value
        if (v.optString("i") != l.optString("i") || v.optInt("s") != l.optInt("s") || v.optInt("e") != l.optInt("e")) return value
        if (sameButAddress(v, l)) local else v.put(URL, address).toString()
    }.getOrDefault(value)

    private fun sameButAddress(a: JSONObject, b: JSONObject): Boolean {
        val keys = a.keys().asSequence().toSet() - URL
        return keys == b.keys().asSequence().toSet() - URL && keys.all { a.get(it).toString() == b.get(it).toString() }
    }

    /** Why "Resume" has no address to play. */
    enum class Missing { EPISODES_NOT_LOADED, NOT_IN_LIST }

    /** [seriesLoaded]: false for a series whose episodes could not be loaded. */
    fun missing(seriesLoaded: Boolean): Missing = if (seriesLoaded) Missing.NOT_IN_LIST else Missing.EPISODES_NOT_LOADED
}
