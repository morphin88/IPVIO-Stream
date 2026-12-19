package com.ipvio.stream

/**
 * R-11: the title grid of the category page (Movies, Series > Categories). Pure rule, no Android or Compose imports, covered by
 * PreviewGridLogicTest.
 *
 * With stable item keys (T-266) a lazy grid keeps its first visible item in place when items are inserted before it. The grid of a
 * category changes while it is on screen (the portal prefetch puts the newest titles in front, the database preview replaces the
 * memory preview), so it could show the old first title at the top with the new titles hidden above. [scrollToTop] says when the
 * grid goes back to its first row.
 */
object PreviewGridLogic {
    /**
     * [before] = key of the first item last time (null = no list seen yet), [now] = key of the first item now. The grid scrolls to
     * the top when the first item changed, the viewer is not in the grid ([hasFocus]: no scroll under the focus) and no scroll
     * position is waiting to be restored ([restoreIdx] null or 0).
     */
    fun scrollToTop(before: String?, now: String?, hasFocus: Boolean, restoreIdx: Int?): Boolean =
        before != null && now != before && !hasFocus && (restoreIdx == null || restoreIdx == 0)
}
