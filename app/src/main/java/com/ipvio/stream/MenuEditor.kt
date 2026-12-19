package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Settings > Menu (T-163): the same editor as "Customize home" (see [BlockRow]): OK picks an entry up, Up/Down moves it, OK drops it,
 * a pill shows or hides it. Start and Settings can be moved but never hidden. The miniature on the right shows the sidebar in its
 * chosen position, with or without text, with the shown entries in the chosen order.
 */
@Composable
internal fun MenuEditorPage(ctx: Context) {
    val mobile = MobilePrefs.isMobile(ctx)
    // T-224l: on a phone or tablet (the "Up" / "Down" pills exist) the hint names taps, not OK
    Hint(RestTouchLogic.menuHintKey(mobile, "OK: Eintrag greifen und ablegen. Hoch und Runter verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“."))
    var grabbed by remember { mutableStateOf<Int?>(null) }
    var focused by remember { mutableStateOf<Int?>(null) }
    BackHandler(enabled = grabbed != null) { grabbed = null }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(1f).widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppSettings.menuOrder.toList().forEachIndexed { i, id ->
                // key(id): the row (and the focus on it) moves together with the entry, so the cursor follows it
                key(id) {
                    val canHide = id != 0 && id != 5   // Start and Settings stay visible
                    BlockRow(
                        number = i + 1, title = MENU_LABELS[id], on = id !in AppSettings.menuHidden, grabbed = grabbed == id, mobile = mobile,
                        canGrab = true, canHide = canHide, note = if (canHide) null else "Immer sichtbar",
                        onFocus = { if (it) focused = id else if (focused == id) focused = null },
                        onGrab = { grabbed = if (grabbed == id) null else id },
                        onMove = { AppSettings.moveMenu(ctx, id, it) },
                        onToggle = { if (canHide) AppSettings.toggleMenu(ctx, id) }
                    )
                }
            }
        }
        // T-224l (P14): no miniature on a phone, the rows get the whole width
        if (RestTouchLogic.layoutPreviewShown(mobile)) MenuPreview(grabbed ?: focused, Modifier.width(320.dp))
    }
    ConfirmPill("Standard-Reihenfolge wiederherstellen") { grabbed = null; AppSettings.setMenuDefault(ctx) }
}

/** Miniature of the sidebar next to a content area; the focused or picked-up entry is outlined. */
@Composable
private fun MenuPreview(activeId: Int?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(DS.RadiusCard)
    val shown = AppSettings.menuOrder.filter { it !in AppSettings.menuHidden }
    val pos = SidebarPrefs.pos
    val labels = SidebarPrefs.labels
    val top = pos == SidebarPrefs.TOP
    @Composable
    fun entry(id: Int) {
        val on = id == activeId
        Row(
            Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).border(if (on) 2.dp else 0.dp, if (on) AccentMark else Color.Transparent, RoundedCornerShape(DS.RadiusBadge)).padding(2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (on) AccentMark else DS.Overlay3))
            if (labels && !top) Text(MENU_LABELS[id], color = if (on) Color.White else Muted, fontSize = 13.sp, maxLines = 1)
        }
    }
    val bar: @Composable () -> Unit = {
        if (top) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { shown.forEach { entry(it) } }
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { shown.forEach { entry(it) } }
    }
    val content: @Composable (Modifier) -> Unit = { m -> Box(m.clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Overlay2)) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().height(if (top) 150.dp else 280.dp).clip(shape).background(DS.Overlay1).border(DS.Line, DS.Hairline, shape).padding(10.dp)) {
            when (pos) {
                SidebarPrefs.RIGHT -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { content(Modifier.weight(1f).fillMaxHeight()); bar() }
                SidebarPrefs.TOP -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) { bar(); content(Modifier.fillMaxWidth().weight(1f)) }
                else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { bar(); content(Modifier.weight(1f).fillMaxHeight()) }
            }
        }
        val a = activeId?.let { MENU_LABELS.getOrNull(it) }
        if (a != null) Text(a, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}
