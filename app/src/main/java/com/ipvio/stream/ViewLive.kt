package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

/**
 * State of the Appearance studio (T-388, [AppearanceStudio]): the settings pages View, Design and colour, Menu and Customize home
 * show their settings in a rail and the real app, drawn smaller, next to it. The app behind reads [spot] to show the place that changes.
 */
object ViewLive {
    var active by mutableStateOf(false)
        private set
    /** Open settings page (a page of [StudioLogic.PAGES]). */
    var page by mutableIntStateOf(StudioLogic.HOME)
        private set
    /** Area that is open again when the studio closes. */
    var returnTab = MenuLogic.SETTINGS
        private set
    var spot by mutableStateOf(StudioLogic.TOP)
    /** Card that is shown highlighted (expanded preview) while "Preview on highlight" is edited. */
    var demoId by mutableStateOf<String?>(null)
    /** The marked block is switched on but not on the home screen (it has no content). */
    var missing by mutableStateOf(false)
    /** Place of the app on the screen (px): the studio window covers everything around the preview, also next to a cutout. */
    var area by mutableStateOf<Rect?>(null)
    /** Tile of the settings overview that gets the focus when it opens again (-1 = the first one). Read once. */
    var tile = -1

    /** Row that gets the focus (settings search); null = the first one. */
    var row: String? = null
        private set

    fun open(page: Int, from: Int, row: String? = null) {
        this.page = page; this.row = row; returnTab = from; spot = StudioLogic.start(page); demoId = null; missing = false; active = true
    }

    /** T-430: size of one app dp the studio is drawn with (0 = not yet known); the preview frame keeps to it during a size trial. */
    var dp by mutableFloatStateOf(0f)

    fun close() { StudioTrial.end(); active = false; demoId = null; missing = false; Look.trial = null; dp = 0f }

    /** T-389: the app behind is the simple mode screen, although the mode is off. */
    val simple: Boolean get() = active && page == StudioLogic.BOOMER

    /** The preview is quiet: no trailer and no channel preview runs in it. */
    val demo: StudioLogic.Demo get() = if (active) spot.demo else StudioLogic.Demo.NONE
}

/** Draws the whole app smaller next to the rail while the studio is open. The layout stays the one of the full screen, so the preview is exact. */
fun Modifier.studioFrame(): Modifier = if (!ViewLive.active) this else onGloballyPositioned { ViewLive.area = Rect(it.positionOnScreen(), it.size.toSize()) }.layout { m, c ->
    val p = m.measure(c)
    val f = StudioLogic.frame(p.width.toFloat(), p.height.toFloat(), ViewLive.dp.takeIf { it > 0f } ?: 1.dp.toPx(), layoutDirection == LayoutDirection.Rtl)
    layout(p.width, p.height) {
        p.placeWithLayer(f.x.toInt(), f.y.toInt()) { scaleX = f.scale; scaleY = f.scale; transformOrigin = TransformOrigin(0f, 0f) }
    }
}
