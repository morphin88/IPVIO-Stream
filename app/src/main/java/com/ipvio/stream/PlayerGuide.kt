@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.lerp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Shortly after closing a selection window in the guide (Back) do not perform another back step. */
object GuideBack {
    @Volatile var mutedUntil = 0L
    /** Back step of the open guide (the player intercepts the Back key first and calls this). */
    var handler: (() -> Unit)? = null
}

/** Remembers the view of the TV guide (zoom, row height, past shows). */
object GuidePrefs {
    // Default (round 14, user's wish): zoom "Large", row height "Compact"
    var zoom by mutableIntStateOf(2)
    var rowSize by mutableIntStateOf(0)
    var hidePast by mutableStateOf(false)
    private var inited = false

    fun init(c: Context) {
        if (inited) return
        inited = true
        val p = Profiles.sp(c, "ipvio_guide")
        // One-time: new default view (Large / Compact) also for everyone who had already saved
        if (p.getInt("ver", 1) < 2) p.edit().putInt("zoom", 2).putInt("row", 0).putInt("ver", 2).apply()
        zoom = p.getInt("zoom", 2).coerceIn(0, 2)
        rowSize = p.getInt("row", 0).coerceIn(0, 2)
        hidePast = p.getBoolean("past", false)
    }

    fun save(c: Context) {
        Profiles.sp(c, "ipvio_guide").edit()
            .putInt("zoom", zoom).putInt("row", rowSize).putBoolean("past", hidePast).apply()
    }
}

@Composable
fun Guide(
    list: List<Item>, curId: String, focus: FocusRequester, onClose: () -> Unit,
    onArchive: (Item, EpgEntry) -> Unit = { _, _ -> },
    /** All channels (for the categories on the left); default = only the passed list. */
    all: List<Item> = list,
    /** Channel chosen from another category: continue switching with this list. */
    onPickIn: ((Item, List<Item>) -> Unit)? = null,
    /** T-387: opens Settings > Live TV (leaves the player). */
    onSettings: () -> Unit = {},
    onPick: (Item) -> Unit
) {
    val ctx = LocalContext.current
    GuidePrefs.init(ctx)
    val openedAt = remember { System.currentTimeMillis() / 1000 }
    val base = (openedAt - 1800) - ((openedAt - 1800) % 1800)
    // Channels with archive (catchup): this many days can be scrolled back
    val pastDays = remember(list, Catchup.version) { Catchup.maxDays(list) }
    val minStart = base - pastDays * 86400L
    // "Now" moves along: the highlight and the state of the shows are updated every 30 s
    var nowSec by remember { mutableLongStateOf(openedAt) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); nowSec = System.currentTimeMillis() / 1000 } }
    // dp per minute: "Small" shows a good 3 hours at once, "Medium" a good 2 hours
    val zooms = listOf(3.5f, 5f, 8f)
    val rowHeights = listOf(54, 66, 82)
    val dpm = zooms[GuidePrefs.zoom]
    val rowH = textRoom(rowHeights[GuidePrefs.rowSize].dp).value.toInt()
    val maxSpan = 2880L * 60
    var viewMin by remember { mutableIntStateOf(150) }
    var winStart by remember { mutableLongStateOf(base) }
    val touch = isTouch()
    var infoE by remember { mutableStateOf<EpgEntry?>(null) }
    // T-168 (#221): channel shown in the preview window (setting "Vorschau im TV-Guide"; never on a weak device)
    LiveSettings.init(ctx)
    // T-224m (V11): no preview on touch (the header has no picture there, see headerH below)
    val previewOn = !touch && LiveSettings.guidePreview && !DevicePerf.reduceVisuals
    var previewItem by remember { mutableStateOf<Item?>(null) }
    // Starts on the playing channel, so the panel shows it at once instead of the help text
    var infoItem by remember { mutableStateOf(list.firstOrNull { it.id == curId }) }
    var inBlock by remember { mutableStateOf(false) }
    var inCats by remember { mutableStateOf(false) }
    var rowReq by remember { mutableStateOf<FocusRequester?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    // Categories on the left (as in the design): current list, all channels, favorites, own lists, provider groups
    // #216 / T-165: provider groups in the category order of Live TV (CatOrder.version: recompute after a change there)
    // T-525: with tens of thousands of channels the categories take a while. They are built in the background while the player
    // runs ([GuideCatsPrewarm]) and are here in the first frame; only if they are not ready yet do the first one or two stand alone
    val key = guideCatsKey()
    val tail by produceState(GuideCats.peek(all, key), IdentityKey(all), key) {
        value = GuideCats.peek(all, key) ?: withContext(Dispatchers.Default) { GuideCats.build(all, key) }
    }
    val cats = remember(IdentityKey(list), IdentityKey(all), tail) { guideHead(list, all) + tail.orEmpty() }
    var catIdx by remember { mutableIntStateOf(0) }
    val shown = cats.getOrNull(catIdx)?.items ?: list
    val catReq = remember { FocusRequester() }
    val catState = rememberLazyListState()
    val idx = remember(shown, curId) { shown.indexOfFirst { it.id == curId }.coerceAtLeast(0) }
    val ls = key(catIdx) { rememberLazyListState(maxOf(idx - 1, 0)) }
    // Row with the focus (-1 = none yet) and the first/last row requesters for the Up/Down wrap-around (#107)
    var focusedIdx by remember { mutableIntStateOf(-1) }
    val wrapStartReq = remember { FocusRequester() }
    val wrapEndReq = remember { FocusRequester() }

    // T-630: no channel of the shown list has a show: one panel with the way to the settings instead of a line in every row
    var noData by remember { mutableStateOf(false) }
    var noDataFocus by remember { mutableStateOf(false) }
    val setupReq = remember { FocusRequester() }
    // The panel goes away when data arrives: the cursor on its button returns to the channel row
    LaunchedEffect(noData) { if (!noData && noDataFocus) { noDataFocus = false; rowReq?.let { focusGranted(it) } } }

    // Preload program data: first the channels around the current one. T-525: the rows on screen first, 8 at a time, then the
    // rest of the 80 nearest, 3 at a time
    LaunchedEffect(shown, Xmltv.status) {
        noData = false
        if (shown.isEmpty()) return@LaunchedEffect
        val visible = androidx.compose.runtime.snapshotFlow { ls.layoutInfo.visibleItemsInfo.size }.first { it > 0 }
        val order = GuideWindowLogic.nearestFirst(shown.size, idx, GuideWindowLogic.PRELOAD_TOTAL).map { shown[it] }
        var found = false
        for (chunk in GuideWindowLogic.preloadSteps(order, visible)) {
            // No preloading while Up/Down is held: network and parsing would compete with scrolling
            while (LiveHold.active()) delay(150)
            val got = coroutineScope { chunk.map { async { EpgFull.get(it) } }.awaitAll() }
            if (got.any { it.isNotEmpty() }) found = true
        }
        // T-630: not while the guide still loads; channels beyond the preload count through the loaded guide
        while (GuideSetupLogic.loading(Xmltv.busy, Xmltv.status)) delay(500)
        if (!found) found = withContext(Dispatchers.Default) { shown.any { Xmltv.hasItem(it) } }
        noData = GuideSetupLogic.showPanel(shown.size, false, found)
    }

    fun shiftFor(e: EpgEntry) {
        winStart = GuideWindowLogic.startForShow(e.start, e.end, nowSec, viewMin, minStart, base + maxSpan - viewMin * 60L)
    }

    fun jumpNow() {
        winStart = (nowSec - 20 * 60L).coerceIn(minStart, base + maxSpan - viewMin * 60L)
        runCatching { focus.requestFocus() }
    }

    // Focus on a channel cell: info and time window follow only after a short pause. Each shift moves the whole grid and
    // recomposes every visible row; while Down is held this happened on every step. Written only, read in the flow below.
    val rowFocus = remember { mutableStateOf<Pair<EpgEntry?, Item>?>(null) }
    val jumpScope = rememberCoroutineScope()
    // T-168 (#221): "Jetzt" = now in the time, and back to the channel that plays: closes a preview, shows the category with
    // that channel, scrolls to it and puts the focus on its row (the row is composed only after the scroll, so retry briefly)
    fun backToNow() {
        jumpNow()
        if (previewItem != null) { LivePreviewHub.stopNow(); previewItem = null }
        val target = GuideNowLogic.categoryFor(cats.seenAs { c -> c.items.seenAs { it.id } }, catIdx, curId)
        jumpScope.launch {
            if (target != catIdx) { catIdx = target; delay(60) }
            val row = (cats.getOrNull(target)?.items ?: list).indexOfFirst { it.id == curId }.coerceAtLeast(0)
            runCatching { ls.scrollToItem(maxOf(row - 1, 0)) }
            repeat(20) {
                if (focusGranted(focus)) return@launch   // T-568: "not attached yet" is false, not an exception
                delay(30)
            }
        }
    }
    /**
     * T-577: to the chosen category. A category that is scrolled out of its column (after "Jetzt" chose another one) is not composed and
     * refuses the focus: the column scrolls to it first. False = there is no category to go to.
     */
    fun toCategories(): Boolean {
        if (focusGranted(catReq)) return true
        val at = catIdx
        if (at !in cats.indices) return false
        jumpScope.launch {
            catState.scrollToItem(maxOf(at - 1, 0))
            repeat(20) {
                if (focusGranted(catReq)) return@launch
                delay(30)
            }
        }
        return true
    }
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { rowFocus.value }.collectLatest { p ->
            if (p == null) return@collectLatest
            delay(120)
            while (LiveHold.active()) delay(80)
            infoE = p.first; infoItem = p.second
            // Up/Down through the channels: keep the window at "now" instead of centring each channel's show
            // (different show times made the grid and the now line jump with every step)
            winStart = GuideWindowLogic.nowAnchor(nowSec, minStart, base + maxSpan - viewMin * 60L)
        }
    }

    // Back (user's wish, round 14): in the shows → to the channel of this row (whose program you are looking at);
    // in the channel column → to the chosen category; in the categories → close (Left there as well).
    // The player intercepts the Back key and calls this step via GuideBack.handler (before, it closed the guide immediately).
    val backStep by androidx.compose.runtime.rememberUpdatedState<() -> Unit> {
        if (System.currentTimeMillis() >= GuideBack.mutedUntil) when {
            inBlock -> {
                val r = rowReq
                if (r == null || !focusGranted(r)) { if (!toCategories()) onClose() }
            }
            !inCats -> if (!toCategories()) onClose()
            else -> onClose()
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        GuideBack.handler = { backStep() }
        onDispose { GuideBack.handler = null }
    }
    LaunchedEffect(GuidePrefs.zoom) { infoE?.let { shiftFor(it) } }

    if (showSearch) GuideSearchDialog(
        all,
        onPick = { ch -> showSearch = false; val p = onPickIn; if (p != null) p(ch, all) else onPick(ch) },
        onClose = { showSearch = false; GuideBack.mutedUntil = System.currentTimeMillis() + 400 }
    )
    // T-168 (#221): the preview sits behind the dark layer below, in its hole (where the running picture is), muted, no sound track
    previewItem?.takeIf { previewOn }?.let { pv ->
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 24.dp).size(width = 400.dp, height = 225.dp).clip(RoundedCornerShape(DS.RadiusM)).background(Color.Black)) {
                LivePreview(pv, active = true, modifier = Modifier.fillMaxSize(), startDelayMs = 0L)
            }
        }
    }
    // T-224m (V11): on touch the header has no picture and is lower, so at least five channel rows fit below it (TV: 238 dp as before).
    // 110 dp = paddings, time row and key hints of the grid part below.
    val titleH = if (touch) maxOf(58, touchMin().value.toInt()) else 58
    val headerH = PlayerTouchLogic.guideHeaderDp(
        touch, androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp, LocalUiFactor.current, rowH, titleH, 110
    )
    val showDetail = PlayerTouchLogic.guideShowsDetail(touch, headerH, titleH)
    val shade = Look.bg.copy(alpha = 0.97f)
    val ink = guideInk()
    // Top: header + selected show on the left, the running picture on the right (PlayerScreen shrinks it to 400 × 225 dp, top right).
    // Below: categories and program grid across the full width – so several hours are visible at once.
    Column(
        Modifier.fillMaxSize()
            .drawBehind {
                if (touch) { drawRect(shade); return@drawBehind }   // T-224m (V11): no picture hole on touch
                val l = size.width - 424.dp.toPx(); val t = 20.dp.toPx()
                val hole = androidx.compose.ui.geometry.RoundRect(l, t, l + 400.dp.toPx(), t + 225.dp.toPx(), androidx.compose.ui.geometry.CornerRadius(DS.RadiusM.toPx()))
                val path = androidx.compose.ui.graphics.Path().apply {
                    fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                    addRoundRect(hole)
                }
                drawPath(path, shade)
            }
            .padding(start = 24.dp, top = 14.dp, bottom = 10.dp, end = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(headerH.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().padding(end = 20.dp)) {
                // Header: title, date and time, Now and View
                Row(Modifier.fillMaxWidth().height(titleH.dp).zIndex(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("TV-Guide", color = Tok.TextHi, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("Live TV · Jetzt und in den nächsten Stunden", color = Tok.TextMid, fontSize = DS.TextSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    // Date and time are information, not a button: plain text
                    Text(raw = true, text = dayLabel(nowSec) + "  ·  " + hhmm(nowSec), color = Tok.TextHi, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, style = TNUM, maxLines = 1)
                    HeaderKey("Suche", AIcon.Search, showText = touch) { showSearch = true }
                    HeaderKey("Jetzt", AIcon.Pulse, showText = touch) { backToNow() }
                    // T-224h (V5): the guide has no empty area to tap, so touch gets a close button
                    if (touch) HeaderKey("Schließen", AIcon.Close, showText = false) { onClose() }
                    // T-387: quick settings (before: a small window at a gear button). Always the last element of the header
                    QuickSettings { close, leave ->
                        val done = { GuideBack.mutedUntil = System.currentTimeMillis() + 400; close() }
                        GuideQuickSettings(
                            nowText = Lang.tr("Jetzt ${hhmm(nowSec)} · Zeitzone ${epgZone().id} (änderbar unter Einstellungen > Sprache & Region)"),
                            onPreviewOff = { LivePreviewHub.stopNow(); previewItem = null },
                            onClose = done, onAll = { leave(); LivePreviewHub.stopNow(); previewItem = null; onSettings() }
                        )
                    }
                }
                if (showDetail) GuideDetailPanel(infoE, infoItem, nowSec, Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp))
            }
            if (!touch) Spacer(Modifier.width(400.dp))
        }
        Row(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
            // Categories
            LazyColumn(
                Modifier.width(206.dp).fillMaxHeight(), state = catState,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                itemsIndexed(cats) { ci, c ->
                    GuideCatRow(c, ci == catIdx, if (ci == catIdx) Modifier.focusRequester(catReq) else Modifier,
                        onFocus = { inCats = true; inBlock = false; if (catIdx != ci) catIdx = ci }, onLeft = onClose) {
                        // T-224h (V9): on touch a tap picks the category (the category follows the focus on TV; touch has no focus)
                        // T-601: the grid may be scrolled away from that row (it refuses then): scroll to it and ask again
                        if (touch) { inCats = true; catIdx = ci }
                        else jumpScope.launch { askAfterScroll({ focusGranted(focus) }, { ls.scrollToItem(maxOf(idx - 1, 0)) }) { delay(30) } }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                val vm = ((maxWidth - 208.dp).value / dpm).toInt().coerceAtLeast(40)
                SideEffect { if (viewMin != vm) viewMin = vm }
                // T-224h (V10): on touch a horizontal drag moves the time window (to the right = earlier)
                val dragMod = if (!touch) Modifier else Modifier.pointerInput(dpm, minStart) {
                    val pxPerMin = dpm * density
                    detectHorizontalDragGestures { change, dx ->
                        change.consume()
                        winStart = PlayerTouchLogic.dragWindow(winStart, dx, pxPerMin, minStart, base + maxSpan - viewMin * 60L)
                    }
                }
                Column(Modifier.fillMaxSize().then(dragMod)) {
                    Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(raw = true, text = cats.getOrNull(catIdx)?.name?.let { Lang.tr(it) } ?: "", color = Accent2, fontSize = DS.TextSmall,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(208.dp).padding(start = 4.dp, end = 8.dp))
                        Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                            // only the visible time marks (with archive the grid reaches days back)
                            var t = maxOf(minStart, winStart - winStart % 1800 - 3600)
                            val tEnd = minOf(base + maxSpan, winStart + viewMin * 60L + 3600)
                            while (t < tEnd) {
                                val x = (t - winStart) / 60f * dpm
                                if (x > -100f && x < viewMin * dpm + 40f) {
                                    val isDay = SettingsLogic.isMidnight(t, epgZone())
                                    val label = if (isDay) dayLabel(t) else hhmm(t)
                                    Text(
                                        label, color = if (isDay) Accent2 else Tok.TextMid, fontSize = DS.TextSmall,
                                        fontWeight = if (isDay || t % 3600L == 0L) FontWeight.Bold else FontWeight.Medium, style = TNUM,
                                        modifier = Modifier.offset(x = x.dp).align(Alignment.CenterStart)
                                    )
                                }
                                t += 1800
                            }
                            val nx = (nowSec - winStart) / 60f * dpm
                            if (nx > 0f && nx < viewMin * dpm) Box(Modifier.offset(x = (nx - 4f).dp).size(width = 10.dp, height = 5.dp).background(AccentMark).align(Alignment.BottomStart))
                        }
                    }
                    if (shown.isEmpty()) HubEmpty(AIcon.Live, "Keine Sender", "In dieser Kategorie ist kein Sender. Wähle links eine andere.")
                    // Up on the first channel jumps to the last one, Down on the last to the first (#107). Only on a
                    // fresh key press: a held key keeps scrolling normally and does not spin around the list.
                    fun wrapTo(target: Int) {
                        jumpScope.launch {
                            ls.scrollToItem(target)
                            val req = if (target == idx) focus else if (target == shown.lastIndex) wrapEndReq else wrapStartReq
                            // The target row is composed after the scroll; retry briefly until its focus requester is attached
                            repeat(20) {
                                if (focusGranted(req)) return@launch
                                delay(30)
                            }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = ls,
                        // Held Up/Down: at most ~9 steps per second (as in the Live TV list), and rows wait with loading
                        modifier = Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                            if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && e.nativeKeyEvent.repeatCount == 0) {
                                val target = GuideWrapLogic.wrapTarget(focusedIdx, shown.size, e.key == Key.DirectionDown)
                                if (target != null) { wrapTo(target); return@onPreviewKeyEvent true }
                            }
                            if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && e.nativeKeyEvent.repeatCount > 0) {
                                val now = android.os.SystemClock.uptimeMillis()
                                LiveHold.lastRepeat = now
                                if (now - LiveHold.lastStep < HeldKeyLogic.LIST_STEP_MS) true else { LiveHold.lastStep = now; false }
                            } else false
                        }
                    ) {
                        itemsIndexed(shown) { i, ch ->
                            // Focus target of the current channel; the first and last row get their own requesters for the wrap
                            val ownReq = remember { FocusRequester() }
                            val cellReq = when {
                                i == idx -> focus
                                i == shown.lastIndex -> wrapEndReq
                                i == 0 -> wrapStartReq
                                else -> ownReq
                            }
                            GuideRow(
                                ch, ch.id == curId, { winStart }, viewMin, dpm, nowSec, rowH.dp, GuidePrefs.hidePast, cellReq, ink,
                                onInfo = { e -> infoE = e; infoItem = ch },
                                onShift = { e -> shiftFor(e) },
                                onRowFocus = { e -> rowFocus.value = e to ch; jumpScope.launch { holdJump(ls, i) } },
                                onRowHasFocus = { focusedIdx = i },
                                onBlock = { inB, r -> inBlock = inB; inCats = false; rowReq = r; if (inB) rowFocus.value = null },
                                // Left from the channel column: to the categories (before: close)
                                onClose = { if (!toCategories()) onClose() },
                                onArchive = { e -> onArchive(ch, e) },
                                setup = if (noData) setupReq else null,
                                onData = { noData = false },
                                onPick = {
                                    if (GuidePreviewLogic.onOk(previewOn, previewItem?.id, ch.id, curId) == GuidePreviewLogic.Action.PREVIEW) previewItem = ch
                                    else {
                                        LivePreviewHub.stopNow(); previewItem = null   // one connection at a time before the full player opens its own
                                        val p = onPickIn; if (p != null) p(ch, shown) else onPick(ch)
                                    }
                                }
                            )
                        }
                    }
                    // T-630: beside the channel column, so the channels stay usable; Right on a channel goes to the button
                    if (noData) Box(Modifier.fillMaxSize().padding(start = 216.dp)) {
                        HubEmpty(
                            AIcon.Live, "Kein TV-Programm für diese Sender",
                            "Die Sender kannst du trotzdem öffnen. Prüfe die EPG-Adresse in den Einstellungen.",
                            action = "TV-Guide einrichten",
                            actionModifier = Modifier.focusRequester(setupReq)
                                .onFocusChanged { if (it.isFocused) { noDataFocus = true; inBlock = false; inCats = false } else if (noData) noDataFocus = false }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                        if (rowReq?.let { focusGranted(it) } != true) toCategories()
                                        true
                                    } else false
                                }
                        ) { LivePreviewHub.stopNow(); previewItem = null; onSettings() }
                    }
                    }
                }
            }
        }
        // Key hints
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            GuideHint(null, "Sendungen", AIcon.Left, AIcon.Right)
            GuideHint(null, "Sender", AIcon.Up, AIcon.Down)
            // What OK does on the selected show (before a button in the detail field that was dropped for long texts)
            val okText = guideOkAction(infoE, infoItem, nowSec)
            GuideHint("OK", okText)
            if (pastDays > 0) GuideHint(null, "1 Tag", AIcon.Rewind, AIcon.FastForward)
            GuideHint("Zurück", "Sender, Kategorie, schließen")
        }
}
}

/** T-568: true only when [r] took the focus: a row that is not composed yet answers false without an exception. */
private fun focusGranted(r: FocusRequester): Boolean = runCatching { r.requestFocus() }.getOrDefault(false)

/** Colours of the grid, computed once per guide instead of in every show field (a full screen has about a hundred). All opaque: a focused short show lies over its neighbours. */
private class GuideInk(val show: Color, val now: Color, val past: Color, val pastText: Color, val focus: Color)

@Composable
private fun guideInk(): GuideInk {
    val bg = Look.bg; val surf = Surf; val accent = Accent1; val focus = focusFill(true, Surf2)
    return remember(bg, surf, accent, focus) { GuideInk(Surf2, lerp(Surf2, accent, 0.24f), lerp(bg, surf, 0.55f), Tok.TextLow, focus) }
}

/** A category on the left in the TV guide. */
class GuideCat(val name: String, val items: List<Item>, val icon: AIcon?)

/** The categories that need no look through the channels: current list (if different from all) and all channels. */
private fun guideHead(list: List<Item>, all: List<Item>): List<GuideCat> = buildList {
    if (list.size != all.size && list.isNotEmpty()) add(GuideCat("Aktuelle Liste", list, AIcon.Play))
    add(GuideCat("Alle Sender", all, AIcon.Grid))
}

/** What the categories behind the first one or two depend on, apart from the channel list. */
internal data class GuideCatsKey(val favIds: List<String>, val ownLists: List<Pair<String, List<String>>>, val order: Int)

@Composable
private fun guideCatsKey(): GuideCatsKey =
    GuideCatsKey(Library.favs.toList(), ChannelLists.lists.toList().map { it.name to it.ids.toList() }, CatOrder.version)

/** T-525: favorites, own lists and groups of the last channel lists (by object identity), so the guide has them at once. */
internal object GuideCats {
    private val cache = LastResults<List<GuideCat>>(max = 2)
    fun peek(all: List<Item>, key: GuideCatsKey): List<GuideCat>? = cache.peek(all, key)

    /** Builds them unless they are kept. Off the main thread. */
    fun build(all: List<Item>, key: GuideCatsKey): List<GuideCat> =
        cache.get(all, key) { guideTail(all, key.favIds, key.ownLists) { CatOrder.sorted(CatOrder.LIVE, it) } }

    private val prewarmLock = Any()

    /**
     * The same for the preparation in the background: one at a time. An opening guide does not wait here, it builds at its own
     * (normal) priority.
     */
    fun prepare(all: List<Item>, key: GuideCatsKey) { synchronized(prewarmLock) { build(all, key) } }

    fun clear() = cache.clear()
}

/** T-525: time the channel has to play before the categories are prepared. */
private const val GUIDE_PREWARM_DELAY_MS = 3_000L

/**
 * T-525: builds the guide categories of [all] in the background, again when favorites, own lists or the order change. It starts
 * once the channel [plays] and has done so for a moment without a key press, at background priority; every change of [channel]
 * starts the wait again, so fast zapping starts nothing.
 */
@Composable
internal fun GuideCatsPrewarm(all: List<Item>, channel: String, plays: Boolean) {
    val ctx = LocalContext.current
    remember { Library.init(ctx); ChannelLists.init(ctx); CatOrder.init(ctx); 0 }
    val key = guideCatsKey()
    LaunchedEffect(IdentityKey(all), key, channel, plays) {
        if (!plays || GuideCats.peek(all, key) != null) return@LaunchedEffect
        delay(GUIDE_PREWARM_DELAY_MS)
        Calm.await()
        withContext(BgWork.io) { GuideCats.prepare(all, key) }
    }
}

/** Categories for the TV guide: current list (if different from all), all channels, favorites, own lists ([ownLists], name to ids), groups. */
fun guideCategories(
    list: List<Item>, all: List<Item>, favIds: List<String>, ownLists: List<Pair<String, List<String>>>,
    order: (List<String>) -> List<String> = { it }
): List<GuideCat> = guideHead(list, all) + guideTail(all, favIds, ownLists, order)

/** The categories behind the first one or two: favorites, own lists, groups. */
private fun guideTail(
    all: List<Item>, favIds: List<String>, ownLists: List<Pair<String, List<String>>>, order: (List<String>) -> List<String>
): List<GuideCat> {
    val out = ArrayList<GuideCat>()
    val byId = ChannelIndexes.of(all).byId()
    val favs = favIds.mapNotNull { byId[it] }
    if (favs.isNotEmpty()) out.add(GuideCat("Favoriten", favs, AIcon.Star))
    for ((name, ids) in ownLists) {
        val items = ids.mapNotNull { byId[it] }
        if (items.isNotEmpty()) out.add(GuideCat(name, items, AIcon.Lists))
    }
    for ((g, l) in GuideGroupLogic.groups(all, order)) out.add(GuideCat(g, l, null))
    return out
}

@Composable
private fun GuideCatRow(c: GuideCat, selected: Boolean, modifier: Modifier, onFocus: () -> Unit, onLeft: () -> Unit, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val ink = keyCategoryInk(f, selected)   // as in Live TV: plain text, the chosen one in the accent colour
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey)).background(focusFill(f, Color.Transparent)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                // Left in the categories: close the guide (like Back)
                .onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) { onLeft(); true } else false }
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (c.icon != null) AppIcon(c.icon, if (f) ink else if (c.icon == AIcon.Star) DS.Gold else ink, size = 16.dp)
            // Provider names stay as they are; the app's own labels are translated
            Text(c.name, color = ink, fontSize = DS.TextHint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), raw = c.icon == null || c.icon == AIcon.Lists)
            Text(raw = true, text = c.items.size.toString(), color = if (f) ink else Tok.TextLow, fontSize = DS.TextSmall, style = TNUM)
        }
    }
}

@Composable
private fun GuideHint(key: String?, text: String, vararg keys: AIcon) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).background(Surf2).padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (key != null) Text(key, color = Tok.TextHi, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 2.dp))
            for (k in keys) AppIcon(k, Color.White, size = 14.dp)
        }
        Text(text, color = Tok.TextMid, fontSize = DS.TextSmall, maxLines = 1)
    }
}

/**
 * Right column (design picture 3): selected show with status, title, channel · time · duration, description,
 * what OK does (watch / from the archive / remind) and the next shows of the channel.
 */
@Composable
private fun GuideDetailPanel(sel: EpgEntry?, ch: Item?, nowSec: Long, modifier: Modifier) {
    // Channel focused but no show picked (its program was not loaded yet at focus time): show what runs now,
    // or the channel name with "no guide data" instead of the general help text
    val step by rememberGuideStep()   // T-733: a new guide counts here too
    val stepSeen = remember(ch, sel == null) { intArrayOf(step) }
    val loaded by produceState(if (sel == null && ch != null) EpgFull.peek(ch) else null, ch, sel == null, step) {
        if (stepSeen[0] != step) {
            stepSeen[0] = step
            if (sel == null && ch != null) value = GuideStepLogic.keep(value, EpgFull.get(ch))
            return@produceState
        }
        // Reset for the new channel first: the state keeps the previous channel's list when the keys change
        value = if (sel == null && ch != null) EpgFull.peek(ch) else null
        if (sel == null && ch != null && value == null) value = EpgFull.get(ch)
    }
    val e: EpgEntry? = sel ?: loaded?.let { Epg.current(it) }
    Row(
        modifier.clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (ch != null && e == null) {
                Text(raw = true, text = ch.title, color = Tok.TextHi, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (loaded == null) "lädt …" else "Kein Programm verfügbar", color = Tok.TextMid, fontSize = DS.TextHint)
                if (!isTouch()) Text("Zurück: zum Sender, dann zur Kategorie, dann schließen.", color = Tok.TextLow, fontSize = DS.TextSmall)
                return@Column
            }
            if (e == null || ch == null) {
                Text("TV-Guide", color = Tok.TextHi, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                Text(if (isTouch()) "Tippe auf eine Sendung, um zu ihrem Sender zu schalten." else "Wähle eine Sendung mit den Pfeiltasten, OK schaltet auf den Sender.", color = Tok.TextMid, fontSize = DS.TextHint)
                if (!isTouch()) Text("Zurück: zum Sender, dann zur Kategorie, dann schließen.", color = Tok.TextLow, fontSize = DS.TextSmall)
                return@Column
            }
            val isNow = nowSec >= e.start && nowSec < e.end
            val past = e.end <= nowSec
            val untilMin = (e.start - nowSec) / 60
            val archived = past && Catchup.canPlay(ch, e, nowSec)
            val status = when {
                isNow -> "JETZT"
                archived -> "IM ARCHIV"
                past -> "BEENDET"
                untilMin < 180 -> "in $untilMin Min"
                else -> dayLabel(e.start)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeySign(status, fill = if (isNow) Accent1 else DS.SignFill, ink = if (isNow) OnAccent else DS.SignInk)
                Text(raw = true, text = ch.title, color = Tok.TextMid, fontSize = DS.TextSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(raw = true, text = "·  ${hhmm(e.start)} – ${hhmm(e.end)}", color = Tok.TextMid, fontSize = DS.TextSmall, style = TNUM, maxLines = 1)
                Text("·  ${(e.end - e.start) / 60} Min", color = Tok.TextMid, fontSize = DS.TextSmall, maxLines = 1)
                if (Reminders.isSet(ch.id, e.start)) AppIcon(AIcon.Bell, Accent2, size = 14.dp)
            }
            Text(raw = true, text = e.title, color = Tok.TextHi, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (isNow) {
                val frac = ((nowSec - e.start).toFloat() / (e.end - e.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KeyProgress(frac, focused = false, Modifier.weight(1f))
                    Text("noch ${((e.end - nowSec) / 60).coerceAtLeast(0)} Min", color = Accent2, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold, style = TNUM)
                }
            }
            // The whole width belongs to the description (the "Next shows" column was dropped at the user's request)
            if (e.desc.isNotBlank()) Text(raw = true, text = e.desc, color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
        }
    }
}

/** Label for OK in the key help: watch, watch from the archive or set/delete a reminder. */
private fun guideOkAction(e: EpgEntry?, ch: Item?, nowSec: Long): String {
    if (e == null || ch == null) return "Ansehen / Erinnerung"
    return when {
        ReminderLogic.canRemind(e.start, nowSec) -> if (Reminders.isSet(ch.id, e.start)) "Erinnerung löschen" else "Erinnerung setzen"
        e.end <= nowSec && Catchup.canPlay(ch, e, nowSec) -> "Aus dem Archiv ansehen"
        else -> "Ansehen"
    }
}

/** Shape of a channel or show field. */
private val GuideShape = RoundedCornerShape(DS.RadiusBadge)

@Composable
private fun GuideRow(
    ch: Item, current: Boolean, winStart: () -> Long, viewMin: Int, dpm: Float, nowSec: Long, rowH: Dp, hidePast: Boolean,
    cellReq: FocusRequester, ink: GuideInk, onInfo: (EpgEntry?) -> Unit, onShift: (EpgEntry) -> Unit, onRowFocus: (EpgEntry?) -> Unit,
    onBlock: (Boolean, FocusRequester) -> Unit, onClose: () -> Unit, onArchive: (EpgEntry) -> Unit, onPick: () -> Unit,
    /** Focus is on this row (channel cell or one of its shows); used for the Up/Down wrap-around (#107) */
    onRowHasFocus: () -> Unit,
    /** T-630: the button of the "no guide data" panel while it shows; the row then has no line of its own. */
    setup: FocusRequester? = null,
    /** T-630: this row has a show after all. */
    onData: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val cu = remember(ch.id, Catchup.version) { Catchup.of(ch) }
    // null = still loading (shows "loading …" instead of wrongly "No program available")
    // Cached program right away; otherwise wait briefly and not while Up/Down is held (rows that only fly past load nothing)
    // While Up/Down is held even cached rows stay empty: a row with its program builds a dozen focusable fields
    // T-577 (S7-23): a cached program is looked up and cleaned once per row, a loaded one is cleaned off the main thread
    val cached = remember(ch.id) { if (LiveHold.active()) null else EpgFull.peek(ch)?.let { cleanEpg(it) } }
    // T-733: read again when a new guide is there, unless the cursor is on a show of this row
    val onShow = remember { booleanArrayOf(false) }
    val step by rememberGuideStep { onShow[0] }
    val stepSeen = remember(ch.id) { intArrayOf(step) }
    val clean by produceState(cached, ch.id, step) {
        if (stepSeen[0] != step) {
            stepSeen[0] = step
            while (LiveHold.active()) delay(120)
            value = withContext(Dispatchers.Default) { GuideStepLogic.keep(value, cleanEpg(EpgFull.get(ch))) }
            return@produceState
        }
        value = cached ?: if (LiveHold.active()) null else EpgFull.peek(ch)?.let { cleanEpg(it) }
        if (value != null) return@produceState
        delay(150)
        while (LiveHold.active()) delay(120)
        value = withContext(Dispatchers.Default) { cleanEpg(EpgFull.get(ch)) }
    }
    LaunchedEffect(clean) { if (!clean.isNullOrEmpty()) onData() }
    // "Hide past" leaves shows in the archive: they can still be watched
    val entries = remember(clean, hidePast, cu) {
        clean.orEmpty().let { l -> if (hidePast) l.filter { it.end > nowSec || CatchupLogic.canPlay(cu, it.start, it.end, nowSec) } else l }
    }
    val blockReqs = remember(entries) { HashMap<Long, FocusRequester>() }
    // The time window is read as a lambda: moving it only shifts the row content (placement), the shows are not recomposed.
    // Which shows exist in the row changes only when the window crosses a full hour.
    val origin = remember { winStart() }
    val hour by remember { androidx.compose.runtime.derivedStateOf { Math.floorDiv(winStart(), 3600L) } }
    val from = hour * 3600L - 120 * 60L
    val to = hour * 3600L + 3600L + (viewMin + 120) * 60L
    // hasFocus is true for the row's channel cell and for every show block in it
    Row(Modifier.height(rowH).padding(vertical = 3.dp).onFocusChanged { if (it.hasFocus) onRowHasFocus() }) {
        var f by remember { mutableStateOf(false) }
        FocusInkScope(f) {
            Row(
                Modifier.focusRequester(cellReq).width(208.dp).fillMaxHeight().padding(end = 8.dp).clip(GuideShape)
                    .background(if (f) ink.focus else ink.show)
                    .focusOutline(f, GuideShape)
                    .then(if (current && !f) Modifier.border(DS.Line, AccentMark, GuideShape) else Modifier)
                    .onFocusChanged {
                        f = it.isFocused
                        if (it.isFocused) {
                            onBlock(false, cellReq)
                            onRowFocus(Epg.current(entries))
                        }
                    }
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) { onClose(); true }
                        // Right: to the running show (or the next one). The search by position skipped a show that began
                        // before the window, because its block starts under the channel column.
                        else if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) {
                            val target = Epg.current(entries) ?: entries.firstOrNull { it.end > nowSec }
                            val r = target?.let { blockReqs[it.start] }
                            r != null && focusGranted(r) || setup != null && focusGranted(setup)   // T-630: without shows, to the panel
                        } else false
                    }
                    .clickable(onClick = onPick)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LogoPlate(Modifier.size(38.dp).clip(RoundedCornerShape(DS.RadiusBadge))) {
                    val glogo = Xmltv.logoFor(ch)   // T-153: guide logo as fallback
                    if (glogo != null) AsyncImage(glogo, null, Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Fit)
                    else Text(raw = true, text = ch.title.take(2).uppercase(), color = Tok.TextLow, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Text(
                    ch.title, color = if (current && !f) Accent2 else Tok.TextHi, fontSize = DS.TextSmall, lineHeight = 17.sp,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
            val shown = remember(entries, from, to) { entries.filter { it.end > from && it.start < to } }
            if (shown.isEmpty() && setup == null) Text(
                if (clean == null) "lädt …" else "Kein Programm verfügbar", color = Tok.TextLow, fontSize = DS.TextSmall,
                modifier = Modifier.padding(start = 8.dp).align(Alignment.CenterStart)
            )
            Box(Modifier.fillMaxSize().offset { IntOffset(-((winStart() - origin) / 60f * dpm).dp.roundToPx(), 0) }) {
            shown.forEach { e ->
                key(e.start) {
                    val x = (e.start - origin) / 60f * dpm
                    val w = ((e.end - e.start) / 60f * dpm - 3f).coerceIn(3f, 6000f)
                    val isNow = nowSec >= e.start && nowSec < e.end
                    val past = e.end <= nowSec
                    var bf by remember { mutableStateOf(false) }
                    // T-472: not formatted again each time the field gains or loses the focus
                    val times = remember(e, General.timeFmt, General.sys24, General.tzId) { hhmm(e.start) + " – " + hhmm(e.end) }
                    val reminded = Reminders.isSet(ch.id, e.start)
                    val inArchive = past && CatchupLogic.canPlay(cu, e.start, e.end, nowSec)
                    val dw = if (bf) maxOf(w, 200f) else w
                    val frac = if (isNow) ((nowSec - e.start).toFloat() / (e.end - e.start)).coerceIn(0f, 1f) else 0f
                    val req = blockReqs.getOrPut(e.start) { FocusRequester() }
                    FocusInkScope(bf) {
                        Box(
                            // Unbounded: a long show keeps its real width (before, it was cut to the width of the grid area)
                            Modifier.wrapContentWidth(Alignment.Start, unbounded = true).offset(x = x.dp).zIndex(if (bf) 2f else 0f).width(dw.dp).fillMaxHeight().clip(GuideShape)
                                // All fields opaque (round 14): the selected show becomes wider and lies over its neighbors. One plain fill per field and
                                // no line, except on the focus: less to draw while the grid moves (T-391)
                                .background(if (bf) ink.focus else if (isNow) ink.now else if (past && !inArchive) ink.past else ink.show)
                                    .focusOutline(bf, GuideShape)
                                .then(if (bf && Look.focusStyle == FocusLogic.ACCENT) Modifier.border(DS.Border, Accent2, GuideShape) else Modifier)
                                .focusRequester(req)
                                .onPreviewKeyEvent { ev ->
                                    // Seek keys: one day back/forward (quickly to older shows in the archive)
                                    if (ev.type == KeyEventType.KeyDown && (ev.key == Key.MediaRewind || ev.key == Key.MediaFastForward)) {
                                        val want = e.start + (if (ev.key == Key.MediaFastForward) 86400L else -86400L)
                                        val target = entries.minByOrNull { kotlin.math.abs(it.start - want) }
                                        if (target != null && target.start != e.start) {
                                            onShift(target)
                                            scope.launch {
                                                androidx.compose.runtime.withFrameNanos { }
                                                androidx.compose.runtime.withFrameNanos { }
                                                runCatching { blockReqs[target.start]?.requestFocus() }
                                            }
                                        }
                                        return@onPreviewKeyEvent true
                                    }
                                    if (ev.type == KeyEventType.KeyDown && (ev.key == Key.DirectionRight || ev.key == Key.DirectionLeft)) {
                                        val i = entries.indexOfFirst { it.start == e.start }
                                        val ni = i + (if (ev.key == Key.DirectionRight) 1 else -1)
                                        if (ni < 0 || (ev.key == Key.DirectionLeft && GuideWindowLogic.leftGoesToChannel(e.start, winStart()))) {
                                            runCatching { cellReq.requestFocus() }
                                        }
                                        else if (ni <= entries.lastIndex) {
                                            val target = entries[ni]
                                            onShift(target)
                                            scope.launch {
                                                androidx.compose.runtime.withFrameNanos { }
                                                androidx.compose.runtime.withFrameNanos { }
                                                runCatching { blockReqs[target.start]?.requestFocus() }
                                            }
                                        }
                                        true
                                    } else false
                                }
                                .onFocusChanged { bf = it.isFocused; onShow[0] = it.isFocused; if (it.isFocused) { onBlock(true, cellReq); onInfo(e); onShift(e) } }
                                // Later show: OK sets/deletes the reminder (round 14: without a selection window);
                                // in the archive: play the show; otherwise watch the channel
                                // T-701, T-707: holding OK offers to record the show or to save its title as a reminder word
                                .combinedClickable(onLongClick = { PlannedRecordings.asking = ch to e }) {
                                    val n = System.currentTimeMillis() / 1000
                                    if (ReminderLogic.canRemind(e.start, n)) {
                                        val on = Reminders.toggle(ctx, Reminder(ch.id, ch.title, e.title, e.start, e.end))
                                        if (on) Reminders.askPermission(ctx as? android.app.Activity)
                                        android.widget.Toast.makeText(
                                            ctx,
                                            if (on) Lang.tr("Erinnerung gesetzt – ${Reminders.leadMin} Min vorher") else Lang.tr("Erinnerung gelöscht"),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    else if (e.end <= n && CatchupLogic.canPlay(cu, e.start, e.end, n)) onArchive(e)
                                    else onPick()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (reminded) AppIcon(AIcon.Bell, if (bf) Color.White else Accent2, Modifier.align(Alignment.TopEnd), 13.dp)
                            if (inArchive && dw >= 30f) AppIcon(AIcon.Catchup, if (bf) Color.White else Accent2, Modifier.align(Alignment.TopEnd), 13.dp)
                            // Design: title on top, time below
                            // Show that started before the window: title and time move along to the visible start (placement only)
                            if (dw >= 44f) Column(Modifier.offset { IntOffset((GuideWindowLogic.labelShiftMin(winStart(), e.start, e.end) * dpm).dp.roundToPx(), 0) }) {
                                if (dw >= 72f) Text(
                                    e.title, color = if (past && !inArchive && !bf) ink.pastText else Tok.TextHi,
                                    fontSize = DS.TextSmall, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true
                                )
                                Text(
                                    raw = true, text = times, color = if (bf) Color.White else if (past && !inArchive) ink.pastText else Tok.TextMid,
                                    fontSize = 13.sp, lineHeight = 16.sp, style = TNUM, maxLines = 1
                                )
                            }
                            if (isNow) Box(Modifier.align(Alignment.BottomStart).height(3.dp).width((dw * frac).dp).background(if (bf) onFocusInk(if (Look.focusStyle == FocusLogic.ACCENT) Color.White else AccentMark) else AccentMark))
                        }
                    }
                }
            }
            // "Now" line: moves with the row content, the clipping hides it outside the window. T-633: not behind the "no guide data" panel
            if (setup == null) Box(Modifier.offset(x = ((nowSec - origin) / 60f * dpm).dp).width(2.dp).fillMaxHeight().background(AccentMark))
            }
        }
    }
}
