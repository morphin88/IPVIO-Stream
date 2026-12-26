package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

private fun logicKey(k: Key): TrailerViewLogic.Key = when (k) {
    Key.DirectionLeft -> TrailerViewLogic.Key.LEFT
    Key.DirectionRight -> TrailerViewLogic.Key.RIGHT
    Key.DirectionUp -> TrailerViewLogic.Key.UP
    Key.DirectionDown -> TrailerViewLogic.Key.DOWN
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> TrailerViewLogic.Key.OK
    Key.Menu -> TrailerViewLogic.Key.MENU
    Key.Back -> TrailerViewLogic.Key.BACK
    else -> TrailerViewLogic.Key.OTHER
}

/** Swallows OK for a moment after a trailer view closed ([TrailerViewLogic.GUARD_MS]), so a double press starts nothing. */
class TrailerGuard {
    private var closedAt = 0L
    private val eaten = HashSet<Key>()

    fun closed() { closedAt = SystemClock.uptimeMillis() }

    /** True = the key is not passed on. */
    fun swallow(ev: KeyEvent): Boolean {
        val k = ev.key
        if (logicKey(k) != TrailerViewLogic.Key.OK) return false
        if (ev.type == KeyEventType.KeyUp) return eaten.remove(k)
        if (ev.type != KeyEventType.KeyDown) return false
        // A new press forgets a release that never arrived
        if (ev.nativeKeyEvent.repeatCount == 0) eaten.remove(k)
        if (!TrailerViewLogic.guarded(SystemClock.uptimeMillis(), closedAt)) return k in eaten
        eaten.add(k)
        return true
    }
}

fun Modifier.trailerGuard(guard: TrailerGuard): Modifier = onPreviewKeyEvent { guard.swallow(it) }

/** A button over a running trailer: "Play" in the accent ([main]), "Stop trailer" black like every title button. */
@Composable
fun TrailerViewKey(text: String, icon: AIcon, selected: Boolean, main: Boolean, modifier: Modifier = Modifier) {
    val h = 52
    val shape = RoundedCornerShape(DS.RadiusKey)
    val height = touchHeight(dpx(h))
    val white = selected && FocusLogic.darkInk(Look.focusStyle)
    // T-491: one of the two keys always has the cursor, so "Play" steps back while it is on "Stop trailer"
    val back = KeyGroupLogic.stepsBack(main, selected, groupHasCursor = true)
    val fill = if (back) Surf2 else if (main) (if (white) focusFill(true, Accent1) else Accent1) else focusFill(selected, DS.KeyBlack)
    val line = if (back) AccentMark else if (selected) focusColors().line else if (main) Accent1 else DS.KeyBlackLine
    val ink = if (white) DS.FocusInk else if (back) AccentMark else if (main) OnAccent else DS.OnKeyBlack
    val zoom by animateFloatAsState(if (selected) focusScale(1.06f) else 1f, focusTween(), label = "trailerKey")
    FocusInkScope(selected) {
        Row(
            modifier.focusZoom { zoom }.keyRing(selected, DS.RadiusKey).height(height).clip(shape)
                .background(fill).keyEdge()
                .border(DS.Line, line, shape)
                .padding(horizontal = dpx(h * 0.6f)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(h * 0.28f))
        ) {
            AppIcon(icon, ink, size = touchIcon(dpx(h * 0.4f)))
            Text(text, color = ink, fontSize = spx(h * 0.34f), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/**
 * T-401: the view over a trailer started by itself or by a button: only "Play" and "Stop trailer", at the bottom start.
 * It holds the focus, so the cursor cannot reach anything that is not shown, and takes it back if something behind
 * grabs it. Back is the page's back handler. Which key does what: [TrailerViewLogic].
 */
@Composable
fun TrailerControls(
    start: Int, playText: String, padStart: Dp, padBottom: Dp,
    onSelect: (Int) -> Unit, onPlay: () -> Unit, onStop: () -> Unit
) {
    var selection by remember { mutableStateOf(start) }
    var armed by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val request = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val play by rememberUpdatedState(onPlay)
    val stop by rememberUpdatedState(onStop)
    LaunchedEffect(focused) { if (!focused) focusSoon(600) { runCatching { request.requestFocus() }.getOrDefault(false) } }
    fun select(v: Int) { selection = v; onSelect(v) }
    // The page needs to know where the cursor was when the view closes
    LaunchedEffect(Unit) { onSelect(selection) }
    Box(
        Modifier.fillMaxSize().focusRequester(request).onFocusChanged { focused = it.isFocused }
            .onKeyEvent { ev ->
                val down = ev.type == KeyEventType.KeyDown
                if (!down && ev.type != KeyEventType.KeyUp) return@onKeyEvent false
                val r = TrailerViewLogic.onKey(selection, armed, logicKey(ev.key), down, ev.nativeKeyEvent.repeatCount, rtl)
                armed = r.armed
                if (r.selection != selection) select(r.selection)
                when (r.action) {
                    TrailerViewLogic.Action.PLAY -> play()
                    TrailerViewLogic.Action.STOP -> stop()
                    TrailerViewLogic.Action.NONE -> {}
                }
                r.consume
            }
            .focusable()
            // Touches must not reach the hidden page behind
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = padStart, bottom = padBottom),
            horizontalArrangement = Arrangement.spacedBy(dpx(16))
        ) {
            // Not focusable: the cursor is the selection above; a tap acts directly
            fun tap(text: String, act: () -> Unit) = Modifier
                .semantics { role = Role.Button; onClick(text) { act(); true } }
                .pointerInput(Unit) { detectTapGestures { act() } }
            TrailerViewKey(playText, AIcon.Play, selection == TrailerViewLogic.PLAY, main = true, tap(playText) { play() })
            TrailerViewKey("Trailer stoppen", AIcon.Stop, selection == TrailerViewLogic.STOP, main = false, tap("Trailer stoppen") { stop() })
        }
    }
}
