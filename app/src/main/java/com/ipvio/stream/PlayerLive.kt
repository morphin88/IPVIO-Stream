package com.ipvio.stream

import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import coil.compose.AsyncImage

/** Channel info block: logo, number, name, running show with progress and "Next". */
@Composable
fun LiveInfoBlock(item: Item?, title: String, number: Int, epg: List<EpgEntry>, modifier: Modifier = Modifier) {
    val nowE = Epg.current(epg)
    val nextE = if (nowE != null) epg.firstOrNull { it.start >= nowE.end } else null
    val logo = item?.let { Xmltv.logoFor(it) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf2),
            contentAlignment = Alignment.Center
        ) {
            if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
            else Text(raw = true, text = title.take(2).uppercase(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (number > 0) Text("$number", color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.Bold, style = TNUM)
                Text(raw = true, text = title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (nowE != null) {
                val frac = ((System.currentTimeMillis() / 1000 - nowE.start).toFloat() / (nowE.end - nowE.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${hhmm(nowE.start)}–${hhmm(nowE.end)}", color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1)
                    Text(raw = true, text = nowE.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                KeyProgress(frac, false)
                if (nextE != null) {
                    Text("Danach ${hhmm(nextE.start)}  ${nextE.title}", color = PT.T2, fontSize = DS.TextBody, style = TNUM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                val supported = item != null && Epg.supported(item)
                Text(
                    if (supported) "Kein Programm für diesen Sender" else "Kein Programm verfügbar",
                    color = PT.T2, fontSize = DS.TextBody, maxLines = 1
                )
            }
        }
    }
}

/** T-725: which show the timeline belongs to and what time its picture is from. Read in here only, it changes every second. */
@Composable
internal fun RewoundNote(show: EpgEntry, pos: () -> Long) =
    Text(raw = true, text = hhmm(show.start + pos() / 1000) + "  ·  " + show.title, color = PT.T2, fontSize = 16.sp, style = TNUM, maxLines = 1, overflow = TextOverflow.Ellipsis)

/**
 * Info bar when switching (1.2): across the full width at the bottom edge, soft dark gradient instead of a box.
 * Logo, LIVE, number, channel, quality, running show with time and progress, "Next" on the right.
 */
@Composable
fun LiveBanner(item: Item?, title: String, number: Int, epg: List<EpgEntry>, modifier: Modifier = Modifier) {
    val nowE = Epg.current(epg)
    val nextE = if (nowE != null) epg.firstOrNull { it.start >= nowE.end } else null
    val logo = item?.let { Xmltv.logoFor(it) }
    Box(modifier.fillMaxWidth().playerFoot(48.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = PT.MarginX, end = PT.MarginX, top = 56.dp, bottom = PT.MarginY),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Box(
                Modifier.size(84.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf2),
                contentAlignment = Alignment.Center
            ) {
                if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                else Text(raw = true, text = title.take(2).uppercase(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PLiveChip()
                    if (number > 0) Text("$number", color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.Bold, style = TNUM)
                    Text(raw = true, text = title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    item?.quality?.takeIf { it.isNotBlank() }?.let { PChip(it, filled = it == "4K", raw = true) }
                }
                if (nowE != null) {
                    val frac = ((System.currentTimeMillis() / 1000 - nowE.start).toFloat() / (nowE.end - nowE.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(raw = true, text = nowE.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Text("${hhmm(nowE.start)}–${hhmm(nowE.end)}", color = PT.T2, fontSize = 17.sp, style = TNUM, maxLines = 1)
                    }
                    KeyProgress(frac, false)
                } else {
                    Text(if (item != null && Epg.supported(item)) "Kein Programm für diesen Sender" else "Kein Programm verfügbar", color = PT.T2, fontSize = 16.sp, maxLines = 1)
                }
            }
            if (nextE != null) {
                Column(Modifier.widthIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Danach", color = PT.T2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold)
                    Text(raw = true, text = "${hhmm(nextE.start)}  ${nextE.title}", color = Color.White, fontSize = 17.sp, style = TNUM, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Channel list (Left in the live player): optional category column, channel column and on the right an info window
 * as a flat bar at the bottom of the picture. The behavior is exactly as before – only moved out and redesigned.
 */
@Composable
fun ChannelOverlay(
    liveAll: List<Item>, curId: String, curItem: Item?,
    chanCat: String, onChanCat: (String) -> Unit,
    showCats: Boolean, onShowCats: (Boolean) -> Unit,
    focusedCh: Item?, onFocusedCh: (Item) -> Unit,
    inHeader: Boolean, onInHeader: (Boolean) -> Unit,
    chanFocus: FocusRequester, catsFocus: FocusRequester, headerFocus: FocusRequester,
    onClose: () -> Unit, onPick: (Item, List<Item>) -> Unit
) {
    val ctx = LocalContext.current
    // T-069, T-519: from the shared channel index, built once per list (normally already in the background)
    val byId = remember(liveAll) { ChannelIndexes.of(liveAll).byId() }
    val groups = remember(liveAll) { ChannelIndexes.of(liveAll).byGroup() }
    // Remembered: the overlay recomposes on every focus step (focusedCh), the lists only change with their sources
    val favItems = remember(byId, Library.favs.size) { Library.favs.mapNotNull { byId[it] } }
    val favCats = remember(groups, CatFavs.list.size) { CatFavs.list.filter { it in groups } }
    val catNames = remember(groups, favCats) { favCats + groups.keys.filter { it !in favCats } }
    // Own channel lists (created in the Live TV area with the menu key)
    val myLists = ChannelLists.lists.toList()
    val curList = ChannelLists.byKey(chanCat)
    val chanList = remember(chanCat, favItems, liveAll, curList, curList?.ids?.size, groups) {
        when {
            chanCat == FAV_CAT -> favItems
            chanCat == LIVE_ALL -> liveAll
            curList != null -> ChannelListLogic.resolve(curList, byId)
            else -> groups[chanCat].orEmpty()
        }
    }
    val startIdx = remember(chanList, curId) { chanList.indexOfFirst { it.id == curId } }
    val ls = rememberLazyListState()
    LaunchedEffect(chanCat) { ls.scrollToItem(maxOf(startIdx - 2, 0)) }
    val fc = focusedCh ?: curItem
    // Program of the highlighted channel: only after a short pause and not while Up/Down is held (before, every step started a request)
    // T-577: rows and info window follow the time and a guide that arrives later, as in Live TV (T-568)
    val clock = rememberLiveClock()
    val shows by produceState(LiveShows(emptyList()), fc?.id) {
        value = LiveShows(emptyList())
        if (fc == null) return@produceState
        var at = clock.ticks.value
        var guide = Xmltv.logoVersion
        val cached = EpgFull.peek(fc)
        if (cached != null) value = LiveShows(cached)
        else {
            kotlinx.coroutines.delay(250)
            while (LiveHold.active()) kotlinx.coroutines.delay(100)
            value = LiveShows(EpgFull.get(fc))
        }
        var inGuide = Xmltv.hasItem(fc)
        var due = PlayerListLogic.dueAt(value.list.orEmpty(), System.currentTimeMillis() / 1000)
        clock.ticks.collect { tick ->
            if (tick == at) return@collect
            at = tick
            while (LiveHold.active()) kotlinx.coroutines.delay(100)
            val old = value.list.orEmpty()
            val nowSec = System.currentTimeMillis() / 1000
            val version = Xmltv.logoVersion
            val has = Xmltv.hasItem(fc)
            val why = LiveProgramLogic.why(old, due, nowSec, version != guide, has, inGuide)
            guide = version; inGuide = has
            val now = if (why == LiveProgramLogic.Why.NONE) old else LiveProgramLogic.shown(old, EpgFull.get(fc), why, nowSec)
            if (why != LiveProgramLogic.Why.NONE) due = PlayerListLogic.dueAt(now, nowSec)
            if (now.isNotEmpty() || old.isNotEmpty()) value = LiveShows(now)   // a new object: the running show is worked out again
        }
    }
    val fe = shows.list.orEmpty()
    val panelShape = RoundedCornerShape(topEnd = DS.RadiusCapsule, bottomEnd = DS.RadiusCapsule)

    Row(Modifier.fillMaxSize()) {
        if (showCats) {
            Column(
                Modifier.fillMaxHeight().width(300.dp).background(lerp(KeyWell, Color.Black, 0.35f)).touchSwallow().padding(16.dp)   // T-224h (V5)
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) false
                        else if (e.key == Key.DirectionRight) { onShowCats(false); true }
                        else if (e.key == Key.DirectionLeft) true
                        else false
                    },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Kategorien", color = Tok.TextHi, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("OK halten = Kategorie als Favorit", color = PT.T2, fontSize = DS.TextSmall)
                // T-375: scroll to the selected category before focus is requested on it (a row far down is not composed, focus then landed elsewhere)
                val catState = rememberLazyListState()
                LaunchedEffect(Unit) { catState.scrollToItem(maxOf(PlayerOverlayFilterLogic.catRowIndex(chanCat, FAV_CAT, myLists.map { ChannelListLogic.key(it) }, catNames) - 2, 0)) }
                LazyColumn(state = catState) {
                    item {
                        PCatRow("Favoriten", favItems.size, chanCat == FAV_CAT, true, if (chanCat == FAV_CAT) Modifier.focusRequester(catsFocus) else Modifier, null, { onChanCat(FAV_CAT) }) { onShowCats(false) }
                    }
                    items(myLists) { l ->
                        val k = ChannelListLogic.key(l)
                        PCatRow(l.name, ChannelListLogic.resolve(l, byId).size, chanCat == k, false, if (chanCat == k) Modifier.focusRequester(catsFocus) else Modifier, null, { onChanCat(k) }, icon = AIcon.Lists, raw = true) { onShowCats(false) }
                    }
                    item {
                        PCatRow("Alle Sender", liveAll.size, chanCat == LIVE_ALL, false, if (chanCat == LIVE_ALL) Modifier.focusRequester(catsFocus) else Modifier, null, { onChanCat(LIVE_ALL) }) { onShowCats(false) }
                    }
                    items(catNames) { g ->
                        PCatRow(g, groups[g]?.size ?: 0, chanCat == g, g in CatFavs.list, if (chanCat == g) Modifier.focusRequester(catsFocus) else Modifier, { CatFavs.toggle(ctx, g) }, { onChanCat(g) }) { onShowCats(false) }
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxHeight().width(430.dp).clip(panelShape)
                .background(PT.PanelBg).border(DS.Line, PT.PanelBorder, panelShape).touchSwallow().padding(16.dp)   // T-224h (V5)
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) false
                    else if (e.key == Key.DirectionRight && !showCats && !inHeader) { onClose(); true }
                    else if (e.key == Key.DirectionLeft && !showCats && !inHeader) { onShowCats(true); true }
                    else false
                },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconLabel(
                when { chanCat == FAV_CAT -> AIcon.Star; curList != null -> AIcon.Lists; else -> null },
                when { chanCat == FAV_CAT -> "Favoriten"; chanCat == LIVE_ALL -> "Alle Sender"; curList != null -> curList.name; else -> chanCat },
                Tok.TextHi, 23.sp, FontWeight.Bold, iconSize = 22.dp, iconTint = if (chanCat == FAV_CAT) PT.Gold else Color.White,
                raw = curList != null
            )
            val headerItems = listOf(LIVE_ALL, FAV_CAT) + myLists.map { ChannelListLogic.key(it) } + favCats
            val touchList = isTouch()
            LazyRow(Modifier.onFocusChanged { onInHeader(it.hasFocus) }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // T-224h (V7): on touch the category column is opened by this pill (a remote opens it with Left)
                if (touchList) item { FilterPill("Kategorien", showCats, aicon = AIcon.Categories) { onShowCats(true) } }
                itemsIndexed(headerItems) { index, name ->
                    val hl = ChannelLists.byKey(name)
                    FilterPill(
                        if (name == LIVE_ALL) "Alle" else if (name == FAV_CAT) "Favoriten" else hl?.name ?: name, chanCat == name,
                        (if (name == chanCat) Modifier.focusRequester(headerFocus) else Modifier).onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) false
                            else if (ev.key == Key.DirectionDown) { runCatching { chanFocus.requestFocus() }; true }
                            else if (index == 0 && ev.key == Key.DirectionLeft) { onShowCats(true); true }
                            else if (index == headerItems.lastIndex && ev.key == Key.DirectionRight) { onClose(); true }
                            else false
                        },
                        aicon = if (name == FAV_CAT || name in CatFavs.list) AIcon.Star else if (hl != null) AIcon.Lists else null,
                        raw = hl != null
                    ) { onChanCat(name) }
                }
            }
            if (!touchList) Text("OK = ansehen  ·  halten = Favorit  ·  Links = Kategorien", color = PT.T2, fontSize = DS.TextSmall)
            val jumpScope = androidx.compose.runtime.rememberCoroutineScope()
            // T-577 (S7-24): the list has no keys, so only the last favorite takes the cursor with it when it is removed
            val rowFocus = rememberFocusRemove(slotKeeps = true)
            LazyColumn(
                state = ls,
                // Held Up/Down: at most ~9 steps per second and no scroll animation per step (as in Live TV)
                modifier = Modifier.onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && e.nativeKeyEvent.repeatCount > 0) {
                        val now = android.os.SystemClock.uptimeMillis()
                        LiveHold.lastRepeat = now
                        if (now - LiveHold.lastStep < HeldKeyLogic.LIST_STEP_MS) true else { LiveHold.lastStep = now; false }
                    } else false
                }
            ) {
                itemsIndexed(chanList, contentType = { _, _ -> "ch" }) { i, it ->
                    ChannelRow(
                        it, it.id == curId, clock,
                        (if (i == startIdx || (startIdx < 0 && i == 0)) Modifier.focusRequester(chanFocus) else Modifier)
                            .then(if (chanCat == FAV_CAT) rowFocus.target(it.id) else Modifier),
                        onFocus = { onFocusedCh(it); jumpScope.launch { holdJump(ls, i) } },
                        beforeUnfav = { if (chanCat == FAV_CAT) rowFocus.before(chanList.map { c -> c.id }, it.id) { headerFocus.takeFocus() } }
                    ) { onPick(it, chanList) }
                }
            }
        }
        // Program info: flat bar at the bottom over the picture (instead of a big card in the middle of the video)
        Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 28.dp, vertical = 28.dp), contentAlignment = Alignment.BottomCenter) {
            if (fc != null) {
                val nowE = Epg.current(fe)
                Row(
                    Modifier.fillMaxWidth().playerSurface().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(Modifier.size(54.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf2), contentAlignment = Alignment.Center) {
                        val lg = Xmltv.logoFor(fc)
                        if (lg != null) AsyncImage(lg, null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
                        else Text(raw = true, text = fc.title.take(2).uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        if (nowE != null) {
                            val frac = ((System.currentTimeMillis() / 1000 - nowE.start).toFloat() / (nowE.end - nowE.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(raw = true, text = fc.title, color = PT.T2, fontSize = DS.TextHint, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Text("${hhmm(nowE.start)}–${hhmm(nowE.end)}", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold, style = TNUM)
                            }
                            Text(raw = true, text = nowE.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            KeyProgress(frac, false, Modifier.padding(vertical = 4.dp))
                            if (nowE.desc.isNotBlank()) {
                                Text(raw = true, text = nowE.desc, color = Tok.TextMid, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Text(raw = true, text = fc.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Kein Programm für diesen Sender", color = PT.T2, fontSize = DS.TextBody)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PCatRow(
    label: String, count: Int, selected: Boolean, fav: Boolean, modifier: Modifier,
    onFav: (() -> Unit)?, onFocus: () -> Unit, icon: AIcon? = null, raw: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val touch = isTouch()
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().padding(vertical = 2.dp).clip(shape)
                .background(focusFill(f, Color.Transparent)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .favKeys { onFav?.invoke() }
                // T-224h (V7): a tap picks the category (on TV the focus already did); T-224m (V8): long press on touch = long OK
                .tapOrHold(onLong = onFav) { if (touch) onFocus(); onClick() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val ic = if (fav) AIcon.Star else icon
                if (ic != null) AppIcon(ic, if (f) Color.White else if (fav) PT.Gold else PT.T2, size = 17.dp)
                Text(
                    label, color = keyCategoryInk(f, selected), fontSize = 17.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, raw = raw
                )
            }
            Text("$count", color = if (f) Color.White else PT.T2, fontSize = DS.TextSmall, style = TNUM)
        }
    }
}

@Composable
private fun ChannelRow(item: Item, current: Boolean, clock: LiveClock, modifier: Modifier, onFocus: () -> Unit, beforeUnfav: () -> Unit, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    // Cached program at once; otherwise wait briefly and not while Up/Down is held (rows that fly past load nothing)
    // T-577: read again when the running show ends or the guide arrives later ([liveShows], as in Live TV)
    val shows by liveShows(item, clock, restMs = 150)
    val epg = shows.list.orEmpty()
    val nowE = Epg.current(epg)
    // Menu key (if present): favorite and own channel lists. Holding OK = favorite immediately (user's wish).
    var menu by remember { mutableStateOf(false) }
    if (menu) Box { ChannelMenu(item, null, null, beforeUnfav = beforeUnfav) { menu = false } }
    // With own channel lists: choice (favorites or a list); otherwise favorite on/off immediately
    val onLong: () -> Unit = {
        if (ChannelLists.lists.isNotEmpty()) menu = true
        else {
            val on = !Library.isFav(item.id)
            if (!on && f) beforeUnfav()
            Library.toggleFav(ctx, item.id)
            AppToast.show(ctx, Lang.tr(if (on) "Zu Favoriten hinzugefügt" else "Aus Favoriten entfernt"))
        }
    }
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().padding(vertical = 3.dp).heightIn(min = PLAYER_ROW.height.dp).clip(shape)
                .background(if (current && !f) Surf2 else keySurface(f))
                .edgeProgress(nowE?.let { channelProgress(it) }, f)
                .focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .menuKeys(onMenu = { menu = true }, onLong = onLong)
                .tapOrHold(onLong = onLong, onClick = onClick)   // T-224m (V8): long press on touch = long OK
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LogoPlate(Modifier.size(42.dp).clip(RoundedCornerShape(DS.RadiusXs)), DS.Overlay1) {
                val glogo = Xmltv.logoFor(item)   // T-153: guide logo as fallback
                if (glogo != null) AsyncImage(glogo, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
                else Text(raw = true, text = item.title.take(2).uppercase(), color = PT.T2, fontSize = DS.TextBody, fontWeight = FontWeight.Bold)
            }
            ChannelRowLines(
                item, epg, nowE, PLAYER_ROW, if (current && !f) Accent2 else Color.White, if (f) Color.White else PT.T2,
                Modifier.weight(1f).padding(bottom = DS.EdgeProgress), if (current) FontWeight.Bold else FontWeight.SemiBold
            ) {
                if (Catchup.version >= 0 && Catchup.has(item)) AppIcon(AIcon.Catchup, if (f) Color.White else Accent2, size = PLAYER_ROW.icon.dp)
                if (DeadLinks.isDead(item.url)) AppIcon(AIcon.Warning, if (f) Color.White else PT.Gold, size = PLAYER_ROW.icon.dp)
                if (Library.isFav(item.id)) AppIcon(AIcon.Star, if (f) Color.White else PT.Gold, size = PLAYER_ROW.icon.dp)
            }
        }
    }
}

/** T-399: the channel list in the player always uses the small row, whatever the Live TV setting says. */
private val PLAYER_ROW = ChannelRowLogic.dims(ChannelRowLogic.DEFAULT_SIZE)

/**
 * Recently watched channels (wish from the Wishbox): a row in the live controls (OK while watching) to switch back quickly.
 * Uses the existing history ([History]); the current channel is left out. Resolved in one pass over the channels in the
 * background, so opening the controls stays fast with very large playlists.
 */
@Composable
fun RecentChannelsRow(liveAll: List<Item>, curId: String, onPick: (Item) -> Unit) {
    val recent by produceState(emptyList<Item>(), liveAll, curId, History.ids.size) {
        val want = History.ids.toList().filter { it != curId }.take(40)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val pos = HashMap<String, Int>(want.size * 2)
            want.forEachIndexed { i, id -> pos.putIfAbsent(id, i) }
            val out = arrayOfNulls<Item>(want.size)
            for (x in liveAll) { val p = pos[x.id] ?: continue; if (out[p] == null) out[p] = x }
            PrivateCats.filter(out.filterNotNull()).take(10)   // T-563
        }
    }
    // T-577 (S7-24): the row has keys, a removed chip takes the cursor with it: to the neighbour first, from the only chip to the keys
    val chipFocus = rememberFocusRemove()
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    if (recent.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Zuletzt gesehen", color = PT.T2, fontSize = DS.TextHint)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recent, key = { it.id }) { ch ->
                RecentChannelChip(ch, chipFocus.target(ch.id), {
                    chipFocus.before(recent.map { it.id }, ch.id) { fm.moveAway(androidx.compose.ui.focus.FocusDirection.Down) }
                }) { onPick(ch) }
            }
        }
    }
}

@Composable
private fun RecentChannelChip(item: Item, modifier: Modifier, beforeRemove: () -> Unit, onClick: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            // T-495: with the cursor the chip is wide enough for the whole name (before: repeated in a line below the keys)
            modifier.height(touchHeight(46.dp)).widthIn(max = if (f) 420.dp else 240.dp).clip(shape)
                .background(focusFill(f, Surf2)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                // W-009: long OK removes the channel from "Recently watched"
                .favKeys { if (f) beforeRemove(); removeRecent(ctx, item) }
                .tapOrHold(onLong = { removeRecent(ctx, item) }, onClick = onClick)   // T-224m (V8): long press on touch = long OK
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogoPlate(Modifier.size(30.dp).clip(RoundedCornerShape(DS.RadiusBadge))) {
                val lg = Xmltv.logoFor(item)
                if (lg != null) AsyncImage(lg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                else Text(raw = true, text = item.title.take(2).uppercase(), color = Color.White, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold)
            }
            Text(raw = true, text = item.title, color = Color.White, fontSize = DS.TextHint, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
