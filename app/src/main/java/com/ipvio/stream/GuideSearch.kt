package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Search inside the TV guide: channel names plus show titles from the loaded XMLTV data (no network). */
object GuideSearchLogic {
    /** [now]: for a channel hit, the show running on that channel right now (null if the guide has none). */
    class Hit(val channel: Item, val entry: EpgEntry?, val now: EpgEntry? = null)

    /**
     * T-567: [titles] keeps the comparison forms of the show titles between two searches. [check] is called every few hundred
     * channels and may throw to end a search nobody waits for any more. [showsOf]: program of a channel.
     */
    fun search(
        channels: List<Item>, query: String, nowSec: Long, limit: Int = 60, maxChannels: Int = 150,
        titles: ShowTitleKeys = ShowTitleKeys(), check: () -> Unit = {}, showsOf: (Item) -> List<EpgEntry> = Xmltv::forItem
    ): List<Hit> {
        val q = ChannelSearch.norm(query)
        if (q.isEmpty()) return emptyList()
        val words = q.split(' ').filter { it.isNotEmpty() }
        val out = ArrayList<Hit>()
        for (c in ChannelSearch.filter(channels, query, check).take(maxChannels)) {
            out.add(Hit(c, null, showsOf(c).firstOrNull { it.start <= nowSec && nowSec < it.end }))
        }
        val shows = ArrayList<Hit>()
        var n = 0
        for (c in channels) {
            if (n++ % ChannelSearch.CHECK_EVERY == 0) check()
            for (e in showsOf(c)) {
                if (e.end <= nowSec - 3600) continue
                val t = titles.of(e.title)
                if (words.all { it in t }) shows.add(Hit(c, e))
            }
            if (shows.size > 600) break
        }
        shows.sortBy { it.entry!!.start }
        out.addAll(shows.take(limit))
        return out
    }
}

@Composable
fun GuideSearchDialog(channels: List<Item>, onPick: (Item) -> Unit, onClose: () -> Unit) {
    var q by remember { mutableStateOf("") }
    // T-224i (D9, M21): on touch the device keyboard is always used and the dialog fits the screen; TV keeps today's dialog
    val touch = isTouch()
    val sysKb = SearchTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, touch)
    val fr = remember { FocusRequester() }
    val kbFirst = remember { FocusRequester() }
    // With the device keyboard setting the text field gets the focus (OK opens Gboard & co.), otherwise the app keyboard
    LaunchedEffect(Unit) { delay(150); runCatching { (if (sysKb) fr else kbFirst).requestFocus() } }
    val titles = remember { ShowTitleKeys() }
    // T-733: searched again when a new guide is there, unless the cursor is on a hit
    val inHits = remember { booleanArrayOf(false) }
    val step by rememberGuideStep { inHits[0] }
    val found by produceState("" to emptyList<GuideSearchLogic.Hit>(), q, step) {
        if (q.isBlank()) { value = q to emptyList(); return@produceState }
        delay(250)
        // T-567: the next letter ends the pass over all channels instead of letting it run on beside the new one
        value = q to withContext(Dispatchers.Default) { GuideSearchLogic.search(channels, q, System.currentTimeMillis() / 1000, titles = titles, check = { ensureActive() }) }
    }
    val (searched, hits) = found
    AppDialog(onClose) {
        Column(
            (if (SearchTouchLogic.guideDialogFillsScreen(touch)) Modifier.fillMaxSize().padding(12.dp) else Modifier.padding(horizontal = 24.dp, vertical = 16.dp).fillMaxWidth().heightIn(max = 640.dp)).windowSurface().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (touch) androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WindowTitle("Im TV-Guide suchen", Modifier.weight(1f))
                PillButton("Schließen") { onClose() }   // T-224i (M21): no Back key needed on touch
            } else WindowTitle("Im TV-Guide suchen")
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!sysKb) SearchKeyboard(
                Modifier.width(430.dp),
                onKey = { q = (q + it).take(40) },
                onSpace = { if (q.isNotEmpty() && !q.endsWith(" ")) q += " " },
                onDelete = { q = q.dropLast(1) },
                onClear = { q = "" },
                onPhone = null, onVoice = null,
                firstKey = kbFirst, onFocusChange = {}, onRight = { false }
            )
            androidx.compose.foundation.layout.Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(q, { q = it.take(40) }, "Sender oder Sendung", inner = Modifier.focusRequester(fr), autoOpen = false, phone = PhoneKeyboardLogic.Mode.SHARED)
            // The hits belong to [searched]: while a new text is still searched it says so instead of "No hits"
            if (q.isNotBlank() && searched != q) LoadingLine("Suche …")
            else if (q.isNotBlank() && hits.isEmpty()) HubEmpty(AIcon.Search, "Keine Treffer", "Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.")
            LazyColumn(Modifier.weight(1f).onFocusChanged { inHits[0] = it.hasFocus }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(hits) { _, h ->
                    var f by remember { mutableStateOf(false) }
                    val e = h.entry
                    // Channel hit: what runs right now. XMLTV first (h.now), otherwise the cached/Xtream lookup (only for rows that are on screen)
                    // T-567: a new search can put another channel in this row, which starts again with its own show
                    val nowShow by key(h.channel.id, e == null, h.now) {
                        produceState(h.now, step) {
                            if (e == null && value == null) value = runCatching { Epg.current(Epg.now(h.channel)) }.getOrNull()
                        }
                    }
                    FocusInkScope(f) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey))
                                .background(keySurface(f)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                                .onFocusChanged { f = it.isFocused }
                                .clickable { onPick(h.channel) }
                                .touchTarget()   // T-224i
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(raw = true, text = e?.title ?: h.channel.title, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                raw = true,
                                text = if (e == null) h.channel.group + (nowShow?.let { "  ·  " + Lang.tr("Jetzt") + ": " + it.title + "  " + hhmm(it.start) + " - " + hhmm(it.end) } ?: "") else h.channel.title + "  ·  " + dayLabel(e.start) + " " + hhmm(e.start) + " - " + hhmm(e.end),
                                color = if (f) Color.White else Tok.TextMid, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }
}

