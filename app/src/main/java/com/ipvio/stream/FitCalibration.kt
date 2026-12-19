package com.ipvio.stream

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Screen edge calibration (like the "Fit to your screen" step on game consoles): a frame is drawn at the current margin.
 * Left/Right change the side margin, Up/Down the top/bottom margin, until all four corners of the frame are visible on the TV.
 * Writes the same setting as the chips in Design ([General.fitX], [General.fitY]).
 */
@Composable
fun FitCalibration(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { fr.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).focusRequester(fr).focusable()
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionRight -> { General.setFit(ctx, x = (General.fitX + 1).coerceAtMost(MAX)); true }
                        Key.DirectionLeft -> { General.setFit(ctx, x = (General.fitX - 1).coerceAtLeast(0)); true }
                        Key.DirectionDown -> { General.setFit(ctx, y = (General.fitY + 1).coerceAtMost(MAX)); true }
                        Key.DirectionUp -> { General.setFit(ctx, y = (General.fitY - 1).coerceAtLeast(0)); true }
                        Key.Enter, Key.DirectionCenter, Key.NumPadEnter -> { onDone(); true }
                        else -> false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val dx = size.width * General.fitX / 100f
                val dy = size.height * General.fitY / 100f
                // Outer edge of the picture (what the TV might cut off)
                // T-128 (DESIGN.md 4.6): corners only. Outer edge of the picture: four red corner marks
                val arm = 48.dp.toPx()
                val thin = 2.dp.toPx()
                for ((sx, sy) in listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)) {
                    val x = size.width * sx; val y = size.height * sy
                    val dirX = if (sx == 0f) 1f else -1f; val dirY = if (sy == 0f) 1f else -1f
                    drawLine(DS.Error, Offset(x, y + dirY * thin / 2), Offset(x + dirX * arm, y + dirY * thin / 2), thin)
                    drawLine(DS.Error, Offset(x + dirX * thin / 2, y), Offset(x + dirX * thin / 2, y + dirY * arm), thin)
                }
                // Safe frame at the current margin
                val tl = Offset(dx + 3.dp.toPx(), dy + 3.dp.toPx())
                val sz = Size(size.width - 2 * dx - 6.dp.toPx(), size.height - 2 * dy - 6.dp.toPx())
                // Safe frame at the current margin: white corner marks instead of the full frame
                val wArm = 72.dp.toPx()
                val wThick = 6.dp.toPx()
                val right = tl.x + sz.width; val bottom = tl.y + sz.height
                for ((cx, cy, dx2, dy2) in listOf(listOf(tl.x, tl.y, 1f, 1f), listOf(right, tl.y, -1f, 1f), listOf(tl.x, bottom, 1f, -1f), listOf(right, bottom, -1f, -1f))) {
                    drawLine(Color.White, Offset(cx - dx2 * wThick / 2, cy), Offset(cx + dx2 * wArm, cy), wThick)
                    drawLine(Color.White, Offset(cx, cy - dy2 * wThick / 2), Offset(cx, cy + dy2 * wArm), wThick)
                }
                val c = 40.dp.toPx()
                for ((cx, cy) in listOf(tl.x to tl.y, tl.x + sz.width to tl.y, tl.x to tl.y + sz.height, tl.x + sz.width to tl.y + sz.height)) {
                    drawCircle(DS.Success, c / 3, Offset(cx, cy))
                }
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bildschirmrand einstellen", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Du siehst einen weißen Rahmen mit vier grünen Punkten. Wenn eine Ecke fehlt, schneidet dein Fernseher den Rand ab. " +
                        "Rechts/Links ändert den Rand seitlich, Hoch/Runter oben und unten, bis alle vier Ecken sichtbar sind. OK speichert.",
                    color = Tok.TextMid, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.background(Color.Black.copy(alpha = 0.8f))
                )
                Text(raw = true, text = Lang.tr("Seitlich") + ": " + General.fitX + " %    " + Lang.tr("Oben/unten") + ": " + General.fitY + " %", color = DS.Success, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private const val MAX = 10
