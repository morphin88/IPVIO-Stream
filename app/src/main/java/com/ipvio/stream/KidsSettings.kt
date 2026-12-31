package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ipvio.stream.SmartCatTexts as T

/**
 * T-688: the Kids profiles on the Profiles page: adding one, its age, unrated titles, live channels and the age ratings. When the
 * main profile has a PIN, every change asks for it (once while the page is open), from whichever profile the page was opened.
 */
internal class KidsGate(private val ctx: Context) {
    private var open = false
    var pending by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun run(action: () -> Unit) {
        if (open || !Kids.mainHasPin(ctx)) action() else pending = action
    }

    fun cancel() { pending = null }

    fun pass() {
        open = true
        val a = pending
        pending = null
        a?.invoke()
    }
}

@Composable
internal fun KidsGatePin(ctx: Context, gate: KidsGate) {
    if (gate.pending == null) return
    var err by remember { mutableStateOf<String?>(null) }
    AppDialog({ gate.cancel() }) {
        WindowCard(420.dp, scroll = true) {
            PinPad(
                "PIN eingeben", "Zum Ändern die PIN des Hauptprofils eingeben.", err,
                { if (Parental.verifyFor(ctx, 0, it)) gate.pass() else err = Parental.pinError() }, { gate.cancel() }
            )
        }
    }
}

/** "Add Kids profile": what it does, the warning about a forgotten PIN and, without a main PIN, the offer to set one. */
@Composable
internal fun KidsCreate(ctx: Context, onDone: (Int) -> Unit, onClose: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }   // 0 = explanation, 1 = new PIN
    var first by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var hasPin by remember { mutableStateOf(Kids.mainHasPin(ctx)) }
    var age by remember { mutableIntStateOf(SmartCatLogic.AGE_DEFAULT) }
    fun create() = onDone(Kids.create(ctx, age))
    AppDialog(onClose) {
        val start = rememberStartFocus(step)
        WindowCard(560.dp, scroll = true, gap = 16.dp) {
            if (step == 1) {
                val before = first
                androidx.compose.runtime.key(before) {
                    PinPad(
                        if (before == null) "Neue PIN für das Hauptprofil" else "PIN wiederholen", "4 Ziffern.", err,
                        { p ->
                            if (before == null) { first = p; err = null }
                            else if (ParentalLogic.confirmed(before, p)) { Parental.setPinOnly(ctx, 0, p); hasPin = true; step = 0 }
                            else { first = null; err = "Die PINs stimmen nicht überein" }
                        },
                        { step = 0; first = null; err = null }
                    )
                }
            } else {
                WindowTitle("Kinderprofil hinzufügen")
                WindowText("Ein Kinderprofil zeigt nur Filme und Serien bis zum gewählten Alter und die Sender, die du auswählst. Zum Verlassen braucht es die PIN des Hauptprofils.")
                val country = SmartCatFetch.country()
                val names = SmartCatLogic.AGE_STEPS.map { Lang.tr(T.ageName(it, country)) }
                val at = SmartCatLogic.AGE_STEPS.indexOf(age).coerceAtLeast(0)
                SelectRow(T.AGE_LABEL, names[at], names, at) { age = SmartCatLogic.AGE_STEPS[it] }
                if (!MetaRepo.enabled()) WindowText("Das Kinderprofil braucht einen TMDB-Schlüssel für die Altersfreigaben (Einstellungen > API-Schlüssel).")
                if (hasPin) {
                    WindowText("Notiere dir diese PIN: Du brauchst sie, um das Kinderprofil zu verlassen. Falls du sie einmal vergisst, lösche die App-Daten in den Einstellungen des Geräts und spiele danach deine Sicherung ein.")
                    WindowButtons {
                        PillButton("Abbrechen", Modifier.focusRequester(start)) { onClose() }
                        PillButton("Kinderprofil anlegen", light = true) { create() }
                    }
                } else {
                    WindowText("Das Hauptprofil hat keine PIN. Ohne PIN lässt sich das Kinderprofil nicht abschließen.")
                    WindowText("Notiere dir diese PIN: Du brauchst sie, um das Kinderprofil zu verlassen. Falls du sie einmal vergisst, lösche die App-Daten in den Einstellungen des Geräts und spiele danach deine Sicherung ein.")
                    WindowButtons {
                        PillButton("PIN jetzt festlegen", Modifier.focusRequester(start), light = true) { step = 1 }
                        PillButton("Ohne Sperre anlegen") { create() }
                        PillButton("Abbrechen") { onClose() }
                    }
                }
            }
        }
    }
}

/** Age, unrated titles, live channels and age ratings of the Kids profile [id]. */
@Composable
internal fun KidsOptions(ctx: Context, id: Int, gate: KidsGate, onClose: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    var pick by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    val age = remember(version) { Kids.age(ctx, id) }
    val unrated = remember(version) { Kids.unrated(ctx, id) }
    val allowed = remember(version) { Kids.ratingsAllowed(ctx, id) }
    val live = remember(version) { Kids.liveIds(ctx, id) }
    fun change(action: () -> Unit) = gate.run { action(); version++ }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(640.dp, scroll = true, gap = 12.dp) {
            WindowTitle("Einstellungen des Kinderprofils")
            val country = SmartCatFetch.country()
            val names = SmartCatLogic.AGE_STEPS.map { Lang.tr(T.ageName(it, country)) }
            val at = SmartCatLogic.AGE_STEPS.indexOf(age).coerceAtLeast(0)
            SelectRow(T.AGE_LABEL, names[at], names, at) { i -> change { Kids.setAge(ctx, id, SmartCatLogic.AGE_STEPS[i]) } }
            ToggleRow(T.UNRATED, T.UNRATED_DESC, unrated) { v -> change { Kids.setUnrated(ctx, id, v) } }
            if (!MetaRepo.enabled()) Hint("Das Kinderprofil braucht einen TMDB-Schlüssel für die Altersfreigaben (Einstellungen > API-Schlüssel).")
            else if (!allowed) {
                Hint("Ohne diese Erlaubnis zeigt das Kinderprofil keine Filme und Serien.")
                PillButton("Altersfreigaben erlauben") { gate.run { ask = true } }
            }
            Text(Lang.tr("{0} Sender ausgewählt").replace("{0}", live.size.toString()), raw = true, color = Tok.TextMid, fontSize = DS.TextBody)
            WindowButtons {
                PillButton("Sender für Kinder auswählen") { gate.run { pick = true } }
                PillButton("Fertig", Modifier.focusRequester(start), light = true) { onClose() }
            }
        }
    }
    if (ask) {
        // The number depends on the titles of the playlist, so it is counted first (as for the Kids hub)
        val requests by produceState<Int?>(null) {
            value = withContext(BgWork.io) {
                runCatching { SmartCatFetch.kidsRequests(ctx, SmartCatPrefsLogic.Settings(on = true, kidsAge = age)) }.getOrNull()
            }
        }
        val n = requests
        if (n != null) AskDialog(T.ASK_TITLE, T.askKidsText(n), yes = T.AGREE, onNo = { ask = false }, no = T.CANCEL, danger = false) {
            ask = false
            Kids.allowRatings(ctx, id)
            version++
        }
    }
    if (pick) KidsChannels(ctx, id) { pick = false; version++ }
}

private const val ALL_GROUPS = "*all"

/** The live channels of the Kids profile: filtered by category, OK adds or removes one. */
@Composable
private fun KidsChannels(ctx: Context, id: Int, onClose: () -> Unit) {
    val all = PlaylistStore.channels
    val list = remember(all, ChannelData.version) { PrivateCats.filter(all).filter { it.kind == Kind.LIVE && !ParentalLogic.isAdult(it) } }
    var chosen by remember { mutableStateOf(Kids.liveIds(ctx, id)) }
    var group by remember { mutableStateOf(ALL_GROUPS) }
    val groups by produceState(emptyList<String>(), list) {
        value = withContext(Dispatchers.Default) { list.map { it.group }.filter { it.isNotBlank() }.distinct().take(300) }
    }
    val shown = remember(list, group) { if (group == ALL_GROUPS) list else list.filter { it.group == group } }
    fun set(ids: List<String>) { chosen = ids; Kids.setLiveIds(ctx, id, ids) }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        Box(Modifier.fillMaxSize().background(Bg)) {
            Column(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, top = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WindowTitle("Sender für Kinder auswählen")
                Text(Lang.tr("{0} Sender ausgewählt").replace("{0}", chosen.size.toString()), raw = true, color = Tok.TextMid, fontSize = DS.TextBody)
                WindowButtons {
                    PillButton("Fertig", Modifier.focusRequester(start), light = true) { onClose() }
                    if (chosen.isNotEmpty()) ConfirmPill("Auswahl löschen") { set(emptyList()) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { ChoiceChip("Alle", group == ALL_GROUPS) { group = ALL_GROUPS } }
                    itemsIndexed(groups, key = { i, g -> g + "#" + i }) { _, g -> ChoiceChip(g, group == g) { group = g } }
                }
                if (shown.isEmpty()) Text("Hier gibt es nichts.", color = Color.White, fontSize = DS.TextLead)
                LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    itemsIndexed(shown, key = { i, it -> it.id + "#" + i }) { _, item ->
                        val on = item.id in chosen
                        QuickRow(Modifier.semantics { toggleableState = ToggleableState(on) }, minHeight = 56.dp, role = Role.Checkbox, onClick = { set(if (on) chosen - item.id else chosen + item.id) }) { f ->
                            Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(item.title, raw = true, color = Color.White, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.group.isNotBlank()) Text(item.group, raw = true, color = if (f) Color.White else Tok.TextMid, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            AppIcon(if (on) AIcon.Check else AIcon.Plus, if (f) Color.White else if (on) Accent2 else Tok.TextMid, size = 26.dp)
                        }
                    }
                }
            }
        }
    }
}
