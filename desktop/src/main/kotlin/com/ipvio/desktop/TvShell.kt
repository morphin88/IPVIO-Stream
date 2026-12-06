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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.ipvio.stream.dpx

/** The areas of the TV app's menu that the desktop app shows so far (ids from [MenuLogic]). */
private val SHOWN = listOf(MenuLogic.HOME, 3, 1, 2, MenuLogic.SETTINGS)

private val NOTE = TextStyle(color = Color(0xFF9AA0A6), fontSize = 15.sp)

/**
 * The look of the TV app (T-079 stage 3): the TV app's own sidebar, header, section titles and cards, fed with the list
 * the desktop app loaded. Home shows one row per kind; Live TV, Movies and Series show a grid. Clicking a card calls
 * [onPlay]. The other menu areas are not ported yet and show a short note.
 *
 * @param query text from the search box of the desktop app ("" = none)
 * @param onSearch the search pill of the header was pressed
 * @param onProfile the round profile button of the header was pressed (the desktop app opens its "playlists" page)
 */
@Composable
fun TvShell(items: List<Item>, query: String, onSearch: () -> Unit, onProfile: () -> Unit, onPlay: (Item) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    remember {
        AppSettings.init(ctx); Library.init(ctx); QualityStore.init(ctx)
        // only the areas that exist on the desktop appear in the sidebar (nothing is saved)
        AppSettings.menuHidden.clear()
        AppSettings.menuHidden.addAll((0 until MenuLogic.COUNT).filter { it !in SHOWN })
        AppSettings.menuOrder.clear(); AppSettings.menuOrder.addAll(MenuLogic.DEFAULT_ORDER)
        0
    }
    var tab by remember { mutableStateOf(MenuLogic.HOME) }
    val req = remember { FocusRequester() }
    BoxWithConstraints(modifier.background(Bg)) {
        // same scale rule as the TV app: the design is 1658 "design pixels" wide
        val dk = maxWidth.value / Design.WIDTH
        SideEffect { if (Design.k != dk) Design.k = dk }
        Row(Modifier.fillMaxSize()) {
            Sidebar(tab, { tab = it }, Modifier, req) { }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                HeaderBar(Modifier, onSearch = onSearch, onReminder = { }, onProfile = onProfile)
                val shown = remember(items, query) {
                    if (query.isBlank()) items else items.filter { it.title.contains(query.trim(), ignoreCase = true) }
                }
                when (tab) {
                    MenuLogic.HOME -> Home(shown, onPlay)
                    3 -> Grid(shown.filter { it.kind == Kind.LIVE }, onPlay)
                    1 -> Grid(shown.filter { it.kind == Kind.MOVIE }, onPlay)
                    2 -> Grid(shown.filter { it.kind == Kind.SERIES }, onPlay)
                    else -> Box(Modifier.fillMaxSize().padding(dpx(38)))  {
                        BasicText("Settings of the desktop app come with the next step. The TV app's settings are not shown here yet.", style = NOTE)
                    }
                }
            }
        }
    }
}

private const val ROW_LIMIT = 40
private const val GRID_LIMIT = 600

@Composable
private fun Home(items: List<Item>, onPlay: (Item) -> Unit) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(dpx(38))) { BasicText("Nothing loaded yet. Press the round button at the top right to add a playlist.", style = NOTE) }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
        item { Section("Live TV", items.filter { it.kind == Kind.LIVE }, onPlay) }
        item { Section("Filme", items.filter { it.kind == Kind.MOVIE }, onPlay) }
        item { Section("Serien", items.filter { it.kind == Kind.SERIES }, onPlay) }
    }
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
