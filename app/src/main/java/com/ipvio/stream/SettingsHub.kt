package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.animateScrollBy

internal class Cat(val icon: AIcon, val title: String, val sub: String)

internal val CATS = listOf(
    Cat(AIcon.Gear, "Allgemein", "Start, Beenden, Autostart"),
    Cat(AIcon.Globe, "Sprache & Region", "Sprache, Uhrzeit, Zeitzone"),
    Cat(AIcon.Grid, "Ansicht", "Raster oder Kino, Sortierung, Kategorien"),
    Cat(AIcon.Sparkle, "Design und Farbe", "Farben, Schrift, Animationen"),
    Cat(AIcon.Lists, "Menü", "Position, Reihenfolge und Einträge"),
    Cat(AIcon.Play, "Player", "Spulen, Intro, Qualität, defekte Links"),
    Cat(AIcon.Music, "Ton & Untertitel", "Sprachen, CC, Untertitel-Stil"),
    Cat(AIcon.Tag, "Genres & Kategorien", "Automatische Genres, Kategorien"),
    Cat(AIcon.Live, "Live-TV & Guide", "TV-Programm, Senderlisten, Erinnerungen"),
    Cat(AIcon.Download, "Playlists", "Verwalten, Sprachen, Aktualisieren"),
    Cat(AIcon.Person, "Profile", "Verlauf, Favoriten, Jugendschutz je Person"),
    Cat(AIcon.Star, "API-Schlüssel", "TMDB, IMDb, Rotten Tomatoes, Untertitel"),
    Cat(AIcon.Lock, "Jugendschutz", "PIN, Inhalte ab 18"),
    Cat(AIcon.Storage, "Speicher", "Cache, Verlauf, Fortsetzen"),
    Cat(AIcon.Pulse, "Diagnose", "Status und Fehlersuche"),
    Cat(AIcon.Download, "Import & Trakt", "Letterboxd, MyAnimeList, Trakt"),
    Cat(AIcon.Live, "Einfacher Modus", "Ganz einfach: große Kacheln zum Auswählen"),
    Cat(AIcon.Sliders, "Startseite anpassen", "Reihen, Karten und Banner"),
    Cat(AIcon.Live, "Sports Hub", "Sportarten, Wettbewerbe, Hinweise, Bereiche"),
    Cat(AIcon.Info, "Über IPVIO Stream", "Version und Quellen"),
    // Resets every settings tab at once (each tab 0..8 has its own reset for just that tab)
    Cat(AIcon.Warning, "Alles zurücksetzen", "Alle Einstellungen auf Standard"),
    // Donate is the last tile of the overview (bottom right); pages added later get indices after it
    Cat(AIcon.HeartFilled, "Spende", "Unterstütze IPVIO Stream"),
    // T-275d: IPVIO Discover (DiscoverSettingsPage.kt); "Discover" is a name and is not translated
    Cat(AIcon.Sparkle, "Discover", DiscoverSettingsLogic.TILE_SUB),
    // T-376: Backup has its own tile in System (before: third tab of Memory)
    Cat(AIcon.History, "Sicherung", BackupFlowLogic.TILE_SUB),
    // T-481: guides on the help website (HelpUi.kt)
    Cat(AIcon.Phone, "Hilfe", "Anleitungen und Lösungen am Handy"),
    // T-492: downloads (before: third tab of Memory) and updates (before: part of About) have their own tiles
    Cat(AIcon.Download, "Downloads", "Speicherort, Löschen, WLAN"),
    Cat(AIcon.Refresh, "Updates", "Version und neue Updates")
)

/**
 * Settings search (B-140): one setting, the page it is on (index into [CATS]) and the words that find it. [row] = row of the
 * studio to go to (T-388), or the tab the page opens on (T-479, T-656: [SettingsTabLogic]).
 */
internal class SettingHit(val label: String, val page: Int, val words: String = "", val row: String? = null)

internal val SETTING_HITS = listOf(
    SettingHit("Startseite (Starttab, Autostart)", 0, "start tab beim start", SettingsTabLogic.AT_START),
    SettingHit("Letzten Sender beim Start abspielen", 0, "autostart live sender", SettingsTabLogic.AT_START),
    SettingHit("Letzten Film oder Serie beim Start fortsetzen", 0, "weiterschauen resume", SettingsTabLogic.AT_START),
    SettingHit("Weiterschauen auf dem TV-Startbildschirm", 0, "watch next android google tv", SettingsTabLogic.AT_START),
    SettingHit("Filme und Serien direkt zu den Kategorien", 0, "kategorien menü", SettingsTabLogic.AT_START),
    SettingHit("Tastatur des Geräts in der Suche", 0, "suche tastatur keyboard", SettingsTabLogic.CONTROLS),
    SettingHit("Beenden bestätigen", 0, "zurück beenden exit", SettingsTabLogic.CONTROLS),
    SettingHit("Bildschirm beim Stöbern wach halten", 0, "bildschirmschoner ruhezustand", SettingsTabLogic.CONTROLS),
    SettingHit("Geräteleistung", 0, "performance schwaches gerät", SettingsTabLogic.CONTROLS),
    SettingHit("Trailer automatisch abspielen", 0, "trailer detail", SettingsTabLogic.TRAILER),
    SettingHit("Trailer auf der Startseite", 0, "trailer startseite", SettingsTabLogic.TRAILER),
    SettingHit("Auf dem Handy im Querformat", 0, "handy querformat landscape", SettingsTabLogic.CONTROLS),
    SettingHit("Empfehlungen auf dem TV-Startbildschirm", 0, "empfehlung vorschlag startbildschirm android google tv", SettingsTabLogic.AT_START),   // T-479
    SettingHit("Sprache der App", 1, "language deutsch englisch"),
    SettingHit("Zeitformat", 1, "uhr 24 stunden 12"),
    SettingHit("Zeitzone", 1, "uhr zone region"),
    SettingHit("Kartengröße", SettingsNav.HOME, "karten poster grid ansicht", "Kartengröße"),
    SettingHit("Bilder bei Filmen und Serien (Cover oder Szenenbild)", SettingsNav.HOME, "cover szenenbild ansicht", "Bilder bei Filmen und Serien"),
    SettingHit("Vorschau beim Markieren", 2, "preview vorschau", "Vorschau beim Markieren"),
    SettingHit("Banner wechselt", SettingsNav.HOME, "banner slideshow startseite", "Banner wechselt"),
    SettingHit("Standard-Ansicht", 2, "raster kino liste grid cinema", "Standard-Ansicht"),
    SettingHit("Titel pro Zeile", 2, "raster spalten kino grid columns"),
    SettingHit("Standardsortierung", 2, "sortierung sort", "Standardsortierung"),
    SettingHit("Serienseite", 2, "", "Serienseite"),   // T-717
    SettingHit("Ansicht der Kategorien", 2, "kategorien kacheln liste", "Ansicht der Kategorien"),
    SettingHit("Seitenleiste (links, rechts, oben)", 4, "sidebar menü", "Position"),
    SettingHit("Schriftgröße der ganzen App", 3, "text schrift font", "Schriftgröße"),
    SettingHit("Farbthema", 3, "theme farbe color design", "Farbthema"),
    SettingHit("Eigene Farben", 3, "farbe color", "Eigene Farben"),
    SettingHit("App-Symbol", 3, "icon logo launcher banner startbildschirm", "App-Symbol"),   // T-740
    SettingHit("Anzeigegröße", 3, "größe skalierung scale size", "Anzeigegröße"),
    SettingHit("Animationen", 3, "bewegung motion", "Animationen"),
    SettingHit("Fokus", 3, "fokus focus markierung weiß akzent umrandung rahmen", "Fokus"),
    SettingHit("Bildschirmrand einstellen (Kalibrierung)", 3, "kalibrieren overscan rand", "Bildschirmrand einstellen"),
    SettingHit("Uhr anzeigen", 3, "uhr clock", "Uhr anzeigen"),
    SettingHit("Reihenfolge des Menüs", 4, "menü reihenfolge sidebar"),
    SettingHit("Sprung links und rechts (Spulen)", 5, "player spulen seek", SettingsTabLogic.PLAYBACK),
    SettingHit("Standard-Bildformat", 5, "player format aspect", SettingsTabLogic.PLAYBACK),
    SettingHit("Steuerleiste ausblenden", 5, "player controls", SettingsTabLogic.PLAYBACK),
    SettingHit("Stream-Info am Start", 5, "player info technik", SettingsTabLogic.PLAYBACK),
    SettingHit("Intro überspringen", 5, "serie intro", SettingsTabLogic.INTRO),
    SettingHit("Nächste Folge automatisch", 5, "serie autoplay folge", SettingsTabLogic.INTRO),
    SettingHit("Nach drei Folgen nachfragen", 5, "serie folge schlafen sleep", SettingsTabLogic.INTRO),   // T-727
    SettingHit("Nächste Folge vorab laden", 5, "serie folge preload", SettingsTabLogic.INTRO),
    SettingHit("Uhrzeit im Bild (Player)", 5, "player clock", SettingsTabLogic.CLOCK),
    SettingHit("Puffer bei langsamem Internet", 5, "buffer netz", SettingsTabLogic.BUFFER),
    SettingHit("Größeres Vorauslesen für Filme (Beta)", 5, "buffer netz", SettingsTabLogic.BUFFER),   // T-719
    SettingHit("Bildrate anpassen", 5, "fps framerate", SettingsTabLogic.BUFFER),
    SettingHit("Untertitel-Stil", 6, "untertitel subtitles cc", SettingsTabLogic.SUB_STYLE),
    SettingHit("Ton und Sprachen der Spur", 6, "audio ton sprache", SettingsTabLogic.SOUND),
    SettingHit("Automatische Genres", 7, "genre kategorien"),
    SettingHit("Präfixe vor Titeln ausblenden", 7, "titel bereinigen prefix kürzel netflix", "Titel bereinigen"),   // T-652
    SettingHit(SmartCatTexts.TAB, 7, "smart categories slasher sammlung netflix anime", SmartCatTexts.TAB),
    SettingHit(SmartCatTexts.ANIME_HUB, 7, "anime bereich menü", SmartCatTexts.TAB),   // T-479
    SettingHit(SmartCatTexts.KIDS_HUB, 7, "kids kinder fsk alter menü", SmartCatTexts.TAB),   // T-276g
    SettingHit("TV-Programm (EPG)", 8, "live guide programm epg", SettingsTabLogic.GUIDE),
    SettingHit("Genre-Kategorien in Live TV", 8, "live tv kategorie", SettingsTabLogic.CHANNELS),
    SettingHit("Senderzeilen", 8, "live sender zeilen", SettingsTabLogic.CHANNELS),
    SettingHit("Kartenstil", 8, "live sender karten farbe", SettingsTabLogic.CHANNELS),   // T-682
    SettingHit("Freie Senderdaten nutzen", 8, "live sender genre erwachsene iptv-org", SettingsTabLogic.CHANNELS),   // T-712
    SettingHit("Senderlogos ergänzen", 8, "live sender logo bild iptv-org", SettingsTabLogic.CHANNELS),   // T-703
    SettingHit("Uhrzeiten aus Sendernamen lesen", 8, "live sender event sport uhrzeit zeitzone ppv", SettingsTabLogic.CHANNELS),   // T-700
    SettingHit("Rückspulzeit", 8, "timeshift puffer stunden usb speicher", SettingsTabLogic.REWIND),   // T-527
    SettingHit("Player-Tasten (Live TV)", 8, "player tasten knöpfe buttons live score overlay reihenfolge", SettingsTabLogic.CONTROLS),
    SettingHit("Tasten anordnen", 8, "", SettingsTabLogic.CONTROLS),   // T-716
    SettingHit("Fernbedienung", 0, "", SettingsTabLogic.REMOTE),   // T-715
    SettingHit("„Zuletzt gesehen“ zeigen", 8, "zuletzt gesehen recent sender reihe", SettingsTabLogic.CONTROLS),   // T-724
    SettingHit("Position der Tasten", 8, "", SettingsTabLogic.CONTROLS),   // T-714
    SettingHit("Automatische Erinnerungen", 8, "", SettingsTabLogic.REMINDERS),   // T-713
    SettingHit("Eigene Server", 9, "", SettingsTabLogic.SERVERS),
    SettingHit("Jellyfin", 9, "", SettingsTabLogic.SERVERS),
    SettingHit("Tvheadend", 9, "", SettingsTabLogic.SERVERS),
    SettingHit("Netzwerkfreigabe (WebDAV)", 9, "", SettingsTabLogic.SERVERS),
    SettingHit("Playlists verwalten", 9, "playlist liste", SettingsTabLogic.LISTS),
    SettingHit("Staffeln zusammenfassen", 9, "serien staffel", SettingsTabLogic.LISTS),
    SettingHit("Playlists automatisch aktualisieren", 9, "refresh update aktualisieren", SettingsTabLogic.REFRESH),
    SettingHit("Sprachen der Inhalte", 9, "sprache inhalte filter", SettingsTabLogic.LANGUAGES),
    SettingHit("Profile", 10, "profil konto"),
    SettingHit("Beim Start fragen: Wer schaut?", 10, "profil start"),
    SettingHit("TMDB-Schlüssel", 11, "api key tmdb schlüssel", SettingsTabLogic.FILM_KEYS),
    SettingHit("OMDb (IMDb, Rotten Tomatoes)", 11, "imdb rotten api", SettingsTabLogic.FILM_KEYS),
    SettingHit("PIN", 12, "pin passwort jugendschutz"),
    SettingHit("Inhalte ab 18", 12, "adult erwachsene jugendschutz"),
    SettingHit("Cache und Speicher", 13, "cache speicher storage"),
    SettingHit("Inkognito-Modus", 13, "", "Verlauf"),
    SettingHit("Sicherung erstellen", SettingsNav.BACKUP, "backup sicherung"),
    SettingHit("Sicherung wiederherstellen", SettingsNav.BACKUP, "backup restore einspielen"),
    SettingHit("Google Drive", SettingsNav.BACKUP, "drive cloud google sync", BackupFlowLogic.TAB_DRIVE),
    SettingHit("Auf ein anderes Gerät übertragen", SettingsNav.BACKUP, "transfer handy wlan wifi", BackupFlowLogic.TAB_PHONE),
    SettingHit("Hilfe am Handy", SettingsNav.HELP, "faq anleitung problem qr support"),
    SettingHit("Diagnose und Bericht", 14, "log bericht fehler status"),
    SettingHit("Import von Letterboxd, Trakt, MyAnimeList", 15, "import trakt letterboxd"),
    SettingHit("Startseite anpassen (Reihen und Widgets)", 17, "home startseite reihen"),
    SettingHit("Einfacher Modus", StudioLogic.BOOMER, "boomer senioren eltern großeltern große kacheln"),
    SettingHit("Sports Hub", 18, "sport liga"),
    SettingHit("Football-Spielfeld", 18, ""),   // T-713
    SettingHit("Sports Hub anpassen", 18, "sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen", SPORT_STUDIO_ROW),
    SettingHit("Update-Prüfung", SettingsNav.UPDATES, "update version"),
    SettingHit("Automatisch nach Updates suchen", SettingsNav.UPDATES, "update glocke"),
    SettingHit("Eigene Update-Adresse", SettingsNav.UPDATES, "update adresse github"),
    SettingHit("Speicherort der Downloads", SettingsNav.DOWNLOADS, "download sd karte usb speicher"),
    SettingHit("Automatisch löschen", SettingsNav.DOWNLOADS, "download aufräumen tage"),
    SettingHit("Nur im WLAN laden", SettingsNav.DOWNLOADS, "download wifi mobile daten"),
    SettingHit("Alles zurücksetzen", 20, "reset standard"),
    SettingHit("Discover", DiscoverSettingsLogic.PAGE, "empfehlung vorschlag stimmung mood picker")
)

/** The search of the overview while a studio page replaces the hub (T-475, [SettingsSearchLogic.restore]). */
private object SettingsSearchMemory {
    private var kept: SettingsSearchLogic.Search? = null
    fun keep(s: SettingsSearchLogic.Search) { kept = s }
    fun take(): SettingsSearchLogic.Search? = kept.also { kept = null }
}

/** Open a settings page directly (e.g. profile circle at the top with only one profile: page "Profiles"). */
object SettingsNav {
    const val PROFILES = 10
    /** T-275e: Settings > API keys (opened from the Discover screen when no TMDB key works). */
    const val API_KEYS = 11
    const val HOME = 17
    /** "Reset all settings" page; the donate page is always the last one (one after this). */
    const val RESET_ALL = 20
    /** T-049d: Settings > Sports Hub. */
    const val SPORT = 18
    /** T-275d: Settings > Discover (also opened from the Discover screen, T-275e/f). */
    const val DISCOVER = DiscoverSettingsLogic.PAGE
    /** T-376: Settings > Backup (own tile in System). */
    const val BACKUP = 23
    /** T-481: Settings > Help (QR code of the help website). */
    const val HELP = 24
    /** T-492: Settings > Downloads and Settings > Updates (tiles of their own). */
    const val DOWNLOADS = 25
    const val UPDATES = 26
    var openPage by androidx.compose.runtime.mutableIntStateOf(-1)
    /** T-479: tab (German name) the next tab bar opens with; taken once. */
    var openTab: String? = null
    fun takeTab(): String? = openTab.also { openTab = null }
}

/**
 * Groups of the settings overview (B-125). Each entry is the index into [CATS], which is also the page number,
 * so moving a tile between groups never changes a page. Every index 0..26 appears exactly once.
 */
internal object SettingsGroups {
    /** Heading and tile indices, in display order. */
    val GROUPS: List<Pair<String, List<Int>>> = listOf(
        // T-376: System first, Appearance last (maintainer decision)
        // T-492: Updates in System, Downloads beside Memory in Content; Import & Trakt moved to Account, so that the rows are even
        "System" to listOf(0, 1, SettingsNav.BACKUP, SettingsNav.UPDATES, 14), // General, Language & Region, Backup, Updates, Diagnostics
        "Konto" to listOf(10, 11, 12, 15, 22),          // Profiles, API keys, Parental control, Import & Trakt, Discover (T-275d)
        "Inhalte" to listOf(7, 9, SettingsNav.DOWNLOADS, 13, 18), // Genres & categories, Playlists, Downloads, Memory, Sports Hub
        "Wiedergabe" to listOf(5, 6, 8, 16),            // Player, Audio & subtitles, Live TV & guide, Boomer Mode
        "Aussehen" to listOf(2, 3, 17, 4)               // View, Design and colour, Customize Home, Menu
    )
    /** Small buttons at the bottom right of the overview, no tiles of the grid (T-475): Help (T-481), Reset all, Donate, About. */
    val FOOTER: List<Int> get() = listOf(SettingsNav.HELP, RESET, DONATE, 19)
    /** Donate: always visible in the overview (T-161). */
    const val DONATE = 21
    /** "Reset all": the only button with the danger outline at rest. */
    const val RESET = 20
    /** The tile that gets the focus when the overview opens (top left). */
    const val FIRST = 0
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SettingsHub(onAdd: () -> Unit, reload: () -> Unit) {
    val ctx = LocalContext.current
    var page by remember { mutableIntStateOf(-1) }
    // T-475: what was searched when a studio page was opened from the hits; after any other way out of the settings the search is empty
    val kept = remember { SettingsSearchLogic.restore(SettingsSearchMemory.take(), ViewLive.tile >= 0) }
    // T-388: back from the studio the cursor is on the tile it was opened with
    val start = remember { ViewLive.tile.takeIf { it in CATS.indices } ?: SettingsGroups.FIRST }
    LaunchedEffect(Unit) { ViewLive.tile = -1 }
    var last by remember { mutableIntStateOf(start) }
    // Search in the overview: filters the tiles by title and subtitle and finds single settings (B-140)
    var query by remember { mutableStateOf(kept.query) }
    var openedHit by remember { mutableIntStateOf(kept.hit) }
    LaunchedEffect(SettingsNav.openPage) {
        val p = SettingsNav.openPage
        if (p >= 0) { SettingsNav.openPage = -1; last = p; if (StudioLogic.isStudio(p)) ViewLive.open(p, MenuLogic.SETTINGS) else page = p }
    }
    // The first tile of the overview is the top left one ("Allgemein" since T-376, before "Ansicht", B-125), so that is where focus starts
    val cardFocus = remember { List(CATS.size) { if (it == start && kept.hit < 0) ContentFocus.req else FocusRequester() } }
    val hitFocus = remember { List(SETTING_HITS.size) { if (it == kept.hit) ContentFocus.req else FocusRequester() } }
    val searchFocus = remember { FocusRequester() }
    val clearFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    // T-077: the page scrolls in edge mode while the settings are open (see SmoothSpec in MainActivity)
    DisposableEffect(Unit) {
        FocusScrollMode.edgeOnly = true
        onDispose { FocusScrollMode.edgeOnly = false }
    }
    // T-230 (audit B1): opening or closing a page replaces the element under the cursor. The focus waits on an invisible
    // anchor of the hub during the swap (FocusPark.kt), so it no longer falls into the sidebar for a frame.
    val park = rememberFocusPark()
    // A studio page replaces the hub: keep the search for the way back
    fun keepSearch() { if (query.isNotEmpty()) SettingsSearchMemory.keep(SettingsSearchLogic.Search(query, openedHit)) }
    fun clearSearch() {
        runCatching { searchFocus.requestFocus() }   // first, so the cursor does not fall out with the hits or the X
        query = ""; openedHit = -1
    }
    fun go(p: Int, row: String? = null) {
        if (row == SPORT_STUDIO_ROW) { keepSearch(); openSportStudio(MenuLogic.SETTINGS); return }   // T-404
        // T-388: the four Appearance pages open next to the real app, not as a page of this list
        if (StudioLogic.isStudio(p)) { keepSearch(); ViewLive.open(p, MenuLogic.SETTINGS, row); return }
        // T-389: the simple mode opens there too; protected by the PIN it is a page of this list until the PIN is right
        if (p == StudioLogic.BOOMER && !BoomerExitLogic.lockShown(Parental.pinSet, Boomer.lock)) { keepSearch(); ViewLive.open(p, MenuLogic.SETTINGS); return }
        if (row != null) SettingsNav.openTab = row   // T-479, T-656: a hit opens the tab it is on
        if (FocusSwapLogic.swapParks(page, p)) park.park()
        page = p
    }
    BackHandler(enabled = SettingsSearchLogic.back(page, query) == SettingsSearchLogic.Back.TO_OVERVIEW) { go(-1) }
    BackHandler(enabled = SettingsSearchLogic.back(page, query) == SettingsSearchLogic.Back.CLEAR_SEARCH) { clearSearch() }
    // T-331: the hub lives in the shared home LazyColumn. A sub-page can scroll that list far down, and the shorter hub would
    // keep the offset. Back to the hub always starts from the top.
    val scrollTop = LocalScrollTop.current
    LaunchedEffect(page) {
        if (SettingsHubScrollLogic.resetsScroll(page)) runCatching { scrollTop?.invoke() }
        // back from a sub page the cursor is on the hit or tile it was opened with
        val opened = { if (query.isNotEmpty() && openedHit >= 0) hitFocus[openedHit] else cardFocus[last] }
        park.land(fallback = { (if (page >= 0) backFocus else if (query.isNotEmpty()) searchFocus else cardFocus[SettingsGroups.FIRST]).requestFocus() }) {
            if (page < 0) opened().requestFocus() else backFocus.requestFocus()
        }
    }

    // No verticalScroll of its own: the settings tab sits in a LazyColumn that scrolls itself.
    // T-230: the box only holds the focus anchor (size 0) next to the column; the layout is unchanged
    Box {
    FocusParkAnchor(park)
    Column(Modifier.padding(horizontal = DS.PageX, vertical = dpx(12)), verticalArrangement = Arrangement.spacedBy(dpx(if (page < 0) 10 else 8))) {
        if (page < 0) {
            // Neutral tiles with an accent icon, calm font, focus as everywhere (B-119)
            // Search for settings (B-140). The header search pill is hidden on this tab (T-163), so there is one search here.
            // T-440: as high as a normal button and beside the heading, so the tiles get the room
            val head: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(dpx(2))) {
                    Text("Einstellungen", color = Color.White, fontSize = spx(32), fontWeight = FontWeight.ExtraBold)
                    Text("Alles rund um Aussehen, Wiedergabe und Konto", color = Tok.TextLow, fontSize = spx(16))
                }
            }
            val search: @Composable (Modifier) -> Unit = { m ->
                Field(query, { query = it; openedHit = -1 }, "Suche", m, height = touchHeight(44.dp), textSize = 16.sp, padStart = 14.dp, phone = PhoneKeyboardLogic.Mode.SHARED,
                    inner = Modifier.focusRequester(searchFocus).focusProperties { if (query.isNotEmpty()) right = clearFocus },
                    leading = { AppIcon(AIcon.Search, Muted, size = 18.dp) },
                    // T-475 (B-597): the X at the right end brings the overview back
                    trailing = if (query.isEmpty()) null else ({ SearchClear(Modifier.focusRequester(clearFocus).focusProperties { left = searchFocus }) { clearSearch() } }))
            }
            if (Design.narrow) { head(); search(Modifier.fillMaxWidth()) }
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))) {
                Box(Modifier.weight(1f)) { head() }
                search(Modifier.width(320.dp))
            }
            // T-475 (B-598): every tile of a block is as high as the highest one (the rows share the intrinsic height of the column).
            // null = an empty column
            val tileBlock: @Composable (List<List<Int?>>) -> Unit = { rows ->
                Column(Modifier.height(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(dpx(10))) {
                    rows.forEach { row ->
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                                row.forEach { idx ->
                                    if (idx == null) Spacer(Modifier.weight(1f))
                                    else SettingsCard(CATS[idx], idx, Modifier.weight(1f).fillMaxHeight().focusRequester(cardFocus[idx]), danger = idx == SettingsGroups.RESET,
                                        note = if (idx == SettingsNav.UPDATES) updateNote() else null) { openedHit = -1; last = idx; go(idx) }
                                }
                            }
                        }
                    }
                }
            }
            // T-475: Reset all, Donate and About are small buttons, not tiles of the grid
            val footer: @Composable (Modifier) -> Unit = { m ->
                CompositionLocalProvider(LocalDenseSettings provides true) {
                    Box(m) {
                        PillRow(Alignment.CenterVertically) {
                            SettingsGroups.FOOTER.forEach { idx ->
                                val icon = if (idx == SettingsGroups.DONATE) AIcon.HeartFilled else CATS[idx].icon
                                PillButton(CATS[idx].title, Modifier.focusRequester(cardFocus[idx]), icon = icon, danger = idx == SettingsGroups.RESET) { openedHit = -1; last = idx; go(idx) }
                            }
                        }
                    }
                }
            }
            val q = query.trim()
            // T-477 (B-605): searched in the shown language (and German and English); prepared once per language, at the first input
            val lang = Lang.index
            // S14-08: the search also reads English; its dictionary is read here in the background, not at the first letter
            LaunchedEffect(Unit) { withContext(Dispatchers.Default) { I18nCore.prepare(1) } }
            val finder = remember(lang) {
                lazy {
                    SettingsSearchLogic.Index(CATS.map { SettingsSearchLogic.Source(it.title, it.sub) }, lang, I18nCore::translate) to
                        SettingsSearchLogic.Index(SETTING_HITS.map { SettingsSearchLogic.Source(it.label, it.words) }, lang, I18nCore::translate)
                }
            }
            val perRow = if (Design.narrow) 2 else 5   // T-394: two columns on a phone held upright
            if (q.isNotEmpty()) {
                // A search lists the matching tiles in one block, without the group headings
                val hits = remember(q, lang) { finder.value.first.find(q) }
                // Single settings: where they are ("label · page"), a click opens the page (B-140)
                val itemHits = remember(q, lang) { finder.value.second.find(q) }
                itemHits.forEach { i ->
                    val h = SETTING_HITS[i]
                    // both parts are translated on their own (the joined text is no dictionary key)
                    ListButton(Lang.tr(h.label) + "  ·  " + Lang.tr(CATS[h.page].title), Modifier.fillMaxWidth().widthIn(max = 760.dp).focusRequester(hitFocus[i])) { openedHit = i; last = h.page; go(h.page, h.row) }
                }
                if (hits.isEmpty() && itemHits.isEmpty()) Text("Keine Treffer", color = Muted, fontSize = DS.TextHint)
                if (hits.isNotEmpty()) tileBlock(hits.chunked(perRow).map { row -> row + List(perRow - row.size) { null } })
            } else {
                // T-161: one screen, no scrolling. One column per group (heading on top, the tiles below), the small buttons below
                // at the right. Left/Right moves between groups, Up/Down inside a group (focus search by position).
                // T-440: built row by row, so the tiles of a row are equally high and nothing is cut off
                (if (Design.narrow) SettingsGroups.GROUPS.chunked(2) else listOf(SettingsGroups.GROUPS)).forEach { groups ->
                    val missing = if (Design.narrow) 2 - groups.size else 0
                    Row(horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                        groups.forEach { (heading, _) -> Box(Modifier.weight(1f)) { GroupTitle(heading) } }
                        repeat(missing) { Spacer(Modifier.weight(1f)) }
                    }
                    val rows = SettingsDensityLogic.tileRows(groups.map { it.second }).map { it + List(missing) { null } }
                    tileBlock(rows)
                }
                // T-492: a line of its own, at the right on wide screens (two columns are full down to the last row)
                if (Design.narrow) footer(Modifier.fillMaxWidth())
                else Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { footer(Modifier) }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))) {
                SettingsBack(Modifier.focusRequester(backFocus)) { go(-1) }
                // T-440: page title below the hub title size, to leave room for the settings; harden: one line with an ellipsis for long titles
                Text(CATS[page].title, color = Color.White, fontSize = spx(30), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // T-077: Down at the last control goes to the Back arrow (no wrap, no page jump); the page only moves when a control is cut off
            val fm = LocalFocusManager.current
            // T-085: some remotes send a held key as separate presses without a repeat count, so a Down within 350 ms of
            // the previous one counts as a repeat too
            var lastDownAt by remember { mutableLongStateOf(0L) }
            Column(
                Modifier.onKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) {
                        val now = android.os.SystemClock.uptimeMillis()
                        val repeat = e.nativeKeyEvent.repeatCount > 0 || now - lastDownAt < 350L
                        lastDownAt = now
                        // Holding Down stops at the last control; a new press (after releasing the key) goes on to the Back arrow
                        if (!fm.moveFocus(FocusDirection.Down) && !repeat) runCatching { backFocus.requestFocus() }
                        true
                    } else false
                }.fillMaxWidth().padding(vertical = dpx(6)),   // Layout: no second frame around the rows (the rows carry their own surface)
                verticalArrangement = Arrangement.spacedBy(SettingsDensityLogic.DENSE.pageGap.dp)
            ) {
            CompositionLocalProvider(LocalDenseSettings provides true) {
            when (page) {
                0 -> GeneralPage(ctx)
                1 -> RegionPage(ctx)
                5 -> PlayerPage(ctx)
                6 -> AudioPage(ctx)
                7 -> FilterPage(ctx)
                8 -> LivePage(ctx)
                9 -> PlaylistPage(ctx, onAdd, reload) { go(7) }
                10 -> ProfilesPage(ctx) { go(-1) }
                SettingsNav.API_KEYS -> ApiKeysPage(ctx)
                12 -> ParentalPage(ctx) { go(-1) }
                13 -> StoragePage(ctx) { go(SettingsNav.DOWNLOADS) }
                14 -> DiagPage(ctx)
                15 -> ListImportPage(ctx)
                16 -> BoomerPage(ctx) { go(-1) }
                SettingsNav.SPORT -> SportSettingsPage(ctx)
                19 -> AboutPage(ctx) { go(SettingsNav.UPDATES) }
                SettingsNav.DOWNLOADS -> DownloadsSettings(ctx)
                SettingsNav.UPDATES -> UpdatePage(ctx)
                SettingsNav.RESET_ALL -> ResetAllPage(ctx)
                SettingsNav.RESET_ALL + 1 -> DonateSection(ctx)
                SettingsNav.DISCOVER -> DiscoverSettingsPage(ctx)
                SettingsNav.BACKUP -> BackupPage(ctx)
                SettingsNav.HELP -> HelpPage(ctx)
            }
            // Every settings tab ends with a way back to the defaults. It resets only the settings of the tab that is open.
            if (SettingsResetLogic.hasReset(page)) {
                SectionTitle("Zurücksetzen")
                SettingBox {
                    Hint("Setzt nur die Einstellungen dieser Seite auf die Standardwerte zurück. Alle anderen Seiten bleiben unverändert. Um alles auf einmal zurückzusetzen, nutze Einstellungen > Alles zurücksetzen.")
                    ConfirmPill("Diese Seite zurücksetzen") {
                        SettingsReset.page(ctx, page)
                        settingsToast(ctx, "Diese Seite wurde zurückgesetzt.")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            }
            }
        }
    }
    }
}

/**
 * Settings tile: neutral dark surface with a hairline and an accent icon (no coloured gradient per area).
 * Focus is the deep accent colour with light text, as on all other tiles (DESIGN.md 3).
 */
@Composable
private fun SettingsCard(cat: Cat, idx: Int, modifier: Modifier, danger: Boolean = false, note: String? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "sc")
    val shape = RoundedCornerShape(DS.RadiusKey)
    // Key look (T-388): solid tile, focus = the deep accent colour with light text
    val focus = focusColors()
    val ink = if (f) focus.text else Color.White
    // Polish: a destructive tile keeps the red outline at rest (as the confirm buttons), so it is not taken for a normal setting
    // T-440: icon and name on the first line, the explanation below over the full width, never cut off; the row gives the height
    FocusInkScope(f) {
        Column(
            modifier.focusZoom { s }.keyClip(shape) { f }
                .background(keySurface(f)).focusOutline(f, shape)
                .border(DS.Line, if (f) focus.line else if (danger) DS.Error else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .clickable(onClick = onClick)
                .heightIn(min = touchMin())
                .padding(horizontal = dpx(14), vertical = dpx(8)),
            verticalArrangement = Arrangement.spacedBy(dpx(2))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                AppIcon(cat.icon, if (f) ink else if (danger) DS.Error else AccentMark, size = dpx(24))
                Text(cat.title, color = ink, fontSize = spx(18), fontWeight = FontWeight.Bold)
            }
            // T-492: a note (a found update) replaces the description: a dot and text in the accent colour
            if (note == null) Text(cat.sub, color = if (f) ink.copy(alpha = 0.85f) else Tok.TextMid, fontSize = spx(15))
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
                Box(Modifier.size(dpx(9)).clip(CircleShape).background(if (f) ink else AccentMark))
                Text(raw = true, text = note, color = if (f) ink else Accent2, fontSize = spx(15), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** The X at the right end of the search field (T-475): empties the search. */
@Composable
private fun SearchClear(modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val spoken = Lang.tr("Alles löschen")
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Box(
            modifier.size(touchHeight(36.dp)).clip(shape).background(focusFill(f, Color.Transparent)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }.semantics { contentDescription = spoken }.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { AppIcon(AIcon.Close, if (f) focusColors().text else Color.White, size = 18.dp) }
    }
}

/** Heading of one column of the overview, smaller than the section titles of a page (T-440). */
@Composable
private fun GroupTitle(text: String) {
    Text(text, color = Color.White, fontSize = spx(22), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Back button of the sub pages: round button like in the header. */
@Composable
private fun SettingsBack(modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Box(
            modifier.size(touchHeight(dpx(44))).clip(shape)
                .background(focusFill(f, Surf2)).focusOutline(f, shape)
                .keyEdge()
                .border(DS.Line, if (f) focus.line else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { AppIcon(AIcon.Left, if (f) focus.text else Color.White, size = touchIcon(dpx(24))) }
    }
}

/**
 * T-224j (P4): a row of long pills. On phone and tablet it wraps onto the next line instead of cutting the last pill off;
 * on TV it is the single `Row` it always was. Only for rows whose children do not use `RowScope` (no `weight`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PillRow(verticalAlignment: Alignment.Vertical = Alignment.Top, content: @Composable () -> Unit) {
    KeyGroup { group ->
        if (SettingsTouchLogic.wrapPillRows(isTouch())) {
            FlowRow(group, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        } else {
            Row(group, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = verticalAlignment) { content() }
        }
    }
}

@Composable
internal fun Hint(text: String) {
    // Typeset: hint text is 15 sp (DS.TextHint), as B-108 requires outside the player; it was 14 sp (DS.TextSmall)
    val m = settingsMetrics()
    Text(text, color = Muted, fontSize = DS.TextHint, lineHeight = m.hintLine.sp, modifier = Modifier.widthIn(max = m.hintMaxWidth.dp))
}

@Composable
internal fun SectionTitle(text: String) {
    // Typeset: section heads use the section size (26 sp, as the home section headers), was 22 sp
    val m = settingsMetrics()
    val size = if (LocalDenseSettings.current) m.section.sp else spx(m.section)
    Text(text, color = Color.White, fontSize = size, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = m.sectionTop.dp))
}

/** Choice chip with optional color dots. The chosen entry carries a check mark and a light border. */
@Composable
internal fun ChoiceChip(label: String, selected: Boolean, dots: List<Color> = emptyList(), modifier: Modifier = Modifier, onFocus: ((Boolean) -> Unit)? = null, check: Boolean = true, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.05f) else 1f, focusTween(), label = "chip")
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: chips are rectangles
    // Focus like all buttons. Selected (without focus): accent line, accent text and check mark.
    val chosen = selected && check
    FocusInkScope(f) {
        Row(
            // Polish: 48 dp touch height (Android minimum), was 46 dp
            modifier.focusZoom { sc }.height(touchHeight(settingsMetrics().chipHeight.dp)).clip(shape)
                .background(focusFill(f, Surf2)).focusOutline(f, shape)
                .keyEdge()
                .border(DS.Line, if (f) focus.line else if (selected) AccentMark else Color.Transparent, shape)
                .onFocusChanged { if (f != it.isFocused) { f = it.isFocused; onFocus?.invoke(it.isFocused) } }
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dots.forEach { Box(Modifier.size(18.dp).clip(CircleShape).background(it).border(1.dp, if (f) focus.text.copy(alpha = .3f) else DS.Overlay3, CircleShape)) }
            Text(label, color = if (f) focus.text else if (selected) Accent2 else Color.White, fontSize = DS.TextBody, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            if (chosen) AppIcon(AIcon.Check, if (f) focus.text else Accent2, size = 18.dp)
        }
    }
}

/** Switch row as in standard apps: title, explanation and an on/off switch. OK toggles. */
@Composable
internal fun ToggleRow(title: String, desc: String?, checked: Boolean, more: String? = null, onChange: (Boolean) -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: switch rows are rectangles
    // T-123 (DESIGN.md 4): focus = filled row, the deep accent colour with light text
    val bgC by animateColorAsState(focusFill(f, Surf), focusTween(), label = "toggleBg")
    val m = settingsMetrics()
    FocusInkScope(f) {
        Row(
            Modifier.fillMaxWidth().widthIn(max = m.rowMaxWidth.dp).clip(shape)
                .background(bgC)
                .focusOutline(f, shape)
                .border(DS.Line, if (f) focus.line else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable { onChange(!checked) }
                .heightIn(min = touchMin())
                .padding(horizontal = 18.dp, vertical = m.togglePadV.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, color = if (f) focus.text else Color.White, fontSize = m.rowTitle.sp, fontWeight = FontWeight.SemiBold)
                if (desc != null) RowHelp(desc, f)
                if (more != null) RowHelp(more, f)
            }
            QuickSwitchMark(checked, f)
            // T-396: as wide as the longer of the two words (a fixed width broke "Увімк." in two), so the switch does not move
            Box(Modifier.widthIn(min = 30.dp)) {
                Text(if (checked) "Aus" else "An", color = Color.Transparent, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
                Text(if (checked) "An" else "Aus", color = if (f) focus.text else if (checked) Accent2 else Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Explanation inside a setting row (T-475): readable at rest and on every focus style. */
@Composable
private fun RowHelp(text: String, focused: Boolean) {
    Text(text, color = if (focused) focusColors().text.copy(alpha = 0.9f) else Muted, fontSize = 15.sp, lineHeight = 17.sp)
}

/**
 * Dangerous action with confirmation: the first press asks, the second executes (the question expires after 4 s).
 * [danger] (default) shows the action with a red outline at rest; pass false for actions that remove nothing.
 */
@Composable
internal fun ConfirmPill(label: String, danger: Boolean = true, modifier: Modifier = Modifier, onConfirm: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { kotlinx.coroutines.delay(4000); armed = false } }
    // T-227: [modifier] lets a list put a focus target on the button (FocusRemove)
    PillButton(if (armed) "Wirklich? OK zum Bestätigen" else label, modifier, light = armed, danger = danger) {
        if (armed) { armed = false; onConfirm() } else armed = true
    }
}

internal fun appVersion(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"

/** Selection row in the same style as ToggleRow: title left, current value right, explanation below in the same box; OK opens the list. */
@Composable
internal fun SelectRow(label: String, value: String, options: List<String>, selected: Int, active: Boolean = false, help: List<String> = emptyList(), onPick: (Int) -> Unit) {
    var f by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: select rows are rectangles
    val bgC by animateColorAsState(focusFill(f, Surf), focusTween(), label = "selectBg")
    val m = settingsMetrics()
    Box {
        FocusInkScope(f) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = m.rowMaxWidth.dp).clip(shape)
                    .background(bgC)
                    .focusOutline(f, shape)
                    .border(DS.Line, if (f) focus.line else Color.Transparent, shape)
                    .onFocusChanged { f = it.isFocused }
                    .clickable { open = true }
                    .heightIn(min = touchMin())
                    .padding(horizontal = 18.dp, vertical = m.selectPadV.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(label, color = if (f) focus.text else Color.White, fontSize = m.rowTitle.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(value, color = if (f) focus.text else Accent2, fontSize = m.rowTitle.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 380.dp))
                    AppIcon(AIcon.Caret, if (f) focus.text else Muted, size = 18.dp)
                }
                help.forEach { RowHelp(it, f) }
            }
        }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
}

/** T-715: a row that opens a window: name on the left, what is set below it (both already translated). */
@Composable
internal fun KeyMapRow(name: String, value: String, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    val m = settingsMetrics()
    FocusInkScope(f) {
        Row(
            Modifier.fillMaxWidth().widthIn(max = m.rowMaxWidth.dp).clip(shape).background(focusFill(f, Surf)).focusOutline(f, shape)
                .border(DS.Line, if (f) focus.line else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick).heightIn(min = touchMin())
                .padding(horizontal = 18.dp, vertical = m.selectPadV.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(raw = true, text = name, color = if (f) focus.text else Color.White, fontSize = m.rowTitle.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.widthIn(min = 120.dp))
            Text(raw = true, text = value, color = if (f) focus.text else Accent2, fontSize = m.rowTitle.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            AppIcon(AIcon.Right, if (f) focus.text else Muted, size = 18.dp)
        }
    }
}

@Composable
private fun RegionPage(ctx: Context) {
    val langOpts = listOf("Automatisch (Gerät)") + I18nCore.NATIVE
    // S14-12: the chosen language, also while its dictionary is still read (General.lang follows after that)
    var chosenLang by remember(General.lang) { mutableStateOf(General.langChosen) }
    val li = if (chosenLang.isBlank()) 0 else I18nCore.CODES.indexOf(chosenLang) + 1
    SectionTitle("Sprache")
    SelectRow("Sprache der App", if (li == 0) "Automatisch (Gerät)" else I18nCore.NATIVE[li - 1], langOpts, li, help = listOf("Alle Menüs und Hinweise erscheinen in dieser Sprache. Beschreibungen, Besetzung und Titel-Infos kommen von TMDB und werden in derselben Sprache geladen, sobald du einen Titel öffnest. Namen von Sendern, Filmen und Kategorien stammen von deinem Anbieter und bleiben unverändert.")) {
        General.setLang(ctx, if (it == 0) "" else I18nCore.CODES[it - 1])
        chosenLang = General.langChosen
    }
    SectionTitle("Uhrzeit")
    val fmts = listOf("Automatisch (Gerät)", "24 Stunden (14:30)", "12 Stunden (2:30 PM)")
    SelectRow("Zeitformat", fmts[General.timeFmt], fmts, General.timeFmt) { General.setTimeFmt(ctx, it) }
    val zoneOpts = SettingsLogic.ZONES.map { if (it.id.isEmpty()) "Systemzeit (Gerät: " + java.util.TimeZone.getDefault().id + ")" else it.label }
    val zi = SettingsLogic.ZONES.indexOfFirst { it.id == General.tzId }.coerceAtLeast(0)
    SelectRow("Zeitzone", zoneOpts[zi], zoneOpts, zi, help = listOf("Uhrzeit jetzt: " + hhmm(System.currentTimeMillis() / 1000), "Gilt für alle Uhrzeiten, zum Beispiel im TV-Guide und in der Live-TV-Infoleiste. „Systemzeit“ nutzt die Einstellung deines Geräts. Zeigt die App Uhrzeiten falsch an, steht dein Fernseher vermutlich auf UTC; wähle dann hier deine Zeitzone.")) { General.setTz(ctx, SettingsLogic.ZONES[it].id) }
}

@Composable
private fun ParentalPage(ctx: Context, onExit: () -> Unit) {
    // Steps of the PIN entry: 0 = none, 1 = unlock, 2 = new PIN, 3 = confirm new PIN, 4 = old PIN when removing
    var step by remember { mutableIntStateOf(if (Parental.pinSet && !Parental.unlocked) 1 else 0) }
    var first by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { Parental.unlocked = false } }
    // Counting via regex over all titles: in the background, not while drawing
    val src = PlaylistStore.channels
    val hideNow = Parental.hideAdult
    val hiddenCount by produceState(0, Parental.version, src, hideNow, PlaylistStore.dbKey, ChannelData.version) {
        value = if (hideNow) 0 else withContext(Dispatchers.IO) { adultCount(ctx, src) }
    }
    when (step) {
        1 -> PinPad("PIN eingeben", "Die Jugendschutz-Einstellungen sind mit einer PIN geschützt.", err,
            {
                if (Parental.verify(ctx, it)) { Parental.unlocked = true; err = null; step = 0 }
                else err = Parental.pinError()
            },
            { onExit() })
        2 -> PinPad("Neue PIN festlegen", "Wähle eine 4-stellige PIN.", err, { first = it; err = null; step = 3 }, { step = 0 })
        3 -> PinPad("PIN bestätigen", "Gib die PIN noch einmal ein.", err,
            { if (it == first) { Parental.setPin(ctx, it); Parental.unlocked = true; err = null; step = 0 } else { err = "Die PINs stimmen nicht überein"; step = 2 } },
            { step = 0 })
        5 -> PinPad("Aktuelle PIN eingeben", "Zum Ändern die bisherige PIN eingeben.", err,
            { if (Parental.verify(ctx, it)) { err = null; step = 2 } else err = Parental.pinError() },
            { err = null; step = 0 })
        // Removing the PIN asks for the current PIN again, so it is protected like changing it
        4 -> PinPad("PIN eingeben", "Die Jugendschutz-Einstellungen sind mit einer PIN geschützt.", err,
            {
                if (Parental.verify(ctx, it)) { Parental.clearPin(ctx); err = null; step = 0 }
                else err = Parental.pinError()
            },
            { err = null; step = 0 })
        else -> {
            // What the switch does now is part of its box (T-475)
            ToggleRow(
                "Inhalte für Erwachsene ausblenden",
                "Blendet Kategorien und Titel mit Begriffen wie XXX, Adult oder 18+ in der ganzen App aus: Startseite, Suche, Listen und Live-TV.",
                Parental.hideAdult,
                more = when {
                    Parental.hideAdult -> "Der Schutz ist aktiv."
                    hiddenCount > 0 -> "$hiddenCount Einträge in deiner Playlist würden ausgeblendet."
                    else -> "Kein Erwachsenen-Inhalt erkannt."
                }
            ) { Parental.setHide(ctx, it) }
            // Only adult content off the home pages; Live TV, categories and search keep it
            if (!Parental.hideAdult) ToggleRow(
                "Erwachsenen-Inhalte nie auf den Startseiten",
                "Zeigt Titel und Sender für Erwachsene nie in den Reihen der Startseiten (Start, Filme, Serien), auch nicht unter „Zuletzt geschaut“ oder „Weiter schauen“. In Live TV, in den Kategorien und in der Suche bleiben sie erreichbar.",
                Parental.homeHide
            ) { Parental.setHomeHide(ctx, it) }
            ChannelDataRow(ctx)   // T-712
            PrivateCatsSection(ctx)
            SectionTitle("PIN")
            SettingBox {
                Text(if (Parental.pinSet) "PIN ist gesetzt" else "Keine PIN gesetzt", color = if (Parental.pinSet) Accent2 else Muted, fontSize = 16.sp)
                Hint("Mit einer PIN lässt sich der Schutz nur nach Eingabe der PIN ändern. Die Erkennung arbeitet mit Stichwörtern in Kategorie- und Titelnamen und ist kein vollständiger Filter. Beim Zurücksetzen aller Einstellungen bleibt die PIN erhalten.")
                KeyGroup { group ->
                    Row(group, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // #82: changing an existing PIN asks for the current PIN first (step 5), like removing it
                        PillButton(if (Parental.pinSet) "PIN ändern" else "PIN festlegen", light = !Parental.pinSet) { err = null; step = if (Parental.pinSet) 5 else 2 }
                        if (Parental.pinSet) PillButton("PIN entfernen") { err = null; step = 4 }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralPage(ctx: Context) {
    var tick by remember { mutableIntStateOf(0) }
    SettingsTabs(SettingsTabLogic.GENERAL, "general") { tab ->
    if (tab == 0) {
    ToggleRow(
        "Beim Einschalten des Geräts öffnen",
        "IPVIO Stream startet automatisch, sobald der Fernseher oder die Box hochgefahren ist.",
        General.autoStart
    ) { on ->
        General.setAutoStart(ctx, on)
        if (on && !canStartFromBoot(ctx)) openOverlaySettings(ctx)
    }
    val granted = rememberBootPermission(ctx, tick to General.autoStart)
    if (General.autoStart) {
        SettingBox {
            IconLabel(
                if (granted) AIcon.Check else AIcon.Warning,
                if (granted) "Berechtigung erteilt" else "Berechtigung „Über anderen Apps einblenden“ fehlt",
                if (granted) DS.Success else DS.Warning, 15.sp, iconSize = 16.dp, maxLines = 2
            )
            PillRow {
                if (!granted) SmallPill("Einstellung öffnen") { openOverlaySettings(ctx) }
                if (!granted) SmallPill("Anleitung") { AutoStartGuide.open = true }
                SmallPill("Prüfen") { tick++; reportOverlayState(ctx) }
            }
            Hint("Ab Android 10 erlaubt das System den Autostart nur mit dieser Berechtigung. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren den Autostart trotzdem; das kann die App nicht ändern.")
        }
    }
    val tabs = listOf("Start", "Filme", "Serien", "Live TV", "Suche")
    val shown = SettingsLogic.resolveStartTab(General.startTab, AppSettings.menuOrder.toList(), AppSettings.menuHidden.toList())
    SelectRow("Startseite", tabs[shown], tabs, shown, help = listOf("Diese Seite öffnet sich beim Start der App. Versteckte Menüpunkte sind nicht wählbar.")) { General.setStartTab(ctx, it) }
    // #210: a fixed start channel instead of the last one. Both belong to this switch, so their text is in its box (T-475)
    // S14-11: also looked up again when the list was not there yet or is another one
    val startList = PlaylistStore.channels
    val chosen = remember(General.startChannel, System.identityHashCode(startList)) { startList.firstOrNull { it.id == General.startChannel } }
    ToggleRow(
        "Letzten Sender beim Start abspielen", "Wenn du zuletzt Live TV gesehen hast, läuft dieser Sender direkt nach dem Start.", General.resumeLive,
        more = if (chosen == null) SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.START_CHANNEL_TV) else null
    ) { General.setResumeLive(ctx, it) }
    val offStartChannel = rememberStepOff(FocusDirection.Up, FocusDirection.Down)
    if (chosen != null) SettingBox {
        Hint(Lang.tr("Startsender: {0}").replace("{0}", chosen.title) + ". " + Lang.tr("Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast."))
        PillButton("Startsender entfernen") { offStartChannel(); General.setStartChannel(ctx, "") }
    }
    ToggleRow("Letzten Film / letzte Serie beim Start fortsetzen", "Wenn du zuletzt einen Film oder eine Serie gesehen hast, läuft sie nach dem Start an der gemerkten Stelle weiter (bei einer fertigen Folge mit der nächsten).", General.resumeVod) { General.setResumeVod(ctx, it) }
    // T-361: only where there is a TV home screen that shows it
    if (remember { WatchNext.supported(ctx) }) ToggleRow("Weiterschauen auf dem TV-Startbildschirm", "Angefangene Filme und Serien des aktiven Profils erscheinen auf dem Startbildschirm von Android TV und Google TV. Auswählen setzt an der gemerkten Stelle fort.", General.watchNext) { General.setWatchNext(ctx, it) }
    // T-383: the Discover picks as the recommendations row of the TV home screen
    if (remember { PreviewRow.supported(ctx) }) ToggleRow("Empfehlungen auf dem TV-Startbildschirm", "Vorschläge aus Discover erscheinen auf der Empfehlungsseite des TV-Startbildschirms. Benötigt Discover und einen TMDB-Schlüssel. Auswählen öffnet die Detailseite.", General.recommendRow) { General.setRecommendRow(ctx, it); PreviewRow.publish(ctx) }
    ToggleRow("Filme und Serien direkt zu den Kategorien", "„Filme“ und „Serien“ im Menü öffnen sofort die Kategorien statt der Startseite des Bereichs. Zurück führt zur Startseite des Bereichs.", General.vodCats) { General.setVodCats(ctx, it) }
    }
    if (tab == 1) {
    ToggleRow("Tastatur des Geräts in der Suche", "Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.", AppSettings.systemKeyboard) { AppSettings.setSystemKeyboard(ctx, it) }
    ToggleRow("Beenden bestätigen", "Auf der Startseite muss „Zurück“ zweimal gedrückt werden, damit die App nicht aus Versehen schließt.", General.confirmExit) { General.setConfirmExit(ctx, it) }
    // #95: the device's screensaver or sleep timer is blocked while the app is open (window flag, see ScreenAwake)
    ToggleRow("Bildschirm beim Stöbern wach halten", "An: Der Fernseher geht nicht in den Bildschirmschoner oder Ruhezustand, solange die App offen ist. Aus: nur während der Wiedergabe.", General.keepAwakeBrowse) { General.setKeepAwakeBrowse(ctx, it) }
    // T-070: device performance (Automatic / Weak device / Strong device), see DevicePerfLogic
    val perfNames = listOf("Automatisch", "Schwaches Gerät", "Starkes Gerät")
    SelectRow("Geräteleistung", perfNames[DevicePerf.mode], perfNames, DevicePerf.mode, help = listOf("Automatisch: bei wenig Arbeitsspeicher die schlichte Fassung, sonst alles. Schwaches Gerät: immer schlicht, ohne Animationen, Hintergrundbild und Vorschau, mit kleineren Bildern. Starkes Gerät: alles an, auch bei wenig Arbeitsspeicher.")) {
        // T-097: picking "Weak device" by hand also switches Movies/Series to the lighter grid view (can be switched back there)
        val was = DevicePerf.mode
        DevicePerf.set(ctx, it)
        if (DevicePerfLogic.switchesToGrid(was, it)) { BrowsePrefs.init(ctx); BrowsePrefs.set(ctx, false) }
    }
    // Phone/tablet: landscape (the UI is built for the TV)
    if (MobilePrefs.isMobile(ctx)) {
        val act = generateSequence<Context>(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()
        ToggleRow("Auf dem Handy im Querformat", "Die App ist für den Fernseher gebaut und wirkt quer am besten. Aus: dreht mit dem Gerät. Im Player: Tippen zeigt die Steuerung, Doppeltippen links/rechts spult, in der Mitte Pause.", MobilePrefs.landscape) {
            if (act != null) MobilePrefs.set(act, it)
        }
    }
    }
    // T-656: all trailer switches on a tab of their own
    if (tab == 2) {
    ToggleRow("Trailer automatisch abspielen", "Auf der Detailseite startet der Trailer nach 2 Sekunden hinter dem Titel, solange die Knöpfe oben ausgewählt sind. Ohne TMDB-Schlüssel nur bei Xtream-Playlists, deren Anbieter einen YouTube-Trailer mitliefert.", General.trailerPreview) { General.setTrailerPreview(ctx, it) }
    ToggleRow("Trailer auf der Startseite", "Auf der Startseite startet der Trailer des ausgewählten Titels nach 2 Sekunden hinter dem großen Bild. Ohne TMDB-Schlüssel nur bei Xtream-Playlists, deren Anbieter einen YouTube-Trailer mitliefert.", General.trailerHome) { General.setTrailerHome(ctx, it) }
    }
    if (tab == 3) {
    DnsSection(ctx)
    VpnSection(ctx)
    }
    if (tab == 4) RemoteKeysSection(ctx)   // T-715
    }
}

@Composable
private fun StoragePage(ctx: Context, openDownloads: () -> Unit) {
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    // Sizes and deleting run in the background: the metadata folder can contain tens of thousands of files
    var sizes by remember { mutableStateOf(List(General.AREAS.size) { 0L }) }
    LaunchedEffect(tick) { sizes = withContext(Dispatchers.IO) { General.AREAS.map { General.areaSize(ctx, it) } } }
    // T-376: the "Backup" tab moved to its own tile (Settings > System > Backup)
    SettingsTabs(listOf("Zwischenspeicher", "Verlauf"), "storage") { tab ->
    if (tab == 0) {
    Hint("Geleerte Daten lädt die App bei Bedarf neu. Titel-Infos und Bilder erscheinen danach kurz später. Der Playlist-Zwischenspeicher macht den Start schnell; ohne ihn wartet die App auf den Download.")
    General.AREAS.forEachIndexed { i, a ->
        Row(
            Modifier.fillMaxWidth().widthIn(max = settingsMetrics().rowMaxWidth.dp).settingsPanel().padding(horizontal = 18.dp, vertical = settingsMetrics().togglePadV.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(a.name + "  ·  " + SettingsLogic.fmtBytes(sizes[i]), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(a.note, color = Muted, fontSize = 15.sp)
            }
            ConfirmPill("Leeren") { scope.launch { withContext(Dispatchers.IO) { General.clearArea(ctx, a) }; tick++ } }
        }
    }
    Text("Gesamt: " + SettingsLogic.fmtBytes(sizes.sum()), color = Accent2, fontSize = 15.sp)
    }
    if (tab == 1) {
    // T-720
    ToggleRow("Inkognito-Modus", "Solange er an ist, merkt sich die App nichts: kein Verlauf, kein „Weiterschauen“, keine Gesehen-Markierung, keine Suchbegriffe. Er endet, wenn du ihn ausschaltest oder die App beendest.", Incognito.on) { Incognito.set(it) }
    SettingBox {
        Hint("Meine Liste und Favoriten bleiben immer erhalten.")
        PillRow {
            ConfirmPill("Suchverlauf löschen") { AppSettings.clearSearch(ctx) }
            ConfirmPill("Zuletzt geschaut löschen") { General.clearHistory(ctx) }
            ConfirmPill("Weiterschauen löschen") { General.clearResume(ctx) }
        }
    }
    }
    }
    // T-492: downloads have their own page; one row leads there
    ListButton(Lang.tr("Downloads"), Modifier.fillMaxWidth().widthIn(max = settingsMetrics().rowMaxWidth.dp), onClick = openDownloads)
}

@Composable
private fun PlayerPage(ctx: Context) {
    SettingsTabs(SettingsTabLogic.PLAYER, "player") { tab ->
    if (tab == 0) {
    val steps = listOf(5, 10, 15, 30, 60)
    val hides = listOf(3, 4, 5, 6, 8, 10, 15)
    SelectRow("Sprung links/rechts", "${AppSettings.seekStep} s", steps.map { "$it s" }, steps.indexOf(AppSettings.seekStep).coerceAtLeast(0)) {
        AppSettings.setPlayer(ctx, AppSettings.skipIntro, AppSettings.showInfo, steps[it])
    }
    val asp = General.ASPECT_NAMES
    SelectRow("Standard-Bildformat", asp[General.defaultAspect], asp, General.defaultAspect) { General.setAspect(ctx, it) }
    SelectRow("Steuerleiste ausblenden nach", "${AppSettings.hideSec} s", hides.map { "$it s" }, hides.indexOf(AppSettings.hideSec).coerceAtLeast(0)) {
        AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, hides[it], AppSettings.showEndTime, AppSettings.autoSkipIntro)
    }
    ToggleRow("Stream-Info am Start", "Zeigt kurz Auflösung, Ton und Format beim Abspielen von Filmen und Serien.", AppSettings.showInfo) {
        AppSettings.setPlayer(ctx, AppSettings.skipIntro, it, AppSettings.seekStep)
    }
    ToggleRow("Endzeit anzeigen", "Zeigt, um wie viel Uhr der Film voraussichtlich endet.", AppSettings.showEndTime) {
        AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, AppSettings.hideSec, it, AppSettings.autoSkipIntro)
    }
    }
    if (tab == 1) {
    Hint("Intro-Zeiten stammen aus der Community-Datenbank TheIntroDB und gibt es nicht für jede Serie. Die Stream-Info erscheint nur bei Filmen und Serien.")
    ToggleRow("Intro überspringen anbieten", "Zeigt bei Serien einen Knopf „Intro überspringen“, wenn Intro-Zeiten bekannt sind.", AppSettings.skipIntro) {
        AppSettings.setPlayer(ctx, it, AppSettings.showInfo, AppSettings.seekStep)
    }
    ToggleRow("Intro automatisch überspringen", "Überspringt bekannte Intros ohne Rückfrage.", AppSettings.autoSkipIntro) {
        AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, AppSettings.hideSec, AppSettings.showEndTime, it)
    }
    ToggleRow("Nächste Folge automatisch", "Startet die nächste Folge nach dem Abspann von selbst.", AppSettings.autoNext) {
        AppSettings.setPlayerExtra(ctx, it, AppSettings.hideSec, AppSettings.showEndTime, AppSettings.autoSkipIntro)
    }
    if (AppSettings.autoNext) ToggleRow("Nach drei Folgen nachfragen", "Laufen drei Folgen nacheinander, ohne dass du eine Taste drückst, fragt der Player vor der nächsten, ob du noch schaust.", AppSettings.stillWatching) {
        AppSettings.setStillWatching(ctx, it)
    }
    ToggleRow("Nächste Folge vorab laden", "Lädt die nächste Folge kurz vor dem Ende, sobald die laufende vollständig geladen ist. Dann startet sie fast ohne Wartezeit. Nicht bei Portal-Zugängen (Stalker).", AppSettings.preloadNext) {
        AppSettings.setPreloadNext(ctx, it)
    }
    ToggleRow("Abspann automatisch überspringen", "Startet die nächste Folge, sobald der Abspann beginnt. Geht nur, wenn für die Serie Abspann-Zeiten bekannt sind (TheIntroDB); sonst bleibt es beim Hinweis in den letzten 30 Sekunden.", AppSettings.autoSkipOutro) {
        AppSettings.setAutoOutro(ctx, it)
    }
    }
    if (tab == 2) {
    if (AppSettings.clockOn) { Text("Vorschau", color = Muted, fontSize = 15.sp); ClockSample() }
    ToggleRow(
        "Uhrzeit im Bild", "Zeigt die aktuelle Uhrzeit beim Abspielen in einer Ecke (nicht, solange die Steuerleiste offen ist).", AppSettings.clockOn,
        more = if (AppSettings.clockOn) "Die Uhr folgt der Zeitzone und dem 12/24-Stunden-Format aus den Einstellungen. Im Player geht es auch über Einstellungen > Uhrzeit." else null
    ) {
        AppSettings.setClock(ctx, it, AppSettings.clockPos, AppSettings.clockOpacity, AppSettings.clockSize)
    }
    if (AppSettings.clockOn) {
        val poss = listOf("Oben rechts", "Oben links", "Unten rechts", "Unten links")
        SelectRow("Uhrzeit: Ort", poss[AppSettings.clockPos], poss, AppSettings.clockPos) {
            AppSettings.setClock(ctx, true, it, AppSettings.clockOpacity, AppSettings.clockSize)
        }
        val ops = listOf(20, 30, 40, 50, 60, 70, 80, 90, 100)
        SelectRow("Uhrzeit: Schrift-Deckkraft", "${AppSettings.clockOpacity} %", ops.map { "$it %" }, ops.indexOf(AppSettings.clockOpacity).let { if (it < 0) 5 else it }) {
            AppSettings.setClock(ctx, true, AppSettings.clockPos, ops[it], AppSettings.clockSize)
        }
        val sizes = listOf("Klein", "Mittel", "Groß")
        SelectRow("Uhrzeit: Größe", sizes[AppSettings.clockSize], sizes, AppSettings.clockSize) {
            AppSettings.setClock(ctx, true, AppSettings.clockPos, AppSettings.clockOpacity, it)
        }
        ToggleRow("Uhrzeit: Hintergrund", "Dunkler Kasten hinter der Uhr. Aus = nur die Zahlen.", AppSettings.clockBg) {
            AppSettings.setClockBg(ctx, it, AppSettings.clockBgOpacity)
        }
        if (AppSettings.clockBg) {
            val bops = listOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 100)
            SelectRow("Uhrzeit: Hintergrund-Deckkraft", "${AppSettings.clockBgOpacity} %", bops.map { "$it %" }, bops.indexOf(AppSettings.clockBgOpacity).let { if (it < 0) 3 else it }) {
                AppSettings.setClockBg(ctx, true, bops[it])
            }
        }
    }
    ToggleRow("Endzeit im Bild", "Zeigt, um wie viel Uhr der Film endet, beim Abspielen in einer Ecke (nicht, solange die Steuerleiste offen ist). Eigene Einstellungen, unabhängig von der Uhr.", AppSettings.endOverlayOn) {
        AppSettings.setEndOverlay(ctx, it, AppSettings.endOverlayPos, AppSettings.endOverlayOpacity, AppSettings.endOverlaySize)
    }
    if (AppSettings.endOverlayOn) {
        val poss = listOf("Oben rechts", "Oben links", "Unten rechts", "Unten links")
        SelectRow("Endzeit: Ort", poss[AppSettings.endOverlayPos], poss, AppSettings.endOverlayPos) {
            AppSettings.setEndOverlay(ctx, true, it, AppSettings.endOverlayOpacity, AppSettings.endOverlaySize)
        }
        val ops = listOf(20, 30, 40, 50, 60, 70, 80, 90, 100)
        SelectRow("Endzeit: Schrift-Deckkraft", "${AppSettings.endOverlayOpacity} %", ops.map { "$it %" }, ops.indexOf(AppSettings.endOverlayOpacity).let { if (it < 0) 5 else it }) {
            AppSettings.setEndOverlay(ctx, true, AppSettings.endOverlayPos, ops[it], AppSettings.endOverlaySize)
        }
        val sizes = listOf("Klein", "Mittel", "Groß")
        SelectRow("Endzeit: Größe", sizes[AppSettings.endOverlaySize], sizes, AppSettings.endOverlaySize) {
            AppSettings.setEndOverlay(ctx, true, AppSettings.endOverlayPos, AppSettings.endOverlayOpacity, it)
        }
        ToggleRow("Endzeit: Hintergrund", "Dunkler Kasten hinter der Endzeit. Aus = nur die Zahlen.", AppSettings.endOverlayBg) {
            AppSettings.setEndOverlayBg(ctx, it, AppSettings.endOverlayBgOpacity)
        }
        if (AppSettings.endOverlayBg) {
            val bops = listOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 100)
            SelectRow("Endzeit: Hintergrund-Deckkraft", "${AppSettings.endOverlayBgOpacity} %", bops.map { "$it %" }, bops.indexOf(AppSettings.endOverlayBgOpacity).let { if (it < 0) 3 else it }) {
                AppSettings.setEndOverlayBg(ctx, true, bops[it])
            }
        }
        ToggleRow("Endzeit: Text „Endet um“", "Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.", AppSettings.endOverlayLabel) {
            AppSettings.setEndOverlayLabel(ctx, it)
        }
    }
    }
    if (tab == 3) {
    val bufNames = listOf("Automatisch", "Normal", "Groß", "Sehr groß")
    SelectRow("Puffer (bei langsamem Internet)", bufNames[AppSettings.bufferMode], bufNames, AppSettings.bufferMode, help = listOf("Ein größerer Puffer lädt mehr Film im Voraus und verhindert Ruckeln bei schwacher Leitung; dafür dauert der Start etwas länger und es wird mehr Speicher gebraucht. „Automatisch“ beginnt normal und vergrößert den Puffer von selbst, wenn es mehrfach ruckelt (aktuell Stufe ${AppSettings.bufferLearned}). Gilt ab dem nächsten gestarteten Titel.")) { AppSettings.setBufferMode(ctx, it) }
    // T-222: playback tuning (new keys in ipvio_playback; the defaults keep the old behaviour)
    PlaybackPrefs.init(ctx)
    // T-719 (#586): off by default; on a device without the memory for it the text says so
    ToggleRow(
        "Größeres Vorauslesen für Filme (Beta)",
        if (ReadAhead.supported(ctx)) "Lädt Filme und Folgen weiter im Voraus in den Arbeitsspeicher, bis zu 128 MB zusätzlich. Das kann Aussetzer überbrücken, wenn Leitung oder Anbieter kurz langsam sind. Ist die Leitung dauerhaft zu langsam, hilft es nicht. Nicht für Live TV und Archiv. Gilt ab dem nächsten gestarteten Titel."
        else "Auf diesem Gerät ohne Wirkung: Dafür braucht es mindestens Android 8.1 und mehr als 3 GB Arbeitsspeicher.",
        PlaybackPrefs.readAhead
    ) { PlaybackPrefs.setReadAhead(ctx, it) }
    val retryNames = listOf("Weniger – schneller aufgeben", "Normal", "Mehr – länger versuchen")
    SelectRow("Automatische Neuversuche", retryNames[PlaybackPrefs.retryLevel], retryNames, PlaybackPrefs.retryLevel, help = listOf("Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.")) { PlaybackPrefs.setRetryLevel(ctx, it) }
    ToggleRow("Live-Vorschau auf der Startseite", "Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.", PlaybackPrefs.homePreview) {
        PlaybackPrefs.setHomePreview(ctx, it)
    }
    // T-379f: Off / Only seamless are the old switch (autoFps off / on); Always is the new key fps_always (counts only with autoFps on)
    val fpsNames = listOf("Aus", "Nur nahtlos", "Immer (kurz schwarzes Bild)")
    val fpsMode = FrameRateModeLogic.choice(FrameRateModeLogic.mode(AppSettings.autoFps, PlaybackPrefs.fpsAlways))
    SelectRow("Bildrate anpassen", fpsNames[fpsMode], fpsNames, fpsMode, help = listOf("Passt die Bildwiederholrate des Fernsehers an den Film an (z. B. 24 Bilder), wenn der Fernseher das ohne Bildaussetzer kann. Bei Fire TV zusätzlich in den Geräteeinstellungen „Originale Bildrate anpassen“ prüfen.", "„Nur nahtlos“ wechselt nur, wenn der Fernseher ohne Bildaussetzer umschalten kann (wie bisher). „Immer“ stellt den Fernseher auch dann auf die Bildrate des Titels ein, wenn er dabei kurz schwarz wird; das beseitigt Ruckeln bei Sendern mit 25 oder 50 Bildern auf einem 60-Hz-Fernseher. Mit Android 6 bis 11 wird dafür ein Anzeigemodus gewählt und beim Schließen des Players zurückgesetzt. Gilt ab dem nächsten gestarteten Titel.")) {
        val (auto, always) = FrameRateModeLogic.fromChoice(it)
        AppSettings.setAutoFps(ctx, auto)
        PlaybackPrefs.setFpsAlways(ctx, always)
    }
    }
    if (tab == 4) {
    DualPrefs.init(ctx)
    Hint("Gilt für Bild-in-Bild. Deine Auswahl wird gespeichert.")
    SelectRow("Anordnung", DualPrefs.ARRANGE_NAMES[DualPrefs.split], DualPrefs.ARRANGE_NAMES, DualPrefs.split) { DualPrefs.set(ctx, split = it) }
    SelectRow("Fenstergröße", DualPrefs.SIZE_NAMES[DualPrefs.size], DualPrefs.SIZE_NAMES, DualPrefs.size) { DualPrefs.set(ctx, size = it) }
    SelectRow("Position", DualPrefs.CORNER_NAMES[DualPrefs.corner], DualPrefs.CORNER_NAMES, DualPrefs.corner) { DualPrefs.set(ctx, corner = it) }
    }
    if (tab == 5) {
    SourceSettingsSection(ctx)
    DeadLinksSection(ctx)
    }
    }
}

/** Diagnostics report as label and value pairs (T-055). The TV page and the phone page both show it. */
internal fun diagReportLines(ctx: Context): List<Pair<String, String>> {
    val cfg = ctx.resources.configuration
    val items = PlaylistStore.channels
    // T-108: database mode: the playlist's real counts (memory holds only the window)
    val real = if (PlaylistStore.dbKey != null) PlaylistStore.shownUrl?.let { PlaylistStore.typeCounts(ctx, it) } else null
    val counts = real?.let { Triple(it.live, it.movies, it.series) }
        ?: Triple(items.count { it.kind == Kind.LIVE }, items.count { it.kind == Kind.MOVIE }, items.count { it.kind == Kind.SERIES })
    val version = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
    val dens = ctx.resources.displayMetrics.density
    val err = Diag.lastError?.let { it + "  (" + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(Diag.lastErrorAt)) + ")" } ?: "keiner seit dem Start"
    return listOf(
        "Version" to version,
        "Installiert" to runCatching { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime)) }.getOrDefault("?"),
        "Sprache" to (Lang.code() + " · Index " + Lang.index),
        "Bildschirm" to "${cfg.screenWidthDp} × ${cfg.screenHeightDp} dp · Dichte ${"%.2f".format(java.util.Locale.US, dens)}",
        "Playlist" to (PlaylistStore.lists.getOrNull(PlaylistStore.active)?.name ?: "keine"),
        "Inhalte" to "${counts.first} Sender · ${counts.second} Filme · ${counts.third} Serien",
        "Ladezustand" to (if (PlaylistStore.loading) "lädt …" else PlaylistStore.error ?: "bereit"),
        "Programm (EPG)" to "${Xmltv.status} · ${Xmltv.channelCount} Sender",
        "Titelindex" to (CatalogIndex.state?.let { CatalogIndexLogic.line(it.read, it.all, it.titles, it.leftMs, it.paused, it.complete, Lang::tr) } ?: "–"),
        "Metadaten" to (if (MetaRepo.enabled()) (if (Classifier.running) "lädt ${Classifier.progress}/${Classifier.total}" else "aktiv") else "kein TMDB-Schlüssel"),
        "Arbeitsspeicher" to (Mem.totalMb(ctx).toString() + " MB · " + listOf("wenig", "mittel", "viel")[Mem.tier(ctx)]),
        "Letzter Fehler" to err,
        "Fehler seit Start" to Diag.errorCount.toString(),
        "Fehlerübersicht" to Diag.errorSummary(),   // T-379g
        "Wiedergaben" to PlaybackSummary.summaryText(),   // T-379d
        "Player-Einstellungen" to PlaybackSummary.settingsText(ctx),
        "Log" to Diag.history.joinToString("\n") { DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it.first)) + "  " + it.second },
        "Bildschirm wach" to (if (ScreenAwake.isOn) Lang.tr("an") + " (" + ScreenAwake.reasons + ")" else Lang.tr("aus")) +
            ScreenAwake.history.joinToString("") {
                "\n" + DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it.first)) + "  " +
                    AwakeReportLogic.line(it.second, Lang.tr("an"), Lang.tr("aus"))
            },
        "Weiterschauen" to (ResumeLog.also { it.init(ctx) }.lines.take(12).joinToString("\n") { ResumeLog.display(it) }.ifBlank { "noch nichts gemerkt" }),
        "Letzter Absturz" to (CrashLog.last(ctx)?.let { it.first + "  (" + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it.second)) + ")" } ?: "keiner")
    )
}

@Composable
private fun DiagPage(ctx: Context) {
    val lines = diagReportLines(ctx)
    val shown = lines.filter { it.first != "Log" || it.second.isNotEmpty() }
    // T-079: the report to the phone; T-134: the address opens the report page itself (PhoneImportLogic.DIAG_PATH)
    var serving by remember { mutableStateOf(false) }
    val ip = remember { PhoneImport.localIp() }
    val server = remember { PhoneImport { }.apply { crash = { phoneDiagReport(ctx) } } }
    DisposableEffect(Unit) { onDispose { server.stop() } }
    SettingBox {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Bericht kopieren") {
                val text = shown.joinToString("\n") { it.first + ": " + it.second }
                runCatching {
                    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("IPVIO Diagnose", text))
                }
            }
            if (!serving) PillButton("Am Handy öffnen", light = true, icon = AIcon.Phone) { serving = server.start() }
            else PillButton("Am Handy beenden", light = true) { server.stop(); serving = false }
        }
        Hint("Der Bericht enthält keine Adressen, Benutzernamen oder Passwörter. „Bericht kopieren“ legt ihn nur in die Zwischenablage des Fernsehers. Zum Schicken am Handy nutze „Am Handy öffnen“.")
    }
    // T-102: no "Reload playlist" here any more (the same button is in Settings > Playlists); a running load still shows here
    PlaylistLoadInline()   // T-100
    if (serving) {
        // C16: info notice = accent stripe on the left, no surface
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(dpx(4)).fillMaxHeight().clip(RoundedCornerShape(DS.RadiusBadge)).background(AccentMark))
            Column(
                Modifier.padding(start = dpx(18)),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ip == null) Text("Das Gerät ist nicht mit einem WLAN verbunden.", color = DS.Warning, fontSize = 16.sp)
                else {
                    Text("Am Handy (im selben WLAN) öffnen:", color = Muted, fontSize = 15.sp)
                    val addr = "http://$ip:${server.port}" + PhoneImportLogic.DIAG_PATH   // T-134: was /transfer (404 on this server)
                    Text(addr, color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    QrWithLabel(addr)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Code", color = Muted, fontSize = 16.sp)
                        Text(server.code, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    }
                    Text("Auf dem Handy: „Letzten Absturzbericht anzeigen“ öffnen. Dort steht der ganze Bericht als Text und lässt sich markieren und kopieren.", color = Muted, fontSize = 15.sp)
                }
            }
        }
    }
    // T-079: the whole report is one focus stop. Up and Down scroll it; at the top or the bottom the focus leaves the box.
    // Before, every line was a focus stop, so the remote needed many presses to get to the end.
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var logFocused by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth().height(RestTouchLogic.logBoxHeightDp(isTouch()).dp)
            .clip(RoundedCornerShape(DS.RadiusCard))
            .background(Color.White.copy(alpha = 0.05f))
            .border(DS.PictureFocusBorder, if (logFocused) DS.FocusFill else Color.Transparent, RoundedCornerShape(DS.RadiusCard))
            .padding(16.dp)
            .onFocusChanged { logFocused = it.isFocused }
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || (e.key != Key.DirectionDown && e.key != Key.DirectionUp)) return@onPreviewKeyEvent false
                val down = e.key == Key.DirectionDown
                if (down && scroll.value >= scroll.maxValue) false
                else if (!down && scroll.value <= 0) false
                else { scope.launch { scroll.animateScrollBy(if (down) 160f else -160f) }; true }
            }
            .verticalScroll(scroll)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            shown.forEach { (k, v) ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(k, color = Muted, fontSize = 16.sp, modifier = Modifier.width(170.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        v.split("\n").forEach { line -> Text(line, color = Color.White, fontSize = 16.sp, modifier = Modifier.widthIn(max = 640.dp)) }
                    }
                }
            }
        }
    }
}

/** Text for the phone page (T-055): the last crash report if there is one, then the whole diagnostics report. */
internal fun phoneDiagReport(ctx: Context): String {
    // Labels in the language of the TV (T-055); values are the device's own texts
    val crash = ImportFiles.crashText(ctx)?.takeIf { it.isNotBlank() }?.let { Lang.tr("Letzter Absturz") + "\n" + it + "\n\n" } ?: ""
    return crash + diagReportLines(ctx).filter { it.first != "Log" || it.second.isNotEmpty() }.joinToString("\n") { Lang.tr(it.first) + ": " + it.second }
}

@Composable
private fun AudioPage(ctx: Context) {
    SettingsTabs(SettingsTabLogic.AUDIO, "audio") { tab ->
    if (tab == 0) {
    AudioTrackSection(ctx)
    AudioLevelSettingsSection(ctx)
    }
    if (tab == 1) SubtitleTrackSection(ctx)
    if (tab == 2) {
    // Round 14: subtitle style with live preview. Highlighting shows the effect immediately in the picture above, OK adopts it.
    var pSize by remember { mutableStateOf<Int?>(null) }
    var pColor by remember { mutableStateOf<Int?>(null) }
    var pBg by remember { mutableStateOf<Int?>(null) }
    var pEdge by remember { mutableStateOf<Int?>(null) }
    SubtitlePreview(pSize ?: AppSettings.subSize, pColor ?: AppSettings.subColor, pBg ?: AppSettings.subBg, pEdge ?: AppSettings.subEdge)
    fun setSub(size: Int = AppSettings.subSize, color: Int = AppSettings.subColor, bg: Int = AppSettings.subBg, edge: Int = AppSettings.subEdge) =
        AppSettings.setSub(ctx, size, color, bg, edge)
    SubChoiceRow("Größe", SubStyle.SIZES.map { it.first }, AppSettings.subSize, { i -> pSize = i }) { setSub(size = it) }
    SubChoiceRow("Farbe", SubStyle.COLORS.map { it.first }, AppSettings.subColor, { i -> pColor = i }) { setSub(color = it) }
    SubChoiceRow("Hintergrund", SubStyle.BGS.map { it.first }, AppSettings.subBg, { i -> pBg = i }) { setSub(bg = it) }
    SubChoiceRow("Rand", SubStyle.EDGES, AppSettings.subEdge, { i -> pEdge = i }, help = "Rand: „Schatten“ legt einen weichen dunklen Schatten unter die Schrift, „Kontur“ zeichnet einen schwarzen Rand rundherum (besser lesbar auf hellem Bild), „Kein“ lässt die Schrift pur.") { setSub(edge = it) }
    }
    }
}

/** A box with the name and the choice fields of one subtitle setting; [onProbe] gets the highlighted entry (null = none highlighted). */
@Composable
private fun SubChoiceRow(title: String, names: List<String>, selected: Int, onProbe: (Int?) -> Unit, help: String? = null, onPick: (Int) -> Unit) {
    SettingBox {
        Text(title, color = Color.White, fontSize = settingsMetrics().rowTitle.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            names.forEachIndexed { i, n ->
                ChoiceChip(n, selected == i, onFocus = { on -> if (on) onProbe(i) else onProbe(null) }) { onPick(i) }
            }
        }
        if (help != null) Hint(help)
    }
}

/** Small "TV picture" with a subtitle line in the chosen style. */
@Composable
private fun SubtitlePreview(size: Int, color: Int, bg: Int, edge: Int) {
    val shape = RoundedCornerShape(DS.RadiusCard)
    Box(
        Modifier.fillMaxWidth().height(170.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF8FA3B8), Color(0xFF3B4A5C), Color(0xFFB89B72))))
            .border(DS.Line, DS.Hairline, shape),
        contentAlignment = Alignment.BottomCenter
    ) {
        AppIcon(AIcon.Play, Color.White.copy(alpha = 0.2f), Modifier.align(Alignment.Center), 46.dp)
        // Shadow = dark soft shadow to the lower right; outline = black rim all around (drawn as offset copies), so both look different
        val shadow = if (edge == 1) androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(4f, 4f), 6f) else null
        val txt = "So sehen deine Untertitel aus"
        val fs = (20 * SubStyle.SIZES[size.coerceIn(0, SubStyle.SIZES.lastIndex)].second).sp
        Box(
            Modifier.padding(bottom = 16.dp).background(Color(SubStyle.BGS[bg.coerceIn(0, SubStyle.BGS.lastIndex)].second.toInt()))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (edge == 2) for ((dx, dy) in OUTLINE_OFFSETS) Text(txt, color = Color.Black, fontSize = fs, modifier = Modifier.offset(dx.dp, dy.dp))
            Text(
                txt, color = Color(SubStyle.COLORS[color.coerceIn(0, SubStyle.COLORS.lastIndex)].second.toInt()), fontSize = fs,
                style = androidx.compose.ui.text.TextStyle(shadow = shadow)
            )
        }
    }
}

private val OUTLINE_OFFSETS = listOf(-1.5f to 0f, 1.5f to 0f, 0f to -1.5f, 0f to 1.5f, 1f to 1f, -1f to -1f, 1f to -1f, -1f to 1f)

@Composable
private fun FilterPage(ctx: Context) {
    // Switches of the "groups" and "categories" tabs only change a draft; it is saved once with "Apply" (or when leaving
    // the page), so the playlist is not filtered again after every single tick. The draft survives a change of tab.
    IgnoredGroups.init(ctx)
    val ver = IgnoredGroups.version
    val base = remember(ver) { IgnoredGroups.snapshot() }
    var draft by remember(base) { mutableStateOf(base) }
    val d = IgnoreDraft(draft, draft != base, { draft = it }, { IgnoredGroups.applyDraft(ctx, draft - base, base - draft) }, { draft = base })
    val latest by rememberUpdatedState(base to draft)
    DisposableEffect(Unit) {
        onDispose { val (b, dr) = latest; IgnoredGroups.applyDraft(ctx, dr - b, b - dr) }
    }
    // One place for everything that filters the playlist. The tabs, from the biggest cut to the smallest:
    SettingsTabs(listOf("Sprachen der Inhalte", "Gruppen ignorieren", "Kategorien ein- und ausblenden", "Automatische Genres", SmartCatTexts.TAB, TITLE_TAB), "filter") { tab ->
        when (tab) {
            0 -> {
                // Polish: the hints of this page were English in a German screen; now German like the rest of the app
                Hint("1. Was überhaupt geladen wird: Sprachen, die du ausschaltest, werden nicht aus der Playlist gelesen. Das spart Arbeitsspeicher und macht große Playlists schneller. Eine Änderung lädt die Playlist neu.")
                LanguageFilterSection(ctx)
            }
            1 -> {
                Hint("2. Ganze Bündel auf einmal ausblenden, nach der Kennung deines Anbieters (zum Beispiel jede Kategorie, die mit „TR |“ beginnt). Wirkt sofort, ohne Neuladen.")
                IgnoredGroupsSection(d)
            }
            2 -> {
                Hint("3. Einzelne Kategorien ausblenden oder nach einem Namen suchen und alle Treffer auf einmal umschalten. Wirkt sofort, ohne Neuladen. Gruppen und Kategorien nutzen dieselbe Ausblendliste, was du in einem der beiden Tabs ausblendest, summiert sich.")
                CategoryFilterSection(d)
            }
            3 -> GenresFilterBlock(ctx)
            4 -> SmartCatSettingsBlock(ctx)   // T-276d
            else -> TitleCleanBlock(ctx)   // T-652
        }
    }
}

private const val TITLE_TAB = "Titel bereinigen"

/** T-652: hide provider prefixes in front of titles, with own prefixes for what the app does not recognise. */
@Composable
private fun TitleCleanBlock(ctx: Context) {
    ToggleRow("Präfixe vor Titeln ausblenden", "Blendet Kürzel wie „DE |“, „NF -“ oder „DE-DV -“ vor Namen von Filmen, Serien und Sendern aus. Nur die Anzeige ändert sich: Favoriten, Verlauf und Suche bleiben, wie sie sind. Im Player steht weiter der volle Name.", AppSettings.hidePrefixes) {
        AppSettings.setHidePrefixes(ctx, it)
    }
    if (AppSettings.hidePrefixes) SettingBox {
        Hint("Erkennt die App ein Präfix nicht, trag es hier ein. Mehrere mit Komma trennen.")
        Field(AppSettings.ownPrefixes, { AppSettings.setOwnPrefixes(ctx, it) }, "Eigene Präfixe, z. B. VIP |, TOP -", phone = PhoneKeyboardLogic.Mode.SHARED)
    }
}

/** Automatic genres (TMDB), as a tab of the filter page. */
@Composable
private fun GenresFilterBlock(ctx: Context) {
    ToggleRow(
        "Automatische Genres", "Aus = Kategorien deines Anbieters (Standard). Umschalten geht auch direkt in der Ansicht „Kategorien“.", AppSettings.ipvioFilter,
        more = "Automatische Genres sortieren Titel nach Genre (Anime = Animation aus Japan). Beim ersten Mal dauert das einige Minuten, danach ist alles gespeichert. Aus = die Kategorien deines Anbieters in der Reihenfolge deines Anbieters. In der Ansicht „Kategorien“ kannst du jederzeit zwischen beiden wechseln."
    ) { AppSettings.set(ctx, it) }
    val all = PlaylistStore.channels
    // T-108 (E19): database mode: the whole playlist, not the window in memory
    val vod = remember(all) { PlaylistStore.dbVodTotal ?: all.count { it.kind != Kind.LIVE } }
    if (!Classifier.supported(vod)) Hint("Deine Bibliothek ist für automatische Genres zu groß (über 60.000 Filme und Serien). Es werden die Kategorien deines Anbieters verwendet. Blende unter „Playlists“ > „Sprachen der Inhalte“ Sprachen aus, die du nicht brauchst – dann passt es wieder.")
    if (!MetaRepo.enabled()) Text("Automatische Genres brauchen einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).", color = DS.Error, fontSize = 15.sp)
    if (Classifier.running) Text("${Classifier.phase} werden geladen … ${Classifier.progress} / ${Classifier.total}", color = Accent2, fontSize = 15.sp)
}

/**
 * S14-02: [read] on the database of the shown playlist, for movies and series in the database mode (memory holds only a part
 * of them). Null = count the list in memory: not that mode, live channels, a kind the content mode leaves out, or the
 * database not readable. Background thread only.
 */
private fun <T> fromDatabase(c: Context, raw: List<Item>, kind: Kind, read: (Catalog) -> T): T? {
    if (kind == Kind.LIVE || raw.none { it.kind == kind }) return null
    val cat = PlaylistStore.catalog(c) ?: return null
    return try {
        read(cat)
    } catch (e: Exception) {
        Diag.note("Filter page: database not read (" + e.javaClass.simpleName + ")")
        null
    }
}

/** The titles of [kind] (one category, or all) in the shown languages, read from the database in portions. */
private fun eachDbTitle(cat: Catalog, kind: Kind, category: Int?, each: (Item) -> Unit) {
    val rows = BrowseDbLogic.withoutLids(cat.browseIds(kind, category), cat.lidsOf(cat.hiddenLangs(PlaylistStore.hiddenNow)))
    var from = 0
    while (from < rows.size) {
        val to = minOf(from + CatalogLogic.MAX_ARGS, rows.size)
        cat.cardsByRow(LongArray(to - from) { rows.rowid[from + it].toLong() }).values.forEach(each)
        from = to
    }
}

/** Titles the parental control would hide. In the database mode movies and series are counted in the whole playlist. */
private fun adultCount(c: Context, src: List<Item>): Int {
    var n = 0
    val fromDb = HashSet<Kind>()
    val shown = PlaylistStore.shownFilter()
    for (k in listOf(Kind.MOVIE, Kind.SERIES)) {
        val found = fromDatabase(c, src, k) { cat ->
            var x = 0
            eachDbTitle(cat, k, null) { if (shown(it) && ParentalLogic.isAdult(it.group, it.title)) x++ }
            x
        } ?: continue
        n += found
        fromDb.add(k)
    }
    return n + src.count { it.kind !in fromDb && ParentalLogic.isAdult(it) }
}

/** Unsaved "ignore" switches of the filter page, shared by both sections. */
private class IgnoreDraft(
    val keys: Set<String>,
    val pending: Boolean,
    val onEdit: (Set<String>) -> Unit,
    val onApply: () -> Unit,
    val onDiscard: () -> Unit,
)

@Composable
private fun IgnoreDraftBar(d: IgnoreDraft) {
    val stepOff = rememberStepOff()
    if (!d.pending) return
    KeyGroup { group ->
        Row(group, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Übernehmen", light = true, icon = AIcon.Check) { stepOff(); d.onApply() }
            PillButton("Verwerfen") { stepOff(); d.onDiscard() }
            Text(Lang.tr("Ignoriert") + ": " + d.keys.size, color = Muted, fontSize = 15.sp, raw = true)
        }
    }
}

/**
 * Categories of movies, series and Live TV (Wishbox): hide single categories, or switch all off and only the wanted ones
 * back on (as in TiviMate). Uses the "ignore" store, so hidden categories disappear everywhere without reloading.
 * Each type is collapsed at first: a playlist can have hundreds of categories.
 */
@Composable
private fun CategoryFilterSection(d: IgnoreDraft) {
    val app = LocalContext.current.applicationContext
    // Keyed on the unfiltered list: switching categories must not start a new count over the whole playlist
    val rawAll = PlaylistStore.unfilteredChannels()
    val groups by produceState<Map<Kind, List<Pair<String, Int>>>>(emptyMap(), rawAll, PlaylistStore.langCounts, PlaylistStore.dbKey) {
        value = withContext(Dispatchers.IO) {
            val raw = PlaylistStore.unfilteredChannels()
            val out = LinkedHashMap<Kind, List<Pair<String, Int>>>()
            for (k in listOf(Kind.MOVIE, Kind.SERIES, Kind.LIVE)) {
                out[k] = fromDatabase(app, raw, k) { cat ->
                    FilterCountLogic.byName(cat.categories(k).map { it.name to cat.count(it, PlaylistStore.hiddenNow) })
                } ?: FilterCountLogic.byName(raw.mapNotNull { if (it.kind == k) it.group to 1 else null })
            }
            out
        }
    }
    if (groups.values.all { it.isEmpty() }) return
    Hint("Blende einzelne Kategorien aus oder schalte alle aus und nur die gewünschten wieder ein. Ausgeblendete Kategorien verschwinden sofort überall, ohne die Playlist neu zu laden.")
    IgnoreDraftBar(d)
    val names = mapOf(Kind.MOVIE to "Filme", Kind.SERIES to "Serien", Kind.LIVE to "Live-TV")
    // Search over all types (Wishbox), e.g. "EU | DE": switch all hits at once instead of hundreds of single ticks.
    // Like every switch here it only changes the draft, so nothing is filtered again until "Apply".
    var query by remember { mutableStateOf("") }
    BackHandler(enabled = query.isNotEmpty()) { query = "" }
    Field(query, { query = it }, "Kategorien suchen, z. B. EU | DE", phone = PhoneKeyboardLogic.Mode.SHARED)
    val hits = remember(groups, query) {
        val m = GroupSearch.matcher(query)
        if (m == null) null else groups.mapValues { (_, l) -> l.filter { m(it.first) } }
    }
    if (hits != null) { CategorySearchHits(hits, names, d); return }
    var open by remember { mutableStateOf<Kind?>(null) }
    val draft = rememberUpdatedState(d)
    // S14-03: a kind can have more than a thousand categories: its rows are made a portion per frame, not all at once
    var rows by remember(open) { mutableIntStateOf(CATEGORY_ROW_PORTION) }
    val openSize = open?.let { groups[it]?.size } ?: 0
    LaunchedEffect(open, openSize) {
        while (rows < openSize) { withFrameNanos { }; rows += CATEGORY_ROW_PORTION }
    }
    for ((kind, list) in groups) {
        if (list.isEmpty()) continue
        val keys = remember(list) { list.map { IgnoredGroups.groupKey(kind, it.first) } }
        val off = remember(keys, d.keys) { keys.count { it in d.keys } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton(
                Lang.tr(names.getValue(kind)) + ": " + (list.size - off) + " / " + list.size,
                icon = if (open == kind) AIcon.Up else AIcon.Down, raw = true
            ) { open = if (open == kind) null else kind }
            if (open == kind) {
                PillButton("Alle aus") { d.onEdit(d.keys + keys) }
                PillButton("Alle an") { d.onEdit(d.keys - keys.toSet()) }
            }
        }
        if (open == kind) for (x in 0 until minOf(rows, list.size)) {
            val (g, n) = list[x]
            val row = IgnoredGroups.groupKey(kind, g)
            key(row) { CategoryRow(g, n.toString() + " " + Lang.tr("Titel"), row !in d.keys, row, draft) }
        }
    }
}

/**
 * S14-06: for a button that is gone after its action: moves the cursor to a neighbour first ([first], else [second]), or
 * it would fall to the sidebar. Call it before the action. Nothing with touch (no cursor there).
 */
@Composable
private fun rememberStepOff(first: FocusDirection = FocusDirection.Down, second: FocusDirection = FocusDirection.Up): () -> Unit {
    val fm = LocalFocusManager.current
    val touch = isTouch()
    return remember(fm, touch, first, second) { { if (!touch) fm.moveAway(first, second) } }
}

/** Category rows made per frame when a kind is opened. */
private const val CATEGORY_ROW_PORTION = 40

/**
 * S14-03: one category switch. All its values stay the same when another row is switched, so an OK only composes this row
 * again; the draft is read when the key is pressed.
 */
@Composable
private fun CategoryRow(title: String, note: String, on: Boolean, draftKey: String, draft: State<IgnoreDraft>) {
    ToggleRow(title, note, on) { now -> val d = draft.value; d.onEdit(if (now) d.keys - draftKey else d.keys + draftKey) }
}

/** Rows shown for a category search; the bulk buttons still act on every hit. */
private const val MAX_SEARCH_ROWS = 200

/** Hits of the category search, grouped by type, with buttons that switch all hits in the draft at once. */
@Composable
private fun CategorySearchHits(hits: Map<Kind, List<Pair<String, Int>>>, names: Map<Kind, String>, d: IgnoreDraft) {
    val keys = remember(hits) { hits.flatMap { (kind, l) -> l.map { IgnoredGroups.groupKey(kind, it.first) } } }
    if (keys.isEmpty()) { Hint("Keine Kategorie gefunden."); return }
    val off = remember(keys, d.keys) { keys.count { it in d.keys } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Alle Treffer aus") { d.onEdit(d.keys + keys) }
        PillButton("Alle Treffer ein") { d.onEdit(d.keys - keys.toSet()) }
        Text(Lang.tr("Gefundene Kategorien") + ": " + keys.size + " · " + Lang.tr("Ignoriert") + ": " + off, color = Muted, fontSize = 15.sp, raw = true)
    }
    val draft = rememberUpdatedState(d)
    var shown = 0
    for ((kind, list) in hits) {
        if (list.isEmpty() || shown >= MAX_SEARCH_ROWS) continue
        SectionTitle(names.getValue(kind))
        for ((g, n) in list) {
            if (shown >= MAX_SEARCH_ROWS) break
            shown++
            val row = IgnoredGroups.groupKey(kind, g)
            key(row) { CategoryRow(g, n.toString() + " " + Lang.tr("Titel"), row !in d.keys, row, draft) }
        }
    }
    if (keys.size > shown) Hint("Es werden nicht alle Treffer angezeigt. Grenze die Suche genauer ein – „Alle Treffer“ gilt trotzdem für alle.")
}

/**
 * "Ignore": bundle titles by the provider's tag ("TR", "EN", "AR" …) and switch whole bundles on or off.
 * Switched-off bundles disappear everywhere, the playlist does not have to be reloaded for that. Complements the language filter.
 */
@Composable
private fun IgnoredGroupsSection(d: IgnoreDraft) {
    val app = LocalContext.current.applicationContext
    // Counting over the whole (unfiltered) list in the background, keyed on that list (not on the filtered one)
    val rawAll = PlaylistStore.unfilteredChannels()
    val stats by produceState<Map<Kind, List<Pair<String, Int>>>>(emptyMap(), rawAll, PlaylistStore.langCounts, PlaylistStore.dbKey) {
        value = withContext(Dispatchers.IO) {
            val raw = PlaylistStore.unfilteredChannels()
            val out = LinkedHashMap<Kind, List<Pair<String, Int>>>()
            for (k in listOf(Kind.MOVIE, Kind.SERIES, Kind.LIVE)) {
                val m = fromDatabase(app, raw, k) { cat ->
                    FilterCountLogic.bundles(cat.categories(k), { it.name }, { cat.count(it, PlaylistStore.hiddenNow) }, IgnoredGroups::tagIn) { g, put ->
                        eachDbTitle(cat, k, g.id) { put(it.title) }
                    }
                } ?: HashMap<String, Int>().also { m -> for (i in raw) if (i.kind == k) { val t = IgnoredGroups.tagOf(i); m[t] = (m[t] ?: 0) + 1 } }
                out[k] = FilterCountLogic.ranked(m)
            }
            out
        }
    }
    Hint("Titel und Sender sind nach der Kennung deines Anbieters gebündelt (z. B. „TR |“, „[EN]“, „AR:“). Schalte Bündel aus, die du nicht brauchst: Sie verschwinden sofort überall, ohne die Playlist neu zu laden. Ausgeschaltet heißt ignoriert. Hilft dort, wo der Sprachfilter eine Kennung nicht erkennt.")
    if (stats.isEmpty() || stats.values.all { it.isEmpty() }) { Hint("Noch keine Playlist geladen."); return }
    IgnoreDraftBar(d)
    val offAllOn = rememberStepOff()
    if (d.keys.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Alle wieder einschalten", icon = AIcon.Check) { offAllOn(); d.onEdit(emptySet()) }
            if (!d.pending) Text(Lang.tr("Ignoriert") + ": " + d.keys.size, color = Muted, fontSize = 15.sp, raw = true)
        }
    }
    val names = mapOf(Kind.MOVIE to "Filme", Kind.SERIES to "Serien", Kind.LIVE to "Live-TV")
    for ((kind, list) in stats) {
        if (list.isEmpty()) continue
        SectionTitle(names.getValue(kind))
        for ((tag, n) in list) {
            val key = IgnoredGroups.bundleKey(kind, tag)
            ToggleRow(
                if (tag.isEmpty()) "Ohne Kennung" else tag,
                n.toString() + " Titel",
                key !in d.keys
            ) { on -> d.onEdit(if (on) d.keys - key else d.keys + key) }
        }
    }
}

/**
 * Language filter: languages of the playlist with counts. Selection first as a draft (tick several languages on/off),
 * loading happens only with "Apply" – otherwise a new parse would start after every tick.
 */
@Composable
private fun LanguageFilterSection(ctx: Context) {
    val counts = PlaylistStore.langCounts
    val list = remember(counts) {
        counts.entries.sortedWith(compareBy<Map.Entry<String, Int>>({ it.key == LangTagLogic.UNKNOWN }, { -it.value })).map { it.key to it.value }
    }
    val hidden = LangFilter.hidden
    var draft by remember(hidden) { mutableStateOf(hidden) }
    var warn by remember { mutableStateOf(false) }
    var big by remember { mutableStateOf(false) }
    val changed = draft != hidden
    fun edit(h: Set<String>) { draft = h; warn = false }
    val stepOff = rememberStepOff()
    fun apply() {
        // Never hide everything: the playlist would be empty and you could hardly get back
        if (list.isNotEmpty() && list.all { it.first in draft }) { warn = true; big = false; return }
        warn = false
        // Very large selection: allowed, but with a notice (if memory gets too tight, the old selection stays active)
        big = !PlaylistStore.fits(draft)
        stepOff()   // S14-06: the bar goes with the applied choice
        LangFilter.setAndApply(ctx, draft)
    }
    Hint("Blende Sprachen aus, die du nicht brauchst – sie verschwinden dann überall: Startseite, Filme, Serien, Live-TV und Suche. Erkannt wird die Kennzeichnung deines Anbieters (z. B. „DE |“, „[TR]“, „GERMAN“). Das ist bei IPTV-Anbietern die Sprache der Tonspur, nicht das Herkunftsland des Films.")
    if (list.isEmpty()) { Hint("Noch keine Playlist geladen."); return }
    Hint("Ausgeblendete Sprachen werden gar nicht erst geladen. Das spart viel Arbeitsspeicher und macht große Playlists schneller.")
    if (PlaylistStore.loading) {
        val t = PlaylistStore.totalBytes
        val pct = if (t > 0) "  " + (PlaylistStore.bytesRead * 100 / t).coerceIn(0, 100) + " %" else ""
        Text(Lang.tr("Sprachauswahl wird angewendet …") + pct, color = Accent2, fontSize = 15.sp, raw = true)
    } else if (PlaylistStore.error == PlaylistStore.MSG_TOO_BIG) Text(PlaylistStore.MSG_TOO_BIG, color = DS.Error, fontSize = 15.sp)
    if (big) Text("Diese Auswahl ist sehr groß für dieses Gerät – das Laden kann lange dauern.", color = DS.Warning, fontSize = 15.sp)
    val mine = Lang.code()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Nur meine Sprache") { edit(list.map { it.first }.filter { it != mine && it != LangTagLogic.UNKNOWN }.toSet()) }
        PillButton("Alle an") { edit(emptySet()) }
        PillButton("Alle aus") { edit(list.map { it.first }.toSet()) }
    }
    @Composable
    fun ApplyRow() {
        if (warn) Text("Mindestens eine Sprache muss sichtbar bleiben.", color = DS.Error, fontSize = 15.sp)
        KeyGroup { group ->
            if (changed) Row(group, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Übernehmen und laden", light = true, icon = AIcon.Check) { apply() }
                PillButton("Verwerfen") { stepOff(); edit(hidden) }
                val n = list.count { it.first !in draft }
                Text("$n von ${list.size} Sprachen gewählt", color = Muted, fontSize = 15.sp)
            }
        }
    }
    ApplyRow()
    for ((code, n) in list) {
        ToggleRow(
            if (code == LangTagLogic.UNKNOWN) "Ohne Kennung" else LangTagLogic.name(code),
            n.toString() + " Titel",
            code !in draft
        ) { edit(if (code in draft) draft - code else draft + code) }
    }
    // After a long list: Apply also at the bottom so you do not have to scroll back
    if (list.size > 4) ApplyRow()
}

@Composable
private fun LivePage(ctx: Context) {
    var url by remember { mutableStateOf(Xmltv.customUrl(ctx)) }
    remember { Xmltv.loadSettings(ctx) }   // T-153
    val all = PlaylistStore.channels
    val chCount = Xmltv.channelCount
    val counts by produceState(0 to 0, all, chCount) {
        value = withContext(Dispatchers.Default) { val live = all.filter { it.kind == Kind.LIVE }; live.size to live.count { Epg.supported(it) } }
    }
    val xtream = counts.second
    SettingsTabs(SettingsTabLogic.LIVE, "live") { tab ->
    if (tab == 0) {
    SectionTitle("TV-Programm (EPG)")
    Text("Programm bei $xtream von ${counts.first} Sendern möglich", color = Muted, fontSize = 15.sp)
    // T-630: without an address the status is a warning, with the next step
    val noAddress = GuideSetupLogic.addressMissing(Xmltv.status)
    Text("XMLTV: ${Xmltv.status}", color = if (noAddress) DS.Warning else Accent2, fontSize = 15.sp)
    if (noAddress) Text("Trage unten eine EPG-Adresse ein.", color = Muted, fontSize = 15.sp)
    ToggleRow(
        "Vorschau im TV-Guide", "OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.", LiveSettings.guidePreview,
        more = if (DevicePerf.reduceVisuals) "Auf diesem Gerät aus, damit die App flüssig läuft. Ändern: Einstellungen > Allgemein > Geräteleistung." else null
    ) { LiveSettings.setGuidePreview(ctx, it) }
    SettingBox {
        Hint("Die App sucht die Programmdaten automatisch (Xtream-Schnittstelle oder XMLTV-Adresse aus der Playlist). Wenn dein Anbieter eine eigene XMLTV-Adresse nennt, trage sie hier ein.")
        Field(url, { url = it }, "https://…/xmltv.php?username=…&password=…")
        Hint("Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.")
        KeyGroup { group ->
            Row(group, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Speichern & laden", light = true) {
                    Xmltv.setCustom(ctx, url)
                    Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
                }
                // T-093: a reload by hand always downloads the guide again (the stored copy is skipped)
                PillButton("Neu laden") { Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true) }
            }
        }
    }
    // T-153: own guide as fallback or first, guide logos, own choice per channel
    GuideShiftSection(ctx)
    PublicGuideSection(ctx)
    ToggleRow("Eigenen TV-Guide zuerst verwenden", "Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.", Xmltv.ownFirst) {
        Xmltv.setOwnFirst(ctx, it)
        Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
    }
    ToggleRow("Logos aus dem TV-Guide bevorzugen", "Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.", Xmltv.preferGuideLogos) { Xmltv.setPreferGuideLogos(ctx, it) }
    // Both texts are about single channels, not about a switch above: each has a box of its own (T-475)
    SettingBox { Hint(SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.GUIDE_FIX_TV)) }
    }
    if (tab == 1) {
    ToggleRow("Genre-Kategorien in Live TV", "Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.", LiveSettings.genres) { LiveSettings.setGenres(ctx, it) }
    ChannelDataRow(ctx)   // T-712
    ToggleRow("Sender-Qualitäten bündeln", SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.BUNDLE_TV), General.bundleLive) { General.setBundleLive(ctx, it) }
    // T-718 (#612): off by default
    if (General.bundleLive) ToggleRow("Qualitäten aus allen Kategorien", "Das Menü eines Senders zeigt seine Qualitäten aus allen Kategorien, nicht nur aus der geöffneten. Ausgeblendete und private Kategorien zählen nicht mit.", General.bundleAll) { General.setBundleAll(ctx, it) }
    val rowSizes = listOf("Klein", "Normal", "Groß")
    SelectRow("Senderzeilen", rowSizes[General.channelRowSize], rowSizes, General.channelRowSize, help = listOf("Kleinere Zeilen zeigen mehr Sender auf einmal, das hilft auf großen Fernsehern. Größere Zeilen lassen sich aus der Ferne leichter lesen.")) { General.setChannelRowSize(ctx, it) }
    val cardStyles = listOf("Normal", "Farbig")
    val cardStyle = if (LiveSettings.cardColors) 1 else 0
    SelectRow("Kartenstil", cardStyles[cardStyle], cardStyles, cardStyle, help = listOf("Farbig: Jede Senderkarte auf der Startseite von Live TV hat hinter dem Logo eine eigene Farbe. Normal: schlichte Karten.")) { LiveSettings.setCardColors(ctx, it == 1) }
    EventNamesSection(ctx)
    ChannelLogosSection(ctx)
    SettingBox {
        Text("Favoriten: ${Library.favs.size} Sender · ${CatFavs.list.size} Kategorien", color = Color.White, fontSize = settingsMetrics().rowTitle.sp, fontWeight = FontWeight.SemiBold)
        Hint(SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.FAVS_TV))
    }
    ChannelListsSection(ctx)
    }
    if (tab == 2) {
    ChannelKeysSection(ctx)
    PlayerButtonsSection(ctx)   // T-062
    }
    if (tab == 3) {
    CatchupSection()
    LiveBufferSection(ctx)
    }
    if (tab == 4) ReminderSettingsSection(ctx)
    }
}

@Composable
private fun PlaylistPage(ctx: Context, onAdd: () -> Unit, reload: () -> Unit, onFilter: () -> Unit) {
    val scope = rememberCoroutineScope()
    // Index of the playlist in the edit window (-1 = closed)
    var editing by remember { mutableIntStateOf(-1) }
    PlaylistStore.savedUrl(ctx)
    // T-082: edit the playlists (name, main server, backup servers, content) on the phone
    var phoneEdit by remember { mutableStateOf(false) }
    SettingsTabs(SettingsTabLogic.PLAYLISTS, "playlists") { tab ->
    if (tab == 0) {
    Text("Meine Playlists (${PlaylistStore.lists.size})", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    // T-475: what is about all playlists stands directly under the heading
    if (Secrets.plainFallback) Hint("Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.")
    Hint("Zugangsdaten werden nur auf diesem Gerät gespeichert und hier nicht angezeigt. Es ist immer eine Playlist aktiv. Mit „Zur Hauptliste machen“ wechselst du die Liste.")
    PlaylistStore.lists.forEachIndexed { i, pl ->
        val isActive = i == PlaylistStore.active
        val shown = PlaylistStore.isShown(i)
        Row(
            Modifier.fillMaxWidth().settingsPanel().padding(settingsMetrics().panelPad.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(pl.name + if (isActive) "  ·  " + Lang.tr("Hauptliste") else if (shown) "  ·  " + Lang.tr("zusätzlich angezeigt") else "", color = if (isActive || shown) Accent2 else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true)
                // Source type and content mode, visible without opening the edit window (a "Live TV only" list has no movies)
                val srcType = when { StalkerLogic.parse(pl.url) != null -> "Stalker"; XtreamLogic.fromUrl(pl.url) != null -> "Xtream"; else -> "M3U" }
                val plMode = PlaylistMode.version.let { PlaylistMode.get(ctx, pl.url) }   // version: redraw after a change
                Text(PlaylistStore.hostOf(pl.url) + "  ·  " + srcType + (if (plMode != PlaylistMode.ALL) "  ·  " + PlaylistMode.label(plMode) else ""),
                    color = if (plMode != PlaylistMode.ALL) Accent2 else Muted, fontSize = 15.sp, maxLines = 1, raw = true)
                if (isActive && srcType == "Stalker") CatalogIndexLine()   // T-385: slow title index of the portal
                // #286: subscription end of an Xtream login (one small request when the page opens, kept for 10 minutes)
                XtreamLogic.fromUrl(pl.url)?.let { acct ->
                    val ex by produceState<XtreamExpiryLogic.Expiry?>(XtreamExpiryLogic.Cache.get(pl.url), pl.url) {
                        if (value == null) value = withContext(Dispatchers.IO) { PlaylistStore.xtreamApi(ctx).expiry(acct) }?.also { XtreamExpiryLogic.Cache.put(pl.url, it) }
                    }
                    ex?.let { e ->
                        val now = System.currentTimeMillis()
                        val until = e.untilSec?.let { java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(it * 1000)) }
                        val line = when (XtreamExpiryLogic.state(e, now)) {
                            XtreamExpiryLogic.State.ACTIVE -> Lang.tr("Abo bis {0} (noch {1} Tage)").replace("{0}", until.orEmpty()).replace("{1}", XtreamExpiryLogic.daysLeft(e.untilSec ?: 0L, now).toString())
                            XtreamExpiryLogic.State.EXPIRED -> Lang.tr("Abo abgelaufen") + if (until != null) " ($until)" else ""
                            XtreamExpiryLogic.State.UNLIMITED -> Lang.tr("Abo ohne Ablaufdatum")
                            XtreamExpiryLogic.State.UNKNOWN -> null
                        }
                        if (line != null) Text(line, color = if (XtreamExpiryLogic.state(e, now) == XtreamExpiryLogic.State.EXPIRED) DS.Error else Muted, fontSize = 15.sp, maxLines = 1, raw = true)
                    }
                }
                // #111: channels, movies and series of this playlist as last loaded (nothing until it is loaded once)
                PlaylistStore.typeCounts(ctx, pl.url)?.let { t ->
                    Text(PlaylistCountLogic.summary(t, Lang.tr("Live TV"), Lang.tr("Filme"), Lang.tr("Serien")), color = Muted, fontSize = 15.sp, maxLines = 1)
                }
                // T-731: what the content choice hides, so missing titles have a visible reason
                val out by produceState<Pair<Int, Int>?>(null, pl.url, PlaylistStore.loading, PlaylistStore.reloadingOther, PlaylistStore.rechooseAsk, PlaylistStore.channels.size) {
                    value = withContext(Dispatchers.IO) { PlaylistStore.leftOut(ctx, pl.url) }
                }
                out?.let { (entries, cats) ->
                    val line = if (entries > 0) CUT_ENTRIES else CUT_CATEGORIES
                    val n = java.text.NumberFormat.getIntegerInstance().format(if (entries > 0) entries else cats)
                    Text(Lang.tr(line).replace("{#0}", n), color = Muted, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, raw = true)
                }
                val nb = PlaylistStore.backups(ctx, pl.url).size
                if (nb > 0) Text("Backup-Server: $nb", color = Muted, fontSize = 15.sp, maxLines = 1)
                val down = PlaylistStore.downServers(ctx, pl.url)
                if (down.isNotEmpty()) Text("Nicht erreichbar: " + down.joinToString(", "), color = DS.Error, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            // Reload and Edit; everything else is in the edit window (T-048)
            if (PlaylistStore.reloadingOther == pl.url) Text("Wird neu geladen …", color = Accent2, fontSize = 15.sp)
            // Download this playlist again (the main list is reloaded where it is; another one is refreshed in the background)
            // Content mode not "all": one press loads movies and series again (same steps as "Apply" in the edit window)
            val offShowAll = rememberStepOff(FocusDirection.Right, FocusDirection.Up)   // S14-06: "Reload" stands beside it
            if (PlaylistMode.version.let { PlaylistMode.get(ctx, pl.url) } != PlaylistMode.ALL) SmallPill("Alle Inhalte zeigen") {
                offShowAll()
                PlaylistMode.set(ctx, pl.url, PlaylistMode.ALL)
                if (isActive) PlaylistStore.modeChanged(ctx)
                else PlaylistStore.reloadOtherAsync(ctx, i)
            }
            SmallPill("Neu laden", icon = AIcon.Refresh) { if (isActive) reload() else PlaylistStore.reloadOtherAsync(ctx, i) }
            // T-109c: change the languages and categories of this playlist (reads the stored list, no download)
            SmallPill(if (PlaylistStore.rechooseReading) "Kategorien werden gelesen …" else "Inhalte wählen", icon = AIcon.Categories) {
                if (!PlaylistStore.rechooseReading) scope.launch { PlaylistStore.rechoose(ctx, pl.url)?.let { AppToast.show(ctx, Lang.tr(it)) } }
            }
            SmallPill("Bearbeiten") { editing = i }
        }
    }
    PlaylistStore.extraError?.let { Text(it, color = DS.Error, fontSize = 15.sp) }
    if (editing in PlaylistStore.lists.indices) PlaylistEditDialog(ctx, editing, scope, onAdd) { editing = -1 }
    PillRow {
        PillButton("+ Weitere Playlist hinzufügen", light = true) { onAdd() }
        PillButton("Aktive Playlist neu laden", icon = AIcon.Refresh) { reload() }
        PillButton("Mit Handy bearbeiten", icon = AIcon.Phone) { phoneEdit = true }
    }
    // T-705: guided clean-up of the Live TV list
    var tidy by remember { mutableStateOf(false) }
    var tidyDone by remember { mutableStateOf(Tidy.done(ctx) != null) }
    PillRow {
        PillButton("Playlist aufräumen") { tidy = true }
        if (tidyDone) PillButton("Aufräumen rückgängig machen") { Tidy.undo(ctx); tidyDone = false }
    }
    if (tidy) TidyDialog(ctx) { tidy = false; tidyDone = Tidy.done(ctx) != null }
    // T-100: live status of the reload right below the buttons (the full loading screen does not appear while a list is shown)
    PlaylistLoadInline()
    PlaylistStore.refreshError?.let { Text(Lang.tr("Aktualisierung fehlgeschlagen: {0}").replace("{0}", Lang.tr(it)), color = DS.Error, fontSize = 15.sp, raw = true) }
    // Stored list broken or incomplete (e.g. a cut-off download): forget everything stored and download it again
    if (PlaylistStore.lists.isNotEmpty()) {
        SettingBox {
            Hint("Verwirft alles, was für die aktive Playlist gespeichert ist, und lädt sie neu vom Anbieter. Hilft, wenn Kategorien oder Sender fehlen. Name, Backup-Server und Sprachauswahl bleiben erhalten.")
            ConfirmPill("Playlist komplett neu laden") { scope.launch { PlaylistStore.reloadFromScratch(ctx) } }
        }
    }
    if (phoneEdit) PhoneEditDialog { phoneEdit = false }
    SectionTitle("Serien")
    ToggleRow("Staffeln zusammenfassen", "Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.", AppSettings.mergeSeasons) {
        AppSettings.setMergeSeasons(ctx, it)
        LangFilter.setAndApply(ctx, LangFilter.hidden)   // read the stored list again with the new option
    }
    }
    if (tab == 1) {
    // The language filter lives on the filter page now (Genres & categories), together with the other filters
    // The button stands with the text that explains where it leads (T-475)
    SettingBox {
        Hint("Welche Sprachen geladen werden und welche Gruppen und Kategorien ausgeblendet sind, stellst du auf der Seite Genres & Kategorien ein.")
        PillButton("Sprachen der Inhalte öffnen", icon = AIcon.Globe) { onFilter() }
    }
    // T-109c: the question for languages and categories when a playlist is added (off by default)
    ToggleRow("Inhalte vor dem Laden wählen", "Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.", AppSettings.chooseContent) {
        AppSettings.setChooseContent(ctx, it)
    }
    // T-109d: Xtream only; the question comes at once and the download takes only the chosen categories (off: the whole list loads while you choose)
    if (AppSettings.chooseContent) ToggleRow("Nur gewählte Kategorien herunterladen", "Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.", AppSettings.chooseOnlyDownload) {
        AppSettings.setChooseOnlyDownload(ctx, it)
    }
    }
    if (tab == 2) {
    Hint("Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.")
    val modes = listOf("Bei jedem Start", "Alle paar Stunden", "Täglich", "Wöchentlich", "Nur von Hand")
    // T-475: when it last ran and runs next belongs to this row; a text under the last row could not be scrolled to
    val nowMs = System.currentTimeMillis()
    val refreshHelp = listOfNotNull(
        "Zuletzt aktualisiert: " + (if (General.lastRefresh > 0) dayLabel(General.lastRefresh / 1000) + " " + hhmm(General.lastRefresh / 1000) else "noch nie"),
        SettingsLogic.nextDue(General.plan(), General.lastRefresh, nowMs, General.zone())?.let { "Nächste Aktualisierung: " + dayLabel(it / 1000) + " " + hhmm(it / 1000) },
        "„Bei jedem Start“ lädt die Playlist bei jedem Öffnen der App. Die geplanten Varianten laufen auch im Hintergrund, solange das Gerät eingeschaltet und online ist, und holen verpasste Termine beim nächsten Start nach. „Nur von Hand“ nutzt immer den gespeicherten Stand; Neu laden geht jederzeit mit dem Knopf oben. Die Uhrzeit richtet sich nach deiner Zeitzone unter „Sprache & Region“.", "Läuft gerade ein Film oder Sender, wartet die Aktualisierung, bis du fertig bist – so ruckelt nichts."
    )
    SelectRow("Playlist aktualisieren", modes[General.refreshMode], modes, General.refreshMode, help = refreshHelp) { General.setPlan(ctx, mode = it) }
    if (General.refreshMode == 1) {
        val ivs = listOf(3, 6, 12, 24, 48)
        SelectRow("Abstand", "alle ${General.refreshInterval} Stunden", ivs.map { "alle $it Stunden" }, ivs.indexOf(General.refreshInterval).coerceAtLeast(0)) {
            General.setPlan(ctx, interval = ivs[it])
        }
    }
    if (General.refreshMode == 2 || General.refreshMode == 3) {
        if (General.refreshMode == 3) {
            val names = java.text.DateFormatSymbols(Lang.locale()).weekdays
            val dows = listOf(java.util.Calendar.MONDAY, java.util.Calendar.TUESDAY, java.util.Calendar.WEDNESDAY, java.util.Calendar.THURSDAY,
                java.util.Calendar.FRIDAY, java.util.Calendar.SATURDAY, java.util.Calendar.SUNDAY)
            SelectRow("Wochentag", names[General.refreshDow], dows.map { names[it] }, dows.indexOf(General.refreshDow).coerceAtLeast(0)) {
                General.setPlan(ctx, dow = dows[it])
            }
        }
        val hours = (0..23).map { String.format("%02d", it) }
        SelectRow("Stunde", hours[General.refreshHour], hours, General.refreshHour) { General.setPlan(ctx, hour = it) }
        val mins = listOf(0, 15, 30, 45)
        SelectRow("Minute", String.format("%02d", General.refreshMinute), mins.map { String.format("%02d", it) }, mins.indexOf(General.refreshMinute).coerceAtLeast(0)) {
            General.setPlan(ctx, minute = mins[it])
        }
    }
    }
    // T-713: everything that needs a server of the user's own
    if (tab == 3) {
    Hint("Nur nötig, wenn du zu Hause selbst einen Server betreibst, zum Beispiel auf einem Computer oder NAS.")
    SectionTitle("Jellyfin")
    Hint("Filme und Serien von deinem eigenen Jellyfin-Server ansehen.")
    PillRow { PillButton("Jellyfin öffnen") { Jellyfin.open = true } }   // T-709
    SectionTitle("Tvheadend")
    Hint("Tvheadend ist ein Programm, das Fernsehen über Antenne, Kabel oder Satellit in dein Heimnetz bringt. Füge seine Senderliste als Playlist hinzu, der TV-Guide kommt dann von selbst. Adresse, zum Beispiel: http://192.168.1.10:9981/playlist/channels")
    PillRow { PillButton("+ Weitere Playlist hinzufügen") { onAdd() } }
    NetworkFolderSection(ctx)   // T-710: also with the recordings in Settings > Live TV
    }
    }
}

@Composable
private fun ProfilesPage(ctx: Context, onExit: () -> Unit) {
    var editing by remember { mutableIntStateOf(-1) }
    var name by remember { mutableStateOf("") }
    Profiles.init(ctx)
    // Locked profile (parental control with PIN): switching and editing profiles only after PIN entry
    var unlocked by remember { mutableStateOf(!Parental.profileLocked(ctx, Profiles.active)) }
    var pinErr by remember { mutableStateOf<String?>(null) }
    if (!unlocked) {
        PinPad(
            "PIN eingeben", "Dieses Profil ist durch den Jugendschutz gesperrt. Profile wechseln und bearbeiten geht nur mit der PIN.", pinErr,
            { if (Parental.verifyFor(ctx, Profiles.active, it)) { unlocked = true; pinErr = null } else pinErr = Parental.pinError() },
            { onExit() }
        )
        return
    }
    Text("Aktiv: " + Profiles.activeName(), color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Hint("Jedes Profil hat eigenen Verlauf, eigene Favoriten, Ansicht, Player-Einstellungen und eigenen Jugendschutz. Playlist, Sprache und Aktualisierung sind für alle gleich.")
    Hint("Ein Profil mit PIN lässt sich nur mit dieser PIN öffnen. Die PIN setzt du bei dem Profil mit „PIN hinzufügen“. Das Schloss zeigt, welche Profile eine PIN haben.")
    Hint("Beim Wechseln startet die App kurz neu.")
    // T-079: PIN flow of one profile: 0 = current PIN (change only), 1 = new PIN, 2 = repeat it
    var pinFor by remember { mutableIntStateOf(-1) }
    var pinStep by remember { mutableIntStateOf(1) }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var pinMsg by remember { mutableStateOf<String?>(null) }
    // "Switch" to a profile with a PIN asks for that PIN first
    var enterFor by remember { mutableIntStateOf(-1) }
    var enterMsg by remember { mutableStateOf<String?>(null) }
    // T-227 (audit A5): "Delete" first moves the cursor to "Rename" of the next profile (else the previous one); keyed rows, so
    // the cursor does not stay on the slot of the removed profile
    val profileFocus = rememberFocusRemove()
    val profileKeys = Profiles.list.map { it.id.toString() }
    // T-688: Kids profiles; with a main PIN every change to them asks for it
    val gate = remember { KidsGate(ctx) }
    var kidsNew by remember { mutableStateOf(false) }
    var kidsOptions by remember { mutableIntStateOf(-1) }
    var picFor by remember { mutableIntStateOf(-1) }   // T-721
    Profiles.list.toList().forEach { p -> androidx.compose.runtime.key(p.id) {
        val isActive = p.id == Profiles.active
        val isKids = p.id in Profiles.kids
        // Layout: the name on its own line, the actions underneath (scrolls sideways when they do not fit, e.g. on a phone)
        Column(
            Modifier.fillMaxWidth().settingsPanel().padding(settingsMetrics().panelPad.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Profiles.picture(p.id)?.let { ProfilePicture(it, 36.dp) }   // T-721
                androidx.compose.foundation.text.BasicText(
                    Profiles.displayName(p) + if (isActive) "  ·  " + Lang.tr("aktiv") else "",
                    modifier = Modifier.weight(1f),
                    style = androidx.compose.ui.text.TextStyle(color = if (isActive) Accent2 else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (isKids) Badge("Kinderprofil")
                if (Parental.hasPinFor(ctx, p.id)) AppIcon(AIcon.Lock, Accent2, size = 22.dp)
            }
            if (isKids && !Kids.mainHasPin(ctx)) Hint("Das Hauptprofil hat keine PIN. Ohne PIN lässt sich das Kinderprofil nicht abschließen.")
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // T-688: a Kids profile opens without a PIN
                if (!isActive) SmallPill("Wechseln") { if (!isKids && Parental.hasPinFor(ctx, p.id)) { enterFor = p.id; enterMsg = null } else Profiles.switchTo(ctx, p.id) }
                SmallPill("Umbenennen", profileFocus.target(p.id.toString())) { val edit = { editing = p.id; name = p.name }; if (isKids) gate.run(edit) else edit() }
                SmallPill("Bild wählen") { if (isKids) gate.run { picFor = p.id } else picFor = p.id }   // T-721
                if (isKids) SmallPill("Einstellungen") { gate.run { kidsOptions = p.id } }
                else SmallPill(if (Parental.hasPinFor(ctx, p.id)) "PIN ändern" else "PIN hinzufügen") {
                    pinFor = p.id; pinStep = if (Parental.hasPinFor(ctx, p.id)) 0 else 1; firstPin = null; pinMsg = null
                }
                if (!isActive && p.id != 0) ConfirmPill("Löschen") {
                    val remove = {
                        profileFocus.before(profileKeys, p.id.toString())
                        Profiles.remove(ctx, p.id)
                        Unit
                    }
                    if (isKids) gate.run(remove) else remove()
                }
            }
        }
    } }
    if (editing >= 0) {
        Field(name, { name = it }, "Name des Profils", phone = PhoneKeyboardLogic.Mode.SHARED)
        PillButton("Name speichern", light = true) { Profiles.rename(ctx, editing, name); editing = -1 }
    }
    Profiles.list.firstOrNull { it.id == picFor }?.let { p ->
        ProfilePictureDialog(Profiles.displayName(p), Profiles.displayName(p).take(1).uppercase(), Profiles.pics[p.id] ?: ProfilePicLogic.NONE, { picFor = -1 }) {
            Profiles.setPicture(ctx, p.id, it); picFor = -1
        }
    }
    // T-079: the PIN is set per profile with its own button (not right after "Add profile")
    if (Profiles.list.size < Profiles.MAX) PillButton("Profil hinzufügen") { Profiles.add(ctx) }
    if (Profiles.list.size < Profiles.MAX) PillButton("Kinderprofil hinzufügen") { kidsNew = true }
    if (kidsNew) KidsCreate(ctx, { id -> kidsNew = false; if (id >= 0) kidsOptions = id }) { kidsNew = false }
    if (kidsOptions >= 0) KidsOptions(ctx, kidsOptions, gate) { kidsOptions = -1 }
    KidsGatePin(ctx, gate)
    if (pinFor >= 0) {
        val pinName = Profiles.list.firstOrNull { it.id == pinFor }?.let { Profiles.displayName(it) } ?: ""
        val title = when (pinStep) {
            0 -> Lang.tr("Aktuelle PIN für „{0}“").replace("{0}", pinName)
            2 -> Lang.tr("PIN wiederholen")
            else -> Lang.tr("Neue PIN für „{0}“").replace("{0}", pinName)
        }
        PinPad(title, Lang.tr("4 Ziffern. Ein Profil mit PIN öffnest du nur mit dieser PIN."), pinMsg,
            { p ->
                if (pinStep == 0) {
                    if (Parental.verifyFor(ctx, pinFor, p)) { pinStep = 1; pinMsg = null } else { pinMsg = Parental.pinError() }
                } else if (pinStep == 1) {
                    firstPin = p; pinStep = 2; pinMsg = null
                } else {
                    if (ParentalLogic.confirmed(firstPin.orEmpty(), p)) {
                        Parental.setPinFor(ctx, pinFor, p); pinFor = -1; pinMsg = null
                    } else { pinStep = 1; pinMsg = Lang.tr("Die PINs stimmen nicht überein") }
                }
            },
            { pinFor = -1; pinMsg = null }
        )
    }
    // PIN of the profile to switch to (a locked active profile was already unlocked when this page opened)
    if (enterFor >= 0) {
        val enterName = Profiles.list.firstOrNull { it.id == enterFor }?.let { Profiles.displayName(it) } ?: ""
        androidx.compose.runtime.key(enterFor) {
            PinPad(Lang.tr("Aktuelle PIN für „{0}“").replace("{0}", enterName), Lang.tr("4 Ziffern. Ein Profil mit PIN öffnest du nur mit dieser PIN."), enterMsg,
                { p ->
                    if (Parental.verifyFor(ctx, enterFor, p)) { val id = enterFor; enterFor = -1; enterMsg = null; Profiles.switchTo(ctx, id) }
                    else enterMsg = Parental.pinError()
                },
                { enterFor = -1; enterMsg = null }
            )
        }
    }
    ToggleRow("Beim Start fragen: Wer schaut?", "Zeigt beim Öffnen der App die Profilauswahl, sobald es mehr als ein Profil gibt.", Profiles.askAtStart) { Profiles.setAsk(ctx, it) }
    // T-688
    if (Profiles.askAdultPin || Profiles.list.any { Parental.hasPinFor(ctx, it.id) }) {
        ToggleRow("Beim Start immer nach der PIN fragen", "Ein Profil mit PIN fragt beim Start auch dann danach, wenn es zuletzt genutzt wurde.", Profiles.askAdultPin) { v ->
            gate.run { Profiles.setAskAdultPin(ctx, v) }
        }
    }
}

/**
 * Own API keys (open source: no key is built in). Without keys the app works, but shows
 * only what the playlist delivers.
 */
@Composable
private fun ApiKeysPage(ctx: Context) {
    val scope = rememberCoroutineScope()
    var tmdb by remember { mutableStateOf(Config.ownTmdb(ctx)) }
    var omdb by remember { mutableStateOf(Config.ownOmdb(ctx)) }
    var tmdbStatus by remember { mutableStateOf("") }
    var omdbStatus by remember { mutableStateOf("") }
    var osKey by remember { mutableStateOf(Config.OS_KEY) }
    var sdKey by remember { mutableStateOf(Config.SD_KEY) }
    var osStatus by remember { mutableStateOf("") }
    var sdStatus by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // T-211: MDBList key, own file and own buttons (never part of "ipvio_keys", the phone page or the backup)
    MdbListApi.init(ctx)
    var mdbKey by remember { mutableStateOf(MdbListApi.currentKey(ctx)) }   // T-503: the stored key is shown like the others
    var mdbStatus by remember { mutableStateOf("") }
    // T-492: which services have a stored key of their own (re-read after saving, deleting and keys from the phone)
    var rev by remember { mutableIntStateOf(0) }
    val stored = remember(rev) { ApiKeyLogic.withKey(mapOf(ApiKeyLogic.TMDB to Config.ownTmdb(ctx), ApiKeyLogic.OMDB to Config.ownOmdb(ctx), ApiKeyLogic.OS to Config.OS_KEY, ApiKeyLogic.SD to Config.SD_KEY)) }
    var askDelete by remember { mutableStateOf<String?>(null) }
    val fieldFocus = remember { ApiKeyLogic.SERVICES.associateWith { FocusRequester() } }
    fun ask(service: String): (() -> Unit)? =
        if (if (service == ApiKeyLogic.MDB) MdbListApi.hasKey else service in stored) ({ if (!busy) askDelete = service }) else null
    fun delete(service: String) {
        when (service) {
            ApiKeyLogic.TMDB -> { Config.save(ctx, "", Config.ownOmdb(ctx)); tmdb = ""; tmdbStatus = "" }
            ApiKeyLogic.OMDB -> { Config.save(ctx, Config.ownTmdb(ctx), ""); omdb = ""; omdbStatus = "" }
            ApiKeyLogic.OS -> { Config.saveSubs(ctx, "", Config.SD_KEY); osKey = ""; osStatus = "" }
            ApiKeyLogic.SD -> { Config.saveSubs(ctx, Config.OS_KEY, ""); sdKey = ""; sdStatus = "" }
            ApiKeyLogic.MDB -> { MdbListApi.clearKey(ctx); mdbKey = ""; mdbStatus = "" }
        }
        rev++
    }
    // T-655: keys that arrive through the phone remote show up here at once, else "Save and check" would write the old fields back
    val keysBefore = remember { RemoteHub.keysRev }
    LaunchedEffect(RemoteHub.keysRev) {
        if (RemoteHub.keysRev == keysBefore) return@LaunchedEffect
        val got = RemoteHub.keysIn
        if ("tmdb" in got) { tmdb = Config.ownTmdb(ctx); tmdbStatus = "" }
        if ("omdb" in got) { omdb = Config.ownOmdb(ctx); omdbStatus = "" }
        if ("os" in got) { osKey = Config.OS_KEY; osStatus = "" }
        if ("sd" in got) { sdKey = Config.SD_KEY; sdStatus = "" }
        got["mdb"]?.let { mdbKey = it; mdbStatus = "" }   // stored on its own thread
        rev++
    }
    DisposableEffect(Unit) { RemoteHub.keysPageShown = true; onDispose { RemoteHub.keysPageShown = false } }
    // Phone entry first: the button must be visible without scrolling (its QR block appears right below it)
    // T-475: it shares the first line with what the keys are for, so that all services stay on one screen
    ApiKeysPhoneEntry(ctx, "Die App enthält keine eigenen Schlüssel. Mit deinen eigenen, kostenlosen Schlüsseln zeigt sie Poster, Beschreibungen, Besetzung, Trailer, automatische Genres sowie IMDb- und Rotten-Tomatoes-Wertungen. Ohne Schlüssel übernimmt sie Beschreibung, Cover und Bewertung von deinem Anbieter (bei Xtream-Zugängen).") { got ->
        // Keep the keys the phone did not send, store the rest; "Speichern und prüfen" then checks them as usual
        got["tmdb"]?.let { tmdb = Config.clean(it); tmdbStatus = "" }
        got["omdb"]?.let { omdb = Config.clean(it); omdbStatus = "" }
        got["os"]?.let { osKey = it; osStatus = "" }
        got["sd"]?.let { sdKey = it; sdStatus = "" }
        // T-354: the MDBList key from the phone is stored at once (its own store)
        got["mdb"]?.let { if (MdbListApi.saveKey(ctx, it)) { mdbKey = MdbListApi.currentKey(ctx); mdbStatus = "" } }
        Config.save(ctx, tmdb, omdb)
        Config.saveSubs(ctx, osKey, sdKey)
        tmdb = Config.ownTmdb(ctx); omdb = Config.ownOmdb(ctx); osKey = Config.OS_KEY; sdKey = Config.SD_KEY
        rev++
    }

    SettingsTabs(SettingsTabLogic.API_KEYS, "apikeys") { tab ->
    if (tab == 0) {
    KeyEntry(
        "TMDB (Film-Infos)",
        "TMDB", ask(ApiKeyLogic.TMDB),
        { Field(tmdb, { tmdb = it; tmdbStatus = "" }, "TMDB API-Schlüssel (v3)", height = keyFieldHeight(), inner = Modifier.focusRequester(fieldFocus.getValue(ApiKeyLogic.TMDB))) },
        "Kostenlos unter themoviedb.org: Konto anlegen, anmelden, dann Einstellungen > API > API-Schlüssel anfordern und den 32-stelligen „API Key“ eintragen. Dieses Produkt verwendet die TMDB-API, wird aber nicht von TMDB unterstützt oder zertifiziert.",
    ) {
        // Polish: a failed check is shown in the warning colour, a valid key in the accent (was grey for both)
        KeyStatus(tmdbStatus)
    }
    KeyEntry(
        "OMDb (IMDb- und Rotten-Tomatoes-Wertung)",
        "OMDb", ask(ApiKeyLogic.OMDB),
        { Field(omdb, { omdb = it; omdbStatus = "" }, "OMDb API-Schlüssel", height = keyFieldHeight(), inner = Modifier.focusRequester(fieldFocus.getValue(ApiKeyLogic.OMDB))) },
        "Kostenlos unter omdbapi.com > API Key (FREE). Danach den Aktivierungslink in der E-Mail anklicken, sonst funktioniert der Schlüssel nicht. Geht auch ohne TMDB-Schlüssel.",
    ) { KeyStatus(omdbStatus) }
    }
    if (tab == 1) {
    // Two services, one box each (T-475): the name says which one
    KeyEntry(
        Lang.tr("Untertitel online suchen") + " · OpenSubtitles",
        "OpenSubtitles", ask(ApiKeyLogic.OS),
        { Field(osKey, { osKey = it; osStatus = "" }, "OpenSubtitles API-Schlüssel", height = keyFieldHeight(), inner = Modifier.focusRequester(fieldFocus.getValue(ApiKeyLogic.OS))) },
        "Kostenlos unter opensubtitles.com: Konto anlegen, dann unter „API consumers“ eine App anlegen und den API-Schlüssel eintragen. Ohne Anmeldung sind nur wenige Downloads pro Tag möglich.",
    ) { KeyStatus(osStatus) }
    KeyEntry(
        Lang.tr("Untertitel online suchen") + " · SubDL",
        "SubDL", ask(ApiKeyLogic.SD),
        { Field(sdKey, { sdKey = it; sdStatus = "" }, "SubDL API-Schlüssel", height = keyFieldHeight(), inner = Modifier.focusRequester(fieldFocus.getValue(ApiKeyLogic.SD))) },
        "Kostenlos unter subdl.com > Konto > API. Im Player unter „Audio & Untertitel“ > „Untertitel online suchen“ werden beide Dienste gefragt.",
    ) { KeyStatus(sdStatus) }

    }
    if (tab == 2) {
    // T-211 (B-206): MDBList key; saving or removing it does not change the TMDB or OMDb keys
    KeyEntry(
        "MDBList (weitere Wertungen)",
        "MDBList", ask(ApiKeyLogic.MDB),
        { Field(mdbKey, { mdbKey = it; mdbStatus = "" }, "MDBList API-Schlüssel", height = keyFieldHeight(), inner = Modifier.focusRequester(fieldFocus.getValue(ApiKeyLogic.MDB))) },
        "Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.",
    ) {
        if (MdbListApi.hasKey && mdbStatus.isBlank()) Text("Ein MDBList-Schlüssel ist gespeichert.", color = Accent2, fontSize = 15.sp)
        KeyStatus(mdbStatus)
    }
    // T-211 (B-208): MDBList lists as categories in Movies and Series (only with a key)
    if (MdbListApi.hasKey) MdbListListsSection(ctx)
    }
    }

    // Keys, restart and the two buttons in one box: the text says what happens after saving
    SettingBox(padV = KEY_BOX_PAD) {
        val buttons: @Composable () -> Unit = {
        PillRow {
            PillButton(if (busy) "Bitte warten …" else "Speichern und prüfen", light = true, icon = AIcon.Check) {
                if (busy) return@PillButton
                busy = true
                Config.save(ctx, tmdb, omdb)
                Config.saveSubs(ctx, osKey, sdKey)
                tmdb = Config.ownTmdb(ctx); omdb = Config.ownOmdb(ctx); osKey = Config.OS_KEY; sdKey = Config.SD_KEY
                // T-354: a typed MDBList key is saved here too; an empty field keeps the stored key
                val mdbTyped = MdbListLogic.cleanKey(mdbKey)
                // T-503: the field holds the stored key, which is only written again when it was changed
                val mdbSaved = !ApiKeyLogic.isNewKey(mdbTyped, MdbListApi.currentKey(ctx)) || MdbListApi.saveKey(ctx, mdbTyped)
                if (!mdbSaved) mdbStatus = "Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert."
                if (mdbSaved) mdbKey = MdbListApi.currentKey(ctx)
                rev++
                scope.launch {
                    tmdbStatus = if (tmdb.isEmpty()) "" else KeyCheck.tmdb(tmdb) ?: "Schlüssel gültig"
                    omdbStatus = if (omdb.isEmpty()) "" else KeyCheck.omdb(omdb) ?: "Schlüssel gültig"
                    osStatus = if (osKey.isEmpty()) "" else KeyCheck.openSubtitles(osKey) ?: "Schlüssel gültig"
                    sdStatus = if (sdKey.isEmpty()) "" else KeyCheck.subdl(sdKey) ?: "Schlüssel gültig"
                    if (mdbTyped.isNotEmpty() && mdbSaved) mdbStatus = MdbListApi.check(mdbTyped) ?: "Schlüssel gültig"
                    busy = false
                }
            }
            val offRemoveKeys = rememberStepOff(FocusDirection.Up, FocusDirection.Left)   // S14-06
            if (tmdb.isNotEmpty() || omdb.isNotEmpty() || osKey.isNotEmpty() || sdKey.isNotEmpty() || MdbListApi.hasKey) ConfirmPill("Schlüssel entfernen") {
                offRemoveKeys()
                tmdb = ""; omdb = ""; tmdbStatus = ""; omdbStatus = ""; Config.save(ctx, "", "")
                osKey = ""; sdKey = ""; osStatus = ""; sdStatus = ""; Config.saveSubs(ctx, "", "")
                // T-211: "remove keys" also removes the MDBList key
                mdbKey = ""; mdbStatus = ""; MdbListApi.clearKey(ctx)
                rev++
            }
        }
        }
        if (Design.narrow) { Hint("Die Schlüssel bleiben nur auf diesem Gerät. Nach dem Eintragen die App einmal neu starten, damit alle Bereiche die Infos laden. Intro- und Abspann-Zeiten kommen von TheIntroDB und brauchen keinen Schlüssel."); buttons() }
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.weight(1f)) { Hint("Die Schlüssel bleiben nur auf diesem Gerät. Nach dem Eintragen die App einmal neu starten, damit alle Bereiche die Infos laden. Intro- und Abspann-Zeiten kommen von TheIntroDB und brauchen keinen Schlüssel.") }
            buttons()
        }
    }

    // T-492: one key is only deleted after this question; the cursor starts on "Cancel"
    askDelete?.let { service ->
        val name = ApiKeyLogic.name(service)
        var text = Lang.tr("Der gespeicherte Schlüssel für {0} wird von diesem Gerät gelöscht.").replace("{0}", name)
        if (service == ApiKeyLogic.MDB && MdbListLists.refs(ctx).isNotEmpty()) text += " " + Lang.tr("Deine MDBList-Listen werden dabei auch entfernt.")
        AskDialog("Schlüssel löschen?", text, yes = "Löschen", onNo = { askDelete = null }, rawText = true) {
            // The X leaves with the key, so the cursor goes to the field first
            runCatching { fieldFocus.getValue(service).requestFocus() }
            delete(service)
            askDelete = null
        }
    }
}

/**
 * One service of the API keys page, one box (T-475, B-596): name, field and result on the left, where to get the key on the
 * right; on a phone held upright below each other. [status] stands under the field it belongs to.
 */
@Composable
private fun KeyEntry(title: String, service: String, onDelete: (() -> Unit)?, field: @Composable () -> Unit, help: String, status: @Composable () -> Unit) {
    val input: @Composable () -> Unit = {
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { field() }
            if (onDelete != null) DeleteKeyButton(service, onDelete)
        }
        status()
    }
    SettingBox(padV = KEY_BOX_PAD) {
        if (Design.narrow) { input(); Hint(help) }
        else Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { input() }
            Box(Modifier.weight(1f)) { Hint(help) }
        }
    }
}

/** The red X behind a stored key (T-492). Only there while a key of the user is stored; a built-in key has none. */
@Composable
private fun DeleteKeyButton(service: String, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val spoken = Lang.tr("Schlüssel löschen: {0}").replace("{0}", service)
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Box(
            Modifier.size(keyFieldHeight()).clip(shape).background(focusFill(f, Surf2)).focusOutline(f, shape).keyEdge()
                .border(DS.Line, if (f) focusColors().line else DS.Error, shape)
                .onFocusChanged { f = it.isFocused }.semantics { contentDescription = spoken }.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { AppIcon(AIcon.Close, DS.Error, size = 20.dp) }
    }
}

/** The key boxes are flatter than other boxes, so that the five services stay on one screen (T-475). */
private val KEY_BOX_PAD = 4.dp

@Composable
private fun keyFieldHeight() = touchHeight(40.dp)

/** Result of a key check: valid in the accent colour, everything else as a warning. */
@Composable
private fun KeyStatus(status: String) {
    if (status.isNotBlank()) Text(status, color = if (status == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 15.sp)
}

/**
 * T-211 (B-208): MDBList lists on the API keys page. Each list becomes a category "MDBList · <name>" in Movies and Series.
 * The list references are device-wide and not backed up ([MdbListLists]).
 */
@Composable
private fun MdbListListsSection(ctx: Context) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    val refs = remember(MdbListLists.version) { MdbListLists.refs(ctx) }
    SectionTitle("MDBList-Listen")
    SettingBox {
        Field(input, { input = it; msg = "" }, "Listenadresse oder Listen-ID")
        Hint("Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.")
        // T-227 (audit A5): "Remove list" first moves the cursor to the button of the next list (else the previous one, else
        // "Add list"), otherwise it fell into the sidebar
        val listFocus = rememberFocusRemove()
        val addList = remember { FocusRequester() }
        val listKeys = refs.map { it.key }
        // One state per list (key), so a removal does not hand the "confirm" state to the next row
        for (r in refs) androidx.compose.runtime.key(r.key) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(raw = true, text = MdbListListsLogic.categoryTitle(r), color = Tok.TextHi, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                ConfirmPill("Liste entfernen", modifier = listFocus.target(r.key)) {
                    listFocus.before(listKeys, r.key) { addList.takeFocus() }
                    MdbListLists.remove(ctx, r); msg = ""
                }
            }
        }
        val shown = msg.ifBlank { MdbListLists.status }
        if (shown.isNotBlank()) Text(shown, color = if (shown == "Liste hinzugefügt" || shown == "Listen aktualisiert") Accent2 else DS.Warning, fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Always shown (a button that disappears loses the TV focus); an empty field does nothing
            PillButton(if (adding) "Bitte warten …" else "Liste hinzufügen", Modifier.focusRequester(addList), icon = AIcon.Plus) {
                if (adding || input.isBlank()) return@PillButton
                adding = true
                scope.launch {
                    msg = MdbListLists.add(ctx, input)
                    if (msg == "Liste hinzugefügt") input = ""
                    adding = false
                }
            }
            if (refs.isNotEmpty()) PillButton(if (MdbListLists.running) "Bitte warten …" else "Listen jetzt aktualisieren", icon = AIcon.Refresh) {
                if (!MdbListLists.running) { msg = ""; MdbListLists.refreshAsync(ctx) }
            }
        }
    }
}

/**
 * "Enter on phone" for the API keys: reuses the local phone server ([PhoneImport]) with its /keys page.
 * [onKeys] runs on the main thread with the non-blank keys ("tmdb", "omdb", "os", "sd").
 */
@Composable
private fun ApiKeysPhoneEntry(ctx: Context, intro: String, onKeys: (Map<String, String>) -> Unit) {
    var serving by remember { mutableStateOf(false) }
    var received by remember { mutableStateOf(false) }
    val ip = remember { PhoneImport.localIp() }
    val latest by rememberUpdatedState(onKeys)
    val server = remember {
        PhoneImport { }.apply {
            this.onKeys = { keys ->
                android.os.Handler(android.os.Looper.getMainLooper()).post { latest(keys); received = true }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { server.stop() } }
    // One button for both states, so it keeps the focus (swapping it for another block lost the focus and opened the sidebar)
    val button: @Composable () -> Unit = {
        PillButton(if (serving) "Eingabe am Handy beenden" else "Am Handy eingeben", icon = AIcon.Phone) {
            if (serving) { server.stop(); serving = false } else { received = false; serving = server.start() }
        }
    }
    if (Design.narrow) { Hint(intro); button() }
    else Row(Modifier.widthIn(max = settingsMetrics().rowMaxWidth.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Box(Modifier.weight(1f)) { Hint(intro) }
        button()
    }
    if (serving) {
        Column(
            Modifier.settingsPanel().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (ip == null) Text("Das Gerät ist nicht mit einem WLAN verbunden.", color = DS.Warning, fontSize = 16.sp)
            else {
                Text("Am Handy (im selben WLAN) öffnen:", color = Muted, fontSize = 15.sp)
                val addr = "http://$ip:${server.port}/keys"
                Text(addr, color = Accent2, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                QrWithLabel(addr)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Code", color = Muted, fontSize = 16.sp)
                    Text(server.code, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                }
                if (received) StatusLine("Schlüssel vom Handy erhalten und gespeichert. Jetzt „Speichern und prüfen“ drücken.")
            }
        }
    }
}

@Composable
private fun AboutPage(ctx: Context, openUpdates: () -> Unit) {
    Text("IPVIO Stream · Version " + appVersion(ctx), color = Color.White, fontSize = 18.sp)
    SettingBox {
        Hint("IPVIO Stream ist ein Player und liefert selbst keine Inhalte. Nutze nur Quellen, für die du eine Berechtigung hast.")
        Hint("Dieses Produkt verwendet die TMDB-API, wird aber nicht von TMDB unterstützt oder zertifiziert. Wertungen: OMDb. Intro-Zeiten: TheIntroDB.")
        Hint("IPVIO Stream ist freie Software unter der GNU General Public License v3 (GPL-3.0). Verwendete Bibliotheken: AndroidX/Jetpack Compose, Media3 (Apache 2.0), OkHttp, Coil (Apache 2.0), Jellyfin FFmpeg-Decoder (GPL-3.0), Schriften Outfit und Inter (SIL Open Font License).")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Systemeinstellungen der App") {
                runCatching {
                    ctx.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                    )
                }
            }
        }
    }
    // T-492: updates have their own page; one row leads there and names a found update
    ListButton(listOfNotNull(Lang.tr("Updates"), updateNote()).joinToString("  ·  "), Modifier.fillMaxWidth().widthIn(max = settingsMetrics().rowMaxWidth.dp), onClick = openUpdates)
}

/** "New: version X" when an update was found (T-492, tile and About page), else null. */
private fun updateNote(): String? = AppUpdate.available?.let { Lang.tr("Neu: Version {0}").replace("{0}", it.name) }

private fun settingsToast(ctx: Context, message: String) {
    AppToast.show(ctx, Lang.tr(message))
}

/** "Reset all settings": its own settings tab. The reset only runs after the confirmation dialog. */
@Composable
private fun ResetAllPage(ctx: Context) {
    var ask by remember { mutableStateOf(false) }
    SettingBox {
        Hint("Setzt alle Einstellungen auf die Standardwerte zurück: Ansicht, Design, Menü, Player, Ton, Genres, Live TV und mehr. Playlists, Favoriten, Verlauf, Fortsetzen-Positionen und die PIN der Kindersicherung bleiben erhalten. Den Cache leerst du unter Speicher.")
        // Polish: the reset is a danger action, so it has the red outline at rest (as "Alles zurücksetzen" in the overview, B-126)
        PillButton("Alle Einstellungen zurücksetzen", icon = AIcon.Warning, danger = true) { ask = true }
        Hint("Nur eine Seite zurücksetzen? Jede Einstellungsseite hat unten ihren eigenen Zurücksetzen-Knopf.")
    }
    // The cursor starts on "Cancel", so a stray OK press cannot reset anything
    if (ask) AskDialog(
        "Alle Einstellungen zurücksetzen?",
        "Alle Einstellungen gehen auf die Standardwerte zurück. Playlists, Favoriten, Verlauf und Fortsetzen-Positionen bleiben erhalten. Das lässt sich nicht rückgängig machen.",
        yes = "Zurücksetzen", onNo = { ask = false }
    ) {
        ask = false
        SettingsReset.all(ctx)
        settingsToast(ctx, "Alle Einstellungen wurden zurückgesetzt.")
    }
}

/** Settings > Updates (T-492): app update from within the app, the default source is the latest release on GitHub. */
@Composable
private fun UpdatePage(ctx: Context) {
    var status by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(AppUpdate.auto(ctx)) }
    val info = AppUpdate.available
    val scope = rememberCoroutineScope()
    SettingBox {
        Text("Installiert: Version " + AppUpdate.currentName(ctx), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        info?.let { u ->
            Text(raw = true, text = Lang.tr("Neu: Version {0}").replace("{0}", u.name), color = Accent2, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (u.notes.isNotBlank()) Text(raw = true, text = u.notes, color = Muted, fontSize = 15.sp)
        }
        PillRow {
            PillButton(if (busy) "Bitte warten …" else "Jetzt nach Update suchen", icon = AIcon.Refresh) {
                if (busy) return@PillButton
                busy = true; failed = false; status = "Suche …"
                scope.launch {
                    AppUpdate.check(ctx)
                        .onSuccess { r -> status = if (r == null) "Du hast die neueste Version." else "" }
                        .onFailure { failed = true; status = it.message ?: "Fehler" }
                    busy = false
                }
            }
            info?.let { u ->
                PillButton("Herunterladen und installieren", light = true) {
                    if (busy) return@PillButton
                    busy = true; failed = false
                    scope.launch { AppUpdate.downloadAndInstall(ctx, u) { status = it }; busy = false }
                }
            }
        }
        StatusLine(status, color = if (failed) DS.Warning else Accent2)
    }
    ToggleRow("Automatisch nach Updates suchen", "Einmal am Tag. Ein neues Update erscheint in der Glocke oben rechts.", auto) { auto = it; AppUpdate.setAuto(ctx, it) }
    var url by remember { mutableStateOf(AppUpdate.url(ctx).takeIf { it != AppUpdate.DEFAULT_URL }.orEmpty()) }
    SettingBox {
        Field(url, { url = it; AppUpdate.setUrl(ctx, it) }, "Eigene Update-Adresse (leer = GitHub)")
        // Text below the field, not below the last control of the page, so it is never cut off
        Hint("Updates kommen von der Projektseite auf GitHub. Deine Playlists, Favoriten, der Verlauf und die Einstellungen bleiben bei einem Update erhalten. Android fragt vor der Installation einmal nach.")
    }
}


/** Private categories (T-028): list with "Nicht mehr privat" and the switch for parental-flagged categories. */
@Composable
private fun PrivateCatsSection(ctx: Context) {
    PrivateCats.init(ctx)
    SectionTitle("Private Kategorien")
    Hint("Titel aus einer privaten Kategorie erscheinen nur in dieser Kategorie: nicht im Verlauf, nicht unter „Weiterschauen“ und nicht in Suche, Genres oder auf den Startseiten. Eine Kategorie machst du in Live TV, Filme oder Serien über ihr Menü privat.")
    ToggleRow(
        "Jugendschutz-Kategorien immer privat",
        "Alles, was der Jugendschutz erkennt, wird wie eine private Kategorie behandelt.",
        PrivateCats.parental
    ) { PrivateCats.setParental(ctx, it) }
    val stepOff = rememberStepOff(FocusDirection.Up, FocusDirection.Down)
    val v = PrivateCats.version
    val keys = remember(v) { PrivateCats.keys.toList() }
    if (keys.isEmpty()) Text("Keine privaten Kategorien.", color = Muted, fontSize = 15.sp)
    else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (k in keys) {
            val i = k.indexOf('\t')
            val kind = if (i > 0) runCatching { Kind.valueOf(k.substring(0, i)) }.getOrNull() else null
            val group = if (i > 0) k.substring(i + 1) else k
            val kindLabel = when (kind) { Kind.LIVE -> "Live TV"; Kind.MOVIE -> "Filme"; Kind.SERIES -> "Serien"; null -> "" }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(Lang.tr(kindLabel) + "  ·  " + group, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 560.dp))
                if (kind != null) SmallPill("Nicht mehr privat") { stepOff(); privateToggle(ctx, kind, group) }
            }
        }
    }
}
