package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The channels of the window: [ordered] = the whole playlist (chosen and sports channels first), [plain] = shown without a search. */
private class PickPool(val ordered: List<Item>, val plain: List<Item>)

/**
 * T-490: choose channels by hand for a game. A search over every channel of the playlist (sports channels first) with the
 * category, the running show and the next one on every row. OK ticks a channel on or off and the window stays; Back empties
 * the search first, then closes.
 */
@Composable
internal fun ChannelPicker(g: SportData.Game, live: List<Item>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    // Which channels were chosen when the window opened: they stand first; ticking later does not move rows
    val atOpen = remember { SportFix.ids(g) }
    // T-232, T-278: the sports channels and the order of the list are built in the background, never while composing
    val pool by produceState<PickPool?>(null, IdentityKey(live)) {
        value = withContext(Dispatchers.IO) {   // T-337: waits for the filter lock, so not on the Default pool
            val sports = SportWatch.sportChannelsInBackground(live)
            val ordered = SportChannelPickLogic.order(atOpen, sports, live) { it.id }
            PickPool(ordered, SportChannelPickLogic.withoutSearch(ordered, atOpen, sports) { it.id })
        }
    }
    var query by remember { mutableStateOf("") }
    // The searchable texts of every channel: once per channel list, at the first letter of a search
    val wanted = query.isNotBlank()
    val hay by produceState<SportPickTexts<Item>?>(null, pool, wanted) {
        val p = pool
        if (wanted && p != null && value?.of(p.ordered) == null) value = withContext(Dispatchers.Default) { SportPickTexts(p.ordered) { SportShowGroupLogic.haystack(listOf(it.title, it.group)) } }
    }
    val found by produceState<Pair<String, List<Item>>?>(null, pool, hay, query) {
        val p = pool
        val h = p?.let { hay?.of(it.ordered) }   // T-594: null = texts of an older channel list
        val q = query
        if (q.isBlank() || p == null || h == null) return@produceState
        delay(150)
        value = q to withContext(Dispatchers.Default) { SportChannelPickLogic.search(p.ordered, h, q) }
    }
    val rows: List<Item>? = if (query.isBlank()) pool?.plain else found?.second
    val keys = remember(rows) { LazyKeysLogic.uniqueBy(rows.orEmpty()) { it.id } }
    val list = rememberLazyListState()
    LaunchedEffect(rows) { if (rows != null) list.scrollToItem(0) }
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); nowSec = System.currentTimeMillis() / 1000 } }
    val search = remember { FocusRequester() }
    val touch = isTouch()
    LaunchedEffect(Unit) { if (!touch) focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { search.requestFocus() }.getOrDefault(false) } }
    val chosen = SportFix.ids(g)

    AppDialog({ if (query.isNotEmpty()) { query = ""; runCatching { search.requestFocus() } } else onClose() }) {
        WindowCard(760.dp, gap = 6.dp, padding = PaddingValues(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Sender zuordnen", color = Tok.TextHi, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(raw = true, text = gameTitle(g), color = Tok.TextLow, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (chosen.isNotEmpty()) Text(raw = true, text = Lang.tr("{0} zugeordnet").replace("{0}", chosen.size.toString()), color = Accent2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                HubChip("Fertig", null, false, translate = true) { onClose() }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(
                    query, { query = it }, "Sender oder Kategorie suchen …", modifier = Modifier.weight(1f), inner = Modifier.focusRequester(search),
                    height = touchHeight(32.dp), textSize = 13.sp, padStart = 10.dp, leading = { AppIcon(AIcon.Search, Tok.TextLow, size = 15.dp) },
                    phone = PhoneKeyboardLogic.Mode.SHARED
                )
                val spoken = Lang.tr("Suche löschen")
                HubKey({ query = ""; runCatching { search.requestFocus() } }, Modifier.size(touchHeight(32.dp)).semantics { contentDescription = spoken }, fill = Surf2) {
                    AppIcon(AIcon.Close, if (query.isEmpty()) hubLow() else hubHi(), size = 15.dp)
                }
            }
            if (rows == null) HubLoading("Lade …")
            else if (rows.isEmpty()) Text(if (query.isBlank()) "Keine Sender in der Playlist." else "Keine Treffer", color = Tok.TextLow, fontSize = 13.sp, modifier = Modifier.padding(6.dp))
            LazyColumn(Modifier.weight(1f, fill = false), state = list, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val channels = rows.orEmpty()
                items(channels.size, key = { keys[it] }) { i ->
                    val c = channels[i]
                    PickRow(c, c.id in chosen, nowSec) { SportFix.toggle(ctx, g, c.id) }
                }
            }
        }
    }
}

/** One channel: logo, name and category, the running show with time and progress, the next one; a tick when it is chosen. */
@Composable
private fun PickRow(c: Item, chosen: Boolean, nowSec: Long, onClick: () -> Unit) {
    val epg = remember(c.id, Xmltv.channelCount, nowSec / 60) { Xmltv.forItem(c) }
    val now = epg.firstOrNull { it.start <= nowSec && it.end > nowSec }
    val next = epg.firstOrNull { it.start >= (now?.end ?: nowSec) }
    val frac = now?.let { SportFilterLogic.progress(it.start, it.end, nowSec) }
    val touch = isTouch()
    HubKey(onClick, Modifier.fillMaxWidth().semantics { selected = chosen }, fill = if (chosen) Surf2 else Surf, alignment = Alignment.CenterStart) {
        val focused = LocalHubFocus.current
        Row(
            Modifier.fillMaxWidth().edgeProgress(frac, focused).padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!DevicePerf.reduceVisuals) ChannelLogo(Xmltv.logoFor(c), c.title, 40.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(raw = true, text = c.title, color = hubHi(), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (c.group.isNotBlank()) Text(raw = true, text = c.group, color = hubLow(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                }
                if (now == null && next == null) Text("Kein Programm für diesen Sender", color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (now != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(raw = true, text = now.title, color = hubHi(), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(raw = true, text = ChannelRowLogic.time(hhmm(now.start), hhmm(now.end)), color = hubLow(), fontSize = 12.sp, style = TNUM, maxLines = 1)
                }
                // What is shown right now, in words, for the row under the cursor (on touch there is none, so always one line)
                if (now != null && now.desc.isNotBlank() && (focused || touch))
                    Text(raw = true, text = now.desc, color = hubLow(), fontSize = 12.sp, maxLines = if (touch) 1 else 2, overflow = TextOverflow.Ellipsis)
                if (next != null) Text(raw = true, text = hhmm(next.start) + "  " + next.title, color = hubLow(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (DeadLinks.isDead(c.url)) AppIcon(AIcon.Warning, if (focused) androidx.compose.ui.graphics.Color.White else DS.Warning, size = 15.dp)
            if (chosen) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AppIcon(AIcon.Check, hubMark(), size = 18.dp)
                Text("Zugeordnet", color = hubMark(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
