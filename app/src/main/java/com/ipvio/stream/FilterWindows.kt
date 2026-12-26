package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * T-400: the year window of the title lists: keys for the usual choices, the number of titles at the top, "Reset" for this
 * filter alone. Every choice acts at once on the list behind. The rating filter is a selection list (T-474).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterWindow(title: String, hits: Int?, onReset: () -> Unit, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AppDialog(onDismissRequest = onDismiss, dim = QuickPanelLogic.DIM) {
        WindowCard(560.dp, scroll = true, gap = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WindowTitle(title, Modifier.weight(1f))
                Text(if (hits == null) "…" else "$hits Titel", color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            content()
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                DetailPill("Zurücksetzen", icon = AIcon.Restart, h = KEY_H) { onReset() }
                DetailPill("Fertig", icon = AIcon.Check, h = KEY_H) { onDismiss() }
            }
        }
    }
}

/** Height of the keys in the year window, design pixels. */
private const val KEY_H = 58

/** A row of keys; the chosen one carries the accent line. The key at [start] takes the cursor when the window opens. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterKeys(labels: List<String>, selected: Int, start: Int, req: FocusRequester, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, label ->
            DetailPill(label, if (i == start) Modifier.focusRequester(req) else Modifier, light = i == selected, h = KEY_H) { onPick(i) }
        }
    }
}

/**
 * One end of the year range. Left and Right change it (held: faster), OK opens the number pad. On touch the arrows are
 * buttons and a tap on the value opens the pad. The row mirrors itself in right-to-left languages, the keys with it.
 */
@Composable
private fun YearStepper(label: String, value: Int, modifier: Modifier, onStep: (delta: Int, repeat: Int) -> Unit, onType: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val touch = isTouch()
    FocusInkScope(f) {
        val ink = if (f) focus.text else Color.White
        Row(
            modifier.fillMaxWidth().height(touchHeight(46.dp)).clip(shape).background(focusFill(f, Surf2)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                .onKeyEvent { e ->
                    val right = e.key == Key.DirectionRight
                    if (!right && e.key != Key.DirectionLeft) false
                    else {
                        if (e.type == KeyEventType.KeyDown) {
                            val repeat = e.nativeKeyEvent.repeatCount
                            onStep((if (right != rtl) 1 else -1) * FilterRangeLogic.stepSize(repeat), repeat)
                        }
                        true
                    }
                }
                .clickable(onClick = onType)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val arrow: @Composable (AIcon, Int) -> Unit = { icon, d ->
                Box(
                    Modifier.size(touchHeight(40.dp)).then(if (touch) Modifier.clickable { onStep(d, 0) } else Modifier),
                    contentAlignment = Alignment.Center
                ) { AppIcon(icon, ink, size = 20.dp) }
            }
            arrow(AIcon.Left, -1)
            Text(if (value == 0) "–" else "$value", color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, raw = true,
                textAlign = TextAlign.Center, modifier = Modifier.width(72.dp))
            arrow(AIcon.Right, 1)
        }
    }
}

/**
 * Year filter: periods, the newest single years, then "From" and "To". "2020 to 2024" is the key "2020s" and two steps of
 * "To"; one year or one period is one press.
 */
@Composable
internal fun YearWindow(from: Int, to: Int, hits: Int?, onApply: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val now = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    var range by remember { mutableStateOf(from to to) }
    var pick by remember { mutableStateOf<Boolean?>(null) }   // number pad: true = "From", false = "To"
    var lastPick by remember { mutableStateOf<Boolean?>(null) }
    val start = remember { FocusRequester() }
    val fromReq = remember { FocusRequester() }
    val toReq = remember { FocusRequester() }
    val periods = FilterRangeLogic.PERIODS
    val singles = remember { FilterRangeLogic.singleYears(now) }
    val periodSel = periods.indexOfFirst { it.second == range }
    val singleSel = if (range.first == range.second) singles.indexOf(range.first) else -1
    val touch = isTouch()
    LaunchedEffect(Unit) { if (!touch) focusSoon(600) { runCatching { start.requestFocus() }.getOrDefault(false) } }
    // A held key steps quickly: the list behind is computed once the value rests
    LaunchedEffect(range) { if (range != (from to to)) { delay(250); onApply(range.first, range.second) } }
    LaunchedEffect(pick) {
        if (pick != null) lastPick = pick
        else lastPick?.let { isFrom -> focusSoon(600) { runCatching { (if (isFrom) fromReq else toReq).requestFocus() }.getOrDefault(false) }; lastPick = null }
    }
    fun close() { onApply(range.first, range.second); onDismiss() }
    FilterWindow("Jahr", if (range == (from to to)) hits else null, onReset = { range = 0 to 0 }, onDismiss = ::close) {
        val p = pick
        if (p != null) {
            YearNumPad(if (p) "Von" else "Bis", onSubmit = { y ->
                range = if (p) FilterRangeLogic.withFrom(y, range.second) else FilterRangeLogic.withTo(range.first, y)
                pick = null
            }, onCancel = { pick = null })
        } else {
            FilterKeys(periods.map { it.first }, periodSel, periodSel.coerceAtLeast(0), start) { range = periods[it].second }
            FilterKeys(singles.map { "$it" }, singleSel, -1, start) { range = singles[it] to singles[it] }
            YearStepper("Von", range.first, Modifier.focusRequester(fromReq), { d, _ ->
                range = FilterRangeLogic.withFrom(FilterRangeLogic.step(range.first, range.second, d, now), range.second)
            }) { pick = true }
            YearStepper("Bis", range.second, Modifier.focusRequester(toReq), { d, _ ->
                range = FilterRangeLogic.withTo(range.first, FilterRangeLogic.step(range.second, range.first, d, now))
            }) { pick = false }
            if (!touch) Text("Links und Rechts ändern das Jahr, OK tippt es ein", color = Muted, fontSize = 15.sp)
        }
    }
}

/** Number pad for a year (1900 to 2100), same keys as the PIN pad. Four digits set the year. */
@Composable
private fun YearNumPad(title: String, onSubmit: (Int) -> Unit, onCancel: () -> Unit) {
    var digits by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { start.requestFocus() } }
    LaunchedEffect(digits) {
        if (digits.length == 4) {
            val y = digits.toIntOrNull() ?: 0
            if (y in 1900..2100) onSubmit(y) else { err = Lang.tr("1900 bis 2100"); digits = "" }
        }
    }
    BackHandler { onCancel() }
    fun add(d: Char) { digits = KeyPadLogic.add(digits, d) }
    Column(Modifier.fillMaxWidth().remoteDigits { add(it) }, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(Lang.tr(title), color = Tok.TextMid, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(4) { i ->
                Text(digits.getOrNull(i)?.toString() ?: "–", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(26.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        // Typeset: error text 15 sp (B-108 minimum outside the player), was 11 sp
        err?.let { Text(it, color = DS.Error, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        NumberKeys('1', start, 78.dp, { add(it) }, { digits = digits.dropLast(1) }, onCancel)
    }
}
