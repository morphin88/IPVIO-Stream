package com.ipvio.stream

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private fun ink(rgb: Int) = Color(rgb or (0xFF shl 24))

/** T-721: a ready-made profile picture ([ProfilePicLogic]), round. */
@Composable
internal fun ProfilePicture(pic: ProfilePicLogic.Pic, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size).clip(CircleShape).background(ink(pic.back))) {
        val u = this.size.minDimension / 100f
        for (s in pic.shapes) {
            val n = s.n
            if (s.kind == ProfilePicLogic.Kind.POLY) {
                val path = Path().apply {
                    moveTo(n[0] * u, n[1] * u)
                    for (i in 2 until n.size step 2) lineTo(n[i] * u, n[i + 1] * u)
                    close()
                }
                drawPath(path, ink(s.color))
                continue
            }
            val at = Offset((n[0] - n[2]) * u, (n[1] - n[3]) * u)
            val box = Size(n[2] * 2 * u, n[3] * 2 * u)
            if (s.kind == ProfilePicLogic.Kind.OVAL) drawOval(ink(s.color), at, box)
            else drawArc(ink(s.color), n[4], n[5], false, at, box, style = Stroke(n[6] * u, cap = StrokeCap.Round))
        }
    }
}

/** T-721: window to choose the picture of a profile; the first tile is the letter. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfilePictureDialog(title: String, letter: String, current: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val fr = remember { FocusRequester() }
    PageWindow(onClose) { CompositionLocalProvider(LocalInWindow provides true) {
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { fr.requestFocus() }.getOrDefault(false) } }
        Box(Modifier.fillMaxSize().background(DS.Scrim).touchScrim(onClose), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(560.dp).touchCard().windowSurface().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WindowTitle(title)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), maxItemsInEachRow = 5) {
                    for (i in 0..ProfilePicLogic.PICS.size) PictureTile(i, letter, if (i == current) Modifier.focusRequester(fr) else Modifier) { onPick(i) }
                }
            }
        }
    } }
}

@Composable
private fun PictureTile(id: Int, letter: String, modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val pic = ProfilePicLogic.pic(id)
    val spoken = Lang.tr(pic?.name ?: "Kein Bild")
    FocusInkScope(f) {
        // The focus colour stands as a wide edge around the picture, so it is seen on every picture
        Box(
            modifier.size(92.dp).clip(CircleShape).background(focusFill(f, Surf2)).focusOutline(f, CircleShape)
                .onFocusChanged { f = it.isFocused }.semantics { contentDescription = spoken }.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { ProfileFace(pic, letter, 78.dp, f) }
    }
}

/** The picture, or the first letter of the name. */
@Composable
internal fun ProfileFace(pic: ProfilePicLogic.Pic?, letter: String, size: Dp, focused: Boolean) {
    if (pic != null) ProfilePicture(pic, size)
    else androidx.compose.foundation.text.BasicText(
        letter,
        style = androidx.compose.ui.text.TextStyle(
            color = if (focused) focusInk() else Color.White, fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.44f, androidx.compose.ui.unit.TextUnitType.Sp),
            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
        )
    )
}
