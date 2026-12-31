package com.ipvio.stream

import android.content.Context
import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.ipvio.stream.ColourKeyLogic.Action
import com.ipvio.stream.ColourKeyLogic.Binding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Longest list of the channel window; a search finds the others. */
private const val MAX_CHANNELS = 200

/** Height of the list of actions. */
private val ACTIONS_H = 340.dp

/** Name of a key in the language of the app. */
private fun keyName(key: Int): String = when (key) {
    RemoteMapLogic.OK -> "OK"
    RemoteMapLogic.UP -> Lang.tr("Hoch")
    RemoteMapLogic.DOWN -> Lang.tr("Runter")
    RemoteMapLogic.LEFT -> Lang.tr("Links")
    RemoteMapLogic.RIGHT -> Lang.tr("Rechts")
    KeyEvent.KEYCODE_PROG_RED -> Lang.tr("Rot")
    KeyEvent.KEYCODE_PROG_GREEN -> Lang.tr("Grün")
    KeyEvent.KEYCODE_PROG_YELLOW -> Lang.tr("Gelb")
    KeyEvent.KEYCODE_PROG_BLUE -> Lang.tr("Blau")
    KeyEvent.KEYCODE_INFO -> "Info"
    KeyEvent.KEYCODE_GUIDE -> Lang.tr("TV-Programm")
    KeyEvent.KEYCODE_MENU -> Lang.tr("Menü")
    KeyEvent.KEYCODE_CAPTIONS -> Lang.tr("Untertitel")
    KeyEvent.KEYCODE_MEDIA_AUDIO_TRACK -> Lang.tr("Ton")
    KeyEvent.KEYCODE_LAST_CHANNEL -> Lang.tr("Letzter Sender")
    KeyEvent.KEYCODE_MEDIA_RECORD -> Lang.tr("Aufnehmen")
    KeyEvent.KEYCODE_MEDIA_STOP -> Lang.tr("Stopp")
    KeyEvent.KEYCODE_BOOKMARK -> Lang.tr("Lesezeichen")
    else -> if (key < 0) Lang.tr("Taste {0}").replace("{0}", (-key).toString()) else RemoteMapLogic.plainName(KeyEvent.keyCodeToString(key))
}

private fun bound(key: Int, hold: Boolean): Binding {
    val c = RemoteMapLogic.COLOURS.indexOf(key)
    if (c >= 0) return General.colourKeys[ColourKeyLogic.slot(c, hold)]
    return RemoteMapLogic.of(General.tvKeys, key).let { if (hold) it.hold else it.press }
}

private fun bind(ctx: Context, key: Int, hold: Boolean, b: Binding) {
    val c = RemoteMapLogic.COLOURS.indexOf(key)
    if (c >= 0) General.setColourKey(ctx, ColourKeyLogic.slot(c, hold), b) else General.setTvKey(ctx, key, hold, b)
}

/** What an action is called. An empty one: a color key does nothing, every other key does what it always does. */
private fun actionName(b: Binding, colour: Boolean): String = when (b.action) {
    Action.NONE -> Lang.tr(if (colour) "Nicht belegt" else "Standard")
    Action.CHANNEL -> PlaylistStore.channels.firstOrNull { it.id == b.arg }?.title ?: Lang.tr("Ein Sender …")
    Action.CATEGORIES -> Lang.tr(if (b.arg == "s") "Serien" else "Filme") + ": " + Lang.tr("Kategorien")
    Action.CATEGORY -> ColourKeyLogic.category(b)?.second.orEmpty()
    else -> Lang.tr(b.action.de)
}

/** T-715: Settings > General > "Fernbedienung": what the keys of the TV remote do, on press and on hold. */
@Composable
internal fun RemoteKeysSection(ctx: Context) {
    var open by remember { mutableStateOf<Int?>(null) }
    var learn by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }

    @Composable
    fun row(key: Int) {
        val colour = key in RemoteMapLogic.COLOURS
        val hold = actionName(bound(key, true), colour)
        val text = if (key in RemoteMapLogic.HOLD_ONLY) hold
            else Lang.tr("Drücken") + ": " + actionName(bound(key, false), colour) + "  ·  " + Lang.tr("Halten") + ": " + hold
        KeyMapRow(keyName(key), text) { open = key }
    }
    SettingBox { Hint("Hier legst du fest, was die Tasten deiner Fernbedienung tun. „Standard“ heißt: wie immer. Zurück, Ziffern und Lautstärke lassen sich nicht belegen. Nicht jede Fernbedienung hat jede Taste, und manche Tasten behält das Gerät für sich.") }
    SectionTitle("Halten im Live-TV-Player")
    for (k in RemoteMapLogic.HOLD_ONLY) row(k)
    SettingBox { Hint("Gilt im Vollbild, solange nichts geöffnet ist. Kurz drücken macht dasselbe wie immer.") }
    SectionTitle("Farbtasten")
    for (k in RemoteMapLogic.COLOURS) row(k)
    SectionTitle("Weitere Tasten")
    for (k in RemoteMapLogic.KNOWN + General.tvKeys.map { it.code }.filter { it !in RemoteMapLogic.KNOWN && it !in RemoteMapLogic.HOLD_ONLY }) row(k)
    WindowButtons {
        PillButton("Taste hinzufügen", icon = AIcon.Plus) { learn = true }
        PillButton("Alle Tasten zurücksetzen", danger = true) { ask = true }
    }
    SettingBox { Hint("Geht etwas nicht mehr: Halte im Player die Zurück-Taste 5 Sekunden. Dann sind alle Tasten außer den Farbtasten wieder normal.") }

    open?.let { key -> KeyWindow(ctx, key) { open = null } }
    if (learn) LearnWindow({ learn = false }) { learn = false; open = it }
    if (ask) AskDialog("Alle Tasten zurücksetzen", "Auch die Farbtasten verlieren ihre Belegung.", "Zurücksetzen", { ask = false }) {
        ask = false
        General.resetTvKeys(ctx)
        for (i in 0 until ColourKeyLogic.SLOTS) General.setColourKey(ctx, i, ColourKeyLogic.NONE)
    }
}

/** Press and hold of one key; a key with only a hold shows the actions at once. */
@Composable
private fun KeyWindow(ctx: Context, key: Int, onClose: () -> Unit) {
    if (key in RemoteMapLogic.HOLD_ONLY) { ActionWindow(ctx, key, true, onClose); return }
    var hold by remember { mutableStateOf<Boolean?>(null) }
    val colour = key in RemoteMapLogic.COLOURS
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(620.dp, gap = 8.dp) {
            WindowTitle(keyName(key))
            PPanelRow("Drücken", false, Modifier.focusRequester(start), trailing = actionName(bound(key, false), colour), chevron = true) { hold = false }
            PPanelRow("Halten", false, trailing = actionName(bound(key, true), colour), chevron = true) { hold = true }
            // T-722: some remotes report no hold
            WindowText("Klappt Halten mit deiner Fernbedienung nicht, drücke die Taste zweimal schnell. Das wirkt wie Halten.")
            WindowButtons { PillButton("Schließen") { onClose() } }
        }
    }
    hold?.let { h -> ActionWindow(ctx, key, h) { hold = null } }
}

/** The actions by topic, one tab per group as on the phone page ([ColourKeyLogic.GROUPS]); every tab starts with "none". */
@Composable
private fun ActionWindow(ctx: Context, key: Int, hold: Boolean, onClose: () -> Unit) {
    var channel by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(false) }
    val now = bound(key, hold)
    val colour = key in RemoteMapLogic.COLOURS
    fun pick(b: Binding) { bind(ctx, key, hold, b); onClose() }
    val wire = remember { when (now.action) { Action.CHANNEL -> "ch:"; Action.CATEGORY -> "cat:"; else -> if (now.empty) "" else now.wire } }
    val first = remember { ColourKeyLogic.groupOf(wire) }
    var tab by remember { mutableIntStateOf(first) }
    val rows = listOf("") + ColourKeyLogic.GROUPS[tab].entries
    val at = if (tab == first) rows.indexOf(wire).coerceAtLeast(0) else 0
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(620.dp, gap = 8.dp) {
            WindowTitle(keyName(key) + "  ·  " + Lang.tr(if (hold) "Halten" else "Drücken"))
            SettingsTabBar(ColourKeyLogic.GROUPS.map { Lang.tr(it.de) }, tab) { tab = it }
            // T-722: one height for all tabs, so the window does not jump
            LazyColumn(Modifier.weight(1f, fill = false).height(ACTIONS_H), state = remember(tab) { LazyListState(maxOf(at - 2, 0)) }, verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
                items(rows.size) { i ->
                    val w = rows[i]
                    val on = w == wire
                    val name = when (w) {
                        "" -> actionName(ColourKeyLogic.NONE, colour)
                        "ch:" -> if (on) actionName(now, colour) else Lang.tr("Ein Sender …")
                        "cat:" -> if (on) actionName(now, colour) else Lang.tr("Eine Kategorie …")
                        else -> ColourKeyLogic.parseSlot(w)?.let { actionName(it, colour) }.orEmpty()
                    }
                    PPanelRow(name, on, if (tab == first && i == at) Modifier.focusRequester(start) else Modifier, raw = true) {
                        when (w) {
                            "" -> pick(ColourKeyLogic.NONE)
                            "ch:" -> channel = true
                            "cat:" -> category = true
                            else -> ColourKeyLogic.parseSlot(w)?.let { pick(it) }
                        }
                    }
                }
            }
        }
    }
    if (channel) ChannelWindow({ channel = false }) { channel = false; pick(Binding(Action.CHANNEL, it)) }
    if (category) CategoryWindow(ctx, { category = false }) { category = false; pick(Binding(Action.CATEGORY, it)) }
}

/** One channel: favorites and the last watched first, a search finds every other one. */
@Composable
private fun ChannelWindow(onClose: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val list by produceState<List<Item>?>(null, query) {
        val first = Library.favs.toList() + History.ids.toList()
        val q = query.trim()
        if (q.isNotEmpty()) delay(200)
        value = withContext(Dispatchers.IO) {
            val all = PlaylistStore.channels.filter { it.kind == Kind.LIVE && RemoteBrowse.visible(it) }
            if (q.isNotEmpty()) all.asSequence().filter { it.title.contains(q, ignoreCase = true) }.take(MAX_CHANNELS).toList()
            else { val byId = all.associateBy { it.id }; (first.mapNotNull { byId[it] } + all.take(MAX_CHANNELS)).distinctBy { it.id }.take(MAX_CHANNELS) }
        }
    }
    AppDialog({ if (query.isNotEmpty()) query = "" else onClose() }) {
        val start = rememberStartFocus()
        WindowCard(620.dp, gap = 8.dp) {
            WindowTitle("Ein Sender …")
            Field(query, { query = it }, "Sender suchen …", Modifier.fillMaxWidth(), inner = Modifier.focusRequester(start), phone = PhoneKeyboardLogic.Mode.SHARED)
            val rows = list.orEmpty()
            if (list != null && rows.isEmpty()) WindowText("Keine Treffer")
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
                items(rows.size) { i -> PPanelRow(rows[i].title, false, raw = true) { onPick(rows[i].id) } }
            }
        }
    }
}

/** One category of Live TV, movies or series. */
@Composable
private fun CategoryWindow(ctx: Context, onClose: () -> Unit, onPick: (String) -> Unit) {
    var kind by remember { mutableStateOf("l") }
    val names by produceState<List<String>?>(null, kind) {
        value = null
        val k = when (kind) { "m" -> Kind.MOVIE; "s" -> Kind.SERIES; else -> Kind.LIVE }
        value = withContext(Dispatchers.IO) { RemoteBrowse.categoryRows(ctx, k).map { it.first } }
    }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(620.dp, gap = 8.dp) {
            WindowTitle("Eine Kategorie …")
            WindowButtons {
                FilterPill("Live TV", kind == "l", Modifier.focusRequester(start)) { kind = "l" }
                FilterPill("Filme", kind == "m") { kind = "m" }
                FilterPill("Serien", kind == "s") { kind = "s" }
            }
            val rows = names.orEmpty()
            if (names != null && rows.isEmpty()) WindowText("Keine Treffer")
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
                items(rows.size) { i -> PPanelRow(rows[i], false, raw = true) { onPick(kind + "|" + rows[i]) } }
            }
        }
    }
}

/** "Add key": the next key that is pressed opens its window. Back closes. */
@Composable
private fun LearnWindow(onClose: () -> Unit, onKey: (Int) -> Unit) {
    var refused by remember { mutableStateOf(false) }
    val pressed = remember { intArrayOf(0) }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(560.dp) {
            Box(
                Modifier.fillMaxWidth().onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    if (n.keyCode == KeyEvent.KEYCODE_BACK || n.keyCode == KeyEvent.KEYCODE_ESCAPE) return@onPreviewKeyEvent false
                    val key = RemoteMapLogic.keyOf(n.keyCode, n.scanCode)
                    // Volume and the like stay with the TV
                    if (!RemoteMapLogic.assignable(key, n.unicodeChar != 0)) { if (e.type == KeyEventType.KeyDown) refused = true; return@onPreviewKeyEvent false }
                    // On release: the window that opens next must not see it
                    if (e.type == KeyEventType.KeyDown) pressed[0] = key else if (pressed[0] == key) onKey(key)
                    true
                }.focusRequester(start).focusable()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    WindowTitle("Taste hinzufügen")
                    WindowText("Drücke jetzt die Taste auf deiner Fernbedienung. Passiert nichts, behält das Gerät die Taste für sich.")
                    if (refused) WindowText("Diese Taste lässt sich nicht belegen.")
                }
            }
            if (isTouch()) WindowButtons { PillButton("Abbrechen") { onClose() } }
        }
    }
}
