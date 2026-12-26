package com.ipvio.stream

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One box of a settings page (T-475, B-595): the controls of one setting and their explanation on a common surface, so it is
 * clear what a text belongs to. Rows ([ToggleRow], [SelectRow]) carry their text themselves; this box is for chips, buttons,
 * fields and lists. While one of its controls has the cursor the whole box is scrolled into view, so a text under the last
 * button of a page is not cut off.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingBox(modifier: Modifier = Modifier, padV: Dp = Dp.Unspecified, content: @Composable ColumnScope.() -> Unit) {
    val m = settingsMetrics()
    val view = remember { BringIntoViewRequester() }
    var inside by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    // a box that is higher than about half the screen (long lists) is left alone: scrolling to it could push the cursor out
    val limit = with(LocalDensity.current) { (LocalConfiguration.current.screenHeightDp / 2).dp.toPx() }
    LaunchedEffect(inside) { if (inside && height <= limit) runCatching { view.bringIntoView() } }
    // T-491: a box is one group (docs/DESIGN.md 3)
    KeyGroup { group ->
        Column(
            modifier.then(group).fillMaxWidth().widthIn(max = m.rowMaxWidth.dp)
                .bringIntoViewRequester(view)
                .onFocusChanged { inside = it.hasFocus }
                .onSizeChanged { height = it.height }
                .settingsPanel()
                .padding(horizontal = 18.dp, vertical = if (padV != Dp.Unspecified) padV else (m.togglePadV + 2).dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}
