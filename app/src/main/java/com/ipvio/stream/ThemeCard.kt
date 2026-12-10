package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Colour choice card (T-163, DESIGN.md 4.1): a small app preview in the colours of the choice with its name.
 * [bg] is the page colour, [fill] the accent (buttons), [highlight] the second colour (highlights). A check marks the chosen one;
 * focus is the 4 dp white border. [onFocus] feeds the live preview of the Design page.
 */
@Composable
internal fun ThemeCard(
    name: String, bg: Color, fill: Color, highlight: Color, selected: Boolean, modifier: Modifier = Modifier,
    onFocus: ((Boolean) -> Unit)? = null, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "themeCard")
    val shape = RoundedCornerShape(DS.RadiusCard)
    Box(
        modifier.graphicsLayer { scaleX = sc; scaleY = sc }.height(96.dp).clip(shape).background(bg)
            .border(if (f) DS.PictureFocusBorder else DS.Line, if (f) DS.FocusFill else DS.Hairline, shape)
            .onFocusChanged { if (f != it.isFocused) { f = it.isFocused; onFocus?.invoke(it.isFocused) } }
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(64.dp).height(8.dp).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Color.White.copy(alpha = 0.5f)))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(44.dp).height(22.dp).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(fill))
                Box(Modifier.width(22.dp).height(6.dp).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(highlight))
            }
        }
        Text(name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 10.dp, end = 34.dp, bottom = 8.dp))
        if (selected) AppIcon(AIcon.Check, Color.White, size = 20.dp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 8.dp))
    }
}
