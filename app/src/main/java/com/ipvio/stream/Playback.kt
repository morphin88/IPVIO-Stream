package com.ipvio.stream

import android.content.Context
import android.media.MediaCodecList
import android.net.ConnectivityManager
import android.os.Build
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util

/**
 * What this device can do (determined once): largest screen resolution and whether a hardware decoder handles 4K (HEVC).
 * Basis for "Quality automatic": a weak device does not get a 4K source it cannot play smoothly.
 */
object DeviceCaps {
    @Volatile private var done = false
    var displayHeight = 0
        private set
    var hevc4k = false
        private set

    /** Starts the check on a background thread: the codec query takes noticeable time on weak boxes and must not delay the first screen. */
    fun initAsync(c: Context) {
        if (done) return
        val app = c.applicationContext
        Thread({ runCatching { init(app) } }, "device-caps").start()
    }

    /** Blocking; waits for a running [initAsync]. */
    @OptIn(UnstableApi::class)
    @Synchronized
    fun init(c: Context) {
        if (done) return
        val modes = runCatching {
            @Suppress("DEPRECATION")
            val d = (c.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
            d.supportedModes.map { maxOf(it.physicalHeight, it.physicalWidth * 9 / 16) } +
                maxOf(d.mode.physicalHeight, d.mode.physicalWidth * 9 / 16)
        }.getOrDefault(emptyList())
        // The panel of a TV, when its menus run below it. Both names are read: a TV may fill only one, whatever its Android version.
        val tv = runCatching { Util.isTv(c.applicationContext) }.getOrDefault(false)
        val panel = if (tv) listOf("vendor.display-size", "sys.display-size").map { runCatching { Util.getSystemProperty(it) }.getOrNull() }
        else emptyList()
        displayHeight = QualityLogic.screenHeight(modes, tv, panel)
        hevc4k = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { ci ->
                if (ci.isEncoder) return@any false
                val type = ci.supportedTypes.firstOrNull { it.equals("video/hevc", true) } ?: return@any false
                val hw = if (Build.VERSION.SDK_INT >= 29) ci.isHardwareAccelerated
                else !ci.name.startsWith("OMX.google.", true) && !ci.name.startsWith("c2.android.", true)
                hw && ci.getCapabilitiesForType(type).videoCapabilities?.isSizeSupported(3840, 2160) == true
            }
        }.getOrDefault(false)
        done = true
    }

    /** Short description for the settings. */
    fun summary(): String {
        val disp = when {
            displayHeight >= 2000 -> "4K-Bildschirm"
            displayHeight >= 1000 -> "Full-HD-Bildschirm"
            displayHeight > 0 -> "HD-Bildschirm"
            else -> "Bildschirm unbekannt"
        }
        return disp + " · 4K-Decoder: " + (if (hevc4k) "ja" else "nein")
    }

    /** Does the device currently have internet? (Without a network an error does not count against the link.) */
    // T-737: blocked by the kill switch counts as offline: no other source is tried and nothing is marked as broken
    fun online(c: Context): Boolean = !NetGate.blocked && runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        cm?.activeNetwork != null
    }.getOrDefault(true)
}

/** Settings for source/quality and what the app has learned about this device (applies to all profiles). */
object PlaybackPrefs {
    /** [QualityLogic.AUTO] … [QualityLogic.MAX_HD] */
    var quality by mutableIntStateOf(QualityLogic.AUTO)
        private set
    /** On stutter/error switch automatically to another (smaller) source. */
    var autoFallback by mutableStateOf(true)
        private set
    /** Detail page reads the tracks of the stream from its header (MediaProbe, T-033). */
    var probe by mutableStateOf(true)
        private set
    /** #146: tunneled playback for Live TV (video and audio through one hardware path). Off by default. */
    var tunneling by mutableStateOf(false)
        private set
    /** T-676 (#583): the last picture of the old channel stays while the next live channel starts. On by default. */
    var keepFrame by mutableStateOf(true)
        private set
    /** T-222: automatic retries after errors, [PlaybackTuningLogic.FEWER] … [PlaybackTuningLogic.MORE]; NORMAL = the old limits. */
    var retryLevel by mutableIntStateOf(PlaybackTuningLogic.NORMAL)
        private set
    /** T-222: on live stutter switch to another quality of the same channel (needs [autoFallback]). Off by default. */
    var liveFallback by mutableStateOf(false)
        private set
    /** T-222: muted live preview of a highlighted channel on the home screen. On by default. */
    var homePreview by mutableStateOf(true)
        private set
    /** T-379c: "Sound", [SoundModeLogic.AUTO] (as before) or [SoundModeLogic.DECODE] (decode in the app, no passthrough). Read when a player is built. */
    var soundMode by mutableIntStateOf(SoundModeLogic.AUTO)
        private set
    /** T-379f: "Match frame rate: Always" (only counts while [AppSettings.autoFps] is on). Off by default: the old behaviour is "Only seamless". */
    var fpsAlways by mutableStateOf(false)
        private set
    /** Learned limit: 3 = at most Full HD (4K stuttered here several times), 0 = none. */
    var learnedCap by mutableIntStateOf(0)
        private set
    private var fails4k = 0
    @Volatile private var inited = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio_playback", Context.MODE_PRIVATE)

    fun init(c: Context) {
        if (inited) return
        inited = true
        DeviceCaps.initAsync(c)
        val p = prefs(c)
        quality = p.getInt("quality", QualityLogic.AUTO).coerceIn(0, 3)
        autoFallback = p.getBoolean("fallback", true)
        probe = p.getBoolean("probe", true)
        tunneling = p.getBoolean("tunneling", false)
        keepFrame = p.getBoolean("keep_frame", true)
        readAhead = p.getBoolean("read_ahead", false)
        pipHome = p.getBoolean("pip_home", false)
        retryLevel = PlaybackTuningLogic.clamp(p.getInt("retry_level", PlaybackTuningLogic.NORMAL))
        liveFallback = p.getBoolean("live_fallback", false)
        // T-307g: no stored value yet -> the default of the device (off on a weak device); a stored value always wins
        homePreview = DevicePerfLogic.homePreviewValue(
            if (p.contains("home_preview")) p.getBoolean("home_preview", true) else null, perfMode(c), Mem.tier(c)
        )
        fpsAlways = p.getBoolean("fps_always", false)
        soundMode = SoundModeLogic.clamp(p.getInt("sound_mode", SoundModeLogic.AUTO))
        learnedCap = p.getInt("learned_cap", 0)
        fails4k = p.getInt("fails_4k", 0)
    }

    /** The choice of "Device performance" (stored by [DevicePerf]); read here because this object may start before it. */
    private fun perfMode(c: Context): Int =
        c.applicationContext.getSharedPreferences("ipvio_general", Context.MODE_PRIVATE).getInt("device_perf", DevicePerfLogic.AUTO).coerceIn(0, 2)

    /** The default of "Live preview on the home screen" on this device (T-307g); the player reset writes it. */
    fun homePreviewDefault(c: Context): Boolean = DevicePerfLogic.homePreviewDefault(perfMode(c), Mem.tier(c))

    /** Highest rank the automatic mode currently chooses. */
    fun cap(c: Context): Int {
        init(c)
        DeviceCaps.init(c)
        return QualityLogic.cap(quality, QualityLogic.deviceMax(DeviceCaps.displayHeight, DeviceCaps.hevc4k, learnedCap))
    }

    fun setQuality(c: Context, v: Int) { quality = v.coerceIn(0, 3); prefs(c).edit().putInt("quality", quality).apply() }
    fun setFallback(c: Context, v: Boolean) { autoFallback = v; prefs(c).edit().putBoolean("fallback", v).apply() }
    fun setProbe(c: Context, v: Boolean) { probe = v; prefs(c).edit().putBoolean("probe", v).apply() }
    fun setTunneling(c: Context, v: Boolean) { tunneling = v; prefs(c).edit().putBoolean("tunneling", v).apply() }
    /** T-719 (#586): larger read-ahead for movies (beta). Off by default; read when a stream is opened ([ReadAhead]). */
    var readAhead by mutableStateOf(false)
        private set
    fun setReadAhead(c: Context, v: Boolean) { readAhead = v; prefs(c).edit().putBoolean("read_ahead", v).apply() }
    /** T-706 (#617): the Home key puts the playing video into Android's small window. Off by default. */
    var pipHome by mutableStateOf(false)
        private set
    fun setPipHome(c: Context, v: Boolean) { pipHome = v; prefs(c).edit().putBoolean("pip_home", v).apply() }
    fun setKeepFrame(c: Context, v: Boolean) { keepFrame = v; prefs(c).edit().putBoolean("keep_frame", v).apply() }
    fun setRetryLevel(c: Context, v: Int) { retryLevel = PlaybackTuningLogic.clamp(v); prefs(c).edit().putInt("retry_level", retryLevel).apply() }
    fun setLiveFallback(c: Context, v: Boolean) { liveFallback = v; prefs(c).edit().putBoolean("live_fallback", v).apply() }
    fun setFpsAlways(c: Context, v: Boolean) { fpsAlways = v; prefs(c).edit().putBoolean("fps_always", v).apply() }
    fun setSoundMode(c: Context, v: Int) { soundMode = SoundModeLogic.clamp(v); prefs(c).edit().putInt("sound_mode", soundMode).apply() }
    fun setHomePreview(c: Context, v: Boolean) { homePreview = v; prefs(c).edit().putBoolean("home_preview", v).apply() }

    /** 4K had to give way here (stutter/decoder). After two times the automatic mode plays at most Full HD. */
    fun note4kTrouble(c: Context) {
        init(c)
        fails4k++
        val e = prefs(c).edit().putInt("fails_4k", fails4k)
        if (fails4k >= 2 && learnedCap == 0) { learnedCap = 3; e.putInt("learned_cap", 3) }
        e.apply()
    }

    fun resetLearned(c: Context) {
        fails4k = 0; learnedCap = 0
        prefs(c).edit().putInt("fails_4k", 0).putInt("learned_cap", 0).apply()
    }
}

/** Remembered audio/subtitle choice per title (series, movie, channel) – the next episode starts right straight away. */
object TrackMemory {
    private const val MAX = 300
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_tracks")

    fun get(c: Context, id: String): Pair<String?, String?>? =
        TrackLogic.decode(prefs(c).getString(id, null)?.substringAfter('#'))

    /** T-530: the language whose Play button was pressed, per title; until the app ends or a track is picked in the player. */
    private val asked = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun ask(id: String, lang: String) { if (lang == LangTagLogic.UNKNOWN) asked.remove(id) else asked[id] = lang }

    /** Audio language wanted for a title: the button pressed (T-530), otherwise the remembered track. */
    fun audio(c: Context, id: String): String? = asked[id] ?: get(c, id)?.first

    fun set(c: Context, id: String, audio: String?, text: String?) {
        asked.remove(id)
        val p = prefs(c)
        val e = p.edit().putString(id, System.currentTimeMillis().toString() + "#" + TrackLogic.encode(audio, text))
        val all = p.all
        if (all.size > MAX) all.entries.sortedBy { (it.value as? String)?.substringBefore('#')?.toLongOrNull() ?: 0L }
            .take(all.size - MAX).forEach { e.remove(it.key) }
        e.apply()
    }

    /** T-346 (#389): a language chosen on the detail page replaces the remembered audio track of this title; subtitles stay. */
    fun setAudio(c: Context, id: String, audio: String) {
        asked.remove(id)
        TrackLogic.withAudio(get(c, id), audio)?.let { set(c, id, it.first, it.second) }
    }
}

/**
 * Broken links: addresses that reported "no longer available" when playing or failed several times.
 * The app does NOT check thousands of addresses by itself (the provider would treat that as abuse) – it only remembers
 * what went wrong during playback. If a link plays again, it is released immediately.
 * T-684: when the user switched it on ([retry]), marked Live TV channels are tried again once a week, one at a time and only while nothing plays ([DeadRetry]).
 * The time of a try is stored as "_try_<hash>", the last run as "_retry_at" (keys with "_" are no broken links).
 */
object DeadLinks {
    private const val MAX = 3000
    private const val TRY = "_try_"
    private const val RUN_AT = "_retry_at"
    private val map = HashMap<Int, Triple<Int, Long, Boolean>>()
    @Volatile private var inited = false
    /** Changes only when toggling "hide" and when clearing – not with every new error (otherwise the whole list would be recomputed). */
    var version by mutableIntStateOf(0)
        private set
    var hide by mutableStateOf(false)
        private set
    var count by mutableIntStateOf(0)
        private set
    /** T-684: "Retry broken channels". Off by default: a try takes a connection to the provider that another device may need. */
    var retry by mutableStateOf(false)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio_dead", Context.MODE_PRIVATE)

    @Synchronized
    fun init(c: Context) {
        if (inited) return
        inited = true
        val p = prefs(c)
        hide = p.getBoolean("_hide", false)
        retry = p.getBoolean("_retry_on", false)
        for ((k, v) in p.all) {
            if (k.startsWith("_")) continue
            val d = DeadLinkLogic.decode(v as? String) ?: continue
            k.toIntOrNull()?.let { map[it] = d }
        }
        count = map.values.count { DeadLinkLogic.dead(it.first, it.third) }
        version++
    }

    @Synchronized
    fun isDead(url: String): Boolean {
        if (url.isEmpty()) return false
        val d = map[url.hashCode()] ?: return false
        return DeadLinkLogic.dead(d.first, d.third)
    }

    @Synchronized
    fun fail(c: Context, url: String, permanent: Boolean) {
        init(c)
        val k = url.hashCode()
        val old = map[k]
        val n = Triple((old?.first ?: 0) + 1, System.currentTimeMillis(), permanent || old?.third == true)
        map[k] = n
        val e = prefs(c).edit().putString(k.toString(), DeadLinkLogic.encode(n.first, n.second, n.third))
        if (map.size > MAX) map.entries.sortedBy { it.value.second }.take(map.size - MAX).toList().forEach { map.remove(it.key); e.remove(it.key.toString()).remove(TRY + it.key) }
        e.apply()
        count = map.values.count { DeadLinkLogic.dead(it.first, it.third) }
    }

    @Synchronized
    fun ok(c: Context, url: String) {
        init(c)
        if (map.remove(url.hashCode()) != null) {
            prefs(c).edit().remove(url.hashCode().toString()).remove(TRY + url.hashCode()).apply()
            count = map.values.count { DeadLinkLogic.dead(it.first, it.third) }
        }
    }

    fun setHide(c: Context, v: Boolean) {
        init(c)
        hide = v
        prefs(c).edit().putBoolean("_hide", v).apply()
        version++
    }

    /** T-684: the weekly retry of marked channels on or off; off also stops a running try. */
    @Synchronized
    fun setRetry(c: Context, v: Boolean) {
        init(c)
        retry = v
        prefs(c).edit().putBoolean("_retry_on", v).apply()
    }

    @Synchronized
    fun clear(c: Context) {
        map.clear()
        prefs(c).edit().clear().putBoolean("_hide", hide).putBoolean("_retry_on", retry).apply()
        count = 0
        version++
    }

    /** T-684: hash and last failure of every address that counts as broken. */
    @Synchronized
    fun marked(): Map<Int, Long> = map.filterValues { DeadLinkLogic.dead(it.first, it.third) }.mapValues { it.value.second }

    /** T-684: last weekly retry per hash. */
    @Synchronized
    fun triedAt(c: Context): Map<Int, Long> = prefs(c).all.entries.mapNotNull { (k, v) ->
        val hash = k.removePrefix(TRY).takeIf { k.startsWith(TRY) }?.toIntOrNull() ?: return@mapNotNull null
        (v as? Long)?.let { hash to it }
    }.toMap()

    @Synchronized
    fun tried(c: Context, url: String) {
        if (url.hashCode() in map) prefs(c).edit().putLong(TRY + url.hashCode(), System.currentTimeMillis()).apply()
    }

    fun retryRunAt(c: Context): Long = prefs(c).getLong(RUN_AT, 0L)

    fun setRetryRunAt(c: Context, at: Long) = prefs(c).edit().putLong(RUN_AT, at).apply()

    private var revived = false

    /** T-684: the channel answered the weekly retry. */
    @Synchronized
    fun revive(c: Context, url: String) {
        ok(c, url)
        revived = true
    }

    /** T-684: after a retry run: the shown list is filtered again when a hidden channel answered ([ok] alone keeps it). */
    @Synchronized
    fun refreshShown() {
        if (revived && hide) version++
        revived = false
    }

    /** List without broken movies and channels (series stay: there it concerns single episodes). */
    @Synchronized
    fun filter(list: List<Item>): List<Item> =
        if (map.isEmpty()) list else list.filterNot { it.kind != Kind.SERIES && isDead(it.url) }
}

/**
 * Several sources of the same movie (e.g. "Matrix" in 4K, FHD and HD as separate entries of the provider):
 * same kind, same cleaned title and same year. The language stays the same – the app never switches the language by itself
 * (T-099: other languages only when chosen on the detail page, see [withLanguages]).
 */
object Sources {
    /** T-069c: number index of the movies of the shown playlist, built in the background ([buildIndex], [use]); null until then. */
    @Volatile private var index: MovieSourceIndex? = null

    /** Same result as before; uses the index when it was built for this list, otherwise the pass over [all]. */
    fun alternatives(item: Item, all: List<Item>): List<Item> =
        index?.takeIf { it.all === all }?.alternatives(item) ?: MovieSourcesLogic.scan(item, all)

    /** The index for [all]: the current one if it was built for this list, otherwise a new one (call off the main thread). */
    fun buildIndex(all: List<Item>): MovieSourceIndex = index?.takeIf { it.all === all } ?: MovieSourceIndex.build(all)

    /** Makes [idx] the index used by [alternatives] (replaces the previous list's index). */
    fun use(idx: MovieSourceIndex) { index = idx; dbAlts.clear() }

    /** T-108e (E17): sources of titles read from the database in the database mode (detail page), for Play. */
    private val dbAlts = java.util.concurrent.ConcurrentHashMap<String, List<Item>>()

    /** Frees the index (new playlist, low memory); [alternatives] then scans until [prepare] runs again. */
    fun clearIndex() { index = null }

    /**
     * T-099: the sources of [item] in its language first, then the same movie in the other languages with their sources.
     * Lists show one language version per title; the detail page offers the others here. Choosing one is the only way the
     * language changes: playback never switches the language by itself (see MainActivity.start).
     */
    fun withLanguages(item: Item, all: List<Item>): List<Item> {
        // T-108e (E17): database mode: every entry of the title is in the database (memory holds the window). Read on the
        // detail page (background) and kept for Play, which runs on the main thread and must not read the database.
        if (PlaylistStore.dbKey != null && item.kind == Kind.MOVIE) {
            dbAlts[item.id]?.let { return withFound(item, it, all) }
            if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
                PlaylistStore.catalogNow()?.let { cat ->
                    val titleRows = runCatching { cat.sameTitle(item.mk) }.getOrNull()
                    if (titleRows != null) {
                        val filter = PlaylistStore.shownFilter()
                        // T-369: language versions with another title are found by the TMDB id (as in the memory mode)
                        val byId = if (item.tmdb > 0) runCatching { cat.sameTmdb(item.tmdb, item.kind) }.getOrNull().orEmpty() else emptyList()
                        val rows = MovieSourcesLogic.withTmdbRows(item, titleRows, byId)
                        val r = MovieSourcesLogic.fromRows(item, rows.filter(filter))
                        if (dbAlts.size > 100) dbAlts.clear()
                        dbAlts[item.id] = r
                        return withFound(item, r, all)
                    }
                }
            }
        }
        val own = alternatives(item, all)
        val others = LangVersions.others(item)
        if (item.kind != Kind.MOVIE || others.isEmpty()) return own
        return (own + others.flatMap { alternatives(it, all) }).distinctBy { it.id }
    }

    /**
     * T-356: [list] plus the versions of [item] in other languages that were found on the portal after the first load
     * (database mode: they are not in the database, see [LangVersions.addFound]), each with its own sources.
     */
    private fun withFound(item: Item, list: List<Item>, all: List<Item>): List<Item> {
        val others = LangVersions.others(item).filter { o -> list.none { it.id == o.id || it.lang == o.lang } }
        return if (others.isEmpty()) list else (list + others.flatMap { alternatives(it, all).ifEmpty { listOf(it) } }).distinctBy { it.id }
    }

    /**
     * T-530: before a movie is resumed outside its page: reads its sources in the database mode, so [WatchStore.target]
     * (main thread, no database access) knows the version watched last. Nothing to do otherwise.
     */
    suspend fun prepareResume(item: Item, e: Entry) {
        if (needsResumeRead(item, e)) kotlinx.coroutines.withContext(BgWork.io) { runCatching { withLanguages(item, PlaylistStore.channels) } }
    }

    fun needsResumeRead(item: Item, e: Entry): Boolean = PlaylistStore.dbKey != null && item.kind == Kind.MOVIE && e.url.isNotBlank() && e.url != item.url

    fun asVariants(list: List<Item>): List<Variant> {
        // Make labels unique (same quality in the same folder: "HD · Movies (2)") so they can be selected
        val seen = HashMap<String, Int>()
        // T-099: with versions in several languages the language comes first in the label (one language: as before)
        val multiLang = list.map { it.lang }.distinct().size > 1
        return list.map {
            val base = listOfNotNull(if (multiLang) LangTagLogic.name(it.lang) else null, it.quality, it.group.take(18)).joinToString(" · ").ifBlank { "Quelle" }
            val n = (seen[base] ?: 0) + 1
            seen[base] = n
            Variant(it.url, if (n == 1) base else "$base ($n)", it.quality, it.lang)
        }
    }
}
