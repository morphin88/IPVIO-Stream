package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Top-level navigation tab (B-133): a square-cornered tab with an accent underline on the chosen one,
 * not a pill. Second-level chips (leagues, filters) stay [FilterPill], so the two levels look different.
 * Focus: the tab turns white with dark ink, as elsewhere.
 */
@Composable
fun TopTab(text: String, active: Boolean, modifier: Modifier = Modifier, aicon: AIcon? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusCard)
    val ink = if (f) DS.FocusInk else if (active) Color.White else Tok.TextMid
    Column(
        modifier
            .clip(shape)
            .background(if (f) DS.FocusFill else Color.Transparent)
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick)
            .touchTarget()   // T-224a: 48 real dp on touch, unchanged on TV
            .padding(horizontal = dpx(16), vertical = dpx(6)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
            if (aicon != null) AppIcon(aicon, ink, size = dpx(20))
            Text(text, color = ink, fontSize = spx(18), fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
        }
        // The accent underline marks the chosen top-level tab (not shown while the tab has focus)
        Box(
            Modifier.padding(top = dpx(6)).fillMaxWidth().height(3.dp)
                .background(if (active && !f) AccentMark else Color.Transparent)
        )
    }
}
