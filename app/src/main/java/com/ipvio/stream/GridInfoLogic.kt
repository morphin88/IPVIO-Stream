package com.ipvio.stream

/** T-665: the details strip above the grid of a title list. Pure logic, no Android imports, covered by JVM tests. */
object GridInfoLogic {
    /** The strip follows the cursor after this rest, so nothing is loaded while the cursor runs through the grid. */
    const val REST_MS = 300L

    /** Height of the strip in design pixels: title, facts and [DESC_LINES] lines. Fixed, so the cards never move. */
    const val HEIGHT = 176
    const val DESC_LINES = 2

    /** Movies and series on TV only: on touch no title is highlighted, and channels have no such details. */
    fun shows(touch: Boolean, kind: Kind?): Boolean = !touch && (kind == Kind.MOVIE || kind == Kind.SERIES)
}
