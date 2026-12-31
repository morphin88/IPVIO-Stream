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
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    val dbKind: Kind? = null,
    /** T-276f: the categories are [ipvio] and nothing else (Anime hub): no other source to choose, no provider category behind a name. */
    val fixed: Boolean = false,
    /** T-659: the playlist choice and shown playlists this request was built from; null = built without them (hubs). */
    val builtFor: CatStamp? = null,
    /** T-732: the genres, collections and list this request shows; null = it is not built again (hubs). */
    val made: CatContent? = null
)

/**
 * T-108e (E16): stands for a category in the database mode when none of its titles is in memory: it carries the kind and the
 * category name, so opening the category reads it from the database. Never shown as a card ([isPlaceholder]).
 */
object CatPlaceholder {
    fun of(kind: Kind, name: String) = Item("\u0000cat|$name", kind, "", null, "", null, name)
    fun isPlaceholder(i: Item) = i.id.startsWith("\u0000")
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

/** T-507: sorted posters of the last categories shown beside the list (value: info state, posters); emptied by [ScreenCaches]. */
internal object CatPreviewCache {
    val v = LastResults<Pair<Int, List<Item>>>(max = 24)
}

/** T-507: a sort pill that names what it sorts ("Categories: A–Z", "Titles: Year"). [name] is a German key, [value] and [options] too. */
@Composable
private fun NamedSortPill(name: String, value: String, options: List<String>, selected: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterPill(Lang.tr(name) + ": " + Lang.tr(value), false, modifier, FIcon.Sort, caret = true, raw = true) { open = true }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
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

    /** T-369 (#430): sort of the titles in the categories, see [CatSortLogic]. New key `cat_sort`; not stored = [CatSortLogic.NOT_SET]. */
    var titleSort by mutableIntStateOf(CatSortLogic.NOT_SET)
    private var sortInited = false
    fun initSort(c: Context) {
        if (sortInited) return
        sortInited = true
        val p = Profiles.sp(c, "ipvio_cat")
        titleSort = p.getInt("cat_sort", CatSortLogic.NOT_SET)
        ownSorts.clear()
        ownSorts.putAll(CatSortLogic.decodeOwn(p.getString("cat_sort_own", null)))
    }

    /** T-637: categories with an own title sort ([CatSortLogic.ownKey] to sort). New key `cat_sort_own`. */
    private val ownSorts = mutableStateMapOf<String, Int>()
    fun ownSort(scope: String, name: String): Int? = ownSorts[CatSortLogic.ownKey(scope, name)]

    /** [v] null = back to the default. */
    fun setOwnSort(c: Context, scope: String, name: String, v: Int?) {
        val k = CatSortLogic.ownKey(scope, name)
        if (v == null) ownSorts.remove(k) else ownSorts[k] = v
        Profiles.sp(c, "ipvio_cat").edit().putString("cat_sort_own", CatSortLogic.encodeOwn(ownSorts)).apply()
    }

    fun clearOwnSorts(c: Context) {
        ownSorts.clear()
        Profiles.sp(c, "ipvio_cat").edit().remove("cat_sort_own").apply()
    }

    /** The sort the category [name] of [scope] opens with. */
    fun sortOf(scope: String, name: String): Int = CatSortLogic.forCategory(
        ownSort(scope, name), titleSort, AppSettings.browseSort, SORTS.size, scope.startsWith(CatOrder.SERIES))
    fun setTitleSort(c: Context, v: Int) {
        titleSort = v
        Profiles.sp(c, "ipvio_cat").edit().putInt("cat_sort", v).apply()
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
    onBack: () -> Unit, onGoTab: (Int) -> Unit,
    /** T-659: a new request for this page; the caller keeps it, so it is still there after leaving the page and coming back. */
    onRebuilt: (CatReq) -> Unit
) {
    val ctx = LocalContext.current
    CatPrefs.init(ctx)
    CatPrefs.initSort(ctx)
    // T-098: playlist selection on this page (same selection as the movies/series home screen). A change rebuilds the
    // categories for the selected playlists; until then the page keeps showing the previous ones.
    val section = when (start.area) { CatOrder.MOVIE -> 1; CatOrder.SERIES -> 2; else -> 0 }
    val req = start
    val areaVer = AreaSource.version
    val srcNames = PlaylistStore.sourceNames
    // T-659: compared with what the request was built from, not with what was there when the page opened: the page is left for a
    // title or the player and opened again with the same request
    LaunchedEffect(start, areaVer, srcNames) {
        if (section != 0 && CatRebuildLogic.stale(start.builtFor, areaVer, srcNames)) runCatching { onRebuilt(catReqFor(ctx, section)) }
    }
    var mode by remember { mutableIntStateOf(if (req.fixed || (AppSettings.ipvioFilter && req.ipvio.isNotEmpty())) 0 else 1) }
    // T-732: genres recognised, collections loaded or a playlist reloaded while the page is open: it is built again by itself, in a
    // moment without keys and never while the cursor is on a poster. Before, it kept what was there when it opened.
    val inPosters = remember { booleanArrayOf(false) }
    val latest by rememberUpdatedState(start)
    LaunchedEffect(section) {
        if (section == 0) return@LaunchedEffect
        var last = 0L
        while (true) {
            snapshotFlow { CatRebuildLogic.outdated(latest.made, catContent(), auto = mode == 0) }.first { it }
            fun first() = mode == 0 && latest.ipvio.isEmpty()
            fun calm() = Calm.isCalm(CatRebuildLogic.quietMs(first()))
            while (!CatRebuildLogic.mayRebuild(first(), if (last == 0L) null else android.os.SystemClock.uptimeMillis() - last, calm(), PlaylistStore.loading || inPosters[0])) delay(1_000)
            last = android.os.SystemClock.uptimeMillis()
            val next = try { catReqFor(ctx, section) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { continue }
            while (!calm() || inPosters[0]) delay(500)   // a key was pressed while it was built
            if (CatRebuildLogic.stale(next.builtFor, AreaSource.version, PlaylistStore.sourceNames)) continue   // another playlist choice meanwhile
            onRebuilt(next)
            withTimeoutOrNull(2_000) { snapshotFlow { latest }.first { it === next } }
        }
    }
    var az by remember { mutableStateOf(false) }
    val area = req.area
    if (area != null) { CatOrder.init(ctx); VodCatFavs.init(ctx) }
    // Saved sorting (Standard / A–Z / own order) only for provider categories; auto genres keep the simple A–Z switch
    val saved = area != null && mode == 1
    val sideFocus = remember { FocusRequester() }
    val pillFocus = remember { FocusRequester() }
    // T-507: the title sort stands above the posters; a low screen (phone on its side) has no room, there it is in the quick settings
    val titleFocus = remember { FocusRequester() }
    val titleAbove = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 500
    val firstFocus = ContentFocus.req
    var inPills by remember { mutableStateOf(false) }
    var inSidebar by remember { mutableStateOf(false) }
    // T-224f (M5): on touch there is no focus to move to the "Source" pill, so Back leaves at once
    BackHandler(enabled = !inPills && !isTouch()) { runCatching { pillFocus.requestFocus() } }
    BackHandler(enabled = inPills || isTouch()) { onBack() }
    // #96: an open folder ("FR ›") — back leaves the folder first
    // T-329: a title opened from a subgroup leaves this page; on the way back the same subgroup opens again
    // T-360 (#433): also when a subgroup of the folder was opened as a list (the flag is used once)
    var folder by remember {
        mutableStateOf(CatFolderMemoryLogic.folderToRestore(
            req.title, CatMemory.folder[req.title], CatMemory.restore,
            CatFolderCache.v.get(req.provider) { folderViewOf(req.provider) }.first.map { it.prefix },
            picked = CatMemory.pickedInFolder.remove(req.title) == true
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
        } else {
            // T-360 (#433): Back from this list reopens the folder it was picked in
            if (mode == 1 && folder != null) CatMemory.pickedInFolder[req.title] = true
            onPick(name, items, s, if (mode == 0 && !req.fixed && name != "Sonstige" && req.ipvio.containsKey(name)) name else null) }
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
    // T-637: equal names of movies, series, automatic genres and hubs keep their own sort
    val sortScope = CatSortLogic.scope(area, mode == 0, req.title)
    BrowseSiblings.scope = sortScope
    val restoring = remember { CatMemory.restore[req.title] == true || (folder != null && CatMemory.restore[CatFolderMemoryLogic.listTitle(req.title, folder!!)] == true) }
    var bgItem by remember { mutableStateOf<Item?>(null) }
    // T-396: as soon as the first row is laid out (before: one try, which failed when the list took longer than the first frame)
    LaunchedEffect(Unit) { if (!restoring) focusSoon(FocusSwapLogic.MIN_WAIT_MS) { runCatching { (if (req.fixed && req.ipvio.isEmpty()) pillFocus else firstFocus).requestFocus() }.getOrDefault(false) } }

    Box(Modifier.fillMaxSize().background(Bg)) {
        FocusParkAnchor(park)   // T-230: size 0, stays while the rows are swapped
        if (CatPrefs.listView && !DevicePerf.reduceVisuals) {   // weak device: plain page
            bgItem?.let { MetaRepo.cached(it)?.backdrop }?.let {
                AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.25f)
            }
            Box(Modifier.fillMaxSize().background(sideGradient(0f to Bg.copy(alpha = .97f), 1f to Bg.copy(alpha = .6f))))
        }
        Column(Modifier.fillMaxSize().sidebarPad().padding(horizontal = if (Design.narrow) 16.dp else 32.dp, vertical = DS.PageY)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Typeset: page title 38 sp, the same size as the Settings titles (was 28 sp)
                Text(req.title, color = Color.White, fontSize = if (Design.narrow) 26.sp else 38.sp, fontWeight = FontWeight.ExtraBold)
                // In an open folder the heading names it: "Movies · Categories · ES"
                if (openFolder != null) {
                    Text("  ·  ", color = Muted, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    Text(openFolder.prefix, color = Accent2, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                }
                // T-375: the number of categories stands next to the title (it was at the end of the pill row and was squeezed when the search field opened)
                Text("  ${shown.size}", color = Muted, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, raw = true, modifier = Modifier.padding(start = 6.dp, top = 8.dp))
                Spacer(Modifier.weight(1f))
                // The same hint as in Live TV: how to reach the menu of a category (favorite, move, private)
                if (!Design.narrow && CatPrefs.listView && area != null && !(mode == 0 && req.ipvio.isEmpty())) Column(horizontalAlignment = Alignment.End) {
                    Text(if (isTouch()) "Kategorie lange berühren = Favorit" else "OK halten = Kategorie als Favorit", color = Muted, fontSize = 15.sp)   // T-224f: touch wording
                    // T-375: the quick menu of a title (T-366) is not found by itself
                    Text(if (isTouch()) "Titel lange berühren = Schnellmenü" else "Menütaste oder OK halten auf einem Titel = Schnellmenü", color = Muted, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.zIndex(1f).onFocusChanged { inPills = it.hasFocus }) {   // zIndex: the name of the quick settings button lies over the list
                // T-224f (M8): on touch the pill row scrolls sideways, so the last pills are not cut off
                // T-507: on TV pills that do not fit (large text, long language) go to a second line instead of being squeezed
                PillRow {
                    // Search (#225, T-336): the first pill is wide and reads "Categories" (translated); OK turns it into the input field in place
                    if (searching) {
                        Field(query, { query = it.take(60) }, "Kategorien", Modifier.width(catSearchWidth()), autoOpen = true, height = catSearchHeight(), phone = PhoneKeyboardLogic.Mode.SHARED,
                            leading = { MenuIcon(MenuLogic.SEARCH, Tok.TextMid, Modifier.size(18.dp)) }, textSize = spx(16), padStart = CAT_SEARCH_PAD)
                    } else {
                        SearchIconPill { searching = true }
                    }
                    // Provider categories first; the choice is saved (same setting as "Automatic genres")
                    val modes = listOf("Anbieter-Kategorien", "Auto-Genres")
                    val sel = if (mode == 0) 1 else 0
                    // Polish: the switch picks the source of the categories, so it is called "Quelle" (was "Filter")
                    if (!req.fixed) DropdownPill("Quelle", modes[sel], modes, sel, modifier = Modifier.focusRequester(pillFocus), icon = FIcon.Genre) {
                        mode = if (it == 1) 0 else 1
                        folder = null
                        AppSettings.set(ctx, mode == 0)
                    }
                    if (saved && area != null) {
                        val sorts = listOf("Standard", "A–Z", "Eigene Reihenfolge")
                        val si = CatOrder.mode(area).coerceIn(0, 2)
                        NamedSortPill("Kategorien", sorts[si], sorts, si) { CatOrder.setMode(ctx, area, it) }
                    } else {
                        val sorts = listOf("Standard", "A–Z")
                        // Without the "Source" pill this one is where Back and Up from the grid go
                        NamedSortPill("Kategorien", sorts[if (az) 1 else 0], sorts, if (az) 1 else 0,
                            modifier = if (req.fixed) Modifier.focusRequester(pillFocus) else Modifier) { az = it == 1 }
                    }
                    // T-375: "View" and "Columns" are only in the quick settings (panel after the pills)
                    // T-098: which playlists the categories come from (checkbox per playlist, as on the home screen)
                    if (section != 0 && PlaylistStore.lists.size > 1) SectionPlaylistPill(section)
                    // T-369, T-387: quick settings of the categories (the shared panel)
                    QuickSettings { close, leave -> CatQuickSettings(
                        series = area == CatOrder.SERIES, area = area, provider = saved, az = az, onAz = { az = it },
                        mode = mode, onSource = { mode = if (it == 1) 0 else 1; folder = null; AppSettings.set(ctx, mode == 0) },
                        source = !req.fixed, onClose = close, onAll = { leave(); SettingsNav.openPage = QuickPanelLogic.PAGE_VIEW; onGoTab(MenuLogic.SETTINGS) }
                    ) }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (req.fixed && req.ipvio.isEmpty()) Text(SmartCatTexts.minHint(SmartCatLogic.MIN_TITLES), color = Muted, fontSize = 18.sp)
            else if (mode == 0 && req.ipvio.isEmpty()) AutoGenresOff()
            else {
                if (mode == 0 && Classifier.running) Text("Genres werden gerade im Hintergrund erkannt. Die Kategorien erscheinen nach und nach.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
                // T-369 (#430), T-637: each category's own sort, else the default; auto genres and provider categories alike
                val sortOf: (String) -> Int = { CatPrefs.sortOf(sortScope, it) }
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
                // A folder row is no category of the database: its posters come from the titles in memory
                val dbKindOf: (String) -> Kind? = { name -> dbKind.takeIf { !folderByLabel.containsKey(name) } }
                // key(title): another folder is another list, so the selection and the scroll position start again
                if (searching && query.isNotBlank() && shown.isEmpty()) Text("Keine Kategorie gefunden", color = Muted, fontSize = 18.sp)
                else if (CatPrefs.listView) key(title, query) {
                    ListMode(title, shown, sortScope, firstFocus, pillFocus, pickOrOpen, onOpen, onMove, mode == 1, countOf,
                        dbKindOf, favSet, if (area == null) null else ({ n: String -> VodCatFavs.toggle(ctx, area, n) }), stalker = !req.fixed,
                        titleFocus = titleFocus, titleAbove = titleAbove, series = area == CatOrder.SERIES, made = start.made, onGrid = { inPosters[0] = it }) { bgItem = it }
                }
                else TileMode(shown, sortOf, firstFocus, pickOrOpen, countOf, start.made)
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
    /** T-360 (#433): page titles whose open folder had one of its subgroups opened as a list; read once on the way back. */
    val pickedInFolder = HashMap<String, Boolean>()

    fun reset() {
        folder.clear()
        pickedInFolder.clear()
        sel.clear()
        selName.clear()
        item.clear()
        restore.clear()
    }
}

@Composable
private fun ListMode(
    title: String, entries: List<Pair<String, List<Item>>>, sortScope: String, firstFocus: FocusRequester, pillFocus: FocusRequester,
    onPick: (String, List<Item>, Int) -> Unit, onOpen: (Item) -> Unit,
    onMove: ((String, Int) -> Unit)?, provider: Boolean,
    countOf: (String) -> Int? = { null }, dbKindOf: (String) -> Kind? = { null },
    favs: Set<String> = emptySet(), onFav: ((String) -> Unit)? = null,
    /** T-276f: false = a category is not a provider category, so nothing is loaded from a Stalker portal under its name. */
    stalker: Boolean = true,
    titleFocus: FocusRequester, titleAbove: Boolean, series: Boolean,
    /** T-732: changes when the page was built again; [onGrid] tells whether the cursor is on a poster. */
    made: CatContent?, onGrid: (Boolean) -> Unit,
    onFocusItem: (Item) -> Unit
) {
    val scope = rememberCoroutineScope()
    // #65: restore the category by its name first; the index is only the fallback (rows can move or change)
    val byName = CatMemory.selName[title]?.let { n -> entries.indexOfFirst { it.first == n } }?.takeIf { it >= 0 }
    var sel by remember { mutableIntStateOf(byName ?: (CatMemory.sel[title] ?: 0).coerceIn(0, maxOf(entries.lastIndex, 0))) }
    // T-732: after a rebuild the selection stays on its category, wherever that stands now (in the same frame, before [sel] is read)
    val seen = remember { arrayOf<Any?>(made, null) }
    val onRow = remember { arrayOfNulls<String>(1) }   // the category row with the cursor
    val lostRow = remember { booleanArrayOf(false) }
    if (seen[0] != made) {
        seen[0] = made
        val names = entries.map { it.first }
        lostRow[0] = onRow[0] != null && onRow[0] !in names
        sel = CatRebuildLogic.follow(names, seen[1] as String?, sel)
    }
    seen[1] = entries.getOrNull(sel)?.first
    var inPreview by remember { mutableStateOf(false) }
    var inGrid by remember { mutableStateOf(false) }
    var pendingPreview by remember { mutableStateOf(false) }
    var focusedItem by remember { mutableStateOf<Item?>(null) }
    val cur = entries.getOrNull(sel)
    // T-637: the sort of the shown category, for its posters
    val sort = CatPrefs.sortOf(sortScope, cur?.first.orEmpty())
    val firstPreview = remember { FocusRequester() }
    val restoreReq = remember { FocusRequester() }
    val restoreIdx = remember {
        if (CatMemory.restore.remove(title) == true) CatMemory.item[title + "|" + (entries.getOrNull(sel)?.first ?: "")] else null
    }
    val catState = rememberLazyListState(maxOf(sel - 3, 0))
    val previewState = remember(cur?.first) { androidx.compose.foundation.lazy.grid.LazyGridState() }
    // Stalker portal: titles of the category loaded on demand belong to it (see [StalkerMore])
    val more = cur?.takeIf { stalker }?.let { StalkerMore.added[it.first] }
    val ctx = LocalContext.current
    // T-076: the same film from several entries (e.g. German and English title) is shown once
    val unique = { l: List<Item> -> TopRatedLogic.collapse(l, { it.tmdb }, { MetaRepo.cached(it)?.tmdbId ?: 0 }, { it.kind == Kind.SERIES }) }
    // T-507: top entries keep their own order (sortFor); every other category is sorted like the opened one
    val top = cur != null && isTopEntry(cur.first)
    val prefs = LangVersions.pref()
    val extra = listOf(cur?.first, sort, System.identityHashCode(more), prefs)
    val cached = remember(cur?.first, cur?.second, more, sort) {
        cur?.takeIf { !top }?.let { c -> CatPreviewCache.v.peek(c.second, extra) }
            ?.takeIf { CatPreviewLogic.usable(it.first, Classifier.version, sort, restoreIdx != null) }?.second
    }
    // Sorted off the main thread, with its category name: posters of another category are never shown
    val built by produceState<Pair<String, List<Item>>?>(null, cur?.first, cur?.second, more, sort) {
        val c = cur ?: return@produceState
        if (top || cached != null) return@produceState
        if (value != null && value?.first != c.first) kotlinx.coroutines.delay(CatPreviewLogic.WAIT_MS)
        val ver = Classifier.version
        val all = if (stalker) StalkerMore.withAdded(c.first, c.second) else c.second
        val out = categoryPreview(ctx, c.first, all, sort, dbKindOf(c.first), more.orEmpty(), unique)
        CatPreviewCache.v.put(c.second, extra, ver to out)
        value = c.first to out
    }
    // T-605: filtered inside remember, so the cards get the same list until something changes
    val prev = remember(cur?.first, cur?.second, cached, built) {
        val c = cur
        val l = if (c == null) emptyList<Item>()
        else if (top) unique(c.second).take(CatPreviewLogic.MAX)
        else cached ?: built?.takeIf { it.first == c.first }?.second.orEmpty()
        l.filterNot { CatPlaceholder.isPlaceholder(it) }
    }
    // Stayed on the category briefly: fetch the next portion from the portal (not while scrolling quickly)
    LaunchedEffect(cur?.first) {
        val c = cur ?: return@LaunchedEffect
        if (!stalker || isTopEntry(c.first)) return@LaunchedEffect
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
    // T-732: rows came in above the selection: keep it in view. The row under the cursor is gone: the cursor goes to the row in its place.
    val firstMade = remember { made }
    LaunchedEffect(made) {
        if (made == firstMade) return@LaunchedEffect
        withFrameNanos { }
        if (catState.layoutInfo.visibleItemsInfo.none { it.index == sel }) catState.scrollToItem(maxOf(sel - 3, 0))
        if (lostRow[0]) { lostRow[0] = false; focusSoon(FocusSwapLogic.MIN_WAIT_MS) { runCatching { firstFocus.requestFocus() }.getOrDefault(false) } }
    }
    // Issue 19: "Move with Up/Down" lets the category float: Up/Down move it, OK or Back puts it down
    var floating by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = floating != null) { floating = null }
    BackHandler(enabled = inPreview) { runCatching { firstFocus.requestFocus() } }
    LaunchedEffect(cur?.first, prev.firstOrNull()?.id) {
        if (inGrid) return@LaunchedEffect
        focusedItem = prev.firstOrNull()
        focusedItem?.let(onFocusItem)
    }
    // T-507: another title sort starts the posters at the top again (the cursor is on a pill, not in the grid)
    // T-637: per category; moving to a category with another sort is no new choice
    val sortSeen = remember(cur?.first) { intArrayOf(sort) }
    LaunchedEffect(sort) {
        if (sortSeen[0] == sort) return@LaunchedEffect
        sortSeen[0] = sort
        previewState.requestScrollToItem(0)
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
    val postersReady by rememberUpdatedState(prev.isNotEmpty())
    fun focusPreview() {
        val at = sel
        scope.launch {
            // T-507: the posters of a category just reached may still be sorted: wait for them, unless the cursor moves on
            var waited = 0
            while (!postersReady && waited < 2_000 && sel == at) { kotlinx.coroutines.delay(30); waited += 30 }
            if (sel != at) return@launch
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
        LazyColumn(Modifier.returnLevel().width(if (Design.narrow) 150.dp else 250.dp).fillMaxHeight(), state = catState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            itemsIndexed(entries, key = { i, e -> rowKeys.getOrElse(i) { e.first + "#" + i } }, contentType = { _, _ -> "cat" }) { i, e ->
                var moveMenu by remember { mutableStateOf(false) }
                // T-605: the titles loaded later are merged in and the portal total is read only when one of them changes
                val more = if (stalker && !isTopEntry(e.first)) StalkerMore.added[e.first] else null
                val all = remember(IdentityKey(e.second), more) { if (more == null) e.second else StalkerMore.withAdded(e.first, e.second) }
                val portal = if (stalker) rememberPortalTotal(e.first, e.second.firstOrNull()?.kind) else null
                val isFloating = floating == e.first
                val privKind = if (provider && !isTopEntry(e.first)) e.second.firstOrNull()?.kind else null
                Box {
                    CatListRow(
                        e.first, if (!stalker) all.size else CatStalkerLogic.count(countOf(e.first), portal, StalkerMore.added[e.first]?.size ?: 0, all.size), i == sel,
                        (if (i == sel) Modifier.focusRequester(firstFocus) else Modifier).onFocusChanged {
                            if (it.hasFocus) onRow[0] = e.first else if (onRow[0] == e.first) onRow[0] = null
                        }.then(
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
                    ) { if (!isFloating) onPick(e.first, all, sortFor(e.first, CatPrefs.sortOf(sortScope, e.first))) }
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
        Column(Modifier.weight(1f).fillMaxHeight().padding(start = if (Design.narrow) 12.dp else 24.dp).onFocusChanged { inPreview = it.hasFocus }) {
        // T-507: the sort of the posters, right above them. Its place stays on the top entries, so the grid does not jump.
        if (titleAbove) Box(Modifier.padding(top = 2.dp).heightIn(min = touchHeight(dpx(42)))) {
            // T-637: this button sorts the shown category only; the default is set in the quick settings
            if (!top && cur != null) ownSortChoices(sortScope, cur.first, series).let { t ->
                NamedSortPill("Diese Kategorie", t.current, t.options, t.selected, Modifier.focusRequester(titleFocus).onPreviewKeyEvent { k ->
                    if (k.type != KeyEventType.KeyDown) false else when (k.key) {
                        Key.DirectionLeft -> { backToCategory(); true }
                        Key.DirectionDown -> { focusPreview(); true }
                        Key.DirectionUp -> { runCatching { pillFocus.requestFocus() }; true }
                        else -> false
                    }
                }) { t.pick(ctx, it) }
            }
        }
        val gridTop = if (titleAbove) 8.dp else 24.dp
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().onFocusChanged { inGrid = it.hasFocus; onGrid(it.hasFocus) }) {
            // Grid: 2 rows with large covers (default 5 columns = 10 titles), columns adjustable in the "View" button
            val cols = cardCols(if (General.perRow > 0) General.perRow.coerceIn(3, 7) else 5)
            val gap = 14.dp
            val byWidth = (maxWidth - gap * (cols - 1)) / cols
            val posterW = minOf(byWidth, ((maxHeight - gap - gridTop - 24.dp) / 2f) / 1.5f)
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
                    if (PreviewGridLogic.scrollToTop(before, firstKey, inGrid, restoreIdx)) previewState.requestScrollToItem(0)
                }
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(cols),
                    state = previewState,
                    contentPadding = PaddingValues(top = gridTop, bottom = 24.dp),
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
                                    // T-507: first to the title sort above the posters, when there is one
                                    if (!titleAbove || top || !runCatching { titleFocus.requestFocus() }.getOrDefault(false)) runCatching { pillFocus.requestFocus() }
                                    true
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
                            overlay = if (i % cols >= cols / 2) 2 else 1, quick = true
                        ) { CatMemory.restore[title] = true; onOpen(item) }
                    }
                }
            }
        }
        }
    }
}

/** The pills above the lists: one scrolling line on touch, on TV further lines when they do not fit. */
@Composable
private fun PillRow(content: @Composable () -> Unit) {
    if (isTouch()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { content() }
    else androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun CatListRow(
    name: String, count: Int, selected: Boolean, modifier: Modifier,
    onFocus: () -> Unit, onRight: () -> Unit, onMenu: (() -> Unit)? = null, floating: Boolean = false, fav: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (!floating) keyCategoryInk(f, selected) else Color.White
    FocusInkScope(f && !floating) {
        Row(
            modifier.fillMaxWidth().clip(shape)
                .then(if (onMenu != null && !floating) Modifier.favKeys(onMenu) else Modifier)
                // Floating (being moved): lifted look, so it is clear that Up/Down now move the category
                .focusZoom { if (floating) 1.04f else 1f }
                .background(if (floating) Accent2.copy(alpha = 0.30f) else focusFill(f))
                .focusOutline(f && !floating, shape)
                .border(DS.Border, if (floating) Accent2 else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .onPreviewKeyEvent { k ->
                    if (k.type == KeyEventType.KeyDown && k.key == Key.DirectionRight && k.nativeKeyEvent.repeatCount == 0) { onRight(); true } else false
                }
                .tapOrHold(onLong = onMenu?.takeIf { !floating }, onClick = onClick)   // T-224f (M6): long press = long OK / Menu on touch
                .touchTarget()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, color = if (isTopEntry(name) && !f) Accent2 else ink, fontSize = 15.sp, fontWeight = if (selected || isTopEntry(name)) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (floating) AppIcon(AIcon.Sliders, Accent2, size = 16.dp)
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (fav) AppIcon(AIcon.Star, if (f) Color.White else Accent2, size = 14.dp)
                Text("$count", color = if (f || selected) ink else Muted, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun TileMode(
    entries: List<Pair<String, List<Item>>>, sortOf: (String) -> Int, firstFocus: FocusRequester, onPick: (String, List<Item>, Int) -> Unit,
    countOf: (String) -> Int? = { null }, made: CatContent? = null
) {
    // T-732: the page was built again: the tile with the cursor stays in view; when it is gone, the first tile gets the cursor
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val onTile = remember { arrayOfNulls<String>(1) }
    val firstMade = remember { made }
    val heldTile = remember(made) { onTile[0] }
    LaunchedEffect(made) {
        if (made == firstMade || heldTile == null) return@LaunchedEffect
        withFrameNanos { }
        val at = entries.indexOfFirst { it.first == heldTile }
        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == at }) gridState.scrollToItem(maxOf(at, 0))
        if (at < 0) focusSoon(FocusSwapLogic.MIN_WAIT_MS) { runCatching { firstFocus.requestFocus() }.getOrDefault(false) }
    }
    // T-266: unique keys (a duplicate key would crash the grid); the index stays the focus position
    val tileKeys = remember(entries) { LazyKeysLogic.unique(entries.map { it.first }) }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(if (Design.narrow) 1 else 3),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
        modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the tile
    ) {
        itemsIndexed(entries, key = { i, _ -> tileKeys[i] }, contentType = { _, _ -> "tile" }) { i, e ->
            // T-358: database mode with a Stalker portal: the database count holds only the first portal page
            val count = countOf(e.first)?.let { CatStalkerLogic.count(it, rememberPortalTotal(e.first, e.second.firstOrNull()?.kind), StalkerMore.added[e.first]?.size ?: 0, it) }
            CatTile(e.first, e.second, (if (i == 0) Modifier.focusRequester(firstFocus) else Modifier).onFocusChanged {
                if (it.hasFocus) onTile[0] = e.first else if (onTile[0] == e.first) onTile[0] = null
            }, count) { onPick(e.first, e.second, sortFor(e.first, sortOf(e.first))) }
        }
    }
}

/** T-605: [StalkerMore.total] takes a lock and walks all open portal categories: asked again only after a change. */
@Composable
private fun rememberPortalTotal(group: String, kind: Kind?): Int? {
    val ctx = LocalContext.current
    return remember(group, kind, PlaylistStore.shownUrl, StalkerMore.changes) { StalkerMore.total(ctx, group, setOfNotNull(kind)) }
}

/**
 * Category tile: background image from the newest title, in front a small fan of up to three covers,
 * name and count on the left. Without images a calm gradient in the accent color remains.
 */
@Composable
private fun CatTile(name: String, items: List<Item>, modifier: Modifier, count: Int? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.04f) else 1f, label = "tile")
    val shape = RoundedCornerShape(DS.RadiusKey)
    val picks = remember(items) { (if (isTopEntry(name)) items.take(3) else items.takeLast(3).reversed()).filterNot { CatPlaceholder.isPlaceholder(it) } }
    // T-096: derived from the genre detection step, so a tile is recomposed only when its images really change
    // (before: every tile at every step, about every 96 titles)
    val posters by remember(picks) { derivedStateOf { Classifier.version; picks.mapNotNull { MetaRepo.cached(it)?.poster?.let { p -> cardPoster(p) } } } }
    val backdrop by remember(picks) { derivedStateOf { Classifier.version; picks.firstNotNullOfOrNull { MetaRepo.cached(it)?.backdrop } } }
    val tint = TILE_COLORS[(name.hashCode() and 0x7fffffff) % TILE_COLORS.size]
    FocusInkScope(f) {
        Box(
            modifier.focusZoom { s }.fillMaxWidth().height(132.dp)
                .then(
                    Modifier.keyClip(shape) { f }.background(keySurface(f)).focusOutline(f, shape).keyEdge()
                )
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
        ) {
            Column(
                Modifier.fillMaxHeight().fillMaxWidth(0.62f).padding(start = 20.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(name, color = if (isTopEntry(name) && !f) Accent2 else Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${count ?: items.size} Titel", color = if (f) Color.White else Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            if (posters.isNotEmpty()) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(118.dp).height(100.dp)) {
                    posters.indices.reversed().forEach { i ->
                        AsyncImage(
                            posters[i], null,
                            Modifier.align(Alignment.CenterEnd).offset(x = (-i * 26).dp).height(100.dp - (i * 10).dp).aspectRatio(2f / 3f)
                                .then(
                                    Modifier.clip(RoundedCornerShape(DS.RadiusCard))
                                ),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

/** Explains why the automatic genres are empty (library too large) and what you can do. */
/**
 * T-400: the search button of the category page and the field it turns into share one size, so nothing moves when the search
 * opens. Icon and text also stay where they are ([CAT_SEARCH_PAD], 18 dp icon, 12 dp gap, as in [Field]).
 */
@Composable
private fun catSearchHeight() = if (isTouch()) touchMin() else dpx(42)

@Composable
private fun catSearchWidth() = maxOf(dpx(300), if (isTouch()) touchDp(190) else 190.dp)

private val CAT_SEARCH_PAD = 12.dp

/** Search button of the Categories pill row (#225): a wide pill with the search icon and the text "Categories", same focus colours as the header search. */
@Composable
private fun SearchIconPill(onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Box(
            Modifier.height(catSearchHeight()).width(catSearchWidth()).clip(shape)
                .background(focusFill(f, KeyWell)).focusOutline(f, shape)
                .border(1.dp, if (f) focus.line else DS.FieldEdge, shape)
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .clickable(onClick = onClick)
                .padding(horizontal = CAT_SEARCH_PAD),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MenuIcon(MenuLogic.SEARCH, if (f) focus.text else Tok.TextMid, Modifier.size(18.dp))
                Text("Kategorien", color = if (f) focus.text else Tok.TextMid, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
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
