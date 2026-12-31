package com.ipvio.stream

import android.content.Context

/**
 * T-388: every setting of the four Appearance pages and the simple mode as one value, for undo. [now] reads it, [apply] writes back only what differs,
 * through the existing setters, so every value lands in its usual key.
 */
internal data class StudioValues(
    val homeClassic: Boolean, val heroSec: Int, val trailerHome: Boolean, val cardSize: Int, val cardArt: Int, val previewStyle: Int,
    val homeOrder: List<String>, val homeHidden: Set<String>, val homeTiles: Boolean,
    val cinema: Boolean, val perRow: Int, val kinoPerRow: Int, val sort: Int, val catList: Boolean,
    val menuPos: Int, val menuLabels: Boolean, val menuOrder: List<Int>, val menuHidden: List<Int>,
    val style: Int, val accent: Int, val custom: Int, val custom2: Int, val bg: Int, val motion: Int, val scale: Int,
    val focus: Int, val font: Int, val textScale: Int, val clock: Boolean, val fitX: Int, val fitY: Int, val simple: Simple,
    /** T-404: the arrangement of the Sports Hub. */
    val hub: SportHubLogic.Layout,
    /** T-717: layout of the series page. */
    val seriesPage: Int,
    /** T-740: the app icon on the home screen of the device. */
    val icon: String
) {
    /** T-389: the simple mode (not whether it is on, and not the PIN itself). */
    data class Simple(val order: List<String>, val hidden: Set<String>, val size: Int, val logos: Boolean, val lock: Boolean, val tv: List<String>, val films: List<String>)

    fun apply(c: Context) {
        val n = now()
        if (icon != n.icon) AppIcon.set(c, icon)
        if (hub != n.hub) SportHubPrefs.apply(c, hub)
        if (simple.order != n.simple.order || simple.hidden != n.simple.hidden) BoomerLayout.set(c, simple.order, simple.hidden)
        if (simple.size != n.simple.size) Boomer.setSize(c, simple.size)
        if (simple.logos != n.simple.logos) Boomer.setLogos(c, simple.logos)
        if (simple.lock != n.simple.lock) Boomer.setLock(c, simple.lock)
        if (simple.tv != n.simple.tv) Boomer.setCustom(c, simple.tv)
        if (simple.films != n.simple.films) Boomer.setVod(c, simple.films)
        if (homeClassic != n.homeClassic) General.setHomeClassic(c, homeClassic)
        if (heroSec != n.heroSec) General.setHeroSec(c, heroSec)
        if (trailerHome != n.trailerHome) General.setTrailerHome(c, trailerHome)
        if (cardSize != n.cardSize || cardArt != n.cardArt) General.setCardView(c, cardSize, cardArt)
        if (previewStyle != n.previewStyle) General.setPreviewStyle(c, previewStyle)
        if (homeOrder != n.homeOrder || homeHidden != n.homeHidden) HomeLayout.set(c, homeOrder, homeHidden)
        if (homeTiles != n.homeTiles) General.setHomeTiles(c, homeTiles)
        if (cinema != n.cinema) BrowsePrefs.set(c, cinema)
        if (perRow != n.perRow) General.setPerRow(c, perRow)
        if (kinoPerRow != n.kinoPerRow) General.setKinoPerRow(c, kinoPerRow)
        if (sort != n.sort) AppSettings.setBrowseSort(c, sort)
        if (seriesPage != n.seriesPage) AppSettings.setSeriesPage(c, seriesPage)
        if (catList != n.catList) CatPrefs.set(c, catList)
        if (menuPos != n.menuPos || menuLabels != n.menuLabels) SidebarPrefs.set(c, menuPos, menuLabels)
        if (menuOrder != n.menuOrder || menuHidden != n.menuHidden) AppSettings.setMenu(c, menuOrder, menuHidden)
        if (style != n.style) AppSettings.setStyle(c, style)
        if (accent != n.accent || custom != n.custom || custom2 != n.custom2 || bg != n.bg || motion != n.motion || scale != n.scale)
            AppSettings.setLook(c, accent, custom, bg, motion, scale, custom2)
        if (focus != n.focus) AppSettings.setFocusStyle(c, focus)
        if (font != n.font) General.setFont(c, font)
        if (textScale != n.textScale) General.setTextScale(c, textScale)
        if (clock != n.clock) General.setShowClock(c, clock)
        if (fitX != n.fitX || fitY != n.fitY) General.setFit(c, fitX, fitY)
    }

    /** T-430: the values of the look in memory only, for [StudioTrial]. Settings a preview never shows are left out. */
    fun preview() {
        General.homeClassic = homeClassic; General.heroSec = heroSec; General.trailerHome = trailerHome
        General.cardSize = cardSize; General.cardArt = cardArt; General.previewStyle = previewStyle
        General.perRow = perRow; General.kinoPerRow = kinoPerRow; BrowsePrefs.detail = cinema; CatPrefs.listView = catList
        SidebarPrefs.preview(menuPos, menuLabels)
        Look.styleIdx = style; Look.accentIdx = accent; Look.bgIdx = bg; Look.motionChoice = motion; Look.uiScale = scale; Look.focusStyle = focus
        General.fontIdx = font; General.textScaleIdx = textScale
        SportHubPrefs.preview(hub); AppSettings.previewSeriesPage(seriesPage)
    }

    companion object {
        fun now() = StudioValues(
            General.homeClassic, General.heroSec, General.trailerHome, General.cardSize, General.cardArt, General.previewStyle,
            HomeLayout.order, HomeLayout.hidden, General.homeTiles,
            BrowsePrefs.detail, General.perRow, General.kinoPerRow, AppSettings.browseSort, CatPrefs.listView,
            SidebarPrefs.pos, SidebarPrefs.labels, AppSettings.menuOrder.toList(), AppSettings.menuHidden.toList(),
            Look.styleIdx, Look.accentIdx, Look.custom, Look.custom2, Look.bgIdx, Look.motionChoice, Look.uiScale,
            Look.focusStyle, General.fontIdx, General.textScaleIdx, General.showClock, General.fitX, General.fitY,
            Simple(BoomerLayout.order, BoomerLayout.hidden, Boomer.size, Boomer.logos, Boomer.lock, Boomer.custom.toList(), Boomer.vod.toList()),
            SportHubPrefs.layout(), AppSettings.seriesPage, AppIcon.current
        )
    }
}
