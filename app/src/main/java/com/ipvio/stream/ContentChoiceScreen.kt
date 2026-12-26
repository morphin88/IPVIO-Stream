package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.NumberFormat

/**
 * T-109c: the question for the content of a playlist (plan docs/tasks/T-109-playlist-setup-choice.md). It is asked every time a
 * playlist is added while "Choose content before loading" is on, whatever the size of the list, and it opens again from
 * Settings > Playlists > "Choose content" with the current choice.
 * Step 1 (first choice only): the countries found in the category names ([CountryTagLogic], T-392; before: the languages); those with the device's
 * language and English start selected, and the categories without a clear country stand first and are selected. OK on a tile keeps or drops all
 * categories of that country, OK held shows them.
 * Step 2: every category of the list, in folders by their common beginning ("DE", "FR", "4K" …), with a search for
 * characters and prefixes ("24/7", "EU | DE"), a filter by type and "Select all" / "Select none" for what the search shows.
 * One set of dropped categories ([excluded]) holds the whole choice; categories without a language start selected.
 * The answer is that set ([PlaylistStore.ContentAsk.choose]); null cancels.
 */
@Composable
fun ContentPicker(ask: PlaylistStore.ContentAsk) {
    val cats = ask.cats
    val rows = remember(ask) { CountryTagLogic.rows(cats, ask.appLang) }
    val choosesCountry = rows.any { it.key != CountryTagLogic.NONE }
    val changing = ask.initial != null   // opened from the settings: straight to the categories, Back cancels
    var step by remember(ask) { mutableIntStateOf(if (!choosesCountry || changing) 1 else 0) }
    var excluded by remember(ask) {
        mutableStateOf(ask.initial ?: CountryTagLogic.startExcluded(rows, ask.appLang))
    }
    var country by remember(ask) { mutableStateOf<CountryTagLogic.Row?>(null) }   // step 2 shows only this country (OK held on its tile)
    // Back: step 2 returns to step 1; on the first screen a hint, the second press cancels (the load stops, details stay saved)
    var lastBack by remember { mutableLongStateOf(0L) }
    BackHandler {
        val now = System.currentTimeMillis()
        if (step == 1 && !changing && choosesCountry) step = 0
        else if (changing || now - lastBack < 3000) ask.choose(null) else lastBack = now
    }
    LaunchedEffect(lastBack) { if (lastBack > 0) { delay(3000); lastBack = 0L } }
    val backHint = System.currentTimeMillis() - lastBack < 3000
    val kept = ContentChoiceLogic.keptSummary(cats, excluded)
    // T-324: on a TV the choice can be made on the phone. The TV waits for the phone's "Done"; it never decides on its own.
    val names = remember(ask) { cats.map { it.name } }
    val latest = remember(ask) { java.util.concurrent.atomic.AtomicReference(excluded) }
    SideEffect { latest.set(excluded) }
    val tv = !isTouch()
    val ip = remember { PhoneImport.localIp() }
    val server = remember(ask) { if (tv && ip != null) PhoneImport(gate = PhoneGate()) { } else null }
    var phoneUp by remember(ask) { mutableStateOf(false) }       // the server runs
    var phoneOpen by remember(ask) { mutableStateOf(false) }     // the phone page was opened
    var phoneCard by remember(ask) { mutableStateOf(false) }     // the card with address and code is shown
    DisposableEffect(ask) {
        server?.choice = PhoneChoiceBridge(
            names, cats.map { it.count }, cats.map { it.lang },
            current = { PhoneContentLogic.keepFromExcluded(names, latest.get()) },
            opened = { Handler(Looper.getMainLooper()).post {
                phoneOpen = true
                // T-648: the phone came here by itself (after /send): the card with the QR code is not needed any more
                if (server != null && PhoneHandover.shared.delivered(server.port)) phoneCard = false
            } },
            done = { keep -> Handler(Looper.getMainLooper()).post { ask.choose(PhoneContentLogic.excludedFromKeep(names, keep)) } }
        )
        phoneUp = server?.start() == true
        if (phoneUp && !changing) phoneCard = true
        // T-648: the phone that sent this playlist waits for this address
        if (phoneUp && server != null) PhoneHandover.shared.offer(ask.url, server.port, server.code)
        onDispose { server?.let { PhoneHandover.shared.withdraw(it.port) }; server?.stop() }
    }
    Box(Modifier.fillMaxSize().setupPage().aboveKeyboard(), contentAlignment = Alignment.TopCenter) {
        if (step == 0) ContentCountries(
            ask, rows, excluded, last = country?.key, keptCategories = kept.first, backHint = backHint,
            onExcluded = { excluded = it },
            onNext = { country = null; step = 1 },
            onShow = { country = it; step = 1 },
            onLoad = { ask.choose(excluded) },
            onAll = { ask.choose(emptySet()) },
            onCancel = { ask.choose(null) },
            onPhone = if (phoneUp) ({ phoneCard = true }) else null
        ) else ContentCategories(
            ask, country, excluded, keptCategories = kept.first, backHint = backHint,
            // T-224c (touch button): back to the languages when there is that step, otherwise cancel (the label says which)
            backLabel = if (!changing && choosesCountry) "Zurück" else "Abbrechen",
            onBack = { if (!changing && choosesCountry) step = 0 else ask.choose(null) },
            onExcluded = { excluded = it },
            onLoad = { ask.choose(excluded) },
            onAll = { ask.choose(emptySet()) },
            onPhone = if (phoneUp) ({ phoneCard = true }) else null
        )
        if (phoneCard && server != null && ip != null) PhoneChoiceCard(ip, server, phoneOpen) { phoneCard = false }
    }
}

/**
 * T-324: card over the content choice: address, QR code and code for the phone page. While the phone page is open the TV
 * says so and waits; "Choose on the TV" closes the card and the TV's own screen is the fallback (the phone page stays usable).
 */
@Composable
private fun PhoneChoiceCard(ip: String, server: PhoneImport, phoneOpen: Boolean, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { focus.requestFocus() }.getOrDefault(false) } }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f))
            .onPreviewKeyEvent { ev -> if (ev.key == Key.Back) { if (ev.type == KeyEventType.KeyDown) onClose(); true } else false }
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 640.dp).windowSurface().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Auf dem Handy wählen", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            QrImage("http://$ip:${server.port}/choose?code=${server.code}", 240.dp)
            Text("Mit der Handy-Kamera scannen", color = Muted, fontSize = 16.sp)
            Text("http://$ip:${server.port}/choose", color = Accent2, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, raw = true)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Code", color = Muted, fontSize = 16.sp)
                Text(server.code, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, raw = true)
            }
            Text(
                if (phoneOpen) "Dein Handy wählt gerade. Tippe dort auf „Fertig“, dann lädt die Playlist."
                else "Handy und Fernseher müssen im selben WLAN sein. Der Fernseher wartet auf dein Handy.",
                color = if (phoneOpen) Accent2 else Tok.TextMid, fontSize = DS.TextBody, lineHeight = 22.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            PillButton("Auf dem Fernseher wählen", Modifier.focusRequester(focus), light = true) { onClose() }
        }
    }
}

/** Name of a country row in the language of the app. */
private fun countryName(key: String): String = CountryTagLogic.iso(key)?.let { java.util.Locale("", it).getDisplayCountry(Lang.locale()) } ?: when (key) {
    CountryTagLogic.NONE -> Lang.tr("Ohne erkennbares Land")
    "#EU" -> Lang.tr("Europa")
    "#NORDIC" -> Lang.tr("Skandinavien")
    "#LATAM" -> Lang.tr("Lateinamerika")
    else -> LangTagLogic.name(key.drop(1))   // a language area ("Arabic"), in its own language
}

/** Step 1: one tile per country. [last] = the country whose categories were just open: the cursor is on it again. */
@Composable
private fun ContentCountries(
    ask: PlaylistStore.ContentAsk, rows: List<CountryTagLogic.Row>, excluded: Set<String>, last: String?,
    keptCategories: Int, backHint: Boolean, onExcluded: (Set<String>) -> Unit, onNext: () -> Unit, onShow: (CountryTagLogic.Row) -> Unit, onLoad: () -> Unit, onAll: () -> Unit,
    onCancel: () -> Unit, onPhone: (() -> Unit)? = null
) {
    val nf = remember { NumberFormat.getIntegerInstance(Lang.locale()) }
    val go = remember { FocusRequester() }
    val lastTile = remember { FocusRequester() }
    LaunchedEffect(Unit) {   // T-230 (C2)
        if (last != null && focusSoon(FocusSwapLogic.waitMs(300)) { runCatching { lastTile.requestFocus() }.getOrDefault(false) }) return@LaunchedEffect
        focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { go.requestFocus() }.getOrDefault(false) }
    }
    val names = remember(rows) { rows.associate { it.key to countryName(it.key) } }
    val german = remember(rows) { CountryTagLogic.germanNames(rows) }
    val touch = FirstStartTouchLogic.headerScrollsWithList(currentSizeClass())
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Aus welchen Ländern möchtest du etwas sehen?", color = Tok.TextHi, fontSize = DS.TextSection, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
            Text("Weniger Länder laden schneller und brauchen weniger Speicher. Erkannt wird das Land am Namen der Kategorie.", color = Tok.TextMid, fontSize = DS.TextBody, lineHeight = 22.sp)
            ChoiceButtonRow(12.dp) {
                FocusButton("Laden", Modifier.focusRequester(go), primary = true) { if (keptCategories > 0) onLoad() }
                if (onPhone != null) FocusButton("Auf dem Handy wählen") { onPhone() }
                FocusButton("Einzelne Kategorien wählen") { onNext() }
                FocusButton("Alles laden") { onAll() }
                if (FirstStartTouchLogic.showBackButton(currentSizeClass())) FocusButton("Abbrechen") { onCancel() }   // T-224c
            }
            ChoiceButtonRow(12.dp) {
                FocusButton("Alle auswählen", compact = true) { onExcluded(emptySet()) }
                FocusButton("Keine auswählen", compact = true) { onExcluded(ask.cats.mapTo(HashSet()) { it.name }) }
                Text(
                    if (backHint) "Noch einmal Zurück drücken zum Abbrechen"
                    else if (keptCategories == 0) "Bitte mindestens eine Kategorie wählen."
                    else nf.format(keptCategories) + " von " + nf.format(ask.cats.size) + " Kategorien gewählt",
                    color = if (keptCategories == 0) DS.Error else Accent2, fontSize = DS.TextBody
                )
            }
        }
    }
    Column(
        Modifier.widthIn(max = 1100.dp).fillMaxHeight().padding(horizontal = if (touch) 16.dp else DS.PageX).padding(top = if (touch) 0.dp else DS.PageY),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!touch) header()
        LazyVerticalGrid(
            GridCells.Adaptive(250.dp), Modifier.weight(1f),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = DS.PageY),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (touch) item(key = "header", span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.padding(top = 12.dp)) { header() } }
            // One tile for Germany, Austria and Switzerland together, when the list has at least two of them
            if (german.isNotEmpty()) item(key = "german") {
                CheckTile(Lang.tr("Deutschsprachig zusammen"), nf.format(german.size) + " Kategorien", "", CountryTagLogic.state(german, excluded)) { onExcluded(CountryTagLogic.toggle(german, excluded)) }
            }
            gridItems(rows, key = { it.key }) { r ->
                CheckTile(
                    names[r.key].orEmpty(), if (r.names.size == 1) "1 Kategorie" else nf.format(r.names.size) + " Kategorien", CountryTagLogic.iso(r.key)?.let { r.key }.orEmpty(), CountryTagLogic.state(r.names, excluded),
                    (if (r.key == last) Modifier.focusRequester(lastTile) else Modifier).favKeys { onShow(r) }, onLong = { onShow(r) }
                ) { onExcluded(CountryTagLogic.toggle(r.names, excluded)) }
            }
            item(key = "foot", span = { GridItemSpan(maxLineSpan) }) {
                Text("Ein Kürzel im Namen sagt nichts über das Herkunftsland eines Films. Gedrückt halten zeigt die Kategorien eines Landes.", color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** A tile of step 2: a folder (several categories) or one category. */
private sealed class CatTile {
    abstract val key: String
    class Folder(val label: String, val members: List<String>) : CatTile() { override val key = "f|$label" }
    class Cat(val name: String) : CatTile() { override val key = "c|$name" }
}

/**
 * Step 2: every category as a tile, the biggest first (most entries; where the counts are not known yet the order is the
 * provider's). Folders by common beginning ("DE", "FR", "4K" ...) come first: OK opens one, OK held selects or drops all of it.
 * [country] = only the categories of this country, without folders. A search shows the matching categories as tiles without folders. "Select all" / "Select none" act on what is shown.
 */
@Composable
private fun ContentCategories(
    ask: PlaylistStore.ContentAsk, country: CountryTagLogic.Row?, excluded: Set<String>, keptCategories: Int,
    backHint: Boolean, backLabel: String, onBack: () -> Unit, onExcluded: (Set<String>) -> Unit, onLoad: () -> Unit, onAll: () -> Unit,
    onPhone: (() -> Unit)? = null
) {
    val nf = remember { NumberFormat.getIntegerInstance(Lang.locale()) }
    val go = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { go.requestFocus() }.getOrDefault(false) } }   // T-230 (C2)
    val cats = ask.cats
    val byName = remember(ask) { cats.associateBy { it.name } }
    val keys = remember(ask) { cats.associate { it.name to ContentChoiceLogic.searchKey(it.name) } }
    val layout = remember(ask) { ContentChoiceLogic.folders(cats.map { it.name }) }
    val fresh = remember(ask) { ContentChoiceLogic.newCategories(cats, ask.known).map { it.name }.toHashSet() }
    var query by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf("") }
    LaunchedEffect(query) { delay(250); applied = query }   // a short pause after typing, so thousands of names are filtered once
    var kind by remember { mutableStateOf<Kind?>(null) }
    var onlyNew by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    var lastOpened by remember { mutableStateOf<String?>(null) }
    // T-230 (audit B3): opening or closing a folder replaces the focused tile; the focus waits on the heading meanwhile
    // (invisible anchor, FocusPark.kt) instead of landing on the top-left element
    val park = rememberFocusPark()
    BackHandler(enabled = openFolder != null) { park.park(); openFolder = null }
    val searching = applied.isNotBlank()
    // Names that pass the type filter, the search (every typed word must be part of the name) and "new only"
    val inCountry = remember(country) { country?.names?.toHashSet() }
    val visible = remember(applied, kind, onlyNew, ask) {
        ContentChoiceLogic.visible(cats, keys, kind, applied).filter { (!onlyNew || it in fresh) && (inCountry == null || it in inCountry) }
    }
    val visibleSet = remember(visible) { visible.toHashSet() }
    fun entries(n: String) = byName[n]?.count ?: 0
    val folderOf = remember(layout) { layout.first.associateBy { it.label } }
    val tiles = remember(visibleSet, openFolder, searching, ask) {
        val of = openFolder?.let { folderOf[it] }
        if (of != null) of.members.filter { it in visibleSet }.sortedByDescending { entries(it) }.map { CatTile.Cat(it) }
        else if (searching || onlyNew || inCountry != null) visible.sortedByDescending { entries(it) }.map { CatTile.Cat(it) }
        else {
            val fs = layout.first.map { f -> CatTile.Folder(f.label, f.members.filter { it in visibleSet }) }.filter { it.members.isNotEmpty() }
                .sortedByDescending { f -> f.members.sumOf { entries(it) } }
            fs + layout.second.filter { it in visibleSet }.sortedByDescending { entries(it) }.map { CatTile.Cat(it) }
        }
    }
    // What "Select all" / "Select none" act on: the tiles shown (the categories of a folder tile included)
    val shownNames = remember(tiles) { tiles.flatMap { t -> when (t) { is CatTile.Folder -> t.members; is CatTile.Cat -> listOf(t.name) } } }
    fun keep(n: String) = n !in excluded
    val firstTile = remember { FocusRequester() }
    val folderTile = remember { FocusRequester() }
    // Opening a folder puts the focus on its first tile; closing it puts it back on the folder's tile
    val folderFirst = remember { booleanArrayOf(true) }
    LaunchedEffect(openFolder) {
        if (folderFirst[0]) { folderFirst[0] = false; return@LaunchedEffect }
        val target = if (openFolder != null) firstTile else folderTile
        // T-230: as soon as the tile is laid out (before: up to 6 x 60 ms, and the loop stopped after the first try even when
        // the tile was not there yet)
        park.land(FocusSwapLogic.waitMs(360), fallback = { firstTile.requestFocus() }) { target.requestFocus() }
    }
    // T-224c: on touch the heading, help text, buttons, search and filters scroll away with the grid (one grid, the header is its
    // first full-width item), so a 360 dp high screen still shows the list. On TV the header stays above the grid as before.
    val touch = FirstStartTouchLogic.headerScrollsWithList(currentSizeClass())
    val header: @Composable ColumnScope.() -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(country?.let { countryName(it.key) } ?: Lang.tr("Kategorien auswählen"), raw = true, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.focusParkAnchor(park))   // T-230
            if (openFolder != null) {
                Text("  ·  ", color = Muted, fontSize = 26.sp, fontWeight = FontWeight.Bold, raw = true)
                Text(openFolder ?: "", color = Accent2, fontSize = 26.sp, fontWeight = FontWeight.Bold, raw = true)
            }
        }
        Text(
            if (openFolder != null || country != null) "Drücken wählt eine Kategorie an oder ab." else "Drücken wählt eine Kategorie an oder ab und öffnet einen Ordner. Gedrückt halten wählt den ganzen Ordner.",
            color = Tok.TextMid, fontSize = DS.TextBody, lineHeight = 22.sp
        )
        if (fresh.isNotEmpty()) Text(
            nf.format(fresh.size) + " neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.",
            color = Accent2, fontSize = 15.sp
        )
        ChoiceButtonRow(12.dp) {
            if (touch) FocusButton(if (openFolder != null) "Zurück" else backLabel, compact = true) { if (openFolder != null) { park.park(); openFolder = null } else onBack() }   // T-224c
            FocusButton("Laden", Modifier.focusRequester(go), primary = true, compact = true) { if (keptCategories > 0) onLoad() }
            FocusButton("Alle auswählen", compact = true) { onExcluded(ContentChoiceLogic.setKept(excluded, shownNames, keep = true)) }
            FocusButton("Keine auswählen", compact = true) { onExcluded(ContentChoiceLogic.setKept(excluded, shownNames, keep = false)) }
            FocusButton("Alles laden", compact = true) { onAll() }
            if (onPhone != null) FocusButton("Auf dem Handy wählen", compact = true) { onPhone() }
            Text(
                if (backHint) "Noch einmal Zurück drücken zum Abbrechen"
                else if (keptCategories == 0) "Bitte mindestens eine Kategorie wählen."
                else nf.format(cats.count { keep(it.name) }) + " von " + nf.format(cats.size) + " Kategorien gewählt",
                color = if (keptCategories == 0) DS.Error else Accent2, fontSize = 15.sp
            )
        }
        Field(query, { query = it }, "Kategorien suchen, z. B. EU | DE", height = touchHeight(46.dp), phone = PhoneKeyboardLogic.Mode.SHARED)   // T-224c: 48 real dp on touch
        ChoiceButtonRow(10.dp) {
            for ((label, k) in listOf("Alle" to null, "Live TV" to Kind.LIVE, "Filme" to Kind.MOVIE, "Serien" to Kind.SERIES)) {
                FocusButton(label, primary = kind == k, compact = true) { kind = k }
            }
            if (fresh.isNotEmpty()) FocusButton("Neue Kategorien", primary = onlyNew, compact = true) { onlyNew = !onlyNew }
            Text(nf.format(shownNames.size) + " Kategorien", color = Muted, fontSize = 15.sp)
        }
        if (tiles.isEmpty()) Text("Keine Kategorie gefunden", color = Muted, fontSize = 15.sp)
    }
    Column(
        Modifier.widthIn(max = 1280.dp).fillMaxHeight().padding(horizontal = if (touch) 16.dp else DS.PageX).padding(top = if (touch) 8.dp else DS.PageY),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!touch) header()
        LazyVerticalGrid(
            GridCells.Adaptive(250.dp), Modifier.weight(1f),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (touch) item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { header() }
            }
            itemsIndexed(tiles, key = { _, t -> t.key }) { i, t ->
                val first = if (i == 0) Modifier.focusRequester(firstTile) else Modifier
                when (t) {
                    is CatTile.Folder -> {
                        val st = ContentChoiceLogic.folderState(t.members) { keep(it) }
                        val mine = if (t.label == lastOpened) Modifier.focusRequester(folderTile) else Modifier
                        CheckTile(
                            t.label, nf.format(t.members.count { keep(it) }) + " von " + nf.format(t.members.size), "", st, opens = true,
                            modifier = first.then(mine).favKeys { onExcluded(ContentChoiceLogic.setKept(excluded, t.members, keep = st != ContentChoiceLogic.State.ALL)) },
                            onClick = { lastOpened = t.label; park.park(); openFolder = t.label },
                            // T-224c: a long press selects or drops the whole folder (the touch twin of long OK)
                            onLong = { onExcluded(ContentChoiceLogic.setKept(excluded, t.members, keep = st != ContentChoiceLogic.State.ALL)) }
                        )
                    }
                    is CatTile.Cat -> {
                        val n = byName[t.name]
                        CheckTile(
                            t.name, if (n == null || n.count <= 0) "" else nf.format(n.count) + " Einträge",   // counts are not known before the download
                            if (n == null || n.lang == LangTagLogic.UNKNOWN) "" else n.lang.uppercase(),
                            if (keep(t.name)) ContentChoiceLogic.State.ALL else ContentChoiceLogic.State.NONE,
                            modifier = first,
                            onClick = { onExcluded(ContentChoiceLogic.setKept(excluded, listOf(t.name), keep = !keep(t.name))) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * T-224c: a row of buttons that wraps into more lines instead of pushing the last buttons off a narrow screen. T-343: on TV
 * too. A single [Row] squeezed the last button ("Auf dem Handy wählen") so its label broke letter by letter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceButtonRow(gap: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    KeyGroup { group ->
        FlowRow(
            group, horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) { content() }
    }
}
