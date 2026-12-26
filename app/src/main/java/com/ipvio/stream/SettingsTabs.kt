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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Alignment
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.width

/**
 * Tabs at the top of a long settings page: one tab per section, only the chosen section is shown below.
 * [names] are the tab labels (German dictionary keys, translated like every other text). [key] keeps the chosen tab
 * per page while the page is open, [first] is the tab a page opens on. The content is placed in the parent column of the page, below the tab bar.
 */
@Composable
internal fun SettingsTabs(names: List<String>, key: String, first: Int = 0, content: @Composable (Int) -> Unit) {
    var tab by remember(key) { mutableIntStateOf(names.indexOf(SettingsNav.takeTab()).let { if (it >= 0) it else first }) }
    val shown = tab.coerceIn(0, names.lastIndex)
    SettingsTabBar(names, shown) { tab = it }
    content(shown)
}

/**
 * The tab bar of the settings pages (T-163): text tabs on a hairline, the chosen one bold with an underline, the focused one
 * filled with the focus colour (DESIGN.md 3). With [selectOnFocus] the page switches as soon as a tab is highlighted (Archive page).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SettingsTabBar(names: List<String>, selected: Int, selectOnFocus: Boolean = false, onSelect: (Int) -> Unit) {
    val scroll = rememberScrollState()
    // T-656: the open tab may be off screen, e.g. after a hit of the settings search: position of it from the starting edge
    val open = remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(selected, scroll.maxValue, open.value) {
        val (left, width) = open.value ?: return@LaunchedEffect
        if (!SettingsTabLogic.overflows(scroll.maxValue)) return@LaunchedEffect
        val start = if (rtl) scroll.maxValue + scroll.viewportSize - left - width else left
        SettingsTabLogic.reveal(scroll.value, scroll.viewportSize, start, width)?.let { scroll.scrollTo(it) }
    }
    Column(Modifier.fillMaxWidth()) {
        // One row for all tabs (T-167): it scrolls sideways, so every tab is reached with Left/Right, never by going down.
        // T-218: the row jumps to the focused tab at once (InstantSpec), instead of the app-wide soft scrolling that trailed
        // behind the cursor; only this row is affected, the page below keeps its own scrolling.
        CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
        // Up from the page lands on the nearest tab. A focus group with an enter rule that picked the open tab (T-225, T-228) made the
        // other tabs unreachable on a real Fire TV, so it was taken out (27d5d8bc). Do not add one again without a device test.
        // T-228: the row is a level, so Right from the sidebar finds the way back to a tab.
        // T-656: more tabs than fit: a small arrow beside the row on the side where they follow (as for the seasons, T-633)
        val overflow = SettingsTabLogic.overflows(scroll.maxValue)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (overflow) MoreArrow(scroll.value > 0, AIcon.Left)
            Row(Modifier.weight(1f).returnLevel().horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                names.forEachIndexed { i, n ->
                    SettingsTab(n, i == selected, selectOnFocus,
                        if (i == selected) Modifier.onPlaced { open.value = it.positionInParent().x.toInt() to it.size.width } else Modifier) { onSelect(i) }
                }
            }
            if (overflow) MoreArrow(scroll.value < scroll.maxValue, AIcon.Right)
        }
        }
        Box(Modifier.fillMaxWidth().height(DS.Line).background(DS.Hairline))
    }
}

@Composable
private fun SettingsTab(label: String, selected: Boolean, selectOnFocus: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    // The underline is drawn behind the text: a child with fillMaxWidth inside a wrapping Column would stretch every tab to the
    // full width and the tabs would stack instead of sitting side by side.
    val focus = focusColors()
    val line = if (selected && !f) AccentMark else Color.Transparent
    // Touch keeps the taller tab: it is the whole tap target (48 dp)
    val m = SettingsDensityLogic.metrics(LocalDenseSettings.current && !isTouch())
    FocusInkScope(f) {
        Text(label, color = if (f) focus.text else if (selected) Accent2 else Muted, fontSize = m.tabText.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
            modifier = modifier.clip(RoundedCornerShape(DS.RadiusKey)).background(focusFill(f)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                .onFocusChanged { f = it.isFocused; if (f && selectOnFocus) onClick() }
                .clickable(onClick = onClick)
                .drawBehind { drawRect(line, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx())) }
                .padding(start = 14.dp, end = 14.dp, top = m.tabPadTop.dp, bottom = m.tabPadBottom.dp))
    }
}

/**
 * The small arrow beside a row with more entries than fit (seasons of a series, T-633; settings tabs, T-656). The place stays
 * while the row scrolls, so nothing jumps at its ends. It is not a button: the row is scrolled by the cursor or by swiping.
 */
@Composable
internal fun MoreArrow(more: Boolean, icon: AIcon) {
    Box(Modifier.width(dpx(34)), contentAlignment = Alignment.Center) { if (more) AppIcon(icon, Tok.TextHi, size = dpx(24)) }
}

/** Surface around a group of a settings page (a profile, a playlist, a box with a QR code): solid (T-388). */
@Composable
internal fun Modifier.settingsPanel(): Modifier =
    clip(RoundedCornerShape(DS.RadiusKey)).background(Surf)
