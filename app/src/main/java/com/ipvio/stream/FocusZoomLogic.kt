package com.ipvio.stream

/**
 * T-229: the geometry of the focus zoom ([focusZoom]). No Android or Compose imports, so the JVM tests cover it.
 *
 * The zoom grows an element about its centre (or about a point on the horizontal centre line, [zoomedRect] `pivotX`), as
 * `graphicsLayer { scaleX = s; scaleY = s }` did before T-229.
 */
object FocusZoomLogic {

    /** One coordinate after the zoom: its distance to [center] grows by [scale]. */
    fun zoom(value: Float, center: Float, scale: Float): Float = center + (value - center) * scale

    /**
     * The rectangle (left, top, right, bottom) that the zoomed element covers, in the coordinates of the element of size
     * [width] x [height], zoomed about the point at [pivotX] of the width (0.5 = middle) on the
     * horizontal centre line. Scrolling ("bring into view") uses it, so a list scrolls far enough to show the zoomed card, as
     * before T-229. The focus search keeps the real rectangle.
     */
    fun zoomedRect(left: Float, top: Float, right: Float, bottom: Float, width: Float, height: Float, scale: Float, pivotX: Float = 0.5f): FloatArray {
        val cx = width * pivotX
        val cy = height / 2f
        return floatArrayOf(zoom(left, cx, scale), zoom(top, cy, scale), zoom(right, cx, scale), zoom(bottom, cy, scale))
    }
}
