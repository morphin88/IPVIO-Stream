package com.ipvio.stream

import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * T-391: one key of a number pad or an on-screen keyboard, like on a remote control: a solid key; [special] keys (delete, cancel, switch the
 * layer) are darker, so they are told apart at a glance. Focus and a finger fill it with the deep accent colour, the sign stays light.
 * [label] is shown as given to [Text]; an [icon] key needs [spoken] (German key).
 */
@Composable
internal fun InputKey(
    label: String, modifier: Modifier, height: Dp, textSize: TextUnit, special: Boolean = false, icon: AIcon? = null, spoken: String? = null,
    raw: Boolean = false, onFocus: ((Boolean) -> Unit)? = null, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val s by animateFloatAsState(if (f) focusScale(1.06f) else 1f, focusTween(), label = "inputKey")
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (hot) Color.White else if (special) Tok.TextMid else Tok.TextHi
    val name = spoken?.let { Lang.tr(it) }
    FocusInkScope(hot) {
        Box(
            modifier.height(height).focusZoom { s }.clip(shape)
                .background(focusFill(hot, if (special) Surf else Surf2)).focusOutline(hot, shape).keyEdge()
                .border(DS.Line, if (hot && Look.focusStyle == FocusLogic.ACCENT) Accent2 else if (!hot && special) DS.Hairline else Color.Transparent, shape)
                .onFocusChanged { if (f != it.isFocused) { f = it.isFocused; onFocus?.invoke(it.isFocused) } }
                .semantics { if (name != null) contentDescription = name }
                .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (icon != null) AppIcon(icon, ink, size = height * 0.4f)
                if (label.isNotEmpty()) Text(label, color = ink, fontSize = textSize, fontWeight = FontWeight.SemiBold, maxLines = 1, raw = raw)
            }
        }
    }
}

/** The twelve keys of a number pad, in the same places in every language (not mirrored in Arabic and Hebrew). [start] gets the focus requester [startReq]. */
@Composable
internal fun NumberKeys(start: Char, startReq: FocusRequester, keyWidth: Dp, onDigit: (Char) -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    val h = touchHeight(52.dp)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyPadLogic.ROWS.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val m = Modifier.width(keyWidth)
                        when (k) {
                            is KeyPadLogic.Key.Digit -> InputKey(k.d.toString(), if (k.d == start) m.focusRequester(startReq) else m, h, 22.sp, raw = true) { onDigit(k.d) }
                            KeyPadLogic.Key.Delete -> InputKey("", m, h, 22.sp, special = true, icon = AIcon.Backspace, spoken = "Letzte Ziffer löschen") { onDelete() }
                            KeyPadLogic.Key.Cancel -> InputKey("", m, h, 22.sp, special = true, icon = AIcon.Close, spoken = "Abbrechen") { onCancel() }
                        }
                    }
                }
            }
        }
    }
}

/** Number keys of the remote type directly, wherever the focus is. */
internal fun Modifier.remoteDigits(onDigit: (Char) -> Unit): Modifier = onPreviewKeyEvent { e ->
    val ne = e.nativeKeyEvent
    val d = if (ne.action == android.view.KeyEvent.ACTION_DOWN) KeyPadLogic.digitOf(ne.keyCode) else null
    if (d != null) { onDigit(d); true } else false
}

/**
 * Number pad for the PIN: arrow keys and OK, or directly the digit keys of the remote. Four digits submit themselves, so there is no OK key.
 * Used by the parental control, the profiles and the exit of the simple mode. The check and the lock-out are the caller's ([Parental]).
 */
@Composable
internal fun PinPad(title: String, hint: String?, error: String?, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusNowOrSoon(start) }
    // T-502: a PIN is typed with the remote only; the phone keyboard is off meanwhile
    DisposableEffect(Unit) { RemoteHub.fields.block(); onDispose { RemoteHub.fields.unblock() } }
    LaunchedEffect(pin) { if (pin.length == KeyPadLogic.LENGTH) { val p = pin; pin = ""; onSubmit(p) } }
    BackHandler { onCancel() }
    fun add(d: Char) { pin = KeyPadLogic.add(pin, d) }
    Column(Modifier.remoteDigits { add(it) }, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = Tok.TextHi, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        if (hint != null) Hint(hint)
        val spoken = Lang.tr("{0} von 4 Ziffern eingegeben").replace("{0}", pin.length.toString())
        Row(
            Modifier.heightIn(min = 44.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(KeyPadLogic.LENGTH) { i ->
                    Box(Modifier.size(18.dp).clip(CircleShape).background(if (i < pin.length) Accent2 else Color.Transparent).border(DS.Border, Accent2, CircleShape))
                }
            }
            // Next to the dots, two lines at most in a reserved height: the keys never move when an error appears
            if (error != null) {
                AppIcon(AIcon.Warning, DS.Error, size = 18.dp)
                Text(error, color = DS.Error, fontSize = DS.TextBody, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.widthIn(max = 260.dp))
            }
        }
        NumberKeys('5', start, 86.dp, { add(it) }, { pin = pin.dropLast(1) }, onCancel)
    }
}
