package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Simple mode: a very simple UI for older or untrained people. Channels, continue watching, movies and series as big tiles,
 * no menu, no search. Everything behind it is simple too: own series page ([BoomerSeries]), own player help ([BoomerPlayerOverlay]).
 * Out of it: the button at the end of the page, or Back held for 10 seconds ([BoomerExit]). Rules: [BoomerLogic], [BoomerExitLogic].
 */
object Boomer {
    var enabled by mutableStateOf(false)
        private set

    /** 0 = large, 1 = very large (T-389; before: two sizes with four steps each, see [BoomerLogic.size]). */
    var size by mutableIntStateOf(0)
        private set
    var logos by mutableStateOf(true)
        private set
    /** Ask for the PIN when leaving. Acts only when the profile has a PIN. */
    var lock by mutableStateOf(true)
        private set

    /** Self-assembled tiles (channel IDs in order). Empty = automatic (live favorites). */
    val custom = mutableStateListOf<String>()

    /** Self-selected movies and series (IDs in order of selection). */
    val vod = mutableStateListOf<String>()

    /** Key of the tile that was opened last: the cursor is there again afterwards. */
    var lastTile: String? = null

    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_boomer")

    fun setCustom(c: Context, ids: List<String>) {
        val l = ids.distinct()
        custom.clear(); custom.addAll(l); prefs(c).edit().putString("custom", l.joinToString("\n")).apply()
    }
    fun setVod(c: Context, ids: List<String>) {
        val l = ids.distinct()
        vod.clear(); vod.addAll(l); prefs(c).edit().putString("vod", l.joinToString("\n")).apply()
    }

    fun init(c: Context) {
        val p = prefs(c)
        fun ids(k: String) = (p.getString(k, "") ?: "").split("\n").filter { it.isNotBlank() }
        custom.clear(); custom.addAll(ids("custom"))
        vod.clear(); vod.addAll(ids("vod"))
        enabled = p.getBoolean("on", false)
        // "tile" and "text" are only read (sizes from before T-389); "color", "thick", "inner" and "anim" are not used any more
        size = BoomerLogic.size(if (p.contains("size")) p.getInt("size", 0) else null, p.getInt("tile", 1), p.getInt("text", 1))
        logos = p.getBoolean("logos", true)
        lock = p.getBoolean("lock", true)
        lastTile = null
    }

    /** For the BootReceiver (autostart): is Boomer mode on? */
    fun isOn(c: Context): Boolean = prefs(c).getBoolean("on", false)

    fun setEnabled(c: Context, v: Boolean) { lastTile = null; enabled = v; prefs(c).edit().putBoolean("on", v).apply() }
    fun setSize(c: Context, v: Int) { size = v.coerceIn(0, 1); prefs(c).edit().putInt("size", size).apply() }
    fun setLogos(c: Context, v: Boolean) { logos = v; prefs(c).edit().putBoolean("logos", v).apply() }
    fun setLock(c: Context, v: Boolean) { lock = v; prefs(c).edit().putBoolean("lock", v).apply() }

    /** Areas, size, pictures and protection back to the standard. The chosen channels and titles stay. */
    fun reset(c: Context) { BoomerLayout.reset(c); setSize(c, 0); setLogos(c, true); setLock(c, true) }
}

/** All data the home screen needs – computed once in the background (playlists can be very large). */
private class BoomerData(all: List<Item>, private val hideAdult: Boolean) {
    val byId: Map<String, Item> = all.associateBy { it.id }
    val live: List<Item> = all.filter { it.kind == Kind.LIVE }
    /** T-519: built with the rest off the main thread; the rows are put together on it. */
    val liveById: Map<String, Item> = live.associateBy { it.id }
    private fun newest(all: List<Item>, k: Kind) =
        all.asReversed().asSequence().filter { it.kind == k && !(hideAdult && ParentalLogic.isAdult(it.group, it.title)) }.take(20).toList()
    val newMovies = newest(all, Kind.MOVIE)
    val newSeries = newest(all, Kind.SERIES)
    fun items(ids: List<String>): List<Item> = ids.mapNotNull { byId[it] }
}

private class BTile(val key: String, val title: String, val logo: String?, val num: Int? = null, val onClick: () -> Unit)
private class BRow(val id: String, val label: String, val tiles: List<BTile>)

/** Rows of the home screen: the shown areas in their order, areas without content are left out. */
private fun buildRows(
    d: BoomerData, favs: List<String>, hist: List<String>, watch: List<String>, entries: List<Entry>,
    onPlay: (Item, List<Item>) -> Unit, onVod: (Item) -> Unit, onResume: (Entry, Item) -> Unit
): List<BRow> = BoomerLogic.shown(BoomerLayout.order, BoomerLayout.hidden).mapNotNull { id ->
    val tiles = when (id) {
        BoomerLogic.TV -> {
            // Quality duplicates (HD/FHD/SD of the same channel) are merged unless the user picked tiles by hand
            val all = BoomerLogic.tiles(d.live, favs, hist, Boomer.custom, byId = d.liveById)
            val ch = if (Boomer.custom.isEmpty() && General.bundleLive) LiveBundleLogic.bundle(all).list else all
            ch.mapIndexed { i, c -> BTile("c" + c.id, c.title, c.logo, i + 1) { onPlay(c, ch) } }
        }
        BoomerLogic.RESUME -> entries.mapNotNull { e -> d.byId[e.itemId]?.takeIf { it.kind != Kind.LIVE }?.let { e to it } }.distinctBy { it.second.id }.take(20)
            .map { (e, i) -> BTile("r" + i.id, i.title, i.logo) { onResume(e, i) } }
        else -> {
            val old = BoomerLayout.order.filter { it in BoomerLogic.OLD_FILM_ROWS && it !in BoomerLayout.hidden }.flatMap {
                when (it) { "wl" -> d.items(watch); "hist" -> d.items(hist); "newm" -> d.newMovies; else -> d.newSeries }
            }
            BoomerLogic.films(d.items(Boomer.vod), old, d.items(favs), d.items(watch), { d.newMovies + d.newSeries })
                .map { i -> BTile("v" + i.id, i.title, i.logo) { onVod(i) } }
        }
    }
    if (tiles.isEmpty()) null else BRow(id, BoomerLayout.block(id)?.title.orEmpty(), tiles)
}

/**
 * Home screen of the simple mode: at most three rows of big tiles, the clock on top and "Exit" as the very last element.
 * [onPlay] gets the channel and the list in which one can switch; [onVod] starts a movie or opens a series. [preview] = drawn by the settings
 * page (Appearance studio): no keys, no focus, the start tile looks focused.
 */
@Composable
internal fun BoomerHome(
    all: List<Item>, loading: Boolean, preview: Boolean,
    onPlay: (Item, List<Item>) -> Unit, onVod: (Item) -> Unit, onResume: (Entry, Item) -> Unit, onRetry: () -> Unit
) {
    val ctx = LocalContext.current
    val touch = isTouch()
    // Private categories (T-028) never show on the Boomer home screen
    val data by produceState<BoomerData?>(null, all, PrivateCats.version, Parental.version) {
        value = withContext(Dispatchers.Default) { BoomerData(PrivateCats.filter(all), Parental.adultOffHome) }
    }
    val favs = Library.favs.toList()
    val hist = History.ids.toList()
    val watch = Library.watch.toList()
    val entries = WatchStore.entries.toList()
    val d = data
    val picked = Boomer.custom.toList() to Boomer.vod.toList()
    val rows = remember(d, favs, hist, picked, watch, entries, BoomerLayout.order, BoomerLayout.hidden, General.bundleLive, onPlay, onVod, onResume) {
        if (d == null) emptyList() else buildRows(d, favs, hist, watch, entries, onPlay, onVod, onResume)
    }
    val start = remember(rows) { BoomerLogic.startCell(rows.map { r -> r.id to r.tiles.map { it.key } }, Boomer.lastTile, hist.map { "c$it" }) }

    var step by remember { mutableStateOf(BoomerExitLogic.Step.CLOSED) }
    fun go(s: BoomerExitLogic.Step) { step = s; if (s == BoomerExitLogic.Step.LEFT) Boomer.setEnabled(ctx, false) }
    // The shortcut skips the question: ten seconds are no accident. T-384: without a PIN on this device it ends the mode at once
    val gesture = { go(BoomerExitLogic.afterYes(Parental.pinSet, Boomer.lock)) }

    var backHeld by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    LaunchedEffect(backHeld) {
        secs = 0
        if (backHeld) {
            for (i in 1..BoomerExitLogic.HOLD_SEC) { delay(1000); secs = i }
            backHeld = false
            gesture()
        }
    }

    val list = rememberLazyListState()
    val rowStates = remember { HashMap<String, LazyListState>() }
    val startReq = remember { FocusRequester() }
    val exitReq = remember { FocusRequester() }
    var toStart by remember { mutableIntStateOf(0) }
    var toExit by remember { mutableStateOf(false) }
    // The page opened, its content changed, a question was closed or Back was pressed: the cursor goes to the start tile (or back to the exit button)
    var inside by remember { mutableStateOf(false) }
    // While the list loads the exit button is all there is, so the system may put the cursor there: that is not a choice
    var onExitKey by remember { mutableStateOf(false) }
    val busy = loading || d == null
    val asked = remember { arrayOfNulls<Any>(1) }
    /** List item of a tile: a row, or upright its line (the first line starts at the heading). */
    fun itemOf(c: BoomerLogic.Cell, columns: Int, wrap: Boolean): Int =
        if (!wrap) c.row else rows.take(c.row).sumOf { 1 + (it.tiles.size + columns - 1) / columns } + (c.tile / columns).let { l -> if (l == 0) 0 else l + 1 }
    var wide by remember { mutableStateOf(BoomerLogic.grid(960f, 540f, 0)) }
    LaunchedEffect(rows, step, toStart, preview, busy) {
        // Only the content changed (playlist refresh) while somebody is choosing: the cursor stays where it is
        val ask = step to toStart
        val same = asked[0] == ask; asked[0] = ask
        if (preview || step != BoomerExitLogic.Step.CLOSED) return@LaunchedEffect
        if (same && inside && !onExitKey) return@LaunchedEffect
        if (toExit) { toExit = false; runCatching { list.scrollToItem(list.layoutInfo.totalItemsCount - 1) }; focusSoon(3000) { runCatching { exitReq.requestFocus() }.getOrDefault(false) }; return@LaunchedEffect }
        if (start == null) { if (!busy && !touch) focusSoon(3000) { runCatching { startReq.requestFocus() }.getOrDefault(false) }; return@LaunchedEffect }
        runCatching { list.scrollToItem(itemOf(start, wide.columns, wide.wrap)); rowStates[rows[start.row].id]?.scrollToItem(start.tile) }
        if (!touch) focusSoon(3000) { runCatching { startReq.requestFocus() }.getOrDefault(false) }
    }
    // The preview goes to the area that is marked in the settings
    val spot = ViewLive.spot
    if (preview) LaunchedEffect(spot, rows) {
        val at = rows.indexOfFirst { it.id in spot.keys }
        ViewLive.missing = spot.mark && at < 0
        if (rows.isNotEmpty()) runCatching { list.scrollToItem(at.coerceAtLeast(0)) }
    }
    // Never fall out of the app by accident: Back goes to the start tile
    if (!preview) BackHandler { if (step == BoomerExitLogic.Step.CLOSED) toStart++ else go(BoomerExitLogic.back(step)) }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Bg).onFocusChanged { inside = it.hasFocus }.onPreviewKeyEvent { e ->
            if (preview || step != BoomerExitLogic.Step.CLOSED || e.key != Key.Back) false
            else {
                if (e.type == KeyEventType.KeyDown) backHeld = true
                else if (e.type == KeyEventType.KeyUp) { if (secs < BoomerExitLogic.SHOW_AFTER_SEC) toStart++; backHeld = false }
                true
            }
        }
    ) {
        val g = BoomerLogic.grid(maxWidth.value, maxHeight.value, Boomer.size)
        androidx.compose.runtime.SideEffect { wide = g }
        if (step != BoomerExitLogic.Step.CLOSED) { BoomerExit(step, g) { go(it) }; return@BoxWithConstraints }
        Column(Modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val clock = @Composable { ClockWidget(Modifier, (34 / Design.k).toInt(), (18 / Design.k).toInt()) }
            Column(Modifier.fillMaxWidth().padding(horizontal = g.pad.dp)) {
                if (g.wrap) clock()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Text(
                        "Was möchtest du sehen?", color = Color.White, fontSize = g.title.sp, lineHeight = (g.title * 1.15f).sp, fontWeight = FontWeight.ExtraBold,
                        // On the phone without a remote: long-touching the title is the shortcut out of the mode
                        modifier = Modifier.weight(1f).pointerInput(Unit) { detectTapGestures(onLongPress = { if (!preview) gesture() }) }
                    )
                    if (!g.wrap) clock()
                }
                if (secs >= BoomerExitLogic.SHOW_AFTER_SEC) Text(
                    Lang.tr("Zum Beenden weiter halten …") + " " + (BoomerExitLogic.HOLD_SEC - secs), color = Color.White, fontSize = g.text.sp, fontWeight = FontWeight.Bold, raw = true
                )
            }
            KeyGroup { group ->
                LazyColumn(
                    group.fillMaxWidth().weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(24.dp),
                    contentPadding = PaddingValues(bottom = 40.dp)
                ) {
                    rows.forEachIndexed { ri, row ->
                        val here = start?.takeIf { it.row == ri }?.tile ?: -1
                        val tile = @Composable { i: Int, t: BTile ->
                            BoomerTile(t.title, t.logo, t.num, g, if (i == here && !preview) Modifier.focusRequester(startReq) else Modifier, shown = preview && i == here) {
                                if (!preview) { Boomer.lastTile = t.key; t.onClick() }
                            }
                        }
                        val label = @Composable {
                            Text(
                                row.label, color = Color.White, fontSize = g.label.sp, lineHeight = (g.label * 1.2f).sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = g.pad.dp)
                            )
                        }
                        if (g.wrap) {
                            item(key = row.id) { label() }
                            items(row.tiles.withIndex().chunked(g.columns), key = { line -> row.id + line.first().value.key }) { line ->
                                Row(Modifier.padding(horizontal = g.pad.dp), horizontalArrangement = Arrangement.spacedBy(g.gap.dp)) { line.forEach { (i, t) -> tile(i, t) } }
                            }
                        } else item(key = row.id) {
                            val marked = preview && spot.mark && row.id in spot.keys
                            Column(Modifier.studioMark(marked).padding(vertical = if (preview) 8.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                label()
                                LazyRow(
                                    state = rowStates.getOrPut(row.id) { LazyListState(here.coerceAtLeast(0)) }, contentPadding = PaddingValues(horizontal = g.pad.dp),
                                    horizontalArrangement = Arrangement.spacedBy(g.gap.dp)
                                ) { itemsIndexed(row.tiles, key = { _, t -> t.key }) { i, t -> tile(i, t) } }
                            }
                        }
                    }
                    if (rows.isEmpty()) item(key = "empty") {
                        Column(Modifier.padding(horizontal = g.pad.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            Text(
                                if (busy) "Die Inhalte werden geladen …" else "Die Sender konnten nicht geladen werden",
                                color = Color.White, fontSize = g.label.sp, lineHeight = (g.label * 1.25f).sp, fontWeight = FontWeight.Bold
                            )
                            if (!busy) BoomerButton("Noch einmal versuchen", AIcon.Refresh, g, Modifier.focusRequester(startReq), main = true, onClick = { if (!preview) onRetry() })
                        }
                    }
                    item(key = "exit") {
                        Box(Modifier.padding(horizontal = g.pad.dp, vertical = 16.dp)) {
                            BoomerButton("Einfachen Modus beenden", AIcon.Close, g, Modifier.focusRequester(exitReq).onFocusChanged { onExitKey = it.isFocused }, onClick = { if (!preview) { toExit = true; step = BoomerExitLogic.Step.QUESTION } })
                        }
                    }
                }
            }
        }
    }
}

/** White frame of a focused element: together with the accent fill it is clear from three metres. No motion, no shadow, on every device. */
private val BoomerRing = 5.dp

/** Big tile: picture on top, name below. [shown] draws the focus without having it (preview). */
@Composable
private fun BoomerTile(title: String, logo: String?, number: Int?, g: BoomerLogic.Grid, modifier: Modifier, shown: Boolean, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed || shown
    val shape = RoundedCornerShape(DS.RadiusM)
    val pictures = Boomer.logos
    // With a larger system font the tile grows, the name is not cut off
    FocusInkScope(hot) {
        Column(
            modifier.width(g.tileW.dp).heightIn(min = g.tileH.dp).clip(shape).background(keySurface(hot)).border(BoomerRing, if (hot) Color.White else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.clickable(press, null, role = Role.Button, onClick = onClick).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            val pic = (g.tileH - 32 - 8 - 2 * g.name * 1.2f).coerceAtLeast(60f).dp
            if (pictures || number != null) LogoPlate(Modifier.fillMaxWidth().height(pic).clip(RoundedCornerShape(DS.RadiusBadge))) {
                // T-131 (DESIGN.md 4.6): big channel number, name below. Number = position in the row (the playlist has no channel number)
                if (!pictures) Text(number.toString(), raw = true, color = Color.White, fontSize = (g.name * 2.4f).sp, fontWeight = FontWeight.ExtraBold)
                else {
                    if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else Text(raw = true, text = title.take(3).uppercase(), color = Color.White, fontSize = (g.name * 1.8f).sp, fontWeight = FontWeight.ExtraBold)
                    if (number != null) Text(
                        number.toString(), raw = true, color = Color.White, fontSize = g.text.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.TopStart).clip(RoundedCornerShape(DS.RadiusBadge)).background(KeyWell).padding(horizontal = 10.dp)
                    )
                }
            }
            Text(
                raw = true, text = title, color = Color.White, fontSize = g.name.sp, lineHeight = (g.name * 1.2f).sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = if (pictures) 2 else 4, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Big button of the simple mode: always icon AND text, these users should not have to guess. [sub] = second line. */
@Composable
internal fun BoomerButton(
    text: String, icon: AIcon, g: BoomerLogic.Grid, modifier: Modifier = Modifier, main: Boolean = false, sub: String? = null, minHeight: Dp = 68.dp, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val back = keyStepsBack(hot, main)
    val c = keyButtonColors(hot, main, back)
    val shape = RoundedCornerShape(DS.RadiusS)
    FocusInkScope(hot) {
        Row(
            modifier.clip(shape).background(c.bg).border(if (back) DS.Border else BoomerRing, if (hot) Color.White else if (back) c.line else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.clickable(press, null, role = Role.Button, onClick = onClick)
                .heightIn(min = touchHeight(minHeight)).padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppIcon(icon, c.text, size = (g.text * 1.2f).dp)
            Column {
                Text(text, color = c.text, fontSize = (g.text + 2).sp, lineHeight = ((g.text + 2) * 1.2f).sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (sub != null) Text(sub, color = c.text, fontSize = g.text.sp, lineHeight = (g.text * 1.2f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Series page of the simple mode: "Back", one big button that goes on where it stopped, and the episodes. Nothing else.
 * [onPlay] gets title, address and position like on the normal page.
 */
@Composable
internal fun BoomerSeries(item: Item, onPlay: (title: String, url: String, pos: Long) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val touch = isTouch()
    var tries by remember { mutableIntStateOf(0) }
    // null = still loading, false = the provider did not answer
    val result by produceState<Pair<Item?, Boolean>?>(null, item.id, item.lang, tries) {
        value = null
        val l = runCatching { LazySeries.load(ctx, item) }.getOrNull()
        value = l to (l != null && l.episodes.isNotEmpty())
    }
    val eps = remember(result) { result?.first?.episodes.orEmpty().sortedWith(compareBy({ it.season }, { it.num })) }
    val entry = WatchStore.entries.firstOrNull { it.itemId == item.id }
    val progress = remember(eps, entry) { EpProgress.of(ctx, item.id).toMap() }
    fun done(s: Int, n: Int) = progress[ResumeLogic.key(s, n)]?.done == true
    val next = remember(eps, entry) { BoomerLogic.nextEpisode(eps.map { it.season to it.num }, entry?.let { it.season to it.ep }) { (s, n) -> done(s, n) } }
    val started = entry != null || progress.isNotEmpty()
    fun play(e: Episode) {
        val pref = VariantPref.get(ctx, item.id)
        val pos = entry?.takeIf { !it.next && it.season == e.season && it.ep == e.num }?.pos ?: 0L
        onPlay(item.title + " S" + e.season + "E" + e.num, pickVariant(e, pref.first, pref.second, pref.third, PlaybackPrefs.cap(ctx)).url, pos)
    }
    BackHandler { onBack() }
    val first = remember { FocusRequester() }
    LaunchedEffect(result) { if (result != null && !touch) focusSoon(3000) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        val g = BoomerLogic.grid(maxWidth.value, maxHeight.value, Boomer.size)
        val list = rememberLazyListState()
        LaunchedEffect(eps, next) { if (next != null) list.scrollToItem(next) }
        KeyGroup { group ->
            Column(group.fillMaxSize().padding(start = g.pad.dp, end = g.pad.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    BoomerButton("Zurück", AIcon.Left, g, onClick = onBack)
                    Text(item.shownTitle, raw = true, color = Color.White, fontSize = g.title.sp, lineHeight = (g.title * 1.15f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                val r = result
                if (r == null) Text("Folgen werden geladen …", color = Color.White, fontSize = g.label.sp, fontWeight = FontWeight.Bold)
                else if (!r.second) {
                    Text("Die Folgen konnten nicht geladen werden", color = Color.White, fontSize = g.label.sp, lineHeight = (g.label * 1.25f).sp, fontWeight = FontWeight.Bold)
                    BoomerButton("Noch einmal versuchen", AIcon.Refresh, g, Modifier.focusRequester(first), main = true) { tries++ }
                } else {
                    next?.let { i ->
                        val e = eps[i]
                        BoomerButton(if (started) "Weiter ansehen" else "Ansehen", AIcon.Play, g, Modifier.focusRequester(first), main = true, sub = "Staffel " + e.season + " · Folge " + e.num) { play(e) }
                    }
                    val many = eps.first().season != eps.last().season
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
                        itemsIndexed(eps, key = { i, _ -> i }) { i, e ->
                            // The season stands above its first episode, inside the same list item, so scrolling to an episode shows it
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (many && (i == 0 || eps[i - 1].season != e.season))
                                    Text("Staffel " + e.season, color = Color.White, fontSize = g.label.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                                BoomerEpisode(e, item.title, done(e.season, e.num), g) { play(e) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val EPISODE_CODE = Regex("[Ss]\\d{1,3}\\s*[Ee]\\d{1,4}")

@Composable
private fun BoomerEpisode(e: Episode, series: String, done: Boolean, g: BoomerLogic.Grid, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val shape = RoundedCornerShape(DS.RadiusS)
    FocusInkScope(hot) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(keySurface(hot)).border(BoomerRing, if (hot) Color.White else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.clickable(press, null, role = Role.Button, onClick = onClick)
                .heightIn(min = touchHeight(68.dp)).padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Folge " + e.num, color = Color.White, fontSize = (g.text + 2).sp, fontWeight = FontWeight.Bold, maxLines = 1)
            val name = e.title.trim().takeIf { it.isNotEmpty() && !EPISODE_CODE.containsMatchIn(it) && !it.equals(series, true) }
            Text(name.orEmpty(), raw = true, color = Color.White, fontSize = g.text.sp, lineHeight = (g.text * 1.2f).sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (done) IconLabel(AIcon.Check, "Gesehen", Color.White, g.text.sp, iconSize = g.text.dp)
        }
    }
}

/** Actions of the touch buttons in the player. [step] = previous or next channel, in a movie a jump back or ahead. */
internal class BoomerPlayerKeys(val back: () -> Unit, val toggle: () -> Unit, val step: (Int) -> Unit)

/**
 * Player help of the simple mode. After every switch the name stands there for some seconds. If it does not play ([failed]), a friendly message
 * appears and after 6 seconds automatically the tiles. On touch the big buttons stay visible, there is no remote.
 */
@Composable
internal fun BoomerPlayerOverlay(title: String, tick: Int, live: Boolean, paused: Boolean, failed: Boolean, keys: BoomerPlayerKeys) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(tick, title) { show = true; delay(5000); show = false }
    LaunchedEffect(failed) { if (failed) { delay(6000); keys.back() } }
    val touch = isTouch()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val g = BoomerLogic.grid(maxWidth.value, maxHeight.value, Boomer.size)
        if (failed) Column(
            Modifier.fillMaxSize().background(Bg).padding(g.pad.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Text(if (live) "Dieser Sender ist gerade nicht verfügbar" else "Das lässt sich gerade nicht abspielen", color = Color.White, fontSize = g.title.sp, lineHeight = (g.title * 1.15f).sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text("Du kommst gleich wieder zur Auswahl.", color = Color.White, fontSize = g.label.sp, lineHeight = (g.label * 1.25f).sp, textAlign = TextAlign.Center)
        } else if (show || touch || (paused && !live)) Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(DS.Scrim).padding(horizontal = g.pad.dp, vertical = if (touch) 12.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (show || paused) Text(title, raw = true, color = Color.White, fontSize = g.title.sp, lineHeight = (g.title * 1.15f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (touch) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val m = Modifier.weight(1f)
                BoomerKey("Zurück", g, m, { AppIcon(AIcon.Left, Color.White, size = 26.dp) }, keys.back)
                BoomerKey(if (live) "Vorheriger Sender" else "Zurückspringen", g, m, { AppIcon(AIcon.Rewind, Color.White, size = 26.dp) }) { keys.step(-1) }
                BoomerKey(if (paused) "Abspielen" else "Pause", g, m, { PlayerIcon(if (paused) PIcon.Play else PIcon.Pause, Color.White, size = 26.dp) }, keys.toggle)
                BoomerKey(if (live) "Nächster Sender" else "Vorspringen", g, m, { AppIcon(AIcon.FastForward, Color.White, size = 26.dp) }) { keys.step(1) }
            } else Text(
                if (live) "Links und Rechts wechseln den Sender. Zurück führt zur Auswahl." else if (paused) "OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl." else "OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.",
                color = Color.White, fontSize = g.text.sp, lineHeight = (g.text * 1.25f).sp
            )
        }
    }
}

/** Touch button of the player: icon above the text, all equally wide. */
@Composable
private fun BoomerKey(text: String, g: BoomerLogic.Grid, modifier: Modifier, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    FocusInkScope(pressed) {
        Column(
            modifier.clip(RoundedCornerShape(DS.RadiusS)).background(focusFill(pressed, Surf2)).focusOutline(pressed, RoundedCornerShape(DS.RadiusS))
                .clickable(press, null, role = Role.Button, onClick = onClick).heightIn(min = touchHeight(76.dp)).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            icon()
            Text(text, color = Color.White, fontSize = (g.text - 2).sp, lineHeight = ((g.text - 2) * 1.15f).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Remote key → key of the simple player ([BoomerPlayerLogic]). */
internal fun boomerKey(k: Key): BoomerPlayerLogic.Key = when (k) {
    Key.DirectionLeft -> BoomerPlayerLogic.Key.LEFT
    Key.DirectionRight -> BoomerPlayerLogic.Key.RIGHT
    Key.DirectionUp -> BoomerPlayerLogic.Key.UP
    Key.DirectionDown -> BoomerPlayerLogic.Key.DOWN
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> BoomerPlayerLogic.Key.OK
    Key.MediaNext -> BoomerPlayerLogic.Key.NEXT
    Key.MediaPrevious -> BoomerPlayerLogic.Key.PREVIOUS
    Key.ChannelUp -> BoomerPlayerLogic.Key.CHANNEL_UP
    Key.ChannelDown -> BoomerPlayerLogic.Key.CHANNEL_DOWN
    Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause, Key.Spacebar -> BoomerPlayerLogic.Key.PLAY_PAUSE
    Key.MediaFastForward, Key.MediaRewind -> BoomerPlayerLogic.Key.SEEK
    Key.Menu, Key.Guide, Key.Info -> BoomerPlayerLogic.Key.MENU
    else -> if (digitOf(k) >= 0) BoomerPlayerLogic.Key.DIGIT else BoomerPlayerLogic.Key.OTHER
}
