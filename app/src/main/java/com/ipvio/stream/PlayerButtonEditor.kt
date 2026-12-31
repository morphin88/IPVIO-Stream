package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * T-716: arranges the buttons of the Live TV player in the picture. The row is the one of the player ([LiveKeyRow]), at the
 * same place. A window over everything: opened in the player ([live] = null) the channel keeps playing behind it, opened in the
 * settings the last channel plays muted ([LivePreview]). Every step is stored at once.
 *
 * [offered] = the buttons this channel can use, the others are dimmed. [back], [forward] = the fixed keys of the player that
 * stand before the row now.
 */
@Composable
internal fun PlayerButtonEditor(
    offered: List<String> = PlayerButtonsLogic.ALL, back: Boolean = false, forward: Boolean = false,
    settings: Boolean = false, live: Item? = null, onClose: () -> Unit
) {
    val ctx = LocalContext.current
    PlayerButtonPrefs.init(ctx)
    var picked by remember { mutableStateOf<String?>(null) }
    val shown = PlayerButtonPrefs.live
    val touch = isTouch()
    val reqs = remember { HashMap<String, FocusRequester>() }
    fun req(id: String) = reqs.getOrPut(id) { FocusRequester() }
    // The cursor stays on the button that was moved, hidden or shown
    var target by remember { mutableStateOf(shown.firstOrNull() ?: PlayerButtonEditLogic.hidden(shown).first()) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { if (!touch) focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { req(target).requestFocus() }.getOrDefault(false) } }
    fun apply(s: PlayerButtonEditLogic.State, id: String) {
        picked = s.picked
        if (s.shown != shown) { PlayerButtonPrefs.set(ctx, s.shown); target = id; tick++ }
    }
    val state = PlayerButtonEditLogic.State(shown, picked)

    AppDialog({ if (picked != null) picked = null else onClose() }, dim = 0f) {
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(Modifier.fillMaxSize().then(if (settings) Modifier.background(Color.Black) else Modifier)) {
            if (live != null) LivePreview(live, active = true, modifier = Modifier.fillMaxSize(), startDelayMs = 0L)
            Column(
                Modifier.align(Alignment.TopCenter).padding(horizontal = PT.MarginX, vertical = PT.MarginY).playerSurface().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WindowTitle("Tasten anordnen")
                WindowButtons {
                    listOf("Links", "Mittig", "Rechts").forEachIndexed { i, n -> FilterPill(n, PlayerButtonPrefs.align == i) { PlayerButtonPrefs.setAlign(ctx, i) } }
                    FilterPill("Standard", false) { picked = null; PlayerButtonPrefs.reset(ctx) }
                    FilterPill("Fertig", false) { onClose() }
                }
            }
            KeyGroup { group ->
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().then(group).playerFoot(LIVE_FADE)
                        .padding(start = PT.MarginX, end = PT.MarginX, top = LIVE_FADE, bottom = PT.MarginY)
                ) {
                    Text(
                        if (touch) (if (picked == null) "Tippe auf eine Taste, um sie zu verschieben oder auszublenden." else "Tippe noch einmal auf die Taste, um sie abzulegen.")
                        else if (picked == null) "OK: Taste nehmen oder ausgeblendete Taste zeigen" else "Links / Rechts: verschieben  ·  Hoch: ausblenden  ·  OK: ablegen",
                        color = Tok.TextHi, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 2
                    )
                    Spacer(Modifier.height(10.dp))
                    if (touch && picked != null) {
                        WindowButtons {
                            SmallPill("Nach links") { apply(PlayerButtonEditLogic.move(state, if (rtl) 1 else -1), picked!!) }
                            SmallPill("Nach rechts") { apply(PlayerButtonEditLogic.move(state, if (rtl) -1 else 1), picked!!) }
                            SmallPill("Ausblenden") { apply(PlayerButtonEditLogic.hide(state), picked!!) }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    val hidden = PlayerButtonEditLogic.hidden(shown)
                    if (hidden.isNotEmpty()) {
                        Text("Ausgeblendet", color = Tok.TextMid, fontSize = DS.TextHint)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 6.dp, end = 6.dp, bottom = if (touch) PT.CaptionLine else PT.LabelLine),
                            horizontalArrangement = Arrangement.spacedBy(if (touch) PT.BtnGapTouch else PT.BtnGap)
                        ) {
                            for (id in hidden) key(id) {
                                val name = PlayerButtonPrefs.label(id)
                                PDiscButton(Modifier.focusRequester(req(id)), label = name, caption = name, onClick = { apply(PlayerButtonEditLogic.ok(state, id), id) }) { PlayerButtonIcon(id, it) }
                            }
                        }
                    }
                    LiveKeyRow {
                        // The fixed keys of the player, only for their place
                        if (touch) {
                            PDiscButton(enabled = false, label = "Senderliste", caption = "Senderliste", onClick = {}) { AppIcon(AIcon.Lists, it, size = 26.dp) }
                            PDiscButton(enabled = false, label = "TV-Guide", caption = "TV-Guide", onClick = {}) { AppIcon(AIcon.Grid, it, size = 26.dp) }
                        }
                        if (back) PDiscButton(enabled = false, onClick = {}) { PlayerIcon(PIcon.Replay, it) }
                        if (touch && forward) PDiscButton(enabled = false, onClick = {}) { PlayerIcon(PIcon.Pause, it) }
                        if (forward) PDiscButton(enabled = false, onClick = {}) { PlayerIcon(PIcon.Forward, it) }
                        for (id in shown) key(id) {
                            val name = PlayerButtonPrefs.label(id)
                            val held = picked == id
                            PDiscButton(
                                Modifier.focusRequester(req(id))
                                    .then(if (held) Modifier.border(DS.PictureFocusBorder, AccentMark, CircleShape) else Modifier)
                                    .alpha(if (id in offered || held) 1f else 0.5f)
                                    .onPreviewKeyEvent { e ->
                                        if (!held || e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (e.key) {
                                            Key.DirectionLeft -> apply(PlayerButtonEditLogic.move(state, if (rtl) 1 else -1), id)
                                            Key.DirectionRight -> apply(PlayerButtonEditLogic.move(state, if (rtl) -1 else 1), id)
                                            Key.DirectionUp -> apply(PlayerButtonEditLogic.hide(state), id)
                                            Key.DirectionDown -> {}
                                            else -> return@onPreviewKeyEvent false
                                        }
                                        true
                                    },
                                label = name, caption = name, onClick = { apply(PlayerButtonEditLogic.ok(state, id), id) }
                            ) { PlayerButtonIcon(id, it) }
                        }
                        PDiscButton(enabled = false, label = "Einstellungen", caption = "Einstellungen", onClick = {}) { PlayerIcon(PIcon.Settings, it) }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/** The way in from the settings page: the last watched channel stands behind the buttons, without one a black picture. */
@Composable
internal fun PlayerButtonEditorEntry(ctx: Context) {
    var open by remember { mutableStateOf(false) }
    WindowButtons { PillButton("In der Live-Ansicht anordnen") { open = true } }
    if (open) {
        val channel = remember {
            History.init(ctx)
            ChannelIndexes.of(PlaylistStore.channels.filter { it.kind == Kind.LIVE }).firstKnown(PrivateCats.shownIds(History.ids))
        }
        PlayerButtonEditor(settings = true, live = channel) { open = false }
    }
}
