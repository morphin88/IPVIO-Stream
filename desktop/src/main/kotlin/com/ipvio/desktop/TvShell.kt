package com.ipvio.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import com.ipvio.stream.AIcon
import com.ipvio.stream.General
import com.ipvio.stream.dayLabel
import com.ipvio.stream.BillboardBackdrop
import com.ipvio.stream.BillboardInfo
import com.ipvio.stream.CARD_POSTER
import com.ipvio.stream.CardRow
import com.ipvio.stream.Config
import com.ipvio.stream.HeroButton
import com.ipvio.stream.LocalCardGrid
import com.ipvio.stream.QuickTile
import com.ipvio.stream.QuickTiles
import com.ipvio.stream.RowStates
import com.ipvio.stream.cardGrid
import kotlinx.coroutines.delay
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.animateScrollBy
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipvio.stream.AppSettings
import com.ipvio.stream.Bg
import com.ipvio.stream.Design
import com.ipvio.stream.HeaderBar
import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import com.ipvio.stream.Library
import com.ipvio.stream.LiveCard
import com.ipvio.stream.MenuLogic
import com.ipvio.stream.PosterCard
import com.ipvio.stream.QualityStore
import com.ipvio.stream.SectionHeader
import com.ipvio.stream.Sidebar
import com.ipvio.stream.MenuIcon
import com.ipvio.stream.spx
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import com.ipvio.stream.dpx

/** The areas of the TV app's menu that the desktop app shows so far (ids from [MenuLogic]). */
private val SHOWN = listOf(MenuLogic.HOME, 3, 1, 2, MenuLogic.SETTINGS)

/** What the shell remembers while the player or another page is open: the area, the chosen group per area, list or tiles. */
/** What the Live split view needs from the app: the playing channel, how to start one in the preview, the video and its bar. */
class LiveHooks(
    val playing: Item?,
    val onPreview: (Item) -> Unit,
    val video: @Composable (Modifier) -> Unit,
    val bar: @Composable () -> Unit,
    val onLeave: () -> Unit,
    /** The subtitles / options menu of the player: shown in place of the programme while it is open. */
    val menuOpen: Boolean = false,
    val menu: @Composable () -> Unit = {},
    /** Plays a show from the archive of the channel (channel, show, address). */
    val onArchive: (Item, com.ipvio.stream.EpgEntry, String) -> Unit = { _, _, _ -> }
)

class ShellNav {
    var tab by androidx.compose.runtime.mutableStateOf(MenuLogic.HOME)
    val chosen = androidx.compose.runtime.mutableStateMapOf<String, String>()
    var asList by androidx.compose.runtime.mutableStateOf(DesktopPrefs.listView)
}

private val NOTE = TextStyle(color = Color(0xFF9AA0A6), fontSize = 15.sp)

/**
 * The look of the TV app (T-079 stage 3): the TV app's own sidebar, header, section titles and cards, fed with the list
 * the desktop app loaded. Home shows one row per kind; Live TV, Movies and Series show a grid. Clicking a card calls
 * [onPlay]. The other menu areas are not ported yet and show a short note.
 *
 * @param query text from the search box of the desktop app ("" = none)
 * @param onQuery the search pill of the header is a real text field; called on every keystroke
 * @param notice a short status line shown at the bottom (loading, errors)
 * @param live the Live area shows a split view: group and channel list, programme panel, preview video with its bar
 * @param settings the desktop settings page, shown for the gear in the sidebar
 * @param onProfile the round profile button of the header was pressed (the desktop app opens its "playlists" page)
 */
@Composable
fun TvShell(nav: ShellNav, items: List<Item>, recent: List<Item>, favItems: List<Item>, favs: Set<String>, onFav: (Item) -> Unit, query: String, onQuery: (String) -> Unit, onProfile: () -> Unit, onPlay: (Item) -> Unit, notice: String, settings: @Composable (Modifier) -> Unit, live: LiveHooks, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    remember {
        AppSettings.init(ctx); Config.init(ctx); Library.init(ctx); QualityStore.init(ctx)
        // only the areas that exist on the desktop appear in the sidebar (nothing is saved)
        AppSettings.menuHidden.clear()
        AppSettings.menuHidden.addAll((0 until MenuLogic.COUNT).filter { it !in SHOWN })
        AppSettings.menuOrder.clear(); AppSettings.menuOrder.addAll(MenuLogic.DEFAULT_ORDER)
        0
    }
    val tab = nav.tab
    val req = remember { FocusRequester() }
    BoxWithConstraints(modifier.background(Bg)) {
        // same scale rule as the TV app: the design is 1658 "design pixels" wide
        val dk = maxWidth.value / Design.WIDTH
        SideEffect { if (Design.k != dk) Design.k = dk }
        Row(Modifier.fillMaxSize()) {
            Sidebar(tab, { nav.tab = it }, Modifier, req) { }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box {
                    HeaderBar(Modifier, onSearch = { }, onReminder = { }, onProfile = onProfile)
                    // a real text field over the search pill, so typing works with the keyboard
                    Row(
                        Modifier.padding(start = dpx(38), top = dpx(14)).width(dpx(467)).height(dpx(50)).clip(RoundedCornerShape(50))
                            .background(Color(0xFF0E0E12)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(50)).padding(horizontal = dpx(20)),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))
                    ) {
                        MenuIcon(4, Color(0xFFD0D0D6), Modifier.size(dpx(22)))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) BasicText("Search channels, movies, series …", style = TextStyle(color = Color(0xFF8A8F98), fontSize = spx(16)))
                            BasicTextField(query, onQuery, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = spx(16)), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
                        }
                        if (query.isNotEmpty()) BasicText("✕", style = TextStyle(color = Color(0xFFD0D0D6), fontSize = spx(16)), modifier = Modifier.clickable { onQuery("") })
                    }
                }
                // channel names without the provider's country prefix ("RS| Name" shows as "Name")
                val tidy = remember(items) { items.map(::tidyTitle) }
                val shown = remember(tidy, query) {
                    if (query.isBlank()) tidy else tidy.filter { it.title.contains(query.trim(), ignoreCase = true) }
                }
                val recentRow = remember(recent) { recent.map(::tidyTitle) }
                val favRow = remember(favItems) { favItems.map(::tidyTitle) }
                when (tab) {
                    MenuLogic.HOME -> Home(shown, notice.isNotBlank(), listOf("Continue watching" to recentRow, "Favorites" to favRow), onPlay) { nav.tab = it }
                    3 -> if (query.isNotBlank()) Grouped(shown.filter { it.kind == Kind.LIVE }, true, "3", nav, favs, onFav, onPlay) else LiveSplit(shown.filter { it.kind == Kind.LIVE }, nav, favs, live)
                    1 -> Grouped(shown.filter { it.kind == Kind.MOVIE }, query.isNotBlank(), "1", nav, favs, onFav, onPlay)
                    2 -> Grouped(shown.filter { it.kind == Kind.SERIES }, query.isNotBlank(), "2", nav, favs, onFav, onPlay)
                    else -> settings(Modifier.weight(1f))
                }
                if (notice.isNotBlank()) Box(Modifier.fillMaxWidth().background(Color(0xFF141A2A)).padding(horizontal = dpx(38), vertical = 8.dp)) { BasicText(notice, style = NOTE) }
            }
        }
    }
}

/**
 * Live TV, Movies and Series: first the groups of the list (country / category, as the provider names them), then only
 * what is in the chosen group. While the search box has text, the matching entries of all groups show at once.
 */
@Composable
private fun Grouped(list: List<Item>, searching: Boolean, areaKey: String, nav: ShellNav, favs: Set<String>, onFav: (Item) -> Unit, onPlay: (Item) -> Unit) {
    val groups = remember(list, favs) {
        val normal = list.groupBy { it.group.ifBlank { "Other" } }.map { it.key to it.value }.sortedBy { it.first.lowercase() }
        val fav = list.filter { it.url in favs }
        if (fav.isEmpty()) normal else listOf("★ Favorites" to fav) + normal
    }
    val g = nav.chosen[areaKey]?.takeIf { name -> groups.any { it.first == name } }
    if (list.isEmpty()) { Grid(list, onPlay); return }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = dpx(38), end = dpx(38), top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (g != null && !searching) {
                Pill("← All groups") { nav.chosen.remove(areaKey) }
                BasicText(g, style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            }
            Box(Modifier.weight(1f))
            Pill(if (nav.asList) "View: List" else "View: Tiles") { nav.asList = !nav.asList; DesktopPrefs.listView = nav.asList }
        }
        when {
            searching -> Entries(list, nav.asList, favs, onFav, onPlay)
            g == null -> if (nav.asList) LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = dpx(38), end = dpx(38), top = 8.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(groups.size) { i ->
                    val (name, entries) = groups[i]
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF141A2A)).kbFocus().clickable { nav.chosen[areaKey] = name }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(name, style = TextStyle(color = Color.White, fontSize = 15.sp), maxLines = 1, modifier = Modifier.weight(1f))
                        BasicText("${entries.size}", style = NOTE)
                    }
                }
            } else LazyVerticalGrid(
                GridCells.Adaptive(250.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = dpx(38), end = dpx(38), top = 14.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(groups, key = { it.first }) { (name, entries) ->
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF141A2A)).kbFocus(RoundedCornerShape(14.dp)).clickable { nav.chosen[areaKey] = name }.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BasicText(name, style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), maxLines = 1)
                        BasicText("${entries.size}", style = NOTE)
                    }
                }
            }
            else -> Entries(groups.firstOrNull { it.first == g }?.second.orEmpty(), nav.asList, favs, onFav, onPlay)
        }
    }
}

@Composable
private fun Pill(label: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1B2236)).kbFocus(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        BasicText(label, style = TextStyle(color = Color(0xFFE8EAED), fontSize = 14.sp))
    }
}

/** Channels / titles as tiles (the TV look) or as a plain list. */
@Composable
private fun Entries(list: List<Item>, asList: Boolean, favs: Set<String>, onFav: (Item) -> Unit, onPlay: (Item) -> Unit) {
    if (!asList) { Grid(list, onPlay); return }
    if (list.isEmpty()) { Box(Modifier.fillMaxSize().padding(dpx(38))) { BasicText("Nothing in this area.", style = NOTE) }; return }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = dpx(38), end = dpx(38), top = 8.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        items(list.size) { i ->
            val e = list[i]
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF141A2A)).kbFocus(RoundedCornerShape(8.dp)).clickable { onPlay(e) }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText(e.title, style = TextStyle(color = Color.White, fontSize = 15.sp), maxLines = 1, modifier = Modifier.weight(1f))
                BasicText(listOfNotNull(e.year?.toString(), e.quality).joinToString(" · "), style = NOTE)
                BasicText(if (e.url in favs) "★" else "☆", style = TextStyle(color = Color(0xFFFBBF24), fontSize = 20.sp), modifier = Modifier.clickable { onFav(e) }.padding(horizontal = 8.dp))
            }
        }
    }
}

private val PREFIX = Regex("^\\s*[A-Za-z]{2,3}\\s*[|:]\\s*")

/** Live channel without the provider's country prefix ("RS| Name" -> "Name"); the address and group stay as they are. */
fun tidyTitle(i: Item): Item {
    if (i.kind != Kind.LIVE) return i
    val t = i.title.replace(PREFIX, "")
    return if (t.isNotBlank() && t != i.title) i.copy(title = t) else i
}

/**
 * Live TV as a split view (list | programme | preview): a channel opens in the preview beside the list, with the group
 * chosen above the list (arrows step through the groups). Full screen is a button in the preview bar.
 */
@Composable
private fun LiveSplit(list: List<Item>, nav: ShellNav, favs: Set<String>, live: LiveHooks) {
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { live.onLeave() } }
    val groups = remember(list) { list.groupBy { it.group.ifBlank { "Other" } }.toList().sortedBy { it.first.lowercase() } }
    if (groups.isEmpty()) { Box(Modifier.fillMaxSize().padding(dpx(38))) { BasicText("Nothing in this area.", style = NOTE) }; return }
    var idx by remember { mutableStateOf(groups.indexOfFirst { it.first == nav.chosen["3"] }.coerceAtLeast(0)) }
    var showGroups by remember { mutableStateOf(false) }
    val gi = idx.coerceIn(0, groups.lastIndex)
    val g = groups[gi]
    fun go(i: Int) { idx = (i + groups.size) % groups.size; nav.chosen["3"] = groups[idx].first; showGroups = false }
    Row(Modifier.fillMaxSize().padding(start = dpx(38), end = 24.dp, top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(340.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("◀") { go(gi - 1) }
                Box(Modifier.weight(1f)) { Pill("${g.first} · ${g.second.size}  ▾") { showGroups = !showGroups } }
                Pill("▶") { go(gi + 1) }
            }
            if (showGroups) LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(groups.size) { i ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (i == gi) Color(0xFF1F3A2E) else Color(0xFF141A2A)).kbFocus(RoundedCornerShape(8.dp)).clickable { go(i) }.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        BasicText(groups[i].first, style = TextStyle(color = Color.White, fontSize = 14.sp), maxLines = 1, modifier = Modifier.weight(1f))
                        BasicText("${groups[i].second.size}", style = NOTE)
                    }
                }
            } else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(g.second.size) { i ->
                    val e = g.second[i]
                    val on = e.url == live.playing?.url
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (on) Color(0xFF1F3A2E) else Color(0xFF141A2A)).kbFocus(RoundedCornerShape(8.dp)).clickable { live.onPreview(e) }.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BasicText("${i + 1}", style = NOTE, modifier = Modifier.width(30.dp))
                        BasicText(e.title, style = TextStyle(color = Color.White, fontSize = 14.sp), maxLines = 1, modifier = Modifier.weight(1f))
                        if (e.url in favs) BasicText("★", style = TextStyle(color = Color(0xFFFBBF24), fontSize = 14.sp))
                    }
                }
            }
        }
        Column(Modifier.width(300.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFF141A2A)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText("Programme", style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            BasicText(live.playing?.title ?: "Pick a channel", style = NOTE)
            if (live.menuOpen) live.menu() else ProgrammePanel(live.playing, live.onArchive, live.onPreview)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) { live.video(Modifier.fillMaxSize()) }
            live.bar()
        }
    }
}

private const val ROW_LIMIT = 40
private const val GRID_LIMIT = 600

@Composable
private fun Home(items: List<Item>, loading: Boolean, extraRows: List<Pair<String, List<Item>>>, onPlay: (Item) -> Unit, onTab: (Int) -> Unit) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(dpx(38))) { BasicText(if (loading) "Loading your list in the background …" else "Nothing loaded yet. Press the round button at the top right to add a playlist.", style = NOTE) }
        return
    }
    // Big picture: a few titles of the list, changing every 9 seconds. The TV app picks by rating and recency; the desktop
    // app has no such ranking yet, so it takes a stable shuffle of movies and series.
    val featured = remember(items) { items.filter { it.kind != Kind.LIVE }.shuffled(java.util.Random(7)).take(6) }
    var idx by remember(featured) { mutableStateOf(0) }
    LaunchedEffect(featured) { while (featured.size > 1) { delay(9_000); idx = (idx + 1) % featured.size } }
    val hero = featured.getOrNull(idx)
    val live = remember(items) { items.filter { it.kind == Kind.LIVE } }
    val movies = remember(items) { items.filter { it.kind == Kind.MOVIE } }
    val series = remember(items) { items.filter { it.kind == Kind.SERIES } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heroH = maxHeight * 0.62f
        val grid = remember(maxWidth, Design.k) { cardGrid(maxWidth) }
        CompositionLocalProvider(LocalCardGrid provides grid) {
            Box(Modifier.fillMaxSize()) {
                BillboardBackdrop(hero, Modifier.fillMaxSize())
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
                    item {
                        // the big picture area: info and the two buttons at the bottom of it
                        Box(Modifier.fillMaxWidth().height(heroH)) {
                            if (hero != null) Column(Modifier.align(Alignment.BottomStart).padding(start = dpx(38), bottom = dpx(18)), verticalArrangement = Arrangement.spacedBy(dpx(14))) {
                                BillboardInfo(hero)
                                Row(horizontalArrangement = Arrangement.spacedBy(dpx(16))) {
                                    HeroButton("Jetzt ansehen", AIcon.Play, true, Modifier, 52) { onPlay(hero) }
                                    HeroButton("Mehr Infos", AIcon.Info, false, Modifier, 52) { onPlay(hero) }
                                }
                            }
                        }
                    }
                    item {
                        QuickTiles(listOf(
                            QuickTile("Live TV", "${live.size} Sender", 3, Color(0xFF6B3A0E), Color(0xFF2B1708), Color(0xFFF59E0B), logos = live.mapNotNull { it.logo }.take(2)) { onTab(3) },
                            QuickTile("Filme", "${movies.size} Filme", 1, Color(0xFF1E3A8A), Color(0xFF0F1B45), Color(0xFF60A5FA)) { onTab(1) },
                            QuickTile("Serien", "${series.size} Serien", 2, Color(0xFF4C1D95), Color(0xFF22104A), Color(0xFFC084FC)) { onTab(2) }
                        ))
                    }
                    extraRows.forEach { r -> item { HomeRow(r.first, r.second, onPlay) { onTab(MenuLogic.HOME) } } }
                    item { HomeRow("Live TV", live, onPlay) { onTab(3) } }
                    item { HomeRow("Filme", movies, onPlay) { onTab(1) } }
                    item { HomeRow("Serien", series, onPlay) { onTab(2) } }
                }
            }
        }
    }
}

@Composable
private fun HomeRow(title: String, list: List<Item>, onPlay: (Item) -> Unit, onAll: () -> Unit) {
    if (list.isEmpty()) return
    val st = RowStates.get("home|$title")
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Box(Modifier.fillMaxWidth()) {
        CardRow(title, list, CARD_POSTER, onPlay, onAll, st)
        // arrow buttons at both ends of the row for the mouse (the arrow keys move the highlight; these scroll the row)
        if (st.canScrollBackward) ScrollArrow("‹", Modifier.align(Alignment.CenterStart).padding(start = 6.dp, top = 40.dp)) { scope.launch { st.animateScrollBy(-900f) } }
        if (st.canScrollForward) ScrollArrow("›", Modifier.align(Alignment.CenterEnd).padding(end = 6.dp, top = 40.dp)) { scope.launch { st.animateScrollBy(900f) } }
    }
}

/** A round arrow button on a row; it is not part of the keyboard order (the arrow keys already move through the cards). */
@Composable
private fun ScrollArrow(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xCC0B1020)).border(1.dp, Color(0x66FFFFFF), androidx.compose.foundation.shape.CircleShape)
            .pointerInput(Unit) { detectTapGestures { onClick() } },
        contentAlignment = Alignment.Center
    ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 28.sp)) }
}

@Composable
private fun Section(title: String, list: List<Item>, onPlay: (Item) -> Unit) {
    if (list.isEmpty()) return
    SectionHeader(com.ipvio.stream.Lang.tr(title))
    LazyRow(
        contentPadding = PaddingValues(start = dpx(38), end = dpx(38), top = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(list.take(ROW_LIMIT), key = { it.id + it.url }) { it ->
            if (it.kind == Kind.LIVE) LiveCard(it, { onPlay(it) }, Modifier.width(210.dp))
            else PosterCard(it, { onPlay(it) }, Modifier.width(150.dp))
        }
    }
}

@Composable
private fun Grid(list: List<Item>, onPlay: (Item) -> Unit) {
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(dpx(38))) { BasicText("Nothing in this area.", style = NOTE) }
        return
    }
    val live = list.first().kind == Kind.LIVE
    LazyVerticalGrid(
        GridCells.Adaptive(if (live) 210.dp else 150.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = dpx(38), end = dpx(38), top = 14.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(list.take(GRID_LIMIT), key = { it.id + it.url }) { it ->
            if (live) LiveCard(it, { onPlay(it) }) else PosterCard(it, { onPlay(it) })
        }
    }
}

/**
 * The programme of the playing channel: days as tabs (today first, then the days back that the provider has), the shows of the
 * day below. A show with a recording starts from the archive when it is chosen (Enter or click); "Live" returns to the channel.
 */
@androidx.compose.runtime.Composable
private fun ProgrammePanel(ch: Item?, onArchive: (Item, com.ipvio.stream.EpgEntry, String) -> Unit, onLive: (Item) -> Unit) {
    var data by remember(ch?.url) { mutableStateOf<GuideData?>(null) }
    var now by remember { mutableStateOf(System.currentTimeMillis() / 1000) }
    var dayPick by remember(ch?.url) { mutableStateOf<Long?>(null) }
    androidx.compose.runtime.LaunchedEffect(ch?.url) {
        data = null
        val u = ch?.url ?: return@LaunchedEffect
        while (true) {
            data = Guide.load(u)
            now = System.currentTimeMillis() / 1000
            delay(300_000)
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { delay(20_000); now = System.currentTimeMillis() / 1000 } }
    val zone = General.zone()
    fun dayOf(sec: Long): Long = Math.floorDiv(sec + zone.getOffset(sec * 1000) / 1000L, 86400L)
    val fmt = remember { java.text.SimpleDateFormat("HH:mm") }
    fun at(sec: Long) = fmt.format(java.util.Date(sec * 1000))
    val d = data
    when {
        ch == null -> {}
        d == null -> BasicText("Loading the guide…", style = NOTE)
        d.shows.isEmpty() -> BasicText(if (d.xtream || StalkerSource.isPortalAddress(ch.url)) "The provider has no guide data for this channel." else "No guide data for this list (Xtream and portal lists have it).", style = NOTE)
        else -> {
            val today = dayOf(now)
            val days = remember(d, today) { (d.shows.map { dayOf(it.e.start) } + today).distinct().sorted().filter { it <= today || it == today } }
            val day = (dayPick ?: today).let { if (it in days) it else today }
            val shown = d.shows.filter { dayOf(it.e.start) == day }
            val hasArchive = d.shows.any { it.archive }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("● Live") { onLive(ch) }
                if (hasArchive) BasicText("archive", style = TextStyle(color = Color(0xFF3DDC84), fontSize = 12.sp))
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(days.size) { i ->
                    val k = days[days.size - 1 - i]
                    val label = when (today - k) { 0L -> "Today"; 1L -> "Yesterday"; else -> dayLabel(k * 86400L - zone.getOffset(k * 86400000L) / 1000L + 43200L) }
                    Box(Modifier.clip(RoundedCornerShape(50)).background(if (k == day) Color(0xFF1F3A2E) else Color(0xFF1B2236)).kbFocus(RoundedCornerShape(50)).clickable { dayPick = k }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        BasicText(label, style = TextStyle(color = Color(0xFFE8EAED), fontSize = 13.sp))
                    }
                }
            }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            androidx.compose.runtime.LaunchedEffect(day, d, ch.url) {
                val at = shown.indexOfFirst { it.e.start <= now && now < it.e.end }
                listState.scrollToItem(if (at >= 0) (at - 1).coerceAtLeast(0) else 0)
            }
            if (shown.isEmpty()) BasicText("Nothing listed for this day.", style = NOTE)
            LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown.size) { i ->
                    val sh = shown[i]
                    val e = sh.e
                    val running = e.start <= now && now < e.end
                    val url = if (sh.archive) Guide.archiveUrl(ch.url, e, d.zone, now) else null
                    val row = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (running) Color(0xFF1F3A2E) else Color(0xFF141A2A))
                    Column(
                        (if (url != null) row.kbFocus(RoundedCornerShape(8.dp)).clickable { onArchive(ch, e, url) } else row).padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BasicText((if (running) "NOW  " else "") + at(e.start) + " – " + at(e.end) + (if (url != null) (if (running) "   ▶ from the start" else "   ▶ archive") else ""), style = TextStyle(color = if (running || url != null) Color(0xFF3DDC84) else Color(0xFF9CA3AF), fontSize = 12.sp))
                        BasicText(e.title, style = TextStyle(color = Color.White, fontSize = 14.sp))
                        if (running) {
                            val p = ((now - e.start).toFloat() / (e.end - e.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF263044))) {
                                Box(Modifier.fillMaxWidth(p).height(4.dp).background(Color(0xFF3DDC84)))
                            }
                            if (e.desc.isNotBlank()) BasicText(e.desc, style = NOTE, maxLines = 4)
                        }
                    }
                }
            }
        }
    }
}
