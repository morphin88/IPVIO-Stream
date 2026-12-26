package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * The work of the live sync between reading the stored lists and writing them back (T-559). It runs on a worker, on a [Copy]
 * of the lists, and only says what to write; [LiveSync] writes it on the main thread, where the stores write too, after
 * [unchanged] has shown that nobody changed the lists in the meantime. The merge rules are in [LiveSyncLogic].
 *
 * No Android classes here (org.json is a real library in the unit tests).
 */
object LiveMergeLogic {
    enum class Kind { SET, RECENT, WATCH, FILE }

    /** One synced list: preference file (without profile suffix), key inside it (FILE = every key), rule, category. */
    class Channel(val file: String, val key: String, val kind: Kind, val cat: SyncLogic.Category, val limit: Int)

    val CHANNELS = listOf(
        Channel("ipvio_lib", "favs", Kind.SET, SyncLogic.Category.FAVORITES, 0),
        Channel("ipvio_lib", "watch", Kind.SET, SyncLogic.Category.FAVORITES, 0),
        Channel("ipvio_catfavs", "c", Kind.SET, SyncLogic.Category.FAVORITES, 0),
        Channel("ipvio_hist", "ids", Kind.RECENT, SyncLogic.Category.HISTORY, 80),
        Channel("ipvio_watch", "e", Kind.WATCH, SyncLogic.Category.HISTORY, 30),
        Channel("ipvio_eprog", "*", Kind.FILE, SyncLogic.Category.HISTORY, 400),
    )
    val FILES = CHANNELS.map { it.file }.distinct()

    /** The stored data at one moment: content of each of the [FILES] of the active profile, and the bases of all profiles. */
    class Copy(val lists: Map<String, Map<String, *>>, val bases: Map<String, *>) {
        fun list(ch: Channel): Map<String, *> = lists[ch.file].orEmpty()
    }

    /** New content of one list: keys to set and keys to remove in its file. */
    class Write(val ch: Channel, val put: Map<String, String>, val remove: Set<String> = emptySet())

    /** Result of a merge: the bases that changed (key -> text) and the lists that changed. */
    class Plan(val bases: Map<String, String>, val writes: List<Write>)

    /** Result of comparing the lists with their bases: the bases that changed, and the logs for the live file of this device. */
    class Tracked(val bases: Map<String, String>, val logs: JSONObject)

    /** Channel of a log key "ipvio_hist_p2/ids"; null for unknown keys. */
    fun channelOf(k: String): Channel? {
        val i = k.lastIndexOf('/')
        if (i <= 0) return null
        val file = SyncLogic.baseName(k.substring(0, i))
        val key = k.substring(i + 1)
        return CHANNELS.firstOrNull { it.file == file && it.key == key }
    }

    // ---- Reading a copy ----

    /** Current ids of a plain list. */
    private fun readList(copy: Copy, ch: Channel): List<String> =
        (copy.list(ch)[ch.key] as? String).orEmpty().split("\n").filter { it.isNotBlank() }

    /** Current records of a list: id -> value. */
    private fun readRecords(copy: Copy, ch: Channel): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        if (ch.kind == Kind.FILE) {
            for ((k, v) in copy.list(ch)) if (v is String && k.isNotEmpty()) m[k] = v
        } else {
            runCatching {
                val a = JSONArray(copy.list(ch)[ch.key] as? String ?: "[]")
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val id = o.optString("i")
                    if (id.isNotEmpty() && id !in m) m[id] = o.toString()
                }
            }
        }
        return m
    }

    private fun base(copy: Copy, k: String) = LiveSyncLogic.fromJsonText(copy.bases[k] as? String)

    /** The base only has to be stored when it says something new. */
    private fun MutableMap<String, String>.putNew(copy: Copy, k: String, old: LiveSyncLogic.Log, new: LiveSyncLogic.Log) {
        if (new != old || copy.bases[k] !is String) this[k] = LiveSyncLogic.toJson(new).toString()
    }

    // ---- Upload ----

    /**
     * Records the changes of the user since the last sync and builds the logs of the live file: all stored logs (all
     * profiles) of the categories [cats]. [key] = log key of a channel in the active profile.
     */
    fun track(copy: Copy, cats: Set<SyncLogic.Category>, now: Long, key: (Channel) -> String): Tracked {
        val bases = LinkedHashMap<String, String>()
        val fresh = HashMap<String, LiveSyncLogic.Log>()
        for (ch in CHANNELS) {
            if (ch.cat !in cats) continue
            val k = key(ch)
            val old = base(copy, k)
            val log = when (ch.kind) {
                Kind.SET -> LiveSyncLogic.trackSet(old, readList(copy, ch), now)
                Kind.RECENT -> LiveSyncLogic.trackRecent(old, readList(copy, ch), now)
                Kind.WATCH, Kind.FILE -> LiveSyncLogic.trackRecords(old, readRecords(copy, ch), now)
            }
            fresh[k] = log
            bases.putNew(copy, k, old, log)
        }
        val logs = JSONObject()
        for (k in copy.bases.keys + fresh.keys) {
            val ch = channelOf(k) ?: continue
            if (ch.cat !in cats) continue
            val log = fresh[k] ?: LiveSyncLogic.fromJsonText(copy.bases[k] as? String ?: continue)
            // T-622: the addresses of resume points stay on this device
            logs.put(k, LiveSyncLogic.toJson(if (ch.kind == Kind.WATCH) PortableResumeLogic.strip(log) else log))
        }
        return Tracked(bases, logs)
    }

    // ---- Merge ----

    /** Merges the logs of the other devices ([remote], one map per device) into the lists of the active profile. */
    fun plan(
        copy: Copy, remote: List<Map<String, LiveSyncLogic.Log>>, cats: Set<SyncLogic.Category>, now: Long, key: (Channel) -> String,
    ): Plan {
        val bases = LinkedHashMap<String, String>()
        val writes = ArrayList<Write>()
        for (ch in CHANNELS) {
            if (ch.cat !in cats) continue
            val k = key(ch)
            val old = base(copy, k)
            val others = remote.mapNotNull { it[k] }
            val new = when (ch.kind) {
                Kind.SET, Kind.RECENT -> {
                    val cur = readList(copy, ch)
                    val set = ch.kind == Kind.SET
                    val local = if (set) LiveSyncLogic.trackSet(old, cur, now) else LiveSyncLogic.trackRecent(old, cur, now)
                    val merged = LiveSyncLogic.merge(listOf(local) + others, now)
                    val out = if (set) LiveSyncLogic.orderedIds(merged, cur) else LiveSyncLogic.recentIds(merged, ch.limit)
                    if (out != cur) writes += Write(ch, mapOf(ch.key to out.joinToString("\n")))
                    if (set) merged else LiveSyncLogic.keepOnly(merged, out)
                }
                Kind.WATCH, Kind.FILE -> {
                    val cur = readRecords(copy, ch)
                    var merged = LiveSyncLogic.merge(listOf(LiveSyncLogic.trackRecords(old, cur, now)) + others, now)
                    // T-622: records of other devices come without address; before the base is made, or it would count as a change
                    if (ch.kind == Kind.WATCH) merged = LiveSyncLogic.Log(
                        merged.items.mapValues { (id, r) -> LiveSyncLogic.Rec(r.ts, PortableResumeLogic.fill(r.value, cur[id])) }, merged.gone
                    )
                    val out = newest(merged, ch)
                    if (ch.kind == Kind.WATCH) {
                        if (out.map { it.id to it.value } != cur.toList()) {
                            val a = JSONArray()
                            for (r in out) a.put(r.json)
                            writes += Write(ch, mapOf(ch.key to a.toString()))
                        }
                    } else {
                        val values = out.associate { it.id to it.value }
                        if (values != cur) {
                            val stored = copy.list(ch)
                            writes += Write(ch, values.filter { (id, v) -> stored[id] != v }, stored.keys - values.keys)
                        }
                    }
                    LiveSyncLogic.keepOnly(merged, out.map { it.id })
                }
            }
            bases.putNew(copy, k, old, new)
        }
        return Plan(bases, writes)
    }

    private class Own(val id: String, val value: String, val ts: Long, val json: JSONObject?)

    /**
     * The newest [Channel.limit] records, ordered by the time stored in the record itself (resume point "ts", episode
     * progress "ts|..."), like the stores do. The merge time only decides which value wins, not the order: on the first
     * sync all entries get the same merge time and the list must not be shuffled. Each record is read once.
     */
    private fun newest(merged: LiveSyncLogic.Log, ch: Channel): List<Own> {
        val all = ArrayList<Own>(merged.items.size)
        for ((id, r) in merged.items) {
            if (ch.kind == Kind.WATCH) {
                // Only entries that are real resume points of this id are written
                val o = runCatching { JSONObject(r.value) }.getOrNull() ?: continue
                if (o.optString("i") == id) all += Own(id, r.value, o.optLong("ts"), o)
            } else all += Own(id, r.value, r.value.substringBefore('|').toLongOrNull() ?: 0L, null)
        }
        all.sortWith(compareByDescending<Own> { it.ts }.thenBy { it.id })
        return all.take(ch.limit)
    }

    /**
     * True if the lists that [plan] writes are still the ones it was made from ([now] = content of a file at this moment).
     * A list that only gets a new base needs no look: what the user changed since the copy differs from that base and
     * counts as a change of the user the next time.
     */
    fun unchanged(plan: Plan, copy: Copy, now: (String) -> Map<String, *>): Boolean = plan.writes.all { w ->
        val then = copy.list(w.ch)
        val today = now(w.ch.file)
        if (w.ch.kind == Kind.FILE) today == then else today[w.ch.key] == then[w.ch.key]
    }

    // ---- Restore of a backup ----

    /**
     * Keeps the live sync and the restore of a backup apart: what was worked out from the lists before a restore must not be
     * written during or after it. Nobody waits for a whole restore (it can take seconds); the live sync gives up and starts
     * again with the restored lists.
     */
    class RestoreGate {
        private var running = 0
        private var count = 0L

        /** Before reading the lists: the ticket for [write]; null = a restore is running, try later. */
        @Synchronized
        fun ticket(): Long? = if (running > 0) null else count

        /** Runs [block] unless a restore has started since [ticket]. A restore that starts now waits for it: keep it short. */
        @Synchronized
        fun write(ticket: Long, block: () -> Unit): Boolean {
            if (running > 0 || ticket != count) return false
            block()
            return true
        }

        @Synchronized
        fun begin() { running++; count++ }

        @Synchronized
        fun end() { running-- }

        inline fun <T> restore(block: () -> T): T {
            begin()
            try { return block() } finally { end() }
        }
    }

    val gate = RestoreGate()
}
