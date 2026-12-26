package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent

@Composable
fun FilterPill(text: String, active: Boolean, modifier: Modifier = Modifier, icon: FIcon? = null, caret: Boolean = false, aicon: AIcon? = null, raw: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.06f) else 1f, label = "fp")
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: filter pills are rectangles
    val focus = focusColors()
    // Consistent with the buttons of the detail page (round 15): slightly transparent with a fine border, selection filled light
    val c = ButtonColors(
        focusFill(f, Surf2),
        if (f) focus.text else if (active) Accent2 else Color.White
    )
    FocusInkScope(f) {
        Box(
            modifier.focusZoom { s }
                .height(touchHeight(dpx(42)))   // T-224a: 48 real dp on touch
                .clip(shape)
                .background(c.bg)
                .focusOutline(f, shape)
                .keyEdge()
                .border(1.dp, if (f) focus.line else if (active) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .padding(horizontal = dpx(18)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) FilterIcon(icon, c.text, 20.dp)
                if (aicon != null) AppIcon(aicon, c.text, size = 17.dp)
                if (text.isNotEmpty()) Text(text, color = c.text, fontSize = spx(14.3f), fontWeight = FontWeight.SemiBold, maxLines = 1, raw = raw)
                if (caret) AppIcon(AIcon.Caret, c.text, size = 16.dp)
            }
        }
    }
}

/**
 * T-079: filter tile for the Movies and Series header: icon, value in bold, small setting name below (instead of the round pill).
 * Same focus and click behaviour as [FilterPill]; only used where the tile look is wanted.
 */
@Composable
fun FilterTile(value: String, label: String?, active: Boolean, modifier: Modifier = Modifier, icon: FIcon? = null, caret: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.05f) else 1f, label = "ft")
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: filter tiles are rectangles
    val ink = if (f) focus.text else if (active) Accent2 else Color.White
    FocusInkScope(f) {
        Row(
            modifier.focusZoom { s }
                .widthIn(min = dpx(150)).height(touchHeight(dpx(54)))   // T-224a
                .clip(shape)
                .background(focusFill(f, Surf2)).focusOutline(f, shape)
                .keyEdge()
                .border(1.dp, if (f) focus.line else if (active) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .padding(horizontal = dpx(14)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) FilterIcon(icon, ink, 20.dp)
            Column(verticalArrangement = Arrangement.Center) {
                Text(value, color = ink, fontSize = spx(15f), fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (label != null) Text(label, color = if (f) ink else Muted, fontSize = spx(11f), maxLines = 1)
            }
            if (caret) AppIcon(AIcon.Caret, ink, size = 16.dp)
        }
    }
}

@Composable
fun DropdownTile(
    label: String, value: String, options: List<String>, selected: Int,
    active: Boolean = false, modifier: Modifier = Modifier, icon: FIcon? = null, onPick: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterTile(value, label, active, modifier, icon, caret = true) { open = true }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
}

/** T-079: chip for an active filter; OK removes the filter. [close] draws the small cross. */
@Composable
fun ActiveChip(text: String, close: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (f) focus.text else Color.White
    FocusInkScope(f) {
        Row(
            modifier.height(touchHeight(dpx(32))).clip(shape)   // T-224a
                .background(focusFill(f, Surf2)).focusOutline(f, shape)
                .border(1.dp, if (f) focus.line else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .padding(horizontal = dpx(12)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text, color = ink, fontSize = spx(13f), maxLines = 1)
            if (close) AppIcon(AIcon.Close, ink, size = 14.dp)
        }
    }
}

internal val belowAnchor = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        val x = PopupLogic.x(anchorBounds.left, anchorBounds.right, windowSize.width, popupContentSize.width, layoutDirection == LayoutDirection.Rtl)
        val y = (anchorBounds.bottom + 8).coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

@Composable
fun DropdownPill(
    label: String, value: String, options: List<String>, selected: Int,
    active: Boolean = false, modifier: Modifier = Modifier, icon: FIcon? = null, onPick: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        // With icon: only icon + value (the setting's name is in the opened menu or recognizable from the icon)
        FilterPill(if (icon != null) value else "$label: $value", active, modifier, icon, caret = true) { open = true }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
}

/** T-590: at once, as before; when the target is not laid out yet, again as soon as it is ([focusSoon]). Before, the menu then had no cursor. */
internal suspend fun focusNowOrSoon(target: FocusRequester) {
    val ask = { runCatching { target.requestFocus() }.getOrDefault(false) }
    if (!ask()) focusSoon(FocusSwapLogic.waitMs(100), ask)
}

/** Menu or list of choices on an element. The cursor starts on [selected]. A question that removes something is an [AskDialog], not a menu. */
@Composable
fun OptionPopup(options: List<String>, selected: Int, onDismiss: () -> Unit, icons: List<AIcon?>? = null, closeOnSide: Boolean = false, rest: Color = Color.Transparent, onMark: ((Int) -> Unit)? = null,
    /** T-633: long OK (touch: long press) on a row. [hint] below the list says what it does. */
    onHold: ((Int) -> Unit)? = null, hint: String? = null, onPick: (Int) -> Unit) {
    AppPopup(belowAnchor, onDismiss) {
        val fr = remember { FocusRequester() }
        val startRow = OptionMenuLogic.startRow(selected, options.size)
        val state = rememberLazyListState(maxOf(startRow - 2, 0))
        LaunchedEffect(Unit) { focusNowOrSoon(fr) }
        Column(
            Modifier.width(300.dp).heightIn(max = 340.dp).windowSurface(DS.RadiusKey).padding(8.dp)
                // Playlist lists: Left or Right closes them, like Back (T-077)
                .then(if (closeOnSide) Modifier.onPreviewKeyEvent { e: KeyEvent ->
                    if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)) { onDismiss(); true } else false
                } else Modifier)
        ) {
            // T-401: rows with a surface of their own ([rest], buttons of a menu) stand apart
            LazyColumn(Modifier.weight(1f, fill = false), state = state, verticalArrangement = Arrangement.spacedBy(if (rest == Color.Transparent) 0.dp else 6.dp)) {
                itemsIndexed(options) { i, o ->
                    val start = if (i == startRow) Modifier.focusRequester(fr) else Modifier
                    // T-430: [onMark] hears which row the cursor is on (a preview of the value)
                    OptionRow(o, i == selected, if (onMark != null) start.onFocusChanged { if (it.isFocused) onMark(i) } else start, icons?.getOrNull(i), rest,
                        onHold?.let { hold -> { hold(i) } }) { onPick(i) }
                }
            }
            if (hint != null) Text(hint, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

@Composable
fun OptionRow(text: String, selected: Boolean, modifier: Modifier = Modifier, icon: AIcon? = null, rest: Color = Color.Transparent, onHold: (() -> Unit)? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    // T-113: the focus fill on focus, like every focused row and button (before: highlight frame)
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusCard)
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().clip(shape)
                .background(focusFill(f, rest)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                .then(if (onHold != null) Modifier.favKeys(onHold) else Modifier)
                .tapOrHold(onHold, onClick)
                .touchTarget()   // T-224a
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(26.dp)) {
                if (selected) AppIcon(AIcon.Check, if (f) focus.text else Accent2, size = 18.dp)
                else if (icon != null) AppIcon(icon, if (f) focus.text else if (icon == AIcon.Star) DS.Gold else Muted, size = 18.dp)
            }
            Text(text, color = if (f) focus.text else Color.White, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        }
    }
}

