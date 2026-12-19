package com.ipvio.stream

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

/**
 * T-342a (test builds, bit [BillboardBakeMask.LIGHT_BACKDROP] of `bb_mask2`): the billboard background drawn like the VOD screens of
 * IMD TV (see [LightBackdropLogic]). Replaces [BillboardBackdrop] on Home while the bit is set; release builds never set it.
 *
 * What it leaves out on purpose (so the measurement shows the cost of the full-window background): no bake, no cross-fade between
 * titles (a cut), no full-window shade, no trailer, no cinema view (the w780 picture). The live channel keeps its box, still and
 * muted preview ([LiveBackdropBox]); its fades are drawn over that box only.
 *
 * [fade] is the fade of the whole billboard; its alpha goes into each draw ([CompositingStrategy.ModulateAlpha]), so a fade needs no
 * extra buffer. The picture and its fades overlap, so a half-faded billboard looks a little lighter than a group fade would.
 */
@Composable
internal fun LightBackdrop(item: Item?, modifier: Modifier, fade: (() -> Float)?, liveOn: Boolean) {
    val bg = Bg
    val left = remember(bg) { LightBackdropLogic.LEFT_FADE.map { (x, a) -> x to bg.copy(alpha = a) }.toTypedArray() }
    val bottom = remember(bg) { LightBackdropLogic.BOTTOM_FADE.map { (y, a) -> y to bg.copy(alpha = a) }.toTypedArray() }
    val fadeMod = if (fade == null) Modifier else Modifier.graphicsLayer {
        alpha = fade()
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
    Box(modifier.then(fadeMod)) {
        if (item != null && item.kind == Kind.LIVE) {
            LiveBackdropBox(item, liveOn)
            LightFades(Modifier.align(Alignment.TopEnd).fillMaxWidth(LightBackdropLogic.WIDTH).aspectRatio(LightBackdropLogic.ASPECT), left, bottom)
        } else if (item != null) {
            val url = backdropUrl(item, rememberMeta(item), cinema = false)
            if (url != null) {
                Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(LightBackdropLogic.WIDTH).aspectRatio(LightBackdropLogic.ASPECT)) {
                    AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
                    LightFades(Modifier.fillMaxSize(), left, bottom)
                }
            }
        }
    }
}

/** The two fades over the picture box (left and bottom edge into the theme background); [modifier] gives the box. Made once per size. */
@Composable
private fun LightFades(modifier: Modifier, left: Array<Pair<Float, Color>>, bottom: Array<Pair<Float, Color>>) {
    Box(
        modifier.drawWithCache {
            val h = Brush.horizontalGradient(*left)
            val v = Brush.verticalGradient(*bottom)
            onDrawBehind {
                drawRect(h)
                drawRect(v)
            }
        }
    )
}
