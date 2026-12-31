package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay

/** What a row of the rail changes: shown below the preview while the row has the focus. [lines] are German keys, read when drawn. */
internal class StudioInfo(val title: String, val spot: StudioLogic.Spot, val keys: String? = null, val lines: () -> List<String>)

/** Lists one level below the rail's page. */
internal enum class StudioSub(val title: String) {
    STYLE("Stil"), DESIGNS("Fertige Designs"), ACCENT("Farbthema"), CUSTOM("Eigene Farben"), BACKGROUND("Hintergrund"), ICON("App-Symbol")
}

/** State of the open studio: the explained row, the open list, undo and the row that gets the focus next. */
@Stable
internal class StudioState(val ctx: Context, val touch: Boolean) {
    var info by mutableStateOf<StudioInfo?>(null)
    var sub by mutableStateOf<StudioSub?>(null)
        private set
    /** Id of the row that takes the focus when the studio or a list opens or closes. */
    var landing by mutableStateOf("")
    /** Id of the picked-up row, if any. */
    var grabbed by mutableStateOf<String?>(null)
    var grabs = 0
    var history by mutableStateOf(UndoHistory<StudioValues>())
        private set
    val park = FocusPark()
    val target = FocusRequester()

    fun show(i: StudioInfo) { info = i; if (i.spot.demo != ViewLive.spot.demo) ViewLive.demoId = null; ViewLive.spot = i.spot }

    /** Every change goes through here, so it can be undone. The same [id] in a row is one step. */
    fun change(id: String, block: () -> Unit) { Look.trial = null; StudioTrial.end(); history = history.before(id, StudioValues.now()); block() }

    fun undo() { grabbed = null; Look.trial = null; StudioTrial.end(); val (v, h) = history.undo(StudioValues.now()); history = h; v?.apply(ctx) }

    fun open(s: StudioSub, landOn: String) { park.park(); landing = landOn; sub = s }

    /** One level back; false = the studio itself closes. */
    fun back(): Boolean {
        if (grabbed != null) { grabbed = null; return true }
        val s = sub ?: return false
        Look.trial = null; StudioTrial.end()
        park.park(); landing = s.title; sub = null
        return true
    }
}

internal val LocalStudio = staticCompositionLocalOf<StudioState> { error("no studio") }

/** The row takes the focus when its list opens ([StudioState.landing]) and explains itself while it has the focus. */
@Composable
internal fun Modifier.studioRow(id: String, info: StudioInfo): Modifier {
    val st = LocalStudio.current
    val now by rememberUpdatedState(info)
    // The explained row changed (picked up, hidden, another value): the explanation follows
    SideEffect { if (st.info?.title == info.title) st.info = info }
    return (if (st.landing == id) focusRequester(st.target) else this).onFocusChanged { if (it.hasFocus) st.show(now) }
}

/**
 * T-388: the Appearance studio. A window over the app: the settings in a rail at the end, the real app smaller next to it
 * ([studioFrame]) and an explanation of the marked setting below. The window covers everything but the preview, so the remote moves
 * only in the rail and nothing that changes is hidden. [goTab], [closeLists] and [openSeries] (false = the playlist has none) bring the app behind to the screen the setting acts on.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppearanceStudio(ctx: Context, goTab: (Int) -> Unit, closeLists: () -> Unit, openSeries: suspend () -> Boolean, onDone: () -> Unit) {
    val touch = isTouch()
    val st = remember(ViewLive.page) { CatPrefs.init(ctx); BrowsePrefs.init(ctx); SportHubPrefs.init(ctx); AppIcon.load(ctx); StudioState(ctx, touch).also { it.landing = ViewLive.row ?: StudioPages.first(ViewLive.page) } }
    // The app behind opens the screen of the marked setting; a quick move over several rows opens nothing
    val screen = ViewLive.spot.screen
    var shown by remember { mutableStateOf<StudioLogic.Screen?>(null) }
    LaunchedEffect(screen) {
        if (shown != null) delay(250)
        if (screen == shown) return@LaunchedEffect
        closeLists()
        val wait = if (shown == StudioLogic.Screen.BROWSE || shown == StudioLogic.Screen.CATEGORIES) 120L else 400L   // the area loads its titles when it opens
        shown = screen
        when (screen) {
            StudioLogic.Screen.HOME -> goTab(MenuLogic.HOME)
            StudioLogic.Screen.BROWSE -> { goTab(1); delay(wait); AppNav.openBrowseSignal++ }
            StudioLogic.Screen.CATEGORIES -> { goTab(1); delay(wait); AppNav.openCatsSignal++ }
            StudioLogic.Screen.SPORT -> goTab(MenuLogic.SPORT)
            StudioLogic.Screen.SERIES -> if (!openSeries()) goTab(1)
        }
    }
    // T-430: the studio keeps the size it opened with, so display and text size change in the preview only. A Dialog is built anew
    // when its density changes: the open list and the cursor would be lost.
    val live = LocalDensity.current
    val density = remember { live }
    SideEffect { ViewLive.dp = with(density) { 1.dp.toPx() } }
    // A dialog starts with the density and the text direction of the system: take over the app's
    val direction = LocalLayoutDirection.current
    val rtl = direction == LayoutDirection.Rtl
    CompositionLocalProvider(LocalDensity provides density) {
        Dialog(
            onDismissRequest = { if (!st.back()) onDone() },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)
        ) {
            (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
            CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides direction, LocalStudio provides st, LocalBringIntoViewSpec provides RailSpec) {
                var self by remember { mutableStateOf(Rect.Zero) }
                Box(Modifier.fillMaxSize().onGloballyPositioned { self = Rect(it.positionOnScreen(), it.size.toSize()) }, contentAlignment = AbsoluteAlignment.TopLeft) {
                    if (self == Rect.Zero) return@Box
                    val app = (ViewLive.area ?: self).translate(-self.left, -self.top)
                    val f = StudioLogic.frame(app.width, app.height, with(density) { 1.dp.toPx() }, rtl)
                    val pic = Rect(Offset(app.left + f.x, app.top + f.y), Size(app.width * f.scale, app.height * f.scale))
                    StudioSurround(pic)
                    with(density) {
                        StudioCaption(st, Modifier.absoluteOffset { IntOffset(pic.left.toInt(), pic.bottom.toInt()) }.width(pic.width.toDp()).padding(top = 16.dp))
                        val railX = if (rtl) app.left else app.right - f.rail
                        Rail(st, onDone, Modifier.absoluteOffset { IntOffset(railX.toInt(), app.top.toInt()) }.width(f.rail.toDp()).heightIn(max = app.height.toDp()))
                    }
                }
            }
        }
    }
}

/** The rail scrolls as Compose does by default: only when a row is cut off. The app-wide centring moved the whole rail at every step. */
@OptIn(ExperimentalFoundationApi::class)
private val RailSpec = object : BringIntoViewSpec {}

/** Covers the window around the preview, with rounded corners and a hairline. */
@Composable
private fun StudioSurround(pic: Rect) {
    val fill = KeyWell
    Canvas(Modifier.fillMaxSize()) {
        val hole = RoundRect(pic, CornerRadius(DS.RadiusCard.toPx()))
        drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addRoundRect(hole) }, fill)
        drawPath(Path().apply { addRoundRect(hole) }, DS.GlassLine, style = Stroke(DS.Line.toPx()))
    }
}

/** Name and effect of the marked setting. */
@Composable
private fun StudioCaption(st: StudioState, modifier: Modifier) {
    val i = st.info ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(i.title, color = Tok.TextHi, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        i.lines().forEach { Text(it, color = Tok.TextMid, fontSize = DS.TextBody, lineHeight = 21.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 680.dp)) }
        if (i.keys != null && !st.touch) Text(i.keys, color = Tok.TextLow, fontSize = DS.TextHint, lineHeight = 20.sp, modifier = Modifier.widthIn(max = 680.dp))
    }
}

@Composable
private fun Rail(st: StudioState, onDone: () -> Unit, modifier: Modifier) {
    // The row to go to is attached with the new list: at once, or as soon as it is laid out
    LaunchedEffect(st.sub) {
        if (st.touch) return@LaunchedEffect
        st.park.land(FocusSwapLogic.waitMs(600)) { st.target.requestFocus() }
    }
    val page = ViewLive.page
    Column(modifier.fillMaxHeight().padding(start = 4.dp, end = 20.dp, top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FocusParkAnchor(st.park)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (st.touch && st.sub != null) StudioIcon(AIcon.Left, "Zurück") { st.back() }
            Text(st.sub?.title ?: StudioPages.title(page), color = Tok.TextHi, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
            if (st.touch) QuickClose(onDone)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val spot = StudioLogic.start(page)
            StudioAction("Rückgängig", AIcon.Undo, !st.history.empty, Modifier.weight(1f), StudioInfo("Rückgängig", spot) {
                listOf(if (st.history.empty) "Noch nichts geändert, seit diese Seite offen ist." else "Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.")
            }) { st.undo() }
            StudioAction("Zurücksetzen", AIcon.Refresh, true, Modifier.weight(1f), StudioInfo("Diese Seite zurücksetzen", spot) {
                listOf("Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.")
            }) { st.grabbed = null; st.change("reset") { when (page) { StudioLogic.BOOMER -> Boomer.reset(st.ctx); StudioLogic.SPORT_HUB -> SportHubPrefs.resetLayout(st.ctx); else -> SettingsReset.page(st.ctx, page) } } }
        }
        key(st.sub) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) { StudioPages.Content(page, st) }
        }
    }
}

/** Heading of a group in the rail. */
@Composable
internal fun StudioHeading(text: String) =
    Text(text, color = Tok.TextMid, fontSize = DS.TextHint, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp))

/** Ring around the block of the home screen that the marked row is about. */
internal fun Modifier.studioMark(on: Boolean): Modifier = if (on) border(DS.FocusBorder, AccentMark, RoundedCornerShape(DS.RadiusField)) else this

/** Room for an icon button in the rail. */
internal val StudioKeySize = 48.dp

@Composable
internal fun StudioIcon(icon: AIcon, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    StudioKey(icon, label, modifier.size(touchHeight(StudioKeySize)), onClick = onClick)
