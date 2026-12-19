package com.ipvio.stream

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView

/**
 * T-229 (focus audit B5, docs/DESIGN.md section 3): the focus zoom of a card, button or pill, drawn inside its focus node.
 *
 * Use it where the component had `graphicsLayer { scaleX = s; scaleY = s }`, in the same place of the modifier chain:
 *
 * `Modifier.focusZoom { s }.clip(shape).background(bg).onFocusChanged { ... }.clickable(onClick = onClick)`
 *
 * Why: `graphicsLayer` moves the layout coordinates of everything after it. A card zoomed that way before its `clickable` /
 * `focusable` was searched with its zoomed rectangle, so Down jumped to a taller neighbour in the same row and Right to a wider
 * element under a left-aligned one (audit fact 3, T-225 case 3). This modifier scales only the drawing, so:
 *
 * - the look stays the same: everything after it (clip, background, border, the press and focus overlay of `clickable`) is
 *   drawn zoomed about the centre, exactly as with the layer;
 * - the focus search, touch and positions see the real size;
 * - scrolling to a focused element ("bring into view") still makes room for the zoomed size, as before: a request from inside
 *   is grown by the current zoom ([FocusZoomLogic.zoomedRect]) before it goes up to the list.
 *
 * The plain `graphicsLayer {}` behind it keeps the content in its own layer, so an animation frame only redraws the scaled
 * layer (as with the old layer), not the card's texts and pictures. Read [scale] from animated state (it is read while
 * drawing, so a change redraws only this element). [pivotX] is the horizontal zoom centre as a fraction of the width
 * (0.5 = middle; 0 = left edge, like `TransformOrigin(0f, 0.5f)` for list rows that grow to the right).
 */
fun Modifier.focusZoom(pivotX: Float = 0.5f, scale: () -> Float): Modifier =
    this.then(FocusZoomElement(pivotX, scale)).graphicsLayer {}

private class FocusZoomElement(val pivotX: Float, val zoom: () -> Float) : ModifierNodeElement<FocusZoomNode>() {
    override fun create() = FocusZoomNode(pivotX, zoom)
    override fun update(node: FocusZoomNode) {
        node.pivotX = pivotX
        node.zoom = zoom
        node.invalidateDraw()
    }
    override fun InspectorInfo.inspectableProperties() { name = "focusZoom" }
    override fun equals(other: Any?) = other is FocusZoomElement && other.pivotX == pivotX && other.zoom === zoom
    override fun hashCode() = 31 * pivotX.hashCode() + zoom.hashCode()
}

private class FocusZoomNode(var pivotX: Float, var zoom: () -> Float) : Modifier.Node(), DrawModifierNode, BringIntoViewModifierNode {

    override fun ContentDrawScope.draw() {
        val s = zoom()
        if (s == 1f) drawContent() else scale(s, s, Offset(size.width * pivotX, center.y)) { this@draw.drawContent() }
    }

    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) {
        val own = requireLayoutCoordinates()
        // passes the request on to the list (the nearest parent that scrolls), grown by the zoom
        bringIntoView {
            val r = boundsProvider() ?: return@bringIntoView null
            if (!own.isAttached || !childCoordinates.isAttached) return@bringIntoView null
            val topLeft = own.localPositionOf(childCoordinates, r.topLeft)
            val z = FocusZoomLogic.zoomedRect(
                topLeft.x, topLeft.y, topLeft.x + r.width, topLeft.y + r.height,
                own.size.width.toFloat(), own.size.height.toFloat(), zoom(), pivotX
            )
            Rect(Offset(z[0], z[1]), Offset(z[2], z[3]))
        }
    }
}
