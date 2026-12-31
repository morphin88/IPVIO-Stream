package com.ipvio.stream

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * T-222: the live chip in its own recomposition scope. [behind] is read only here, so the change of the distance to the live
 * picture (about once a second on HLS channels) no longer recomposes the whole live control bar.
 */
@Composable
internal fun LiveChipSlot(behind: () -> Long) {
    PLiveChip(behindSec = behind())
}

/** Run-out of the dimming above the timeline; the time bubble hangs in it on a surface of its own. */
private val MINI_FADE = 48.dp

/**
 * Loading in the player: only the small turning circle, after a moment (a jump or a short stall shows nothing).
 * [visible] is read here, so a seek does not recompose the player.
 */
@Composable
internal fun PlayerLoading(modifier: Modifier = Modifier, visible: () -> Boolean = { true }) {
    if (!visible()) return
    LoadingCircle(48.dp, modifier, LoadingWaitLogic.PLAYER_SHOW_AFTER_MS)
}

/**
 * One message over the picture: solid surface, icon, text. [detail] is small and already in the user's language. [action] stands below the text,
 * [side] beside it (T-481: help button on touch, help QR code on TV).
 */
@Composable
internal fun PlayerMessage(
    text: String, modifier: Modifier = Modifier, icon: AIcon? = AIcon.Warning, detail: String = "", big: Boolean = false,
    action: (@Composable () -> Unit)? = null, side: (@Composable () -> Unit)? = null
) = Row(
    modifier.widthIn(max = if (side != null) 900.dp else 760.dp).playerSurface().padding(horizontal = if (big) 24.dp else 16.dp, vertical = if (big) 18.dp else 11.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (big) 16.dp else 12.dp)
) {
    if (icon != null) AppIcon(icon, if (icon == AIcon.Warning) DS.Warning else Accent2, size = if (big) 28.dp else 20.dp)
    Column(if (side != null) Modifier.weight(1f, fill = false) else Modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text, color = Tok.TextHi, fontSize = if (big) 20.sp else 17.sp, lineHeight = if (big) 27.sp else 22.sp, fontWeight = FontWeight.SemiBold)
        if (detail.isNotEmpty()) Text(detail, color = PT.T2, fontSize = DS.TextSmall, raw = true, maxLines = 6)
        if (action != null) Box(Modifier.padding(top = 6.dp)) { action() }
    }
    side?.invoke()
}

/** T-489: the ways out in the message box of a title that is stuck for good; [focus] sits on the first one. */
@Composable
internal fun RecoveryButtons(choices: List<PlayerRecoveryLogic.Choice>, focus: FocusRequester, onFocus: (Int) -> Unit, onChoose: (PlayerRecoveryLogic.Choice) -> Unit) {
    choices.forEachIndexed { i, c ->
        val label = when (c) {
            PlayerRecoveryLogic.Choice.RETRY -> "Erneut versuchen"
            PlayerRecoveryLogic.Choice.SOURCE -> PLAYER_OTHER_SOURCE
            PlayerRecoveryLogic.Choice.PREVIOUS_CHANNEL -> "Vorheriger Sender"
            PlayerRecoveryLogic.Choice.BACK -> "Zurück"
        }
        PillButton(label, (if (i == 0) Modifier.focusRequester(focus) else Modifier).onFocusChanged { if (it.isFocused) onFocus(i) }) { onChoose(c) }
    }
}

/** Short confirmation in the middle of the picture (pause, jump, a value): icon, text or both on one plate. */
@Composable
internal fun PlayerFlash(icon: PIcon?, text: String?, modifier: Modifier = Modifier) = Row(
    modifier.playerSurface().padding(horizontal = if (text == null) 22.dp else 24.dp, vertical = if (text == null) 22.dp else 14.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
) {
    if (icon != null) PlayerIcon(icon, Color.White, size = if (text == null) 44.dp else 32.dp)
    if (text != null) Text(text, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, style = TNUM)
}

/** Timeline at the bottom while seeking and the big control bar is not open. */
@Composable
internal fun BoxScope.MiniSeekDock(
    visible: () -> Boolean, pos: () -> Long, dur: () -> Long, buffered: () -> Long, segs: () -> List<Seg>
) {
    if (!visible()) return
    PMiniSeek(
        pos, dur, buffered, segs,
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().playerFoot(MINI_FADE).padding(start = PT.MarginX, end = PT.MarginX, top = MINI_FADE, bottom = PT.MarginY)
    )
}

/**
 * "Next episode" as the only pill in the style of "Skip intro". If automatic continuation is running,
 * it counts down in the last 10 seconds. OK starts the episode immediately.
 */
@Composable
internal fun NextPill(remain: () -> Long, auto: Boolean, showOk: Boolean, onClick: () -> Unit) {
    val r = remain()
    val label = if (auto && r in 1..10_000L) Lang.tr("Nächste Folge") + " · " + ((r + 999) / 1000) + " s" else Lang.tr("Nächste Folge")
    PSkipPill(label + (if (showOk) "  (OK)" else ""), onClick = onClick)
}

/** T-727 (#555): the question after some episodes without any input. The cursor starts on "Continue watching"; Back stops as "Stop" does. */
@Composable
internal fun StillWatchingWindow(onStop: () -> Unit, onContinue: () -> Unit) {
    AppDialog(onStop) {
        val start = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 16.dp) {
            WindowTitle("Schaust du noch?")
            WindowText("Ohne Antwort startet keine weitere Folge. Deine Stelle ist gespeichert.")
            WindowButtons {
                PillButton("Weiterschauen", Modifier.focusRequester(start), light = true, onClick = onContinue)
                PillButton("Beenden", onClick = onStop)
            }
        }
    }
}
