package com.ipvio.stream

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MenuIcon(id: Int, color: Color, modifier: Modifier = Modifier) {
    val color = onFocusInk(color)
    Canvas(modifier.size(26.dp)) {
        val s = size.minDimension
        // Stroke width in proportion to size (like the outline icons in the design)
        val sw = Stroke(width = maxOf(1.4.dp.toPx(), s * 0.085f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = sw.width
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = w, cap = StrokeCap.Round)
        fun rect(x: Float, y: Float, rw: Float, rh: Float, r: Float) =
            drawRoundRect(color, topLeft = Offset(x * s, y * s), size = Size(rw * s, rh * s), cornerRadius = CornerRadius(r * s), style = sw)
        // Icons as in the design draft (outline style)
        when (id) {
            0 -> { // Home: house
                val p = Path().apply {
                    moveTo(.12f * s, .5f * s); lineTo(.5f * s, .15f * s); lineTo(.88f * s, .5f * s)
                    moveTo(.22f * s, .44f * s); lineTo(.22f * s, .86f * s); lineTo(.78f * s, .86f * s); lineTo(.78f * s, .44f * s)
                }
                drawPath(p, color, style = sw)
            }
            1 -> { // Movies: film strip
                rect(.14f, .14f, .72f, .72f, .1f)
                line(.32f, .14f, .32f, .86f); line(.68f, .14f, .68f, .86f)
                line(.14f, .38f, .32f, .38f); line(.14f, .62f, .32f, .62f)
                line(.68f, .38f, .86f, .38f); line(.68f, .62f, .86f, .62f)
            }
            2 -> { // Series: clapperboard
                rect(.12f, .38f, .76f, .48f, .08f)
                val p = Path().apply {
                    moveTo(.12f * s, .38f * s); lineTo(.16f * s, .2f * s); lineTo(.86f * s, .12f * s); lineTo(.88f * s, .3f * s); close()
                }
                drawPath(p, color, style = sw)
                line(.36f, .17f, .42f, .34f); line(.6f, .14f, .66f, .32f)
            }
            3 -> { // Live TV: television with antenna
                rect(.1f, .3f, .8f, .56f, .1f)
                line(.34f, .12f, .5f, .3f); line(.66f, .12f, .5f, .3f)
            }
            4 -> { // Search: magnifying glass
                drawCircle(color, radius = .26f * s, center = Offset(.44f * s, .44f * s), style = sw)
                line(.63f, .63f, .86f, .86f)
            }
            5 -> { // Settings: gear
                val c = Offset(.5f * s, .5f * s)
                for (k in 0 until 8) {
                    val a = Math.toRadians(k * 45.0)
                    val cx = kotlin.math.cos(a).toFloat(); val cy = kotlin.math.sin(a).toFloat()
                    drawLine(color, Offset(c.x + cx * .3f * s, c.y + cy * .3f * s), Offset(c.x + cx * .4f * s, c.y + cy * .4f * s), strokeWidth = w * 1.5f, cap = StrokeCap.Round)
                }
                drawCircle(color, radius = .27f * s, center = c, style = sw)
                drawCircle(color, radius = .1f * s, center = c, style = sw)
            }
            6 -> { // EPG: list with dots
                for (y in listOf(.26f, .5f, .74f)) {
                    drawCircle(color, radius = .055f * s, center = Offset(.18f * s, y * s))
                    line(.34f, y, .88f, y)
                }
            }
            7 -> { // Favorites: heart
                val p = Path().apply {
                    moveTo(.5f * s, .84f * s)
                    cubicTo(.08f * s, .56f * s, .06f * s, .2f * s, .3f * s, .18f * s)
                    cubicTo(.42f * s, .17f * s, .48f * s, .26f * s, .5f * s, .32f * s)
                    cubicTo(.52f * s, .26f * s, .58f * s, .17f * s, .7f * s, .18f * s)
                    cubicTo(.94f * s, .2f * s, .92f * s, .56f * s, .5f * s, .84f * s)
                    close()
                }
                drawPath(p, color, style = sw)
            }
            8 -> { // My List: bookmark
                val p = Path().apply {
                    moveTo(.26f * s, .12f * s); lineTo(.74f * s, .12f * s); lineTo(.74f * s, .88f * s)
                    lineTo(.5f * s, .68f * s); lineTo(.26f * s, .88f * s); close()
                }
                drawPath(p, color, style = sw)
            }
            9 -> { // History: clock with hands
                drawCircle(color, radius = .38f * s, center = Offset(.5f * s, .5f * s), style = sw)
                line(.5f, .5f, .5f, .28f)
                line(.5f, .5f, .66f, .6f)
            }
            10 -> { // Sport: cup with two handles (maintainer's choice, 26 Dec 2026)
                val p = Path().apply {
                    // bowl
                    moveTo(.3f * s, .14f * s); lineTo(.7f * s, .14f * s); lineTo(.7f * s, .36f * s)
                    cubicTo(.7f * s, .5f * s, .61f * s, .6f * s, .5f * s, .6f * s)
                    cubicTo(.39f * s, .6f * s, .3f * s, .5f * s, .3f * s, .36f * s)
                    close()
                    // handles
                    moveTo(.3f * s, .22f * s); lineTo(.15f * s, .22f * s)
                    cubicTo(.15f * s, .37f * s, .21f * s, .43f * s, .33f * s, .45f * s)
                    moveTo(.7f * s, .22f * s); lineTo(.85f * s, .22f * s)
                    cubicTo(.85f * s, .37f * s, .79f * s, .43f * s, .67f * s, .45f * s)
                }
                drawPath(p, color, style = sw)
                line(.5f, .6f, .5f, .84f)
                line(.32f, .86f, .68f, .86f)
            }
            11 -> { // Downloads: arrow down into a tray
                line(.5f, .12f, .5f, .6f)
                line(.3f, .42f, .5f, .62f); line(.7f, .42f, .5f, .62f)
                val p = Path().apply {
                    moveTo(.14f * s, .6f * s); lineTo(.14f * s, .86f * s); lineTo(.86f * s, .86f * s); lineTo(.86f * s, .6f * s)
                }
                drawPath(p, color, style = sw)
            }
            12 -> { // Archive: clock with a counter-clockwise arc
                drawArc(color, 60f, 280f, false, topLeft = Offset(.14f * s, .14f * s), size = Size(.72f * s, .72f * s), style = sw)
                line(.5f, .5f, .5f, .3f)
                line(.5f, .5f, .64f, .58f)
                line(.18f, .3f, .24f, .5f); line(.18f, .3f, .38f, .34f)
            }
            13 -> { // Discover (T-275e): a large and a small four-point sparkle, outline (as AIcon.Sparkle, drawn as a line)
                fun star(cx: Float, cy: Float, r: Float, k: Float) = Path().apply {
                    moveTo(cx * s, (cy - r) * s); lineTo((cx + k) * s, (cy - k) * s); lineTo((cx + r) * s, cy * s)
                    lineTo((cx + k) * s, (cy + k) * s); lineTo(cx * s, (cy + r) * s); lineTo((cx - k) * s, (cy + k) * s)
                    lineTo((cx - r) * s, cy * s); lineTo((cx - k) * s, (cy - k) * s); close()
                }
                drawPath(star(.42f, .44f, .32f, .09f), color, style = sw)
                drawPath(star(.78f, .78f, .12f, .035f), color, style = sw)
            }
            15 -> { // Kids (T-276g): a face, outline
                drawCircle(color, radius = .40f * s, center = Offset(.5f * s, .5f * s), style = sw)
                drawCircle(color, radius = .05f * s, center = Offset(.36f * s, .43f * s))
                drawCircle(color, radius = .05f * s, center = Offset(.64f * s, .43f * s))
                val p = Path()
                p.moveTo(.33f * s, .62f * s)
                p.quadraticBezierTo(.5f * s, .78f * s, .67f * s, .62f * s)
                drawPath(p, color, style = sw)
            }
            14 -> { // Anime (T-276f): a five-point star, outline
                val p = Path()
                for (k in 0 until 10) {
                    val a = Math.toRadians(k * 36.0 - 90.0)
                    val r = if (k % 2 == 0) .42f else .18f
                    val x = (.5f + r * kotlin.math.cos(a).toFloat()) * s
                    val y = (.52f + r * kotlin.math.sin(a).toFloat()) * s
                    if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, color, style = sw)
            }
            else -> {
                for (y in listOf(.26f, .5f, .74f)) line(.12f, y, .88f, y)
            }
        }
    }
}

// Sidebar (round 14): collapsed only icons (always visible), with focus it expands over the content and shows the texts
private val SidebarBg: Color get() = lerp(Look.bg, Color.Black, 0.25f)
private val SidebarInk = Tok.TextMid

/** Position and style of the sidebar (round 20): left, right or top; icons only or always with text. */
object SidebarPrefs {
    const val LEFT = 0
    const val RIGHT = 1
    const val TOP = 2
    val POS_NAMES = listOf("Links", "Rechts", "Oben")
    var pos by mutableIntStateOf(LEFT)
        private set
    /** Always with text (otherwise icons only, texts when entering). */
    var labels by mutableStateOf(false)
        private set

    fun init(c: android.content.Context) {
        val p = Profiles.sp(c, "ipvio_side")
        pos = p.getInt("pos", LEFT).coerceIn(LEFT, TOP)
        labels = p.getBoolean("labels", false)
    }

    fun set(c: android.content.Context, pos: Int = this.pos, labels: Boolean = this.labels) {
        this.pos = pos.coerceIn(LEFT, TOP); this.labels = labels
        Profiles.sp(c, "ipvio_side").edit().putInt("pos", this.pos).putBoolean("labels", labels).apply()
    }

    /** T-430: position and text of the bar in memory only, for the studio's preview. */
    fun preview(pos: Int, labels: Boolean) { this.pos = pos.coerceIn(LEFT, TOP); this.labels = labels }

    /** Open width of the bar (issue #283), set by [Sidebar] from the longest entry. */
    var openW: androidx.compose.ui.unit.Dp by mutableStateOf(dpx(250))
        private set

    fun updateOpenW(w: androidx.compose.ui.unit.Dp) { openW = w }

    /** T-394: width of the closed bar in design pixels: icons only on TV, with the names below them on touch ([TouchLayoutLogic.railWidth]). */
    var rail: Float by androidx.compose.runtime.mutableFloatStateOf(TouchLayoutLogic.RAIL_TV)
        private set

    fun updateRail(px: Float) { rail = px }

    fun align(): Alignment = when (pos) { RIGHT -> Alignment.CenterEnd; TOP -> Alignment.TopCenter; else -> Alignment.CenterStart }
}

/** Height of the bar at the top. */
val TopBarH: androidx.compose.ui.unit.Dp get() = dpx(68)

/** Space for the sidebar at the content (left, right or top). */
fun Modifier.sidebarPad(): Modifier = when (SidebarPrefs.pos) {
    SidebarPrefs.RIGHT -> this.padding(end = DS.SidebarW)
    SidebarPrefs.TOP -> this.padding(top = TopBarH)
    else -> this.padding(start = DS.SidebarW)
}

/** Distance from the left to the content (only with the bar on the left). */
val SideStart: androidx.compose.ui.unit.Dp get() = if (SidebarPrefs.pos == SidebarPrefs.LEFT) DS.SidebarW else 0.dp

@Composable
fun Sidebar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier, activeFocus: FocusRequester, onFocusIn: (Boolean) -> Unit) =
    SidebarBar(tab, onTab, modifier, activeFocus, onFocusIn)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SidebarBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier, activeFocus: FocusRequester, onFocusIn: (Boolean) -> Unit) {
    var focusIn by remember { mutableStateOf(false) }   // = the sidebar has focus
    val pos = SidebarPrefs.pos
    // While the View live preview is open the app is only looked at: the bar does not open by itself (only "always with text" does)
    // T-285g: and not before the first D-pad, OK or Back key since the start: the first focus can land here before the big
    // picture is there, and the bar opened and closed again by itself (the focused entry is still shown filled white)
    // T-388: the menu page of the studio shows the bar open, so the names can be read
    // T-670: not on touch (a box counted as touch is used with a remote; see [TouchLayoutLogic.barOpens])
    val touch = isTouch()
    val opened = TouchLayoutLogic.barOpens(focusIn, StartKeys.pressed, ViewLive.active, ViewLive.demo == StudioLogic.Demo.MENU, touch)
    val expanded = opened || SidebarPrefs.labels
    val fm = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    // Issue #283: the open width follows the longest entry (bold, the widest case), measured with the entries' font size
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = TextStyle(fontSize = spx(19), fontWeight = FontWeight.Bold)
    // Issue #331: right-to-left languages show translated labels, so their translations are measured (see SidebarWidthLogic)
    val langCode = Lang.code()
    val fonts = LocalFontFamilyResolver.current
    val longestLabelDp = remember(textMeasurer, density, Design.k, langCode) {
        // T-590: every screen has a sidebar of its own; the labels are measured once for all of them
        longestLabel.get(LabelKey(density.density, density.fontScale, labelStyle.fontSize, langCode, fonts)) {
            val labels = SidebarWidthLogic.labelsToMeasure(MENU_LABELS + "Handy-Suche", langCode) { Lang.tr(it) }
            val px = labels.maxOf { textMeasurer.measure(it, labelStyle, maxLines = 1).size.width }
            with(density) { px.toDp().value }
        }
    }
    LaunchedEffect(tab) { HeaderFocus.mark.areaShown(tab) }   // T-590
    LaunchedEffect(longestLabelDp, Design.k) {
        SidebarPrefs.updateOpenW(SidebarWidthLogic.openWidthDp(longestLabelDp, Design.k).dp)
    }
    val ctx = LocalContext.current
    // T-275e: Discover has its own gate on top of menu_hidden (on: shown; off: hidden, or dimmed with "Off" by the user's
    // choice). Read again when a Discover switch changes, the profile changes or another area opens (e.g. after a key was added).
    val discover = remember(DiscoverGate.version, Profiles.active, tab) { discoverEntry(ctx) }
    // T-476: Downloads is shown like every other entry (before: only once a download existed). Asking the store still starts
    // the download engine after the first frame (T-095), so queued downloads go on after a restart of the app.
    LaunchedEffect(Unit) { DownloadStore.hasAny(ctx) }
    // T-276f: the Anime entry only while its hub is switched on (per profile)
    val animeHub = remember(SmartCatSettings.version, Profiles.active, tab) { SmartCatSettings.settings(ctx).animeHub(MetaRepo.enabled()) }
    // T-276g: the same for the Kids entry
    val kidsHub = remember(SmartCatSettings.version, Profiles.active, tab) { SmartCatSettings.settings(ctx).kidsHub(MetaRepo.enabled()) }
    val visible = AnimeHubLogic.gate(
        AnimeHubLogic.gate(DiscoverMenuLogic.gate(MenuLogic.visible(AppSettings.menuOrder, AppSettings.menuHidden), discover), animeHub), kidsHub, MenuLogic.KIDS
    )
    // T-394: nothing opens the bar on touch, so its entries carry their names below the icons
    val railStyle = TextStyle(fontSize = spx(RAIL_TEXT), fontWeight = FontWeight.Bold)
    val railPx = remember(textMeasurer, density, Design.k, Design.minSp, langCode, visible, touch) {
        // The longest single word: a longer name takes a second line instead of widening the bar
        if (!touch) 0f else with(density) { visible.flatMap { TouchLayoutLogic.words(Lang.tr(MENU_LABELS[it])) }.maxOfOrNull { textMeasurer.measure(it, railStyle, maxLines = 1).size.width }?.toDp()?.value ?: 0f } / Design.k
    }
    LaunchedEffect(railPx, touch) { SidebarPrefs.updateRail(TouchLayoutLogic.railWidth(railPx, touch)) }
    val dimmedId = if (discover == DiscoverMenuLogic.Entry.DIMMED) MenuLogic.DISCOVER else -1
    val activeVisible = tab in visible
    // Entry that receives the "active" focus requester: the active tab, or the first entry when the active tab is hidden
    // (Search is hidden by default); without it Back from the search results had no sidebar item to go to (T-013)
    val anchorId = if (activeVisible) tab else visible.firstOrNull()
    // Back into the content: the direction away from the bar
    val outKey = when (pos) { SidebarPrefs.RIGHT -> Key.DirectionLeft; SidebarPrefs.TOP -> Key.DirectionDown; else -> Key.DirectionRight }
    val onPick: (Int) -> Unit = { id ->
        AppNav.focusTab = id
        HeaderFocus.returnTo = null
        SidebarReturn.memory.reset()   // T-228: a new screen or tab has nothing to go back to
        onTab(id)
        scope.launch {
            delay(200)
            // As long as the sidebar still has the focus, keep trying: first the content's target,
            // then "into the content". A single attempt fails if the list is still loading.
            var n = 0
            while (focusIn && n < 14) {
                val ok = ContentFocus.tab == id && runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)
                if (ok) AppNav.focusTab = -1
                if (!ok && n >= 4) runCatching {
                    fm.moveFocus(when (pos) { SidebarPrefs.RIGHT -> FocusDirection.Left; SidebarPrefs.TOP -> FocusDirection.Down; else -> FocusDirection.Right })
                }
                delay(100)
                n++
            }
        }
    }
    val group = Modifier
        .focusProperties { enterTo { if (activeVisible) activeFocus else FocusRequester.Default } }
        // Back to the last selected element in the content (not to the element next to the menu entry).
        // T-228 (A6): first the element the cursor came from (lists, grids, rows, settings pages: SidebarReturn), then the
        // element remembered by trackFocus(), then the screen's content target; else the key goes on to the default search.
        .onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.key == outKey) {
                SidebarReturnLogic.firstThatWorks(
                    listOf({ SidebarReturn.restore() }, { ContentMemory.restore() }, { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) }),
                    cursorLeftSidebar = { !focusIn }
                )
            } else false
        }
        .focusGroup()
        .onFocusChanged {
            if (it.hasFocus && !focusIn) SidebarReturn.memory.sidebarEntered(Calm.keyCount)
            focusIn = it.hasFocus; onFocusIn(it.hasFocus)
        }

    if (pos == SidebarPrefs.TOP) {
        // Bar at the top: icons with text side by side
        Row(
            modifier.fillMaxWidth().height(TopBarH).background(SidebarBg)
                .drawBehind { drawLine(DS.Hairline, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1f) }
                .then(group)
                // Many menu entries: the bar can be shifted sideways (the selected entry moves into view)
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = dpx(28)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dpx(8), Alignment.CenterHorizontally)   // T-476: centred
        ) {
            visible.forEach { id ->
                SideItem(id, MENU_LABELS[id], id == tab, true, Modifier.studioMark(ViewLive.demo == StudioLogic.Demo.MENU && ViewLive.spot.menuId == id).then(if (id == anchorId) Modifier.focusRequester(activeFocus) else Modifier), horizontal = true, dimmed = id == dimmedId) { onPick(id) }
            }
            if (!touch) PhoneSearchItem(true, Modifier, horizontal = true)   // T-224d: no phone-search entry on touch (H2)
        }
        return
    }

    val rail = touch && !expanded
    val right = pos == SidebarPrefs.RIGHT
    // T-353: the physical side (Arabic and Hebrew mirror the layout, so the bar at the start edge is on the right)
    val physRight = SidebarWidthLogic.sideOnRight(right, SidebarWidthLogic.isRtl(Lang.code()))
    val w by animateDpAsState(if (expanded) DS.SidebarOpenW else DS.SidebarCollapsedW, if (Look.motion == 0) snap() else tween(220), label = "sideW")
    BoxWithConstraints(modifier.fillMaxHeight()) {
        // T-334: on TV all entries must fit without scrolling: smaller item height and gap when the column is too short
        val fit = if (touch) SidebarFitLogic.STEPS.first() else SidebarFitLogic.choose(maxHeight.value / Design.k, visible.size)
        // Expanded (only with "icons only"): darken the content behind so the texts are well readable
        // Not on a weak device: the bar itself is opaque, the texts read well without it
        if (opened && !SidebarPrefs.labels && !DevicePerf.reduceVisuals) Box(
            Modifier.width(w + dpx(260)).fillMaxHeight().align(if (right) Alignment.CenterEnd else Alignment.CenterStart)
                .background(
                    if (physRight) Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.Black.copy(alpha = 0.7f), 1f to Color.Black.copy(alpha = 0.95f))
                    else Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.95f), 0.55f to Color.Black.copy(alpha = 0.7f), 1f to Color.Transparent)
                )
        )
        Column(
            Modifier.width(w).fillMaxHeight().align(if (right) Alignment.CenterEnd else Alignment.CenterStart)
                .background(SidebarBg)
                .drawBehind {
                    val x = if (physRight) 0f else size.width - 1f
                    drawLine(DS.Hairline, Offset(x, 0f), Offset(x, size.height), 1f)
                }
                .then(group)
                .padding(horizontal = dpx(if (rail) TouchLayoutLogic.RAIL_SIDE else SidebarWidthLogic.BAR_PAD), vertical = 0.dp)
                // T-476: the group of entries sits in the middle of the screen, on TV with the phone search below it
                .padding(top = dpx(if (touch) SidebarFitLogic.HEADER else SidebarFitLogic.topSpace(this@BoxWithConstraints.maxHeight.value / Design.k, visible.size, fit)))
        ) {
            // T-224d (H2): on touch the entries scroll (all of them are about 830 design px, a phone has about 750) and the
            // phone-search entry is left out; TV keeps the fixed column with the entry at the very bottom
            Column(
                // T-476: scrolls only when even the smallest step does not fit, so no entry can fall off the screen
                Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(dpx(fit.gap), Alignment.CenterVertically)
            ) {
                visible.forEach { id ->
                    SideItem(id, MENU_LABELS[id], id == tab, expanded, Modifier.studioMark(ViewLive.demo == StudioLogic.Demo.MENU && ViewLive.spot.menuId == id).then(if (id == anchorId) Modifier.focusRequester(activeFocus) else Modifier), dimmed = id == dimmedId, itemH = fit.itemH, rail = rail) { onPick(id) }
                }
            }
            if (touch) Spacer(Modifier.height(dpx(SidebarFitLogic.HEADER)))
            else {
                // At the very bottom: phone search (QR code), so you can type on the phone instead of with the remote
                PhoneSearchItem(expanded, Modifier.padding(bottom = dpx(SidebarFitLogic.FOOTER_PAD)), itemH = fit.itemH)
            }
        }
    }
}

/** What the width of the sidebar's labels depends on. [fonts] is a new object when the system's font setting changes. */
private data class LabelKey(val density: Float, val fontScale: Float, val size: TextUnit, val lang: String, val fonts: FontFamily.Resolver)
private val longestLabel = LastValueLogic<LabelKey, Float>()

/** T-394: design size of the names below the icons on touch; the smallest text size of the device applies ([Design.minSp]). */
private const val RAIL_TEXT = 20f

/** "Phone search" button: opens the card with the QR code (see [RemoteOverlay]). */
@Composable
private fun PhoneSearchItem(expanded: Boolean, modifier: Modifier, horizontal: Boolean = false, itemH: Float = 56f) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)
    val focus = focusColors()
    val ink = if (f) focus.text else if (RemoteHub.active) AccentMark else SidebarInk
    FocusInkScope(f) {
        Row(
            // T-224a: 48 real dp on touch (touchHeight is the design height on TV)
            (if (horizontal) modifier.height(touchHeight(dpx(48))) else modifier.fillMaxWidth().height(touchHeight(dpx(itemH)))).clip(shape)
                .background(focusFill(f)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable { RemoteUi.show = true }
                .padding(start = dpx(if (horizontal) 17f else SidebarWidthLogic.ITEM_PAD), end = if (horizontal) dpx(17) else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(AIcon.Phone, ink, size = dpx(26))
            if (expanded) {
                Spacer(Modifier.width(dpx(18)))
                Text("Handy-Suche", color = if (f) focus.text else Color.White, fontSize = spx(19),
                    fontWeight = if (f) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SideItem(id: Int, label: String, active: Boolean, expanded: Boolean, modifier: Modifier, horizontal: Boolean = false, dimmed: Boolean = false, itemH: Float = 56f, rail: Boolean = false, onClick: () -> Unit) {
    var fRaw by remember { mutableStateOf(false) }
    val f = fRaw && !ViewLive.active
    val shape = RoundedCornerShape(DS.RadiusField)
    // Active: icon in the design color on a tinted surface. Focus: white surface, dark text (clearly "selected").
    // T-275e: a dimmed entry (Discover off, shown by the user's choice) keeps the focus look; at rest it is faint, with "Off"
    val focus = focusColors()
    val ink = if (f) focus.text else if (active) AccentMark else if (dimmed) Tok.TextLow.copy(alpha = .6f) else SidebarInk
    if (rail) {
        FocusInkScope(f) {
            Column(
                modifier.fillMaxWidth().clip(shape).background(focusFill(f, if (active) AccentMark.copy(alpha = .16f) else Color.Transparent)).focusOutline(f, shape)
                    .onFocusChanged { fRaw = it.isFocused }
                    .clickable(onClick = onClick)
                    .heightIn(min = touchMin()).padding(vertical = dpx(4)),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MenuIcon(id, ink, Modifier.size(maxOf(dpx(26), touchDp(20))))
                Spacer(Modifier.height(dpx(3)))
                Text(label, color = if (active) AccentMark else if (dimmed) Tok.TextLow else Tok.TextMid, fontSize = spx(RAIL_TEXT),
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        return
    }
    FocusInkScope(f) {
        Row(
            // T-224a: 48 real dp on touch (touchHeight is the design height on TV)
            (if (horizontal) modifier.height(touchHeight(dpx(48))) else modifier.fillMaxWidth().height(touchHeight(dpx(itemH)))).clip(shape)
                .background(
                    focusFill(f, if (active) AccentMark.copy(alpha = .16f) else Color.Transparent)
                )
                .focusOutline(f, shape)
                .onFocusChanged { fRaw = it.isFocused }
                // T-285g: the closed bar shows only the icon; screen readers still read the entry's name
                .then(if (expanded) Modifier else Modifier.semantics { contentDescription = Lang.tr(label) })
                .clickable(onClick = onClick)
                .padding(start = dpx(if (horizontal) 17f else SidebarWidthLogic.ITEM_PAD), end = if (horizontal) dpx(17) else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MenuIcon(id, ink, Modifier.size(dpx(26)))
            if (expanded) {
                Spacer(Modifier.width(dpx(18)))
                Text(label, color = if (f) focus.text else if (dimmed) Tok.TextLow else Color.White, fontSize = spx(19),
                    fontWeight = if (active || f) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                if (dimmed) {
                    Spacer(Modifier.width(dpx(10)))
                    Text(DiscoverMenuLogic.OFF_MARK, color = if (f) focus.text else Tok.TextLow, fontSize = spx(15), maxLines = 1)
                }
            }
        }
    }
}
