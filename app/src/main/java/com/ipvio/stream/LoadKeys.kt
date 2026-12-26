package com.ipvio.stream

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * T-391: the loading sign of adding a playlist (elsewhere [LoadingCircle]): four keys, one lit after the other. It moves in steps and reads the step only while drawing, so nothing
 * is recomposed. With "Motion: off" and on a weak device it stands still; with a known [fraction] the keys then fill up. Put a number or a word next to it.
 */
@Composable
fun KeyLoader(modifier: Modifier = Modifier, h: Dp = 36.dp, fraction: Float? = null) {
    val every = LoadKeysLogic.stepMs(LoopAnimLogic.mode(Look.motion, DevicePerf.profile.smallImages))
    val step = remember { mutableIntStateOf(0) }
    LaunchedEffect(every) { if (every != null) while (true) { delay(every); step.intValue = (step.intValue + 1) % LoadKeysLogic.KEYS } }
    DisposableEffect(every) {
        if (every != null) LoopAnimCount.active.incrementAndGet()
        onDispose { if (every != null) LoopAnimCount.active.decrementAndGet() }
    }
    val on = Accent1
    val off = Surf2
    val flat = DevicePerf.reduceVisuals
    val range = if (fraction == null) ProgressBarRangeInfo.Indeterminate else ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f)
    Canvas(modifier.size(h * KEYS_WIDTH, h).semantics { progressBarRangeInfo = range }) {
        val lift = size.height * 0.08f
        val gap = size.height * 0.17f
        val w = (size.width - gap * (LoadKeysLogic.KEYS - 1)) / LoadKeysLogic.KEYS
        val r = CornerRadius(size.height * 0.17f)
        val edge = if (flat) 0f else size.height * 0.07f
        repeat(LoadKeysLogic.KEYS) { i ->
            val lit = LoadKeysLogic.lit(i, step.intValue, every != null, fraction)
            val at = Offset(i * (w + gap), if (lit) 0f else lift)
            val key = Size(w, size.height - lift)
            val fill = if (lit) on else off
            drawRoundRect(fill, at, key, r)
            if (edge > 0f) {
                drawRoundRect(DS.KeyShade, at, key, r)
                drawRoundRect(fill, at, Size(w, key.height - edge), r)
            }
        }
    }
}

private const val KEYS_WIDTH = 3.4f

/** The turning circle, as before the redesign. Still with "Motion: off", in steps on a device with little memory (T-310). */
@Composable
private fun Spinner(color: Color, modifier: Modifier = Modifier) {
    val p = rememberLoopPhase(1100)
    Canvas(modifier.graphicsLayer { rotationZ = p.value * 360f }) {
        val w = size.minDimension * 0.09f
        val tl = Offset(w / 2, w / 2)
        val sz = Size(size.width - w, size.height - w)
        drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, tl, sz, style = Stroke(w))
        drawArc(color, -90f, 100f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** True once [on] has held for [afterMs]; false at once when it ends. */
@Composable
internal fun rememberAfter(on: Boolean, afterMs: Long = LoadingWaitLogic.SHOW_AFTER_MS): Boolean {
    var due by remember { mutableStateOf(false) }
    LaunchedEffect(on, afterMs) { due = false; if (on) { delay(afterMs); due = true } }
    return on && due
}

/**
 * The waiting sign everywhere except while a playlist is added: a small turning circle ([Spinner], so it stands still with "Motion: off"
 * and on a weak device). Compose it only while something is waited for. Its room is kept, the circle itself appears after [afterMs].
 */
@Composable
internal fun LoadingCircle(size: Dp, modifier: Modifier = Modifier, afterMs: Long = LoadingWaitLogic.SHOW_AFTER_MS) {
    val show = rememberAfter(true, afterMs)
    Box(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        if (show) Spinner(Accent2, Modifier.fillMaxSize())
    }
}

/**
 * A short wait inside a page: the circle and one word ("Loading", "Searching"), both only after a moment. [text] is a German key.
 */
@Composable
internal fun LoadingLine(text: String, modifier: Modifier = Modifier) {
    val show = rememberAfter(true)
    Row(modifier.alpha(if (show) 1f else 0f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LoadingCircle(20.dp, afterMs = 0L)
        Text(text, color = Tok.TextMid, fontSize = DS.TextBody)
    }
}
