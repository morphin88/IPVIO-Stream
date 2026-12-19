package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tabs at the top of a long settings page: one tab per section, only the chosen section is shown below.
 * [names] are the tab labels (German dictionary keys, translated like every other text). [key] keeps the chosen tab
 * per page while the page is open. The content is placed in the parent column of the page, below the tab bar.
 */
@Composable
internal fun SettingsTabs(names: List<String>, key: String, content: @Composable (Int) -> Unit) {
    var tab by remember(key) { mutableIntStateOf(0) }
    val shown = tab.coerceIn(0, names.lastIndex)
    SettingsTabBar(names, shown) { tab = it }
    content(shown)
}

/**
 * The tab bar of the settings pages (T-163): text tabs on a hairline, the chosen one bold with an underline, the focused one
 * a white pill (DESIGN.md 3). With [selectOnFocus] the page switches as soon as a tab is highlighted (View page).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SettingsTabBar(names: List<String>, selected: Int, selectOnFocus: Boolean = false, onSelect: (Int) -> Unit) {
    // The chosen tab gets the focus again when the focus comes back into the bar from the page below (T-167).
    val chosen = remember { FocusRequester() }
    Column(Modifier.fillMaxWidth()) {
        // One row for all tabs (T-167): it scrolls sideways, so every tab is reached with Left/Right, never by going down.
        // T-218: the row jumps to the focused tab at once (InstantSpec), instead of the app-wide soft scrolling that trailed
        // behind the cursor; only this row is affected, the page below keeps its own scrolling.
        CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
        // T-225: onEnter only runs on a focus group. Without focusGroup() the row was no focus target, Compose never called
        // onEnter and Up from the page landed on the nearest tab instead of the open one (B-180 never worked).
        // T-228: both focus targets of the row are levels, so Right from the sidebar finds the way back to a tab (the enter rule
        // above then picks the open tab, as before)
        Row(Modifier.fillMaxWidth().returnLevel().horizontalScroll(rememberScrollState())
            .focusProperties { onEnter = { if (FocusReturnLogic.tabBarEntersChosen(requestedFocusDirection == FocusDirection.Left || requestedFocusDirection == FocusDirection.Right) && runCatching { chosen.requestFocus() }.getOrDefault(false)) cancelFocusChange() } },
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { i, n -> SettingsTab(n, i == selected, selectOnFocus, if (i == selected) chosen else null) { onSelect(i) } }
        }
        }
        Box(Modifier.fillMaxWidth().height(DS.Line).background(DS.Hairline))
    }
}

@Composable
private fun SettingsTab(label: String, selected: Boolean, selectOnFocus: Boolean, requester: FocusRequester?, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    // The underline is drawn behind the text: a child with fillMaxWidth inside a wrapping Column would stretch every tab to the
    // full width and the tabs would stack instead of sitting side by side.
    val line = if (selected && !f) Color.White else Color.Transparent
    Text(label, color = if (f) DS.FocusInk else if (selected) Color.White else Muted, fontSize = 18.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(DS.RadiusField)).background(if (f) DS.FocusFill else Color.Transparent)
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { f = it.isFocused; if (f && selectOnFocus) onClick() }
            .clickable(onClick = onClick)
            .drawBehind { drawRect(line, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx())) }
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 13.dp))
}
