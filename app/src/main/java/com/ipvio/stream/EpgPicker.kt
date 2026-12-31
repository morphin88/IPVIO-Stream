package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * T-153: picks the guide channel of a live channel by hand ("Choose TV guide" in the channel menu). Lists every channel of
 * the loaded XMLTV guide files with name, ID and logo, searchable. "Automatic" removes the choice, "No TV guide" keeps the
 * channel away from the XMLTV guide (the provider's Xtream program still shows).
 */
object EpgPicker {
    /** The channel (and its quality variants) being edited; null = picker closed. */
    var target by mutableStateOf<List<Item>?>(null)

    /** T-728: the channel (and its quality variants) whose time offset is chosen; null = closed. */
    var offsetTarget by mutableStateOf<List<Item>?>(null)

    fun openOffset(item: Item, variants: List<Item> = emptyList()) { offsetTarget = (listOf(item) + variants).distinctBy { it.id } }

    fun open(item: Item, variants: List<Item> = emptyList()) {
        target = (listOf(item) + variants).distinctBy { it.id }
    }
}

/** Drawn once above the screens (MainActivity); shows the picker while [EpgPicker.target] is set. */
@Composable
fun EpgPickerHost(modifier: Modifier = Modifier) {
    val targets = EpgPicker.target ?: return
    val ctx = LocalContext.current
    val ch = targets.first()
    fun close() { EpgPicker.target = null }
    fun choose(guideId: String?) {
        Xmltv.setManual(ctx, targets, guideId)
        close()
        Xmltv.restart(ctx)
        AppToast.show(ctx, Lang.tr("TV-Guide gespeichert, wird neu geladen …"))
    }
    var query by remember { mutableStateOf("") }
    val all by produceState<List<EpgOverrideLogic.GuideChannel>?>(null) { value = withContext(Dispatchers.IO) { Xmltv.guideChannels(ctx) } }
    val finder = remember(all, ch.title) { all?.let { GuideChannelSearch(it, ch.title) } }   // T-567: sorted once, not at every letter
    val shown by produceState(emptyList<EpgOverrideLogic.GuideChannel>(), finder, query) {
        val s = finder ?: return@produceState
        value = withContext(Dispatchers.Default) { s.search(query, check = { ensureActive() }) }
    }
    val multi = remember(all) { all?.let { EpgOverrideLogic.mixesSources(it) } == true }
    val current = Xmltv.manualFor(ch)
    val first = remember { FocusRequester() }
    PageWindow(::close) {
    // T-230 (C2): as soon as it can take the focus; T-601: inside the window, so the request starts when its content exists
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    // T-224e (L7): on touch the scrim closes the picker and the card swallows taps
    Box(modifier.fillMaxSize().background(DS.Scrim).touchScrim { close() }, contentAlignment = Alignment.Center) { CompositionLocalProvider(LocalInWindow provides true) {
        Column(
            Modifier.width(720.dp).fillMaxHeight(0.9f).touchCard().windowSurface().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isTouch()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WindowTitle("TV-Guide wählen", Modifier.weight(1f))
                PillButton("Schließen") { close() }   // T-224e (L7): no Back key on touch needed
            } else WindowTitle("TV-Guide wählen")
            Text(raw = true, text = ch.title, color = Accent2, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.", color = Muted, fontSize = 15.sp)
            Field(query, { query = it }, Lang.tr("Sender im TV-Guide suchen"), phone = PhoneKeyboardLogic.Mode.SHARED)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item(key = "auto") { EpgPickRow(Lang.tr("Automatisch"), Lang.tr("tvg-id oder Name, wie bisher"), null, current == null, Modifier.focusRequester(first)) { choose(null) } }
                item(key = "none") { EpgPickRow(Lang.tr("Kein TV-Guide"), Lang.tr("Nur das Programm des Anbieters"), null, current == EpgOverrideLogic.NONE) { choose(EpgOverrideLogic.NONE) } }
                when {
                    all == null -> item(key = "wait") { LoadingLine("Wird geladen …", Modifier.padding(12.dp)) }
                    all!!.isEmpty() -> item(key = "empty") {
                        Text("Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
                    }
                    else -> items(shown, key = { "g" + it.id }) { g -> EpgPickRow(g.name, EpgOverrideLogic.subLine(g, multi), g.icon, g.id == current) { choose(g.id) } }
                }
            }
        }
    } }
    }
}

/** T-728 (#555): own time offset of the guide for one channel. Every row shows what would be running with it. Drawn like [EpgPickerHost]. */
@Composable
fun EpgOffsetHost() {
    val targets = EpgPicker.offsetTarget ?: return
    val ctx = LocalContext.current
    val ch = targets.first()
    fun close() { EpgPicker.offsetTarget = null }
    val current = Xmltv.offsetOf(ch)
    val shows = remember(ch.id) { Xmltv.asSent(ch) }
    val nowSec = remember { System.currentTimeMillis() / 1000 }
    val at = EpgOffsetLogic.STEPS.indexOf(current).let { if (it < 0) EpgOffsetLogic.STEPS.indexOf(0) else it }
    val state = androidx.compose.foundation.lazy.rememberLazyListState((at - 2).coerceAtLeast(0))
    val first = remember { FocusRequester() }
    PageWindow(::close) {
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    Box(Modifier.fillMaxSize().background(DS.Scrim).touchScrim { close() }, contentAlignment = Alignment.Center) { CompositionLocalProvider(LocalInWindow provides true) {
        Column(
            Modifier.width(720.dp).fillMaxHeight(0.9f).touchCard().windowSurface().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isTouch()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WindowTitle("Zeitversatz im TV-Guide", Modifier.weight(1f))
                PillButton("Schließen") { close() }
            } else WindowTitle("Zeitversatz im TV-Guide")
            Text(raw = true, text = ch.title, color = Accent2, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Wähle die Zeile mit der Sendung, die gerade wirklich läuft. Minus: Das Programm beginnt früher als angezeigt. Plus: später.", color = Muted, fontSize = 15.sp)
            LazyColumn(Modifier.weight(1f), state = state, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(EpgOffsetLogic.STEPS, key = { it }) { min ->
                    EpgPickRow(
                        if (min == 0) Lang.tr("Kein Zeitversatz") else EpgOffsetLogic.label(min),
                        EpgOffsetLogic.runningAt(shows, min, nowSec)?.let { hhmm(it.start + min * 60L) + "  " + it.title } ?: "–",
                        null, min == current, if (min == EpgOffsetLogic.STEPS[at]) Modifier.focusRequester(first) else Modifier
                    ) { Xmltv.setOffset(ctx, targets, min); close(); AppToast.show(ctx, Lang.tr("Zeitversatz gespeichert")) }
                }
            }
        }
    } }
    }
}

@Composable
private fun EpgPickRow(title: String, sub: String, icon: String?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().clip(shape).background(focusFill(f, Color.Transparent)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick).touchTarget().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LogoPlate(Modifier.size(44.dp).clip(shape), DS.Overlay2) {
                if (icon != null) AsyncImage(icon, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
                else if (selected) AppIcon(AIcon.Check, if (f) Color.White else Accent2, size = 20.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = title, color = if (selected && !f) Accent2 else Tok.TextHi, fontSize = 17.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(raw = true, text = sub, color = if (f) Color.White else Tok.TextMid, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selected && icon != null) AppIcon(AIcon.Check, if (f) Color.White else Accent2, size = 20.dp)
        }
    }
}
