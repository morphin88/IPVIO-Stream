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
import kotlinx.coroutines.withContext

/**
 * T-153: picks the guide channel of a live channel by hand ("Choose TV guide" in the channel menu). Lists every channel of
 * the loaded XMLTV guide files with name, ID and logo, searchable. "Automatic" removes the choice, "No TV guide" keeps the
 * channel away from the XMLTV guide (the provider's Xtream program still shows).
 */
object EpgPicker {
    /** The channel (and its quality variants) being edited; null = picker closed. */
    var target by mutableStateOf<List<Item>?>(null)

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
    androidx.activity.compose.BackHandler { close() }
    var query by remember { mutableStateOf("") }
    val all by produceState<List<EpgOverrideLogic.GuideChannel>?>(null) { value = withContext(Dispatchers.IO) { Xmltv.guideChannels(ctx) } }
    val shown by produceState(emptyList<EpgOverrideLogic.GuideChannel>(), all, query) {
        val a = all ?: return@produceState
        value = withContext(Dispatchers.Default) { EpgOverrideLogic.search(a, query, ch.title) }
    }
    val multi = remember(all) { all?.let { EpgOverrideLogic.mixesSources(it) } == true }
    val current = Xmltv.manualFor(ch)
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(100)) { runCatching { first.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
    // T-224e (L7): on touch the scrim closes the picker and the card swallows taps
    Box(modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).touchScrim { close() }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(720.dp).fillMaxHeight(0.9f).touchCard().clip(RoundedCornerShape(DS.RadiusPanel)).background(Surf.copy(alpha = 0.98f)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isTouch()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TV-Guide wählen", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                PillButton("Schließen") { close() }   // T-224e (L7): no Back key on touch needed
            } else Text("TV-Guide wählen", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(raw = true, text = ch.title, color = Accent2, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.", color = Muted, fontSize = 15.sp)
            Field(query, { query = it }, Lang.tr("Sender im TV-Guide suchen"))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item(key = "auto") { EpgPickRow(Lang.tr("Automatisch"), Lang.tr("tvg-id oder Name, wie bisher"), null, current == null, Modifier.focusRequester(first)) { choose(null) } }
                item(key = "none") { EpgPickRow(Lang.tr("Kein TV-Guide"), Lang.tr("Nur das Programm des Anbieters"), null, current == EpgOverrideLogic.NONE) { choose(EpgOverrideLogic.NONE) } }
                when {
                    all == null -> item(key = "wait") { Text("Wird geladen …", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(12.dp)) }
                    all!!.isEmpty() -> item(key = "empty") {
                        Text("Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(12.dp))
                    }
                    else -> items(shown, key = { "g" + it.id }) { g -> EpgPickRow(g.name, EpgOverrideLogic.subLine(g, multi), g.icon, g.id == current) { choose(g.id) } }
                }
            }
        }
    }
}

@Composable
private fun EpgPickRow(title: String, sub: String, icon: String?, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusCard)
    Row(
        modifier.fillMaxWidth().clip(shape).background(if (f) DS.FocusFill else Color.Transparent)
            .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick).touchTarget().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(44.dp).clip(shape).background(DS.Overlay2), contentAlignment = Alignment.Center) {
            if (icon != null) AsyncImage(icon, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
            else if (selected) AppIcon(AIcon.Check, if (f) DS.FocusInk else Accent2, size = 20.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(raw = true, text = title, color = if (f) DS.FocusInk else Color.White, fontSize = 17.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(raw = true, text = sub, color = if (f) DS.FocusInk else Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected && icon != null) AppIcon(AIcon.Check, if (f) DS.FocusInk else Accent2, size = 20.dp)
    }
}
