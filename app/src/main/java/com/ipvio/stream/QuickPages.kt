package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** T-387: quick settings of the start page. The same settings as Settings > General and "Customize home"; nothing new is stored. */
@Composable
internal fun HomeQuickSettings(onClose: () -> Unit, onAll: () -> Unit) = PageQuickSettings("Startseite", QuickPanelLogic.home(banner = HomeLayout.shown("hero")), onClose, onAll)

/** T-388: quick settings of the start pages of Movies and Series. [banner] = the page shows its big picture. */
@Composable
internal fun VodQuickSettings(page: String, banner: Boolean, onClose: () -> Unit, onAll: () -> Unit, straightCats: Boolean = true) =
    PageQuickSettings(page, QuickPanelLogic.vod(banner, straightCats), onClose, onAll)

@Composable
private fun PageQuickSettings(page: String, rows: List<QuickPanelLogic.Row>, onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    val entries = rows.mapNotNull { row ->
        when (row) {
            QuickPanelLogic.Row.CARD_SIZE ->
                QuickEntry.Choice(row.title, listOf("Klein", "Normal", "Groß").map { Lang.tr(it) }, General.cardSize) { General.setCardView(ctx, it, General.cardArt) }
            QuickPanelLogic.Row.CARD_ART ->
                QuickEntry.Choice(row.title, listOf("Cover", "Szenenbild").map { Lang.tr(it) }, General.cardArt) { General.setCardView(ctx, General.cardSize, it) }
            QuickPanelLogic.Row.BANNER -> {
                val secs = listOf(0, 6, 9, 15)
                QuickEntry.Choice(row.title, secs.map { Lang.tr(if (it == 0) "nie" else "alle $it s") }, QuickPanelLogic.index(secs, General.heroSec), active = General.heroSec > 0) {
                    General.setHeroSec(ctx, secs[it])
                }
            }
            QuickPanelLogic.Row.STRAIGHT_CATS -> QuickEntry.Switch(row.title, General.vodCats) { General.setVodCats(ctx, it) }
            QuickPanelLogic.Row.TEXT_SIZE ->
                QuickEntry.Choice(row.title, General.TEXT_SCALES.map { Lang.tr(it) }, General.textScaleIdx) { General.setTextScale(ctx, it) }
            QuickPanelLogic.Row.CLOCK -> QuickEntry.Switch(row.title, General.showClock) { General.setShowClock(ctx, it) }
            else -> null
        }
    }
    QuickPanel(page, entries, rows.last().title, onClose, onAll)
}

/** T-387: quick settings of Live TV. [onPlaylist] runs when the choice of playlists changed (the chosen category may be gone). */
@Composable
internal fun LiveQuickSettings(onPlaylist: () -> Unit, onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    val rows = QuickPanelLogic.live(playlists = PlaylistStore.lists.size > 1)
    AreaSource.version   // read here, so the playlist row follows a change at once
    val entries = rows.mapNotNull { row ->
        when (row) {
            QuickPanelLogic.Row.CHANNEL_ROWS ->
                QuickEntry.Choice(row.title, listOf("Klein", "Normal", "Groß").map { Lang.tr(it) }, General.channelRowSize) { General.setChannelRowSize(ctx, it) }
            QuickPanelLogic.Row.CARD_STYLE ->
                QuickEntry.Choice(row.title, listOf("Normal", "Farbig").map { Lang.tr(it) }, if (LiveSettings.cardColors) 1 else 0) { LiveSettings.setCardColors(ctx, it == 1) }
            QuickPanelLogic.Row.CAT_ORDER -> {
                CatOrder.version
                QuickEntry.Choice(row.title, listOf("Anbieter-Reihenfolge", "A–Z", "Eigene Reihenfolge").map { Lang.tr(it) }, CatOrder.mode(CatOrder.LIVE).coerceIn(0, 2)) {
                    CatOrder.setMode(ctx, CatOrder.LIVE, it)
                }
            }
            QuickPanelLogic.Row.GENRES -> QuickEntry.Switch(row.title, LiveSettings.genres) { LiveSettings.setGenres(ctx, it) }
            QuickPanelLogic.Row.BUNDLE -> QuickEntry.Switch(row.title, General.bundleLive) { General.setBundleLive(ctx, it) }
            QuickPanelLogic.Row.PLAYLIST -> {
                val section = SectionSourceLogic.SECTION_LIVE
                QuickEntry.Menu(row.title, sectionPlaylistValue(ctx, section, AreaSource.selectedKeys(ctx, section))) { close ->
                    SectionPlaylistPopup(section, onChanged = onPlaylist, onDismiss = close)
                }
            }
            else -> null
        }
    }
    QuickPanel("Live TV", entries, rows.last().title, onClose, onAll)
}

/** T-387: quick settings of the TV guide (before: a small window at the gear). [onPreviewOff] closes a running preview, [nowText] is the line with time and time zone. */
@Composable
internal fun GuideQuickSettings(nowText: String, onPreviewOff: () -> Unit, onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    val rows = QuickPanelLogic.guide(isTouch())
    val entries = rows.mapNotNull { row ->
        when (row) {
            QuickPanelLogic.Row.ZOOM ->
                QuickEntry.Choice(row.title, listOf("Klein", "Mittel", "Groß").map { Lang.tr(it) }, GuidePrefs.zoom) { GuidePrefs.zoom = it; GuidePrefs.save(ctx) }
            QuickPanelLogic.Row.ROW_HEIGHT ->
                QuickEntry.Choice(row.title, listOf("Kompakt", "Normal", "Groß").map { Lang.tr(it) }, GuidePrefs.rowSize) { GuidePrefs.rowSize = it; GuidePrefs.save(ctx) }
            QuickPanelLogic.Row.PAST ->
                QuickEntry.Choice(row.title, listOf("Abdunkeln", "Ausblenden").map { Lang.tr(it) }, if (GuidePrefs.hidePast) 1 else 0) { GuidePrefs.hidePast = it == 1; GuidePrefs.save(ctx) }
            QuickPanelLogic.Row.GUIDE_PREVIEW -> QuickEntry.Switch(
                row.title, LiveSettings.guidePreview,
                if (DevicePerf.reduceVisuals) "Auf diesem Gerät aus, damit die App flüssig läuft. Ändern: Einstellungen > Allgemein > Geräteleistung." else null
            ) { LiveSettings.setGuidePreview(ctx, it); if (!it) onPreviewOff() }
            else -> null
        }
    }
    QuickPanel("TV-Guide", entries, rows.last().title, onClose, onAll, foot = nowText)
}

/** T-400: quick settings of the title lists of Movies and Series; "Titles per row" and "View" moved here from the filter row. */
@Composable
internal fun TitleListQuickSettings(series: Boolean, onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    BrowsePrefs.init(ctx)
    val cinema = BrowsePrefs.cinema
    val rows = QuickPanelLogic.titles(cinema, isTouch())
    val entries = rows.mapNotNull { row ->
        when (row) {
            QuickPanelLogic.Row.VIEW ->
                QuickEntry.Choice(row.title, listOf("Raster", "Kino").map { Lang.tr(it) }, if (cinema) 1 else 0) { BrowsePrefs.set(ctx, it == 1) }
            QuickPanelLogic.Row.PER_ROW, QuickPanelLogic.Row.PER_ROW_CINEMA -> {
                // Grid and cinema view each keep their own number
                val per = if (cinema) listOf(0, 5, 6, 7, 8, 10, 12) else listOf(0, 4, 5, 6, 8, 10, 12)
                QuickEntry.Choice(row.title, per.map { if (it == 0) "Auto" else "$it" }, QuickPanelLogic.index(per, if (cinema) General.kinoPerRow else General.perRow)) {
                    if (cinema) General.setKinoPerRow(ctx, per[it]) else General.setPerRow(ctx, per[it])
                }
            }
            QuickPanelLogic.Row.CARD_SIZE ->
                QuickEntry.Choice(row.title, listOf("Klein", "Normal", "Groß").map { Lang.tr(it) }, General.cardSize) { General.setCardView(ctx, it, General.cardArt) }
            QuickPanelLogic.Row.CARD_ART ->
                QuickEntry.Choice(row.title, listOf("Cover", "Szenenbild").map { Lang.tr(it) }, General.cardArt) { General.setCardView(ctx, General.cardSize, it) }
            QuickPanelLogic.Row.AUTO_TRAILER -> QuickEntry.Switch(row.title, General.trailerPreview) { General.setTrailerPreview(ctx, it) }
            else -> null
        }
    }
    QuickPanel(if (series) "Serien" else "Filme", entries, rows.last().title, onClose, onAll)
}
