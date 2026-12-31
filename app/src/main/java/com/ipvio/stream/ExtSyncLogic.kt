package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject

/**
 * T-690 (#576): the live sync of everything beyond favorites and history: playlists, own lists, hidden items, order, TV guide,
 * profiles and settings. Every area becomes a [LiveSyncLogic.Log] (id -> time and value), so the merge rules are the same.
 *
 * Two kinds of channels:
 * - with [Channel.removals] a removed entry is removed on the other devices too (hidden categories, own lists, ...),
 * - without (playlists, profiles, settings) nothing is ever removed by the sync. What was removed here is only remembered
 *   here, so it does not come back; the other devices are not told.
 *
 * A device that joins an area (no base yet) keeps its own entries. Where another device already has the same entry, that
 * value wins.
 *
 * No Android classes here (org.json is a real library in the unit tests).
 */
object ExtSyncLogic {
    enum class Category(val pref: String) {
        PLAYLISTS("auto_x_playlists"), LISTS("auto_x_lists"), HIDDEN("auto_x_hidden"), ORDER("auto_x_order"),
        EPG("auto_x_epg"), PROFILES("auto_x_profiles"), SETTINGS("auto_x_settings")
    }

    /** Stored content of one preference file (or of the virtual file [PLAYLIST_FILE]). */
    class Files(private val load: (String) -> Map<String, *>) {
        private val copies = HashMap<String, MutableMap<String, Any?>>()
        fun get(file: String): MutableMap<String, Any?> =
            copies.getOrPut(file) { LinkedHashMap<String, Any?>().also { m -> for ((k, v) in load(file)) m[k] = v } }
    }

    /** How an area is read from a stored file and written back. */
    interface Codec {
        /** id -> value, in the stored order. */
        fun read(all: Map<String, Any?>): LinkedHashMap<String, String>
        /** The keys to change so the file holds [want]; null = remove the key. Only what differs. */
        fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?>
    }

    // ---- Codecs ----

    /** Typed preference value as text and back ("b:true", "i:3", ...). */
    fun encodeValue(v: Any?): String? = when (v) {
        is String -> "s:$v"
        is Boolean -> "b:$v"
        is Int -> "i:$v"
        is Long -> "l:$v"
        is Float -> "f:$v"
        else -> null
    }

    fun decodeValue(s: String): Any? {
        if (s.length < 2 || s[1] != ':') return null
        val v = s.substring(2)
        return when (s[0]) {
            's' -> v
            'b' -> v == "true"
            'i' -> v.toIntOrNull()
            'l' -> v.toLongOrNull()
            'f' -> v.toFloatOrNull()
            else -> null
        }
    }

    /** Single settings: one entry per preference key. [allowed] null = every key. */
    class Keys(private val allowed: Set<String>?) : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            for (k in all.keys.sorted()) {
                if (allowed != null && k !in allowed) continue
                out[k] = encodeValue(all[k]) ?: continue
            }
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            val cur = read(all)
            for ((k, v) in want) {
                if ((allowed != null && k !in allowed) || cur[k] == v) continue
                out[k] = decodeValue(v) ?: continue
            }
            // Only where removals count: elsewhere [want] still holds everything stored here
            for (k in cur.keys) if (k !in want) out[k] = null
            return out
        }
    }

    /** A key holding tokens joined by [sep]: the stored order stays, new tokens go to the end ([front]: to the start). */
    class Lines(private val key: String, private val sep: Char = '\n', private val front: Boolean = false) : Codec {
        private fun tokens(all: Map<String, Any?>) = (all[key] as? String).orEmpty().split(sep).filter { it.isNotBlank() }

        override fun read(all: Map<String, Any?>) = LinkedHashMap<String, String>().also { m -> for (t in tokens(all)) m[t] = "" }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val cur = tokens(all)
            val kept = cur.filter { it in want }.distinct()
            val fresh = want.keys.filter { it !in kept && sep !in it }.sorted()
            val out = if (front) fresh + kept else kept + fresh
            return if (out == cur) emptyMap() else mapOf(key to out.joinToString(sep.toString()))
        }
    }

    /** Own channel lists (`ipvio_chlists`): one entry per list and one per channel in it, so two devices can add to one list. */
    class ChannelLists : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            for (l in ChannelListLogic.decode(all["l"] as? String)) {
                out[l.name] = ""
                for (ch in l.ids) out[l.name + "\t" + ch] = ""
            }
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val cur = ChannelListLogic.decode(all["l"] as? String)
            val names = want.keys.filter { '\t' !in it }
            val channels = HashMap<String, LinkedHashSet<String>>()
            for (k in want.keys) {
                val i = k.indexOf('\t')
                if (i > 0) channels.getOrPut(k.substring(0, i)) { LinkedHashSet() }.add(k.substring(i + 1))
            }
            val wanted = names.toHashSet()
            var next = (cur.maxOfOrNull { it.id } ?: 0) + 1
            val out = ArrayList<ChList>()
            for (l in cur) {
                if (l.name !in wanted) continue
                val set = channels[l.name].orEmpty()
                val kept = l.ids.filter { it in set }
                val known = kept.toHashSet()
                out += ChList(l.id, l.name, kept + set.filter { it !in known }.sorted())
            }
            val have = cur.mapTo(HashSet()) { it.name }
            for (n in names.filter { it !in have }.sorted()) out += ChList(next++, n, channels[n].orEmpty().sorted())
            val text = ChannelListLogic.encode(out)
            return if (text == ChannelListLogic.encode(cur)) emptyMap() else mapOf("l" to text)
        }
    }

    /** Sublist definitions (`ipvio`, key "sublists"): one entry per playlist and name. */
    class Sublists : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            for ((hash, list) in SublistStore.decodeAll(all["sublists"] as? String)) {
                for (d in list) out["$hash\t${d.name}"] = d.encode()
            }
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val cur = read(all)
            if (cur == want) return emptyMap()
            val old = SublistStore.decodeAll(all["sublists"] as? String)
            val result = LinkedHashMap<Int, List<SublistDef>>()
            val hashes = LinkedHashSet<Int>(old.keys)
            want.keys.forEach { k -> k.substringBefore('\t').toIntOrNull()?.let { hashes += it } }
            for (h in hashes) {
                val kept = old[h].orEmpty().mapNotNull { d -> want["$h\t${d.name}"]?.let { SublistDef.decode(it) } }
                val have = old[h].orEmpty().mapTo(HashSet()) { it.name }
                val fresh = want.entries.filter { it.key.substringBefore('\t') == h.toString() && it.key.substringAfter('\t') !in have }
                    .sortedBy { it.key }.mapNotNull { SublistDef.decode(it.value) }
                result[h] = kept + fresh
            }
            return mapOf("sublists" to SublistStore.encodeAll(result))
        }
    }

    /** Own TV guide choice per channel (`ipvio_epgmap`, key "map"). */
    class GuideMap : Codec {
        override fun read(all: Map<String, Any?>) =
            LinkedHashMap<String, String>().also { m -> for ((k, v) in EpgOverrideLogic.decode(all["map"] as? String).toSortedMap()) m[k] = v }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> =
            if (read(all) == want) emptyMap() else mapOf("map" to EpgOverrideLogic.encode(want))
    }

    /** T-728: guide time offset per channel (`ipvio_epgmap`, key "shift"). */
    class GuideOffsets : Codec {
        override fun read(all: Map<String, Any?>) =
            LinkedHashMap<String, String>().also { m -> for ((k, v) in EpgOffsetLogic.decode(all["shift"] as? String).toSortedMap()) m[k] = v.toString() }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> =
            if (read(all) == want) emptyMap()
            else mapOf("shift" to EpgOffsetLogic.encode(want.mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap()))
    }

    /** Channels chosen for a game (`ipvio_sportfix`, key "m"): one entry per game and channel. */
    class SportFix : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            for ((game, ids) in SportFixLogic.parse(all["m"] as? String ?: "")) for (id in ids) out["$game\t$id"] = ""
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val cur = read(all)
            if (cur.keys == want.keys) return emptyMap()
            val out = LinkedHashMap<String, ArrayList<String>>()
            for (k in cur.keys.filter { it in want } + want.keys.filter { it !in cur }.sorted()) {
                val i = k.indexOf('\t')
                if (i > 0) out.getOrPut(k.substring(0, i)) { ArrayList() }.add(k.substring(i + 1))
            }
            return mapOf("m" to SportFixLogic.encode(out))
        }
    }

    /**
     * Order of the favorites or the watch list: one entry holding the whole order. Writing only moves what is there, it never
     * adds or removes (the entries themselves travel with "Favorites and lists").
     */
    class Order(private val key: String) : Codec {
        private fun ids(all: Map<String, Any?>) = (all[key] as? String).orEmpty().split("\n").filter { it.isNotBlank() }

        override fun read(all: Map<String, Any?>) = LinkedHashMap<String, String>().also {
            val l = ids(all)
            if (l.isNotEmpty()) it[key] = l.joinToString("\n")
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val order = want[key]?.split("\n") ?: return emptyMap()
            val cur = ids(all)
            val place = HashMap<String, Int>()
            order.forEachIndexed { i, id -> if (id !in place) place[id] = i }
            // Entries the other order does not know stay at the end, in their own order (the sort is stable)
            val out = cur.sortedBy { place[it] ?: Int.MAX_VALUE }
            return if (out == cur) emptyMap() else mapOf(key to out.joinToString("\n"))
        }
    }

    /**
     * The Kids profiles of this device (`ipvio_profiles`, key "kids": "2,3"; T-688, absent in versions without them). They take no
     * part in the sync: another device would show one as a normal profile without limits, and a normal profile with the same
     * number must not change it.
     */
    fun kidsIds(stored: String?): Set<Int> = stored.orEmpty().split(",").mapNotNullTo(HashSet()) { it.trim().toIntOrNull() }

    /** The profiles whose areas are synced: all of [ids] but the Kids profiles. */
    fun syncedProfiles(ids: List<Int>, kids: String?): List<Int> = kidsIds(kids).let { k -> ids.filter { it !in k } }

    /** Profile numbers and names (`ipvio_profiles`) without the Kids profiles. Never removes a profile. */
    class ProfileNames : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            val kids = kidsIds(all["kids"] as? String)
            for (id in ProfileFilesLogic.ids(all["ids"] as? String)) if (id !in kids) out[id.toString()] = all["name_$id"] as? String ?: ""
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            val ids = ProfileFilesLogic.ids(all["ids"] as? String).toMutableList()
            val kids = kidsIds(all["kids"] as? String)
            for ((k, name) in want.entries.sortedBy { it.key }) {
                val id = k.toIntOrNull()?.takeIf { it in 0..MAX_ID && it !in kids } ?: continue
                if (id !in ids) {
                    if (ids.size >= MAX_PROFILES) continue
                    ids += id
                    out["ids"] = ids.joinToString(",")
                }
                if (name.isNotBlank() && all["name_$id"] != name) out["name_$id"] = name.take(20)
            }
            return out
        }
    }

    /** `Profiles.MAX`; the number of a profile stays small (it grows only when profiles are deleted and added). */
    const val MAX_PROFILES = 5
    private const val MAX_ID = 999

    /**
     * Playlists as the virtual file [PLAYLIST_FILE] with one key "list": the JSON array of `PlaylistStore.exportLists`.
     * The id is the address. Playlists from a file stay on their device. Never removes a playlist.
     */
    class Playlists : Codec {
        override fun read(all: Map<String, Any?>): LinkedHashMap<String, String> {
            val out = LinkedHashMap<String, String>()
            val a = runCatching { JSONArray(all["list"] as? String ?: "[]") }.getOrNull() ?: return out
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                val url = o.optString("url")
                if (url.isBlank() || url.startsWith("file://")) continue
                val b = o.optJSONArray("backups") ?: JSONArray()
                out[url] = JSONArray().put(o.optString("name")).put(b).put(o.optLong("expiry", 0L)).put(o.optString("ua")).toString()
            }
            return out
        }

        override fun write(all: Map<String, Any?>, want: Map<String, String>): Map<String, Any?> {
            val cur = read(all)
            val changed = want.filter { (url, v) -> cur[url] != v }
            if (changed.isEmpty()) return emptyMap()
            val a = JSONArray()
            for ((url, v) in cur.keys.associateWith { want[it] ?: cur.getValue(it) } + changed) {
                val p = runCatching { JSONArray(v) }.getOrNull() ?: continue
                val o = JSONObject().put("url", url).put("name", p.optString(0))
                p.optJSONArray(1)?.takeIf { it.length() > 0 }?.let { o.put("backups", it) }
                p.optLong(2).takeIf { it != 0L }?.let { o.put("expiry", it) }
                p.optString(3).takeIf { it.isNotEmpty() }?.let { o.put("ua", it) }
                a.put(o)
            }
            return mapOf("list" to a.toString())
        }
    }

    const val PLAYLIST_FILE = "@playlists"

    // ---- Channels ----

    /** One area in one stored file. [scoped]: the file exists per profile. [secret]: only travels sealed. */
    class Channel(
        val file: String, val name: String, val cat: Category, val codec: Codec,
        val scoped: Boolean = true, val removals: Boolean = true, val secret: Boolean = false,
    )

    /** A channel of one profile (or of the device) with the real file name. */
    class Instance(val ch: Channel, val file: String, val profile: Int) {
        val logKey = "$file/x.${ch.name}"
    }

    private fun settings(vararg k: String) = Keys(k.toSet())

    private val GENERAL_KEYS = settings(
        "start_tab", "resume_live", "resume_vod", "start_channel", "watch_next", "recommend_row", "bundle_live", "bundle_all", "channel_row_size",
        "vod_cats", "confirm_exit", "keep_awake_browse", "trailer_preview", "trailer_home", "home_tiles", "home_classic",
        "refresh_mode", "refresh_interval", "refresh_hour", "refresh_minute", "refresh_dow", "lang", "tz_id", "time_fmt", "font2",
        "aspect", "card_art", "preview_style", "sport_live", "show_clock", "hero_sec",
    )

    private val PLAYER_KEYS = settings(
        "ipvio_filter", "choose_content", "choose_content_set", "choose_only_download", "hide_title_prefixes", "title_prefixes",
        "browse_sort", "sub_size", "sub_color", "sub_bg", "sub_edge", "audio_lang", "audio_lang2", "sub_lang", "sub_langs_extra",
        "sub_only_chosen", "original_first", "sub_mode", "cc_pref", "skip_intro", "show_info", "seek_step", "auto_next", "hide_sec",
        "show_end", "tz_mode", "auto_skip", "auto_outro", "clock_on", "clock_bg", "clock_bg_op", "clock_pos", "clock_opacity",
        "clock_size", "endov_on", "endov_pos", "endov_opacity", "endov_size", "endov_bg", "endov_bg_op", "endov_label",
        "menu_order", "menu_hidden", "look_accent", "look_bg", "look_custom", "look_custom2", "look_focus", "look_motion",
        "look_style", "look_series", "still_watching",
    )

    /**
     * Every synced area. Left out on purpose (this device only): parental PIN and its switches, TMDB consent, smart categories,
     * VPN, DNS, TLS exceptions, screen fit, text size, cards per row, autostart, remote colour keys, sound and decoder
     * settings, buffer learning, storage places.
     */
    val CHANNELS: List<Channel> = listOf(
        // Profiles first: the other areas of a new profile need it
        Channel("ipvio_profiles", "profiles", Category.PROFILES, ProfileNames(), scoped = false, removals = false),
        Channel(PLAYLIST_FILE, "playlists", Category.PLAYLISTS, Playlists(), scoped = false, removals = false, secret = true),
        Channel("ipvio_keys", "keys", Category.PLAYLISTS, settings("tmdb", "omdb", "opensubtitles", "subdl"), scoped = false,
            removals = false, secret = true),

        Channel("ipvio_chlists", "lists", Category.LISTS, ChannelLists()),
        Channel("ipvio_vodcatfavs", "vodcats", Category.LISTS, Lines("c", front = true)),
        Channel("ipvio_sportfavs", "teams", Category.LISTS, Lines("k", sep = '|')),
        Channel("ipvio", "sublists", Category.LISTS, Sublists(), scoped = false),

        Channel("ipvio_hidecats", "hidden", Category.HIDDEN, Lines("k")),
        Channel("ipvio_ignored", "ignored", Category.HIDDEN, Lines("k")),
        Channel("ipvio_privatecats", "private", Category.HIDDEN, Lines("k")),
        Channel("ipvio_lang", "lang", Category.HIDDEN, settings("hidden", "all"), removals = false),
        Channel("ipvio_browselang", "browselang", Category.HIDDEN, Keys(null), removals = false),

        Channel("ipvio_catorder", "catorder", Category.ORDER, Keys(null), removals = false),
        Channel("ipvio_cat", "catsort", Category.ORDER, settings("list", "cat_sort", "cat_sort_own"), removals = false),
        Channel("ipvio_lib", "favorder", Category.ORDER, Order("favs"), removals = false),
        Channel("ipvio_lib", "watchorder", Category.ORDER, Order("watch"), removals = false),

        Channel("ipvio_epg", "epg", Category.EPG, settings("own_first", "guide_logos"), scoped = false, removals = false),
        Channel("ipvio_epg", "epgurl", Category.EPG, settings("custom"), scoped = false, removals = false, secret = true),
        Channel("ipvio_epgmap", "epgmap", Category.EPG, GuideMap(), scoped = false),
        Channel("ipvio_epgmap", "epgshift", Category.EPG, GuideOffsets(), scoped = false),
        Channel("ipvio_fallbacks", "fallbacks", Category.EPG, Keys(null)),
        Channel("ipvio_sportfix", "sportfix", Category.EPG, SportFix()),

        Channel("ipvio_general", "general", Category.SETTINGS, GENERAL_KEYS, scoped = false, removals = false),
        Channel("ipvio_settings", "player", Category.SETTINGS, PLAYER_KEYS, removals = false),
        Channel("ipvio_playback", "playback", Category.SETTINGS,
            settings("fallback", "probe", "retry_level", "live_fallback"), scoped = false, removals = false),
        Channel("ipvio_livetv", "livetv", Category.SETTINGS,
            settings("up_next", "genres", "guide_preview", "pad", "ts_min", "names_events", "names_zone"), scoped = false, removals = false),
        Channel("ipvio_side", "side", Category.SETTINGS, settings("pos", "labels"), removals = false),
        Channel("ipvio_homelayout", "home", Category.SETTINGS, settings("order", "hidden"), removals = false),
        Channel("ipvio_boomerlayout", "boomerhome", Category.SETTINGS, settings("order", "hidden"), removals = false),
        // Not "on" and "lock": switching Boomer mode on stays a choice of each device
        Channel("ipvio_boomer", "boomer", Category.SETTINGS, settings("custom", "vod", "size", "logos"), removals = false),
        Channel("ipvio_playerbtns", "playerbtns", Category.SETTINGS, Keys(null), removals = false),
        Channel("ipvio_sportset", "sportset", Category.SETTINGS, Keys(null), removals = false),
        Channel("ipvio_sportleagues", "leagues", Category.SETTINGS, settings("off", "seed"), removals = false),
        Channel("ipvio_sporthub", "sporthub", Category.SETTINGS, Keys(null), removals = false),
    )

    /** The channels of the categories [cats] for the profiles [profiles]; [secrets] = whether sealed areas take part. */
    fun instances(cats: Set<Category>, profiles: List<Int>, secrets: Boolean): List<Instance> {
        val out = ArrayList<Instance>()
        for (ch in CHANNELS) {
            if (ch.cat !in cats || (ch.secret && !secrets)) continue
            if (!ch.scoped) out += Instance(ch, ch.file, 0)
            else for (id in profiles) out += Instance(ch, if (id == 0) ch.file else ch.file + "_p" + id, id)
        }
        return out
    }

    /** Channel of a log key "ipvio_hidecats_p2/x.hidden"; null for unknown keys (a newer version may add areas). */
    fun channelOf(logKey: String): Channel? {
        val i = logKey.lastIndexOf('/')
        if (i <= 0) return null
        val name = logKey.substring(i + 1).removePrefix("x.")
        val file = SyncLogic.baseName(logKey.substring(0, i))
        return CHANNELS.firstOrNull { it.name == name && it.file == file }
    }

    // ---- Merge ----

    /** Records the changes since [base] (null = this device joins the area now). */
    private fun track(
        base: LiveSyncLogic.Log?, current: Map<String, String>, others: List<LiveSyncLogic.Log>, now: Long,
    ): LiveSyncLogic.Log {
        val items = LinkedHashMap<String, LiveSyncLogic.Rec>()
        for ((id, v) in current) {
            val old = base?.items?.get(id)
            items[id] = when {
                old != null && old.value == v -> old
                // Joining: what another device already has wins over the value of this one
                base == null -> LiveSyncLogic.Rec(if (others.any { id in it.items }) 0L else now, v)
                else -> LiveSyncLogic.Rec(now, v)
            }
        }
        val gone = HashMap<String, Long>()
        if (base != null) {
            for ((id, t) in base.gone) if (id !in items) gone[id] = t
            for (id in base.items.keys) if (id !in items) gone[id] = now
        }
        return LiveSyncLogic.Log(items, gone)
    }

    /** What the other devices get from the log of this device. */
    fun published(ch: Channel, log: LiveSyncLogic.Log): LiveSyncLogic.Log =
        if (ch.removals) log else LiveSyncLogic.Log(log.items, emptyMap())

    /** Result of one run: [bases] to store, [published] logs for the live file, [writes] file -> key -> value (null = remove). */
    class Plan(
        val bases: Map<String, LiveSyncLogic.Log>,
        val published: Map<String, LiveSyncLogic.Log>,
        val writes: Map<String, Map<String, Any?>>,
    )

    /**
     * Records the changes of this device and, with [merge], merges the logs of the other devices ([others], log key -> log, one
     * map per device) into [files]. Without [merge] nothing is written; [Plan.writes] then only says what a merge would change.
     * [keepRemovals]: instances whose removals are not taken over (private categories of a profile with a PIN).
     */
    fun plan(
        files: Files, instances: List<Instance>, bases: Map<String, LiveSyncLogic.Log>,
        others: List<Map<String, LiveSyncLogic.Log>>, now: Long, merge: Boolean,
        keepRemovals: Set<String> = emptySet(),
    ): Plan {
        val newBases = LinkedHashMap<String, LiveSyncLogic.Log>()
        val out = LinkedHashMap<String, LiveSyncLogic.Log>()
        val writes = LinkedHashMap<String, LinkedHashMap<String, Any?>>()
        for (x in instances) {
            val key = x.logKey
            val stored = files.get(x.file)
            val remote = others.mapNotNull { it[key] }
            val current = x.ch.codec.read(stored)
            val local = track(bases[key], current, remote, now)
            val removals = x.ch.removals && key !in keepRemovals
            val merged = if (removals) LiveSyncLogic.merge(listOf(local) + remote, now) else {
                // Removed here stays removed here; nobody else's removals count
                val blocked = local.gone.keys
                val all = (listOf(local) + remote).map { l -> LiveSyncLogic.Log(l.items.filterKeys { it !in blocked }, emptyMap()) }
                LiveSyncLogic.Log(LiveSyncLogic.merge(all, now).items, local.gone)
            }
            val want = LinkedHashMap<String, String>()
            // Stored order first, then the new ids in a fixed order, so every device writes the same
            for (id in current.keys) merged.items[id]?.let { want[id] = it.value }
            for (id in merged.items.keys.filter { it !in current }.sorted()) want[id] = merged.items.getValue(id).value
            val change = x.ch.codec.write(stored, want)
            if (change.isNotEmpty()) writes.getOrPut(x.file) { LinkedHashMap() }.putAll(change)
            if (!merge) {
                newBases[key] = local
                out[key] = published(x.ch, local)
                continue
            }
            for ((k, v) in change) if (v == null) stored.remove(k) else stored[k] = v
            // The base is what is really stored now: what could not be stored must not count as removed by the user later
            val after = x.ch.codec.read(stored)
            val items = LinkedHashMap<String, LiveSyncLogic.Rec>()
            for ((id, v) in after) {
                val r = merged.items[id]
                items[id] = LiveSyncLogic.Rec(r?.ts ?: now, v)
            }
            val base = LiveSyncLogic.Log(items, merged.gone.filterKeys { it !in items })
            newBases[key] = base
            out[key] = published(x.ch, base)
        }
        return Plan(newBases, out, writes)
    }

    /**
     * A restored backup replaced the files [restored] (file -> content): entries of the bases that the backup does not have are
     * forgotten without being recorded as removed, so the restore never removes anything on the other devices.
     */
    fun basesAfterRestore(bases: Map<String, LiveSyncLogic.Log>, restored: Map<String, Map<String, *>>): Map<String, LiveSyncLogic.Log> {
        val out = LinkedHashMap<String, LiveSyncLogic.Log>()
        for ((k, log) in bases) {
            val ch = channelOf(k) ?: continue
            val content = restored[k.substringBeforeLast('/')] ?: continue
            val ids = ch.codec.read(LinkedHashMap<String, Any?>().also { m -> for ((key, v) in content) m[key] = v }).keys
            // What the backup brings back is no longer "removed here"
            out[k] = LiveSyncLogic.Log(log.items.filterKeys { it in ids }, log.gone.filterKeys { it !in ids })
        }
        return out
    }

    // ---- JSON ----

    fun logsToJson(logs: Map<String, LiveSyncLogic.Log>): JSONObject {
        val o = JSONObject()
        for ((k, l) in logs) o.put(k, LiveSyncLogic.toJson(l))
        return o
    }

    /** Reads logs; unknown keys are skipped. */
    fun logsFromJson(o: JSONObject?): Map<String, LiveSyncLogic.Log> {
        val m = HashMap<String, LiveSyncLogic.Log>()
        if (o != null) for (k in o.keys()) if (channelOf(k) != null) m[k] = LiveSyncLogic.fromJson(o.optJSONObject(k))
        return m
    }
}
