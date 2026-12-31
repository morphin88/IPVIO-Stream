package com.ipvio.stream

import android.content.Context
import android.util.Base64
import android.util.Xml
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

private val FMT = object : ThreadLocal<HashMap<String, SimpleDateFormat>>() {
    override fun initialValue() = HashMap<String, SimpleDateFormat>()
}

private fun fmt(pattern: String): SimpleDateFormat {
    val loc = Lang.locale()
    val m = FMT.get()!!
    val f = m.getOrPut(pattern + "|" + loc.toLanguageTag()) { SimpleDateFormat(pattern, loc) }
    f.timeZone = epgZone()
    return f
}

/** Time zone for all clock times (setting "Time zone" under Language & Region; default: system time of the device). */
fun epgZone(): TimeZone = General.zone()

/** Clock time in the chosen format (24 h / 12 h) and in the chosen time zone. The formatters are reused per thread. */
fun hhmm(sec: Long): String = fmt(SettingsLogic.timePattern(General.timeFmt, General.sys24)).format(Date(sec * 1000))

/** Day "Mo 19.10." in the chosen time zone and language. */
fun dayLabel(sec: Long): String = fmt("EE dd.MM.").format(Date(sec * 1000))

/** Full date "Monday 19.10.2026" in the chosen time zone and language (T-262d, Schedule heading). */
fun fullDayLabel(sec: Long): String = fmt("EEEE dd.MM.yyyy").format(Date(sec * 1000))

/** Weekday name "Monday" (T-321c, first line of a Schedule day chip). */
fun weekdayLabel(sec: Long): String = fmt("EEEE").format(Date(sec * 1000))

/** Short date "Mon 21 Apr" (T-321c, second line of a Schedule day chip). */
fun shortDateLabel(sec: Long): String = fmt("EEE d MMM").format(Date(sec * 1000))

/** Short weekday "Tue" (T-321g, favourite team card). */
fun weekdayShort(sec: Long): String = fmt("EEE").format(Date(sec * 1000))

/** Weekday and day of the month "Tue 22" (T-321g, favourite games and broadcasts). */
fun dayNumLabel(sec: Long): String = fmt("EEE d").format(Date(sec * 1000))

/** Date of the Schedule heading "Saturday, 19 April" (T-321c). */
fun headingDayLabel(sec: Long): String = fmt("EEEE, d MMMM").format(Date(sec * 1000))

/** S4-13: the identifier of the playlist for the guide, catch-up, account and title requests, see [ProviderUaLogic]. */
internal object ProviderUa {
    @Volatile private var app: Context? = null

    /** Gives the playlists to read; until then requests go out as before. */
    fun attach(c: Context) { app = c.applicationContext }

    private val identify = ProviderUaLogic.Identify(BuildConfig.VERSION_NAME) {
        app?.let { c ->
            runCatching {
                PlayerUaLogic.withBackups(
                    PlaylistStore.allUrls(c).map { PlayerUaLogic.Source(it, PlaylistStore.nativeUa(c, it), PlaylistStore.customUa(c, it)) }, HostFailover.groups()
                )
            }.getOrNull()
        }.orEmpty()
    }

    fun client(base: okhttp3.OkHttpClient): okhttp3.OkHttpClient = base.newBuilder().addInterceptor(identify).build()
}

/** Shared network access for program info: one client (connections are reused) and at most 6 requests at the same time. */
object EpgNet {
    val client = ProviderUa.client(Net.withTimeouts(8, 12))
    val gate = Semaphore(6)

    /** T-515: queries that answered without any show a moment ago. */
    val nothing = EmptyAnswers<String>()
    /** T-584: addresses that failed a moment ago. Only the programme search leaves them out ([resting]), all others ask again as before. */
    private val failed = EmptyAnswers<String>()
    private val shared = SharedCalls<String, String?>(CoroutineScope(SupervisorJob() + Dispatchers.IO))

    /** T-515: the same address asked twice at the same time is loaded once. */
    suspend fun fetch(url: String): String? = shared.run(url) {
        gate.withPermit {
            try {
                client.newCall(Request.Builder().url(url).build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
            } catch (e: Exception) {
                null
            }
        }.also { if (it == null) ProgAskLogic.noteFailed(failed, url, System.currentTimeMillis()) }
    }

    /** T-584: the short guide of [item] was empty or failed a moment ago. Same addresses as in [Epg.now]. */
    fun resting(item: Item): Boolean {
        val url = Epg.xtreamApi(item, "get_short_epg") ?: return false
        val now = System.currentTimeMillis()
        return nothing.skip(url, now) || failed.skip("$url&limit=8", now)
    }
}

object Xmltv {
    var status by mutableStateOf("Noch nicht geladen")
    var channelCount by mutableStateOf(0)
    /** T-566: the guide on screen, replaced as a whole ([publish]). */
    @Volatile private var onScreen = GuideData.EMPTY
    private val progs: Map<String, List<EpgEntry>> get() = onScreen.progs
    private val client = ProviderUa.client(Net.withTimeouts(20, 180))
    private val publicClient by lazy { Net.withTimeouts(20, 180) }
    private const val PUBLIC_KEYS_FILE = "xmltv_public.txt"
    @Volatile private var publicKeys: Set<String> = emptySet()
    // T-093: background priority, so parsing the guide does not slow down the screens and the player
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    /** T-566: one guide load at a time; a new one ends the old one first. */
    private val load = OneRun(scope)

    private fun prefs(c: Context) = c.getSharedPreferences("ipvio_epg", Context.MODE_PRIVATE)
    fun customUrl(c: Context): String = prefs(c).getString("custom", "") ?: ""
    fun setCustom(c: Context, u: String) { prefs(c).edit().putString("custom", u.trim()).apply() }

    /** T-153: own guide first (true) or the playlist's guide first and the own guide only for the gaps (false, default). */
    var ownFirst by mutableStateOf(false)
        private set
    /** T-153: guide logos replace the playlist's logos (true); default false = guide logo only for channels without one. */
    var preferGuideLogos by mutableStateOf(false)
        private set
    /** T-153: changes when logos or manual choices change, read by [logoFor] so channel rows draw again. */
    var logoVersion by mutableStateOf(0)
        private set
    private var settingsRead = false

    /** T-153: reads the own-guide settings once (called by [start] and the settings page). */
    fun loadSettings(c: Context) {
        if (settingsRead) return
        settingsRead = true
        EventNames.init(c)
        ChannelLogos.init(c)
        EpgShift.init(c)
        PublicGuides.init(c)
        val p = prefs(c)
        ownFirst = p.getBoolean("own_first", false)
        preferGuideLogos = p.getBoolean("guide_logos", false)
        manual = EpgOverrideLogic.decode(c.getSharedPreferences(MAP_PREFS, Context.MODE_PRIVATE).getString("map", ""))
        offsets = EpgOffsetLogic.decode(c.getSharedPreferences(MAP_PREFS, Context.MODE_PRIVATE).getString("shift", ""))
    }
    fun setOwnFirst(c: Context, on: Boolean) { ownFirst = on; prefs(c).edit().putBoolean("own_first", on).apply() }
    fun setPreferGuideLogos(c: Context, on: Boolean) { preferGuideLogos = on; prefs(c).edit().putBoolean("guide_logos", on).apply(); logoVersion++ }

    /** T-153: manual choices (channel ID → guide ID or [EpgOverrideLogic.NONE]); kept apart from "ipvio_epg" and backed up. */
    const val MAP_PREFS = "ipvio_epgmap"
    @Volatile private var manual: Map<String, String> = emptyMap()

    /** T-153: manual choice of a channel: guide ID, [EpgOverrideLogic.NONE], or null = automatic. */
    fun manualFor(i: Item): String? = manual[i.id]

    /** T-153: ties [items] (a channel and its quality variants) to [guideId] ([EpgOverrideLogic.NONE] = no guide, null = automatic). */
    fun setManual(c: Context, items: List<Item>, guideId: String?) {
        loadSettings(c)
        val m = EpgOverrideLogic.with(manual, items.map { it.id }, guideId)
        manual = m
        c.getSharedPreferences(MAP_PREFS, Context.MODE_PRIVATE).edit().putString("map", EpgOverrideLogic.encode(m)).apply()
        Epg.trim()
        logoVersion++
    }

    /** T-728 (#555): own time offset per channel in minutes, stored next to the manual choices. */
    @Volatile private var offsets: Map<String, Int> = emptyMap()
    fun offsetOf(i: Item): Int = if (offsets.isEmpty()) 0 else offsets[i.id] ?: 0

    /** T-728: moved lists, kept so that a channel gives the same list until its guide or its offset changes. */
    private class Moved(val from: List<EpgEntry>, val min: Int, val list: List<EpgEntry>)
    private val moved = java.util.concurrent.ConcurrentHashMap<String, Moved>()

    fun setOffset(c: Context, items: List<Item>, min: Int) {
        loadSettings(c)
        val m = EpgOffsetLogic.with(offsets, items.map { it.id }, min)
        offsets = m
        c.getSharedPreferences(MAP_PREFS, Context.MODE_PRIVATE).edit().putString("shift", EpgOffsetLogic.encode(m)).apply()
        moved.clear()
        Epg.trim()
        EpgFull.trim()
        guideChanged()
    }

    /** T-153: all channels of the last loaded guide files (for the picker), empty when none was stored yet. Reads a file. */
    fun guideChannels(c: Context): List<EpgOverrideLogic.GuideChannel> = runCatching {
        java.io.File(c.cacheDir, EpgCacheLogic.CHANNELS_FILE).inputStream().buffered(1 shl 16).use { EpgCacheLogic.readChannels(it)?.second }
    }.getOrNull() ?: emptyList()

    /** T-153: guide ID a channel shows: manual choice, then tvg-id (with redirect), then the match by name. */
    private fun guideKey(i: Item, g: GuideData): String? =
        EpgOverrideLogic.resolve(manual[i.id], i.tvgId?.let { g.keyOf(it) }, g.byItem[i.id])

    /**
     * T-153: logo of a channel row: the playlist's logo, the guide's logo when there is none (or always with
     * [preferGuideLogos]). Cheap map lookups, safe in composition; other kinds keep their own logo.
     */
    fun logoFor(i: Item): String? {
        if (i.kind != Kind.LIVE) return i.logo
        @Suppress("UNUSED_VARIABLE") val v = logoVersion   // read so the rows draw again when logos arrive
        val g = onScreen
        // T-703: an own logo, or (when switched on) one of the open collection
        return ChannelLogos.apply(i, EpgOverrideLogic.logo(i.logo, guideKey(i, g)?.let { g.icons[it] }, preferGuideLogos))
    }

    /** T-704: true when the programme of [i] comes from a public guide. */
    fun isPublic(i: Item): Boolean { val g = onScreen; return guideKey(i, g)?.let { it in publicKeys } == true }

    fun has(id: String?): Boolean = id != null && onScreen.let { it.progs.containsKey(it.keyOf(id)) }
    fun forChannel(id: String?): List<EpgEntry> = if (id == null) emptyList() else onScreen.let { it.progs[it.keyOf(id)] } ?: emptyList()

    /** [realForItem], and without one the event written in the channel name (T-700, off by default). */
    fun forItem(i: Item): List<EpgEntry> = realForItem(i).ifEmpty { EventNames.entries(i) }

    /** T-700: the guide or a setting that changes what channels show changed: rows and the sports scan read again. */
    fun guideChanged() { logoVersion++ }

    /** Program of a channel with its own time offset (T-728): by its tvg-id, or (T-067) by the guide channel its name was matched with. */
    fun realForItem(i: Item): List<EpgEntry> {
        val raw = asSent(i)
        val min = offsetOf(i)
        if (min == 0 || raw.isEmpty()) return raw
        moved[i.id]?.let { if (it.from === raw && it.min == min) return it.list }
        return EpgOffsetLogic.shift(raw, min).also { moved[i.id] = Moved(raw, min, it) }
    }

    /** The program as the guide has it, without the channel's own offset. */
    fun asSent(i: Item): List<EpgEntry> {
        val g = onScreen
        val k = guideKey(i, g) ?: return emptyList()
        return g.progs[k] ?: emptyList()
    }
    fun hasItem(i: Item): Boolean { val g = onScreen; return guideKey(i, g)?.let { g.progs.containsKey(it) } == true }

    /** T-093: addresses key, channels key and save time of the guide data in [progs] (0 = nothing loaded yet). */
    @Volatile private var memKey = 0L
    @Volatile private var memSig = 0L
    @Volatile private var memAt = 0L

    /**
     * Loads the XMLTV program for the visible channels (hidden languages do not even arrive).
     * Only what is needed is stored: window −1 h to +36 h, at most 80 shows per channel, description shortened,
     * equal titles only once. If memory gets tight, parsing stops and keeps what has been read so far.
     *
     * [delayMs]: at app start the guide waits a little so the home screen and the playlist get the CPU first.
     * T-093: the parsed guide is stored in the cache folder ([EpgCacheLogic]). A start shows the stored guide at once and
     * downloads the file again only when the stored copy is older than 12 h, the guide addresses or the channels changed,
     * or [force] is set (reload by the user). A failed download keeps the stored guide instead of emptying it.
     * T-566: when only a part came (a download broke off, one of several files failed), the rest stays from the guide before,
     * and the guide is loaded again at a start after an hour ([EpgCacheLogic.isPart]).
     */
    /** T-153: addresses and live channels of the last [start], for [restart] after a manual choice. */
    @Volatile private var lastUrls: List<String> = emptyList()
    @Volatile private var lastItems: List<Item> = emptyList()

    @Volatile private var customUrlSet = false
    @Volatile private var appContext: Context? = null

    /** T-702: downloads the guide again for the last addresses and channels. */
    private fun reload() { appContext?.let { start(it, lastUrls, lastItems, force = true) } }

    /** T-153: loads again for the last addresses and channels (after a manual choice: the stored copy is shown meanwhile). */
    fun restart(c: Context) { if (lastItems.isNotEmpty()) start(c, lastUrls, lastItems) }

    fun start(c: Context, urls: List<String>, items: List<Item>, delayMs: Long = 0L, force: Boolean = false) {
        ProviderUa.attach(c)
        loadSettings(c)
        appContext = c.applicationContext
        customUrlSet = customUrl(c).isNotBlank()
        // T-566: only the live channels, so the movies and series of a replaced list are not kept in memory here
        val live = items.filter { it.kind == Kind.LIVE }
        lastUrls = urls; lastItems = live
        // T-153: several own addresses, and their place before or after the playlist's guide
        val own = EpgOverrideLogic.orderUrls(urls, EpgOverrideLogic.splitUrls(customUrl(c)), ownFirst)
        // T-704: public guides come last and only fill channels the others left empty
        val public = PublicGuides.urls.filter { it !in own }.toSet()
        val all = own + public
        // T-566: a load that still runs is for other addresses or channels; without an address the old guide goes, too
        if (all.isEmpty()) { load.stop { if (progs.isNotEmpty()) { clear(); logoVersion++ } }; status = GuideSetupLogic.NO_ADDRESS; return }
        // T-067: channels without tvg-id are matched by name, so a list without IDs can still get the program
        // T-315 (PR #376): only the short scan above; the full channel list is prepared on the guide worker below
        if (live.isEmpty()) { load.stop { }; status = "Playlist enthält keine Sender-IDs (tvg-id)"; return }
        // T-153: guide channels chosen by hand are loaded too
        val man = manual
        val app = c.applicationContext
        load.launch {
            val run = coroutineContext[Job]
            publicKeys = runCatching { java.io.File(app.cacheDir, PUBLIC_KEYS_FILE).readLines().toSet() }.getOrDefault(emptySet())
            // T-315 (PR #376): preparing a large playlist (56,000 live channels) runs here, not on the caller
            val chans = ArrayList<EpgMatchLogic.Channel>()
            val wanted = HashSet<String>()
            for (item in live) {
                chans.add(EpgMatchLogic.Channel(item.id, item.title, item.tvgId, item.lang))
                item.tvgId?.let { wanted.add(it.lowercase()) }
                man[item.id]?.takeIf { it != EpgOverrideLogic.NONE }?.let { wanted.add(it) }
            }
            if (!isActive) return@launch
            val uk = EpgCacheLogic.urlsKey(all)
            val sig = EpgCacheLogic.channelSig(chans) * 31 + EpgOverrideLogic.sig(man)
            val file = java.io.File(app.cacheDir, EpgCacheLogic.FILE)
            val inMemory = memKey == uk && progs.isNotEmpty()
            if (!inMemory) EpgShift.readApplied(app)   // T-702: of the stored copy
            val head = when {
                force -> null
                inMemory -> Triple(memKey, memSig, memAt)
                else -> runCatching { file.inputStream().buffered(4096).use { EpgCacheLogic.readHeader(it) } }.getOrNull()
            }
            val use = EpgCacheLogic.decide(head, uk, sig, System.currentTimeMillis(), force)
            if (use != EpgCacheLogic.Use.NETWORK && !inMemory) {
                // Short pause: the first frame of the home screen comes first
                if (delayMs > 0) kotlinx.coroutines.delay(minOf(delayMs, 1_500L))
                // weak1 restart: the guide stayed empty for 8 min with no line at all; this line shows the read began
                Diag.note("Guide: reading the stored copy (${file.length() / 1_000_000} MB, $use)")
                val t0 = System.currentTimeMillis()
                val g = memGate()
                val d = runCatching { file.inputStream().buffered(1 shl 16).use { EpgCacheLogic.read(it) { g.tight(0.70) } } }.getOrNull()
                // T-108 (F47): freed meanwhile ([release]): the stored copy read in the meantime is not put back into memory
                if (!isActive) return@launch
                if (d != null && d.urlsKey == uk && d.progs.isNotEmpty()) {
                    if (!publish(run, d, null)) return@launch
                    Diag.note("Guide: stored copy used, ${d.progs.size} channels, read in ${System.currentTimeMillis() - t0} ms, ${(System.currentTimeMillis() - d.savedAt) / 60_000} min old")
                } else if (use == EpgCacheLogic.Use.ONLY_CACHE) {
                    runCatching { file.delete() }   // damaged or emptied: load from the network below
                }
                if (use == EpgCacheLogic.Use.ONLY_CACHE && d != null && d.urlsKey == uk && d.progs.isNotEmpty()) {
                    // T-108 (F42), T-132: the read stopped for memory (right after a reload the heap is still full, and a
                    // database-mode reload fills it again with the whole window about 30 s later): read the stored copy
                    // again for about 15 min ([EpgCacheLogic.retryDelayMs]), each try after a quiet moment, and show it when
                    // it has more channels. A copy stored as cut but read in full is not read again (it is not `stopped`).
                    var cur: EpgCacheLogic.Data = d
                    var tries = 0
                    while (cur.stopped) {
                        val wait = EpgCacheLogic.retryDelayMs(tries + 1) ?: break
                        tries++
                        kotlinx.coroutines.delay(wait)
                        Calm.await()
                        val g2 = memGate()
                        val d2 = runCatching { file.inputStream().buffered(1 shl 16).use { EpgCacheLogic.read(it) { g2.tight(0.70) } } }.getOrNull() ?: break
                        if (!isActive || d2.urlsKey != uk) break
                        if (d2.progs.size > progs.size) {
                            if (!publish(run, d2, null)) return@launch
                            Diag.note("Guide: stored copy read again after memory got free, ${d2.progs.size} channels")
                        }
                        cur = d2
                    }
                    if (cur.stopped && isActive) Diag.note("Guide: stored copy still read only in part after $tries tries, ${progs.size} channels (memory)")
                    return@launch
                }
            } else if (use == EpgCacheLogic.Use.ONLY_CACHE) return@launch
            if (!inMemory && use == EpgCacheLogic.Use.NETWORK) Diag.note("Guide: no usable stored copy, loading from the network")
            if (delayMs > 0) kotlinx.coroutines.delay(delayMs)
            // T-096: with a stored guide on screen the download waits for a moment without keys (the XML parse is the
            // heaviest CPU work after the start). Without a guide, or with "Reload", it starts at once.
            if (!force && progs.isNotEmpty()) Calm.await()
            if (progs.isEmpty()) status = "Wird geladen …"
            val map = HashMap<String, List<EpgEntry>>()   // sorted, without doubles ([EpgMergeLogic])
            val fromPublic = HashSet<String>()   // T-704: guide IDs only a public file has
            var err: String? = null
            var brokeOff = false   // T-566: a download ended in the middle
            truncated = false
            // Channels with archive (catchup): also keep past shows (at most 7 days, memory)
            val past = HashMap<String, Int>()
            for (it in live) {
                val id = it.tvgId ?: continue
                val d = Catchup.of(it)?.days ?: continue
                val k = id.lowercase()
                past[k] = maxOf(past[k] ?: 0, d.coerceAtMost(7))
            }
            val red = HashMap<String, String>()
            val bi = HashMap<String, String>()
            // T-378: keys matched only loosely so far; a later guide file may replace them with a strict match
            val weak = HashSet<String>()
            // T-153: logos of all guide channels, and the channel list for the picker (first guide file wins an ID)
            val allIcons = HashMap<String, String>()
            val dir = LinkedHashMap<String, EpgOverrideLogic.GuideChannel>()
            val moved = HashMap<String, Long>()   // T-702: provider host → the correction its shows are read with
            for (u in all) {
                if (!isActive) break
                val shift = EpgShift.shiftFor(u)
                if (EpgShift.isProviderGuide(u)) moved[EpgOverrideLogic.hostOf(u)] = shift
                // T-566: the shows of this file; it adds only what the files before it left open, so no show is there twice
                val part = HashMap<String, MutableList<EpgEntry>>()
                var full = false
                try {
                    // T-704: a public source is not the provider: no provider identification, no backup servers
                    val call = (if (u in public) publicClient else client).newCall(Request.Builder().url(u).build())
                    load.blocking(run, { call.cancel() }) {
                        parse(call, wanted, part, map, past, chans, red, bi, weak, allIcons, dir, EpgOverrideLogic.hostOf(u), shift) { run?.isActive != false }
                    }
                } catch (e: Exception) {
                    err = if (e is PlaylistError) e.message else e.javaClass.simpleName
                    // T-678: the XZ dictionary of this file is too large for this device
                    if (e is org.tukaani.xz.MemoryLimitException) Diag.note("Guide: .xz file needs ${e.memoryNeeded / 1024} MiB to unpack, limit on this device ${e.memoryLimit / 1024} MiB")
                    if (e is java.io.IOException && part.isNotEmpty()) brokeOff = true
                } catch (e: OutOfMemoryError) {
                    // T-093: a guide too large for the memory: keep what was read (like the heap check in parse), no crash
                    truncated = true; err = "OutOfMemoryError"; full = true
                }
                for ((k, v) in part) {
                    if (u in public) {
                        if (!PublicGuideLogic.mayFill(k, map, red, fromPublic)) continue
                        fromPublic.add(k)
                    }
                    map[k] = EpgMergeLogic.fill(map[k], EpgMergeLogic.tidy(v))
                }
                if (full) break
            }
            // T-108 (F47): freed while downloading ([release], a database-mode reload needs the memory): the download is dropped
            // instead of being put on screen and stored (the parse stops at its next check); the guide starts again after the load
            if (!isActive) return@launch
            // T-093: nothing came from the network but the stored guide is shown: keep it (next try at the next start)
            if (map.isEmpty() && progs.isNotEmpty() && memKey == uk) {
                Diag.note("Guide: download failed (${err ?: "empty"}), stored copy kept")
                return@launch
            }
            // T-153: only the logos of channels that are shown are kept in memory and in the stored copy
            val keepIcons = HashMap<String, String>()
            for (k in wanted + red.values + bi.values) allIcons[k]?.let { keepIcons[k] = it }
            allIcons.clear()
            var shown = GuideData(map, red, bi, keepIcons)
            val now = System.currentTimeMillis()
            // T-566: a file failed: what is missing stays from the guide before, and the guide is loaded again earlier. Not when
            // memory was short: then the guide is smaller on purpose
            var incomplete = false
            var filled = false
            if (err != null && !truncated) {
                val before = (if (memKey == uk && progs.isNotEmpty()) onScreen else stored(file, uk))?.takeIf { it.isCurrent(now / 1000) }
                val done = before?.let { EpgMergeLogic.complete(shown, it, wanted, chans.mapTo(HashSet()) { ch -> ch.id }, past, now / 1000) }
                if (done != null) { shown = done.guide; filled = true }
                incomplete = EpgCacheLogic.isPart(brokeOff, true, before != null, done?.channels ?: 0)
                Diag.note("Guide: a guide file failed ($err), ${map.size} channels came, ${done?.channels ?: 0} filled from the guide before" + if (incomplete) ", next try at a start after an hour" else "")
            }
            // T-704: which channels stand on a public guide, so the provider's short guide still goes first for them
            publicKeys = fromPublic
            runCatching { java.io.File(app.cacheDir, PUBLIC_KEYS_FILE).writeText(fromPublic.joinToString("\n")) }
            val data = EpgCacheLogic.Data(uk, sig, EpgCacheLogic.savedAt(now, incomplete), shown.progs, shown.redirect, shown.byItem, truncated, icons = shown.icons)
            if (!publish(run, data, err)) return@launch
            EpgShift.shown(moved, filled)
            // T-566: the picker keeps the channels of the file that failed
            if (incomplete) runCatching {
                val old = java.io.File(app.cacheDir, EpgCacheLogic.CHANNELS_FILE).inputStream().buffered(1 shl 16).use { EpgCacheLogic.readChannels(it) }
                if (old?.first == uk) for (ch in old.second) if (ch.id !in dir) dir[ch.id] = ch
            }
            if (dir.isNotEmpty()) runCatching {
                val tmp = java.io.File(app.cacheDir, EpgCacheLogic.CHANNELS_FILE + ".tmp")
                tmp.outputStream().buffered(1 shl 16).use { EpgCacheLogic.writeChannels(it, uk, dir.values.toList()) }
                val f = java.io.File(app.cacheDir, EpgCacheLogic.CHANNELS_FILE)
                if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
            }
            if (red.isNotEmpty() || bi.isNotEmpty()) Diag.note("Guide: ${red.size} channels matched by a similar ID or name, ${bi.size} channels without tvg-id matched by name, ${weak.size} of them by the loose name form")
            if (data.progs.isNotEmpty()) {
                // Stored for the next start (temporary file first, so a crash never leaves half a file)
                runCatching {
                    val tmp = java.io.File(app.cacheDir, EpgCacheLogic.FILE + ".tmp")
                    tmp.outputStream().buffered(1 shl 16).use { EpgCacheLogic.write(it, data) }
                    if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
                    EpgShift.storeApplied(app)
                }.onFailure { runCatching { java.io.File(app.cacheDir, EpgCacheLogic.FILE + ".tmp").delete() } }
            }
        }
    }

    /** T-110 (automatic device test): a guide load or read is running. */
    val busy: Boolean get() = load.busy

    /** T-566: the stored copy for the addresses [key], null when there is none. */
    private fun stored(file: java.io.File, key: Long): GuideData? {
        val head = runCatching { file.inputStream().buffered(4096).use { EpgCacheLogic.readHeader(it) } }.getOrNull()
        if (head?.first != key) return null
        val g = memGate()
        val d = runCatching { file.inputStream().buffered(1 shl 16).use { EpgCacheLogic.read(it) { g.tight(0.70) } } }.getOrNull() ?: return null
        return GuideData(d.progs, d.redirect, d.byItem, d.icons)
    }

    /** T-110 (automatic device test): the shown guide was cut for memory. */
    val cut: Boolean get() = truncated

    /**
     * T-108 (F37): frees the guide held in memory (the stored copy in the cache folder stays) when a database-mode read
     * runs out of memory. The next [start] reads the stored copy again. Returns the channels and shows freed (0, 0 = none).
     */
    fun release(): Pair<Int, Int> = load.stop {
        val ch = progs.size
        if (ch == 0) return@stop 0 to 0
        val shows = progs.values.sumOf { it.size }
        clear()
        status = "Wird geladen …"
        ch to shows
    }

    /** Takes the guide out of memory; only inside [load] (stop). */
    private fun clear() {
        onScreen = GuideData.EMPTY
        memKey = 0L; memSig = 0L; memAt = 0L
        channelCount = 0
    }

    /**
     * T-108 (F39): memory check of the guide reads. On Android System.gc() normally does not collect, so the heap use includes
     * garbage; the check decides after a real collection, forced at most every 5 s ([GcGate]).
     */
    private fun memGate(): GcGate {
        val rt = Runtime.getRuntime()
        return GcGate(5_000L, { (rt.totalMemory() - rt.freeMemory()).toDouble() / rt.maxMemory() }, { System.nanoTime() / 1_000_000 }, { rt.gc() })
    }

    /**
     * T-378: the sports channels without a program, in Settings > Diagnostics (the Sports Hub reads only the guide). Names
     * only. Runs on the guide worker after [publish].
     */
    private fun noteMissingSports() {
        if (progs.isEmpty()) return
        val sport = runCatching { SportLogic.sportChannels(lastItems) }.getOrNull() ?: return
        if (sport.isEmpty()) return
        val missing = sport.filter { !hasItem(it) && manual[it.id] != EpgOverrideLogic.NONE }.map { it.title }
        for (line in EpgMatchLogic.missingNotes(sport.map { it.title }, missing)) Diag.note(line)
    }

    /**
     * Puts a guide on screen (network or stored copy) and sets the status line. T-566: false = the load [run] was ended
     * meanwhile ([release], a new [start]), nothing changed. The guide comes before the values that make the screens look again.
     */
    private fun publish(run: Job?, d: EpgCacheLogic.Data, err: String?): Boolean {
        val ok = load.commit(run) {
            onScreen = GuideData(d.progs, d.redirect, d.byItem, d.icons)
            memKey = d.urlsKey; memSig = d.channelSig; memAt = d.savedAt
            truncated = d.truncated   // T-108 (F42): also for a stored copy read only in part
            channelCount = progs.size
            status = if (progs.isEmpty()) "Keine Programmdaten erhalten (${err ?: "leer"})"
            else if (d.truncated) "Geladen: ${progs.size} Sender mit Programm (gekürzt, Speicher knapp)"
            else "Geladen: ${progs.size} Sender mit Programm"
            logoVersion++
        }
        if (ok) runCatching { noteMissingSports() }   // T-378
        // T-702: not when an own guide comes first, its times would be compared instead of the provider's
        if (ok && !(ownFirst && customUrlSet)) runCatching { EpgShift.check(lastUrls, lastItems) { reload() } }
        return ok
    }

    private fun parseTime(s: String?): Long? = xmltvTime(s)

    private const val MAX_PER_CHANNEL = 80
    private const val MAX_DESC = 400
    @Volatile private var truncated = false

    private fun shortDesc(d: String): String =
        if (d.length <= MAX_DESC) d else d.substring(0, d.lastIndexOf(' ', MAX_DESC).takeIf { it > MAX_DESC / 2 } ?: MAX_DESC) + " …"

    private fun parse(
        call: Call, wantedIds: Set<String>, out: HashMap<String, MutableList<EpgEntry>>, have: Map<String, List<EpgEntry>>, past: Map<String, Int> = emptyMap(),
        chans: List<EpgMatchLogic.Channel> = emptyList(), red: HashMap<String, String> = HashMap(), bi: HashMap<String, String> = HashMap(),
        weak: HashSet<String> = HashSet(), icons: HashMap<String, String> = HashMap(), dir: LinkedHashMap<String, EpgOverrideLogic.GuideChannel> = LinkedHashMap(), source: String = "",
        /** T-702: the shows of this file are moved by this many seconds. */
        shiftSec: Long = 0L,
        active: () -> Boolean = { true }
    ) {
        // T-067: the <channel> elements come before the programmes (XMLTV order); collected first, matched at the first programme
        val guide = HashMap<String, List<String>>()
        var wanted: Set<String> = wantedIds
        var matched = false
        call.execute().use { r ->
            if (!r.isSuccessful) throw PlaylistError("HTTP ${r.code}")
            // T-678: gzip, XZ or plain XML, told apart by the first bytes
            val ins = EpgStreamLogic.open((r.body ?: throw PlaylistError("leer")).byteStream(), Runtime.getRuntime().maxMemory())
            val p = Xml.newPullParser()
            p.setInput(ins, null)
            val now = System.currentTimeMillis() / 1000
            val pool = StringPool()
            val gate = memGate()
            var seen = 0
            // T-153: channel list and logos for the picker stop when memory gets tight (same check as the programmes)
            var chSeen = 0
            var chRead = 0
            var listOff = false
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "channel" && !matched) {
                    if (++chRead % 500 == 0 && !active()) return   // T-566: as for the programmes below
                    val id = p.getAttributeValue(null, "id")?.trim()
                    val names = ArrayList<String>(2)
                    var icon: String? = null
                    var inner = p.next()
                    while (!(inner == XmlPullParser.END_TAG && p.name == "channel") && inner != XmlPullParser.END_DOCUMENT) {
                        // T-153: channel logo of the guide
                        if (inner == XmlPullParser.START_TAG && p.name == "icon" && icon == null) {
                            icon = p.getAttributeValue(null, "src")?.trim()?.takeIf { it.startsWith("http") }
                        }
                        // Plain text of the tag (never throws, unlike nextText() on a tag with child elements)
                        if (inner == XmlPullParser.START_TAG && p.name == "display-name" && names.size < 4) {
                            inner = p.next()
                            if (inner == XmlPullParser.TEXT) { p.text?.trim()?.takeIf { it.isNotEmpty() }?.let { names.add(it) } }
                            continue
                        }
                        inner = p.next()
                    }
                    if (!id.isNullOrEmpty()) {
                        guide[id] = names
                        if (!listOff && ++chSeen % 1000 == 0 && gate.tight(0.70)) {
                            listOff = true
                            Diag.note("Guide: channel list for the picker cut at $chSeen channels (memory)")
                        }
                        if (!listOff) {
                            val lid = id.lowercase()
                            if (icon != null && lid !in icons) icons[lid] = icon
                            if (lid !in dir) dir[lid] = EpgOverrideLogic.GuideChannel(lid, names.firstOrNull() ?: id, icon, source)
                        }
                    }
                }
                if (ev == XmlPullParser.START_TAG && p.name == "programme" && !matched) {
                    matched = true
                    if (chans.isNotEmpty() && guide.isNotEmpty()) {
                        // T-378: a loose match of an earlier file gives way to a strict match of this one
                        val m = EpgMatchLogic.match(chans, guide, EpgMatchLogic.settled(red, bi, weak))
                        EpgMatchLogic.merge(m, red, bi, weak)
                        wanted = wantedIds + m.targets
                    }
                    guide.clear()
                }
                if (ev == XmlPullParser.START_TAG && p.name == "programme") {
                    val ch = p.getAttributeValue(null, "channel")?.lowercase()?.takeIf { it in wanted }
                    val pd = if (ch != null) past[ch] ?: 0 else 0
                    val s = if (ch != null) parseTime(p.getAttributeValue(null, "start"))?.plus(shiftSec) else null
                    val e = if (ch != null) parseTime(p.getAttributeValue(null, "stop"))?.plus(shiftSec) else null
                    // T-315 (PR #376): no text for channels, time ranges or programmes over the limit that are not stored
                    val keep = ch != null && s != null && e != null &&
                        e > now - (if (pd > 0) pd * 86400L else 3600L) && s < now + 129600 && epgSane(s, e) &&
                        (out[ch]?.size ?: 0) < MAX_PER_CHANNEL + pd * 48 &&
                        !EpgMergeLogic.covered(have[ch], s, e)   // T-566: an earlier file has a show at this time
                    var title = ""
                    var desc = ""
                    var inner = p.next()
                    while (!(inner == XmlPullParser.END_TAG && p.name == "programme") && inner != XmlPullParser.END_DOCUMENT) {
                        if (keep && inner == XmlPullParser.START_TAG) {
                            if (p.name == "title" && title.isEmpty()) title = p.nextText()
                            else if (p.name == "desc" && desc.isEmpty()) desc = p.nextText()
                        }
                        inner = p.next()
                    }
                    if (keep && ch != null && s != null && e != null) {
                        out.getOrPut(ch) { ArrayList() }.add(EpgEntry(pool.of(title), shortDesc(desc), s, e))
                    }
                    // Memory is getting tight: stop and keep what has been read so far (better gaps in the program than a crash)
                    // T-108 (F39): decided after a real collection (GcGate, as the playlist guards since F26): garbage counted as
                    // used memory cut the guide on a weak device ("truncated, memory tight", 3,048 of 3,062 channels)
                    if (++seen % 5000 == 0 && gate.tight(0.70)) { truncated = true; return }
                    // T-108 (F47): the load was stopped ([release]): stop reading (the caller drops what was read)
                    if (seen % 500 == 0 && !active()) return
                }
                ev = p.next()
            }
        }
    }
}

/** Small cache with an upper limit: the most recently used entries stay, the oldest drop out. */
class LruCache<K, V>(private val max: Int) {
    private val map = object : LinkedHashMap<K, V>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?) = size > max
    }
    @Synchronized operator fun get(k: K): V? = map[k]
    @Synchronized operator fun set(k: K, v: V) { map[k] = v }
    @Synchronized fun clear() = map.clear()
}

object Epg {
    private val cache = LruCache<String, Pair<Long, List<EpgEntry>>>(400)
    fun trim() { cache.clear(); EpgNet.nothing.clear() }
    private val LIVE_RE = Regex("""^(https?://[^/]+)/(?:live/)?([^/]+)/([^/]+)/(\d+)(?:\.\w+)?(?:\?.*)?$""")

    fun supported(item: Item): Boolean = LIVE_RE.matches(item.url) || Xmltv.hasItem(item)

    /** Address of the Xtream program query [action] for a channel or null if the channel has no Xtream address. */
    internal fun xtreamApi(item: Item, action: String): String? {
        val p = LIVE_RE.find(item.url)?.groupValues ?: return null
        return "${p[1]}/player_api.php?username=${p[2]}&password=${p[3]}&action=$action&stream_id=${p[4]}"
    }

    /** Xtream delivers title and description Base64-encoded, but some providers in plain text. */
    private fun decode(s: String): String {
        if (s.isBlank()) return ""
        return try {
            val d = String(Base64.decode(s, Base64.DEFAULT), Charsets.UTF_8)
            if (d.isBlank() || d.contains('\uFFFD')) s else d
        } catch (e: Exception) {
            s
        }
    }

    /** Reads "epg_listings" of an Xtream response; broken entries are skipped. Result sorted by start time. */
    internal fun parseListings(body: String, keep: (start: Long, end: Long) -> Boolean = { _, _ -> true }): List<EpgEntry> {
        val out = ArrayList<EpgEntry>()
        try {
            val a = JSONObject(body).optJSONArray("epg_listings")
            if (a != null) for (x in 0 until a.length()) {
                val o = a.optJSONObject(x) ?: continue
                val s = o.optString("start_timestamp").toLongOrNull() ?: continue
                val e = o.optString("stop_timestamp").toLongOrNull() ?: continue
                if (!epgSane(s, e) || !keep(s, e)) continue
                out.add(EpgEntry(decode(o.optString("title")), decode(o.optString("description")), s, e))
            }
        } catch (e: Exception) {
        }
        out.sortBy { it.start }
        return out
    }

    /** Running and upcoming shows of a channel. Order: cache, loaded XMLTV (immediately), then Xtream query. */
    suspend fun now(item: Item): List<EpgEntry> {
        val nowMs = System.currentTimeMillis()
        val nowSec = nowMs / 1000
        cache[item.id]?.let { if (nowMs - it.first < 120_000) return it.second }
        // Everything below (XMLTV filter, JSON parsing, Base64) runs off the main thread, whoever calls this
        return withContext(Dispatchers.Default) { nowFresh(item, nowMs, nowSec) }
    }

    private suspend fun nowFresh(item: Item, nowMs: Long, nowSec: Long): List<EpgEntry> {
        val local = Xmltv.realForItem(item).filter { it.end > nowSec }
        if (local.isNotEmpty() && current(local) != null && !Xmltv.isPublic(item)) return local.take(8).also { cache[item.id] = nowMs to it }
        val url = xtreamApi(item, "get_short_epg")
        if (url != null && !EpgNet.nothing.skip(url, nowMs)) {
            val body = EpgNet.fetch("$url&limit=8")
            if (body != null) {
                val out = EpgOffsetLogic.shift(parseListings(body), Xmltv.offsetOf(item)).filter { it.end > nowSec }
                if (out.isNotEmpty()) { cache[item.id] = nowMs to out; return out }
                EpgNet.nothing.empty(url, System.currentTimeMillis())
            }
        }
        // T-700: a real guide entry always wins over the channel name
        return local.take(8).ifEmpty { EventNames.entries(item).filter { it.end > nowSec } }
    }

    /** Cached result of [now] if it is still fresh, without any lookup or network (cheap enough for composition). */
    fun peek(item: Item): List<EpgEntry>? {
        val c = cache[item.id] ?: return null
        return if (System.currentTimeMillis() - c.first < 120_000) c.second else null
    }

    fun current(list: List<EpgEntry>): EpgEntry? {
        val n = System.currentTimeMillis() / 1000
        return list.firstOrNull { n >= it.start && n < it.end }
    }
}

data class Seg(val label: String, val start: Long, val end: Long)

object IntroDb {
    private val client = Net.base

    suspend fun get(tmdbId: Int, season: Int, episode: Int, durMs: Long): List<Seg> {
        val tv = if (season > 0 && episode > 0) "&season=$season&episode=$episode" else ""
        val url = "https://api.theintrodb.org/v3/media?tmdb_id=$tmdbId$tv&duration_ms=$durMs"
        val body = withContext(Dispatchers.IO) {
            try {
                client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    if (r.isSuccessful) r.body?.string() else null
                }
            } catch (e: Exception) {
                null
            }
        } ?: return emptyList()
        val out = ArrayList<Seg>()
        try {
            val o = JSONObject(body)
            // Only plausible sections (see SegLogic): missing end times for intro/recap or an "intro" in the middle of the episode
            // would otherwise lead to buttons that do not fit
            fun read(key: String, kind: Int, label: String) {
                val a = o.optJSONArray(key) ?: return
                for (x in 0 until a.length()) {
                    val s = a.optJSONObject(x) ?: continue
                    val st = if (!s.has("start_ms") || s.isNull("start_ms")) null else s.optLong("start_ms")
                    val en = if (!s.has("end_ms") || s.isNull("end_ms")) null else s.optLong("end_ms")
                    SegLogic.clean(kind, st, en, durMs)?.let { (a0, b0) -> out.add(Seg(label, a0, b0)) }
                }
            }
            read("intro", SegLogic.INTRO, "Intro überspringen")
            read("recap", SegLogic.RECAP, "Rückblick überspringen")
            read("credits", SegLogic.CREDITS, "Abspann überspringen")
        } catch (e: Exception) {
        }
        return out
    }
}