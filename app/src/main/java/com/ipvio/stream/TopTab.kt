package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * Top-level navigation tab (B-133): a square-cornered tab with an accent underline on the chosen one,
 * not a pill. Second-level chips (leagues, filters) stay [FilterPill], so the two levels look different.
 * Focus: deep accent colour with light text; the chosen one is written in the accent colour (T-391).
 */
@Composable
fun TopTab(text: String, active: Boolean, modifier: Modifier = Modifier, aicon: AIcon? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (f) Color.White else if (active) Accent2 else Tok.TextMid
    FocusInkScope(f) {
        Column(
            modifier
                .clip(shape)
                .background(focusFill(f, Color.Transparent)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .touchTarget()   // T-224a: 48 real dp on touch, unchanged on TV
                // Drawn behind the text: a line as a child with the full width stretched the tab over the whole row and pushed the next tab off the screen (T-391)
                .drawBehind { if (active && !f) drawRect(AccentMark, Offset(0f, size.height - DS.ProgressHeight.toPx()), Size(size.width, DS.ProgressHeight.toPx())) }
                .padding(horizontal = dpx(16)).padding(top = dpx(6), bottom = dpx(13)),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
                if (aicon != null) AppIcon(aicon, ink, size = dpx(20))
                Text(text, color = ink, fontSize = spx(18), fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}
