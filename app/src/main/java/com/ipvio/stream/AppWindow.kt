package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** True inside a window ([AppDialog], [AppPopup]): an input field is lighter than the almost black surface there, darker than the page elsewhere. */
internal val LocalInWindow = compositionLocalOf { false }

/**
 * T-391: every dialog of the app. A dialog is a window of its own and starts with the density and the text direction of the system: without
 * this it ignores the display size and the text size of the app and is not mirrored in Arabic and Hebrew. Do not call `Dialog` directly.
 * [dim] is the darkening of the page behind (null = the system's value).
 */
@Composable
internal fun AppDialog(
    onDismissRequest: () -> Unit, properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    dim: Float? = null, content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        if (dim != null) (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(dim)
        CompositionLocalProvider(
            LocalDensity provides density, LocalLayoutDirection provides direction, LocalInWindow provides true, content = { FocusInkScope(false, content) }
        )
    }
}

/** The same for a menu that hangs on an element (see [AppDialog]). It takes the focus. */
@Composable
internal fun AppPopup(position: PopupPositionProvider, onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    Popup(popupPositionProvider = position, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true)) {
        CompositionLocalProvider(
            LocalDensity provides density, LocalLayoutDirection provides direction, LocalInWindow provides true, content = { FocusInkScope(false, content) }
        )
    }
}

/** Surface of a window: almost black with a hairline. No shadow and no blur, so a weak device draws one plain surface. */
internal fun Modifier.windowSurface(radius: Dp = DS.RadiusCapsule): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(KeyWell).border(DS.Line, DS.GlassLine, shape)
}

/** Card of a window, never larger than the screen. [scroll] = the whole content scrolls (short texts on a phone); long lists scroll themselves. */
@Composable
internal fun WindowCard(
    width: Dp, modifier: Modifier = Modifier, scroll: Boolean = false, gap: Dp = 14.dp,
    padding: PaddingValues = PaddingValues(24.dp), content: @Composable ColumnScope.() -> Unit
) = KeyGroup { group ->   // T-491: a window is one group, its main button steps back while the cursor is anywhere else in it
    Column(
        Modifier.padding(12.dp).width(width).then(modifier).then(group).windowSurface()
            .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap), content = content
    )
}

/** Heading of a window. */
@Composable
internal fun WindowTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, color = Tok.TextHi, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, modifier = modifier)

/** Running text of a window. */
@Composable
internal fun WindowText(text: String, modifier: Modifier = Modifier, raw: Boolean = false) =
    Text(text, color = Tok.TextMid, fontSize = 17.sp, lineHeight = 24.sp, raw = raw, modifier = modifier)

/** Buttons of a window; they wrap when a language needs more room. They are one [KeyGroup]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WindowButtons(modifier: Modifier = Modifier, content: @Composable () -> Unit) = KeyGroup { group ->
    FlowRow(modifier.then(group).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
}

/** Requester that takes the focus as soon as its element is on screen: where the cursor starts in a window. Nothing on touch. */
@Composable
internal fun rememberStartFocus(key: Any? = Unit): FocusRequester {
    val req = remember { FocusRequester() }
    val touch = isTouch()
    LaunchedEffect(key) { if (!touch) focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { req.requestFocus() }.getOrDefault(false) } }
    return req
}

/**
 * A question with two answers. The cursor always starts on the harmless answer ([no], first button). [danger] = the other answer removes
 * something: red at rest, never the accent colour. Both buttons keep their text.
 */
@Composable
internal fun AskDialog(title: String, text: String?, yes: String, onNo: () -> Unit, no: String = "Abbrechen", danger: Boolean = true, rawText: Boolean = false, onDismiss: () -> Unit = onNo, onYes: () -> Unit) {
    AppDialog(onDismiss) {
        val start = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 16.dp) {
            WindowTitle(title)
            if (!text.isNullOrBlank()) WindowText(text, raw = rawText)
            WindowButtons {
                PillButton(no, Modifier.focusRequester(start)) { onNo() }
                PillButton(yes, light = !danger, danger = danger) { onYes() }
            }
        }
    }
}
