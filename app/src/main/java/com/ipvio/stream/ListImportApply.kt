package com.ipvio.stream

import android.content.Context
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Imported lists, kept as their own collections per service (Letterboxd, Trakt, MyAnimeList) and status (watched / watchlist).
 * They appear as categories in Movies and Series. Importing a service again replaces its previous lists.
 */
object ImportedLists {
    val SOURCES = listOf("Letterboxd", "Trakt", "MyAnimeList")
    private const val SEP = "\u001F"
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_importedlists")

    fun set(c: Context, source: String, status: ListImportLogic.Status, ids: List<String>) {
        prefs(c).edit().putString("$source|${status.name}", ids.joinToString(SEP)).apply()
    }

    private fun ids(c: Context, source: String, status: ListImportLogic.Status): List<String> =
        (prefs(c).getString("$source|${status.name}", "") ?: "").split(SEP).filter { it.isNotEmpty() }

    /** T-108f: every title id of all imported lists (kept in memory in the database mode, see [CatalogModeLogic.Window]). */
    fun allIds(c: Context): Set<String> {
        val out = HashSet<String>()
        for (src in SOURCES) for (st in ListImportLogic.Status.values()) out.addAll(ids(c, src, st))
        for (r in MdbListLists.refs(c)) out.addAll(listIds(c, MdbListListsLogic.storeKey(r)))   // T-211
        return out
    }

    // ---- T-211 phase B: MDBList lists, own keys "MDBList|<ref>" next to the existing ones (those stay as they are) ----

    private const val LIST_SYNC = "MDBList|@sync"

    fun setList(c: Context, key: String, ids: List<String>) {
        prefs(c).edit().putString(key, ids.joinToString(SEP)).apply()
    }

    fun removeList(c: Context, key: String) {
        prefs(c).edit().remove(key).apply()
    }

    private fun listIds(c: Context, key: String): List<String> =
        (prefs(c).getString(key, "") ?: "").split(SEP).filter { it.isNotEmpty() }

    /** Time of the last complete MDBList refresh in this profile (0 = never). */
    fun listSyncMs(c: Context): Long = runCatching { prefs(c).getLong(LIST_SYNC, 0L) }.getOrDefault(0L)

    fun setListSyncMs(c: Context, ms: Long) {
        prefs(c).edit().putLong(LIST_SYNC, ms).apply()
    }

    /** Category name shown in the lists, e.g. "Letterboxd · Gesehen". */
    fun title(source: String, status: ListImportLogic.Status) =
        source + " · " + if (status == ListImportLogic.Status.WATCHED) "Gesehen" else "Merkliste"

    /** All non-empty imported lists as categories for [kind] (movies or series), in a stable order. */
    fun groups(c: Context, kind: Kind, byId: Map<String, Item>): Map<String, List<Item>> {
        val out = LinkedHashMap<String, List<Item>>()
        for (src in SOURCES) for (st in ListImportLogic.Status.values()) {
            val l = ids(c, src, st).mapNotNull { byId[it] }.filter { it.kind == kind }
            if (l.isNotEmpty()) out[title(src, st)] = l
        }
        // T-211: MDBList lists after the existing sources, in the order they were added
        for (r in MdbListLists.refs(c)) {
            val l = listIds(c, MdbListListsLogic.storeKey(r)).mapNotNull { byId[it] }.filter { it.kind == kind }
            if (l.isNotEmpty()) out[MdbListListsLogic.categoryTitle(r)] = l
        }
        return out
    }

    /** Which service a file belongs to, from its content (same detection as the parser). */
    fun sourceOf(bytes: ByteArray): String {
        if (bytes.size > 3 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) return "Letterboxd"
        val t = String(bytes, 0, minOf(bytes.size, 2000), Charsets.UTF_8).trimStart().removePrefix("\uFEFF").trimStart()
        return when {
            t.startsWith("<") -> "MyAnimeList"
            t.startsWith("[") || t.startsWith("{") -> "Trakt"
            else -> "Letterboxd"
        }
    }
}

/** Applies an imported list file: matches titles against the loaded playlist and stores them as their own lists. Runs on the main thread. */
object ListImportApply {
    fun run(ctx: Context, name: String, bytes: ByteArray) {
        val rows = runCatching { ListImportLogic.parse(name, bytes) }.getOrDefault(emptyList())
        // T-108e (E20): database mode: matched against every title of the database in the background (memory holds the window)
        if (PlaylistStore.dbKey != null) {
            val app = ctx.applicationContext
            dbScope.launch {
                // Same titles as the in-memory list: shown languages, parental control, broken titles, ignored categories
                val hits = runCatching { DbMatch.hits(app)?.let { ListImportLogic.pairs(rows, it(rows)) } }.getOrNull()
                    ?: ListImportLogic.match(rows, PlaylistStore.channels)
                withContext(Dispatchers.Main) { apply(app, rows, hits, bytes) }
            }
            return
        }
        apply(ctx, rows, ListImportLogic.match(rows, PlaylistStore.channels), bytes)
    }

    private val dbScope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)

    private fun apply(ctx: Context, rows: List<ListImportLogic.Row>, hits: List<Pair<Item, ListImportLogic.Status>>, bytes: ByteArray) {
        val source = ImportedLists.sourceOf(bytes)
        // Own collections only: history and "My list" stay untouched
        for (st in ListImportLogic.Status.values()) {
            ImportedLists.set(ctx, source, st, hits.filter { it.second == st }.map { it.first.id }.distinct())
        }
        AppToast.show(
            ctx,
            Lang.tr("Liste importiert") + ": " + rows.size + " " + Lang.tr("Titel gelesen") + ", " + hits.size + " " + Lang.tr("in deiner Playlist gefunden") +
                " · " + Lang.tr("Kategorien") + " > " + source,
            true
        )
        PlaylistStore.syncRefs(ctx)   // T-108 (R3): database mode: the found titles join the in-memory window
    }
}
