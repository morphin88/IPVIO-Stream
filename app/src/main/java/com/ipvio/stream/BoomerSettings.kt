package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * T-389: settings of the simple mode. They open in the Appearance studio with the real simple screen next to them ([BoomerRail]);
 * only the PIN entry is a page of the settings list.
 */
@Composable
internal fun BoomerPage(ctx: Context, onExit: () -> Unit) {
    var err by remember { mutableStateOf<String?>(null) }
    fun open() { onExit(); ViewLive.open(StudioLogic.BOOMER, MenuLogic.SETTINGS) }
    if (!BoomerExitLogic.lockShown(Parental.pinSet, Boomer.lock)) { LaunchedEffect(Unit) { open() }; return }
    PinPad("PIN eingeben", "Gib die PIN ein, um den Einfachen Modus einzurichten.", err, { if (Parental.verify(ctx, it)) open() else err = Parental.pinError() }, onExit)
}

/** The three steps: what is shown, how large, protection and start. */
@Composable
internal fun BoomerRail(st: StudioState) {
    val ctx = st.ctx
    // 1 = choose channels, 2 = choose movies and series, 3 = new PIN
    var window by remember { mutableIntStateOf(0) }

    StudioHeading("1. Was ist zu sehen?")
    val order = BoomerLayout.order; val hidden = BoomerLayout.hidden
    val shown = BoomerLogic.shown(order, hidden)
    BoomerLogic.order(order).forEachIndexed { i, id ->
        val b = BoomerLayout.block(id) ?: return@forEachIndexed
        key(id) {
            val canHide = BoomerLogic.canHide(id, order, hidden)
            StudioBlock(
                id, b.title, id in shown, canGrab = true, canHide = canHide, position = i, note = if (canHide) null else "Immer sichtbar",
                info = StudioInfo(b.title, StudioLogic.block(id), blockKeys(st)) { listOfNotNull(b.sub, if (id in shown && ViewLive.missing) EMPTY_NOW else null) },
                onMove = { d -> BoomerLayout.set(ctx, BoomerLogic.move(BoomerLayout.order, id, d)) },
                onToggle = { BoomerLayout.set(ctx, BoomerLayout.order, BoomerLogic.setShown(id, id !in BoomerLogic.shown(BoomerLayout.order, BoomerLayout.hidden), BoomerLayout.hidden)) }
            )
        }
    }
    if (st.touch) Hint(TOUCH_BLOCKS)
    val auto = "Ohne Auswahl zeigt der Einfache Modus deine Favoriten."
    fun count(n: Int) = Lang.tr("Ausgewählt") + ": " + n
    StudioCommand("Sender auswählen", StudioLogic.block(BoomerLogic.TV), listOf(count(Boomer.custom.size), auto)) { window = 1 }
    StudioCommand("Filme und Serien auswählen", StudioLogic.block(BoomerLogic.FILMS), listOf(count(Boomer.vod.size), auto)) { window = 2 }

    StudioHeading("2. Wie groß?")
    StudioChoice(
        "Größe von Kacheln und Schrift", listOf("Groß", "Sehr groß"), Boomer.size, StudioLogic.TOP, listOf("„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.")
    ) { Boomer.setSize(ctx, it) }
    StudioSwitch("Logos und Bilder zeigen", Boomer.logos, StudioLogic.TOP, listOf("Aus = nur der Name in großer Schrift.")) { Boomer.setLogos(ctx, it) }

    StudioHeading("3. Schutz und Start")
    val locked = BoomerExitLogic.lockShown(Parental.pinSet, Boomer.lock)
    val lockLines = listOf("An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.")
    // Without a PIN the switch leads to the PIN entry first; it is on only when a PIN really exists
    if (Parental.pinSet) StudioSwitch("PIN beim Beenden", locked, StudioLogic.TOP, lockLines) { Boomer.setLock(ctx, it) }
    else StudioCommand("PIN beim Beenden", StudioLogic.TOP, lockLines) { window = 3 }
    AutoStartRow(ctx)
    val wayOut = if (st.touch) "Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren."
        else "Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten."
    StudioAction("Einfachen Modus starten", AIcon.Play, true, Modifier.fillMaxWidth(), StudioInfo("Einfachen Modus starten", StudioLogic.TOP) { listOf(wayOut) }) {
        // Remembered as it is now: a PIN that is set later for other reasons does not lock the way out unasked
        Boomer.setLock(ctx, locked)
        ViewLive.close()
        Boomer.setEnabled(ctx, true)
        if (!canStartFromBoot(ctx)) openOverlaySettings(ctx)
    }
    when (window) {
        1, 2 -> BoomerPicker(st, vod = window == 2) { window = 0 }
        3 -> NewPinWindow(ctx, onDone = { window = 0; Boomer.setLock(ctx, true) }) { window = 0 }
    }
}

/** Starts with the TV: ready, or the missing permission. OK checks again and opens the system page if it is still missing. */
@Composable
private fun AutoStartRow(ctx: Context) {
    var tick by remember { mutableIntStateOf(0) }
    val granted = rememberBootPermission(ctx, tick)
    StudioCommand(
        if (granted) "Automatischer Start nach dem Einschalten: bereit" else "Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt", StudioLogic.TOP,
        listOf("Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.")
    ) { tick++; reportOverlayState(ctx); if (!canStartFromBoot(ctx)) openOverlaySettings(ctx) }
}

/** A window over the studio in the density, direction and look of the app (a dialog starts with those of the system). */
@Composable
private fun StudioWindow(onClose: () -> Unit, content: @Composable () -> Unit) {
    AppDialog(onClose, DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Box(Modifier.fillMaxSize().background(Bg)) { content() }
    }
}

/** Sets the PIN of the profile (the same one as for the parental controls), entered twice. */
@Composable
private fun NewPinWindow(ctx: Context, onDone: () -> Unit, onClose: () -> Unit) = StudioWindow(onClose) {
    var first by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        val before = first
        if (before == null) PinPad("Neue PIN festlegen", "Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.", err, { first = it; err = null }, onClose)
        else key(before) {
            PinPad("PIN bestätigen", "Gib die PIN noch einmal ein.", null, { if (it == before) { Parental.setPin(ctx, it); onDone() } else { err = "Die PINs stimmen nicht überein"; first = null } }, { first = null })
        }
    }
}

private const val PICK_ALL = "*all"
private const val PICK_CHOSEN = "*sel"

/**
 * Full-screen selection: the whole channel list (or all movies and series) with logos, filtered by category. OK selects an entry or removes it
 * again. "Selected" shows the choice in its order; OK there moves or removes an entry. "Done" closes.
 */
@Composable
private fun BoomerPicker(st: StudioState, vod: Boolean, onClose: () -> Unit) = StudioWindow(onClose) {
    val ctx = st.ctx
    val all = PlaylistStore.channels
    val list = remember(all, vod) { all.filter { (it.kind == Kind.LIVE) != vod } }
    val byId = remember(list) { list.associateBy { it.id } }
    val sel = if (vod) Boomer.vod else Boomer.custom
    val chosen = sel.toSet()
    var cat by remember { mutableStateOf(PICK_ALL) }
    val groups by produceState(emptyList<String>(), list) {
        value = withContext(Dispatchers.Default) { list.map { it.group }.filter { it.isNotBlank() }.distinct().take(300) }
    }
    val order = if (cat == PICK_CHOSEN) sel.toList() else emptyList()
    val shown = remember(list, cat, order) {
        when (cat) {
            PICK_ALL -> list
            PICK_CHOSEN -> order.mapNotNull { byId[it] }
            "*movies" -> list.filter { it.kind == Kind.MOVIE }
            "*series" -> list.filter { it.kind == Kind.SERIES }
            else -> list.filter { it.group == cat }
        }
    }
    fun set(ids: List<String>) = st.change(if (vod) "boomer:films" else "boomer:tv") { if (vod) Boomer.setVod(ctx, ids) else Boomer.setCustom(ctx, ids) }
    val doneReq = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { doneReq.requestFocus() }.getOrDefault(false) } }
    Column(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, top = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (vod) "Filme und Serien auswählen" else "Sender auswählen", color = Color.White, fontSize = DS.TextSection, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Lang.tr("Ausgewählt") + ": " + sel.size + "   ·   " + Lang.tr("OK wählt aus oder nimmt wieder heraus"), color = Tok.TextMid, fontSize = DS.TextBody, raw = true)
            }
            PillButton("Fertig", light = true, modifier = Modifier.focusRequester(doneReq)) { onClose() }
        }
        PillRow {
            if (!vod) {
                PillButton("Aus Favoriten übernehmen") { set(Library.favs.filter { it in byId }) }
                // The row as it is now (also the automatic one) plus the last channels
                PillButton("Zuletzt gesehene dazu") { set(BoomerLogic.tiles(list, Library.favs, History.ids, Boomer.custom).map { it.id } + History.ids.filter { it in byId }.take(8)) }
                if (ChannelLists.lists.isNotEmpty()) Box {
                    var open by remember { mutableStateOf(false) }
                    PillButton("Aus Senderliste …") { open = true }
                    if (open) OptionPopup(ChannelLists.lists.map { it.name }, -1, { open = false }) { i -> ChannelLists.lists.getOrNull(i)?.let { l -> set(l.ids.filter { it in byId }) }; open = false }
                }
            }
            if (sel.isNotEmpty()) ConfirmPill("Auswahl löschen") { set(emptyList()); if (!st.touch) runCatching { doneReq.requestFocus() } }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item { ChoiceChip("Alle", cat == PICK_ALL) { cat = PICK_ALL } }
            item { ChoiceChip("Ausgewählte", cat == PICK_CHOSEN) { cat = PICK_CHOSEN } }
            if (vod) {
                item { ChoiceChip("Filme", cat == "*movies") { cat = "*movies" } }
                item { ChoiceChip("Serien", cat == "*series") { cat = "*series" } }
            }
            itemsIndexed(groups, key = { i, g -> g + "#" + i }) { _, g -> ChoiceChip(g, cat == g) { cat = g } }
        }
        if (shown.isEmpty()) {
            Text(if (cat == PICK_CHOSEN) "Noch nichts ausgewählt." else "Hier gibt es nichts.", color = Color.White, fontSize = 20.sp)
            if (cat == PICK_CHOSEN) Text("Ohne Auswahl zeigt der Einfache Modus deine Favoriten.", color = Tok.TextMid, fontSize = DS.TextBody)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            // The chosen entries keep their row (and the focus) while they move; the whole list can hold an id twice
            itemsIndexed(shown, key = { i, it -> if (cat == PICK_CHOSEN) it.id else it.id + "#" + i }) { _, it ->
                Box {
                    var menu by remember { mutableStateOf(false) }
                    PickRow(it, it.id in chosen) { if (cat == PICK_CHOSEN) menu = true else set(if (it.id in chosen) sel - it.id else sel + it.id) }
                    if (menu) OptionPopup(listOf("Nach links schieben", "Nach rechts schieben", "Entfernen"), -1, { menu = false }) { i ->
                        menu = false
                        val at = sel.indexOf(it.id); val to = at + (if (i == 0) -1 else 1)
                        if (i == 2) { set(sel - it.id); if (!st.touch) runCatching { doneReq.requestFocus() } }
                        else if (at >= 0 && to in sel.indices) set(sel.toMutableList().apply { removeAt(at); add(to, it.id) })
                    }
                }
            }
        }
    }
}

/** A row in the selection: logo, name, category and a check mark if the entry is selected. */
@Composable
private fun PickRow(item: Item, selected: Boolean, onClick: () -> Unit) {
    QuickRow(Modifier.semantics { toggleableState = ToggleableState(selected) }, minHeight = 60.dp, role = Role.Checkbox, onClick = onClick) { f ->
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(KeyWell), contentAlignment = Alignment.Center) {
            if (item.logo != null) AsyncImage(item.logo, null, Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Fit)
            else Text(raw = true, text = item.title.take(2).uppercase(), color = Color.White, fontSize = DS.TextBody, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(raw = true, text = item.title, color = Color.White, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.group.isNotBlank()) Text(raw = true, text = item.group, color = if (f) Color.White else Tok.TextMid, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AppIcon(if (selected) AIcon.Check else AIcon.Plus, if (f) Color.White else if (selected) Accent2 else Tok.TextMid, size = 26.dp)
    }
}
