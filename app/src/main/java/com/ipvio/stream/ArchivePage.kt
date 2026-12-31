package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay

/** What the Archive page remembers while the app runs (not stored): the last channel (its row key) and day. */
private object ArchiveMemory {
    var channel: String? = null
    var day: Long? = null
}

/**
 * Archive page (T-178): past shows of the channels that offer catch-up. Left the channels with their archive length, right a row of
 * days and the shows of the chosen day; OK plays the show from the archive in the player ([onPlay] gets the channel, the show and
 * the channel list for zapping). Data and rules come from [Catchup], [EpgFull.archive] and [ArchiveLogic]; nothing is stored.
 */
@Composable
fun ArchivePage(live: List<Item>, onPlay: (Item, EpgEntry, List<Item>) -> Unit) {
    SideEffect { ContentFocus.tab = MenuLogic.ARCHIVE }
    // Catchup.version changes when the archive details of the playlist arrive
    val version = Catchup.version
    val channels = remember(IdentityKey(live), version) { live.filter { Catchup.has(it) } }
    // T-565: the row key, not the id, says which row is chosen: an address listed twice has two rows with the same id
    val keys = remember(channels) { ArchiveLogic.channelKeys(channels.map { it.id }) }
    var selKey by remember { mutableStateOf(ArchiveMemory.channel) }
    var focusedKey by remember { mutableStateOf<String?>(null) }
    val sel = ArchiveLogic.startChannel(keys, selKey)
    val ch = channels.getOrNull(sel)
    // The shown channel follows the focus after a short pause, so that scrolling the list does not load every channel
    LaunchedEffect(focusedKey) {
        val f = focusedKey
        if (f != null && f != selKey) { delay(250); selKey = f; ArchiveMemory.channel = f }
    }
    val showsReq = remember { FocusRequester() }

    Column(Modifier.fillMaxSize().padding(horizontal = DS.PageX, vertical = DS.PageY)) {
        Text("Archiv", color = Color.White, fontSize = spx(38), fontWeight = FontWeight.ExtraBold)
        Text(
            if (channels.isEmpty()) Lang.tr("Sendungen nachträglich ansehen") else channels.size.toString() + " " + Lang.tr("Sender mit Archiv"),
            color = Muted, fontSize = DS.TextBody, raw = true, modifier = Modifier.padding(top = dpx(4), bottom = dpx(18))
        )
        if (channels.isEmpty() || ch == null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { EmptyState(
                AIcon.Catchup, "Kein Sender mit Archiv",
                "Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter. Wird für einen Sender ein Archiv gemeldet, erscheint er hier."
            ) }
            return@Column
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(dpx(32))) {
            // Channels
            Column(Modifier.width(dpx(440))) {
                Text("Sender", color = Tok.TextMid, fontSize = DS.TextHint, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = dpx(8)))
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(dpx(4))) {
                    itemsIndexed(channels, key = { i, _ -> keys[i] }) { i, c ->
                        ChannelRow(c, i == sel,
                            if (i == sel) Modifier.trackFocus(ContentFocus.req) else Modifier.trackFocus(),
                            onFocus = { if (it) focusedKey = keys[i] },
                            // T-224l (M22): on touch a tap selects the channel at once (nothing is focused); the shows follow
                            onSelect = if (RestTouchLogic.archiveTapSelects(isTouch())) ({ selKey = keys[i]; ArchiveMemory.channel = keys[i] }) else null,
                            toShows = { runCatching { showsReq.requestFocus() }.getOrDefault(false) })
                    }
                }
            }
            // Days and shows of the chosen channel
            ChannelShows(ch, channels, showsReq, onPlay, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ChannelRow(c: Item, selected: Boolean, modifier: Modifier, onFocus: (Boolean) -> Unit, onSelect: (() -> Unit)?, toShows: () -> Boolean) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (f) Color.White else if (selected) Accent2 else Tok.TextHi
    val days = Catchup.of(c)?.days ?: 0
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(dpx(60))).clip(shape)
                .background(keySurface(f)).focusOutline(f, shape).border(DS.Line, if (selected && !f) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused; onFocus(it.isFocused) }
                // Right and OK go to the shows; Left is left to the sidebar
                .onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight && toShows() }
                .clickable { if (onSelect != null) onSelect() else toShows() }
                .padding(horizontal = dpx(14)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            ChannelLogo(Xmltv.logoFor(c), c.title, dpx(36))
            Text(c.title, color = ink, fontSize = spx(19), fontWeight = if (selected || f) FontWeight.Bold else FontWeight.Medium, maxLines = 1, raw = true, modifier = Modifier.weight(1f))
            if (days > 0) Text(days.toString() + " " + Lang.tr(if (days == 1) "Tag" else "Tage"), color = if (f) Color.White else Tok.TextMid, fontSize = DS.TextHint, maxLines = 1, raw = true)
        }
    }
}

@Composable
private fun ChannelShows(ch: Item, channels: List<Item>, showsReq: FocusRequester, onPlay: (Item, EpgEntry, List<Item>) -> Unit, modifier: Modifier) {
    // T-733: read again when a new guide is there, unless the cursor is on a day or a show
    val inside = remember { booleanArrayOf(false) }
    val step by rememberGuideStep { inside[0] }
    val stepSeen = remember(ch.id) { intArrayOf(step) }
    val progs by produceState<List<EpgEntry>?>(null, ch.id, step) {
        if (stepSeen[0] != step) { stepSeen[0] = step; value = GuideStepLogic.keep(value, EpgFull.archive(ch)); return@produceState }
        value = null
        value = EpgFull.archive(ch)
    }
    val now = System.currentTimeMillis() / 1000
    val zone = epgZone()
    val offsetAt = { sec: Long -> zone.getOffset(sec * 1000) / 1000 }
    val days = remember(progs, zone.id) { ArchiveLogic.days(progs.orEmpty(), offsetAt) }
    val today = ArchiveLogic.dayIndex(now, offsetAt(now))
    var dayIdx by remember(ch.id, days) { mutableIntStateOf(ArchiveLogic.startDay(days, ArchiveMemory.day)) }
    val shown = dayIdx.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val names = days.map {
        when (ArchiveLogic.nameKind(it.index, today)) {
            0 -> Lang.tr("Heute"); 1 -> Lang.tr("Gestern"); else -> dayLabel(it.shows.first().start)
        }
    }
    var focusedShow by remember(ch.id) { mutableStateOf<EpgEntry?>(null) }

    Column(modifier.onFocusChanged { inside[0] = it.hasFocus }) {
        when {
            progs == null -> LoadingLine("Lädt …", Modifier.padding(top = dpx(8)))
            days.isEmpty() -> HubEmpty(AIcon.Catchup, "Kein Programm bekannt", "Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.")
            else -> {
                SettingsTabBar(names, shown, selectOnFocus = true) { dayIdx = it; ArchiveMemory.day = days.getOrNull(it)?.index }
                val day = days[shown]
                val shows = day.shows
                LazyColumn(Modifier.weight(1f).padding(top = dpx(10)), verticalArrangement = Arrangement.spacedBy(dpx(2))) {
                    itemsIndexed(shows, key = { i, _ -> day.keys[i] }) { i, e ->
                        ShowRow(e,
                            if (i == 0) Modifier.trackFocus(showsReq) else Modifier.trackFocus(),
                            onFocus = { if (it) focusedShow = e },
                            // T-224l (M22): a long press shows the description of the show (touch has no focus); a tap plays it
                            onHold = if (RestTouchLogic.archiveHoldShowsInfo(isTouch())) ({ focusedShow = e }) else null) { onPlay(ch, e, channels) }
                    }
                }
                // Description of the focused show
                val d = focusedShow?.takeIf { it in shows }
                Column(Modifier.fillMaxWidth().height(dpx(96)).padding(top = dpx(10))) {
                    if (d != null) {
                        Box(Modifier.fillMaxWidth().height(DS.Line).background(DS.Hairline))
                        Text(hhmm(d.start) + " – " + hhmm(d.end) + "  ·  " + d.title, color = Tok.TextHi, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true, modifier = Modifier.padding(top = dpx(10)))
                        if (d.desc.isNotBlank()) Text(d.desc, color = Tok.TextMid, fontSize = DS.TextHint, maxLines = 2, overflow = TextOverflow.Ellipsis, raw = true, modifier = Modifier.padding(top = dpx(4)))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowRow(e: EpgEntry, modifier: Modifier, onFocus: (Boolean) -> Unit, onHold: (() -> Unit)?, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val soft = if (f) Color.White else Tok.TextMid
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(dpx(60))).clip(shape)
                .background(keySurface(f)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; onFocus(it.isFocused) }
                .tapOrHold(onLong = onHold, onClick = onClick)
                .padding(horizontal = dpx(16)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))
        ) {
            Text(hhmm(e.start), color = soft, fontSize = spx(18), maxLines = 1, style = TNUM, raw = true, modifier = Modifier.width(dpx(76)))
            Text(e.title, color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true, modifier = Modifier.weight(1f))
            Text(ArchiveLogic.minutes(e).toString() + " min", color = soft, fontSize = DS.TextHint, maxLines = 1, raw = true)
        }
    }
}
