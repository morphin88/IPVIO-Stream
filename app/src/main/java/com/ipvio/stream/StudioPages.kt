package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** T-388: content of the rail of each Appearance page. Which setting is where and why: `docs/redesign/APPEARANCE.md`. */
internal object StudioPages {
    fun title(page: Int): String = when (page) {
        StudioLogic.VIEW -> "Ansicht"
        StudioLogic.DESIGN -> "Design und Farbe"
        StudioLogic.MENU -> "Menü"
        StudioLogic.BOOMER -> "Einfacher Modus"
        StudioLogic.SPORT_HUB -> "Sports Hub anpassen"
        else -> "Startseite anpassen"
    }

    /** Id of the first row: it gets the focus when the studio opens. */
    fun first(page: Int): String = when (page) {
        StudioLogic.VIEW -> "Standard-Ansicht"
        StudioLogic.DESIGN -> StudioSub.STYLE.title
        StudioLogic.MENU -> "Position"
        StudioLogic.BOOMER -> BoomerLogic.TV
        StudioLogic.SPORT_HUB -> SPORT_FIRST_ROW
        else -> "Startseite"
    }

    @Composable
    fun Content(page: Int, st: StudioState) {
        when (st.sub) {
            StudioSub.STYLE -> StylePicks(st)
            StudioSub.DESIGNS -> DesignPicks(st)
            StudioSub.ACCENT -> AccentPicks(st)
            StudioSub.CUSTOM -> CustomColours(st)
            StudioSub.BACKGROUND -> BackgroundPicks(st)
            StudioSub.ICON -> IconPicks(st)
            null -> when (page) {
                StudioLogic.VIEW -> ViewRail(st)
                StudioLogic.DESIGN -> DesignRail(st)
                StudioLogic.MENU -> MenuRail(st)
                StudioLogic.BOOMER -> BoomerRail(st)
                StudioLogic.SPORT_HUB -> SportHubRail(st)
                else -> HomeRail(st)
            }
        }
    }
}

private const val WEAK_OFF = "Auf diesem Gerät aus, damit die App flüssig läuft. Ändern: Einstellungen > Allgemein > Geräteleistung."
internal const val EMPTY_NOW = "Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt."

private fun rgb(v: Int) = Look.color(v)

// ───────── Customize home ─────────

@Composable
private fun HomeRail(st: StudioState) {
    val ctx = st.ctx
    StudioChoice(
        "Startseite", listOf("Große Vorschau", "Klassisch"), if (General.homeClassic) 1 else 0, StudioLogic.BIG,
        listOf("Große Vorschau: oben das große Bild des markierten Titels oder Senders, auch bei Live TV mit stummer Sender-Vorschau und Standbildern auf den Live-Karten. Klassisch: die Startseite wie bisher, mit größeren Titeln und ohne Live-Vorschau.")
        , trial = { v, i -> v.copy(homeClassic = i == 1) }
    ) { General.setHomeClassic(ctx, it == 1) }
    val secs = listOf(0, 6, 9, 15)
    val banner = HomeLayout.shown("hero")
    StudioChoice(
        "Banner wechselt", secs.map { if (it == 0) "nie" else "alle $it s" }, QuickPanelLogic.index(secs, General.heroSec), StudioLogic.TOP,
        listOf(if (banner) "Wie oft das große Bild oben zum nächsten Titel wechselt." else "Wirkt nur, solange „Große Slideshow“ gezeigt wird."), active = banner
    ) { General.setHeroSec(ctx, secs[it]) }

    StudioHeading("Karten")
    StudioChoice(
        "Kartengröße", listOf("Klein", "Normal", "Groß"), General.cardSize, StudioLogic.CARDS,
        listOfNotNull("Gilt für alle Reihen und Listen.", if (!General.homeClassic) "Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen." else null),
        trial = { v, i -> v.copy(cardSize = i) }
    ) { General.setCardView(ctx, it, General.cardArt) }
    StudioChoice("Bilder bei Filmen und Serien", listOf("Cover", "Szenenbild"), General.cardArt, StudioLogic.CARDS, listOf("Gilt für alle Reihen und Listen.", "„Top 10 heute“ zeigt immer Cover."), trial = { v, i -> v.copy(cardArt = i) }) {
        General.setCardView(ctx, General.cardSize, it)
    }

    StudioHeading("Reihen und Widgets")
    val classic = General.homeClassic; val tiles = General.homeTiles
    // T-276d: the block of the smart collections is listed only while they are on
    val listed = remember(SmartCatSettings.version, Profiles.active) { HomeLayout.blocks.map { it.id }.filter { HomeLayout.available(ctx, it) }.toSet() }
    val order = StudioLogic.shownOrder(HomeLayout.order, classic, tiles).filter { it in listed }
    order.forEachIndexed { i, id ->
        val b = HomeLayout.block(id) ?: return@forEachIndexed
        // key(id): the row and the focus on it move together with the block
        key(id) {
            val on = HomeLayout.shown(id)
            // The switched-off tile row has no place of its own on the big-preview home, so there is nothing to move
            val grab = !b.fixed && (id != "tiles" || on || classic)
            StudioBlock(
                id, b.title, on, canGrab = grab, canHide = true, position = i, note = if (b.fixed) "Immer oben" else null,
                info = StudioInfo(b.title, StudioLogic.block(id), if (grab) blockKeys(st) else null) { listOfNotNull(b.sub, if (on && ViewLive.missing) EMPTY_NOW else null) },
                onMove = { d ->
                    val now = StudioLogic.shownOrder(HomeLayout.order, General.homeClassic, General.homeTiles)
                    // A step goes past the switched-off tile row and past blocks the page does not list
                    val next = StudioLogic.moveShown(now, id, d, fixedFirst = true) { it !in listed || it == "tiles" && !General.homeClassic && !General.homeTiles }
                    if (next != now) HomeLayout.set(ctx, StudioLogic.storedOrder(next, General.homeClassic, General.homeTiles))
                },
                onToggle = { HomeLayout.setShown(ctx, id, !HomeLayout.shown(id)) }
            )
        }
    }
    if (st.touch) Hint(TOUCH_BLOCKS)
}

internal const val TOUCH_BLOCKS = "Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie."
internal fun blockKeys(st: StudioState): String =
    if (st.grabbed != null) "Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab." else "OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken."

// ───────── View: lists and categories ─────────

@Composable
private fun ViewRail(st: StudioState) {
    val ctx = st.ctx
    val cinema = BrowsePrefs.detail
    StudioHeading("Listen")
    StudioChoice(
        "Standard-Ansicht", listOf("Raster", "Kino"), if (cinema) 1 else 0, StudioLogic.BROWSE,
        listOf("Raster zeigt viele Titel auf einmal. Kino zeigt oben die Details zum markierten Titel und unten eine Reihe zum Durchblättern."),
        trial = { v, i -> v.copy(cinema = i == 1) }
    ) { BrowsePrefs.set(ctx, it == 1) }
    // Grid and cinema each keep their own value; the row shows the one that acts now
    val per = if (cinema) listOf(0, 5, 6, 7, 8, 10, 12) else listOf(0, 4, 5, 6, 8, 10, 12)
    StudioChoice(
        if (cinema) "Titel pro Zeile (Kino)" else "Titel pro Zeile", per.map { if (it == 0) "Auto" else "$it" },
        QuickPanelLogic.index(per, if (cinema) General.kinoPerRow else General.perRow), StudioLogic.BROWSE,
        listOf("Raster und Kino merken sich je einen eigenen Wert."),
        trial = { v, i -> if (cinema) v.copy(kinoPerRow = per[i]) else v.copy(perRow = per[i]) }
    ) { if (cinema) General.setKinoPerRow(ctx, per[it]) else General.setPerRow(ctx, per[it]) }
    val sorts = listOf("Wie bisher (je Tab)") + SORTS
    StudioChoice(
        "Standardsortierung", sorts, AppSettings.browseSort + 1, StudioLogic.BROWSE,
        listOf("Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.")
    ) { AppSettings.setBrowseSort(ctx, it - 1) }

    // Home rows and cinema never open a card (their info is at the top), so the setting is here with the lists
    StudioChoice(
        "Vorschau beim Markieren", listOf("Infos auf dem Poster", "Breites Szenenbild"), General.previewStyle, StudioLogic.cardFocus(cinema),
        listOf("Das zeigt eine Karte, wenn sie kurz markiert bleibt.", "Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.") + (if (DevicePerf.reduceVisuals) listOf(WEAK_OFF) else emptyList()), active = !DevicePerf.reduceVisuals,
        trial = { v, i -> v.copy(previewStyle = i) }
    ) { General.setPreviewStyle(ctx, it) }

    // T-717: phone and tablet have their own page. The preview opens a series of the playlist (T-723)
    if (!st.touch) StudioChoice(
        "Serienseite", SeriesLayoutLogic.NAMES, AppSettings.seriesPage, StudioLogic.SERIES,
        listOf(
            "Zwei Spalten: Infos links, Staffeln und Folgen rechts. Klassisch: Infos oben, darunter Staffeln und große Folgenzeilen. TIVIM8: Infos oben, darunter die Staffeln als Reiter und die Folgen als Reihe von Karten.",
            "Mit „Klassisch“ und „TIVIM8“ öffnet auch die Kino-Ansicht eine Serie als ganze Seite."
        ),
        trial = { v, i -> v.copy(seriesPage = i) }
    ) { AppSettings.setSeriesPage(ctx, it) }

    StudioHeading("Kategorien")
    StudioChoice(
        "Ansicht der Kategorien", listOf("Liste mit Vorschau", "Kacheln"), if (CatPrefs.listView) 0 else 1, StudioLogic.CATEGORIES,
        listOf("Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein."),
        trial = { v, i -> v.copy(catList = i == 0) }
    ) { CatPrefs.set(ctx, it == 0) }
}

// ───────── Menu ─────────

@Composable
private fun MenuRail(st: StudioState) {
    val ctx = st.ctx
    StudioChoice("Position", SidebarPrefs.POS_NAMES, SidebarPrefs.pos, StudioLogic.menu(), listOf("Zurück bringt dich jederzeit in die Seitenleiste – auch wenn sie rechts oder oben steht."), trial = { v, i -> v.copy(menuPos = i) }) { SidebarPrefs.set(ctx, pos = it) }
    // The preview shows the closed menu here, so the difference is visible
    StudioSwitch(
        "Immer mit Text", SidebarPrefs.labels, StudioLogic.TOP,
        listOf("Aus: nur Symbole, die Texte erscheinen beim Hineingehen. An: Symbole und Texte sind immer zu sehen (braucht mehr Platz).")
    ) { SidebarPrefs.set(ctx, labels = it) }
    StudioHeading("Reihenfolge und Einträge")
    // T-276f/g: the Anime and Kids entries are listed only while their hub is switched on
    val absent = remember(SmartCatSettings.version, Profiles.active) {
        val s = SmartCatSettings.settings(ctx)
        val works = MetaRepo.enabled()
        setOfNotNull(MenuLogic.ANIME.takeIf { !s.animeHub(works) }, MenuLogic.KIDS.takeIf { !s.kidsHub(works) })
    }
    AppSettings.menuOrder.filter { it !in absent }.forEachIndexed { i, id ->
        key(id) {
            val canHide = id != MenuLogic.HOME && id != MenuLogic.SETTINGS
            val on = id !in AppSettings.menuHidden
            StudioBlock(
                "m$id", MENU_LABELS[id], on, canGrab = true, canHide = canHide, position = i, note = if (canHide) null else "Immer sichtbar",
                info = StudioInfo(MENU_LABELS[id], StudioLogic.menu(id), blockKeys(st)) {
                    listOf(if (!on) "Versteckt" else if (canHide) "Gezeigt" else "Immer sichtbar")
                },
                onMove = { AppSettings.moveMenu(ctx, id, it, absent) }, onToggle = { AppSettings.toggleMenu(ctx, id) }
            )
        }
    }
    if (st.touch) Hint(TOUCH_BLOCKS)
}

// ───────── Design and colour ─────────

/** The design the stored settings show: a complete one only if everything it sets matches, else a colour design. */
private fun designName(): String {
    val stored = StudioTrial.stored()
    return (Look.DESIGNS.firstOrNull { it.full != null && designChanges(stored, it).isEmpty() }
        ?: Look.DESIGNS.firstOrNull { it.full == null && it.accent == stored.accent && it.bg == stored.bg })?.name.orEmpty()
}

/** German keys of the settings design [d] would change, in display order. */
private fun designChanges(stored: StudioValues, d: Look.ReadyDesign): List<String> {
    val f = d.full ?: return listOfNotNull("Farbthema".takeIf { stored.accent != d.accent }, "Hintergrund".takeIf { stored.bg != d.bg })
    val v = f.values
    val current = StyleLogic.Values(
        bg = stored.bg, menuPos = stored.menuPos, menuLabels = stored.menuLabels, homeClassic = stored.homeClassic,
        heroSec = stored.heroSec, trailerHome = stored.trailerHome, cardArt = stored.cardArt, previewStyle = stored.previewStyle, cardSize = stored.cardSize
    )
    val target = StyleLogic.of(f.style).id
    return buildList {
        if (stored.accent != d.accent) add("Farbthema")
        if (current.bg != v.bg) add("Hintergrund")
        if (stored.style != target) add("Stil")
        if (stored.font != f.font) add("Schriftart")
        if (stored.textScale != f.textScale) add("Schriftgröße")
        if (stored.focus != f.focus) add("Fokus")
        if (current.menuPos != v.menuPos) add("Menü")
        if (current.menuLabels != v.menuLabels) add("Immer mit Text")
        if (current.homeClassic != v.homeClassic) add("Startseite")
        if (current.heroSec != v.heroSec) add("Banner wechselt")
        if (current.trailerHome != v.trailerHome) add("Trailer auf der Startseite")
        if (current.cardArt != v.cardArt) add("Kartenbild")
        if (current.previewStyle != v.previewStyle) add("Beim Markieren")
        if (current.cardSize != v.cardSize) add("Kartengröße")
    }
}

/** The values the preview shows while design [d] is marked. */
private fun designTrial(d: Look.ReadyDesign, it: StudioValues): StudioValues {
    val f = d.full ?: return it.copy(accent = d.accent, bg = d.bg)
    val v = f.values
    return it.copy(
        accent = d.accent, bg = v.bg, style = f.style, font = f.font, textScale = f.textScale, focus = f.focus, menuPos = v.menuPos,
        menuLabels = v.menuLabels, homeClassic = v.homeClassic, heroSec = v.heroSec, trailerHome = v.trailerHome, cardArt = v.cardArt,
        previewStyle = v.previewStyle, cardSize = v.cardSize
    )
}
private fun accentName(i: Int): String = Look.ACCENTS.getOrNull(i)?.name ?: "Eigene Farben"

@Composable
private fun DesignRail(st: StudioState) {
    val ctx = st.ctx
    fun save(motion: Int = Look.motionChoice, scale: Int = Look.uiScale) = AppSettings.setLook(ctx, Look.accentIdx, Look.custom, Look.bgIdx, motion, scale, Look.custom2)
    val top = StudioLogic.TOP
    val now = Look.palette()
    StudioLink(
        StudioSub.STYLE, Lang.tr(STYLE_NAMES[StyleLogic.sanitize(Look.styleIdx)]), emptyList(), top,
        "Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.", STYLE_NAMES[StyleLogic.sanitize(Look.styleIdx)]
    )
    StudioHeading("Farben")
    StudioLink(StudioSub.DESIGNS, designName().ifEmpty { null }?.let { Lang.tr(it) }, emptyList(), top, "Fertige Looks zum Auswählen. Komplette Designs stellen Farben, Stil, Schrift und Fokus ein, Farbdesigns nur die Farben.", designName().ifEmpty { Look.DESIGNS.first { it.full != null }.name })
    StudioLink(StudioSub.ACCENT, Lang.tr(accentName(Look.accentIdx)), listOf(now.fill, now.high), top, "Die Farbe für Knöpfe, Balken und Hervorhebungen.", accentName(Look.accentIdx).takeIf { Look.accentIdx in Look.ACCENTS.indices } ?: Look.ACCENTS[0].name)
    StudioLink(
        StudioSub.CUSTOM, Lang.tr(if (Look.accentIdx == Look.CUSTOM) "An" else "Aus"), listOf(rgb(Look.custom), rgb(if (Look.custom2 >= 0) Look.custom2 else Look.autoHighRgb())), top,
        CUSTOM_HELP,
        CUSTOM_SLOT
    )
    StudioLink(StudioSub.BACKGROUND, Lang.tr(Look.BGS[Look.bgIdx].name), listOf(now.bg, now.surf2), top, "Die Farbe der Seite und der Flächen darauf.", Look.BGS[Look.bgIdx].name)
    // T-740: icon and banner on the home screen of the device
    val icon = AppIconLogic.byId(AppIcon.current).title
    StudioLink(StudioSub.ICON, Lang.tr(icon), emptyList(), top, APP_ICON_HINT, icon)

    StudioChoice(
        "Fokus", FOCUS_NAMES, Look.focusStyle, top,
        listOf("So sieht das ausgewählte Element aus: weiß mit dunkler Schrift, in der Akzentfarbe mit heller Schrift oder nur mit weißem Rahmen."),
        trial = { v, i -> v.copy(focus = i) }
    ) { AppSettings.setFocusStyle(ctx, it) }

    StudioHeading("Schrift und Größe")
    StudioChoice(
        "Anzeigegröße", Look.SCALES, Look.uiScale, top,
        listOf("Standard ist 85 %: mehr Inhalt, Elemente bleiben gut lesbar. „Automatisch“ vergrößert die App auf sehr breiten Bildschirmen."),
        trial = { v, i -> v.copy(scale = i) }
    ) { save(scale = it) }
    StudioChoice("Schriftgröße", General.TEXT_SCALES, General.textScaleIdx, top, listOf("Wirkt zusätzlich zur Anzeigegröße."), trial = { v, i -> v.copy(textScale = i) }) { General.setTextScale(ctx, it) }
    StudioChoice("Schriftart", General.FONTS, General.fontIdx, top, listOf("Outfit (Standard) und Inter sind in die App eingebaut, die übrigen Schriften stammen von deinem Gerät."), trial = { v, i -> v.copy(font = i) }) { General.setFont(ctx, it) }

    StudioHeading("Bildschirm")
    StudioChoice(
        "Animationen", Look.MOTION, Look.motionChoice, top,
        if (DevicePerf.reduceVisuals) listOf(WEAK_OFF) else listOf("Animationen „Aus“ schaltet die Vergrößerung beim Fokus ab, „Dezent“ macht sie schwächer. Das schont schwache Geräte."), active = !DevicePerf.reduceVisuals
    ) { save(motion = it) }
    StudioSwitch("Uhr anzeigen", General.showClock, top, listOf("Uhrzeit und Datum oben neben der Glocke.")) { General.setShowClock(ctx, it) }
    // T-224j (P1): an overscan tool for TVs, keys only; hidden on a phone or tablet (the saved margin is kept)
    if (SettingsTouchLogic.showEdgeCalibration(isTouch())) {
        var calibrate by remember { mutableStateOf(false) }
        StudioCommand(
            "Bildschirmrand einstellen", top,
            listOf("Zeigt einen Rahmen mit vier Ecken am Fernseher: Stelle den Rand ein, bis alle vier Ecken sichtbar sind. Hilft, wenn dein Fernseher Menü oder Texte am Rand abschneidet.")
        ) { st.change("fit") { calibrate = true } }
        if (calibrate) FitCalibration { calibrate = false }
    }
}

/** German keys of the focus looks, by [FocusLogic] value. */
private val FOCUS_NAMES = listOf("Weiß", "Akzentfarbe", "Nur Umrandung")

/** T-212b: German keys of the style names and descriptions, by style id (see [StyleLogic.STYLES]). */
private val STYLE_NAMES = listOf("IPVIO", "Minimal", "Modern dunkel", "Kino", "Kompakt", "Weich", "Schwaches Gerät")
private val STYLE_DESCRIPTIONS = listOf(
    "Der Standard: große Vorschau, Menü links, Tiefblau.",
    "Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.",
    "Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.",
    "Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.",
    "Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.",
    "Sehr runde Ecken, Menü mit Text, Violettgrau.",
    "Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz."
)

/** T-212b: German key of the label for one setting in the change list of a style. */
private fun styleSettingLabel(s: StyleLogic.Setting): String = when (s) {
    StyleLogic.Setting.BACKGROUND -> "Hintergrund"
    StyleLogic.Setting.MENU_POSITION -> "Menü"
    StyleLogic.Setting.MENU_LABELS -> "Immer mit Text"
    StyleLogic.Setting.HOME -> "Startseite"
    StyleLogic.Setting.BANNER -> "Banner wechselt"
    StyleLogic.Setting.TRAILER -> "Trailer auf der Startseite"
    StyleLogic.Setting.CARD_PICTURE -> "Kartenbild"
    StyleLogic.Setting.PREVIEW -> "Beim Markieren"
    StyleLogic.Setting.CARD_SIZE -> "Kartengröße"
}

/**
 * T-212b (issue #300), T-430: a style sets background, menu, home screen and cards through the existing settings and shapes the
 * app; the colour theme stays. While a style is only marked, the preview shows it.
 */
@Composable
private fun StylePicks(st: StudioState) {
    val stored = StudioTrial.stored()
    val current = StyleLogic.Values(
        bg = stored.bg, menuPos = stored.menuPos, menuLabels = stored.menuLabels, homeClassic = stored.homeClassic,
        heroSec = stored.heroSec, trailerHome = stored.trailerHome, cardArt = stored.cardArt, previewStyle = stored.previewStyle, cardSize = stored.cardSize
    )
    StyleLogic.STYLES.forEach { s ->
        val changes = StyleLogic.changes(current, s.id)
        val v = s.values
        StudioPick(
            STYLE_NAMES[s.id], stored.style == s.id && changes.isEmpty(), listOf(rgb(Look.BGS[v.bg].bg), rgb(Look.BGS[v.bg].surf2)), null,
            listOfNotNull(
                STYLE_DESCRIPTIONS[s.id],
                if (changes.isEmpty()) "Dieser Stil ist eingestellt." else Lang.tr("Ändert: {0}").replace("{0}", changes.joinToString(" · ") { Lang.tr(styleSettingLabel(it)) }),
                if (Profiles.list.size > 1 && changes.any { it.deviceWide }) "Die Einstellungen der Startseite gelten für alle Profile." else null
            ),
            style = {
                it.copy(
                    style = s.id, bg = v.bg, menuPos = v.menuPos, menuLabels = v.menuLabels, homeClassic = v.homeClassic, heroSec = v.heroSec,
                    trailerHome = v.trailerHome, cardArt = v.cardArt, previewStyle = v.previewStyle, cardSize = v.cardSize
                )
            }
        ) { AppSettings.applyStyle(st.ctx, s.id) }
    }
}

/** T-497: complete designs first, then the colour designs. A marked design is shown in the preview; OK stores it. */
@Composable
private fun DesignPicks(st: StudioState) {
    val stored = StudioTrial.stored()
    val (full, colours) = Look.DESIGNS.partition { it.full != null }
    StudioHeading("Komplette Designs")
    full.forEach { DesignPick(st, it, stored) }
    StudioHeading("Nur Farben")
    colours.forEach { DesignPick(st, it, stored) }
}

@Composable
private fun DesignPick(st: StudioState, d: Look.ReadyDesign, stored: StudioValues) {
    val p = Look.palette(accent = d.accent, bgI = d.bg)
    val changes = designChanges(stored, d)
    val lines = d.full?.let { f ->
        listOfNotNull(
            f.line,
            if (changes.isEmpty()) "Dieses Design ist eingestellt." else Lang.tr("Ändert: {0}").replace("{0}", changes.joinToString(" · ") { Lang.tr(it) }),
            if (Profiles.list.size > 1 && changes.isNotEmpty()) "Die Einstellungen der Startseite gelten für alle Profile." else null
        )
    }.orEmpty()
    // A colour design is tried as colours only, as before (nothing on a weak device)
    StudioPick(d.name, changes.isEmpty(), listOf(p.bg, p.fill, p.high), p.takeIf { d.full == null }, lines,
        style = d.full?.let { { values -> designTrial(d, values) } }) {
        AppSettings.applyDesign(st.ctx, d)
    }
}

@Composable
private fun AccentPicks(st: StudioState) = Look.ACCENTS.indices.forEach { i ->
    val p = Look.palette(accent = i)
    StudioPick(accentName(i), Look.accentIdx == i, listOf(p.fill, p.high), p) {
        AppSettings.setLook(st.ctx, i, Look.custom, Look.bgIdx, Look.motionChoice, Look.uiScale, Look.custom2)
    }
}

@Composable
private fun BackgroundPicks(st: StudioState) = Look.BGS.indices.forEach { i ->
    val p = Look.palette(bgI = i)
    StudioPick(Look.BGS[i].name, Look.bgIdx == i, listOf(p.bg, p.surf2), p) {
        AppSettings.setLook(st.ctx, Look.accentIdx, Look.custom, i, Look.motionChoice, Look.uiScale, Look.custom2)
    }
}

/** T-740: OK switches at once. It cannot be tried in the preview, because it changes the home screen of the device and not the app. */
@Composable
private fun IconPicks(st: StudioState) = AppIconLogic.ALL.forEach { i ->
    StudioPick(i.title, AppIcon.current == i.id, emptyList(), null, listOf(APP_ICON_HINT, APP_ICON_WAIT), picture = AppIcon.picture(i.id)) { AppIcon.set(st.ctx, i.id) }
}

private const val CUSTOM_SLOT = "Farbe wählen"
private const val CUSTOM_HELP = "Farbe 1 färbt Knöpfe, Balken und markierte Flächen – die Schrift darauf wird automatisch hell oder dunkel, damit sie lesbar bleibt. Farbe 2 färbt Hervorhebungen, Rahmen und farbige Schrift. „Automatisch“ berechnet Farbe 2 passend zu Farbe 1."

/** Two freely chosen colours. Choosing one also switches the colour theme to "Custom colours" (before T-388 that was a separate step). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomColours(st: StudioState) {
    var slot by remember { mutableIntStateOf(0) }
    val top = StudioLogic.TOP
    val c2 = if (Look.custom2 >= 0) Look.custom2 else Look.autoHighRgb()
    val current = if (slot == 0) Look.custom else c2
    val on = Look.accentIdx == Look.CUSTOM
    fun pick(rgb: Int) = st.change("custom:$slot:$rgb") {
        AppSettings.setLook(st.ctx, Look.CUSTOM, if (slot == 0) rgb else Look.custom, Look.bgIdx, Look.motionChoice, Look.uiScale, if (slot == 1) rgb else Look.custom2)
    }
    val what = listOf(CUSTOM_HELP)
    // Which of the two colours is edited: no setting, so it is not part of undo
    StudioSlot(CUSTOM_SLOT, listOf("Farbe 1 · Flächen", if (Look.custom2 >= 0) "Farbe 2 · Hervorhebung" else "Farbe 2 · automatisch"), slot, what) { slot = it }
    FlowRow(Modifier.padding(start = 4.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Look.SWATCHES.forEach { c ->
            val trial = if (slot == 0) Look.palette(accent = Look.CUSTOM, cust = c) else Look.palette(accent = Look.CUSTOM, cust2 = c)
            StudioSwatch(c, on && c == current, StudioInfo(ThemeMath.hexOf(c), top) { what }, trial) { pick(c) }
        }
    }
    var hex by remember(slot, current) { mutableStateOf(ThemeMath.hexOf(current)) }
    val parsed = ThemeMath.parseHex(hex)
    Field(hex, { hex = it.take(7) }, "#RRGGBB", Modifier.padding(top = 10.dp), phone = PhoneKeyboardLogic.Mode.SHARED)
    StudioCommand(if (parsed != null) "Übernehmen" else "Ungültig", top, what) { parsed?.let { pick(it) } }
    if (slot == 1 && Look.custom2 >= 0) StudioCommand("Automatisch", top, what) {
        st.change("custom:auto") { AppSettings.setLook(st.ctx, Look.CUSTOM, Look.custom, Look.bgIdx, Look.motionChoice, Look.uiScale, -1) }
        st.landing = CUSTOM_SLOT; runCatching { st.target.requestFocus() }
    }
    if (Look.custom2 >= 0 && ThemeMath.contrast(Look.custom2, Look.BGS[Look.bgIdx].bg) < 3.0)
        Text("Farbe 2 ist auf diesem Hintergrund schwer lesbar.", color = DS.Warning, fontSize = DS.TextHint)
}
