package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Design values of the player (key look, T-393). Same spacing and sizes everywhere so everything looks calm and even. */
object PT {
    // Colors (base colors Bg/Surf/Accent1/Accent2/Muted come from Ui.kt)
    val T2 = Tok.TextMid              // second text color
    val Live = DS.SignLive
    val Gold = DS.Gold
    /** Surface of menus, lists and messages over the picture: solid, so it reads on every picture. */
    val PanelBg: Color get() = KeyWell
    val PanelBorder = DS.GlassLine
    val Track = DS.Overlay4
    val Buffered = Color(0x6BFFFFFF)
    /** Dimming behind text that stands on the picture itself. */
    val Shade = Color(0xB8000000)
    val ShadeEnd = Color(0xE6000000)

    // Margins (overscan-safe)
    val MarginX = 56.dp
    val MarginY = 32.dp

    // Buttons
    val BtnSize = 52.dp
    val BtnPrimary = 64.dp
    val BtnGap = 12.dp
    /** T-471: the film bar is about 35 % smaller than the live bar; Play / Pause a little larger than the other keys. */
    val FilmBtn = 34.dp
    val FilmBtnPrimary = 42.dp
    val FilmBtnGap = 8.dp
    /** Least free room between the transport keys and the right group; below it the right group gets its own line. */
    val FilmGroupGap = 24.dp
    /** Bottom margin of the film bar on TV (the line for the names lies above it). */
    val FilmMarginY = 24.dp
    /** Line under the buttons that is always kept free for the name of the focused one. */
    val LabelLine = 28.dp
    /** T-495: distance of the hint plate from the bottom edge. */
    val HintBottom = 16.dp
    /** T-495: width of the centred transport group of a film (four keys, Play / Pause, four gaps). */
    val FilmTransport = FilmBtn * 4 + FilmBtnPrimary + FilmBtnGap * 4
    /** Touch: gap between the keys, room of the short name (two lines) and how much wider than the key it may be. */
    val BtnGapTouch = 32.dp
    val CaptionLine = 38.dp
    val CaptionExtra = 28.dp

    // Menus
    val RowHeight = 50.dp
    val RowGap = 4.dp
}

/** Equal-width digits so clock times do not "jitter". */
val TNUM = TextStyle(fontFeatureSettings = "tnum")

/** Solid surface with a hairline for everything that lies over the picture (menus, messages, seek display). No shadow, no blur. */
internal fun Modifier.playerSurface(radius: Dp = DS.RadiusCapsule): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(PT.PanelBg).border(DS.Line, PT.PanelBorder, shape)
}

/**
 * Dimming under the bottom bar. It belongs to the bar, so it is as high as the bar, and it is already dark enough for white text where the bar's
 * content starts ([fade] below its top edge). On a weak device one plain surface without a gradient.
 */
internal fun Modifier.playerFoot(fade: Dp): Modifier =
    if (DevicePerf.reduceVisuals) drawBehind { drawRect(PT.Shade, topLeft = androidx.compose.ui.geometry.Offset(0f, fade.toPx() / 2f), size = Size(size.width, size.height - fade.toPx() / 2f)) }
    else drawWithCache {
        val full = (fade.toPx() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val brush = Brush.verticalGradient(0f to Color.Transparent, full to PT.Shade, 1f to PT.ShadeEnd)
        onDrawBehind { drawRect(brush) }
    }

/** Dimming behind the title at the top; [fade] is the part below the text where it runs out. */
internal fun Modifier.playerHead(fade: Dp): Modifier =
    if (DevicePerf.reduceVisuals) drawBehind { drawRect(PT.Shade, size = Size(size.width, size.height - fade.toPx() / 2f)) }
    else drawWithCache {
        val full = (1f - fade.toPx() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val brush = Brush.verticalGradient(0f to PT.Shade, full to PT.Shade, 1f to Color.Transparent)
        onDrawBehind { drawRect(brush) }
    }
