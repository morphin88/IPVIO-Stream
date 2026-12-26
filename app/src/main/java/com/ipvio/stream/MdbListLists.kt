package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * T-211 phase B: MDBList lists as categories "MDBList · <name>" in Movies and Series. Logic in [MdbListListsLogic].
 *
 * - The list references (user and list, or numeric ID, plus the shown name) are stored device-wide in "ipvio_mdblist"
 *   (key "lists"), the same file as the key: not per profile, not in backups.
 * - The matched title IDs go into the profile file "ipvio_importedlists" under new keys "MDBList|<ref>" via [ImportedLists];
 *   existing keys are not touched. That file is in backups (as the Trakt and Letterboxd lists are).
 * - Titles are matched by title and year against the playlist ([ListImportLogic.hitsChunks], [DbMatch] in the database
 *   mode), as the Trakt sync does.
 * - Refresh: automatically at most once a day after the start-up wait, on "Refresh lists now", and for a list right after it
 *   was added. A failure keeps the last matched titles.
 * - One refresh at a time: a list added while one runs is read right after it ([MdbListQueueLogic]).
 */
object MdbListLists {
    private const val PREFS = "ipvio_mdblist"
    private const val LISTS = "lists"
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private val queue = MdbListQueueLogic()

    enum class Result { OK, NO_KEY, NO_PLAYLIST, NETWORK }

    /** True while a refresh runs (the settings page shows it). */
    var running by mutableStateOf(false)
        private set
    /** Status text key of the last refresh or add ("" = none). */
    var status by mutableStateOf("")
        private set
    /** Raised when the stored lists change, so the settings page reads them again. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun refs(c: Context): List<MdbListListsLogic.ListRef> = MdbListListsLogic.decodeRefs(prefs(c).getString(LISTS, null))

    private fun saveRefs(c: Context, refs: List<MdbListListsLogic.ListRef>) {
        prefs(c).edit().putString(LISTS, MdbListListsLogic.encodeRefs(refs)).commit()
        version++
    }

    /**
     * Adds a list from what the user typed: checks it with the list info call (gets the name), stores it and fills its
     * category. Returns a status text key: the "List added" key on success, otherwise the reason.
     */
    suspend fun add(c: Context, input: String): String {
        val app = c.applicationContext
        val current = refs(app)
        val ref = MdbListListsLogic.parseListRef(input)
        when (MdbListListsLogic.canAdd(current, ref)) {
            MdbListListsLogic.AddResult.INVALID -> return "Diese Adresse ist keine MDBList-Liste."
            MdbListListsLogic.AddResult.DUPLICATE -> return "Diese Liste ist schon hinzugefügt."
            MdbListListsLogic.AddResult.FULL -> return "Höchstens 10 Listen."
            MdbListListsLogic.AddResult.OK -> {}
        }
        val key = withContext(BgWork.io) { MdbListApi.currentKey(app) }   // decryption off the main thread
        val url = MdbListListsLogic.infoUrl(ref!!, key) ?: return "Schlüssel ungültig"
        val now = System.currentTimeMillis()
        if (MdbListApi.paused(now)) return "MDBList ist gerade nicht erreichbar. Später erneut versuchen."
        val resp = withContext(BgWork.io) { MdbListApi.get(url) } ?: return "Keine Verbindung zum Server."
        val outcome = MdbListLogic.outcome(resp.first)
        MdbListApi.pauseFor(outcome, now)
        val name = when (outcome) {
            MdbListLogic.Outcome.OK -> MdbListListsLogic.parseInfoName(resp.second) ?: return "Die Liste wurde nicht gefunden."
            MdbListLogic.Outcome.NO_DATA -> return "Die Liste wurde nicht gefunden."
            MdbListLogic.Outcome.KEY_REJECTED -> return "Schlüssel ungültig"
            else -> return "Fehler ${resp.first}"
        }
        val added = ref.copy(name = name)
        saveRefs(app, current + added)
        refreshAsync(app, only = added)
        return "Liste hinzugefügt"
    }

    /** Removes a list and its category (in the active profile; other profiles no longer show it either). */
    fun remove(c: Context, ref: MdbListListsLogic.ListRef) {
        val app = c.applicationContext
        saveRefs(app, refs(app).filter { it.key != ref.key })
        ImportedLists.removeList(app, MdbListListsLogic.storeKey(ref))
        PlaylistStore.syncRefs(app)
    }

    /** Removes every list (called when the MDBList key is removed). */
    fun clearAll(c: Context) {
        val app = c.applicationContext
        for (r in refs(app)) ImportedLists.removeList(app, MdbListListsLogic.storeKey(r))
        prefs(app).edit().remove(LISTS).commit()
        ImportedLists.setListSyncMs(app, 0L)
        status = ""
        version++
    }

    /** App start: refresh when there are lists, a key and a playlist, and the last refresh is a day old. */
    fun autoRefresh(c: Context) {
        val app = c.applicationContext
        MdbListApi.init(app)   // only whether a key is stored: it is decrypted in the run, off the main thread
        if (running || refs(app).isEmpty() || !MdbListApi.hasKey) return
        if (!MdbListListsLogic.refreshDue(System.currentTimeMillis(), ImportedLists.listSyncMs(app))) return
        if (PlaylistStore.channels.isEmpty()) return
        refreshAsync(app)
    }

    /** "Refresh lists now" ([only] = null: all lists) and right after a list was added. Main thread. */
    fun refreshAsync(c: Context, only: MdbListListsLogic.ListRef? = null) {
        val app = c.applicationContext
        if (!queue.start(only)) return
        running = true
        scope.launch {
            var work = only?.let { listOf(it) }
            var result = Result.OK
            var ended = false
            try {
                while (!ended) {
                    val r = try { run(app, work) } catch (e: Exception) { Result.NETWORK }
                    // a failure of an earlier run stays on the page when a waiting list was read after it
                    if (result != Result.NETWORK) result = r
                    withContext(Dispatchers.Main) {
                        status = when (result) {
                            Result.OK -> if (work != null) "Liste hinzugefügt" else "Listen aktualisiert"
                            Result.NO_KEY -> ""
                            Result.NO_PLAYLIST -> "Erst eine Playlist laden, dann synchronisieren."
                            Result.NETWORK -> "MDBList ist gerade nicht erreichbar. Später erneut versuchen."
                        }
                        val next = queue.next(refs(app))
                        if (next == null) { running = false; ended = true } else work = next
                    }
                }
            } finally {
                if (!ended) { queue.reset(); running = false }
            }
        }
    }

    private suspend fun run(c: Context, only: List<MdbListListsLogic.ListRef>?): Result {
        val key = MdbListApi.currentKey(c)
        if (key.isEmpty()) return Result.NO_KEY
        val lists = only ?: refs(c)
        if (lists.isEmpty()) return Result.OK
        val items = PlaylistStore.channels
        if (items.isEmpty() && PlaylistStore.dbKey == null) return Result.NO_PLAYLIST
        // T-108 (E20): database mode: matched against the whole database in one pass (memory holds only the window)
        val hits = DbMatch.hits(c) ?: { rows: List<ListImportLogic.Row> -> ListImportLogic.hitsChunks(rows, sequenceOf(items), if (PrivateCats.active) PrivateCats::isPrivate else null) }
        val found = LinkedHashMap<MdbListListsLogic.ListRef, List<String>>()
        var failed = false
        for (ref in lists) {
            val rows = fetchRows(ref, key)
            if (rows == null) {
                failed = true
                if (MdbListApi.paused(System.currentTimeMillis())) break else continue
            }
            found[ref] = MdbListListsLogic.hitIds(hits(rows))
        }
        withContext(Dispatchers.Main) {
            // A failed list keeps its last titles; only lists that were read and were not removed meanwhile are replaced
            val write = MdbListQueueLogic.stillStored(found, refs(c))
            for ((ref, ids) in write) ImportedLists.setList(c, MdbListListsLogic.storeKey(ref), ids)
            if (write.isNotEmpty()) PlaylistStore.syncRefs(c)   // database mode: the found titles join the in-memory window
        }
        if (only == null && !failed) ImportedLists.setListSyncMs(c, System.currentTimeMillis())
        Diag.note("MDBList lists: ${found.size} of ${lists.size} read, ${found.values.sumOf { it.size }} titles found in the playlist")
        return if (failed) Result.NETWORK else Result.OK
    }

    /** All rows of a list, page by page (at most [MdbListListsLogic.MAX_PAGES]); null = a call failed. */
    private fun fetchRows(ref: MdbListListsLogic.ListRef, key: String): List<ListImportLogic.Row>? {
        val out = ArrayList<ListImportLogic.Row>()
        var cursor: String? = null
        repeat(MdbListListsLogic.MAX_PAGES) {
            val now = System.currentTimeMillis()
            if (MdbListApi.paused(now)) return null
            val url = MdbListListsLogic.itemsUrl(ref, key, cursor) ?: return null
            val resp = MdbListApi.get(url) ?: return null
            val outcome = MdbListLogic.outcome(resp.first)
            if (outcome != MdbListLogic.Outcome.OK) {
                MdbListApi.pauseFor(outcome, now)
                Diag.note("MDBList lists: HTTP ${resp.first}")
                return null
            }
            val page = MdbListListsLogic.parseItems(resp.second) ?: return null
            out.addAll(page.rows)
            cursor = page.nextCursor ?: return out
        }
        return out
    }
}
