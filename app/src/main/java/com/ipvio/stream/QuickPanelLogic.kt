package com.ipvio.stream

/**
 * T-387: which rows the quick settings panel shows on which page. Pure, no Android imports, covered by JVM tests.
 * Rules (docs/redesign/FUNCTIONAL_PROPOSALS.md, section 5): only settings that exist already and act on the page behind the panel,
 * at most [MAX_ROWS] rows, the last one always opens the matching settings page. The Sports Hub has its own list ([SportQuickLogic]).
 */
object QuickPanelLogic {
    const val MAX_ROWS = 7

    /** How dark the page behind the panel gets: it must stay readable, because every change shows there at once. */
    const val DIM = 0.35f

    /** Title and description are German keys (translated where they are shown). */
    enum class Row(val title: String) {
        // Home
        CARD_SIZE("Kartengröße"), CARD_ART("Bilder bei Filmen und Serien"), BANNER("Banner wechselt"), STRAIGHT_CATS("Filme und Serien direkt zu den Kategorien"),
        TEXT_SIZE("Schriftgröße"), CLOCK("Uhr anzeigen"), ALL_HOME("Startseite anpassen"),
        // Live TV
        CHANNEL_ROWS("Senderzeilen"), CARD_STYLE("Kartenstil"), CAT_ORDER("Sortierung der Kategorien"), GENRES("Genre-Kategorien in Live TV"),
        BUNDLE("Sender-Qualitäten bündeln"), PLAYLIST("Playlist"), ALL_LIVE("Alle Live-TV-Einstellungen"),
        // TV guide (the last row is ALL_LIVE: channels and guide share one settings page)
        ZOOM("Zoom"), ROW_HEIGHT("Zeilenhöhe"), PAST("Vergangene Sendungen"), GUIDE_PREVIEW("Vorschau im TV-Guide"),
        // Categories of Movies and Series
        TITLE_SORT("Sortierung der Titel"), SOURCE("Quelle"), VIEW("Ansicht"), COLUMNS("Spalten"), ALL_VIEW("Alle Ansichtseinstellungen"),
        // T-400: title lists (grid and cinema view); ALL_VIEW closes them too
        PER_ROW("Titel pro Zeile"), PER_ROW_CINEMA("Titel pro Zeile (Kino)"), AUTO_TRAILER("Trailer automatisch abspielen")
    }

    /** Rows that open a settings page. */
    val LINKS: Set<Row> = setOf(Row.ALL_HOME, Row.ALL_LIVE, Row.ALL_VIEW)

    /** [banner] = the start page shows its banner (it can be switched off under "Customize home"). */
    fun home(banner: Boolean): List<Row> =
        listOfNotNull(Row.CARD_SIZE, Row.CARD_ART, Row.BANNER.takeIf { banner }, Row.TEXT_SIZE, Row.CLOCK, Row.ALL_HOME)

    /**
     * T-388: start pages of Movies and Series. [banner] = the page has its big picture. [straightCats] = false on the Anime hub
     * (T-479): "straight to categories" does not act there.
     */
    fun vod(banner: Boolean, straightCats: Boolean = true): List<Row> =
        listOfNotNull(Row.CARD_SIZE, Row.CARD_ART, Row.BANNER.takeIf { banner }, Row.STRAIGHT_CATS.takeIf { straightCats }, Row.ALL_VIEW)

    /** [playlists] = more than one playlist is stored. */
    fun live(playlists: Boolean): List<Row> =
        listOfNotNull(Row.CHANNEL_ROWS, Row.CARD_STYLE, Row.CAT_ORDER, Row.GENRES, Row.BUNDLE, Row.PLAYLIST.takeIf { playlists }, Row.ALL_LIVE)

    /** The guide has no preview window on touch, so its switch is left out there. */
    fun guide(touch: Boolean): List<Row> =
        listOfNotNull(Row.ZOOM, Row.ROW_HEIGHT, Row.PAST, Row.GUIDE_PREVIEW.takeIf { !touch }, Row.ALL_LIVE)

    /** The number of columns belongs to the list view only. */
    fun categories(listView: Boolean): List<Row> =
        listOfNotNull(Row.TITLE_SORT, Row.SOURCE, Row.CAT_ORDER, Row.VIEW, Row.COLUMNS.takeIf { listView }, Row.ALL_VIEW)

    /**
     * T-400: the lists with all titles. Card size and pictures act on the grid, "Titles per row" on the current view, the
     * automatic trailer on the info page of the cinema view (none on touch).
     */
    fun titles(cinema: Boolean, touch: Boolean): List<Row> = if (cinema)
        listOfNotNull(Row.VIEW, Row.PER_ROW_CINEMA, Row.AUTO_TRAILER.takeIf { !touch }, Row.ALL_VIEW)
    else listOf(Row.VIEW, Row.PER_ROW, Row.CARD_SIZE, Row.CARD_ART, Row.ALL_VIEW)

    const val PAGE_VIEW = 2
    const val PAGE_LIVE = 8
    const val PAGE_HOME = 17

    /** Position of a stored value in the offered values; a value that is not offered any more shows the first one. */
    fun <T> index(options: List<T>, value: T): Int = options.indexOf(value).coerceAtLeast(0)

    /** A phone in landscape is low: descriptions are left out there, so the rows fit without scrolling. [heightDp] is in app dp. */
    fun compact(touch: Boolean, heightDp: Float): Boolean = touch && heightDp < 600f
}
