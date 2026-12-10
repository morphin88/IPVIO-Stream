package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.io.Reader
import java.io.Writer
import java.nio.charset.Charset
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class PL(val name: String, val url: String)

/**
 * Playlists: list of saved logins, loading, cache.
 *
 * Loading flow (designed for providers with 800,000+ entries and devices with little memory):
 * 1. The login is remembered BEFORE the download (crash, power loss, app closed → loading resumes on next start).
 * 2. Download into a file (pl_*.part), not into memory. If the server allows it, an interrupted download is resumed.
 * 3. Parse entry by entry. Hidden languages are only counted. If the list is too big for the device and no
 *    language has been chosen yet, the user is asked which languages to load.
 * 4. The shown titles are stored (pl_*.bin, fast start) and the whole list compressed (pl_*.m3u.gz, ~10 %),
 *    so a different language selection works without a new download.
 */
object PlaylistStore {
    /**
     * The loaded entries – already without the languages hidden by the language filter.
     * Hidden languages are never loaded into memory in the first place (large providers: 283,000 → e.g. 57,000 titles).
     */
    private var rawChannels by mutableStateOf<List<Item>>(emptyList())
    /**
     * Adopt a new list. [shown] = already filtered by parental control (computed in the background), otherwise it is done here –
     * so filtering (regex over all titles) does not have to happen on the main thread while drawing.
     */
    private fun setItems(l: List<Item>, shown: List<Item>? = null) {
        LibMatch.reset()
        filtered = shown ?: shownOf(l); filteredFor = l; filteredVer = filterVer(); filteredBase = baseVer()
        rawChannels = l
    }

    /** State of the filters (parental control, "hide broken titles"): when it changes, the shown list is rebuilt. */
    private fun filterVer(): Int = Parental.version * 10_000 + (if (DeadLinks.hide) DeadLinks.version else 0) + IgnoredGroups.version * 1_000_000

    /** Filter state without the "ignore" part: a change here (e.g. parental control) is applied at once. */
    private fun baseVer(): Int = Parental.version * 10_000 + (if (DeadLinks.hide) DeadLinks.version else 0)

    /** Increased when a background refilter has finished, so readers of [channels] see the new list. */
    private var refilterTick by mutableIntStateOf(0)
    @Volatile private var filteredBase = -1
    @Volatile private var pendingVer = -1
    private var refilterJob: Job? = null
    private val refilterScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + BgWork.guard)   // T-093

    /**
     * Only the "ignore" filter changed (categories or bundles switched in settings): filter the whole list in the background
     * instead of on the main thread while drawing. Until it is done, readers keep the previous list.
     */
    @Synchronized private fun refilterLater(raw: List<Item>, ver: Int) {
        if (pendingVer == ver) return
        pendingVer = ver
        refilterJob?.cancel()
        refilterJob = refilterScope.launch {
            val r = shownOf(raw)
            withContext(Dispatchers.Main) {
                if (rawChannels === raw && filterVer() == ver) {
                    filtered = r; filteredFor = raw; filteredVer = ver; filteredBase = baseVer()
                    refilterTick++
                }
                if (pendingVer == ver) pendingVer = -1
            }
        }
    }

    private fun shownOf(l: List<Item>): List<Item> {
        var r = if (Parental.hideAdult) Parental.filter(l) else l
        if (DeadLinks.hide) r = DeadLinks.filter(r)
        if (!IgnoredGroups.isEmpty) r = IgnoredGroups.filter(r)
        return r
    }
    @Volatile private var filteredFor: List<Item>? = null
    @Volatile private var filteredVer = -1
    @Volatile private var filtered: List<Item> = emptyList()

    /** Number of titles per language in the whole playlist (including hidden ones) – for the language selection in settings. */
    var langCounts by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    /** Amount of data per language of the whole playlist – for the memory estimate ([fits]). */
    var langBytes by mutableStateOf<Map<String, Long>>(emptyMap())
        private set
    /** The language selection with which the shown titles were read. */
    @Volatile private var shownHidden: Set<String> = emptySet()
    /** T-108e: the language choice the shown titles were read with (a database of another choice is not used). */
    val hiddenNow: Set<String> get() = shownHidden
    /** T-108e: a sublist filter is active (the shown titles are only part of the playlist). */
    val sublistOn: Boolean get() = sublistFilter?.enabled == true

    /**
     * T-108f: key of the shown playlist while it is in the database mode (memory holds only the window, screens that need the
     * whole list read `pl_<key>.db`), otherwise null (memory mode, several playlists shown at once, or a sublist).
     */
    var dbKey by mutableStateOf<Int?>(null)
        private set

    /**
     * T-108 (E19): in the database mode, the movies and series of the whole playlist in the shown languages (its real type
     * counts, [afterStore]); null otherwise. Automatic genres follow the whole list, not the window.
     */
    @Volatile var dbVodTotal: Int? = null
        private set

    /** T-108f: the database of the shown playlist in the database mode, or null. Background thread only. */
    fun catalog(c: Context): Catalog? = dbKey?.let { k -> runCatching { Catalog.get(c, k) }.getOrNull() }

    @Volatile private var appCtx: Context? = null

    /**
     * T-108f (F4): titles of the database opened in this session (detail page), so a title the user then adds to favorites,
     * My list or the history can join the in-memory window ([adopt]) and show up in those rows at once. Small and bounded.
     */
    private val opened = object : LinkedHashMap<String, Item>(64, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Item>?): Boolean = size > 200
    }

    /** T-108f: remembers a title shown on a detail page in the database mode. Main thread. */
    fun noteOpened(i: Item) { if (dbKey != null && i.kind != Kind.LIVE) synchronized(opened) { opened[i.id] = i } }

    /**
     * T-108f (F4): the title [id] (opened from the database) joins the in-memory window, so the favorites, My list and history
     * rows find it before the next load (the next load keeps it anyway: it is a user reference). Main thread; no-op in the
     * memory mode or when the title is already in memory.
     */
    fun adopt(c: Context, id: String) {
        if (dbKey == null) return
        val u = primaryUrl ?: return
        if (primaryItems.any { it.id == id }) return
        val i = synchronized(opened) { opened[id] }
        // R3: a movie opened on its detail page joins at once; anything else (a series without its episodes, a favorite set
        // with a long press, from the phone, an import) is read from the database with the other missing references
        if (i != null && (i.kind != Kind.SERIES || i.episodes.isNotEmpty())) runCatching { appendItems(c, u, listOf(i)) }
        else syncRefs(c)
    }

    private val refScope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    @Volatile private var refJob: Job? = null

    /**
     * T-108 (R3): database mode: every title the user refers to (favorites, My list, history, resume points, imported lists)
     * that is not in the in-memory window is read from the database (shown languages, with episodes) and joins the window, so
     * its rows show it. Runs after every list is shown (the stored window of a later start does not hold titles adopted
     * since), after an import or a Trakt sync, and for a reference made without opening the title. Background; small (only
     * the missing references are read).
     */
    fun syncRefs(c: Context) {
        if (dbKey == null || refJob?.isActive == true) return
        val app = c.applicationContext
        refJob = refScope.launch {
            runCatching {
                val u = primaryUrl ?: return@launch
                val have = HashSet<String>(primaryItems.size * 2).also { s -> primaryItems.forEach { s.add(it.id) } }
                val missing = userRefs(app).filter { it !in have }
                if (missing.isEmpty()) return@launch
                val cat = catalog(app) ?: return@launch
                val items = cat.byIdsShown(missing, hiddenNow)
                if (items.isEmpty()) return@launch
                withContext(Dispatchers.Main) { if (primaryUrl == u) appendItems(app, u, items) }
                Diag.note("Database mode: ${items.size} of your titles read from the database into memory")
            }
        }
    }

    /** T-108e: [catalog] where no Context is at hand (detail sources). Background thread only. */
    fun catalogNow(): Catalog? = appCtx?.let { catalog(it) }

    /**
     * T-108e: the filters [channels] applies to the in-memory list (parental control, broken titles, ignored categories), for
     * one title read from the database in the database mode. Same rules as [shownOf].
     */
    fun shownFilter(): (Item) -> Boolean {
        val adult = Parental.hideAdult
        val broken = DeadLinks.hide
        val ignored = !IgnoredGroups.isEmpty
        val langs = hiddenLangs()
        return { i ->
            !(adult && ParentalLogic.isAdult(i.group, i.title)) && !(broken && DeadLinks.isDead(i.url)) &&
                !(ignored && IgnoredGroups.filter(listOf(i)).isEmpty()) && (langs.isEmpty() || i.lang !in langs)
        }
    }

    /**
     * T-108 (F10): languages the database readers leave out: the database mode keeps every language in the file, memory and
     * the screens show only the chosen ones (no effect on a file that holds only the shown languages).
     */
    fun hiddenLangs(): Set<String> = shownHidden.filterTo(HashSet()) { !LangTagLogic.isPseudo(it) }

    /**
     * T-108f (F5): marker of a stored list that is a database-mode window: the stamp of the database it belongs to (new
     * key in the existing "ipvio" preferences, nothing renamed). 0 = memory mode.
     */
    private fun dbMarkerKey(u: String) = "pl_db_" + key(u)
    private fun dbMarker(c: Context, u: String): Long = runCatching { prefs(c).getLong(dbMarkerKey(u), 0L) }.getOrDefault(0L)
    private fun setDbMarker(c: Context, u: String, stamp: Long) {
        val e = prefs(c).edit()
        if (stamp == 0L) e.remove(dbMarkerKey(u)) else e.putLong(dbMarkerKey(u), stamp)
        e.apply()
    }

    /** T-108g: the database of [u] is complete and belongs to the stored window ([dbMarker]). Background thread only. */
    private fun dbValid(c: Context, u: String, marker: Long): Boolean =
        marker != 0L && runCatching { Catalog.get(c, key(u))?.counts?.keysStamp == marker }.getOrDefault(false)

    /**
     * T-108f/g: after the stored list of a load was written: remember the mode; in the database mode the type counts are
     * the playlist's real counts (the window is smaller), and the clean-up of old files runs when switched on (G5).
     */
    private fun afterStore(c: Context, u: String, b: Built) {
        setDbMarker(c, u, if (b.db != null) b.stamp else 0L)
        val w = b.db ?: return
        prefs(c).edit().putString("cnt_" + key(u), PlaylistCountLogic.encode(PlaylistCountLogic.TypeCounts(w.total[0], w.total[1], w.total[2]))).apply()
        val gz = gzFile(c, u)
        if (CatalogSwitch.CLEANUP_OLD_FILES && CatalogModeLogic.cleanup(true, dbValid(c, u, b.stamp), gz.exists())) {
            runCatching { gz.delete() }
            Diag.note("Database mode: stored whole list removed (clean-up)")
        }
    }

    /** All entries as the app shows them: without hidden languages and, with parental control active, without adult content. */
    val channels: List<Item>
        get() {
            val raw = rawChannels
            val ver = filterVer()
            @Suppress("UNUSED_VARIABLE") val tick = refilterTick
            if (!Parental.hideAdult && !DeadLinks.hide && IgnoredGroups.isEmpty) return raw
            if (raw === filteredFor && ver != filteredVer && baseVer() == filteredBase) {
                // Only "ignore" changed: keep the previous list for a moment, filter in the background
                refilterLater(raw, ver)
                return filtered
            }
            if (raw !== filteredFor || ver != filteredVer) {
                filtered = shownOf(raw); filteredFor = raw; filteredVer = ver; filteredBase = baseVer()
            }
            return filtered
        }

    /** All loaded entries without the "Ignore" filters, parental control and broken titles – for managing ignored groups. */
    fun unfilteredChannels(): List<Item> = rawChannels

    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    /** #112: a saved playlist list exists but could not be decrypted, so the app starts empty. Shown on the empty home screen. */
    var unreadable by mutableStateOf(false)
    /**
     * Updating failed while the old list is still shown (the old list stays). Before, this stayed silent, so it looked as if
     * the playlist simply did not update. Shown in the playlist settings; cleared by the next successful load.
     */
    var refreshError by mutableStateOf<String?>(null)
        private set

    /** T-169 (#226): lets [RemoteConfig] report a login file that could not be used; the setter stays private. */
    fun reportRefreshError(msg: String) { refreshError = msg }
    /** true while downloading or parsing (not during fast reading of the cache) – then show the loading screen. */
    var heavy by mutableStateOf(false)
        private set
    /** Progress for the loading screen: current step, processed bytes and total size (-1 = unknown). */
    var phase by mutableStateOf("")
        private set
    var bytesRead by mutableLongStateOf(0L)
        private set
    var totalBytes by mutableLongStateOf(-1L)
        private set
    /** true as soon as download and parsing are done and only saving remains. */
    var downloadDone by mutableStateOf(false)
        private set
    /** Pending question: which languages should be loaded (very large playlist)? The loading screen then shows the selection. */
    var langAsk by mutableStateOf<LangAsk?>(null)
        private set
    /** T-109c: pending question for a playlist that was just added: which languages and categories should be loaded? */
    var contentAsk by mutableStateOf<ContentAsk?>(null)
        private set
    /** T-109c: the same question for a playlist that is already loaded (Settings > Playlists > "Choose content"). */
    var rechooseAsk by mutableStateOf<ContentAsk?>(null)
        private set
    /** True while the stored list is read for [rechooseAsk] (the settings button shows it). */
    var rechooseReading by mutableStateOf(false)
        private set
    /** T-109c: address of a playlist that was just added and still has to ask (set by [loadInner], used once by [buildOnce]). */
    @Volatile private var chooseFor: String? = null
    /** Start of the running download/parse (for the hints on long load times in the loading screen), 0 = none. */
    var loadStarted by mutableLongStateOf(0L)
        private set
    /** User wants to choose languages after all while loading: ask after the download or immediately while parsing. */
    var askRequested by mutableStateOf(false)
        private set
    var epgUrls: List<String> = emptyList()
    var catOrder by mutableStateOf<Map<String, Int>>(emptyMap())
    val lists = mutableStateListOf<PL>()
    var active by mutableIntStateOf(0)

    // ------------------------------------------------------------------ several playlists at the same time (round 20)
    /** Further playlists shown in addition to the active one (key = hash of the address, see [MultiLogic]). */
    var multi by mutableStateOf<Set<Int>>(emptySet())
        private set
    /** Merged list of all shown sources (with the duplicates hidden in "All"). */
    var merged by mutableStateOf(MultiLogic.Merged(emptyList(), emptySet(), emptyMap()))
        private set
    /** Names of the shown sources: 0 = active playlist, then the others. */
    var sourceNames by mutableStateOf<List<String>>(emptyList())
        private set
    /** Notice when a further playlist could not be loaded. */
    var extraError by mutableStateOf<String?>(null)
    private class Extra(val items: List<Item>, val epg: List<String>, val order: Map<String, Int>)
    private val extras = LinkedHashMap<String, Extra>()
    @Volatile private var primaryItems: List<Item> = emptyList()
    @Volatile private var primaryUrl: String? = null
    /** Address of the active playlist currently shown (null = none loaded). */
    val shownUrl: String? get() = primaryUrl
    private var primaryEpg: List<String> = emptyList()
    private var primaryOrder: Map<String, Int> = emptyMap()
    /** The active sublist name for the current playlist (null = full playlist). */
    @Volatile private var sublistName: String? = null
    /** The active sublist filter (null = none). Set before show() is called. */
    @Volatile private var sublistFilter: SublistFilter? = null
    /** Number of items that passed the sublist filter on the last load (for UI preview). */
    var sublistMatchCount by mutableStateOf(0)
        private set
    /** Total number of items parsed before sublist filtering (for UI preview). */
    var sublistTotalCount by mutableStateOf(0)
        private set

    /** Unique group/category values found in the loaded playlist at [url], sorted alphabetically. Used by the regular UI to show what is currently loaded. */
    suspend fun playlistGroups(url: String): List<String> = withContext(Dispatchers.IO) {
        if (primaryUrl != url) emptyList() else primaryItems.map { it.group }.distinct().sorted()
    }

    /** Unique language values found in the loaded playlist at [url], sorted alphabetically. Used by the regular UI to show what is currently loaded. */
    suspend fun playlistLanguages(url: String): List<String> = withContext(Dispatchers.IO) {
        if (primaryUrl != url) emptyList() else primaryItems.map { it.lang }.distinct().sorted()
    }

    /** All group/category values in the cached playlist at [url], before any sublist filtering, per kind (LIVE/MOVIE/SERIES). */
    suspend fun cachedPlaylistGroupsByKind(c: Context, url: String): Map<Kind, List<String>> = withContext(Dispatchers.IO) {
        readCache(c, url, emptySet())?.let {
            it.items.groupBy { it.kind }.mapValues { it.value.map { it.group }.distinct().sorted() }
        } ?: emptyMap()
    }

    /** All language values in the cached playlist at [url], before any sublist filtering, per kind (LIVE/MOVIE/SERIES). */
    suspend fun cachedPlaylistLanguagesByKind(c: Context, url: String): Map<Kind, List<String>> = withContext(Dispatchers.IO) {
        readCache(c, url, emptySet())?.let {
            it.items.groupBy { it.kind }.mapValues { it.value.map { it.lang }.distinct().sorted() }
        } ?: emptyMap()
    }

    /** Export all categories and languages from the cached playlist at [url] as CSV text.
     * Returns null if no cache exists for this playlist. No network access. */
    suspend fun exportPlaylistInfo(c: Context, url: String): String? = withContext(Dispatchers.IO) {
        val groups = cachedPlaylistGroupsByKind(c, url)
        val langs = cachedPlaylistLanguagesByKind(c, url)
        if (groups.isEmpty() && langs.isEmpty()) null else {
            val sb = StringBuilder()
            sb.append("Kind,Type,Value\n")
            for (kind in Kind.entries) {
                for (g in groups.getOrDefault(kind, emptyList()).sorted()) {
                    sb.append("${kind.displayName},Category,$g\n")
                }
            }
            for (kind in Kind.entries) {
                for (l in langs.getOrDefault(kind, emptyList()).sorted()) {
                    sb.append("${kind.displayName},Language,$l\n")
                }
            }
            sb.toString()
        }
    }
    @Volatile private var epgSig = 0L
    @Volatile private var inited = false
    private var initing = false   // T-047: set while [ensure] runs, so a call from inside it returns (as before)
    private val initLock = Any()
    private val loadLock = Mutex()

    /** T-108 (F57): a load, a playlist switch or a filter change holds the load lock (the test build's read test waits). */
    val loadRunning: Boolean get() = loadLock.isLocked

    /**
     * The parsed list of a playlist as last shown, kept softly (the system may drop it under memory pressure), so switching
     * back to it needs no disk read and no parsing. Valid only while [gen] of the playlist is unchanged (any write of its
     * stored cache bumps it) and the language/content selection is the same.
     */
    private class Snap(
        val items: List<Item>, val epg: List<String>, val order: Map<String, Int>,
        val counts: Map<String, Int>, val bytes: Map<String, Long>, val hidden: Set<String>, val gen: Int
    )
    private val stash = java.util.concurrent.ConcurrentHashMap<String, java.lang.ref.SoftReference<Snap>>()
    private val gens = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private fun bumpGen(url: String) { gens.merge(url, 1, Int::plus); stash.remove(url) }
    @Volatile private var job: Job? = null
    /** Last parse was too big: show the language selection on the next load with a UI. */
    @Volatile private var askNext = false
    @Volatile private var call: Call? = null

    // T-140: its own dispatcher, so cancel() can stop every request of a load (also the Xtream interface calls) without touching other features
    private val client = Net.withTimeouts(20, 120).newBuilder().dispatcher(okhttp3.Dispatcher()).addInterceptor(TlsFallback.interceptor()).build()

    private val XTREAM = Regex("""^(https?://[^/]+)/get\.php\?.*?username=([^&]+).*?password=([^&]+)""")
    // Common player identifier: some providers throttle unknown identifiers heavily (browser/VLC then load much faster)
    private const val UA = "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    /** A fully downloaded but not yet parsed list is reused for this long. */
    private const val RAW_MAX_AGE = 12 * 3_600_000L
    /** Free space that should remain at least after the download. */
    private const val SPACE_RESERVE = 64L * 1024 * 1024

    const val MSG_CANCEL = "Laden abgebrochen. Deine Angaben bleiben gespeichert."
    const val MSG_TOO_BIG = "Die gewählten Inhalte sind zu groß für den Speicher dieses Geräts. Bitte weniger Sprachen wählen."
    const val MSG_INCOMPLETE = "Die Playlist kam nur unvollständig an. Bitte später erneut versuchen."

    /** Question for very large playlists: which languages should be loaded? */
    class LangAsk(val counts: Map<String, Int>, val bytes: Map<String, Long>, val preselect: Set<String>, val budget: Long) {
        internal val answer = CompletableDeferred<Set<String>?>()
        val titles: Int get() = counts.values.sum()
        fun titlesOf(shown: Set<String>): Int = counts.entries.sumOf { if (it.key in shown) it.value else 0 }
        fun estimate(shown: Set<String>): Long = LoadLogic.estimate(bytes, counts.keys - shown)
        fun fits(shown: Set<String>): Boolean = estimate(shown) <= budget
        /** Chosen (shown) languages, null = cancel. */
        fun choose(shown: Set<String>?) { answer.complete(shown) }
        /** Skip: load the whole playlist. */
        fun chooseAll() { answer.complete(counts.keys) }
    }

    /**
     * T-109c: the question for a newly added playlist. [cats] = every category of the list as the parser reads it. The answer is
     * the set of categories to leave out (empty = keep everything), null = cancel.
     */
    class ContentAsk(
        val cats: List<ContentChoiceLogic.Category>, val appLang: String,
        /** The categories left out by an earlier choice of this playlist (null = first choice: the languages decide). */
        val initial: Set<String>? = null,
        /** Categories of the earlier choice's scan; those not in it are new (empty = none known). */
        val known: Set<String> = emptySet()
    ) {
        internal val answer = CompletableDeferred<Set<String>?>()
        fun choose(excluded: Set<String>?) { answer.complete(excluded) }
    }

    /** Show the language selection anyway while loading (hint after 15 minutes). */
    fun requestLanguageChoice() { askRequested = true }

    /** Thrown while parsing when the user requested the language selection in the meantime. */
    private class AskAgain : RuntimeException("Sprachauswahl")

    /** Language of the device (not of the app), e.g. "de". */
    private fun systemLang(): String = try {
        android.content.res.Resources.getSystem().configuration.locales[0].language
    } catch (e: Exception) { java.util.Locale.getDefault().language }

    /** How much memory the playlist may use at most. */
    fun budget(): Long = LoadLogic.budget(Runtime.getRuntime().maxMemory())

    /** T-132 (option B): budget of the database-mode window; small heaps keep room for the TV guide. */
    private fun windowBudget(): Long = CatalogModeLogic.windowBudget(budget(), Runtime.getRuntime().maxMemory())

    /** Does this language selection fit in memory? (Estimate from the last parse; unknown = yes.) */
    fun fits(hidden: Set<String>): Boolean = LoadLogic.fits(langBytes, hidden, budget())

    /** Cancel the running load (back twice in the loading screen). The data stays saved. */
    fun cancel() {
        error = MSG_CANCEL
        askRequested = false
        langAsk?.choose(null)
        runCatching { call?.cancel() }
        runCatching { client.dispatcher.cancelAll() }   // T-140: Xtream interface calls were not stopped, Back seemed to do nothing
        job?.cancel()
    }

    /** T-109e: the question asked during the download was cancelled: the running download stops at its next check. */
    @Volatile private var dlAbort = false

    private fun cancelled() = job?.isActive == false || dlAbort

    private fun prefs(c: Context) = c.getSharedPreferences("ipvio", Context.MODE_PRIVATE)

    private fun ensure(c: Context) {
        if (appCtx == null) appCtx = c.applicationContext   // T-108e: for database reads without a Context at hand
        if (inited) return
        // T-047: also called by the read-ahead thread; other threads wait until the lists are filled
        synchronized(initLock) {
            if (inited || initing) return
            initing = true
            try { ensureOnce(c) } finally { inited = true }
        }
    }

    private fun ensureOnce(c: Context) {
        cleanupStale(c)
        IdAlias.load(c)   // T-170 (#227)
        val p = prefs(c)
        // Prefers the encrypted version; the old plain-text version is adopted and replaced on first start.
        val enc = p.getString("lists_enc", null)
        val dec = if (enc != null) Secrets.decrypt(enc) else null
        // #112: the saved list exists but cannot be decrypted (e.g. the key was lost). It is kept, see persist()
        if (enc != null && dec == null) { unreadable = true; Diag.report("The saved playlist list could not be decrypted") }
        val json = dec ?: p.getString("lists", "[]")
        // T-175 (#255): a damaged entry is skipped, the entries after it are kept
        PlaylistListLogic.parse(json).forEach { lists.add(PL(it.name, it.url)) }
        val old = p.getString("url", null)
        if (lists.isEmpty() && old != null) lists.add(PL(hostOf(old), old))
        active = p.getInt("active", 0).coerceIn(0, maxOf(lists.size - 1, 0))
        multi = MultiLogic.decodeKeys(p.getString("multi", null))
        initHealth(c)
        syncFailover(c)
        if (enc == null && lists.isNotEmpty()) persist(c)   // taking over the old plaintext list (after "active" is set)
        // T-175 (#255): right after a box start the keystore may not be ready yet: try again for about a minute
        if (hasUnreadable(c)) retryUnreadable(c, delayFirst = true)
    }

    /** T-175 (#255): true when a stored list copy is still waiting to be read (current list, stash or the older single copy). */
    private fun hasUnreadable(c: Context): Boolean {
        val p = prefs(c)
        return unreadable || p.contains("lists_enc_stash") || p.contains("lists_enc_unreadable")
    }

    @Volatile private var retrying = false

    /**
     * T-175 (#255): reads the stored list copies that could not be decrypted earlier and merges their playlists back. Runs at the
     * start (about 12 tries, 5 s apart) and on every resume of the app. Nothing is removed unless its copy was read.
     */
    fun retryUnreadable(c: Context, delayFirst: Boolean = false) {
        val app = c.applicationContext
        if (retrying) return
        retrying = true
        switchScope.launch {
            try {
                var tries = 0
                while (true) {
                    if (delayFirst || tries > 0) delay(5_000)
                    val done = withContext(Dispatchers.IO) { runCatching { recoverUnreadable(app) }.getOrDefault(false) }
                    tries++
                    if (done || !hasUnreadable(app) || !delayFirst || tries >= 12) break
                }
                // #112: tells a late keystore (recovered above) from a key that stays missing, in the next report
                if (hasUnreadable(app)) Diag.note("Saved playlists: still not readable after $tries tries (secure key late or missing)")
            } finally { retrying = false }
        }
    }

    /** One pass of [retryUnreadable]. True when no unreadable copy is left. */
    private fun recoverUnreadable(c: Context): Boolean {
        ensure(c)
        val p = prefs(c)
        val tokens = ArrayList<String>()
        PlaylistListLogic.stashTokens(p.getString("lists_enc_stash", null)).let { tokens.addAll(it) }
        p.getString("lists_enc_unreadable", null)?.let { if (it !in tokens) tokens.add(it) }
        val current = p.getString("lists_enc", null)
        if (unreadable && current != null && current !in tokens) tokens.add(current)
        var recovered = emptyList<PlaylistListLogic.Entry>()
        val readTokens = ArrayList<String>()
        for (t in tokens) {
            val json = Secrets.decrypt(t) ?: continue
            recovered = PlaylistListLogic.merge(recovered, PlaylistListLogic.parse(json))
            readTokens.add(t)
        }
        if (readTokens.isEmpty()) { if (tokens.isEmpty()) unreadable = false; return tokens.isEmpty() }
        synchronized(initLock) {
            val merged = PlaylistListLogic.merge(lists.map { PlaylistListLogic.Entry(it.name, it.url) }, recovered)
            for (i in lists.size until merged.size) lists.add(PL(merged[i].name, merged[i].url))
            if (readTokens.size == tokens.size) unreadable = false   // every waiting copy was read
            persist(c)
            // Only copies that were read are dropped; the others stay for the next try
            val e = prefs(c).edit()
            var stash = p.getString("lists_enc_stash", null)
            for (t in readTokens) stash = PlaylistListLogic.stashRemove(stash, t)
            if (stash == null) e.remove("lists_enc_stash") else e.putString("lists_enc_stash", stash)
            if (p.getString("lists_enc_unreadable", null) in readTokens) e.remove("lists_enc_unreadable")
            e.commit()
        }
        Diag.note("Playlists were read from an earlier stored copy (${recovered.size} entries)")
        return !hasUnreadable(c)
    }

    /** Delete leftovers of aborted downloads older than two days (a raw file can be over 200 MB). */
    private fun cleanupStale(c: Context) {
        runCatching {
            val now = System.currentTimeMillis()
            c.filesDir.listFiles { f ->
                f.name.startsWith("pl_") && (f.name.endsWith(".m3u") || f.name.endsWith(".part") || f.name.endsWith(".info") || f.name.endsWith(".tmp"))
            }?.filter { now - it.lastModified() > 2 * 86_400_000L }?.forEach { it.delete() }
        }
    }

    private fun persist(c: Context) {
        val a = JSONArray()
        for (l in lists) a.put(JSONObject().put("name", l.name).put("url", l.url))
        val e = prefs(c).edit().putInt("active", active).putString("multi", MultiLogic.encodeKeys(multi)).remove("url")
        val token = Secrets.encrypt(a.toString())
        // #112: never replace an unreadable saved list without keeping it (the link and login may still be recoverable)
        val prev = prefs(c).getString("lists_enc", null)
        if (prev != null && Secrets.decrypt(prev) == null) {
            if (!prefs(c).contains("lists_enc_unreadable")) e.putString("lists_enc_unreadable", prev)
            // T-175 (#255): every unreadable copy is kept (additive key), not only the first one
            e.putString("lists_enc_stash", PlaylistListLogic.stashAdd(prefs(c).getString("lists_enc_stash", null), prev))
        }
        if (token != null) e.putString("lists_enc", token).remove("lists")
        else e.putString("lists", a.toString()).remove("lists_enc")
        e.commit()   // T-175 (#255): written at once, not later (a box that is switched off right after adding lost the list)
    }

    // ------------------------------------------------------------------ remembered load job

    /** The playlist currently being added (or not finished last time), otherwise null. */
    fun pending(c: Context): LoadLogic.Pending? {
        val p = prefs(c)
        val enc = p.getString("pending_enc", null)
        return LoadLogic.Pending.decode((if (enc != null) Secrets.decrypt(enc) else null) ?: p.getString("pending", null))
    }

    private fun writePending(c: Context, v: LoadLogic.Pending?) {
        val e = prefs(c).edit()
        if (v == null) e.remove("pending_enc").remove("pending")
        else {
            val token = Secrets.encrypt(v.encode())
            if (token != null) e.putString("pending_enc", token).remove("pending") else e.putString("pending", v.encode()).remove("pending_enc")
        }
        e.commit()   // straight to disk: a crash right afterwards must not lose anything
    }

    fun clearPending(c: Context) {
        writePending(c, null)
        // A finished or cancelled add no longer needs its own failover group (see [adding])
        if (adding != null) { adding = null; if (inited) syncFailover(c) }
    }

    private fun failPending(c: Context, msg: String) {
        runCatching { pending(c)?.let { writePending(c, it.copy(state = LoadLogic.FAILED, msg = msg)) } }
    }

    /** Playlists for transfer to another device (plain text – only via the code-protected route). */
    fun exportLists(c: Context): JSONArray {
        ensure(c)
        val a = JSONArray()
        for (l in lists) {
            val o = JSONObject().put("name", l.name).put("url", l.url)
            backups(c, l.url).takeIf { it.isNotEmpty() }?.let { o.put("backups", JSONArray(it)) }
            PlaylistExpiry.get(c, l.url)?.let { o.put("expiry", it) }   // T-210 (optional, older versions ignore it)
            a.put(o)
        }
        return a
    }

    /** Add transferred playlists (existing addresses stay as they are). Without an active list the first becomes active. */
    fun importLists(c: Context, a: JSONArray) {
        ensure(c)
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val u = PlaylistLogic.normalizeUrl(o.optString("url")) ?: continue
            if (u.startsWith("file://")) continue   // files exist only on the old device
            if (lists.none { it.url == u }) {
                lists.add(PL(o.optString("name").ifBlank { hostOf(u) }, u))
                o.optJSONArray("backups")?.let { b -> setBackups(c, u, (0 until b.length()).map { b.optString(it) }) }
                if (o.has("expiry")) PlaylistExpiry.set(c, u, o.optLong("expiry"))   // T-210
            }
        }
        active = active.coerceIn(0, maxOf(lists.size - 1, 0))
        persist(c)
        syncFailover(c)
        // Write to disk immediately (the app restarts right away)
        prefs(c).edit().commit()
    }

    fun hostOf(url: String): String {
        if (url.startsWith("file://")) return url.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Playlist" }
        return try {
            val u = StalkerLogic.parse(url)?.portal ?: url
            android.net.Uri.parse(u).host ?: "Playlist"
        } catch (e: Exception) { "Playlist" }
    }

    fun savedUrl(c: Context): String? { ensure(c); return lists.getOrNull(active)?.url }

    /**
     * T-171 (#232): reload of the active playlist started by the button in the home header, like "Aktive Playlist neu laden"
     * in the settings. Runs in the store's own scope, so leaving the home screen does not cancel it. False = nothing started
     * (no playlist, or a load is running).
     */
    fun reloadActiveAsync(c: Context): Boolean {
        val app = c.applicationContext
        val u = savedUrl(app)
        if (!HomeReloadLogic.canStart(u != null, loading || loadLock.isLocked)) return false
        switchScope.launch { if (u != null && !loadLock.isLocked) load(app, u, false) }
        return true
    }

    /** Resolve the active sublist filter for [url] (null = load the full playlist). */
    fun activeSublist(c: Context, url: String): SublistFilter? {
        ensure(c)
        val name = SublistStore.active(c, key(url))
        if (name == null) return null
        return SublistStore.allFor(c, key(url)).firstOrNull { it.name == name }?.filter
    }

    /** How many entries of [url] match the active sublist filter: (matching, total). Computes by parsing once without storing. */
    suspend fun previewCount(c: Context, url: String): Pair<Int, Int> {
        ensure(c)
        val u = PlaylistLogic.normalizeUrl(url) ?: return Pair(0, 0)
        val f = activeSublist(c, u)
        if (f == null || !f.enabled) return Pair(0, 0)
        return previewCount(c, u, f)
    }

    /** How many entries of [url] match [f]: (matching, total). Uses already-loaded items when possible, otherwise reads from cache (fast). */
    suspend fun previewCount(c: Context, url: String, f: SublistFilter): Pair<Int, Int> {
        ensure(c)
        if (!f.enabled) return Pair(0, 0)
        val u = PlaylistLogic.normalizeUrl(url) ?: return Pair(0, 0)
        return withContext(Dispatchers.IO) {
            try {
                val items: List<Item> = if (primaryUrl == u) {
                    primaryItems
                } else {
                    val cached = readCache(c, u, emptySet())
                    if (cached != null) cached.items else {
                        val (src, cs) = downloadWithRetry(c, u)
                        val b = build(c, u, src, false, cs, ask = false, null, db = false)
                        b.parsed.items
                    }
                }
                val total = items.size
                val matching = items.count { f.matches(it) }
                Pair(matching, total)
            } catch (e: Exception) { Pair(0, 0) }
        }
    }

    /** Xtream address (user and password URL-encoded) or null if a value is missing or invalid. */
    fun xtreamUrl(host: String, user: String, pass: String): String? = PlaylistLogic.xtreamUrl(host, user, pass)

    // ------------------------------------------------------------------ Backup servers (Xtream)

    private const val BACKUP_PREFIX = "xt_backup_"
    private fun backupKey(u: String) = BACKUP_PREFIX + key(u)

    /** Saved backup servers of an Xtream playlist (without the main server), otherwise empty. */
    fun backups(c: Context, url: String): List<String> {
        val s = prefs(c).getString(backupKey(url), null) ?: return emptyList()
        return runCatching { JSONArray(s).let { a -> (1 until a.length()).map { a.getString(it) } } }.getOrDefault(emptyList())
    }

    /**
     * Save the backup servers of an Xtream playlist (empty entries are dropped, any number). Stored as
     * [main server, backup…] so failover also applies to a playlist that is still being added ([adding]).
     */
    fun setBackups(c: Context, url: String, backups: List<String>) {
        ensure(c)
        val base = XtreamLogic.fromUrl(url)?.base ?: return
        adding = url
        val g = HostFailoverLogic.group(base, backups)
        val e = prefs(c).edit()
        if (g.size > 1) e.putString(backupKey(url), JSONArray(g).toString()) else e.remove(backupKey(url))
        e.apply()
        syncFailover(c)
    }

    private const val HEALTH_KEY = "xt_host_health"

    /** Load the saved server state and save future changes (once at start). */
    private fun initHealth(c: Context) {
        val app = c.applicationContext
        runCatching {
            val o = JSONObject(prefs(app).getString(HEALTH_KEY, null) ?: "{}")
            HostFailover.loadHealth(o.keys().asSequence().associateWith { k ->
                val a = o.getJSONArray(k); HostFailover.Health(a.getInt(0) == 1, a.getLong(1))
            })
        }
        HostFailover.onHealthChange = { m ->
            val o = JSONObject()
            for ((k, h) in m) o.put(k, JSONArray().put(if (h.ok) 1 else 0).put(h.at))
            prefs(app).edit().putString(HEALTH_KEY, o.toString()).apply()
        }
    }

    /** Servers of this playlist (main and backups) that were not reachable last time. */
    fun downServers(c: Context, url: String): List<String> {
        HostFailover.healthVersion   // recompose when the state changes
        val base = XtreamLogic.fromUrl(url)?.base ?: return emptyList()
        return (listOf(base) + backups(c, url)).filter { HostFailover.health(it)?.ok == false }
    }

    /** Playlist URL passed to [setBackups] that may not be in [lists] yet (new playlist while it loads). */
    @Volatile private var adding: String? = null

    /**
     * Hand the groups to [HostFailover]: one per Xtream playlist in [lists] (plus [adding]), also for playlists without
     * backups, so their requests never go to another playlist's servers. Saved groups of playlists that no longer
     * exist (e.g. a failed add, or a changed password) are ignored.
     */
    private fun syncFailover(c: Context) {
        val p = prefs(c)
        val urls = lists.map { it.url } + listOfNotNull(adding?.takeIf { a -> lists.none { it.url == a } })
        HostFailover.setGroups(urls.mapNotNull { u ->
            val base = XtreamLogic.fromUrl(u)?.base ?: return@mapNotNull null
            val saved = p.getString(backupKey(u), null)?.let { v ->
                runCatching { JSONArray(v).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull()
            }
            saved?.takeIf { it.isNotEmpty() } ?: listOf(base)
        })
    }

    fun activate(c: Context, i: Int) { ensure(c); if (i in lists.indices) { active = i; persist(c) } }

    fun rename(c: Context, i: Int, name: String) {
        ensure(c)
        if (i in lists.indices && name.isNotBlank()) { lists[i] = PL(name.trim(), lists[i].url); persist(c) }
    }

    fun remove(c: Context, i: Int) {
        ensure(c)
        if (i !in lists.indices) return
        deleteFiles(c, lists[i].url)
        PlaylistRefresh.clear(c, lists[i].url)
        RemoteConfig.set(c, lists[i].url, null)   // T-169 (#226)
        prefs(c).edit().remove(backupKey(lists[i].url)).apply()
        PlaylistExpiry.clear(c, lists[i].url)   // T-210
        if (adding == lists[i].url) adding = null
        extras.remove(lists[i].url)
        multi = multi - key(lists[i].url)
        lists.removeAt(i)
        active = active.coerceIn(0, maxOf(lists.size - 1, 0))
        persist(c)
        syncFailover(c)
        if (lists.isEmpty()) setItems(emptyList())
    }

    private fun fetchOrder(url: String): Map<String, Int> {
        val m = XTREAM.find(url) ?: return emptyMap()
        val base = "${m.groupValues[1]}/player_api.php?username=${m.groupValues[2]}&password=${m.groupValues[3]}&action="
        val out = LinkedHashMap<String, Int>()
        for (act in listOf("get_vod_categories", "get_series_categories", "get_live_categories")) {
            try {
                val body = client.newCall(Request.Builder().url(base + act)
                    .header("User-Agent", UA)
                    .header("Accept", "*/*")
                    .header("Accept-Language", "en-US,en;q=0.9,de;q=0.8")
                    .header("Connection", "keep-alive")
                    .build()).execute().use { r ->
                    if (r.isSuccessful) r.body?.string() else null
                } ?: continue
                val a = JSONArray(body)
                for (i in 0 until a.length()) {
                    val n = a.getJSONObject(i).optString("category_name")
                    if (n.isNotBlank() && !out.containsKey(n)) out[n] = i
                }
            } catch (e: Exception) {
            }
        }
        return out
    }

    // ------------------------------------------------------------------ files per playlist

    internal fun key(url: String) = url.trim().hashCode()
    private fun cacheFile(c: Context, url: String) = File(c.filesDir, "pl_" + key(url) + ".bin")

    /** #90: this playlist address sends the app's own user-agent (the user opted in when adding it). */
    fun nativeUa(c: Context, url: String): Boolean = prefs(c).getBoolean(PlaylistUaLogic.prefKey(key(url)), false)
    fun setNativeUa(c: Context, url: String, on: Boolean) { prefs(c).edit().putBoolean(PlaylistUaLogic.prefKey(key(url)), on).apply() }
    private fun uaFor(c: Context, url: String): String = PlaylistUaLogic.pick(nativeUa(c, url), BuildConfig.VERSION_NAME)

    /** #111: number of live channels, movies and series of a loaded playlist (stored at load time). */
    fun saveTypeCounts(c: Context, url: String, items: List<Item>) {
        val t = PlaylistCountLogic.TypeCounts(
            live = items.count { it.kind == Kind.LIVE },
            movies = items.count { it.kind == Kind.MOVIE },
            series = items.count { it.kind == Kind.SERIES },
        )
        prefs(c).edit().putString("cnt_" + key(url), PlaylistCountLogic.encode(t)).apply()
    }

    fun typeCounts(c: Context, url: String): PlaylistCountLogic.TypeCounts? =
        PlaylistCountLogic.decode(prefs(c).getString("cnt_" + key(url), null))
    private fun gzFile(c: Context, url: String) = File(c.filesDir, "pl_" + key(url) + ".m3u.gz")
    private fun rawFile(c: Context, url: String) = File(c.filesDir, "pl_" + key(url) + ".m3u")
    /** Stalker portal: categories of which only the newest titles were fetched while loading (see [StalkerMore]). */
    fun stalkerMoreFile(c: Context, url: String) = File(c.filesDir, "stalker_more_" + key(url) + ".tsv")
    private fun partFile(c: Context, url: String) = File(c.filesDir, "pl_" + key(url) + ".part")
    private fun infoFile(c: Context, url: String) = File(c.filesDir, "pl_" + key(url) + ".info")
    private fun tmp(f: File) = File(f.path + ".tmp")

    private fun deleteFiles(c: Context, url: String) {
        bumpGen(url)
        setDbMarker(c, url, 0L)   // T-108f
        if (url.startsWith("file://")) runCatching { File(java.net.URI(url)).takeIf { it.path.contains("/imports/") }?.delete() }
        val db = CatalogDb.file(c, key(url))   // T-108b: playlist database and the files SQLite may leave next to it
        Catalog.drop(db)   // T-108c: close a read connection first; the packed search keys go with the database
        val main = listOf(cacheFile(c, url), gzFile(c, url), rawFile(c, url), partFile(c, url), infoFile(c, url), Catchup.file(c, url), stalkerMoreFile(c, url)) +
            CatalogDb.filesOf(db) + Catalog.keysFile(c, key(url))
        // T-108 (F52): also what a load stopped by the system left: the temporary episode storage and the key writer's parts
        val left = CatalogDb.filesOf(EpisodeSpillDb.file(c, key(url))) + CatalogDb.filesOf(CatalogDb.tmpFile(c, key(url))) +
            SearchKeysLogic.Writer.partsOf(tmp(Catalog.keysFile(c, key(url))))
        (main + main.map { tmp(it) } + left).forEach { runCatching { it.delete() } }
    }

    private fun writeCache(
        c: Context, url: String, list: List<Item>, epg: List<String>, order: Map<String, Int>,
        counts: Map<String, Int>, bytes: Map<String, Long>, hidden: Set<String>
    ) {
        bumpGen(url)
        try {
            val t0 = SpeedLog.now()
            val f = cacheFile(c, url)
            val t = tmp(f)
            val prof = LoadProfile.start("stored list")   // T-135: test builds only
            try {
                BufferedOutputStream(FileOutputStream(t), 1 shl 16).use { PlaylistCacheIO.write(it, url, list, epg, order, counts, bytes, hidden) }
            } finally {
                prof?.finish(6)
            }
            f.delete()
            t.renameTo(f)
            SpeedLog.since("S7", "stored list written", t0, list.size)   // T-108b
        } catch (e: Exception) {
        }
    }

    private fun readHeader(c: Context, url: String): PlaylistCacheIO.Cached? {
        val f = cacheFile(c, url)
        if (!f.exists()) return null
        return try {
            BufferedInputStream(FileInputStream(f), 1 shl 12).use { PlaylistCacheIO.readHeader(it, url) }
        } catch (e: Exception) {
            runCatching { f.delete() }
            null
        }
    }

    private fun readCache(c: Context, url: String, hidden: Set<String>): PlaylistCacheIO.Cached? {
        val f = cacheFile(c, url)
        if (!f.exists()) return null
        return try {
            BufferedInputStream(FileInputStream(f), 1 shl 16).use { PlaylistCacheIO.read(it, url, hidden, guard(askable = false)) }
        } catch (e: ParseStop) {
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { f.delete() }
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** T-047: stored list read ahead on a background thread at the start (result for one address, language selection and file state). */
    private class Pre(val url: String, val hidden: Set<String>, val stamp: Long, val task: java.util.concurrent.FutureTask<PlaylistCacheIO.Cached?>)
    @Volatile private var pre: Pre? = null

    private fun stampOf(f: File): Long = f.length() * 31 + f.lastModified()

    /**
     * Starts reading the stored list of the active playlist while the first screen is built (call from a background thread).
     * Same conditions as [fromLocal]; if anything differs there, the result is simply not used. Nothing is shown from here.
     */
    fun preread(c: Context) {
        try {
            val u = savedUrl(c)?.let { PlaylistLogic.normalizeUrl(it) } ?: return
            if (pending(c)?.autoResume == true) return   // the add screen continues loading instead
            val hidden = PlaylistMode.withMode(c, u, LangFilter.hidden)
            val head = readHeader(c, u) ?: return
            if (head.hidden != hidden || head.counts.isEmpty()) return
            val f = cacheFile(c, u)
            val task = java.util.concurrent.FutureTask<PlaylistCacheIO.Cached?> { readCache(c, u, hidden) }
            pre = Pre(u, hidden, stampOf(f), task)
            task.run()
        } catch (e: Throwable) {
            pre = null
        }
    }

    /** The read-ahead result if it still fits (waits if it is still running), otherwise null. Used once. */
    private fun takePreread(c: Context, u: String, hidden: Set<String>): PlaylistCacheIO.Cached? {
        val p = pre ?: return null
        pre = null
        if (p.url != u || p.hidden != hidden || p.stamp != stampOf(cacheFile(c, u))) return null
        return try { p.task.get() } catch (e: Exception) { null }
    }

    private fun sig(l: List<Item>): Long {
        var s = l.size.toLong()
        for (i in l) s = s * 31 + i.id.hashCode()
        return s
    }

    /**
     * Guard for long reads (every 2,000 entries): abort by the user, and stop before memory runs out.
     * A controlled abort with a notice is better than a crash in the middle of parsing.
     */
    /**
     * T-108 (F21): the guard of a database-mode parse. Memory holds only the window there, so a tight heap first makes the
     * window smaller ([CatalogModeLogic.Window.shrink]) and the parse goes on; only when nothing is left to drop does it stop
     * as before (then F17 and the old message). One Diagnostics line with the numbers when it had to shrink or stop.
     */
    /** T-108 (F36): the playlist whose in-memory list was reduced for a reload ([slimForReload]); null = none. */
    @Volatile private var slimmed: String? = null

    private fun slimForReload(c: Context, u: String) {
        val refs = userRefs(c)
        val keep = primaryItems.filter { it.kind == Kind.LIVE || it.id in refs }
        stash.remove(u)   // the soft copy of the whole list for a fast switch
        primaryItems = keep; resetIds()
        rebuild(c)
        slimmed = u
        releaseCaches(c)
        if (CatalogModeLogic.freeGuideOnReload(Runtime.getRuntime().maxMemory())) releaseGuide()   // F43
        Diag.note("Database mode: memory keeps ${keep.size} titles (live channels and your titles) while the playlist is read again")
    }

    /** T-108 (F36): a reload that reduced the in-memory list failed: the stored list (the previous window) is shown again. */
    private suspend fun restoreAfterSlim(c: Context, u: String) {
        if (slimmed == u) {
            slimmed = null
            // F40: after a cancel the load's job is cancelled, and the read guard of the stored list stopped at once on it
            // (the list stayed at its live channels): the restore reads without that job
            job = null
            val r = runCatching { withContext(Dispatchers.IO) { fromLocal(c, u, allowGz = false, ask = false, noDbStart = true) } }
            Diag.note("Database mode: stored list shown again after the reload " + if (r.getOrNull() == Local.OK) "stopped" else "stopped, not read (" + (r.exceptionOrNull()?.javaClass?.simpleName ?: "none stored") + ")")
        }
        restartGuide(c)
    }

    /**
     * T-108 (F53): the window after a reload had to be read with a quarter of the budget (the parse's leftovers were still in
     * memory, F38). Once the list is shown and the remote has been quiet for a while, the whole window is read again from the
     * database (the titles in memory are reused, F41) and shown and stored when it keeps more titles, so this session and the
     * next start have the same window as after a first load. Background. The read does not hold the load lock (a playlist
     * switch, a filter change or a load would be refused meanwhile): a load that starts stops it at its next check, and the
     * result is used only when the shown list did not change in the meantime.
     */
    private fun topUpLater(c: Context, u: String) {
        val app = c.applicationContext
        refScope.launch {
            runCatching {
                delay(TOP_UP_DELAY_MS)
                Calm.await()
                if (primaryUrl != u || dbKey == null || loadLock.isLocked) return@launch
                val cat = catalog(app) ?: return@launch
                val hidden = shownHidden
                val now = primaryItems
                val t0 = SpeedLog.now()
                val ws = cat.window(hidden, userRefs(app), windowBudget(), now.associateBy { it.id }) { loadLock.isLocked }
                if (ws == null || !CatalogModeLogic.topUpBetter(ws.items.size, now.size) || !loadLock.tryLock()) {
                    Diag.note("Database mode: whole window read again, not used (" + (ws?.items?.size ?: "memory tight or a load started") + ")")
                    return@launch
                }
                try {
                    if (primaryUrl != u || primaryItems !== now || shownHidden != hidden) {
                        Diag.note("Database mode: whole window read again, not used (the list changed meanwhile)")
                        return@launch
                    }
                    writeCache(app, u, ws.items, primaryEpg, primaryOrder, langCounts, langBytes, hidden)
                    show(app, u, ws.items, primaryEpg, primaryOrder, langCounts, langBytes, hidden)
                    Diag.note("Database mode: whole window read again, ${ws.items.size} titles in memory (before ${now.size}) in ${SpeedLog.now() - t0} ms")
                } finally {
                    loadLock.unlock()
                }
            }
        }
    }

    /** T-108 (F53): wait after a reload before [topUpLater] reads the whole window (the screens and the guide come first). */
    private const val TOP_UP_DELAY_MS = 30_000L

    /** T-108 (F37): frees the TV guide held in memory; the next shown list (or [restartGuide]) reads the stored copy again. */
    private fun releaseGuide() {
        val loading = Xmltv.busy
        val (ch, shows) = Xmltv.release()
        // F47: a guide load that was running is stopped too; the guide must come back after the load even when nothing of it
        // was on screen yet (before: no new start, the guide stayed empty until the next app start)
        if (CatalogModeLogic.guideRestart(ch, loading)) { epgSig = 0L; guideFreed = true }
        if (ch > 0) Diag.note(CatalogModeLogic.guideLine(ch, shows))
    }

    /** T-108 (F37): the TV guide was freed by a database-mode read ([Xmltv.release]) and no new list was shown since. */
    @Volatile private var guideFreed = false

    /** T-108 (F37): a failed load freed the guide and showed no new list: the guide of the shown list is read again. */
    private fun restartGuide(c: Context) {
        if (!guideFreed) return
        guideFreed = false
        val vis = rawChannels
        if (vis.isEmpty()) return
        runCatching {
            epgSig = epgUrls.hashCode().toLong() * 31 + sig(vis.filter { it.kind == Kind.LIVE })
            Xmltv.start(c, epgUrls, vis, 6_000L)
        }
    }

    /**
     * T-108 (F25): frees what the app can rebuild (image cache, metadata cache, guide caches, screen caches, the search index,
     * the title index of the person pages) before or during a database-mode read while a list is shown.
     */
    private fun releaseCaches(c: Context) {
        runCatching { Mem.trim(c) }
        runCatching { clearHomeCache() }
        runCatching { SearchCache.clear() }
        runCatching { LibMatch.reset() }
        // T-108 (F53): kept database results that hold the previous database's object and cards (counted again when needed)
        runCatching { BrowseFacetsDb.clear(); CatCounts.clear() }
    }

    private fun dbGuard(w: CatalogModeLogic.Window, spill: SpillCtl?, gate: GcGate, askable: Boolean, release: () -> Unit): () -> Unit {
        val j = job
        var flushedLast = false
        var released = false
        val rt = Runtime.getRuntime()
        fun usedMb() = (rt.totalMemory() - rt.freeMemory()) / 1_000_000
        // F24/F26: on Android System.gc() normally does nothing, so the heap use includes garbage; the database mode decides on
        // the live heap after a real collection (Runtime.gc), forced at most every 15 s (or at once near the limit, GcGate)
        fun tightAfterGc(): Boolean = gate.tight(DB_TIGHT)
        return check@{
            if (j != null && !j.isActive) throw CancellationException("abgebrochen")
            // F49: only a parse that may ask stops for the language question; the database retries of build() run with
            // ask = false, and an AskAgain from them ended the load with "loading failed (AskAgain)"
            if (askable && askRequested) throw AskAgain()
            if (!tightAfterGc()) { flushedLast = false; return@check }
            // T-108 (F22): first move the collected episodes to device storage (the parser does it right after this check);
            // only when the live heap is still tight at the next decision, right after a move, is the window made smaller
            if (spill != null && !flushedLast) {
                spill.want = true
                flushedLast = true
                gate.soon()   // decide again at the next check, after the move
                if (spill.flushes == 0) Diag.note(CatalogModeLogic.spillLine(usedMb(), rt.maxMemory() / 1_000_000))
                return@check
            }
            flushedLast = false
            var ok = false
            while (w.shrink()) {
                rt.gc()
                if (!Mem.heapTight(DB_TIGHT)) { ok = true; break }
            }
            if (!ok && !released) {
                // F25: the window is at its minimum: free the caches the app can rebuild before giving up
                released = true
                release()
                // F37: the TV guide held in memory goes too (the stored copy stays; the guide is read again after the load)
                releaseGuide()
                rt.gc()
                ok = !Mem.heapTight(DB_TIGHT)
                Diag.note("Database mode: caches freed while reading, heap ${usedMb()} of ${rt.maxMemory() / 1_000_000} MB")
            }
            gate.soon()
            Diag.note(CatalogModeLogic.tightLine(ok, usedMb(), rt.maxMemory() / 1_000_000, w.kept, w.total[0], w.shrunk))
            if (!ok) throw ParseStop("Speicher")
        }
    }

    /** T-108 (F26): least time between two forced collections of the database-mode guard. */
    private const val DB_GC_GAP_MS = 15_000L

    /** T-108 (F26): a [GcGate] on this process's heap. */
    private fun heapGate(gapMs: Long): GcGate {
        val rt = Runtime.getRuntime()
        return GcGate(gapMs, { (rt.totalMemory() - rt.freeMemory()).toDouble() / rt.maxMemory() }, { android.os.SystemClock.elapsedRealtime() }, { rt.gc() })
    }

    /** T-108 (F23): heap use at which the database mode moves episodes or shrinks the window. */
    private const val DB_TIGHT = 0.75

    private fun guard(askable: Boolean = true): () -> Unit {
        val j = job
        // T-108 (F26, maintainer approval 2026-12-02): System.gc() normally does not collect on Android, so this guard stopped
        // loads ("too big") because of garbage; it now decides after a real collection, forced at most every 5 s
        val gate = heapGate(5_000L)
        return {
            if (j != null && !j.isActive) throw CancellationException("abgebrochen")
            if (askable && askRequested) throw AskAgain()
            if (gate.tight(0.85)) throw ParseStop("Speicher")
        }
    }

    // ------------------------------------------------------------------ Download

    /** Downloads the list into a file, with up to two retries on connection loss (resumed if the server allows it). */
    private suspend fun downloadWithRetry(c: Context, u: String): Pair<File, Charset> {
        var last: IOException? = null
        for (attempt in 0 until 3) {
            try {
                return download(c, u)
            } catch (e: IOException) {
                if (cancelled()) throw CancellationException("abgebrochen")
                if (!PlaylistLogic.retryable(e)) throw e
                last = e
                if (attempt < 2) { phase = "Verbindung unterbrochen – neuer Versuch …"; delay(3000) }
            }
        }
        if (last is IncompleteDownload) throw PlaylistError(MSG_INCOMPLETE)
        throw last ?: IOException("Download")
    }

    /** The list arrived only in part. Never parsed, never stored as cache; retried like a lost connection. */
    private class IncompleteDownload : IOException("Download unvollständig")

    /** true if the size of the last list download was unknown (then [download] checks it for completeness). */
    @Volatile private var lastUnsized = false

    private fun charsetOf(name: String?): Charset = try { Charset.forName(name ?: "UTF-8") } catch (e: Exception) { Charsets.UTF_8 }

    /**
     * Downloads the list into a file – not into working memory. Returns the finished file and its charset.
     * If a fully downloaded but unparsed file exists (crash/power loss while parsing), it is used.
     */
    private fun download(c: Context, u: String): Pair<File, Charset> {
        // Uploaded file (phone page or file picker): already on the device
        if (u.startsWith("file://")) {
            val f = File(java.net.URI(u))
            if (!f.exists() || f.length() == 0L) throw PlaylistError("Die Playlist-Datei ist nicht mehr da. Bitte erneut hochladen.")
            phase = "Playlist wird gelesen …"
            return f to Charsets.UTF_8
        }
        StalkerLogic.parse(u)?.let { return downloadStalker(c, u, it) }
        val acct = XtreamLogic.fromUrl(u)
        if (acct == null) {
            // Shown on the Diagnostics page: a plain M3U address has movies and series only if the list itself has them
            Diag.note(hostOf(u) + ": M3U address (not an Xtream login), movies and series come only from the list")
            return downloadList(c, u)
        }
        // T-109d: a choice made before the download: only the chosen categories come through the provider's API
        if (AppSettings.chooseOnlyDownload && ContentChoiceStore.onlyChosen(c, u)) {
            val cut = ContentChoiceStore.get(c, u)?.mapTo(HashSet()) { LoadLogic.normGroup(XtreamLogic.attr(it)) }
            if (cut != null) {
                try {
                    Diag.note(hostOf(u) + ": Xtream, only the chosen categories through the provider's API (" + cut.size + " left out)")
                    return downloadApi(c, u, acct, cut)
                } catch (e: PlaylistError) {
                    if (e.message?.startsWith("Zugang abgelehnt") == true) throw e
                    Diag.note(hostOf(u) + ": the API did not deliver the chosen categories (" + (e.message ?: "?").take(60) + "), loading the whole list")
                }
            }
        }
        // If get.php has already failed once for this login, use the API right away
        if (useApi(c, u)) { Diag.note(hostOf(u) + ": Xtream, loaded through the provider's API"); return apiOrList(c, u, acct) }
        val got = try {
            downloadList(c, u)
        } catch (e: PlaylistError) {
            return apiInstead(c, u, acct, e)
        } catch (e: IncompleteDownload) {
            // get.php was cut off: the API delivers JSON, where a cut always fails instead of looking like a short list
            return apiInstead(c, u, acct, PlaylistError(MSG_INCOMPLETE))
        }
        val head = runCatching { got.first.inputStream().use { s -> val b = ByteArray(512); val k = s.read(b); if (k > 0) String(b, 0, k, got.second) else "" } }.getOrDefault("")
        if (XtreamLogic.looksLikeM3u(head)) {
            if (!lastUnsized || !missesCategories(acct, got.first, got.second)) {
                val r = vodViaApi(c, u, acct, got)
                // get.php list kept (no switch to the API): its series have no IDs, so their "last modified" comes from
                // the API's series list, matched by name. After a switch, downloadApi saved it by series ID.
                if (!useApi(c, u)) SeriesMod.fetchByName(c, key(u), XtreamApi(client, uaFor(c, u)), acct)
                return r
            }
            // Most of the provider's live categories are missing: the list arrived only in part
            got.first.delete(); infoFile(c, u).delete()
            return apiInstead(c, u, acct, PlaylistError(MSG_INCOMPLETE))
        }
        // 200, but no list (error page, empty response): try the API
        got.first.delete(); infoFile(c, u).delete()
        return apiInstead(c, u, acct, PlaylistError("Der Server hat keine gültige Playlist geliefert."))
    }

    /**
     * Some providers deliver only live channels through get.php (for example "type=m3u" or a live-only output setting),
     * while their API has movies and series. The list then loaded without any movie or series. If the list has none and
     * the provider lists movie or series categories, the whole list is loaded through the API instead (remembered for this
     * login, like [apiInstead]). If the API fails, the get.php list is kept, so the live channels never get lost.
     */
    private fun vodViaApi(c: Context, u: String, acct: XtreamLogic.Acct, got: Pair<File, Charset>): Pair<File, Charset> {
        val host = hostOf(u)
        val groups = runCatching { scanOf(got.first, got.second).vod }.getOrNull() ?: return got
        if (cancelled()) throw CancellationException("abgebrochen")
        val api = XtreamApi(client, uaFor(c, u))
        if (groups.movies.isNotEmpty() || groups.series.isNotEmpty()) {
            // T-067: some providers put only part of their movies or series into get.php. Most of the provider's movie or
            // series categories missing from the list: load the whole list through the API (two small requests to check).
            val ta = SpeedLog.now()   // T-135
            val vodApi = runCatching { api.vodCategoryNames(acct) }.getOrDefault(emptyList())
            val serApi = runCatching { api.seriesCategoryNames(acct) }.getOrDefault(emptyList())
            SpeedLog.since("S7", "provider categories asked", ta, vodApi.size + serApi.size, "categories")
            val partial = LoadLogic.missingCategories(vodApi, groups.movies) || LoadLogic.missingCategories(serApi, groups.series)
            PlaylistDiag.log("vod", "get.php movie categories ${groups.movies.size}/${vodApi.size}, series ${groups.series.size}/${serApi.size}, partial=$partial")
            if (!partial) { Diag.note("$host: Xtream list (get.php) with movies or series"); return got }
            Diag.note("$host: Xtream list (get.php) misses most movie or series categories (movies ${groups.movies.size} of ${vodApi.size}, series ${groups.series.size} of ${serApi.size}): loading through the API")
        } else {
            if (!runCatching { api.hasVodCategories(acct) }.getOrDefault(false)) {
                Diag.note("$host: Xtream list (get.php) without movies or series; the provider's API lists no movie or series categories either")
                return got
            }
            Diag.note("$host: Xtream list (get.php) without movies or series, the provider's API has them: loading through the API")
            PlaylistDiag.log("vod", "get.php has no movies or series, the provider lists them: API")
        }
        // downloadApi writes the same raw file: keep the get.php list aside until the API list is complete
        val keep = File(got.first.path + ".liveonly")
        keep.delete()
        if (!got.first.renameTo(keep)) return got
        infoFile(c, u).delete()
        return try {
            downloadApi(c, u, acct).also {
                prefs(c).edit().putBoolean(apiKey(u), true).apply()
                keep.delete()
                Diag.note("$host: loaded through the API")
            }
        } catch (e: CancellationException) {
            keep.delete()
            throw e
        } catch (e: Exception) {
            PlaylistDiag.log("vod", "API failed, keeping the get.php list: " + e.javaClass.simpleName)
            Diag.note("$host: API failed (" + e.javaClass.simpleName + "), the live channels of get.php are kept")
            got.first.delete()
            if (keep.renameTo(got.first)) got else throw e
        }
    }

    private fun apiKey(u: String) = "xt_api_" + key(u)
    private fun useApi(c: Context, u: String) = prefs(c).getBoolean(apiKey(u), false)

    /**
     * The API is the known-good path for this login. If it delivers an incomplete list (e.g. no films although the
     * provider has film categories), the marker is dropped and the complete M3U (get.php) is tried once.
     */
    private fun apiOrList(c: Context, u: String, acct: XtreamLogic.Acct): Pair<File, Charset> = try {
        downloadApi(c, u, acct)
    } catch (e: PlaylistError) {
        if (!e.incomplete) throw e
        prefs(c).edit().remove(apiKey(u)).apply()
        downloadList(c, u)
    }

    /** get.php failed: load via player_api.php and remember that for this login. If that fails too, the clearer error counts. */
    private fun apiInstead(c: Context, u: String, acct: XtreamLogic.Acct, first: PlaylistError): Pair<File, Charset> {
        if (cancelled()) throw CancellationException("abgebrochen")
        return try {
            val r = downloadApi(c, u, acct)
            prefs(c).edit().putBoolean(apiKey(u), true).apply()
            r
        } catch (e: CancellationException) {
            throw e
        } catch (e: PlaylistError) {
            throw if (e.message?.startsWith("Zugang abgelehnt") == true) e else first
        } catch (e: IOException) {
            throw first
        } catch (e: Exception) {
            throw first
        }
    }

    /** API access for the episodes of a series that are only loaded when it is opened ([LazySeries]). */
    /** #90: the user-agent of the active playlist (the series belong to it), VLC if unknown. */
    internal fun xtreamApi(c: Context? = null): XtreamApi {
        val u = lists.getOrNull(active)?.url
        return XtreamApi(client, if (c != null && u != null) uaFor(c, u) else UA)
    }

    /** Build the list via the provider's API (see [XtreamApi]) and store it like a finished download. */
    private fun downloadApi(c: Context, u: String, acct: XtreamLogic.Acct, cut: Set<String>? = null): Pair<File, Charset> {
        val raw = rawFile(c, u)
        val info = infoFile(c, u)
        val part = partFile(c, u)
        val pi = LoadLogic.PartInfo.decode(runCatching { info.readText() }.getOrNull())?.takeIf { it.urlHash == key(u) }
        // (a list made for another choice is never reused: [cut] != null starts again)
        if (cut == null && pi != null && raw.exists() && raw.length() > 0 && System.currentTimeMillis() - raw.lastModified() < RAW_MAX_AGE) {
            return raw to Charsets.UTF_8
        }
        raw.delete(); part.delete()
        bytesRead = 0L; totalBytes = -1L; downloadDone = false
        val api = XtreamApi(client, uaFor(c, u))
        api.onPhase = { phase = it }
        api.check = { if (cancelled()) throw CancellationException("abgebrochen") }
        // Shown bytes = written list + movies/series still in temporary files (fetched in parallel). Never goes backwards:
        // when a temporary file is appended to the list, its part moves from one counter to the other.
        val lock = Any()
        var listN = 0L
        var tempN = 0L
        fun show() { val v = listN + tempN; if (v > bytesRead) bytesRead = v }
        api.onTempBytes = { k -> synchronized(lock) { tempN += k; show() } }
        val counter = CountingOut(FileOutputStream(part)) { k -> synchronized(lock) { listN = k; show() } }
        try {
            val n = OutputStreamWriter(BufferedOutputStream(counter, 1 shl 16), Charsets.UTF_8).use { w -> api.write(acct, w, cut) }
            PlaylistDiag.log("download(api)", "entries=$n bytes=${part.length()}")
            if (n == 0) throw PlaylistError("Keine Sender in der Playlist gefunden.")
        } catch (e: Throwable) {
            part.delete()
            throw e
        }
        info.writeText(LoadLogic.PartInfo(key(u), null, null, "UTF-8").encode())
        if (!part.renameTo(raw)) throw IOException("Datei konnte nicht umbenannt werden")
        SeriesMod.save(c, key(u), acct.base, api.seriesMod)
        return raw to Charsets.UTF_8
    }

    /** Stalker portal: build the list via the portal's API (see [StalkerApi]). */
    private fun downloadStalker(c: Context, u: String, src: StalkerLogic.Source): Pair<File, Charset> {
        val raw = rawFile(c, u)
        val info = infoFile(c, u)
        val part = partFile(c, u)
        val pi = LoadLogic.PartInfo.decode(runCatching { info.readText() }.getOrNull())?.takeIf { it.urlHash == key(u) }
        if (pi != null && raw.exists() && raw.length() > 0 && System.currentTimeMillis() - raw.lastModified() < RAW_MAX_AGE) return raw to Charsets.UTF_8
        raw.delete(); part.delete()
        bytesRead = 0L; totalBytes = -1L; downloadDone = false
        val counter = CountingOut(FileOutputStream(part)) { bytesRead = it }
        var more: List<StalkerLogic.CatRef> = emptyList()
        try {
            OutputStreamWriter(BufferedOutputStream(counter, 1 shl 16), Charsets.UTF_8).use { w ->
                StalkerApi.write(src, w, { phase = it }, { if (cancelled()) throw CancellationException("abgebrochen") }) { more = it }
            }
        } catch (e: Throwable) {
            part.delete()
            throw e
        }
        info.writeText(LoadLogic.PartInfo(key(u), null, null, "UTF-8").encode())
        if (!part.renameTo(raw)) throw IOException("Datei konnte nicht umbenannt werden")
        // Only after a successful load: which categories are loaded further on opening
        runCatching { stalkerMoreFile(c, u).writeText(StalkerLogic.encodeCats(more)) }
        StalkerMore.reset()
        return raw to Charsets.UTF_8
    }

    private fun downloadList(c: Context, u: String): Pair<File, Charset> {
        val raw = rawFile(c, u)
        val info = infoFile(c, u)
        val part = partFile(c, u)
        val pi = LoadLogic.PartInfo.decode(runCatching { info.readText() }.getOrNull())?.takeIf { it.urlHash == key(u) }
        if (pi != null && raw.exists() && raw.length() > 0 && System.currentTimeMillis() - raw.lastModified() < RAW_MAX_AGE) {
            lastUnsized = false   // was checked when it was downloaded
            return raw to charsetOf(pi.charset)
        }
        raw.delete()
        lastUnsized = false
        var offset = if (pi != null && part.exists()) part.length() else 0L
        // After a power loss the last written bytes may be missing or corrupt: go back a bit
        if (offset > 0) { offset = maxOf(0L, offset - 65_536); RandomAccessFile(part, "rw").use { it.setLength(offset) } }
        val extra = if (pi != null) LoadLogic.resumeHeaders(offset, pi.etag, pi.lastModified) else emptyMap()
        if (extra.isEmpty()) offset = 0L
        val rb = Request.Builder().url(u)
            .header("User-Agent", uaFor(c, u))
            .header("Accept", "*/*")
            .header("Accept-Language", "en-US,en;q=0.9,de;q=0.8")
            .header("Connection", "keep-alive")
        extra.forEach { (k, v) -> rb.header(k, v) }
        phase = if (offset > 0) "Download wird fortgesetzt …" else "Verbindung zum Server wird aufgebaut …"
        bytesRead = offset; totalBytes = -1L; downloadDone = false
        val td = SpeedLog.now()   // T-134
        val cl = client.newCall(rb.build())
        call = cl
        try {
            cl.execute().use { r ->
                var append = false
                when (LoadLogic.resumeAction(r.code, r.header("Content-Range"), offset)) {
                    LoadLogic.APPEND -> append = true
                    LoadLogic.RESTART -> offset = 0L
                    else -> {
                        if (offset > 0) { part.delete(); info.delete() }   // resuming went wrong: start from the beginning on the next attempt
                        throw PlaylistError(if (r.code == 206 || r.code == 416) "Download konnte nicht fortgesetzt werden. Bitte erneut versuchen." else PlaylistLogic.httpError(r.code))
                    }
                }
                val body = r.body ?: throw PlaylistError("Der Server hat keine Daten geliefert.")
                val len = body.contentLength()
                val total = when {
                    append && len >= 0 -> offset + len
                    append -> LoadLogic.rangeTotal(r.header("Content-Range"))
                    else -> len
                }
                totalBytes = total
                if (len > 0 && c.filesDir.usableSpace < len + SPACE_RESERVE) throw PlaylistError(PlaylistLogic.NO_SPACE)
                val cs = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                info.writeText(LoadLogic.PartInfo(key(u), r.header("ETag"), r.header("Last-Modified"), cs.name()).encode())
                phase = if (append) "Download wird fortgesetzt …" else "Playlist wird heruntergeladen …"
                FileOutputStream(part, append).use { fo ->
                    val out = BufferedOutputStream(fo, 1 shl 16)
                    val buf = ByteArray(1 shl 16)
                    val ins = body.byteStream()
                    var n = offset
                    var last = 0L
                    while (true) {
                        val k = ins.read(buf)
                        if (k < 0) break
                        out.write(buf, 0, k)
                        n += k
                        if (n - last >= 262_144) {
                            last = n; bytesRead = n
                            if (cancelled()) throw CancellationException("abgebrochen")
                        }
                    }
                    out.flush()
                    bytesRead = n
                }
                if (total > 0 && part.length() < total) throw IncompleteDownload()
                lastUnsized = total <= 0
            }
        } finally {
            call = null
        }
        if (part.length() == 0L) throw PlaylistError("Der Server hat keine Daten geliefert.")
        // Without a size the end of a cut-off download looks normal: check the end of the file
        val cut = lastUnsized && LoadLogic.tailLooksCut(tailOf(part))
        PlaylistDiag.log("download", "bytes=${part.length()} sized=${!lastUnsized} tailCut=$cut")
        // T-134: download time, so the load time can be split into download, check, parse and database (MB, no address)
        SpeedLog.since("S7", "list downloaded", td, ((part.length() - offset) / 1_000_000L).toInt(), "MB")
        if (cut) {
            part.delete(); info.delete()   // start from the beginning on the next attempt
            throw IncompleteDownload()
        }
        raw.delete()
        if (!part.renameTo(raw)) throw IOException("Datei konnte nicht umbenannt werden")
        return raw to charsetOf(LoadLogic.PartInfo.decode(runCatching { info.readText() }.getOrNull())?.charset)
    }

    /** The last bytes of a file as text (only the line structure matters, so the charset does not). */
    private fun tailOf(f: File, max: Int = 4096): String = RandomAccessFile(f, "r").use { r ->
        val n = minOf(r.length(), max.toLong()).toInt()
        val b = ByteArray(n)
        r.seek(r.length() - n)
        r.readFully(b)
        String(b, Charsets.ISO_8859_1)
    }

    /**
     * Xtream list from get.php without a known size: compare its categories with the provider's live categories.
     * true = most of them are missing (list cut off). If the provider does not answer, the list is accepted.
     */
    /** T-108 (F29): the one read of a downloaded list for both checks, kept for the same file (path, size, time). */
    private var scanned: Pair<String, LoadLogic.Scanned>? = null

    private fun scanOf(f: File, cs: Charset): LoadLogic.Scanned {
        val stamp = f.path + "|" + f.length() + "|" + f.lastModified()
        scanned?.let { if (it.first == stamp) return it.second }
        val t0 = SpeedLog.now()   // T-135: the scan is part of the gap between download and parse
        val prof = LoadProfile.start("category scan")
        val s = try {
            f.bufferedReader(cs).useLines { LoadLogic.scanGroups(it) { if (cancelled()) throw CancellationException("abgebrochen") } }
        } finally {
            prof?.finish(6)
        }
        SpeedLog.since("S7", "list categories scanned", t0, s.all.size, "categories")
        scanned = stamp to s
        return s
    }

    private fun missesCategories(acct: XtreamLogic.Acct, f: File, cs: Charset): Boolean {
        val api = runCatching { XtreamApi(client, UA).liveCategoryNames(acct) }.getOrNull().orEmpty()
        if (api.size < 5) return false
        phase = "Playlist wird geprüft …"
        val found = scanOf(f, cs).all
        val missing = LoadLogic.missingCategories(api, found)
        PlaylistDiag.log("categories", "provider=${api.size} inList=${found.size} cut=$missing")
        return missing
    }

    // ------------------------------------------------------------------ Reading

    /**
     * [db] (T-108f) = the load kept the playlist in the database mode: [ParsedPlaylist.items] holds only the in-memory window
     * ([CatalogModeLogic.Window]); [stamp] names the database written with it.
     */
    private class Built(
        val parsed: ParsedPlaylist, val hidden: Set<String>, val db: CatalogModeLogic.Window? = null, val stamp: Long = 0L,
        /** T-108 (F53): the window after a reload was read with a quarter of the budget ([topUpLater] reads the whole one). */
        val quarter: Boolean = false
    )

    /** T-108 (R4): the last parse attempt was in the database mode (an OutOfMemoryError there is not retried into the database). */
    @Volatile private var lastBuildDb = false

    /** T-108f: the database mode could not finish (writer stopped, storage): the load goes back to the old path. */
    private class DbFailed(why: String) : RuntimeException(why)

    /** T-108 (F10): the heap got tight while every language went into the database: the same load with the shown ones only. */
    private class AllLangsFull : RuntimeException("every language")

    /** Reads a file (downloaded or stored compressed) with progress; [teeTo] = store compressed at the same time. */
    private fun <T> readFile(src: File, gz: Boolean, cs: Charset, teeTo: File?, body: (Reader) -> T): T {
        totalBytes = src.length(); bytesRead = 0L; downloadDone = false
        val fin = CountingStream(FileInputStream(src)) { bytesRead = it }
        val ins: InputStream = if (gz) GZIPInputStream(BufferedInputStream(fin, 1 shl 16), 1 shl 16) else BufferedInputStream(fin, 1 shl 16)
        var reader: Reader = InputStreamReader(ins, if (gz) Charsets.UTF_8 else cs)
        var w: Writer? = null
        try {
            if (teeTo != null) {
                w = OutputStreamWriter(FastGzip(FileOutputStream(teeTo)), Charsets.UTF_8)
                reader = TeeReader(reader, w)
            }
            val r = body(reader)
            w?.close()
            w = null
            return r
        } catch (e: Throwable) {
            runCatching { w?.close() }
            teeTo?.delete()
            throw e
        } finally {
            runCatching { reader.close() }
        }
    }

    /**
     * Parses a list. If no language has been chosen yet (and not deliberately "all") and the list is large for this device,
     * it is first counted quickly and then asked ([ask]) – without a question (background) it is aborted.
     * If the user requests the language selection meanwhile, it asks again and parses again.
     */
    private suspend fun build(
        c: Context, url: String, src: File, gz: Boolean, cs: Charset, ask: Boolean, teeTo: File?, forceAsk: Boolean = false,
        db: Boolean = true, storedBytes: Map<String, Long>? = null
    ): Built {
        var force = forceAsk
        // T-108f: the database mode is allowed ([db] = false for further shown playlists and previews: old path only)
        var dbAllowed = db && CatalogSwitch.dbMode
        while (true) {
            try {
                return buildOnce(c, url, src, gz, cs, ask, teeTo, force, dbAllowed, storedBytes = storedBytes)
            } catch (e: AllLangsFull) {
                // F10: every language did not fit while parsing: the database keeps the shown languages (as before F10)
                Diag.note("Database mode: memory tight with every language, database written with the shown languages")
                return buildOnce(c, url, src, gz, cs, ask = false, teeTo = teeTo, forceAsk = false, dbAllowed = true, dbNow = true, allLangs = false)
            } catch (e: AskAgain) {
                if (!ask) throw PlaylistError(MSG_TOO_BIG)
                force = true
            } catch (e: DbFailed) {
                // T-108g (G2): any failure of the database mode: the same load again on the old path
                PlaylistDiag.log("database mode", "failed, old path")
                Diag.note("Database mode stopped (" + (e.message ?: "?") + "), old path")
                dbAllowed = false
            } catch (e: Throwable) {
                // T-108f (F3): the shown languages did not fit after all (chosen languages are not counted first): parse again
                // into the database instead of failing with "too big". R4: also after an OutOfMemoryError of a memory-mode parse.
                if (e !is ParseStop && !(e is OutOfMemoryError && !lastBuildDb)) throw e
                if (!dbAllowed || !CatalogSwitch.dbMode) throw e
                PlaylistDiag.log("database mode", "memory full while parsing, database mode")
                if (e is OutOfMemoryError) Diag.note("Database mode: memory ran out while reading into memory, read again into the database")
                try {
                    return try {
                        buildOnce(c, url, src, gz, cs, ask = false, teeTo = teeTo, forceAsk = false, dbAllowed = true, dbNow = true)
                    } catch (e3: AllLangsFull) {
                        Diag.note("Database mode: memory tight with every language, database written with the shown languages")
                        buildOnce(c, url, src, gz, cs, ask = false, teeTo = teeTo, forceAsk = false, dbAllowed = true, dbNow = true, allLangs = false)
                    }
                } catch (e2: DbFailed) {
                    Diag.note("Database mode stopped (" + (e2.message ?: "?") + "), old path")
                    throw e   // the old path's result: "too big"
                }
            }
        }
    }

    private suspend fun buildOnce(
        c: Context, url: String, src: File, gz: Boolean, cs: Charset, ask: Boolean, teeTo: File?, forceAsk: Boolean,
        dbAllowed: Boolean = false, dbNow: Boolean = false, allLangs: Boolean = true, storedBytes: Map<String, Long>? = null
    ): Built {
        // T-109c: a playlist that was just added asks which languages and categories to load, before anything is parsed
        if (ask && chooseFor == url) {
            chooseFor = null
            askContent(c, url, src, gz, cs)
        }
        // Hidden languages plus the content mode of this playlist (pseudo codes, never stored in the language filter)
        var hidden = PlaylistMode.withMode(c, url, LangFilter.hidden)
        val budget = budget()
        val wantAsk = ask && (forceAsk || askRequested)
        askRequested = false
        val unchosen = LangFilter.hidden.isEmpty() && !LangFilter.allChosen
        // T-108f (F1, F2): the database mode replaces the forced language question and the "too big" error
        // R5: a playlist that was in the database mode last time and whose shown languages still do not fit goes there at once
        // (before: a reload with chosen languages first read the whole list into memory, failed, and read it again)
        // F51: at a cold start (the database is built from the stored whole list) the sizes come from the stored list's header
        val knownBytes = if (primaryUrl == url) langBytes else storedBytes.orEmpty()
        val stillTooBig = CatalogModeLogic.stillTooBig(dbMarker(c, url), knownBytes, hidden, budget)
        var useDb = dbAllowed && (dbNow || CatalogSwitch.forced || stillTooBig)
        lastBuildDb = useDb
        // F49: a language question the user asked for is asked in the database mode too
        if (CatalogModeLogic.askFirst(useDb, wantAsk, unchosen)) {
            val size = if (gz) src.length() * 12 else src.length()
            if (CatalogModeLogic.skipCheck(wantAsk, dbAllowed, gz, size, budget)) {
                // T-134: clearly too big for memory: straight into the database mode, without the counting pass
                Diag.note("Database mode: list of ${size / 1_000_000} MB over ${budget / 1_000_000} MB budget, language count skipped")
                useDb = true
            } else if (wantAsk || size > budget) {
                phase = "Playlist wird geprüft …"
                val ts = SpeedLog.now()   // T-134
                val scan = readFile(src, gz, cs, null) { r -> M3uParser.scanStream(r, guard()) }
                SpeedLog.since("S7", "list checked (languages counted)", ts)
                val over = LoadLogic.estimate(scan.bytes, hidden) > budget
                if (!wantAsk && over && dbAllowed) {
                    useDb = true
                } else if (wantAsk || over) {
                    if (!ask) {
                        // #73 diagnostics: memory limit and language filter at the moment the list is refused (numbers only)
                        Diag.report("Memory budget ${budget / 1_000_000} MB, heap ${Runtime.getRuntime().maxMemory() / 1_000_000} MB, ${hidden.size} languages hidden")
                        throw PlaylistError(MSG_TOO_BIG)
                    }
                    val now = scan.counts.keys - hidden
                    val pre = if (LangFilter.hidden.isNotEmpty() && now.isNotEmpty()) now else LoadLogic.systemPreselect(scan.counts, systemLang())
                    val shown = askLanguages(scan.counts, scan.bytes, budget, pre) ?: throw PlaylistError(MSG_CANCEL)
                    LangFilter.set(c, scan.counts.keys - shown)
                    hidden = PlaylistMode.withMode(c, url, scan.counts.keys - shown)
                    loadStarted = System.currentTimeMillis()
                    // The chosen languages may still be too big: then the database mode instead of a failure (F1)
                    if (dbAllowed && LoadLogic.estimate(scan.bytes, hidden) > budget) useDb = true
                }
            }
        }
        lastBuildDb = useDb
        if (useDb) {
            // T-108f (F6): free storage for the database before anything is written; too little: the old path decides
            val raw = if (gz) src.length() * 12 else src.length()
            if (!CatalogModeLogic.enoughStorage(c.filesDir.usableSpace, raw)) {
                Diag.note("Database mode: not enough free storage (" + CatalogLogic.mb(c.filesDir.usableSpace) + " MB free, about " +
                    CatalogLogic.mb(CatalogModeLogic.neededBytes(raw)) + " MB needed)")
                if (CatalogSwitch.forced) throw DbFailed("storage") else throw PlaylistError(PlaylistLogic.NO_SPACE)
            }
        }
        phase = "Titel werden eingelesen …"
        // T-108b: the playlist database is written while parsing (test build; T-108f: every load in the database mode).
        // The writer must stay on this thread: no suspension point between the parse and finish().
        val cw = CatalogWriter.start(c, key(url), useDb)
        if (useDb && cw == null) throw DbFailed("writer")
        // T-108 (F10): the database mode writes every language (a language change is then a query, S8); the window keeps the shown ones
        val all = useDb && allLangs && CatalogSwitch.allLangs
        // T-108 (F25): a reload while a list is shown: that list stays in memory until the new one is ready, so the new window
        // gets only the budget left beside it, and the caches the app can rebuild are freed first
        val shownBytes = if (useDb) primaryItems.sumOf { CatalogModeLogic.bytesOf(it) } else 0L
        if (useDb && shownBytes > 0L) releaseCaches(c)
        // T-132 (option B): on a small heap the window leaves room for the TV guide
        val wb = CatalogModeLogic.windowBudget(budget, Runtime.getRuntime().maxMemory())
        val winBudget = CatalogModeLogic.refreshBudget(wb, shownBytes)
        // T-108 (F34): while a list is shown, the parse keeps no window (it only counts); the window is chosen from the finished
        // database afterwards, when the parser's memory is free again
        val deferWindow = useDb && primaryItems.isNotEmpty()
        // T-108 (F36): a reload of the shown database-mode playlist: memory keeps only its live channels and the user's titles
        // while reading (Movies and Series pages, categories and search read the database anyway); the full window comes
        // from the new database afterwards, or back from the stored list when the reload fails
        if (deferWindow && primaryUrl == url && dbKey != null) slimForReload(c, url)
        val window = if (useDb) CatalogModeLogic.Window(winBudget, userRefs(c), if (all) hidden else emptySet(), keep = !deferWindow) else null
        val both: (Item) -> Unit = { i -> cw?.sink?.invoke(i); window?.offer(i) }
        val sink: ((Item) -> Unit)? = if (cw == null) null else if (window == null) cw.sink else both
        // In the database mode the parse result keeps nothing; the window collects what stays in memory
        val keepNone: (Item) -> Boolean = { false }
        // T-108 (F26): forced collections of the database-mode guard, at most every 15 s
        val gate = heapGate(DB_GC_GAP_MS)
        // T-108 (F22): episodes go to a temporary file when the heap gets tight (database mode only)
        val spill = if (window == null) null else SpillCtl {
            try {
                EpisodeSpillDb.open(c, key(url))
            } catch (e: ParseStop) {
                throw e
            } catch (e: PlaylistError) {
                throw e   // F50: storage full
            } catch (e: Exception) {
                Diag.note("Database mode: episode storage not opened (" + e.javaClass.simpleName + ")")
                throw ParseStop("storage")
            }
        }
        val keep: ((Item) -> Boolean)? = if (window != null) keepNone else null
        val t0 = SpeedLog.now()
        val prof = LoadProfile.start("parse")   // T-135: test builds only
        val parsed = try {
            readFile(src, gz, cs, teeTo) { r ->
                M3uParser.parseStream(r, hidden, if (window != null) dbGuard(window, spill, gate, askable = ask) { releaseCaches(c) } else guard(), keep = keep, sink = sink, allLangs = all, spill = spill).also { ps ->
                    // #151: tells whether the provider's series names have a season marker at all
                    if (LangTagLogic.MERGE_SEASONS in hidden) Diag.note(SeasonMergeLogic.note(M3uParser.lastSeasonJoins))
                }
            }
        } catch (e: Throwable) {
            prof?.finish()
            cw?.abort()
            if (window != null && e is OutOfMemoryError) {
                // F23: database mode: the heap ran out between two checks; free what this load holds and report it
                val rt = Runtime.getRuntime()
                Diag.note("Database mode: out of memory while reading (heap ${(rt.totalMemory() - rt.freeMemory()) / 1_000_000} of ${rt.maxMemory() / 1_000_000} MB, ${window.kept} titles in memory)")
                if (all) throw AllLangsFull()
            }
            if (e is ParseStop && all) throw AllLangsFull()
            throw e
        }
        prof?.finish()
        if (spill != null && spill.flushes > 0) Diag.note("Database mode: ${spill.moved} episodes kept in storage while reading (${spill.flushes} times)")
        if (window != null) Diag.note("Database mode: ${gate.forced} forced memory collections while reading")
        // T-108b: download time not included; time spent writing the database is left out, so the line stays comparable
        SpeedLog.since("S7", "list read and parsed", t0 + (cw?.insertMs ?: 0L), window?.total?.sum() ?: parsed.items.size)
        if (cw != null) {
            val t1 = SpeedLog.now()
            val epg = epgFor(url, parsed.epgUrls)
            val dbProf = LoadProfile.start("database")   // T-135: test builds only
            val written = try { cw.finish(parsed, hidden, epg, all, LangVersions.pref()) } finally { dbProf?.finish(8) }
            if (written) {
                // F45: the new database replaced the previous one of a database-mode playlist: the stored window is shown with
                // it from now on (as the restore of F36 does in this session). Before, the marker was written only at the end of
                // the load, so a load that failed after this point (no window fitting, the category order, the system ending
                // the app) left the marker of the replaced database, and the next start rebuilt the database from the older
                // stored whole list (minutes) instead of showing the stored list. A playlist in the memory mode until now keeps
                // its marker (0): its stored whole list stays in the memory mode, as before.
                if (CatalogModeLogic.markEarly(window != null, dbMarker(c, url))) setDbMarker(c, url, cw.stamp)
                SpeedLog.since("S7", "database written", t1 - cw.insertMs, window?.total?.sum() ?: parsed.items.size)
                if (window == null) {
                    // T-108c: size, rows and read test in Diagnostics (background); T-108d: live channels compared with this list
                    val ref = CatalogProbe.LiveRef(parsed.items.filter { it.kind == Kind.LIVE }, epg, parsed.catchup)
                    Catalog.report(c, key(url), force = true, live = ref)
                } else Catalog.report(c, key(url), force = true)
            } else if (window != null) {
                // F50: the writer stopped for storage: the old path would end in "too big" for these lists
                if (cw.noSpace && !CatalogSwitch.forced) throw CatalogModeLogic.noSpace()
                throw DbFailed("database not written")
            }
        }
        if (window != null) {
            var defer: Catalog.WindowSet? = null
            var quarterUsed = false
            val kept = if (!deferWindow) window.items() else {
                // F34: the window from the database just written (same rules as the parse window); a list is still shown
                val t0 = SpeedLog.now()
                var quarter = false
                // F41: the shown list (its live channels and the user's titles, F36) gives its items to the new window where they
                // are equal, so the live channels are not held twice while the window is read
                val shownById = primaryItems.associateBy { it.id }
                fun readWindow(b: Long) = runCatching { Catalog.get(c, key(url))?.window(hidden, userRefs(c), b, shownById) }.getOrNull()
                // F38: memory too tight for the whole window: free the caches and the TV guide (read again once the list is
                // shown, F37), then the whole window again; only then a quarter of it (before: a quarter at once)
                val ws = readWindow(wb)
                    ?: run { releaseCaches(c); releaseGuide(); readWindow(wb) }
                    ?: run { quarter = true; readWindow(budget / 4) }
                    // the database is written but no window fits beside the shown list: keep the shown list (an update error,
                    // not the old path: reading the whole list into memory again could only fail)
                    ?: throw PlaylistError(MSG_TOO_BIG)
                Diag.note("Database mode: window of ${ws.items.size} titles read from the new database in ${SpeedLog.now() - t0} ms (a list was shown while reading" +
                    (if (quarter) ", memory tight: quarter budget" else "") + ")")
                quarterUsed = quarter
                defer = ws
                ws.items
            }
            // F37: a window read from the database reports its own size and dropped titles (the parse window kept none)
            val d = defer
            Diag.note(CatalogModeLogic.modeLine(window.total, kept.size, d?.dropped ?: window.dropped, d?.bytes ?: window.bytes, wb, CatalogSwitch.forced))
            val p = ParsedPlaylist(kept, parsed.epgUrls, parsed.counts, parsed.bytes, parsed.catchup, parsed.report)
            return Built(p, hidden, window, cw!!.stamp, quarter = d != null && quarterUsed)
        }
        return Built(parsed, hidden)
    }

    /**
     * T-108f (F4): ids of every title the user refers to (favorites, My list, history, resume points, imported lists). The
     * database mode keeps them in memory, so every row and lookup by id finds them as before.
     */
    private fun userRefs(c: Context): Set<String> = runCatching {
        val s = HashSet<String>()
        s.addAll(Library.favs.toList()); s.addAll(Library.watch.toList()); s.addAll(History.ids.toList())
        for (e in WatchStore.entries.toList()) s.add(e.itemId)
        s.addAll(ImportedLists.allIds(c))
        s as Set<String>
    }.getOrDefault(emptySet())

    /**
     * T-109c: one quick read of the downloaded list for its categories, then the question. The answer is stored per playlist
     * ([ContentChoiceStore]); the parse, the caches and the database leave those categories out ([CategoryCut]). A list with
     * fewer than two categories is not worth a question. Cancel ends the load like the language question does.
     */
    /**
     * T-109c: change the content choice of a playlist that is already loaded. The categories come from the stored whole list (no
     * download); the question starts with the current choice. A new answer is stored and the list is read again from the stored
     * list ([LangFilter.setAndApply]). Returns a message for the user when it cannot start, otherwise null.
     */
    suspend fun rechoose(c: Context, url: String): String? {
        val u = PlaylistLogic.normalizeUrl(url) ?: return "Bitte eine gültige Adresse eingeben (beginnt mit http:// oder https://)."
        if (loading || rechooseReading || rechooseAsk != null) return "Es läuft gerade ein Ladevorgang."
        val gz = gzFile(c, u)
        // T-109d: a list that holds only the chosen categories cannot show the others: they come from the provider again, and
        // a new choice downloads again
        val only = AppSettings.chooseOnlyDownload && ContentChoiceStore.onlyChosen(c, u)
        val acct = if (only) XtreamLogic.fromUrl(u) else null
        if (!only && (!gz.exists() || gz.length() == 0L)) return "Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu."
        rechooseReading = true
        val cats = try {
            withContext(Dispatchers.IO) {
                if (acct != null) XtreamApi(client, uaFor(c, u)).categoryChoices(acct)
                else readFile(gz, true, Charsets.UTF_8, null) { r -> M3uParser.scanCategories(r) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return PlaylistLogic.friendlyError(e)
        } finally {
            rechooseReading = false
        }
        if (acct != null && cats.isEmpty()) return "Der Anbieter hat seine Kategorien nicht geliefert."
        if (cats.size < 2) return "Diese Playlist hat nur eine Kategorie."
        val a = ContentAsk(cats, systemLang(), ContentChoiceStore.get(c, u) ?: emptySet(), ContentChoiceStore.seen(c, u))
        rechooseAsk = a
        val excluded = try { a.answer.await() } finally { rechooseAsk = null }
        if (excluded == null) return null
        if (excluded == (ContentChoiceStore.get(c, u) ?: emptySet<String>())) return null   // nothing changed
        ContentChoiceStore.set(c, u, excluded, cats.map { it.name }, onlyChosen = only)
        Diag.note("Content choice changed: ${excluded.size} of ${cats.size} categories left out")
        if (only) {
            // the stored list lacks what was left out: download again (the active list here, another one in the background)
            val i = lists.indexOfFirst { it.url == u }
            val app = c.applicationContext
            if (i == active) switchScope.launch { load(app, u, false, ask = false) } else if (i >= 0) reloadOtherAsync(app, i)
        } else LangFilter.setAndApply(c, LangFilter.hidden)   // read the stored list again with the new choice
        return null
    }

    private suspend fun askContent(c: Context, url: String, src: File, gz: Boolean, cs: Charset) {
        phase = "Kategorien werden gelesen …"
        val t0 = SpeedLog.now()
        val cats = readFile(src, gz, cs, null) { r -> M3uParser.scanCategories(r, guard()) }
        SpeedLog.since("S7", "categories read for the content choice", t0, cats.size, "categories")
        if (cats.size < 2) return
        askWith(c, url, cats, onlyChosen = false)
    }

    /** The question itself: shows it, waits for the answer, stores the choice. Cancel throws like the language question. */
    private suspend fun askWith(c: Context, url: String, cats: List<ContentChoiceLogic.Category>, onlyChosen: Boolean) {
        val a = ContentAsk(cats, systemLang())
        contentAsk = a
        phase = "Inhalte auswählen"
        val excluded = try { a.answer.await() } finally { contentAsk = null }
        if (excluded == null) throw PlaylistError(MSG_CANCEL)
        ContentChoiceStore.set(c, url, excluded, cats.map { it.name }, onlyChosen)
        val kept = ContentChoiceLogic.keptSummary(cats, excluded)
        Diag.note("Content choice: ${kept.first} of ${cats.size} categories kept, ${excluded.size} left out" + (if (onlyChosen && excluded.isNotEmpty()) ", only the chosen are downloaded" else ""))
        loadStarted = System.currentTimeMillis()   // the time spent answering is not load time
    }

    /**
     * T-109e / T-109d: Xtream login that was just added. The categories come from the provider's API (three small requests,
     * seconds), so the question can be shown before the list is there:
     * - "only chosen" on (T-109d): ask first, then [download] takes only the chosen categories through the API;
     * - off: the whole list (get.php) downloads while the question is open; the choice is applied when it is read.
     * If the provider does not give its categories, the old way follows: the question comes after the download.
     */
    private suspend fun downloadAsking(c: Context, u: String, acct: XtreamLogic.Acct): Pair<File, Charset> = coroutineScope {
        phase = "Kategorien werden gelesen …"
        val cats = runCatching { XtreamApi(client, uaFor(c, u)).categoryChoices(acct) }.getOrNull().orEmpty()
        if (cats.size < 2) return@coroutineScope downloadWithRetry(c, u)   // chooseFor stays: buildOnce asks after the download
        chooseFor = null
        if (AppSettings.chooseOnlyDownload) {
            askWith(c, u, cats, onlyChosen = true)
            downloadWithRetry(c, u)
        } else {
            val dl = async(Dispatchers.IO) { downloadWithRetry(c, u) }
            try {
                askWith(c, u, cats, onlyChosen = false)
            } catch (e: Throwable) {
                dlAbort = true   // the running download stops at its next check
                dl.cancel()
                throw e
            }
            dl.await()
        }
    }

    private suspend fun askLanguages(counts: Map<String, Int>, bytes: Map<String, Long>, budget: Long, preselect: Set<String>): Set<String>? {
        val a = LangAsk(counts, bytes, preselect, budget)
        langAsk = a
        phase = "Sprachen auswählen"
        try {
            return a.answer.await()
        } finally {
            langAsk = null
        }
    }

    private fun epgFor(u: String, fromList: List<String>): List<String> {
        val urls = ArrayList(fromList)
        XTREAM.find(u)?.let { urls.add("${it.groupValues[1]}/xmltv.php?username=${it.groupValues[2]}&password=${it.groupValues[3]}") }
        return urls.distinct()
    }

    /** The compressed copy is done: adopt it and delete the large raw file. */
    private fun commitGz(c: Context, u: String, gzTmp: File) {
        val gz = gzFile(c, u)
        if (gzTmp.exists() && gzTmp.length() > 0) { gz.delete(); gzTmp.renameTo(gz) }
        rawFile(c, u).delete(); infoFile(c, u).delete()
    }

    private fun show(
        c: Context, u: String, items: List<Item>, epg: List<String>, order: Map<String, Int>,
        counts: Map<String, Int>, bytes: Map<String, Long>, hidden: Set<String>
    ) {
        stash[u] = java.lang.ref.SoftReference(Snap(items, epg, order, counts, bytes, hidden, gens[u] ?: 0))
        if (slimmed == u) slimmed = null   // T-108 (F36): the new list is shown
        langCounts = counts
        langBytes = bytes
        shownHidden = hidden
        // Apply sublist filter before storing: only matching items enter primaryItems / rawChannels.
        val sub = sublistFilter   // read once (another thread can clear it between the check and the use)
        val filteredBySublist = if (sub != null && sub.enabled) {
            val f = sub
            sublistTotalCount = items.size
            val kept = items.filter { f.matches(it) }
            sublistMatchCount = kept.size
            kept
        } else {
            sublistTotalCount = items.size
            sublistMatchCount = items.size
            items
        }
        primaryItems = filteredBySublist; primaryUrl = u; primaryEpg = epg; primaryOrder = order
        resetIds()   // T-108 (F53): the id set of the previous list
        rebuild(c)
        SpeedLog.firstTitles(items.size)   // T-108b: S1 timing line, once per app start
        Catalog.report(c, key(u), force = false)   // T-108c: test build only, size and rows of the database once per app start
        CatCounts.prefetch(c)   // T-108 (E16): card counts of the categories page in the background (database mode only)
        syncRefs(c)   // T-108 (R3): references not in the stored window (adopted since it was written) back into memory
    }

    /** Set the active sublist for the playlist at [url] before it is loaded. [null] = full playlist. */
    fun setSublistForLoad(c: Context, url: String, filter: SublistFilter?, name: String?) {
        ensure(c)
        sublistFilter = filter
        sublistName = name
        val h = key(url)
        SublistStore.setActive(c, h, name)
    }

    /** Clear any pending sublist so the next load uses the full playlist. */
    fun clearSublistForLoad() {
        sublistFilter = null
        sublistName = null
    }

    /** Further shown playlists (without the active one), in list order. */
    fun extraUrls(c: Context): List<String> {
        ensure(c)
        return lists.filterIndexed { i, pl -> i != active && key(pl.url) in multi }.map { it.url }
    }

    /** Addresses of the shown sources in source order (0 = active, then the others in list order), as [sourceNames]. */
    fun shownUrls(c: Context): List<String> = listOfNotNull(shownUrl) + extraUrls(c)

    fun isShown(i: Int): Boolean = i == active || (i in lists.indices && key(lists[i].url) in multi)

    /** Position of playlist [i] among the shown sources (0 = active, then the others in list order), -1 = not shown. */
    fun shownIndex(i: Int): Int {
        if (i !in lists.indices) return -1
        if (i == active) return 0
        if (!isShown(i)) return -1
        return 1 + lists.indices.count { it != active && it < i && isShown(it) }
    }

    /**
     * Switch playlist (Live TV, header, settings): makes [i] the active playlist and shows the copy stored on the device;
     * the server is only asked when there is no stored copy yet. The old list is dropped first: keeping both lists in memory
     * at once ran weak devices (Fire TV Stick) out of memory.
     */
    /**
     * Switching back to a playlist shown before: its parsed list is still in memory, so it replaces the current one at once
     * (no empty screen, no loading overlay, no disk read). false = not possible, the normal switch runs.
     */
    private suspend fun switchFromMemory(c: Context, i: Int): Boolean {
        val u = PlaylistLogic.normalizeUrl(lists[i].url) ?: return false
        val snap = stash[u]?.get() ?: return false
        if (snap.gen != (gens[u] ?: 0)) return false
        if (snap.hidden != PlaylistMode.withMode(c, u, LangFilter.hidden)) return false
        if (SublistStore.active(c, key(u)) != null) return false   // a saved sublist filter is applied by the normal load
        if (!loadLock.tryLock()) return false
        try {
            clearSublistForLoad()
            activate(c, i)
            error = null; refreshError = null
            withContext(Dispatchers.IO) {
                show(c, u, snap.items, snap.epg, snap.order, snap.counts, snap.bytes, snap.hidden)
                runCatching { loadExtras(c, network = false) }.onFailure { if (it is CancellationException) throw it }
            }
            PlaylistDiag.log("switch", "from memory")
            return true
        } finally {
            loadLock.unlock()
        }
    }

    /**
     * T-068: switching to a playlist with a stored copy keeps the current list on screen while the copy is read, then
     * replaces it in one step. Before, the list was emptied first, so Live TV, Movies and Series turned into the loading
     * screen for the length of the read. Only when memory has room for both lists for a moment (weak Fire TV sticks ran
     * out of memory with both); the read stops when memory gets tight and the old switch (empty first) runs instead.
     * false = not possible here, the normal switch runs.
     */
    private suspend fun switchKeepingList(c: Context, i: Int): Boolean {
        if (rawChannels.isEmpty()) return false
        val u = PlaylistLogic.normalizeUrl(lists[i].url) ?: return false
        if (SublistStore.active(c, key(u)) != null) return false   // a saved sublist filter is applied by the normal load
        val hidden = PlaylistMode.withMode(c, u, LangFilter.hidden)
        val f = cacheFile(c, u)
        val r = Runtime.getRuntime()
        val free = r.maxMemory() - (r.totalMemory() - r.freeMemory())
        if (!SwitchLogic.roomForBoth(f.length(), free)) return false
        if (!loadLock.tryLock()) return false
        val before = active
        var shown = false
        try {
            val head = withContext(Dispatchers.IO) { readHeader(c, u) } ?: return false
            if (head.hidden != hidden || head.counts.isEmpty()) return false
            job = currentCoroutineContext()[Job]
            loading = true
            activate(c, i)   // the header and the playlist menu show the new choice at once
            val t0 = android.os.SystemClock.elapsedRealtime()
            val cached = withContext(Dispatchers.IO) { readCache(c, u, hidden) }
            if (cached == null || cached.counts.isEmpty()) return false
            clearSublistForLoad()
            error = null; refreshError = null
            withContext(Dispatchers.IO) {
                show(c, u, cached.items, cached.epg, cached.order, cached.counts, cached.bytes, hidden)
                runCatching { loadExtras(c, network = false) }.onFailure { if (it is CancellationException) throw it }
            }
            shown = true
            PlaylistDiag.log("switch", "kept the old list while reading the stored copy")
            Diag.note("Playlist switch: stored list ${cached.items.size} items read in ${android.os.SystemClock.elapsedRealtime() - t0} ms, the screen stayed")
            return true
        } finally {
            // Not switched (read failed, cancelled): the old list is still on screen, so its playlist stays the active one.
            // On a plain failure the normal switch runs next and activates the new one again.
            if (!shown && active != before) activate(c, before)
            job = null
            loading = false
            loadLock.unlock()
        }
    }

    suspend fun switchTo(c: Context, i: Int, fresh: Boolean = false) {
        ensure(c)
        if (i !in lists.indices) return
        if (loadLock.isLocked) return   // a load is already running: do not interfere
        if (!fresh && switchFromMemory(c, i)) return
        if (!fresh && switchKeepingList(c, i)) return
        activate(c, i)
        // Mark the load before the list is emptied: otherwise one frame shows "No channels yet" instead of the loading screen.
        // No suspension point between here and load(), so its lock is still free.
        loading = true
        primaryItems = emptyList(); primaryUrl = null
        merged = MultiLogic.Merged(emptyList(), emptySet(), emptyMap()); sourceNames = emptyList()
        setItems(emptyList())
        // Read the playlist stored on the device; download only when there is none yet (a switch back must not reload
        // the whole list from the server). Refreshing follows the refresh plan at app start or "Refresh" in the settings.
        load(c, lists[i].url, false, skipNetworkWhenCached = !fresh)
    }

    /**
     * Runs [switchTo] in a scope that outlives the screen that started it. The switch empties the list, the home screen then
     * replaces Live TV / the movie or series page by the loading screen, and a scope remembered there was cancelled with it:
     * the load stopped half way and "No channels yet" stayed until a restart (issues 1 and 16).
     */
    fun switchAsync(c: Context, i: Int) {
        val app = c.applicationContext
        switchScope.launch { switchTo(app, i) }
    }

    /**
     * "Reload" on a playlist of the list: makes it the main list and downloads it again from the provider
     * (the stored copy is not used). Same scope as [switchAsync], so leaving the screen does not stop it.
     */
    fun reloadAsync(c: Context, i: Int) {
        val app = c.applicationContext
        switchScope.launch { switchTo(app, i, fresh = true) }
    }

    /** Address of the playlist that [refreshOtherNow] is reloading right now (null = none). */
    var reloadingOther by mutableStateOf<String?>(null)
        private set

    /** "Reload" on a playlist that is not the main list (T-048): see [refreshOtherNow]. */
    fun reloadOtherAsync(c: Context, i: Int) {
        val app = c.applicationContext
        switchScope.launch { refreshOtherNow(app, i) }
    }

    /**
     * Downloads a playlist that is not the main list again into its stored copy, without making it the main list. If it is
     * shown next to the main list, that part is rebuilt from the new copy. A list with its own refresh plan notes the time.
     * false = nothing done (a load runs, wrong list) or the download failed.
     */
    suspend fun refreshOtherNow(c: Context, i: Int): Boolean {
        ensure(c)
        if (i !in lists.indices || i == active || reloadingOther != null || loadLock.isLocked) return false
        val u = lists[i].url
        reloadingOther = u
        try {
            val ok = refreshCacheOnly(c, u, db = false)   // T-108 (F48): not the active playlist
            if (ok) {
                if (PlaylistRefreshLogic.hasOwnPlan(PlaylistRefresh.get(c, u))) PlaylistRefresh.markFor(c, u)
                if (isShown(i)) { extras.remove(u); applyMulti(c) }
            }
            return ok
        } finally {
            reloadingOther = null
        }
    }

    /**
     * Refreshes the lists that are not the main list and whose own plan is due (T-048b); one after the other, not while
     * something is playing. Called by the background job and some seconds after the start.
     */
    suspend fun refreshOthersDue(c: Context) {
        ensure(c)
        // The main list may still be loading (it holds the load lock): wait for it, at most 3 minutes, instead of skipping this round
        var waited = 0
        while (loadLock.isLocked && waited < 36) { kotlinx.coroutines.delay(5_000); waited++ }
        val now = System.currentTimeMillis()
        val due = lists.indices.filter { i ->
            i != active && PlaylistRefreshLogic.otherDue(PlaylistRefresh.get(c, lists[i].url), PlaylistRefresh.lastFor(c, lists[i].url), now, General.zone())
        }
        for (i in due) {
            if (AppNav.playing) return
            refreshOtherNow(c, i)
        }
    }

    /** Addresses of all playlists (for the background job). */
    fun allUrls(c: Context): List<String> { ensure(c); return lists.map { it.url } }

    private val switchScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Add a playlist sent from the phone settings (issue 18): loaded and adopted like "Add playlist" on the TV. */
    /**
     * T-082: changes the address of list [i] (main server, Xtream login). The new address is checked first: its list is
     * downloaded and cached under the new address. Only then the settings of the old address move to it (content mode,
     * refresh plan, backup servers, "shown additionally", user-agent option, sublists) and the old files are removed.
     * Returns null on success, otherwise a message; on failure nothing is changed. Call from a background scope.
     */
    suspend fun replaceAddress(c: Context, i: Int, newUrl: String): String? {
        ensure(c)
        val u = PlaylistLogic.normalizeUrl(newUrl) ?: return "Bitte eine gültige Adresse eingeben (beginnt mit http:// oder https://)."
        if (i !in lists.indices) return "Diese Playlist gibt es nicht mehr."
        val old = lists[i].url
        if (PlaylistLogic.normalizeUrl(old) == u) return null
        if (lists.any { PlaylistLogic.normalizeUrl(it.url) == u }) return "Diese Adresse ist schon als Playlist gespeichert."
        if (loadLock.isLocked) return "Gerade wird eine Playlist geladen. Bitte gleich erneut versuchen."
        // T-170 (#227): the ids of movies and channels stay the same (favourites, history, resume): the alias is set before the new
        // list is parsed and taken back when the new address does not load
        if (IdAlias.isWaiting()) return "Gerade wird eine Playlist geladen. Bitte gleich erneut versuchen."   // aliases not readable yet: do not overwrite them
        val oldAcct = XtreamLogic.fromUrl(old)
        val newAcct = XtreamLogic.fromUrl(u)
        val aliasBefore = IdAlias.list()
        if (oldAcct != null && newAcct != null) IdAlias.setMemory(IdAliasLogic.extend(aliasBefore, oldAcct, newAcct))
        // Check the new address: downloads and caches its list (nothing else changes if this fails)
        if (!refreshCacheOnly(c, u, db = i == active)) {
            IdAlias.setMemory(aliasBefore)
            return "Die neue Adresse konnte nicht geladen werden. Die Playlist bleibt unverändert."
        }
        if (oldAcct != null && newAcct != null) IdAlias.save(c)
        // Settings of the old address, read before anything is removed
        val mode = PlaylistMode.get(c, old)
        val refresh = PlaylistRefresh.get(c, old)
        val backups = backups(c, old)
        val ua = nativeUa(c, old)
        val shown = key(old) in multi
        val subs = SublistStore.allFor(c, key(old))
        val subActive = SublistStore.active(c, key(old))
        // The same settings under the new address
        PlaylistMode.set(c, u, mode)
        PlaylistRefresh.set(c, u, refresh)
        PlaylistRefresh.markFor(c, u)   // just downloaded
        setNativeUa(c, u, ua)
        if (backups.isNotEmpty()) setBackups(c, u, backups)
        SublistStore.saveFor(c, key(u), subs)
        SublistStore.setActive(c, key(u), subActive)
        RemoteConfig.move(c, old, u)   // T-169 (#226): the login file setting moves with the playlist
        PlaylistExpiry.move(c, old, u)   // T-210: the end date moves with the playlist
        // List entry, then the files and remembered entries of the old address
        lists[i] = PL(lists[i].name, u)
        multi = (multi - key(old)) + (if (shown) setOf(key(u)) else emptySet())
        extras.remove(old)
        deleteFiles(c, old)
        PlaylistRefresh.clear(c, old)
        prefs(c).edit().remove(backupKey(old)).apply()
        persist(c)
        if (i == active) switchTo(c, i)
        return null
    }

    /** T-082: runs [replaceAddress] in the background. A message is shown in the playlist settings (extraError). */
    fun replaceAddressAsync(c: Context, i: Int, newUrl: String) {
        val app = c.applicationContext
        switchScope.launch { extraError = replaceAddress(app, i, newUrl) }
    }

    fun addAsync(c: Context, url: String) {
        val app = c.applicationContext
        switchScope.launch { if (!loadLock.isLocked) load(app, url, true) }
    }

    /** Delete a playlist from the phone settings, like "Delete" in Settings > Playlists: the next one is loaded if it was the main list. */
    fun removeAsync(c: Context, i: Int) {
        val app = c.applicationContext
        switchScope.launch {
            if (i !in lists.indices || loadLock.isLocked) return@launch
            val wasActive = i == active
            remove(app, i)
            if (wasActive && lists.isNotEmpty()) switchTo(app, active)
        }
    }

    /** Show a playlist additionally (or no longer). Call [applyMulti] afterwards. */
    fun setShown(c: Context, i: Int, on: Boolean) {
        ensure(c)
        if (i !in lists.indices || i == active) return
        val k = key(lists[i].url)
        multi = if (on) multi + k else multi - k
        persist(c)
    }

    /**
     * T-051: show the playlists [indices] in addition to the main list and load them (stored copy first, otherwise the
     * server). Runs in [switchScope], so closing the menu does not stop it. A load that is running blocks [applyMulti]:
     * then it is tried again for up to 30 s (a load that ends later picks up the new selection on the next start anyway).
     * Memory: [loadExtras] stops with a notice ([extraError]) before the device runs out of memory.
     */
    fun showAsync(c: Context, indices: Collection<Int>) {
        ensure(c)
        val add = indices.filter { it in lists.indices && it != active && !isShown(it) }
        if (add.isEmpty()) return
        for (i in add) setShown(c, i, true)
        val app = c.applicationContext
        switchScope.launch {
            repeat(30) {
                if (applyMulti(app)) return@launch
                delay(1000)
            }
        }
    }

    /**
     * Content mode of the main playlist was changed: parse the stored list again with the new mode (no download).
     * A running load (start-up or refresh) holds the load lock; then this waits and tries again for up to 30 s instead of
     * dropping the change, so "Movies & series" switched back on brings the titles back at once. Rebuilding alone
     * ([applyMode]) cannot bring back titles left out while parsing. Runs in [switchScope], so closing the edit window or
     * leaving the settings page does not stop it. (Taken from branch claude/epic-albattani-ses0se, 22 Nov 2026.)
     */
    fun modeChanged(c: Context) {
        val app = c.applicationContext
        switchScope.launch {
            repeat(60) {
                if (reapplyLanguages(app)) return@launch
                delay(500)
            }
        }
    }

    /** Content mode of a playlist was changed: rebuild the shown list (no new download). */
    suspend fun applyMode(c: Context) {
        // While a load runs, it rebuilds at its end anyway and then picks up the new mode
        if (!loadLock.tryLock()) return
        try { withContext(Dispatchers.Default) { rebuild(c) } } finally { loadLock.unlock() }
    }

    /**
     * Add titles of a category loaded on demand (Stalker portal, see [StalkerMore]) to the active playlist [u].
     * IDs already present and hidden languages are skipped. Return value: the titles that are really new.
     */
    @Volatile private var idsFor: List<Item>? = null
    private var ids = HashSet<String>()

    /**
     * T-108 (F53): forgets the id set of [appendItems] when the list is replaced. It held every id of the previous list (in the
     * database mode about 10 MB for 110,000 titles) while a reload read the new list and its window.
     */
    @Synchronized private fun resetIds() { idsFor = null; ids = HashSet() }

    @Synchronized
    fun appendItems(c: Context, u: String, add: List<Item>): List<Item> {
        if (add.isEmpty() || primaryUrl != u) return emptyList()
        val base = primaryItems
        if (idsFor !== base) { ids = HashSet<String>(base.size * 2).also { s -> base.forEach { s.add(it.id) } } }
        val fresh = add.filter { it.lang !in shownHidden && ids.add(it.id) }
        // Titles loaded on demand are older than the loaded ones: insert in front (the app reads "new" from the end of the list)
        val next = if (fresh.isEmpty()) base else fresh + base
        primaryItems = next; idsFor = next
        if (fresh.isEmpty()) return fresh
        if (extras.isEmpty()) {
            merged = MultiLogic.Merged(next, emptySet(), emptyMap())
            // Extend the shown list by the new titles only instead of running all filters over the whole list
            val raw = rawChannels
            val shown = if (filteredFor === raw && filteredVer == filterVer()) filtered else shownOf(raw)
            val all = fresh + raw
            setItems(all, shownOf(fresh) + shown)
        } else rebuild(c)
        return fresh
    }

    /** Build and show the list from the active and the loaded further playlists (background thread). */
    private fun rebuild(c: Context) {
        val u = primaryUrl ?: return
        IgnoredGroups.init(c)
        val urls = extraUrls(c)
        extras.keys.retainAll(urls.toSet())
        val ex = urls.mapNotNull { url -> extras[url]?.let { url to it } }
        val names = listOf(nameOf(u)) + ex.map { nameOf(it.first) }
        // Content mode per playlist (Live only / VOD only) is applied here, before merging
        val m = MultiLogic.merge(listOf(PlaylistMode.filter(c, u, primaryItems)) + ex.map { PlaylistMode.filter(c, it.first, it.second.items) }, names)
        val vis = m.visible()
        val epg = (primaryEpg + ex.flatMap { it.second.epg }).distinct()
        twins = if (m.shadow.isEmpty()) emptyMap() else HashMap<String, Item>().also { t -> for (it in m.items) if (it.id in m.shadow) t.putIfAbsent("${it.src}|" + it.mk, it) }
        merged = m
        sourceNames = names
        epgUrls = epg
        catOrder = MultiLogic.mergeOrder(listOf(primaryOrder) + ex.map { it.second.order })
        // T-108f: the database serves the screens only for one playlist shown on its own without a sublist (F7)
        dbKey = if (ex.isEmpty() && sublistFilter?.enabled != true && dbMarker(c, u) != 0L) key(u) else null
        dbVodTotal = if (dbKey == null) null else typeCounts(c, u)?.let { it.movies + it.series }
        setItems(vis, shownOf(vis))
        Catchup.startAll(c, listOf(u to primaryItems) + ex.map { it.first to it.second.items })
        // Only refetch the TV guide if addresses or channels have changed
        val es = epg.hashCode().toLong() * 31 + sig(vis.filter { it.kind == Kind.LIVE })
        if (es != epgSig) { val first = epgSig == 0L; epgSig = es; guideFreed = false; Xmltv.start(c, epg, vis, if (first) 6_000L else 0L) }
    }

    private fun restartCatchup(c: Context) {
        val u = primaryUrl ?: return
        Catchup.startAll(c, listOf(u to primaryItems) + extraUrls(c).mapNotNull { url -> extras[url]?.let { url to it.items } })
    }

    private fun nameOf(u: String): String = lists.firstOrNull { it.url == u }?.name ?: hostOf(u)

    @Volatile private var twins: Map<String, Item> = emptyMap()

    /** Same movie from source [k] that is hidden in "All" (for the source filter), otherwise null. */
    fun twin(i: Item, k: Int): Item? = if (i.kind == Kind.MOVIE) twins["$k|" + i.mk] else null

    /** Does the title belong to source [k]? */
    fun inSource(i: Item, k: Int): Boolean = merged.inSource(i, k)

    /** Titles of one source (0 = active playlist), with parental-control filter. */
    fun bySource(k: Int): List<Item> {
        val m = merged
        return shownOf(m.items.filter { m.inSource(it, k) })
    }

    /** Load further playlists: [network] = from the server (otherwise from the cache, only missing ones from the server). */
    private suspend fun loadExtras(c: Context, network: Boolean) {
        val urls = extraUrls(c)
        extraError = null
        if (urls.isEmpty()) { if (extras.isNotEmpty()) { extras.clear(); rebuild(c) }; return }
        heavy = false
        var changed = false
        for (url in urls) {
            if (!network && extras.containsKey(url)) continue
            if (cancelled()) throw CancellationException("abgebrochen")
            if (Mem.heapTight(0.6)) { extraError = "Zu wenig Speicher für eine weitere Playlist auf diesem Gerät."; break }
            phase = "Weitere Playlist wird geladen: " + nameOf(url)
            val r = try {
                loadExtra(c, url, network)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Server unreachable: take the old state if there is one
                val old = if (network) runCatching { loadExtra(c, url, false) }.getOrNull() else null
                if (old == null) extraError = nameOf(url) + ": " + (if (e is ParseStop) MSG_TOO_BIG else PlaylistLogic.friendlyError(e))
                old
            } catch (e: OutOfMemoryError) {
                extraError = nameOf(url) + ": " + MSG_TOO_BIG
                null
            }
            if (r != null) { extras[url] = r; changed = true }
        }
        if (changed || extras.keys.any { it !in urls }) rebuild(c)
    }

    private suspend fun loadExtra(c: Context, u: String, network: Boolean): Extra? {
        val hidden = PlaylistMode.withMode(c, u, LangFilter.hidden)
        if (!network) {
            val head = readHeader(c, u)
            if (head != null && (head.hidden == null || head.hidden == hidden)) {
                readCache(c, u, hidden)?.let { if (it.items.isNotEmpty()) return Extra(it.items, it.epg, it.order) }
            }
            val gz = gzFile(c, u)
            if (gz.exists()) {
                val b = build(c, u, gz, true, Charsets.UTF_8, false, null, db = false)
                val p = b.parsed
                if (p.items.isNotEmpty()) {
                    val epg = head?.epg?.takeIf { it.isNotEmpty() } ?: epgFor(u, p.epgUrls)
                    val order = head?.order ?: emptyMap()
                    writeCache(c, u, p.items, epg, order, p.counts, p.bytes, b.hidden)
                    Catchup.saveParsed(c, u, p.catchup)
                    return Extra(p.items, epg, order)
                }
            }
        }
        val (src, cs) = downloadWithRetry(c, u)
        val gzTmp = tmp(gzFile(c, u))
        val b = build(c, u, src, false, cs, false, gzTmp, db = false)
        val p = b.parsed
        if (p.counts.isEmpty()) throw PlaylistError("Keine Sender in der Playlist gefunden.")
        val urls = epgFor(u, p.epgUrls)
        val order = fetchOrder(u)
        writeCache(c, u, p.items, urls, order, p.counts, p.bytes, b.hidden)
        Catchup.saveParsed(c, u, p.catchup)
        commitGz(c, u, gzTmp)
        return Extra(p.items, urls, order)
    }

    /**
     * Selection "show at the same time" changed: load missing playlists (cache, otherwise server) and merge again.
     * false = currently busy.
     */
    suspend fun applyMulti(c: Context): Boolean {
        ensure(c)
        if (primaryUrl == null) return true
        if (!loadLock.tryLock()) return false
        try {
            job = currentCoroutineContext()[Job]
            loading = true; error = null
            withContext(Dispatchers.IO) { loadExtras(c, network = false) }
            return true
        } finally {
            loading = false; heavy = false; job = null
            loadLock.unlock()
        }
    }

    private enum class Local { OK, NONE, FAILED }

    /**
     * Load without network: from the cache if it matches the current language selection, otherwise from the compressed
     * stored whole list, read in again ([allowGz]).
     */
    private suspend fun fromLocal(c: Context, u: String, allowGz: Boolean, ask: Boolean, noDbStart: Boolean = false): Local {
        val hidden = PlaylistMode.withMode(c, u, LangFilter.hidden)
        val head = readHeader(c, u)
        var useGz = allowGz
        var skipStored = false
        // T-108g (G1): a database-mode window needs its database; the test build builds one for every stored playlist.
        // Missing or not valid: build it from the stored whole list without a download; nothing stored: download.
        val marker = dbMarker(c, u)
        if (!noDbStart && CatalogSwitch.dbMode && (marker != 0L || CatalogSwitch.forced)) {
            val gzOk = gzFile(c, u).exists()
            when (CatalogModeLogic.start(head != null, marker != 0L, dbValid(c, u, marker), gzOk, CatalogSwitch.forced)) {
                CatalogModeLogic.Start.STORED -> {}
                CatalogModeLogic.Start.BUILD_FROM_STORED -> {
                    Diag.note("Database mode: database built from the stored list (no download)")
                    skipStored = true; useGz = true
                }
                CatalogModeLogic.Start.DOWNLOAD -> { setDbMarker(c, u, 0L); return Local.NONE }
            }
        }
        // T-108 (F10, S8): a database-mode window and a new language choice: the window for it comes from the database (no parse)
        if (!skipStored && marker != 0L && head != null && head.hidden != null && head.hidden != hidden && CatalogSwitch.dbMode) {
            if (windowFromDb(c, u, head, hidden, marker)) return Local.OK
        }
        if (head != null && !skipStored) {
            // Old version (whole list without language counts) with a very large file and no language selection: do not load everything into memory
            val legacyTooBig = head.hidden == null && hidden.none { !LangTagLogic.isPseudo(it) } && cacheFile(c, u).length() > budget()
            if (!legacyTooBig && (head.hidden == null || head.hidden == hidden)) {
                val t0 = android.os.SystemClock.elapsedRealtime()
                val cached = takePreread(c, u, hidden) ?: readCache(c, u, hidden)
                val t1 = android.os.SystemClock.elapsedRealtime()
                if (cached != null && cached.counts.isNotEmpty()) {
                    PlaylistDiag.log("cache", PlaylistDiag.summary(cached.items) + " hidden=${hidden.sorted()}")
                    show(c, u, cached.items, cached.epg, cached.order, cached.counts, cached.bytes, hidden)
                    // Start-up timing for Settings > Diagnostics: reading the stored list, then building it for the screens
                    Diag.note("Start: stored list ${cached.items.size} items read in ${t1 - t0} ms, shown in ${android.os.SystemClock.elapsedRealtime() - t1} ms, translations ${Lang.loadMs} ms registered, ${Lang.prewarmMs} ms parsed in the background")
                    return Local.OK
                }
            }
        }
        val gz = gzFile(c, u)
        if (!useGz || !gz.exists()) return Local.NONE
        heavy = true
        if (loadStarted == 0L) loadStarted = System.currentTimeMillis()
        val r = fromGz(c, u, gz, head, ask)
        // T-108g (G2): the database could not be built from the stored whole list: today's stored list as before
        if (r == Local.FAILED && skipStored && marker == 0L && head != null) {
            Diag.note("Database mode: not built from the stored list, stored list used")
            error = null
            return fromLocal(c, u, allowGz, ask, noDbStart = true)
        }
        return r
    }

    /**
     * T-108 (F10, S8): the language choice changed while the playlist is in the database mode and its database holds every
     * language: the window for the new choice is chosen from the database ([Catalog.window]) and stored, instead of parsing
     * the stored whole list again. false (the caller parses as before) when the database cannot serve the choice exactly
     * ([Catalog.serves]: series names in several languages), is not valid, or the heap is tight.
     */
    private fun windowFromDb(c: Context, u: String, head: PlaylistCacheIO.Cached, hidden: Set<String>, marker: Long): Boolean {
        return try {
            if (!dbValid(c, u, marker)) return false
            val cat = Catalog.get(c, key(u)) ?: return false
            if (!cat.serves(hidden)) { Diag.note("Database mode: this language choice needs a new parse (series in several languages)"); return false }
            val counts = cat.counts.langCounts
            if (counts.isEmpty()) return false
            val t0 = SpeedLog.now()
            val w = cat.window(hidden, userRefs(c), windowBudget()) ?: return false
            writeCache(c, u, w.items, head.epg, head.order, counts, cat.counts.langBytes, hidden)
            prefs(c).edit().putString("cnt_" + key(u), PlaylistCountLogic.encode(PlaylistCountLogic.TypeCounts(w.total[0], w.total[1], w.total[2]))).apply()
            show(c, u, w.items, head.epg, head.order, counts, cat.counts.langBytes, hidden)
            Diag.note(CatalogModeLogic.langLine(w.items.size, w.read, SpeedLog.now() - t0))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diag.note("Database mode: language choice not read from the database (" + e.javaClass.simpleName + "), parsed again")
            false
        }
    }

    /** The stored whole list read in again ([fromLocal]); [head] = header of the stored list (EPG addresses, category order). */
    private suspend fun fromGz(c: Context, u: String, gz: File, head: PlaylistCacheIO.Cached?, ask: Boolean): Local {
        return try {
            // F51: the stored list's language sizes, so a playlist that stays in the database mode is not read into memory first
            val b = build(c, u, gz, true, Charsets.UTF_8, ask, null, storedBytes = head?.bytes?.takeIf { dbMarker(c, u) != 0L })
            val p = b.parsed
            if (p.counts.isEmpty()) return Local.NONE
            PlaylistDiag.log("stored list", PlaylistDiag.summary(p.items) + " hidden=${b.hidden.sorted()}")
            val epg = head?.epg?.takeIf { it.isNotEmpty() } ?: epgFor(u, p.epgUrls)
            val order = head?.order ?: emptyMap()
            phase = "Playlist wird gespeichert …"; downloadDone = true
            writeCache(c, u, p.items, epg, order, p.counts, p.bytes, b.hidden)
            afterStore(c, u, b)   // T-108f
            Catchup.saveParsed(c, u, p.catchup)
            show(c, u, p.items, epg, order, p.counts, p.bytes, b.hidden)
            Local.OK
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cancelled()) throw CancellationException("abgebrochen")
            error = if (e is ParseStop) MSG_TOO_BIG else PlaylistLogic.friendlyError(e)
            Local.FAILED
        } catch (e: OutOfMemoryError) {
            error = MSG_TOO_BIG
            Local.FAILED
        }
    }

    /**
     * Loads a playlist. [save] = newly added (only adopted into the list on success, but remembered beforehand),
     * [ask] = may ask for languages on very large lists (not in the background), [resumed] = continued automatically.
     */
    suspend fun load(
        c: Context, url: String, save: Boolean, skipNetworkWhenCached: Boolean = false,
        ask: Boolean = true, resumed: Boolean = false, startup: Boolean = false
    ): Boolean {
        // T-169 (#226): a login file set for this playlist is read first; a changed login is applied (and loaded) by the address change
        if (!save && !skipNetworkWhenCached && !loadLock.isLocked && RemoteConfig.sync(c, url)) return rawChannels.isNotEmpty()
        if (!loadLock.tryLock()) return rawChannels.isNotEmpty()
        try {
            return loadInner(c, url, save, skipNetworkWhenCached, ask, resumed, startup)
        } finally {
            pre = null   // T-047: an unused read-ahead must not keep the list in memory
            loading = false   // also on cancel: otherwise the loading state (and the screen keep-awake) would stay stuck
            heavy = false
            langAsk = null
            contentAsk = null
            chooseFor = null
            dlAbort = false
            loadStarted = 0L
            askRequested = false
            job = null
            loadLock.unlock()
        }
    }

    private suspend fun loadInner(c: Context, url: String, save: Boolean, skipNetworkWhenCached: Boolean, ask: Boolean, resumed: Boolean, startup: Boolean = false): Boolean {
        ensure(c)
        val u = PlaylistLogic.normalizeUrl(url) ?: run { error = "Bitte eine gültige Adresse eingeben (beginnt mit http:// oder https://)."; return false }
        // Restore the saved sublist for this playlist so the filter is applied while loading.
        val h = key(u)
        val savedName = SublistStore.active(c, h)
        val savedFilter = savedName?.let { SublistStore.allFor(c, h).firstOrNull { it.name == savedName }?.filter }
        if (savedFilter != null) setSublistForLoad(c, u, savedFilter, savedName)
        job = currentCoroutineContext()[Job]
        dlAbort = false
        loading = true; error = null; heavy = false
        phase = "Gespeicherte Playlist wird gelesen …"; bytesRead = 0L; totalBytes = -1L; downloadDone = false
        var forceAsk = false
        if (save) {
            val prev = pending(c)
            // Last attempt crashed or was too big, now restarted by hand: show the languages again for a large list
            forceAsk = !resumed && prev != null && prev.url == u && (prev.interrupted || prev.msg == MSG_TOO_BIG)
            writePending(c, LoadLogic.started(prev, u, resumed))
        }
        if (askNext && ask) forceAsk = true
        // T-109c: a playlist that is added now (not resumed, no choice yet) asks for its content, when the switch is on
        chooseFor = if (save && !resumed && ask && AppSettings.chooseContent && ContentChoiceStore.get(c, u) == null) u else null
        var usedCache = false
        if (rawChannels.isEmpty()) {
            val r = withContext(Dispatchers.IO) { fromLocal(c, u, allowGz = skipNetworkWhenCached, ask = ask) }
            usedCache = r == Local.OK
        }
        // Take further simultaneously shown playlists straight from the cache (fast start)
        if (usedCache) withContext(Dispatchers.IO) { runCatching { loadExtras(c, network = false) }.onFailure { if (it is CancellationException) throw it } }
        if (usedCache && skipNetworkWhenCached) {
            if (save) finishSave(c, u)
            return true
        }
        // T-047: the stored list is on screen: start the silent refresh a few seconds later, so the first screens are not slowed down
        val wait = StartupLogic.refreshDelayMs(usedCache, userStarted = !startup)
        if (wait > 0) kotlinx.coroutines.delay(wait)
        error = null
        val before = sig(primaryItems)
        heavy = true
        if (loadStarted == 0L) loadStarted = System.currentTimeMillis()
        // T-093: the silent refresh at the start (stored list already on screen) runs at background priority, so the
        // screens stay smooth while the new list is downloaded and parsed. A load the user started keeps full speed.
        val ok = withContext(if (usedCache && startup) BgWork.io else Dispatchers.IO) {
            try {
                // T-109e: an Xtream login that was just added asks at once (categories from the API), while the list downloads
                val xt = if (chooseFor == u && StalkerLogic.parse(u) == null && !u.startsWith("file://")) XtreamLogic.fromUrl(u) else null
                val (src, cs) = if (xt != null) downloadAsking(c, u, xt) else downloadWithRetry(c, u)
                val gzTmp = tmp(gzFile(c, u))
                val b = build(c, u, src, false, cs, ask, gzTmp, forceAsk)
                val parsed = b.parsed
                PlaylistDiag.log("parsed", PlaylistDiag.summary(parsed.items) + " languages=${parsed.counts.size} hidden=${b.hidden.sorted()}")
                if (parsed.counts.isEmpty()) throw PlaylistError("Keine Sender in der Playlist gefunden.")
                downloadDone = true
                val urls = epgFor(u, parsed.epgUrls)
                phase = "Kategorien werden sortiert …"
                val order = fetchOrder(u)
                phase = "Playlist wird gespeichert …"
                writeCache(c, u, parsed.items, urls, order, parsed.counts, parsed.bytes, b.hidden)
                saveTypeCounts(c, u, parsed.items)
                Catchup.saveParsed(c, u, parsed.catchup)
                commitGz(c, u, gzTmp)
                afterStore(c, u, b)   // T-108f: mode marker, real type counts, clean-up (after the whole list is in place)
                val list = parsed.items
                // F44: a list reduced for the reload (F36) is always replaced, even when the new list has the same ids as before
                if (CatalogModeLogic.showAfterLoad(sig(list) == before, usedCache, b.hidden == shownHidden, (b.db != null) == (dbKey != null), slimmed == u)) show(c, u, list, urls, order, parsed.counts, parsed.bytes, b.hidden)
                else { primaryEpg = urls; primaryOrder = order; langCounts = parsed.counts; langBytes = parsed.bytes; restartCatchup(c) }
                reportLoad(u, parsed, b.hidden, b.db?.total)
                if (b.quarter) topUpLater(c, u)   // T-108 (F53)
                StalkerApi.probeEpg(u)   // T-083: diagnostics only (no-op for other playlists)
                // Renew further shown playlists from the server as well
                loadExtras(c, network = true)
                if (save) finishSave(c, u)
                // T-108 (E32): every successful download counts as the playlist's refresh (adding, reloading by hand, the start).
                // Before, only the start and the background job remembered it, so the first start after adding a playlist
                // downloaded and read the whole list again.
                runCatching { PlaylistRefresh.markFor(c, u) }
                askNext = false
                refreshError = null
                true
            } catch (e: CancellationException) {
                if (save) failPending(c, MSG_CANCEL)
                withContext(kotlinx.coroutines.NonCancellable) { restoreAfterSlim(c, u) }   // T-108 (F36)
                throw e
            } catch (e: Exception) {
                if (cancelled()) {
                    if (save) failPending(c, MSG_CANCEL)
                    withContext(kotlinx.coroutines.NonCancellable) { restoreAfterSlim(c, u) }   // T-108 (F36)
                    throw CancellationException("abgebrochen")
                }
                val msg = if (e is ParseStop) MSG_TOO_BIG else PlaylistLogic.friendlyError(e)
                if (e is ParseStop) askNext = true
                PlaylistDiag.log("load failed", e.javaClass.simpleName)
                // T-108 (F35): an update that ran out of memory while a list is shown is tried again at the next planned time,
                // not at every start or hour (each try reads the whole list: minutes of work on a weak device)
                if ((e is ParseStop || (e is PlaylistError && e.message == MSG_TOO_BIG)) && usedCache) { runCatching { PlaylistRefresh.markFor(c, u) }; Diag.note("Update stopped for memory; next try at the next planned update") }
                if (LoadLogic.keepAfterFailedAdd(save, usedCache, rawChannels.isNotEmpty())) {
                    // T-108: an added playlist whose stored list is already shown stays added; only the update failed
                    finishSave(c, u); refreshError = msg
                } else {
                    if (rawChannels.isEmpty() || save) error = msg else refreshError = msg
                    if (save) failPending(c, msg)
                }
                restoreAfterSlim(c, u)   // T-108 (F36)
                usedCache
            } catch (e: OutOfMemoryError) {
                askNext = true
                PlaylistDiag.log("load failed", "OutOfMemoryError")
                if (LoadLogic.keepAfterFailedAdd(save, usedCache, rawChannels.isNotEmpty())) {
                    finishSave(c, u); refreshError = MSG_TOO_BIG
                } else {
                    if (save) failPending(c, MSG_TOO_BIG)
                    if (rawChannels.isEmpty() || save) error = MSG_TOO_BIG else refreshError = MSG_TOO_BIG
                }
                restoreAfterSlim(c, u)   // T-108 (F36)
                usedCache
            }
        }
        loading = false
        return ok
    }

    /** T-067: load report for Settings > Diagnostics (where the provider's entries went). Never fails the load. */
    private fun reportLoad(u: String, p: ParsedPlaylist, hidden: Set<String>, real: IntArray? = null) {
        runCatching {
            var live = 0; var movies = 0; var series = 0
            for (i in p.items) when (i.kind) { Kind.LIVE -> live++; Kind.MOVIE -> movies++; Kind.SERIES -> series++ }
            val filters = Parental.hideAdult || DeadLinks.hide || !IgnoredGroups.isEmpty
            var shown = if (filters) shownOf(p.items).size else p.items.size
            var total = p.items.size
            // T-108: database mode: the playlist's real counts ([p] holds only the window); the filter count is not known there
            if (real != null) { live = real[0]; movies = real[1]; series = real[2]; total = real.sum(); shown = total }
            Diag.note(LoadReportLogic.line(hostOf(u), p.report, live, movies, series, shown, total, hidden.filterTo(HashSet()) { !LangTagLogic.isPseudo(it) }))
            // #73: memory side of the size check (numbers only), so a "too large" report can be read from the log
            Diag.note(LoadReportLogic.memoryLine(Runtime.getRuntime().maxMemory(), budget(), langBytes, hidden))
        }
    }

    /** Newly added playlist loaded successfully: adopt it into the list and delete the remembered job. */
    private fun finishSave(c: Context, u: String) {
        val idx = lists.indexOfFirst { it.url == u }
        if (idx >= 0) active = idx else { lists.add(PL(hostOf(u), u)); active = lists.size - 1 }
        persist(c)
        syncFailover(c)
        clearPending(c)
    }

    /**
     * Language filter changed: re-parse without network (from the stored whole list, otherwise from an old cache).
     * If neither exists, load normally. If the new selection does not fit in memory, the old one stays active.
     * Return value false = currently busy (try again later), otherwise true.
     */
    suspend fun reapplyLanguages(c: Context): Boolean {
        val u = savedUrl(c) ?: return true
        if (!loadLock.tryLock()) return false
        try {
            job = currentCoroutineContext()[Job]
            loading = true; error = null
            phase = "Sprachauswahl wird angewendet …"; bytesRead = 0L; totalBytes = -1L; downloadDone = false
            val prev = shownHidden
            val t0 = SpeedLog.now()   // T-108b: S8
            PlaylistDiag.log("languages", "hidden=${LangFilter.hidden.sorted()}")
            // Little memory free: release the old list first, otherwise old and new list would be in memory at once
            if (Mem.heapTight(0.45)) setItems(emptyList())
            val r = withContext(Dispatchers.IO) { fromLocal(c, u, allowGz = true, ask = false) }
            when (r) {
                // Re-parse further playlists with the new language selection
                Local.OK -> {
                    extras.clear(); withContext(Dispatchers.IO) { runCatching { loadExtras(c, network = false) }.onFailure { if (it is CancellationException) throw it } }
                    SpeedLog.since("S8", "language choice applied", t0, rawChannels.size)
                }
                Local.NONE -> return loadInner(c, u, false, false, false, false).let { true }
                Local.FAILED -> {
                    // New selection does not fit: restore the old selection (and, if already released, parse again)
                    val msg = error
                    LangFilter.set(c, prev.filterTo(HashSet()) { !LangTagLogic.isPseudo(it) })
                    if (rawChannels.isEmpty()) withContext(Dispatchers.IO) { fromLocal(c, u, allowGz = true, ask = false) }
                    error = msg
                }
            }
            return true
        } finally {
            loading = false
            heavy = false
            loadStarted = 0L
            askRequested = false
            job = null
            loadLock.unlock()
        }
    }

    /**
     * Background refresh while the app is closed: download, parse with the stored language selection and
     * write the cache. It does not ask; if the list is too big without a language selection, the old state stays.
     */
    /**
     * T-108 (F48): [db] = the database mode is allowed; only for the active playlist (F7). Further shown playlists and the
     * others are refreshed on the old path, as their loads are (before: a refresh in the background could store a playlist
     * shown next to the active one as a database-mode window, which then showed only part of its titles).
     */
    suspend fun refreshCacheOnly(c: Context, url: String, db: Boolean = true): Boolean {
        ensure(c)
        val u = PlaylistLogic.normalizeUrl(url) ?: return false
        if (!loadLock.tryLock()) return false
        try {
            job = currentCoroutineContext()[Job]
            return withContext(Dispatchers.IO) {
                try {
                    val (src, cs) = downloadWithRetry(c, u)
                    val gzTmp = tmp(gzFile(c, u))
                    val b = build(c, u, src, false, cs, false, gzTmp, db = db)
                    if (b.parsed.counts.isEmpty()) return@withContext false
                    writeCache(c, u, b.parsed.items, epgFor(u, b.parsed.epgUrls), fetchOrder(u), b.parsed.counts, b.parsed.bytes, b.hidden)
                    saveTypeCounts(c, u, b.parsed.items)
                    Catchup.saveParsed(c, u, b.parsed.catchup)
                    commitGz(c, u, gzTmp)
                    afterStore(c, u, b)   // T-108f
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    dropRaw(c, u)
                    false
                } catch (e: OutOfMemoryError) {
                    dropRaw(c, u)
                    false
                }
            }
        } finally {
            job = null
            loadLock.unlock()
        }
    }

    /**
     * "Reload playlist from scratch" (playlist settings): forgets everything stored for the active playlist – cache,
     * stored whole list, downloaded and partial files, and the remembered "load via API" – and downloads it again.
     * The old list is released first, so old and new list are never in memory at once.
     * Kept: the playlist itself, its name, backup servers, content mode and language selection. false = a load is running.
     */
    suspend fun reloadFromScratch(c: Context): Boolean {
        ensure(c)
        val u = savedUrl(c) ?: return false
        if (loading || loadLock.isLocked) return false
        val files = listOf(cacheFile(c, u), gzFile(c, u), rawFile(c, u), partFile(c, u), infoFile(c, u))
        bumpGen(u)
        withContext(Dispatchers.IO) { (files + files.map { tmp(it) }).forEach { runCatching { it.delete() } } }
        prefs(c).edit().remove(apiKey(u)).apply()
        PlaylistDiag.log("reload from scratch", "stored files deleted")
        refreshError = null
        primaryItems = emptyList()
        setItems(emptyList())
        return load(c, u, save = false)
    }

    /** Delete a fully downloaded raw file that is unusable in the background (space); a partial file stays for resuming. */
    private fun dropRaw(c: Context, u: String) {
        if (rawFile(c, u).exists()) { rawFile(c, u).delete(); infoFile(c, u).delete() }
    }

    /** true if the UI is currently showing a playlist (app runs in the same process). */
    val hasData: Boolean get() = rawChannels.isNotEmpty()

    /** Demo mode: show sample entries without a playlist. Memory only, nothing is saved (see [DemoMode]). */
    fun showDemo(items: List<Item>) { error = null; setItems(items) }

    /** Leaving demo mode: drop the sample entries. */
    fun clearDemo() { setItems(emptyList()) }

    fun clear(c: Context) {
        ensure(c)
        lists.forEach { deleteFiles(c, it.url) }
        extras.clear(); multi = emptySet(); primaryItems = emptyList(); primaryUrl = null
        merged = MultiLogic.Merged(emptyList(), emptySet(), emptyMap()); sourceNames = emptyList()
        lists.clear(); persist(c); setItems(emptyList()); langCounts = emptyMap(); langBytes = emptyMap()
        dbKey = null
        dbVodTotal = null   // T-108: no genre limit of a playlist that is gone
    }
}

/** Counts the bytes read (for the progress bar), reports at most every 128 KB. */
private class CountingStream(inp: InputStream, private val onCount: (Long) -> Unit) : FilterInputStream(inp) {
    private var n = 0L
    private var last = 0L
    override fun read(): Int { val b = super.read(); if (b >= 0) add(1); return b }
    override fun read(b: ByteArray, off: Int, len: Int): Int { val r = super.read(b, off, len); if (r > 0) add(r.toLong()); return r }
    private fun add(k: Long) { n += k; if (n - last >= 131072) { last = n; onCount(n) } }
    override fun close() { onCount(n); super.close() }
}

/** Counts the bytes written (progress when building via the API), reports at most every 256 KB. */
private class CountingOut(out: OutputStream, private val onCount: (Long) -> Unit) : java.io.FilterOutputStream(out) {
    private var n = 0L
    private var last = 0L
    override fun write(b: Int) { out.write(b); add(1) }
    override fun write(b: ByteArray, off: Int, len: Int) { out.write(b, off, len); add(len.toLong()) }
    private fun add(k: Long) { n += k; if (n - last >= 262_144) { last = n; onCount(n) } }
    override fun close() { onCount(n); super.close() }
}

/** Also passes everything read on to [copy] (parse and compressed storage in a single pass). */
private class TeeReader(private val inner: Reader, private val copy: Writer) : Reader() {
    override fun read(cbuf: CharArray, off: Int, len: Int): Int {
        val n = inner.read(cbuf, off, len)
        if (n > 0) copy.write(cbuf, off, n)
        return n
    }
    override fun close() = inner.close()
}

/** gzip at the fastest level: 230 MB → ~20 MB in just over a second (level 6 would be hardly smaller, but twice as slow). */
private class FastGzip(out: OutputStream) : GZIPOutputStream(BufferedOutputStream(out, 1 shl 16), 1 shl 16) {
    init { def.setLevel(Deflater.BEST_SPEED) }
}
