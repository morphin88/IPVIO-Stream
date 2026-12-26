package com.ipvio.stream

/**
 * T-224g: decisions of the detail page that differ on a phone or tablet (touch) from the TV. Pure, no Android imports, so a JVM test
 * covers them. On TV every function returns today's behaviour.
 */
object DetailTouchLogic {
    /** Actions of the episode menu that a long press opens (the touch twin of long OK = watched and the Menu key = download). */
    enum class EpAction { TOGGLE_SEEN, DOWNLOAD }

    /** D6: the trailer behind the header starts by itself on TV only. On touch it covers the button rows, so only the "Trailer" button plays it. */
    fun autoTrailer(touch: Boolean): Boolean = !touch

    /**
     * T-244 (#339): the "Trailer" button always asks first ("Play in app" or "Open with YouTube"), on TV too. The automatic trailer
     * setting only controls the preview behind the header, so it no longer changes the button.
     */
    fun trailerButtonAsks(): Boolean = true

    /** Entries of the episode menu. The same two actions as the keys; the download entry only where the keys offer it. */
    fun episodeActions(canDownload: Boolean): List<EpAction> =
        if (canDownload) listOf(EpAction.TOGGLE_SEEN, EpAction.DOWNLOAD) else listOf(EpAction.TOGGLE_SEEN)

    /** German key (the dictionary key) of an entry. Both texts exist already in the app (movie button, movie download). */
    fun episodeLabel(action: EpAction, seen: Boolean): String = when (action) {
        EpAction.TOGGLE_SEEN -> if (seen) "Als ungesehen markieren" else "Als gesehen markieren"
        EpAction.DOWNLOAD -> "Herunterladen"
    }

    /** Only the first episode of a list carries the long-press hint on touch, so it is not repeated on every row. */
    fun showEpisodeHint(touch: Boolean, indexInList: Int): Boolean = touch && indexInList == 0

    /** The button rows wrap onto the next line on touch (M10); on TV they stay a single row, as before. */
    fun wrapRows(touch: Boolean): Boolean = touch

    /** The profile column of the person page scrolls on touch (M23). On TV its focus order and size stay as they are. */
    fun profileScrolls(touch: Boolean): Boolean = touch

    /**
     * T-380, T-496: a series on TV has the look of the two-column page: the narrow left column with the chips, on the full page
     * and in the cinema view, already in its closed strip (so nothing jumps when it opens). Phone and tablet keep one column.
     */
    fun wideSeries(isSeries: Boolean, touch: Boolean): Boolean = isSeries && !touch

    /**
     * T-380: the two columns (info and buttons left, seasons and episodes right). Not while the page shows information only
     * (cinema view still closed, [showActions] false): there the episodes are neither shown nor loaded.
     */
    fun twoColumn(isSeries: Boolean, showActions: Boolean, touch: Boolean): Boolean = wideSeries(isSeries, touch) && showActions

    /** The one difference of the key look between TV and touch: a name that appears only on focus needs a cursor, so touch keeps the text. */
    fun iconOnly(touch: Boolean): Boolean = !touch
}
