package com.ipvio.stream

/**
 * T-224f: decisions of the Movies / Series lists that differ on a phone or tablet (touch) from the TV. Pure, no Android imports,
 * so a JVM test covers them. On TV every function returns today's behaviour. The paging decisions are in [BrowseDbLogic].
 */
object BrowseTouchLogic {
    /** True when Back moves the focus to the filter / "Source" pill first. On touch there is no focus to move: Back leaves at once (M5). */
    fun backFocusesFilter(touch: Boolean, inFilters: Boolean, inSidebar: Boolean): Boolean = !touch && !inFilters && !inSidebar

    /**
     * Height in app dp of the grid of the newest years in the year popup (M3). TV: one row (64). Touch: two rows of
     * [chipDp]-high chips plus the 4 dp gap, so the second row is not cut.
     */
    fun yearGridHeightDp(touch: Boolean, chipDp: Int, rows: Int = 2): Int = if (touch) rows * chipDp + (rows - 1) * 4 else 64

    /** The cinema hint pill opens the detail of the shown title only when there is one (touch, M2). */
    fun hintOpensDetail(touch: Boolean, hasShown: Boolean, open: Boolean): Boolean = touch && hasShown && !open
}
