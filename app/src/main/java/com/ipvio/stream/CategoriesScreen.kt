package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

data class CatReq(
    val title: String,
    val ipvio: Map<String, List<Item>>,
    val provider: Map<String, List<Item>>,
    val sort: Int,
    val recent: List<Item> = emptyList(),
    val watch: List<Item> = emptyList(),
    /** [CatOrder.MOVIE] / [CatOrder.SERIES]: provider categories use the saved sorting and can be moved. null = only Standard/A–Z. */
    val area: String? = null,
    /** T-108e (E16): database mode: titles per provider category from the database (the lists hold only the window). */
    val counts: Map<String, Int> = emptyMap(),
    /** T-108e (E16): database mode: kind of the provider categories; the preview of a category is read from the database. */
    val dbKind: Kind? = null
)

/**
 * T-108e (E16): stands for a category in the database mode when none of its titles is in memory: it carries the kind and the
 * category name, so opening the category reads it from the database. Never shown as a card ([isPlaceholder]).
 */
object CatPlaceholder {
    fun of(kind: Kind, name: String) = Item("\u0000cat|$name", kind, "", null, "", null, name)
    fun isPlaceholder(i: Item) = i.id.startsWith("\u0000")
}

/**
 * T-108e (E16): preview of a provider category in the database mode: its last 40 cards in playlist order, newest first
 * (the same as `takeLast(40).reversed()` on the in-memory category), read from the database. Background thread.
 */
private suspend fun dbPreview(ctx: Context, kind: Kind, name: String): List<Item>? = withContext(BgWork.io) {
    // T-108 (E16): the same cards as the old path's category list (merged, shown languages), not raw entries
    runCatching { CatCounts.preview(ctx, kind, name) }.getOrNull()
}

const val CAT_RECENT = "Zuletzt geschaut"
const val CAT_WATCH = "Meine Liste"

fun isTopEntry(name: String) = name == CAT_RECENT || name == CAT_WATCH

/** Row text of a folder built from shared category patterns (#96): "FR  ›". */
fun folderLabel(prefix: String) = "$prefix  ›"

private fun sortFor(name: String, sort: Int) = if (isTopEntry(name)) 8 else sort

/**
 * #96: provider categories with a shared pattern ("FR - SPORTS", "FR - AMAZON") and the view with one folder row per pattern
 * (at the place of the folder's first category, holding the titles of all its categories). Without folders the view is [provider] itself.
 */
private fun folderViewOf(provider: Map<String, List<Item>>): Pair<List<GroupPatternLogic.Folder>, Map<String, List<Item>>> {
    val folders = if (provider.isEmpty()) emptyList() else GroupPatternLogic.analyze(provider.keys.toList()).first
    if (folders.isEmpty()) return folders to provider
    val firstOf = HashMap<String, GroupPatternLogic.Folder>()
    val member = HashSet<String>()
    for (f in folders) { firstOf[f.subs.first().second] = f; f.subs.forEach { member.add(it.second) } }
    val m = LinkedHashMap<String, List<Item>>()
    for ((k, v) in provider) {
        val f = firstOf[k]
        if (f != null) m[folderLabel(f.prefix)] = f.subs.flatMap { provider[it.second].orEmpty() }
        else if (k !in member) m[k] = v
    }
    return folders to m
}

/** T-069: folder views of the last category pages (movies and series), found again by the category map; emptied by [ScreenCaches]. */
internal object CatFolderCache {
    val v = LastResults<Pair<List<GroupPatternLogic.Folder>, Map<String, List<Item>>>>(max = 2)
}

object CatPrefs {
    var listView by mutableStateOf(true)
    private var inited = false
    fun init(c: Context) {
        if (inited) return
        inited = true
        listView = Profiles.sp(c, "ipvio_cat").getBoolean("list", true)
    }
    fun set(c: Context, v: Boolean) {
        listView = v
        Profiles.sp(c, "ipvio_cat").edit().putBoolean("list", v).apply()
    }
}

private val TILE_COLORS = listOf(
    0xFF3B2A8F, 0xFF064E55, 0xFF7A2E45, 0xFF7A5516, 0xFF1F4E8C, 0xFF5B2B86
).map { Color(it) }

@Composable
fun CategoriesScreen(
    start: CatReq, tab: Int,
    /** The last argument is the genre when an IPVIO genre category was opened, otherwise null (#27). */
    onPick: (String, List<Item>, Int, String?) -> Unit, onOpen: (Item) -> Unit,
    onBack: () -> Unit, onGoTab: (Int) -> Unit
) {
    val ctx = LocalContext.current
    CatPrefs.init(ctx)
    // T-098: playlist selection on this page (same selection as the movies/series home screen). A change rebuilds the
    // categories for the selected playlists; until then the page keeps showing the previous ones.
    val section = when (start.area) { CatOrder.MOVIE -> 1; CatOrder.SERIES -> 2; else -> 0 }
    var cur by remember(start) { mutableStateOf(start) }
    val req = cur
    val areaVer = AreaSource.version
    val srcNames = PlaylistStore.sourceNames
    val openedWith = remember(start) { areaVer to srcNames }
    LaunchedEffect(areaVer, srcNames) {
        if (section != 0 && (areaVer to srcNames) != openedWith) runCatching { cur = catReqFor(ctx, section) }
    }
    var mode by remember { mutableIntStateOf(if (AppSettings.ipvioFilter && req.ipvio.isNotEmpty()) 0 else 1) }
    var az by remember { mutableStateOf(false) }
    val area = req.area
    if (area != null) { CatOrder.init(ctx); VodCatFavs.init(ctx) }
    // Saved sorting (Standard / A–Z / own order) only for provider categories; auto genres keep the simple A–Z switch
    val saved = area != null && mode == 1
    val sideFocus = remember { FocusRequester() }
    val pillFocus = remember { FocusRequester() }
    val firstFocus = ContentFocus.req
    var inPills by remember { mutableStateOf(false) }
    var inSidebar by remember { mutableStateOf(false) }
    // T-224f (M5): on touch there is no focus to move to the "Source" pill, so Back leaves at once
    BackHandler(enabled = !inPills && !isTouch()) { runCatching { pillFocus.requestFocus() } }
    BackHandler(enabled = inPills || isTouch()) { onBack() }
    // #96: an open folder ("FR ›") — back leaves the folder first
    // T-329: a title opened from a subgroup leaves this page; on the way back the same subgroup opens again
    var folder by remember {
        mutableStateOf(CatFolderMemoryLogic.folderToRestore(
            req.title, CatMemory.folder[req.title], CatMemory.restore,
            CatFolderCache.v.get(req.provider) { folderViewOf(req.provider) }.first.map { it.prefix }
        ))
    }
    SideEffect { if (folder != null) CatMemory.folder[req.title] = folder!! else CatMemory.folder.remove(req.title) }
    // T-230 (audit B2): opening or closing a folder replaces the focused row; the focus waits on an invisible anchor of the
    // screen meanwhile (FocusPark.kt) instead of falling into the sidebar for up to 6 frames
    val park = rememberFocusPark()
    BackHandler(enabled = folder != null) { park.park(); folder = null }
    // T-330: category search (group and subgroup names only); Back closes it and shows the list as before
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    BackHandler(enabled = searching) { searching = false; query = "" }

    // #96: provider categories with a shared pattern ("FR - SPORTS", "FR - AMAZON") are shown as one folder row
    // T-069: folders and the folder view are kept per category map (CatFolderCache), so the way back from a title list
    // does not repeat the pattern pass over all category names and the copy of every folder's titles
    val folderView = remember(req.provider) { CatFolderCache.v.get(req.provider) { folderViewOf(req.provider) } }
    val folders = folderView.first
    val folderByLabel = remember(folders) { folders.associateBy { folderLabel(it.prefix) } }
    val providerView: Map<String, List<Item>> = folderView.second
    val openFolder = folder?.let { p -> folders.firstOrNull { it.prefix == p } }
    val map = if (mode == 0) req.ipvio else if (openFolder != null) openFolder.subs.associate { it.second to req.provider[it.second].orEmpty() } else providerView
    // A folder row opens the folder; every other row works as before
    val pickOrOpen: (String, List<Item>, Int) -> Unit = { name, items, s ->
        val f = folderByLabel[name]
        if (mode == 1 && f != null) {
            // A folder opens with its first category selected (not where the last visit ended)
            val t = CatFolderMemoryLogic.listTitle(req.title, f.prefix)
            CatMemory.sel.remove(t); CatMemory.selName.remove(t)
            if (FocusSwapLogic.swapParks(folder, f.prefix)) park.park()
            searching = false; query = ""
            folder = f.prefix
        } else { onPick(name, items, s, if (mode == 0 && name != "Sonstige" && req.ipvio.containsKey(name)) name else null) }
    }
    // Opening or closing a folder replaces the rows under the focus: put the focus on the first row of the new list
    // (before, it fell to the sidebar, which opened, and the list kept the old position)
    val folderFirst = remember { booleanArrayOf(true) }
    LaunchedEffect(folder) {
        if (folderFirst[0]) { folderFirst[0] = false; return@LaunchedEffect }
        // T-230: as soon as the new first row is laid out (before: 6 frames, and the loop stopped after the first try even
        // when the row was not there yet, because runCatching { requestFocus() } succeeds without focusing)
        park.land(fallback = { pillFocus.requestFocus() }) { firstFocus.requestFocus() }
    }
    val favVersion = VodCatFavs.version
    val entries = remember(map, az, saved, CatOrder.version, req.recent, req.watch, favVersion) {
        val l = map.entries.map { it.key to it.value }
        val base = if (saved && area != null) CatOrder.sorted(area, map.keys.toList()).mapNotNull { k -> map[k]?.let { k to it } }
            else if (az) l.sortedBy { it.first.lowercase() } else l
        val top = ArrayList<Pair<String, List<Item>>>()
        if (req.recent.isNotEmpty()) top.add(CAT_RECENT to req.recent)
        if (req.watch.isNotEmpty()) top.add(CAT_WATCH to req.watch)
        // Favorite categories (long OK) stand at the very top, newest first
        val (favNames, restNames) = if (area == null) emptyList<String>() to base.map { it.first }
            else CatFavLogic.split(base.map { it.first }, VodCatFavs.names(area))
        val byName = base.toMap()
        favNames.mapNotNull { n -> byName[n]?.let { n to it } } + top + restNames.mapNotNull { n -> byName[n]?.let { n to it } }
    }
    // T-330: the search hides groups whose name and subgroup names do not match; the sibling list below stays complete
    val shown = remember(entries, query, folderByLabel) {
        if (query.isBlank()) entries else {
            val keep = CatSearchLogic.filter(entries.map { it.first }, query) { n -> folderByLabel[n]?.subs?.map { it.first }.orEmpty() }.toHashSet()
            entries.filter { it.first in keep }
        }
    }
    val favSet = remember(entries, favVersion) { if (area == null) emptySet() else VodCatFavs.names(area).toHashSet() }
    BrowseSiblings.entries = entries   // #27: the Category pill of the opened list switches between these
    val restoring = remember { CatMemory.restore[req.title] == true || (folder != null && CatMemory.restore[CatFolderMemoryLogic.listTitle(req.title, folder!!)] == true) }
    var bgItem by remember { mutableStateOf<Item?>(null) }
    LaunchedEffect(Unit) { if (!restoring) runCatching { firstFocus.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Bg)) {
        FocusParkAnchor(park)   // T-230: size 0, stays while the rows are swapped
        if (CatPrefs.listView) {
            bgItem?.let { MetaRepo.cached(it)?.backdrop }?.let {
                AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.25f)
            }
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Bg.copy(alpha = .97f), Bg.copy(alpha = .6f)))))
        }
        Column(Modifier.fillMaxSize().sidebarPad().padding(horizontal = 32.dp, vertical = DS.PageY)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Typeset: page title 38 sp, the same size as the Settings titles (was 28 sp)
                Text(req.title, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                // In an open folder the heading names it: "Movies · Categories · ES"
                if (openFolder != null) {
                    Text("  ·  ", color = Muted, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    Text(openFolder.prefix, color = Accent2, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                }
                Spacer(Modifier.weight(1f))
                // The same hint as in Live TV: how to reach the menu of a category (favorite, move, private)
                if (CatPrefs.listView && area != null && !(mode == 0 && req.ipvio.isEmpty())) Text(if (isTouch()) "Kategorie lange berühren = Favorit" else "OK halten = Kategorie als Favorit", color = Muted, fontSize = 15.sp)   // T-224f: touch wording
            }
            Spacer(Modifier.height(10.dp))
            if (searching) {
                Field(query, { query = it.take(60) }, "Search category", Modifier.widthIn(max = 520.dp), autoOpen = true, height = dpx(50))
                Spacer(Modifier.height(10.dp))
            }
            Box(Modifier.onFocusChanged { inPills = it.hasFocus }) {
                // T-224f (M8): on touch the pill row scrolls sideways, so the last pills are not cut off
                Row(Modifier.then(if (isTouch()) Modifier.horizontalScroll(rememberScrollState()) else Modifier), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Search (#225): the same search as the header pill of the other screens (tab 4), icon only
                    SearchIconPill { searching = true }
                    // Provider categories first; the choice is saved (same setting as "Automatic genres")
                    val modes = listOf("Anbieter-Kategorien", "Auto-Genres")
                    val sel = if (mode == 0) 1 else 0
                    // Polish: the switch picks the source of the categories, so it is called "Quelle" (was "Filter")
                    DropdownPill("Quelle", modes[sel], modes, sel, modifier = Modifier.focusRequester(pillFocus), icon = FIcon.Genre) {
                        mode = if (it == 1) 0 else 1
                        folder = null
                        AppSettings.set(ctx, mode == 0)
                    }
                    if (saved && area != null) {
                        val sorts = listOf("Standard", "A–Z", "Eigene Reihenfolge")
                        val si = CatOrder.mode(area).coerceIn(0, 2)
                        DropdownPill("Sortierung", sorts[si], sorts, si, icon = FIcon.Sort) { CatOrder.setMode(ctx, area, it) }
                    } else {
                        val sorts = listOf("Standard", "A–Z")
                        DropdownPill("Sortierung", sorts[if (az) 1 else 0], sorts, if (az) 1 else 0, icon = FIcon.Sort) { az = it == 1 }
                    }
                    val views = listOf("Liste", "Kacheln")
                    DropdownPill("Ansicht", views[if (CatPrefs.listView) 0 else 1], views, if (CatPrefs.listView) 0 else 1, icon = FIcon.View) { CatPrefs.set(ctx, it == 0) }
                    if (CatPrefs.listView) {
                        val pr = listOf(0, 4, 5, 6, 7)
                        val prl = pr.map { if (it == 0) "Auto (5)" else "$it" }
                        val pi = pr.indexOf(General.perRow).let { if (it < 0) 0 else it }
                        DropdownPill("Spalten", prl[pi], prl, pi, icon = FIcon.View) { General.setPerRow(ctx, pr[it]) }
                    }
                    // T-098: which playlists the categories come from (checkbox per playlist, as on the home screen)
                    if (section != 0 && PlaylistStore.lists.size > 1) SectionPlaylistPill(section)
                    Text("${shown.size} Kategorien", color = Muted, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (mode == 0 && req.ipvio.isEmpty()) AutoGenresOff()
            else {
                if (mode == 0 && Classifier.running) Text("Genres werden gerade im Hintergrund erkannt. Die Kategorien erscheinen nach und nach.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
                // Auto genres: titles sorted by rating (best first); provider categories keep their sorting
                val catSort = if (mode == 0) 2 else req.sort
                // Menu key / long OK on a provider category: move it (switches to the own order)
                val onMove: ((String, Int) -> Unit)? = if (saved && area != null) { name, how ->
                    val names = map.keys.toList()
                    when (how) {
                        MOVE_TOP -> CatOrder.toTop(ctx, area, names, name)
                        MOVE_BOTTOM -> CatOrder.toBottom(ctx, area, names, name)
                        else -> CatOrder.move(ctx, area, names, name, how)
                    }
                } else null
                val title = if (openFolder != null) CatFolderMemoryLogic.listTitle(req.title, openFolder.prefix) else req.title
                // T-108e (E16): database mode: real counts per category (a folder adds up its categories) and the preview
                val dbKind = req.dbKind?.takeIf { mode == 1 }
                val dbCount: (String) -> Int? = { name -> req.counts[name] ?: folderByLabel[name]?.subs?.sumOf { req.counts[it.second] ?: 0 } }
                val noCount: (String) -> Int? = { null }
                val countOf = if (dbKind == null) noCount else dbCount
                val dbPrevFn: suspend (String) -> List<Item>? = { name -> if (dbKind == null || folderByLabel.containsKey(name)) null else dbPreview(ctx, dbKind, name) }
                // key(title): another folder is another list, so the selection and the scroll position start again
                if (searching && query.isNotBlank() && shown.isEmpty()) Text("No category found", color = Muted, fontSize = 18.sp)
                else if (CatPrefs.listView) key(title, query) {
                    ListMode(title, shown, catSort, firstFocus, pillFocus, pickOrOpen, onOpen, onMove, mode == 1, countOf,
                        if (dbKind == null) null else dbPrevFn, favSet, if (area == null) null else ({ n: String -> VodCatFavs.toggle(ctx, area, n) })) { bgItem = it }
                }
                else TileMode(shown, catSort, firstFocus, pickOrOpen, countOf)
            }
        }
        Sidebar(tab, onGoTab, Modifier.align(SidebarPrefs.align()), sideFocus) { inSidebar = it }
    }
}

/** Codes for onMove in [ListMode] besides a plain step (-1 / +1). */
private const val MOVE_TOP = Int.MIN_VALUE
private const val MOVE_BOTTOM = Int.MAX_VALUE

/** T-265: held-key throttle of the title grid of Movies and Series (own tracker). */
private val catGridHeld = HeldKeyLogic.Tracker()

object CatMemory {
    val sel = HashMap<String, Int>()
    /** #65: name of the selected category per list. Restored by name, because an index can point to another row after a rebuild. */
    val selName = HashMap<String, String>()
    val item = HashMap<String, Int>()
    val restore = HashMap<String, Boolean>()
    /** T-329: open subgroup per category page (page title to folder prefix); used with [restore] on the way back from a title. */
    val folder = HashMap<String, String>()

    fun reset() {
        folder.clear()
        sel.clear()
        selName.clear()
        item.clear()
        restore.clear()
    }
}

@Composable
private fun ListMode(
    title: String, entries: List<Pair<String, List<Item>>>, sort: Int, firstFocus: FocusRequester, pillFocus: FocusRequester,
    onPick: (String, List<Item>, Int) -> Unit, onOpen: (Item) -> Unit,
    onMove: ((String, Int) -> Unit)?, provider: Boolean,
    countOf: (String) -> Int? = { null }, dbPrev: (suspend (String) -> List<Item>?)? = null,
    favs: Set<String> = emptySet(), onFav: ((String) -> Unit)? = null,
    onFocusItem: (Item) -> Unit
) {
    val scope = rememberCoroutineScope()
    // #65: restore the category by its name first; the index is only the fallback (rows can move or change)
    val byName = CatMemory.selName[title]?.let { n -> entries.indexOfFirst { it.first == n } }?.takeIf { it >= 0 }
    var sel by remember { mutableIntStateOf(byName ?: (CatMemory.sel[title] ?: 0).coerceIn(0, maxOf(entries.lastIndex, 0))) }
    var inPreview by remember { mutableStateOf(false) }
    var pendingPreview by remember { mutableStateOf(false) }
    var focusedItem by remember { mutableStateOf<Item?>(null) }
    val cur = entries.getOrNull(sel)
    val firstPreview = remember { FocusRequester() }
    val restoreReq = remember { FocusRequester() }
    val restoreIdx = remember {
        if (CatMemory.restore.remove(title) == true) CatMemory.item[title + "|" + (entries.getOrNull(sel)?.first ?: "")] else null
    }
    val catState = rememberLazyListState(maxOf(sel - 3, 0))
    val previewState = remember(cur?.first) { androidx.compose.foundation.lazy.grid.LazyGridState() }
    // Stalker portal: titles of the category loaded on demand belong to it (see [StalkerMore])
    val more = cur?.let { StalkerMore.added[it.first] }
    // T-108e (E16): database mode: the preview of the category is read from the database (memory holds only the window)
    val fromDb by produceState<List<Item>?>(null, cur?.first) {
        value = null
        val n = cur?.first ?: return@produceState
        if (dbPrev != null && !isTopEntry(n)) value = dbPrev(n)
    }
    val prev0 = remember(cur?.first, cur?.second, more) {
        val c = cur
        // T-076: the same film from several entries (e.g. German and English title) is shown once
        val unique = { l: List<Item> -> TopRatedLogic.collapse(l, { it.tmdb }, { MetaRepo.cached(it)?.tmdbId ?: 0 }, { it.kind == Kind.SERIES }) }
        if (c == null) emptyList<Item>()
        else if (isTopEntry(c.first)) unique(c.second).take(40)
        else unique(StalkerMore.withAdded(c.first, c.second)).takeLast(40).reversed()
    }.filterNot { CatPlaceholder.isPlaceholder(it) }
    val prev = fromDb ?: prev0
    val ctx = LocalContext.current
    // Stayed on the category briefly: fetch the next portion from the portal (not while scrolling quickly)
    LaunchedEffect(cur?.first) {
        val c = cur ?: return@LaunchedEffect
        if (isTopEntry(c.first)) return@LaunchedEffect
        kotlinx.coroutines.delay(600)
        StalkerMore.prefetch(ctx, c.first, c.second.mapTo(HashSet()) { it.kind })
    }
    SideEffect {
        CatMemory.sel[title] = sel
        cur?.first?.let { CatMemory.selName[title] = it }
    }
    // Unique row keys (a provider category could be called like a top entry)
    val rowKeys = remember(entries) { val seen = HashSet<String>(); entries.mapIndexed { i, e -> if (seen.add(e.first)) e.first else e.first + "#" + i } }
    // After moving a category the selection follows it to its new place
    var movedName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(entries) {
        val m = movedName ?: return@LaunchedEffect
        movedName = null
        val j = entries.indexOfFirst { it.first == m }
        if (j >= 0) {
            sel = j
            // Keep the moved row in view (moving to the top or the bottom jumps far)
            if (catState.layoutInfo.visibleItemsInfo.none { it.index == j }) catState.scrollToItem(maxOf(j - 3, 0))
        }
    }
    // Issue 19: "Move with Up/Down" lets the category float: Up/Down move it, OK or Back puts it down
    var floating by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = floating != null) { floating = null }
    BackHandler(enabled = inPreview) { runCatching { firstFocus.requestFocus() } }
    LaunchedEffect(cur?.first) {
        focusedItem = prev.firstOrNull()
        focusedItem?.let(onFocusItem)
    }
    // T-344: the titles can arrive after the first frame (database mode reads them later), and the row of the last title is
    // laid out after them. The focus waits for that row (before: one try at the start, so it fell to the sidebar), once.
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(prev.size) {
        if (!restored && restoreIdx != null && restoreIdx in prev.indices) {
            previewState.scrollToItem(restoreIdx)
            withFrameNanos { }
            withFrameNanos { }
            restored = focusSoon(FocusSwapLogic.waitMs(360)) { runCatching { (if (restoreIdx == 0) firstPreview else restoreReq).requestFocus() }.getOrDefault(false) }
        }
    }
    LaunchedEffect(sel, pendingPreview) {
        if (pendingPreview) {
            catState.scrollToItem(maxOf(sel - 3, 0))
            withFrameNanos { }
            withFrameNanos { }
            runCatching { firstPreview.requestFocus() }
            pendingPreview = false
        }
    }
    fun focusPreview() {
        scope.launch {
            previewState.scrollToItem(0)
            withFrameNanos { }
            runCatching { firstPreview.requestFocus() }
        }
    }
    // Left from the first column of the grid goes back to the SAME category (the one whose titles are shown).
    // Without this, the focus search picks the row at the same height, which can be another category.
    fun backToCategory() {
        scope.launch {
            // Scroll only when the category is not on screen: an unneeded scroll here moves the list, and the focus
            // then centres it again (a visible jump). A visible category keeps the list still.
            val visible = catState.layoutInfo.visibleItemsInfo.any { it.index == sel }
            if (!visible) catState.scrollToItem(maxOf(sel - 3, 0))
            withFrameNanos { }
            runCatching { firstFocus.requestFocus() }
        }
    }
    Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.returnLevel().width(250.dp).fillMaxHeight(), state = catState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            itemsIndexed(entries, key = { i, e -> rowKeys.getOrElse(i) { e.first + "#" + i } }, contentType = { _, _ -> "cat" }) { i, e ->
                var moveMenu by remember { mutableStateOf(false) }
                val all = if (isTopEntry(e.first)) e.second else StalkerMore.withAdded(e.first, e.second)
                val isFloating = floating == e.first
                val privKind = if (provider && !isTopEntry(e.first)) e.second.firstOrNull()?.kind else null
                Box {
                    CatListRow(
                        e.first, countOf(e.first) ?: StalkerMore.total(ctx, e.first, setOfNotNull(e.second.firstOrNull()?.kind)) ?: all.size, i == sel,
                        (if (i == sel) Modifier.focusRequester(firstFocus) else Modifier).then(
                            if (isFloating && onMove != null) Modifier.onPreviewKeyEvent { k ->
                                // While floating every key belongs to the move: Up/Down move, OK puts it down, Left/Right do nothing
                                if (k.type != KeyEventType.KeyDown) return@onPreviewKeyEvent k.key != Key.Back
                                when (k.key) {
                                    Key.DirectionUp -> { movedName = e.first; onMove(e.first, -1); true }
                                    Key.DirectionDown -> { movedName = e.first; onMove(e.first, 1); true }
                                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { floating = null; true }
                                    Key.Back -> false
                                    else -> true
                                }
                            } else Modifier
                        ),
                        onFocus = { sel = i }, onRight = { focusPreview() },
                        onMenu = if ((onMove != null || privKind != null || onFav != null) && !isTopEntry(e.first)) ({ moveMenu = true }) else null,
                        floating = isFloating, fav = e.first in favs
                    ) { if (!isFloating) onPick(e.first, all, sortFor(e.first, sort)) }
                    // Issue 19: the menu stays open while moving step by step; the row (and with it the menu) follows the category.
                    // Provider categories also get "Privat machen" (T-028); genre lists have no private option.
                    val allMoves = if (onMove != null) listOf("Mit Hoch/Runter verschieben", "Nach oben verschieben", "Nach unten verschieben", "An den Anfang verschieben", "Ans Ende verschieben") else emptyList()
                    // T-224f (M6): "Move with Up/Down" needs the D-pad, so it is left out on touch (the other four entries do the job)
                    val moveKeep = LiveTouchLogic.menuIndices(allMoves.size, 0, isTouch())
                    val moves = moveKeep.map { allMoves[it] }
                    // Favorite first (long OK on a category, like in Live TV); the selection follows the row to the top
                    val favLabel = if (onFav == null) null else if (e.first in favs) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen"
                    val head = listOfNotNull(favLabel)
                    if (moveMenu) OptionPopup(
                        head + moves + listOfNotNull(privKind?.let { if (PrivateCats.isPrivate(it, e.first)) "Nicht mehr privat" else "Privat machen" }),
                        -1, { moveMenu = false }
                    ) { k0 ->
                        val k = k0 - head.size
                        if (k < 0) { moveMenu = false; movedName = e.first; onFav?.invoke(e.first) }
                        else if (k >= moves.size || onMove == null) { moveMenu = false; privKind?.let { privateToggle(ctx, it, e.first) } }
                        else {
                            movedName = e.first
                            when (moveKeep[k]) {
                                0 -> { moveMenu = false; floating = e.first }
                                1 -> onMove(e.first, -1)
                                2 -> onMove(e.first, 1)
                                3 -> { moveMenu = false; onMove(e.first, MOVE_TOP) }
                                else -> { moveMenu = false; onMove(e.first, MOVE_BOTTOM) }
                            }
                        }
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().padding(start = 24.dp).onFocusChanged { inPreview = it.hasFocus }) {
            // Grid: 2 rows with large covers (default 5 columns = 10 titles), columns adjustable in the "View" button
            val cols = if (General.perRow > 0) General.perRow.coerceIn(3, 7) else 5
            val gap = 14.dp
            val byWidth = (maxWidth - gap * (cols - 1)) / cols
            val posterW = minOf(byWidth, ((maxHeight - gap - 48.dp) / 2f) / 1.5f)
            if (cur != null) Box(Modifier.fillMaxSize()) {
                // T-266: unique keys (a title can be in a category twice); the index stays the focus position
                val prevKeys = remember(prev) { LazyKeysLogic.uniqueBy(prev) { it.id } }
                // R-11: keys keep the first visible title in place when titles arrive in front of it (portal prefetch, database
                // preview): go back to the first row when the first title changed and the focus is not in the grid
                val firstKeySeen = remember(cur?.first) { arrayOfNulls<String>(1) }
                val firstKey = prevKeys.firstOrNull()
                LaunchedEffect(firstKey) {
                    val before = firstKeySeen[0]
                    firstKeySeen[0] = firstKey
                    if (PreviewGridLogic.scrollToTop(before, firstKey, inPreview, restoreIdx)) previewState.requestScrollToItem(0)
                }
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(cols),
                    state = previewState,
                    contentPadding = PaddingValues(vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the title
                ) {
                    itemsIndexed(prev, key = { i, _ -> prevKeys[i] }, contentType = { _, _ -> "poster" }) { i, item ->
                        RowPosterCard(
                            item, posterW,
                            Modifier.onPreviewKeyEvent { ev ->
                                val code = ev.nativeKeyEvent.keyCode
                                if (ev.type == KeyEventType.KeyUp && HeldKeyLogic.isDpad(code)) { catGridHeld.release(code, android.os.SystemClock.uptimeMillis()); false }
                                else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp && i < cols) {
                                    runCatching { pillFocus.requestFocus() }; true
                                } else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && i % cols == 0 && ev.nativeKeyEvent.repeatCount == 0) {
                                    backToCategory(); true
                                }
                                // T-265: a held arrow in the grid is throttled after the actions above (Left back to the category stays as it was)
                                else if (ev.type == KeyEventType.KeyDown && HeldKeyLogic.isDpad(code)) catGridHeld.press(code, ev.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())
                                else false
                            }.onFocusChanged {
                                if (it.hasFocus) {
                                    focusedItem = item; onFocusItem(item)
                                    CatMemory.item[title + "|" + cur.first] = i
                                }
                            }
                                .then(if (i == restoreIdx && i != 0) Modifier.focusRequester(restoreReq) else Modifier)
                                .then(if (i == 0) Modifier.focusRequester(firstPreview) else Modifier),
                            overlay = if (i % cols >= cols / 2) 2 else 1
                        ) { CatMemory.restore[title] = true; onOpen(item) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatListRow(
    name: String, count: Int, selected: Boolean, modifier: Modifier,
    onFocus: () -> Unit, onRight: () -> Unit, onMenu: (() -> Unit)? = null, floating: Boolean = false, fav: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusS)
    Row(
        modifier.fillMaxWidth().clip(shape)
            .then(if (onMenu != null && !floating) Modifier.favKeys(onMenu) else Modifier)
            // Floating (being moved): lifted look, so it is clear that Up/Down now move the category
            .focusZoom { if (floating) 1.04f else 1f }
            .background(if (floating) Accent2.copy(alpha = 0.30f) else if (f) DS.Overlay4 else if (selected) DS.Overlay2 else Color.Transparent)
            .border(DS.Border, if (f || floating) Accent2 else Color.Transparent, shape)
            .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
            .onPreviewKeyEvent { k ->
                if (k.type == KeyEventType.KeyDown && k.key == Key.DirectionRight && k.nativeKeyEvent.repeatCount == 0) { onRight(); true } else false
            }
            .tapOrHold(onLong = onMenu?.takeIf { !floating }, onClick = onClick)   // T-224f (M6): long press = long OK / Menu on touch
            .touchTarget()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = if (isTopEntry(name)) Accent2 else Color.White, fontSize = 15.sp, fontWeight = if (selected || isTopEntry(name)) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (floating) AppIcon(AIcon.Sliders, Accent2, size = 16.dp)
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (fav) AppIcon(AIcon.Star, Accent2, size = 14.dp)
            Text("$count", color = Muted, fontSize = 15.sp)
        }
    }
}

@Composable
private fun TileMode(
    entries: List<Pair<String, List<Item>>>, sort: Int, firstFocus: FocusRequester, onPick: (String, List<Item>, Int) -> Unit,
    countOf: (String) -> Int? = { null }
) {
    // T-266: unique keys (a duplicate key would crash the grid); the index stays the focus position
    val tileKeys = remember(entries) { LazyKeysLogic.unique(entries.map { it.first }) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
        modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the tile
    ) {
        itemsIndexed(entries, key = { i, _ -> tileKeys[i] }, contentType = { _, _ -> "tile" }) { i, e ->
            CatTile(e.first, e.second, if (i == 0) Modifier.focusRequester(firstFocus) else Modifier, countOf(e.first)) { onPick(e.first, e.second, sortFor(e.first, sort)) }
        }
    }
}

/**
 * Category tile: background image from the newest title, in front a small fan of up to three covers,
 * name and count on the left. Without images a calm gradient in the accent color remains.
 */
@Composable
private fun CatTile(name: String, items: List<Item>, modifier: Modifier, count: Int? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.04f) else 1f, label = "tile")
    val shape = RoundedCornerShape(DS.RadiusL)
    val picks = remember(items) { (if (isTopEntry(name)) items.take(3) else items.takeLast(3).reversed()).filterNot { CatPlaceholder.isPlaceholder(it) } }
    // T-096: derived from the genre detection step, so a tile is recomposed only when its images really change
    // (before: every tile at every step, about every 96 titles)
    val posters by remember(picks) { derivedStateOf { Classifier.version; picks.mapNotNull { MetaRepo.cached(it)?.poster?.let { p -> cardPoster(p) } } } }
    val backdrop by remember(picks) { derivedStateOf { Classifier.version; picks.firstNotNullOfOrNull { MetaRepo.cached(it)?.backdrop } } }
    val tint = TILE_COLORS[(name.hashCode() and 0x7fffffff) % TILE_COLORS.size]
    Box(
        modifier.focusZoom { s }.fillMaxWidth().height(132.dp).focusGlow(f, shape).clip(shape)
            .background(Brush.linearGradient(listOf(tint, Surf)))
            .border(DS.FocusBorder, if (f) Accent2 else DS.Overlay1, shape)
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        if (backdrop != null) AsyncImage(backdrop, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.5f)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Surf.copy(alpha = .96f), Surf.copy(alpha = .55f), Color.Transparent))))
        Column(
            Modifier.fillMaxHeight().fillMaxWidth(0.62f).padding(start = 20.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, color = if (isTopEntry(name)) Accent2 else Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${count ?: items.size} Titel", color = Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        if (posters.isNotEmpty()) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(118.dp).height(100.dp)) {
                posters.indices.reversed().forEach { i ->
                    AsyncImage(
                        posters[i], null,
                        Modifier.align(Alignment.CenterEnd).offset(x = (-i * 26).dp).height(100.dp - (i * 10).dp).aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(DS.RadiusS)).border(1.dp, DS.Overlay3, RoundedCornerShape(DS.RadiusS)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

/** Explains why the automatic genres are empty (library too large) and what you can do. */
/** Search button of the Categories pill row (#225): a round pill with the search icon, same focus colours as the header search. */
@Composable
private fun SearchIconPill(onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusPillPercent)
    Box(
        Modifier.height(dpx(50)).width(dpx(70)).clip(shape)
            .background(if (f) DS.FocusFill else Color.Black.copy(alpha = 0.8f))
            .border(1.dp, if (f) DS.FocusFill else DS.GlassLine, shape)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MenuIcon(MenuLogic.SEARCH, if (f) DS.FocusInk else Tok.TextMid, Modifier.size(dpx(22)))
    }
}

@Composable
private fun AutoGenresOff() {
    val all = PlaylistStore.channels
    val n = remember(all) { all.count { it.kind != Kind.LIVE } }
    // Plain digits: the translated text is found by a pattern that reads digits, dots and commas only (not the space
    // some locales use as thousands separator), otherwise the German text stays
    val nf = java.text.NumberFormat.getIntegerInstance(java.util.Locale.GERMANY)
    val shape = RoundedCornerShape(DS.RadiusL)
    Column(
        Modifier.widthIn(max = 720.dp).clip(shape).background(Surf).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // T-291d: a database list above the limit has genres for the newest titles (T-291b/c); the page only waits for the first ones
        val bigDb = MetaRepo.enabled() && HomeDbLogic.genresFromDatabase(PlaylistStore.dbVodTotal, Classifier.MAX_TITLES)
        Text(if (bigDb) "Genres werden erkannt" else "Automatische Genres sind für diese Auswahl ausgeschaltet", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (bigDb) Text(
            "Deine Bibliothek hat " + nf.format(PlaylistStore.dbVodTotal ?: n) + " Filme und Serien. Bei so großen Bibliotheken erkennt die App Genres zuerst für die neuesten Titel und deine eigenen Titel (rund " +
                nf.format(ClassifierLogic.GENRE_TARGET) + "). Das läuft im Hintergrund, die Genres erscheinen nach und nach.",
            color = Muted, fontSize = 15.sp, lineHeight = 21.sp
        )
        else if (!MetaRepo.enabled()) Text("Automatische Genres brauchen einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).", color = Muted, fontSize = 15.sp, lineHeight = 21.sp)
        else Text(
            "Deine Bibliothek hat " + nf.format(n) + " Filme und Serien – die Grenze für automatische Genres liegt bei " + nf.format(Classifier.MAX_TITLES) +
                ". Blende in Einstellungen > Playlists > „Sprachen der Inhalte“ die Sprachen aus, die du nicht brauchst. Danach werden die Genres im Hintergrund erkannt.",
            color = Muted, fontSize = 15.sp, lineHeight = 21.sp
        )
    }
}
