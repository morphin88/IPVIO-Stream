package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView

internal fun applyStyle(v: PlayerView) {
    val sv = v.subtitleView ?: return
    sv.setApplyEmbeddedStyles(false)
    sv.setApplyEmbeddedFontSizes(false)
    val fg = SubStyle.COLORS[AppSettings.subColor].second.toInt()
    val bg = SubStyle.BGS[AppSettings.subBg].second.toInt()
    val edge = when (AppSettings.subEdge) {
        0 -> CaptionStyleCompat.EDGE_TYPE_NONE
        1 -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        else -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
    }
    sv.setStyle(CaptionStyleCompat(fg, bg, android.graphics.Color.TRANSPARENT, edge, android.graphics.Color.BLACK, null))
    sv.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * SubStyle.SIZES[AppSettings.subSize].second)
}

internal fun findActivity(c: Context): ComponentActivity? =
    generateSequence<Context>(c) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<ComponentActivity>().firstOrNull()
