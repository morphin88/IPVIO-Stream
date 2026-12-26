package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * T-389: the way out of the simple mode, one thing at a time: a question in plain words, the PIN if leaving is protected, and a slow way for
 * a forgotten PIN. The page below is not drawn meanwhile, so the cursor cannot get lost on it. [go] changes the step; Back is handled by the page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoomerExit(step: BoomerExitLogic.Step, g: BoomerLogic.Grid, go: (BoomerExitLogic.Step) -> Unit) {
    val ctx = LocalContext.current
    val touch = isTouch()
    val first = remember(step) { FocusRequester() }
    LaunchedEffect(step) { if (!touch && step != BoomerExitLogic.Step.PIN) focusSoon(3000) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    // T-224l (B2): on touch the page takes the taps next to its buttons
    val takeTaps = RestTouchLogic.boomerOverlayTakesTaps(touch)
    Box(
        Modifier.fillMaxSize().background(Bg).then(if (takeTaps) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).widthIn(max = 860.dp).padding(horizontal = g.pad.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            when (step) {
                BoomerExitLogic.Step.QUESTION -> {
                    BigTitle("Möchtest du den Einfachen Modus beenden?", g)
                    BigText("Danach erscheint wieder die normale App mit allen Menüs.", g)
                    KeyGroup { group ->
                        Column(group, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            BoomerButton("Nein, hier bleiben", AIcon.Left, g, Modifier.focusRequester(first), main = true) { go(BoomerExitLogic.Step.CLOSED) }
                            BoomerButton("Ja, beenden", AIcon.Close, g) { go(BoomerExitLogic.afterYes(Parental.pinSet, Boomer.lock)) }
                        }
                    }
                }
                BoomerExitLogic.Step.PIN -> {
                    var err by remember { mutableStateOf<String?>(null) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        // The shared PIN pad, drawn larger for this page
                        val d = LocalDensity.current
                        CompositionLocalProvider(LocalDensity provides Density(d.density * PAD_SCALE, d.fontScale)) {
                            PinPad(
                                "Einfachen Modus beenden", "Gib die PIN ein.", err,
                                { if (Parental.verify(ctx, it)) go(BoomerExitLogic.Step.LEFT) else err = Parental.pinError() },
                                { go(BoomerExitLogic.Step.CLOSED) }
                            )
                        }
                        Column(Modifier.widthIn(max = 380.dp).padding(top = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            BoomerButton("Nein, hier bleiben", AIcon.Left, g) { go(BoomerExitLogic.Step.CLOSED) }
                            BoomerButton("PIN vergessen?", AIcon.Lock, g) { go(BoomerExitLogic.Step.FORGOTTEN) }
                        }
                    }
                }
                BoomerExitLogic.Step.FORGOTTEN -> {
                    BigTitle("PIN vergessen?", g)
                    BigText("Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.", g)
                    HoldButton(g, Modifier.focusRequester(first)) { go(BoomerExitLogic.Step.LEFT) }
                    BoomerButton("Zurück", AIcon.Left, g) { go(BoomerExitLogic.back(step)) }
                }
                else -> {}
            }
        }
    }
}

private const val PAD_SCALE = 1.25f

@Composable
private fun BigTitle(text: String, g: BoomerLogic.Grid) =
    Text(text, color = Color.White, fontSize = g.title.sp, lineHeight = (g.title * 1.2f).sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)

@Composable
private fun BigText(text: String, g: BoomerLogic.Grid) =
    Text(text, color = Color.White, fontSize = g.text.sp, lineHeight = (g.text * 1.35f).sp, textAlign = TextAlign.Center)

/**
 * Has to be held for [BoomerExitLogic.HOLD_SEC] seconds (OK, or a finger). [onDone] runs only when it is let go: otherwise the same key press
 * would go on in the normal app. A bar fills up; letting go too early starts from the beginning.
 */
@Composable
private fun HoldButton(g: BoomerLogic.Grid, modifier: Modifier, onDone: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    LaunchedEffect(held) {
        if (held) { secs = 0; while (secs < BoomerExitLogic.HOLD_SEC) { delay(1000); secs++ } }
    }
    val done = secs >= BoomerExitLogic.HOLD_SEC
    fun release() { if (held && secs >= BoomerExitLogic.HOLD_SEC) onDone(); held = false; secs = 0 }
    val shape = RoundedCornerShape(DS.RadiusS)
    val label = when {
        done -> "Jetzt loslassen"
        held -> Lang.tr("Noch {0} Sekunden").replace("{0}", (BoomerExitLogic.HOLD_SEC - secs).toString())
        else -> "Hier gedrückt halten"
    }
    FocusInkScope(f || held) {
        Box(
            modifier.widthIn(min = 420.dp).clip(shape).background(focusFill(f || held, Surf2))
                .border(5.dp, if (f || held) Color.White else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused; if (!f) { held = false; secs = 0 } }
                .onKeyEvent { e ->
                    if (e.key != Key.DirectionCenter && e.key != Key.Enter && e.key != Key.NumPadEnter) false
                    else { if (e.type == KeyEventType.KeyDown) held = true else if (e.type == KeyEventType.KeyUp) release(); true }
                }
                // A screen reader cannot hold: its double tap counts, the text before has said what happens
                .semantics { role = Role.Button; onClick { onDone(); true } }
                .focusable()
                .pointerInput(Unit) { detectTapGestures(onPress = { held = true; tryAwaitRelease(); release() }) },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.matchParentSize()) { Box(Modifier.fillMaxHeight().fillMaxWidth(secs / BoomerExitLogic.HOLD_SEC.toFloat()).background(AccentMark.copy(alpha = 0.5f))) }
            Box(Modifier.heightIn(min = touchHeight(76.dp)).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Text(label, color = Color.White, fontSize = (g.text + 2).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
