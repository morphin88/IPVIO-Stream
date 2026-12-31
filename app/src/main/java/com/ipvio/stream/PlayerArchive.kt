package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Archive in the player, built like the channel list: on the left the channels with archive, in the middle the days of the chosen channel,
 * on the right the shows of that day. At the top it always shows which channel and which day is displayed.
 * Left in the left column or Back closes.
 */
@Composable
fun BoxScope.ArchivePanel(
    current: Item?, channels: List<Item>, playingStart: Long?, focus: FocusRequester,
    onClose: () -> Unit, onPlay: (Item, EpgEntry) -> Unit
) {
    val list = remember(channels, current?.id) {
        val c = current?.takeIf { Catchup.has(it) }
        if (c != null && channels.none { it.id == c.id }) listOf(c) + channels else channels
    }
    var selCh by remember { mutableStateOf(current?.takeIf { Catchup.has(it) } ?: list.firstOrNull()) }
    val ch = selCh
    // T-733: read again when a new guide is there, unless the cursor is on a day or a show
    val inDays = remember { booleanArrayOf(false) }
    val inShows = remember { booleanArrayOf(false) }
    val filled = remember { booleanArrayOf(false) }
    val step by rememberGuideStep { (inDays[0] || inShows[0]) && filled[0] }
    val firstStep = remember { step }
    val stepSeen = remember(ch?.id) { intArrayOf(step) }
    val progs by produceState<List<EpgEntry>?>(null, ch?.id, step) {
        if (stepSeen[0] != step) {
            stepSeen[0] = step
            if (ch != null) value = GuideStepLogic.keep(value, EpgFull.archive(ch))
            return@produceState
        }
        value = null
        // T-577 (S7-11): a programme that is already here at once; a channel the cursor only passes asks for nothing
        if (ch != null && ch.id != current?.id && EpgFull.peek(ch) == null) {
            delay(150)
            while (LiveHold.active()) delay(120)
        }
        value = if (ch != null) EpgFull.archive(ch) else emptyList()
    }
    val nowSec = System.currentTimeMillis() / 1000
    val today = dayLabel(nowSec)
    val yesterday = dayLabel(nowSec - 86400)
    // Days (newest first) and shows per day (sorted by time)
    val byDay = remember(progs) { ArchiveDaysLogic.group(progs.orEmpty(), epgZone()) { dayLabel(it) } }   // T-577 (S7-22)
    val days = remember(byDay) { byDay.keys.toList() }
    SideEffect { filled[0] = days.isNotEmpty() }
    var selDay by remember(ch?.id) { mutableStateOf<String?>(null) }
    val day = selDay?.takeIf { it in days } ?: (playingStart?.takeIf { ch?.id == current?.id }?.let { dayLabel(it) }?.takeIf { it in days }) ?: days.firstOrNull()
    val dayProgs = byDay[day].orEmpty()
    fun dayName(d: String) = when (d) { today -> Lang.tr("Heute") + "  ·  " + d; yesterday -> Lang.tr("Gestern") + "  ·  " + d; else -> d }

    val chSel = remember { FocusRequester() }
    val daySel = remember { FocusRequester() }
    val progFirst = remember { FocusRequester() }
    // T-154: list states live here, so a key handler can scroll to the row it wants to focus (a row that is not on screen is not composed)
    val scope = rememberCoroutineScope()
    // The focus is on the loading text of the day column: it moves to the selected day as soon as the days are there
    var pendingDay by remember { mutableStateOf(false) }
    LaunchedEffect(progs, days) {
        if (pendingDay && progs != null) {
            pendingDay = false
            repeat(5) { delay(40); if (daySel.tryFocus()) return@LaunchedEffect }
        }
    }
    val chIdx = list.indexOfFirst { it.id == ch?.id }
    val chState = rememberLazyListState(ArchiveFocusLogic.startIndex(chIdx, 2))
    val dayState = rememberLazyListState()
    val dayIdx = ArchiveFocusLogic.indexOf(days, day)
    // Focus target of the programme column: the playing show, otherwise the newest of the day. The list starts at it, again for every day.
    val progTarget = ArchiveFocusLogic.programmeTarget(dayProgs.map { it.start }, playingStart)
    val progState = remember(day, ch?.id) { LazyListState(ArchiveFocusLogic.startIndex(progTarget, 3)) }
    /**
     * Moves the focus to [req] (row [index] of [state]). True = the key is used: the focus moved, or the row is scrolled into view and
     * focused a moment later. False = no such row: the key is not consumed and the normal focus search runs.
     */
    fun moveFocus(req: FocusRequester, state: LazyListState, index: Int): Boolean {
        if (req.tryFocus()) return true
        if (!ArchiveFocusLogic.canMoveTo(index)) return false
        scope.launch {
            state.scrollToItem(index)
            repeat(5) { delay(40); if (req.tryFocus()) return@launch }
        }
        return true
    }
    // On opening: jump to the running archive show or to the newest show of today (only once)
    var autoDone by remember { mutableStateOf(false) }
    LaunchedEffect(dayProgs) {
        if (!autoDone && dayProgs.isNotEmpty() && ch?.id == current?.id && step == firstStep) {   // T-733: a later guide does not move the cursor
            autoDone = true
            delay(80)
            runCatching { progFirst.requestFocus() }
        }
    }

    val touch = isTouch()
    // T-224h (V6): on touch the screen height is converted to app dp (TV: as before)
    val maxH = PlayerTouchLogic.panelMaxDp(touch, LocalConfiguration.current.screenHeightDp, LocalUiFactor.current, 64, 260).dp
    val w = (LocalConfiguration.current.screenWidthDp - 64).coerceIn(600, 1120).dp
    Column(
        Modifier.align(Alignment.TopEnd).padding(top = PT.MarginY, end = PT.MarginY).width(w).heightIn(max = maxH)
            .playerSurface().touchSwallow().padding(20.dp)   // T-224h (V5)
    ) {
        // Header: which channel, which day
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf2), contentAlignment = Alignment.Center) {
                val lg = ch?.let { Xmltv.logoFor(it) }
                if (lg != null) AsyncImage(lg, null, Modifier.fillMaxSize().padding(5.dp), contentScale = ContentScale.Fit)
                else AppIcon(AIcon.Catchup, Accent2, size = 24.dp)
            }
            Column(Modifier.weight(1f)) {
                Text("Archiv", color = Tok.TextHi, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    raw = true,
                    text = listOfNotNull(ch?.title, ch?.let { Lang.tr("${Catchup.of(it)?.days ?: 0} Tage") }, day?.let { dayName(it) }).joinToString("  ·  "),
                    color = Accent2, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (!touch) Text("Links/Rechts = Spalte  ·  Zurück schließt", color = PT.T2, fontSize = DS.TextSmall, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // 1) Channels with archive
            ArchiveColumn("Sender", Modifier.width(290.dp)) {
                LazyColumn(
                    state = chState,
                    // T-577 (S7-11): reports the held key, as the channel list and the guide do; the key itself is not used up
                    modifier = Modifier.onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && e.nativeKeyEvent.repeatCount > 0) {
                            LiveHold.lastRepeat = android.os.SystemClock.uptimeMillis()
                        }
                        false
                    },
                    contentPadding = PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(list) { _, c ->
                        val sel = c.id == ch?.id
                        ArchiveRow(
                            sel,
                            (if (sel) Modifier.focusRequester(chSel).focusRequester(focus) else Modifier)
                                .onPreviewKeyEvent { e ->
                                    if (e.type != KeyEventType.KeyDown) false
                                    else when (e.key) {
                                        Key.DirectionLeft -> { onClose(); true }
                                        Key.DirectionRight -> moveFocus(daySel, dayState, dayIdx)
                                        else -> false
                                    }
                                },
                            onFocus = { pendingDay = false; if (selCh?.id != c.id) { selCh = c; autoDone = true } },
                            // T-224h (V13): on touch a tap selects the channel (before, only the focus did)
                            onClick = { if (touch) { pendingDay = false; selCh = c; autoDone = true } else moveFocus(daySel, dayState, dayIdx) }
                        ) {
                            LogoPlate(Modifier.size(34.dp).clip(RoundedCornerShape(DS.RadiusXs)), DS.Overlay1) {
                                val glogo = Xmltv.logoFor(c)   // T-153: guide logo as fallback
                                if (glogo != null) AsyncImage(glogo, null, Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Fit)
                                else Text(raw = true, text = c.title.take(2).uppercase(), color = PT.T2, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(raw = true, text = c.title, color = Color.White, fontSize = DS.TextBody, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${Catchup.of(c)?.days ?: 0} Tage", color = PT.T2, fontSize = DS.TextSmall)
                            }
                        }
                    }
                }
            }
            // 2) Days of the channel
            ArchiveColumn("Tag", Modifier.width(210.dp).onFocusChanged { inDays[0] = it.hasFocus }) {
                // T-154: the loading text takes the focus too, so Right from the channels is not lost while the programme loads
                if (progs == null) Text("lädt …", color = PT.T2, fontSize = DS.TextHint, modifier = Modifier.padding(12.dp).focusRequester(daySel).onFocusChanged { if (it.isFocused) pendingDay = true }.focusable())
                else if (days.isEmpty()) Text("Keine vergangenen Sendungen im Programm.", color = PT.T2, fontSize = DS.TextHint, modifier = Modifier.padding(12.dp).focusRequester(daySel).onFocusChanged { if (it.isFocused) pendingDay = true }.focusable())
                else LazyColumn(state = dayState, contentPadding = PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    itemsIndexed(days) { _, d ->
                        val sel = d == day
                        ArchiveRow(
                            sel,
                            (if (sel) Modifier.focusRequester(daySel) else Modifier).onPreviewKeyEvent { e ->
                                if (e.type != KeyEventType.KeyDown) false
                                else when (e.key) {
                                    Key.DirectionLeft -> moveFocus(chSel, chState, chIdx)
                                    Key.DirectionRight -> moveFocus(progFirst, progState, progTarget)
                                    else -> false
                                }
                            },
                            onFocus = { selDay = d },
                            // T-224h (V13): on touch a tap selects the day
                            onClick = { if (touch) selDay = d else moveFocus(progFirst, progState, progTarget) }
                        ) {
                            Text(raw = true, text = dayName(d), color = Color.White, fontSize = DS.TextBody, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
            // 3) Programs of the day
            ArchiveColumn("Sendungen", Modifier.weight(1f).onFocusChanged { inShows[0] = it.hasFocus }) {
                if (dayProgs.isEmpty()) Text(if (progs == null) "lädt …" else "", color = PT.T2, fontSize = DS.TextHint, modifier = Modifier.padding(12.dp))
                else {
                    // Focus on opening: running archive show, otherwise the newest of the day
                    val target = progTarget
                    LazyColumn(
                        state = progState,
                        contentPadding = PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        itemsIndexed(dayProgs) { i, e ->
                            val playing = e.start == playingStart && ch?.id == current?.id
                            ArchiveRow(
                                playing,
                                (if (i == target) Modifier.focusRequester(progFirst) else Modifier).onPreviewKeyEvent { ev ->
                                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) moveFocus(daySel, dayState, dayIdx) else false
                                },
                                onFocus = {},
                                onClick = { if (ch != null) onPlay(ch, e) }
                            ) {
                                Text(raw = true, text = hhmm(e.start), color = Accent2, fontSize = DS.TextBody, fontWeight = FontWeight.Bold, style = TNUM, modifier = Modifier.width(56.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(raw = true, text = e.title, color = Color.White, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (e.desc.isNotBlank()) Text(raw = true, text = e.desc, color = PT.T2, fontSize = DS.TextSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${((e.end - e.start) / 60).coerceAtLeast(1)} Min", color = PT.T2, fontSize = DS.TextSmall)
                                if (playing) AppIcon(AIcon.Play, Accent2, size = 16.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** True when the focus moved; false when the row is not composed yet (the request throws then). */
private fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

@Composable
private fun ArchiveColumn(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(6.dp)) {
        Text(title, color = PT.T2, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 6.dp))
        content()
    }
}

@Composable
private fun ArchiveRow(
    selected: Boolean, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(50.dp)).clip(shape)
                .background(focusFill(f, if (selected) Surf2 else Color.Transparent))
                .focusOutline(f, shape)
                .border(DS.Line, if (selected && !f) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}
