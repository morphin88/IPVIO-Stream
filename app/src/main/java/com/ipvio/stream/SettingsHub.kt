package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import android.content.Context
import android.widget.Toast
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.animateScrollBy

private class Cat(val icon: AIcon, val title: String, val sub: String)

private val CATS = listOf(
    Cat(AIcon.Gear, "Allgemein", "Start, Beenden, Autostart"),
    Cat(AIcon.Globe, "Sprache & Region", "Sprache, Uhrzeit, Zeitzone"),
    Cat(AIcon.Grid, "Ansicht", "Kartengröße, Seitenleiste, Raster"),
    Cat(AIcon.Sparkle, "Design und Farbe", "Farben, Schrift, Animationen"),
    Cat(AIcon.Lists, "Menü", "Reihenfolge und Einträge"),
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
    Cat(AIcon.Live, "Boomer Mode", "Ganz einfach: große Kacheln zum Auswählen"),
    Cat(AIcon.Sliders, "Startseite anpassen", "Reihen und Widgets wählen und ordnen"),
    Cat(AIcon.Live, "Sports Hub", "Sportarten, Wettbewerbe, Hinweise, Bereiche"),
    Cat(AIcon.Info, "Über IPVIO Stream", "Version, Quellen, Updates"),
    // Resets every settings tab at once (each tab 0..8 has its own reset for just that tab)
    Cat(AIcon.Warning, "Alles zurücksetzen", "Alle Einstellungen auf Standard"),
    // Donate is always the very last entry
    Cat(AIcon.HeartFilled, "Spende", "Unterstütze IPVIO Stream")
)

/** Settings search (B-140): one setting, the page it is on (index into [CATS]) and the words that find it. */
private class SettingHit(val label: String, val page: Int, val words: String = "")

private val SETTING_HITS = listOf(
    SettingHit("Startseite (Starttab, Autostart)", 0, "start tab beim start"),
    SettingHit("Letzten Sender beim Start abspielen", 0, "autostart live sender"),
    SettingHit("Letzten Film oder Serie beim Start fortsetzen", 0, "weiterschauen resume"),
    SettingHit("Filme und Serien direkt zu den Kategorien", 0, "kategorien menü"),
    SettingHit("Tastatur des Geräts in der Suche", 0, "suche tastatur keyboard"),
    SettingHit("Beenden bestätigen", 0, "zurück beenden exit"),
    SettingHit("Bildschirm beim Stöbern wach halten", 0, "bildschirmschoner ruhezustand"),
    SettingHit("Geräteleistung", 0, "performance schwaches gerät"),
    SettingHit("Trailer automatisch abspielen", 0, "trailer detail"),
    SettingHit("Trailer auf der Startseite", 0, "trailer startseite"),
    SettingHit("Auf dem Handy im Querformat", 0, "handy querformat landscape"),
    SettingHit("Sprache der App", 1, "language deutsch englisch"),
    SettingHit("Zeitformat", 1, "uhr 24 stunden 12"),
    SettingHit("Zeitzone", 1, "uhr zone region"),
    SettingHit("Kartengröße", 2, "karten poster grid ansicht"),
    SettingHit("Bilder bei Filmen und Serien (Cover oder Szenenbild)", 2, "cover szenenbild ansicht"),
    SettingHit("Vorschau beim Markieren", 2, "preview vorschau"),
    SettingHit("Seitenleiste (links, rechts, oben)", 2, "sidebar menü"),
    SettingHit("Schriftgröße der ganzen App", 2, "text schrift font"),
    SettingHit("Farbthema", 3, "theme farbe color design"),
    SettingHit("Eigene Farben", 3, "farbe color"),
    SettingHit("Animationen", 3, "bewegung motion"),
    SettingHit("Bildschirmrand einstellen (Kalibrierung)", 3, "kalibrieren overscan rand"),
    SettingHit("Uhr anzeigen", 3, "uhr clock"),
    SettingHit("Reihenfolge des Menüs", 4, "menü reihenfolge sidebar"),
    SettingHit("Sprung links und rechts (Spulen)", 5, "player spulen seek"),
    SettingHit("Standard-Bildformat", 5, "player format aspect"),
    SettingHit("Steuerleiste ausblenden", 5, "player controls"),
    SettingHit("Stream-Info am Start", 5, "player info technik"),
    SettingHit("Intro überspringen", 5, "serie intro"),
    SettingHit("Nächste Folge automatisch", 5, "serie autoplay folge"),
    SettingHit("Uhrzeit im Bild (Player)", 5, "player clock"),
    SettingHit("Puffer bei langsamem Internet", 5, "buffer netz"),
    SettingHit("Bildrate anpassen", 5, "fps framerate"),
    SettingHit("Untertitel-Stil", 6, "untertitel subtitles cc"),
    SettingHit("Ton und Sprachen der Spur", 6, "audio ton sprache"),
    SettingHit("Automatische Genres", 7, "genre kategorien"),
    SettingHit("TV-Programm (EPG)", 8, "live guide programm epg"),
    SettingHit("Genre-Kategorien in Live TV", 8, "live tv kategorie"),
    SettingHit("Senderzeilen", 8, "live sender zeilen"),
    SettingHit("Playlists verwalten", 9, "playlist liste"),
    SettingHit("Staffeln zusammenfassen", 9, "serien staffel"),
    SettingHit("Playlists automatisch aktualisieren", 9, "refresh update aktualisieren"),
    SettingHit("Sprachen der Inhalte", 9, "sprache inhalte filter"),
    SettingHit("Profile", 10, "profil konto"),
    SettingHit("Beim Start fragen: Wer schaut?", 10, "profil start"),
    SettingHit("TMDB-Schlüssel", 11, "api key tmdb schlüssel"),
    SettingHit("OMDb (IMDb, Rotten Tomatoes)", 11, "imdb rotten api"),
    SettingHit("PIN", 12, "pin passwort jugendschutz"),
    SettingHit("Inhalte ab 18", 12, "adult erwachsene jugendschutz"),
    SettingHit("Cache und Speicher", 13, "cache speicher storage"),
    SettingHit("Sicherung erstellen", 13, "backup sicherung"),
    SettingHit("Diagnose und Bericht", 14, "log bericht fehler status"),
    SettingHit("Import von Letterboxd, Trakt, MyAnimeList", 15, "import trakt letterboxd"),
    SettingHit("Startseite anpassen (Reihen und Widgets)", 17, "home startseite reihen"),
    SettingHit("Sports Hub", 18, "sport liga"),
    SettingHit("Update-Prüfung", 19, "update version"),
    SettingHit("Alles zurücksetzen", 20, "reset standard")
)

/** Open a settings page directly (e.g. profile circle at the top with only one profile: page "Profiles"). */
object SettingsNav {
    const val PROFILES = 10
    const val HOME = 17
    /** "Reset all settings" page; the donate page is always the last one (one after this). */
    const val RESET_ALL = 20
    /** T-049d: Settings > Sports Hub. */
    const val SPORT = 18
    var openPage by androidx.compose.runtime.mutableIntStateOf(-1)
}

/**
 * Groups of the settings overview (B-125). Each entry is the index into [CATS], which is also the page number,
 * so moving a tile between groups never changes a page. Every index 0..21 appears exactly once.
 */
internal object SettingsGroups {
    /** Heading and tile indices, in display order. */
    val GROUPS: List<Pair<String, List<Int>>> = listOf(
        "Aussehen" to listOf(2, 3, 17, 4),              // Ansicht, Design und Farbe, Startseite anpassen, Menü
        "Wiedergabe" to listOf(5, 6, 8, 16),            // Player, Ton & Untertitel, Live-TV & Guide, Boomer Mode
        "Inhalte" to listOf(7, 9, 15, 18),              // Genres & Kategorien, Playlists, Import & Trakt, Sports Hub
        "Konto" to listOf(10, 11, 12),                  // Profile, API-Schlüssel, Jugendschutz
        "System" to listOf(0, 1, 13, 14)                // Allgemein, Sprache & Region, Speicher, Diagnose
    )
    /** Set apart below the groups, without a heading: About and Reset all (bottom left). */
    val FOOTER: List<Int> = listOf(19, 20)
    /** Donate: apart from every other tile, bottom right of the overview, always visible (T-161). */
    const val DONATE = 21
    /** "Reset all": the only tile with the danger outline at rest. */
    const val RESET = 20
    /** The tile that gets the focus when the overview opens (top left). */
    const val FIRST = 2
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SettingsHub(onAdd: () -> Unit, reload: () -> Unit) {
    val ctx = LocalContext.current
    var page by remember { mutableIntStateOf(-1) }
    var last by remember { mutableIntStateOf(0) }
    // Search in the overview: filters the tiles by title and subtitle and finds single settings (B-140)
    var query by remember { mutableStateOf("") }
    LaunchedEffect(SettingsNav.openPage) {
        val p = SettingsNav.openPage
        if (p >= 0) { SettingsNav.openPage = -1; last = p; page = p }
    }
    // The first tile of the overview is the top left one ("Ansicht", B-125), so that is where focus starts
    val cardFocus = remember { List(CATS.size) { if (it == SettingsGroups.FIRST) ContentFocus.req else FocusRequester() } }
    val backFocus = remember { FocusRequester() }
    // T-077: the page scrolls in edge mode while the settings are open (see SmoothSpec in MainActivity)
    DisposableEffect(Unit) {
        FocusScrollMode.edgeOnly = true
        onDispose { FocusScrollMode.edgeOnly = false }
    }
    BackHandler(enabled = page >= 0) { page = -1 }
    LaunchedEffect(page) {
        runCatching { if (page < 0) cardFocus[last].requestFocus() else backFocus.requestFocus() }
    }

    // No verticalScroll of its own: the settings tab sits in a LazyColumn that scrolls itself.
    Column(Modifier.padding(horizontal = DS.PageX, vertical = dpx(20)), verticalArrangement = Arrangement.spacedBy(dpx(18))) {
        if (page < 0) {
            // Neutral tiles with an accent icon, calm font, white focus (B-119)
            Column(verticalArrangement = Arrangement.spacedBy(dpx(4))) {
                Text("Einstellungen", color = Color.White, fontSize = spx(38), fontWeight = FontWeight.ExtraBold)
                Text("Alles rund um Aussehen, Wiedergabe und Konto", color = Tok.TextLow, fontSize = spx(16))
            }
            // Search for settings (B-140). The header search pill is hidden on this tab (T-163), so there is one search here.
            Field(query, { query = it }, "Suche", Modifier.fillMaxWidth())
            val q = query.trim()
            if (q.isNotEmpty()) {
                // A search lists the matching tiles in one block, without the group headings
                val hits = CATS.indices.filter { CATS[it].title.contains(q, ignoreCase = true) || CATS[it].sub.contains(q, ignoreCase = true) }
                // Single settings: where they are ("label · page"), a click opens the page (B-140)
                val itemHits = SETTING_HITS.filter { it.label.contains(q, ignoreCase = true) || it.words.contains(q, ignoreCase = true) }
                itemHits.forEach { h ->
                    // both parts are translated on their own (the joined text is no dictionary key)
                    ListButton(Lang.tr(h.label) + "  ·  " + Lang.tr(CATS[h.page].title), Modifier.fillMaxWidth().widthIn(max = 760.dp)) { last = h.page; page = h.page }
                }
                if (hits.isEmpty() && itemHits.isEmpty()) Text("Keine Treffer", color = Muted, fontSize = DS.TextHint)
                hits.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(dpx(12))) {
                        row.forEach { idx ->
                            SettingsCard(CATS[idx], idx, Modifier.weight(1f).focusRequester(cardFocus[idx]), danger = idx == SettingsGroups.RESET, compact = true) { last = idx; page = idx }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                // T-161: one screen, no scrolling. One column per group (heading on top, up to 4 tiles below), then the footer row.
                // Left/Right moves between groups, Up/Down inside a group (focus search by position).
                Row(horizontalArrangement = Arrangement.spacedBy(dpx(12))) {
                    SettingsGroups.GROUPS.forEach { (heading, indices) ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dpx(12))) {
                            SectionTitle(heading)
                            indices.forEach { idx ->
                                SettingsCard(CATS[idx], idx, Modifier.fillMaxWidth().focusRequester(cardFocus[idx]), compact = true) { last = idx; page = idx }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(dpx(12))) {
                    SettingsGroups.FOOTER.forEach { idx ->
                        SettingsCard(CATS[idx], idx, Modifier.weight(1f).focusRequester(cardFocus[idx]), danger = idx == SettingsGroups.RESET, compact = true) { last = idx; page = idx }
                    }
                    // empty columns in between, so Donate stands alone at the right edge, under "System"
                    repeat(SettingsGroups.GROUPS.size - SettingsGroups.FOOTER.size - 1) { Spacer(Modifier.weight(1f)) }
                    SettingsCard(CATS[SettingsGroups.DONATE], SettingsGroups.DONATE, Modifier.weight(1f).focusRequester(cardFocus[SettingsGroups.DONATE]), compact = true) { last = SettingsGroups.DONATE; page = SettingsGroups.DONATE }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))) {
                SettingsBack(Modifier.focusRequester(backFocus)) { page = -1 }
                // Typeset: page title = hub title size (38 sp); harden: one line with an ellipsis for long titles
                Text(CATS[page].title, color = Color.White, fontSize = spx(38), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                }.fillMaxWidth().padding(dpx(26)),   // Layout: no second frame around the rows (the rows carry their own surface)
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            when (page) {
                0 -> GeneralPage(ctx)
                1 -> RegionPage(ctx)
                2 -> ViewPage(ctx)
                3 -> DesignPage(ctx)
                4 -> MenuPage(ctx)
                5 -> PlayerPage(ctx)
                6 -> AudioPage(ctx)
                7 -> FilterPage(ctx)
                8 -> LivePage(ctx)
                9 -> PlaylistPage(ctx, onAdd, reload) { page = 7 }
                10 -> ProfilesPage(ctx) { page = -1 }
                11 -> ApiKeysPage(ctx)
                12 -> ParentalPage(ctx) { page = -1 }
                13 -> StoragePage(ctx)
                14 -> DiagPage(ctx)
                15 -> ListImportPage(ctx)
                16 -> BoomerPage(ctx) { page = -1 }
                SettingsNav.HOME -> HomeLayoutPage(ctx)
                SettingsNav.SPORT -> SportSettingsPage(ctx)
                19 -> AboutPage(ctx)
                SettingsNav.RESET_ALL -> ResetAllPage(ctx)
                SettingsNav.RESET_ALL + 1 -> DonateSection(ctx)
            }
            // Every settings tab ends with a way back to the defaults. It resets only the settings of the tab that is open.
            if (SettingsResetLogic.hasReset(page)) {
                SectionTitle("Zurücksetzen")
                ConfirmPill("Diese Seite zurücksetzen") {
                    SettingsReset.page(ctx, page)
                    settingsToast(ctx, "Diese Seite wurde zurückgesetzt.")
                }
                Hint("Setzt nur die Einstellungen dieser Seite auf die Standardwerte zurück. Alle anderen Seiten bleiben unverändert. Um alles auf einmal zurückzusetzen, nutze Einstellungen > Alles zurücksetzen.")
            }
            Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Settings tile: neutral dark glass with a hairline and an accent icon (no coloured gradient per area).
 * Focus is the white tile with dark ink, as on all other tiles (DESIGN.md 3).
 */
@Composable
private fun SettingsCard(cat: Cat, idx: Int, modifier: Modifier, danger: Boolean = false, compact: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "sc")
    val shape = RoundedCornerShape(DS.RadiusCard)
    val ink = if (f) DS.FocusInk else Color.White
    // Polish: a destructive tile keeps the red outline at rest (as the confirm buttons), so it is not taken for a normal setting
    Row(
        modifier.height(dpx(84)).graphicsLayer { scaleX = s; scaleY = s }.clip(shape)
            .background(if (f) DS.FocusFill else DS.Overlay1)
            .border(if (f) DS.PictureFocusBorder else DS.Line, if (f) DS.FocusFill else if (danger) DS.Error else DS.GlassLine, shape)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .clickable(onClick = onClick)
            .padding(horizontal = dpx(if (compact) 14 else 20)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dpx(if (compact) 12 else 16))
    ) {
        Box(Modifier.size(dpx(if (compact) 42 else 48)).clip(CircleShape).background(if (f) DS.FocusInk.copy(alpha = .10f) else DS.Overlay2), contentAlignment = Alignment.Center) {
            AppIcon(cat.icon, if (f) DS.FocusInk else if (danger) DS.Error else AccentMark, size = dpx(if (compact) 24 else 28))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dpx(3))) {
            Text(cat.title, color = ink, fontSize = spx(if (compact) 18 else 20), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(cat.sub, color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Tok.TextMid, fontSize = spx(15), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (!compact) AppIcon(AIcon.Right, ink, size = dpx(18))   // the grid is narrow: the tile itself shows it opens
    }
}

/** Back button of the sub pages: round button like in the header. */
@Composable
private fun SettingsBack(modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    Box(
        modifier.size(dpx(52)).clip(CircleShape)
            .background(if (f) DS.FocusFill else Tok.Glass)
            .border(DS.Line, if (f) DS.FocusFill else DS.GlassLine, CircleShape)
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { AppIcon(AIcon.Left, if (f) DS.FocusInk else Color.White, size = dpx(24)) }
}

@Composable
internal fun Hint(text: String) {
    // Typeset: hint text is 15 sp (DS.TextHint), as B-108 requires outside the player; it was 14 sp (DS.TextSmall)
    Text(text, color = Muted, fontSize = DS.TextHint, lineHeight = 22.sp, modifier = Modifier.widthIn(max = 680.dp))
}

@Composable
internal fun SectionTitle(text: String) {
    // Typeset: section heads use the section size (26 sp, as the home section headers), was 22 sp
    Text(text, color = Color.White, fontSize = spx(26), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

/** Choice chip with optional color dots. The chosen entry carries a check mark and a light border. */
@Composable
internal fun ChoiceChip(label: String, selected: Boolean, dots: List<Color> = emptyList(), modifier: Modifier = Modifier, onFocus: ((Boolean) -> Unit)? = null, check: Boolean = true, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.05f) else 1f, focusTween(), label = "chip")
    val shape = RoundedCornerShape(DS.RadiusField)   // B-132: chips are rectangles
    // Focus like all buttons: white surface, dark text. Selected (without focus): lighter surface, light border and check mark.
    Row(
        // Polish: 48 dp touch height (Android minimum), was 46 dp
        modifier.graphicsLayer { scaleX = sc; scaleY = sc }.height(48.dp).clip(shape)
            .background(if (f) DS.FocusFill else if (selected) DS.Overlay3 else Surf)
            .border(DS.Border, if (f) DS.FocusFill else if (selected) Color.White.copy(alpha = 0.6f) else DS.Hairline, shape)
            .onFocusChanged { if (f != it.isFocused) { f = it.isFocused; onFocus?.invoke(it.isFocused) } }
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        dots.forEach { Box(Modifier.size(18.dp).clip(CircleShape).background(it).border(1.dp, if (f) DS.FocusInk.copy(alpha = .3f) else DS.Overlay3, CircleShape)) }
        Text(label, color = if (f) DS.FocusInk else Color.White, fontSize = DS.TextBody, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        if (selected && check) AppIcon(AIcon.Check, if (f) DS.FocusInk else Accent2, size = 18.dp)
    }
}

/** Chip for the sub pages of "View" (ViewSettings.kt). */
@Composable
internal fun ViewChip(label: String, selected: Boolean, onFocus: (Boolean) -> Unit, onClick: () -> Unit) =
    ChoiceChip(label, selected, onFocus = onFocus, check = false, onClick = onClick)   // headings: no check mark (only real settings get one)

/** Round color swatch for the custom color. */
@Composable
private fun Swatch(rgb: Int, selected: Boolean, onFocus: ((Boolean) -> Unit)? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.18f) else 1f, focusTween(), label = "sw")
    val col = Color(0xFF000000.toInt() or rgb)
    val ink = if (ThemeMath.luminance(rgb) > 0.45) Color.Black else Color.White
    // C36: the swatch plus a small app preview under it: a pill in this colour with a sample word in the matching ink
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            // Polish: 48 dp touch size (Android minimum), was 44 dp
            Modifier.graphicsLayer { scaleX = sc; scaleY = sc }.size(48.dp).clip(CircleShape).background(col)
                .border(if (f) DS.PictureFocusBorder else DS.Line, if (f) DS.FocusFill else Color.White.copy(alpha = 0.27f), CircleShape)
                .onFocusChanged { if (f != it.isFocused) { f = it.isFocused; onFocus?.invoke(it.isFocused) } }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (selected) AppIcon(AIcon.Check, ink, size = 22.dp)
        }
        Box(
            // Typeset: the sample word is 15 sp (was 10 sp, too small for the TV); the pill is 22 dp high to hold it
            Modifier.width(48.dp).height(22.dp).clip(RoundedCornerShape(DS.RadiusField)).background(col),
            contentAlignment = Alignment.Center
        ) { Text("Aa", color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, raw = true) }
    }
}

/** Switch row as in standard apps: title, explanation and an on/off switch. OK toggles. */
@Composable
internal fun ToggleRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)   // B-132: switch rows are rectangles
    // T-123 (DESIGN.md 4): focus = white row with dark ink
    val bgC by animateColorAsState(if (f) DS.FocusFill else Surf, focusTween(), label = "toggleBg")
    Row(
        Modifier.fillMaxWidth().widthIn(max = 760.dp).clip(shape)
            .background(bgC)
            .border(DS.Line, if (f) DS.FocusFill else DS.Hairline, shape)
            .onFocusChanged { f = it.isFocused }
            .clickable { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = if (f) DS.FocusInk else Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (desc != null) Text(desc, color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Muted, fontSize = 15.sp, lineHeight = 17.sp)
        }
        Box(
            Modifier.width(54.dp).height(30.dp).clip(RoundedCornerShape(DS.RadiusPillPercent))
                .background(if (checked) Accent1 else if (f) DS.FocusInk.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.27f)).padding(3.dp)
        ) {
            Box(Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart).size(24.dp).clip(CircleShape).background(Color.White))
        }
        Text(if (checked) "An" else "Aus", color = if (f) DS.FocusInk else if (checked) Accent2 else Muted, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
    }
}

/**
 * Dangerous action with confirmation: the first press asks, the second executes (the question expires after 4 s).
 * [danger] (default) shows the action with a red outline at rest; pass false for actions that remove nothing.
 */
@Composable
internal fun ConfirmPill(label: String, danger: Boolean = true, onConfirm: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) { if (armed) { kotlinx.coroutines.delay(4000); armed = false } }
    PillButton(if (armed) "Wirklich? OK zum Bestätigen" else label, light = armed, danger = danger) {
        if (armed) { armed = false; onConfirm() } else armed = true
    }
}

private fun appVersion(ctx: Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"

/** Selection row in the same style as ToggleRow: title left, current value right, OK opens the list. */
@Composable
internal fun SelectRow(label: String, value: String, options: List<String>, selected: Int, active: Boolean = false, onPick: (Int) -> Unit) {
    var f by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)   // B-132: select rows are rectangles
    val bgC by animateColorAsState(if (f) DS.FocusFill else Surf, focusTween(), label = "selectBg")
    Box {
        Row(
            Modifier.fillMaxWidth().widthIn(max = 760.dp).clip(shape)
                .background(bgC)
                .border(DS.Line, if (f) DS.FocusFill else DS.Hairline, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable { open = true }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(label, color = if (f) DS.FocusInk else Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
            Text(value, color = if (f) DS.FocusInk else if (active) Accent2 else DS.TextSoft, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 380.dp))
            AppIcon(AIcon.Caret, if (f) DS.FocusInk else Muted, size = 18.dp)
        }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
}

/** Number pad for the PIN: arrow keys + OK or directly the digit keys of the remote. */
@Composable
internal fun PinPad(title: String, hint: String?, error: String?, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { start.requestFocus() } }
    LaunchedEffect(pin) { if (pin.length == 4) { val p = pin; pin = ""; onSubmit(p) } }
    BackHandler { onCancel() }
    fun add(d: Char) { if (pin.length < 4) pin += d }
    Column(
        Modifier.onPreviewKeyEvent { e ->
            val ne = e.nativeKeyEvent
            if (ne.action != android.view.KeyEvent.ACTION_DOWN) false
            else {
                val kc = ne.keyCode
                val d = when {
                    kc in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9 -> '0' + (kc - android.view.KeyEvent.KEYCODE_0)
                    kc in android.view.KeyEvent.KEYCODE_NUMPAD_0..android.view.KeyEvent.KEYCODE_NUMPAD_9 -> '0' + (kc - android.view.KeyEvent.KEYCODE_NUMPAD_0)
                    else -> null
                }
                if (d != null) { add(d); true } else false
            }
        },
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (hint != null) Hint(hint)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(4) { i ->
                Box(Modifier.size(22.dp).clip(CircleShape).background(if (i < pin.length) Accent2 else DS.Overlay3))
            }
            if (error != null) Text(error, color = DS.Error, fontSize = 15.sp)
        }
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "DEL", "0", "ESC")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { k ->
                    val ic = when (k) { "DEL" -> AIcon.Backspace; "ESC" -> AIcon.Close; else -> null }
                    SmallPill(if (ic != null) "" else k, Modifier.width(78.dp).then(if (k == "5") Modifier.focusRequester(start) else Modifier), icon = ic) {
                        when (k) {
                            "DEL" -> pin = pin.dropLast(1)
                            "ESC" -> onCancel()
                            else -> add(k[0])
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionPage(ctx: Context) {
    val langOpts = listOf("Automatisch (Gerät)") + I18nCore.NATIVE
    val li = if (General.lang.isBlank()) 0 else I18nCore.CODES.indexOf(General.lang) + 1
    SectionTitle("Sprache")
    SelectRow("Sprache der App", if (li == 0) "Automatisch (Gerät)" else I18nCore.NATIVE[li - 1], langOpts, li) {
        General.setLang(ctx, if (it == 0) "" else I18nCore.CODES[it - 1])
    }
    Hint("Alle Menüs und Hinweise erscheinen in dieser Sprache. Beschreibungen, Besetzung und Titel-Infos kommen von TMDB und werden in derselben Sprache geladen, sobald du einen Titel öffnest. Namen von Sendern, Filmen und Kategorien stammen von deinem Anbieter und bleiben unverändert.")
    SectionTitle("Uhrzeit")
    val fmts = listOf("Automatisch (Gerät)", "24 Stunden (14:30)", "12 Stunden (2:30 PM)")
    SelectRow("Zeitformat", fmts[General.timeFmt], fmts, General.timeFmt) { General.setTimeFmt(ctx, it) }
    val zoneOpts = SettingsLogic.ZONES.map { if (it.id.isEmpty()) "Systemzeit (Gerät: " + java.util.TimeZone.getDefault().id + ")" else it.label }
    val zi = SettingsLogic.ZONES.indexOfFirst { it.id == General.tzId }.coerceAtLeast(0)
    SelectRow("Zeitzone", zoneOpts[zi], zoneOpts, zi) { General.setTz(ctx, SettingsLogic.ZONES[it].id) }
    Text("Uhrzeit jetzt: " + hhmm(System.currentTimeMillis() / 1000), color = Accent2, fontSize = 16.sp)
    Hint("Gilt für alle Uhrzeiten, zum Beispiel im TV-Guide und in der Live-TV-Infoleiste. „Systemzeit“ nutzt die Einstellung deines Geräts. Zeigt die App Uhrzeiten falsch an, steht dein Fernseher vermutlich auf UTC; wähle dann hier deine Zeitzone.")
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
    val hiddenCount by produceState(0, Parental.version, src, hideNow) {
        value = if (hideNow) 0 else withContext(Dispatchers.Default) { src.count { ParentalLogic.isAdult(it.group, it.title) } }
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
            ToggleRow(
                "Inhalte für Erwachsene ausblenden",
                "Blendet Kategorien und Titel mit Begriffen wie XXX, Adult oder 18+ in der ganzen App aus: Startseite, Suche, Listen und Live-TV.",
                Parental.hideAdult
            ) { Parental.setHide(ctx, it) }
            if (Parental.hideAdult) Text("Der Schutz ist aktiv.", color = Accent2, fontSize = 15.sp)
            else Text(if (hiddenCount > 0) "$hiddenCount Einträge in deiner Playlist würden ausgeblendet." else "Kein Erwachsenen-Inhalt erkannt.", color = Muted, fontSize = 15.sp)
            // Only adult content off the home pages; Live TV, categories and search keep it
            if (!Parental.hideAdult) ToggleRow(
                "Erwachsenen-Inhalte nie auf den Startseiten",
                "Zeigt Titel und Sender für Erwachsene nie in den Reihen der Startseiten (Start, Filme, Serien), auch nicht unter „Zuletzt geschaut“ oder „Weiter schauen“. In Live TV, in den Kategorien und in der Suche bleiben sie erreichbar.",
                Parental.homeHide
            ) { Parental.setHomeHide(ctx, it) }
            PrivateCatsSection(ctx)
            SectionTitle("PIN")
            Text(if (Parental.pinSet) "PIN ist gesetzt" else "Keine PIN gesetzt", color = if (Parental.pinSet) Accent2 else Muted, fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // #82: changing an existing PIN asks for the current PIN first (step 5), like removing it
                PillButton(if (Parental.pinSet) "PIN ändern" else "PIN festlegen", light = !Parental.pinSet) { err = null; step = if (Parental.pinSet) 5 else 2 }
                if (Parental.pinSet) PillButton("PIN entfernen") { err = null; step = 4 }
            }
            Hint("Mit einer PIN lässt sich der Schutz nur nach Eingabe der PIN ändern. Die Erkennung arbeitet mit Stichwörtern in Kategorie- und Titelnamen und ist kein vollständiger Filter. Beim Zurücksetzen aller Einstellungen bleibt die PIN erhalten.")
        }
    }
}

@Composable
private fun GeneralPage(ctx: Context) {
    var tick by remember { mutableIntStateOf(0) }
    SectionTitle("Start")
    ToggleRow(
        "Beim Einschalten des Geräts öffnen",
        "IPVIO Stream startet automatisch, sobald der Fernseher oder die Box hochgefahren ist.",
        General.autoStart
    ) { on ->
        General.setAutoStart(ctx, on)
        if (on && !canStartFromBoot(ctx)) openOverlaySettings(ctx)
    }
    val granted = remember(tick, General.autoStart) { canStartFromBoot(ctx) }
    if (General.autoStart) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconLabel(
                if (granted) AIcon.Check else AIcon.Warning,
                if (granted) "Berechtigung erteilt" else "Berechtigung „Über anderen Apps einblenden“ fehlt",
                if (granted) DS.Success else DS.Warning, 15.sp, iconSize = 16.dp, maxLines = 2
            )
            if (!granted) SmallPill("Einstellung öffnen") { openOverlaySettings(ctx) }
            SmallPill("Prüfen") { tick++; reportOverlayState(ctx) }
        }
        Hint("Ab Android 10 erlaubt das System den Autostart nur mit dieser Berechtigung. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren den Autostart trotzdem; das kann die App nicht ändern.")
    }
    val tabs = listOf("Start", "Filme", "Serien", "Live TV", "Suche")
    val shown = SettingsLogic.resolveStartTab(General.startTab, AppSettings.menuOrder.toList(), AppSettings.menuHidden.toList())
    SelectRow("Startseite", tabs[shown], tabs, shown) { General.setStartTab(ctx, it) }
    Hint("Diese Seite öffnet sich beim Start der App. Versteckte Menüpunkte sind nicht wählbar.")
    ToggleRow("Letzten Sender beim Start abspielen", "Wenn du zuletzt Live TV gesehen hast, läuft dieser Sender direkt nach dem Start.", General.resumeLive) { General.setResumeLive(ctx, it) }
    // #210: a fixed start channel instead of the last one
    run {
        val chosen = remember(General.startChannel) { PlaylistStore.channels.firstOrNull { it.id == General.startChannel } }
        if (chosen != null) {
            Hint(Lang.tr("Startsender: {0}").replace("{0}", chosen.title) + ". " + Lang.tr("Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast."))
            PillButton("Startsender entfernen") { General.setStartChannel(ctx, "") }
        } else Hint("Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.")
    }
    ToggleRow("Letzten Film / letzte Serie beim Start fortsetzen", "Wenn du zuletzt einen Film oder eine Serie gesehen hast, läuft sie nach dem Start an der gemerkten Stelle weiter (bei einer fertigen Folge mit der nächsten).", General.resumeVod) { General.setResumeVod(ctx, it) }
    ToggleRow("Filme und Serien direkt zu den Kategorien", "„Filme“ und „Serien“ im Menü öffnen sofort die Kategorien statt der Startseite des Bereichs. Zurück führt zur Startseite des Bereichs.", General.vodCats) { General.setVodCats(ctx, it) }

    SectionTitle("Bedienung")
    ToggleRow("Tastatur des Geräts in der Suche", "Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.", AppSettings.systemKeyboard) { AppSettings.setSystemKeyboard(ctx, it) }
    ToggleRow("Beenden bestätigen", "Auf der Startseite muss „Zurück“ zweimal gedrückt werden, damit die App nicht aus Versehen schließt.", General.confirmExit) { General.setConfirmExit(ctx, it) }
    // #95: the device's screensaver or sleep timer is blocked while the app is open (window flag, see ScreenAwake)
    ToggleRow("Bildschirm beim Stöbern wach halten", "An: Der Fernseher geht nicht in den Bildschirmschoner oder Ruhezustand, solange die App offen ist. Aus: nur während der Wiedergabe.", General.keepAwakeBrowse) { General.setKeepAwakeBrowse(ctx, it) }
    // T-070: device performance (Automatic / Weak device / Strong device), see DevicePerfLogic
    val perfNames = listOf("Automatisch", "Schwaches Gerät", "Starkes Gerät")
    SelectRow("Geräteleistung", perfNames[DevicePerf.mode], perfNames, DevicePerf.mode) {
        // T-097: picking "Weak device" by hand also switches Movies/Series to the lighter grid view (can be switched back there)
        val was = DevicePerf.mode
        DevicePerf.set(ctx, it)
        if (DevicePerfLogic.switchesToGrid(was, it)) { BrowsePrefs.init(ctx); BrowsePrefs.set(ctx, false) }
    }
    Hint("Schwaches Gerät: keine Animationen, kein Hintergrundbild, keine Vorschau, kleinere Bilder und weniger Arbeit im Hintergrund – für Sticks und Boxen, die ruckeln. Starkes Gerät: alles an, auch bei wenig Arbeitsspeicher. Automatisch: spart bei wenig Arbeitsspeicher nur, was man nicht sieht.")
    ToggleRow("Trailer automatisch abspielen", "Auf der Detailseite startet der Trailer nach 2 Sekunden hinter dem Titel, solange die Knöpfe oben ausgewählt sind. Braucht einen TMDB-Schlüssel.", General.trailerPreview) { General.setTrailerPreview(ctx, it) }
    ToggleRow("Trailer auf der Startseite", "Auf der Startseite startet der Trailer des ausgewählten Titels nach 2 Sekunden hinter dem großen Bild. Braucht einen TMDB-Schlüssel.", General.trailerHome) { General.setTrailerHome(ctx, it) }
    ColourKeysSection(ctx)
    // Phone/tablet: landscape (the UI is built for the TV)
    if (MobilePrefs.isMobile(ctx)) {
        val act = generateSequence<Context>(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()
        ToggleRow("Auf dem Handy im Querformat", "Die App ist für den Fernseher gebaut und wirkt quer am besten. Aus: dreht mit dem Gerät. Im Player: Tippen zeigt die Steuerung, Doppeltippen links/rechts spult, in der Mitte Pause.", MobilePrefs.landscape) {
            if (act != null) MobilePrefs.set(act, it)
        }
    }
    DnsSection(ctx)
    VpnSection(ctx)
}

/** T-160c: binding of each colour key on press and on hold (TV remotes with colour keys and the phone remote). */
@Composable
private fun ColourKeysSection(ctx: Context) {
    SectionTitle("Farbtasten")
    Hint("Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.")
    val simple = ColourKeyLogic.SIMPLE
    val labels = listOf(
        "Rote Taste drücken", "Rote Taste halten", "Grüne Taste drücken", "Grüne Taste halten",
        "Gelbe Taste drücken", "Gelbe Taste halten", "Blaue Taste drücken", "Blaue Taste halten"
    )
    val binds = General.colourKeys
    for (slot in 0 until ColourKeyLogic.SLOTS) {
        val b = binds[slot]
        // A channel or a category (set on the phone) stays the first choice, so picking it again keeps it
        val keep = b.action.needsArg
        val names = (if (keep) listOf(colourLabel(b)) else emptyList()) + simple.map { it.de }
        val sel = if (keep) 0 else simple.indexOf(b.action).coerceAtLeast(0)
        SelectRow(labels[slot], names[sel], names, sel) { i ->
            if (!(keep && i == 0)) General.setColourKey(ctx, slot, ColourKeyLogic.Binding(simple[if (keep) i - 1 else i]))
        }
    }
}

/** Text of a colour key binding in Settings: the channel's title or the category name for those, else the action. */
private fun colourLabel(b: ColourKeyLogic.Binding): String = when (b.action) {
    ColourKeyLogic.Action.CHANNEL -> PlaylistStore.channels.firstOrNull { it.id == b.arg }?.title ?: b.action.de
    ColourKeyLogic.Action.CATEGORIES -> if (b.arg == "s") "Serien-Kategorien" else "Film-Kategorien"
    ColourKeyLogic.Action.CATEGORY -> ColourKeyLogic.category(b)?.second ?: b.action.de
    else -> b.action.de
}

internal fun canStartFromBoot(ctx: Context): Boolean =
    android.os.Build.VERSION.SDK_INT < 29 || android.provider.Settings.canDrawOverlays(ctx)

/** Opens the overlay permission screen; falls back to the app details and the general settings (Fire TV has no overlay screen). */
internal fun openOverlaySettings(ctx: Context) {
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    val intents = listOf(
        android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg),
        android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg),
        android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
    )
    for (i in intents) {
        try {
            ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: Exception) { /* try the next fallback */ }
    }
    AppToast.show(ctx, Lang.tr("Dieses Gerät bietet die Einstellung nicht an. Autostart funktioniert evtl. trotzdem."), true)
}

/** Shows the result of the permission check so the "Prüfen" button gives visible feedback. */
internal fun reportOverlayState(ctx: Context) {
    val msg = if (canStartFromBoot(ctx)) "Berechtigung erteilt. Der Autostart ist bereit."
    else "Berechtigung fehlt noch. Bitte „Einstellung öffnen“ wählen und IPVIO Stream erlauben."
    AppToast.show(ctx, Lang.tr(msg), true)
}

@Composable
private fun StoragePage(ctx: Context) {
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    // Sizes and deleting run in the background: the metadata folder can contain tens of thousands of files
    var sizes by remember { mutableStateOf(List(General.AREAS.size) { 0L }) }
    LaunchedEffect(tick) { sizes = withContext(Dispatchers.IO) { General.AREAS.map { General.areaSize(ctx, it) } } }
    SettingsTabs(listOf("Zwischenspeicher", "Verlauf", "Sicherung", "Downloads"), "storage") { tab ->
    if (tab == 0) {
    General.AREAS.forEachIndexed { i, a ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.width(420.dp)) {
                Text(a.name + "  ·  " + SettingsLogic.fmtBytes(sizes[i]), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(a.note, color = Muted, fontSize = 15.sp)
            }
            ConfirmPill("Leeren") { scope.launch { withContext(Dispatchers.IO) { General.clearArea(ctx, a) }; tick++ } }
        }
    }
    Text("Gesamt: " + SettingsLogic.fmtBytes(sizes.sum()), color = Accent2, fontSize = 15.sp)
    Hint("Geleerte Daten lädt die App bei Bedarf neu. Titel-Infos und Bilder erscheinen danach kurz später. Der Playlist-Zwischenspeicher macht den Start schnell; ohne ihn wartet die App auf den Download.")
    }
    if (tab == 1) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ConfirmPill("Suchverlauf löschen") { AppSettings.clearSearch(ctx) }
        ConfirmPill("Zuletzt geschaut löschen") { General.clearHistory(ctx) }
        ConfirmPill("Weiterschauen löschen") { General.clearResume(ctx) }
    }
    Hint("Meine Liste und Favoriten bleiben immer erhalten.")
    }
    if (tab == 3) DownloadsSettings(ctx)
    if (tab == 2) {
    var backupMsg by remember { mutableStateOf<String?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Sicherung erstellen") {
            scope.launch {
                val f = withContext(Dispatchers.IO) { Backup.export(ctx) }
                backupMsg = if (f != null) "Gespeichert: " + f.absolutePath else "Sicherung fehlgeschlagen."
            }
        }
        ConfirmPill("Sicherung wiederherstellen") {
            scope.launch {
                val n = withContext(Dispatchers.IO) { Backup.restore(ctx) }
                if (n >= 0) Profiles.restart(ctx) else backupMsg = "Keine gültige Sicherung gefunden."
            }
        }
    }
    // Share: save the backup to a freely chosen place (Google Drive, Downloads, USB …) or load it from there
    val saveAs = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val txt = Backup.exportText(ctx, false) ?: return@runCatching false
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(txt.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
            }
            backupMsg = if (ok) "Sicherung gespeichert." else "Sicherung fehlgeschlagen."
        }
    }
    // Same, but with playlists and logins: for the second device (contains passwords, keep the file private)
    val saveAsFull = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val txt = Backup.exportText(ctx, true) ?: return@runCatching false
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(txt.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
            }
            backupMsg = if (ok) "Sicherung gespeichert." else "Sicherung fehlgeschlagen."
        }
    }
    val loadFrom = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching -1
                    if (bytes.size > 4 * 1024 * 1024) -1 else Backup.restoreText(ctx, String(bytes, Charsets.UTF_8))
                }.getOrDefault(-1)
            }
            if (n >= 0) Profiles.restart(ctx) else backupMsg = "Keine gültige Sicherung gefunden."
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Sicherung mit Playlists speichern …") {
            try { saveAsFull.launch("ipvio_backup_full.json") }
            catch (e: Exception) { backupMsg = "Auf diesem Gerät gibt es keine Dateiauswahl. Nutze die Übertragung im WLAN." }
        }
        PillButton("Sicherung speichern unter …") {
            try { saveAs.launch("ipvio_backup.json") }
            catch (e: Exception) { backupMsg = "Auf diesem Gerät gibt es keine Dateiauswahl. Nutze „Sicherung erstellen“." }
        }
        ConfirmPill("Sicherung aus Datei laden …") {
            try { loadFrom.launch(arrayOf("*/*")) }
            catch (e: Exception) { backupMsg = "Auf diesem Gerät gibt es keine Dateiauswahl." }
        }
    }
    StatusLine(backupMsg, fontSize = 15.sp, modifier = Modifier.widthIn(max = 680.dp))
    Hint("„Speichern unter“ lässt dich den Ort wählen, zum Beispiel Google Drive, Downloads oder einen USB-Stick – so nimmst du die Sicherung auf ein anderes Gerät mit.")
    Hint("Gesichert werden Einstellungen, Favoriten, Verlauf, Weiterschauen und Profile. Playlists und Zugangsdaten sind nur in „Sicherung mit Playlists“ enthalten (die Datei enthält Passwörter, gib sie nicht weiter). Beim Wiederherstellen startet die App neu. Auf einem neuen Gerät geht das gleich beim Hinzufügen der ersten Playlist.")
    TransferSection(ctx)
    }
    }
}

@Composable
private fun MenuPage(ctx: Context) = MenuEditorPage(ctx)

@Composable
private fun PlayerPage(ctx: Context) {
    SettingsTabs(listOf("Wiedergabe", "Intro und nächste Folge", "Uhr im Bild", "Netzwerk und Bildrate", "Zusatzbild", "Quelle & Qualität"), "player") { tab ->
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
    ToggleRow("Intro überspringen anbieten", "Zeigt bei Serien einen Knopf „Intro überspringen“, wenn Intro-Zeiten bekannt sind.", AppSettings.skipIntro) {
        AppSettings.setPlayer(ctx, it, AppSettings.showInfo, AppSettings.seekStep)
    }
    ToggleRow("Intro automatisch überspringen", "Überspringt bekannte Intros ohne Rückfrage.", AppSettings.autoSkipIntro) {
        AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, AppSettings.hideSec, AppSettings.showEndTime, it)
    }
    ToggleRow("Nächste Folge automatisch", "Startet die nächste Folge nach dem Abspann von selbst.", AppSettings.autoNext) {
        AppSettings.setPlayerExtra(ctx, it, AppSettings.hideSec, AppSettings.showEndTime, AppSettings.autoSkipIntro)
    }
    ToggleRow("Abspann automatisch überspringen", "Startet die nächste Folge, sobald der Abspann beginnt. Geht nur, wenn für die Serie Abspann-Zeiten bekannt sind (TheIntroDB); sonst bleibt es beim Hinweis in den letzten 30 Sekunden.", AppSettings.autoSkipOutro) {
        AppSettings.setAutoOutro(ctx, it)
    }
    }
    if (tab == 2) {
    if (AppSettings.clockOn) { Text("Vorschau", color = Muted, fontSize = 15.sp); ClockSample() }
    ToggleRow("Uhrzeit im Bild", "Zeigt die aktuelle Uhrzeit beim Abspielen in einer Ecke (nicht, solange die Steuerleiste offen ist).", AppSettings.clockOn) {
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
        Hint("Die Uhr folgt der Zeitzone und dem 12/24-Stunden-Format aus den Einstellungen. Im Player geht es auch über Einstellungen > Uhrzeit.")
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
    }
    }
    if (tab == 3) {
    val bufNames = listOf("Automatisch", "Normal", "Groß", "Sehr groß")
    SelectRow("Puffer (bei langsamem Internet)", bufNames[AppSettings.bufferMode], bufNames, AppSettings.bufferMode) { AppSettings.setBufferMode(ctx, it) }
    Hint("Ein größerer Puffer lädt mehr Film im Voraus und verhindert Ruckeln bei schwacher Leitung; dafür dauert der Start etwas länger und es wird mehr Speicher gebraucht. „Automatisch“ beginnt normal und vergrößert den Puffer von selbst, wenn es mehrfach ruckelt (aktuell Stufe ${AppSettings.bufferLearned}). Gilt ab dem nächsten gestarteten Titel.")
    ToggleRow("Bildrate anpassen", "Passt die Bildwiederholrate des Fernsehers an den Film an (z. B. 24 Bilder), wenn der Fernseher das ohne Bildaussetzer kann. Bei Fire TV zusätzlich in den Geräteeinstellungen „Originale Bildrate anpassen“ prüfen.", AppSettings.autoFps) {
        AppSettings.setAutoFps(ctx, it)
    }
    Hint("Intro-Zeiten stammen aus der Community-Datenbank TheIntroDB und gibt es nicht für jede Serie. Die Stream-Info erscheint nur bei Filmen und Serien.")
    }
    if (tab == 4) {
    DualPrefs.init(ctx)
    SelectRow("Anordnung", DualPrefs.ARRANGE_NAMES[DualPrefs.split], DualPrefs.ARRANGE_NAMES, DualPrefs.split) { DualPrefs.set(ctx, split = it) }
    SelectRow("Fenstergröße", DualPrefs.SIZE_NAMES[DualPrefs.size], DualPrefs.SIZE_NAMES, DualPrefs.size) { DualPrefs.set(ctx, size = it) }
    SelectRow("Position", DualPrefs.CORNER_NAMES[DualPrefs.corner], DualPrefs.CORNER_NAMES, DualPrefs.corner) { DualPrefs.set(ctx, corner = it) }
    Hint("Gilt für Bild-in-Bild. Deine Auswahl wird gespeichert.")
    }
    if (tab == 5) {
    SourceSettingsSection(ctx)
    DeadLinksSection(ctx)
    }
    }
}

@Composable
private fun DesignPage(ctx: Context) {
    fun save(accent: Int = Look.accentIdx, custom: Int = Look.custom, bg: Int = Look.bgIdx, motion: Int = Look.motionChoice, scale: Int = Look.uiScale, custom2: Int = Look.custom2) =
        AppSettings.setLook(ctx, accent, custom, bg, motion, scale, custom2)
    fun col(rgb: Int) = Color(0xFF000000.toInt() or rgb)
    // Show the preview at the top right (fixed, does not scroll along); show highlighted colors only there
    DisposableEffect(Unit) {
        DesignPreview.clear(); DesignPreview.visible = true
        onDispose { DesignPreview.visible = false; DesignPreview.clear() }
    }
    // When moving on, "focus gone" may arrive only after "focus there" of the next entry: clear only the own preview
    fun hover(on: Boolean, label: String, set: () -> Unit) {
        if (on) { DesignPreview.clear(); set(); DesignPreview.label = label }
        else if (DesignPreview.label == label) DesignPreview.clear()
    }

    // Space stays on the right for the preview
    Column(Modifier.padding(end = DesignPreview.WIDTH + 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    SettingsTabs(listOf("Stil", "Farbthema", "Hintergrund", "Animationen", "Anzeigegröße", "Bildschirm anpassen", "Schriftart"), "design") { tab ->
    if (tab == 0) {
    // T-212b (issue #300, docs/design/issue-300-themes-plan.md): a style sets background, menu, home screen and cards
    // through the existing settings; the colour theme stays. Highlighting previews it and lists what changes, OK applies it.
    val current = AppSettings.styleValues()
    var marked by remember { mutableStateOf<Int?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StyleLogic.STYLES.forEach { s ->
            val name = STYLE_NAMES[s.id]
            ThemeCard(name, col(Look.BGS[s.values.bg.coerceIn(0, Look.BGS.lastIndex)].bg), Accent1, Accent2, Look.styleIdx == s.id, Modifier.weight(1f),
                onFocus = { on ->
                    if (on) marked = s.id else if (marked == s.id) marked = null
                    hover(on, Lang.tr(name)) { DesignPreview.bg = s.values.bg; DesignPreview.menuPos = s.values.menuPos }
                }) {
                AppSettings.applyStyle(ctx, s.id)
                AppToast.show(ctx, Lang.tr("Stil „{0}“ übernommen").replace("{0}", Lang.tr(name)))
            }
        }
    }
    val shown = marked ?: Look.styleIdx
    Text(STYLE_DESCRIPTIONS[StyleLogic.sanitize(shown)], color = Tok.TextMid, fontSize = DS.TextBody)
    val changes = StyleLogic.changes(current, shown)
    Text(raw = true,
        text = if (changes.isEmpty()) Lang.tr("Dieser Stil ist eingestellt.")
            else Lang.tr("Ändert: {0}").replace("{0}", changes.joinToString(" · ") { Lang.tr(styleSettingLabel(it)) }),
        color = Muted, fontSize = DS.TextHint, lineHeight = 22.sp, modifier = Modifier.widthIn(max = 680.dp))
    if (Profiles.list.size > 1 && changes.any { it.deviceWide }) Hint("Die Einstellungen der Startseite gelten für alle Profile.")
    Hint("Ein Stil stellt Anordnung, Menü, Startseite und Hintergrund ein. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.")
    }
    if (tab == 1) {
    Look.DESIGNS.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { d ->
                val a = Look.ACCENTS[d.accent.coerceIn(0, Look.ACCENTS.lastIndex)]
                val on = Look.accentIdx == d.accent && Look.bgIdx == d.bg
                ThemeCard(d.name, col(Look.BGS[d.bg.coerceIn(0, Look.BGS.lastIndex)].bg), col(a.fill), col(a.highlight), on, Modifier.weight(1f),
                    onFocus = { hover(it, Lang.tr(d.name)) { DesignPreview.accent = d.accent; DesignPreview.bg = d.bg } }) { save(accent = d.accent, bg = d.bg) }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Hint("Ein Klick stellt Farbe und Hintergrund passend ein. Darunter kannst du alles weiter von Hand ändern.")
    SectionTitle("Farbthema")
    val ids = Look.ACCENTS.indices.toList() + Look.CUSTOM
    ids.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { i ->
                if (i == Look.CUSTOM) {
                    val c2 = if (Look.custom2 >= 0) Look.custom2 else Look.autoHighRgb()
                    ThemeCard("Eigene Farben", col(Look.BGS[Look.bgIdx.coerceIn(0, Look.BGS.lastIndex)].bg), col(Look.custom), col(c2), Look.accentIdx == i, Modifier.weight(1f),
                        onFocus = { hover(it, Lang.tr("Eigene Farben")) { DesignPreview.accent = i } }) { save(accent = i) }
                } else {
                    val p = Look.ACCENTS[i]
                    ThemeCard(p.name, col(Look.BGS[Look.bgIdx.coerceIn(0, Look.BGS.lastIndex)].bg), col(p.fill), col(p.highlight), Look.accentIdx == i, Modifier.weight(1f),
                        onFocus = { hover(it, Lang.tr(p.name)) { DesignPreview.accent = i } }) { save(accent = i) }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    if (Look.accentIdx == Look.CUSTOM) {
        SectionTitle("Eigene Farben")
        // Both colors freely selectable: first select the color above, then swatch or hex code
        var slot by remember { mutableIntStateOf(0) }
        val c2 = if (Look.custom2 >= 0) Look.custom2 else Look.autoHighRgb()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("Farbe 1 · Flächen", slot == 0, listOf(col(Look.custom))) { slot = 0 }
            ChoiceChip(if (Look.custom2 >= 0) "Farbe 2 · Hervorhebung" else "Farbe 2 · automatisch", slot == 1, listOf(col(c2))) { slot = 1 }
        }
        val current = if (slot == 0) Look.custom else c2
        fun pick(rgb: Int) { if (slot == 0) save(custom = rgb) else save(custom2 = rgb) }
        Look.SWATCHES.chunked(8).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    Swatch(c, c == current, onFocus = { on ->
                        hover(on, ThemeMath.hexOf(c)) { if (slot == 0) DesignPreview.custom = c else DesignPreview.custom2 = c }
                    }) { pick(c) }
                }
            }
        }
        var hex by remember(slot, current) { mutableStateOf(ThemeMath.hexOf(current)) }
        val parsed = ThemeMath.parseHex(hex)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(240.dp)) { Field(hex, { hex = it.take(7) }, "#RRGGBB") }
            PillButton(if (parsed != null) "Übernehmen" else "Ungültig", light = parsed != null) { parsed?.let { pick(it) } }
            if (slot == 1 && Look.custom2 >= 0) PillButton("Automatisch") { save(custom2 = -1) }
        }
        if (Look.custom2 >= 0 && ThemeMath.contrast(Look.custom2, Look.BGS[Look.bgIdx.coerceIn(0, Look.BGS.lastIndex)].bg) < 3.0) {
            Text("Farbe 2 ist auf diesem Hintergrund schwer lesbar.", color = DS.Warning, fontSize = 15.sp)
        }
        Hint("Farbe 1 färbt Knöpfe, Balken und markierte Flächen – die Schrift darauf wird automatisch hell oder dunkel, damit sie lesbar bleibt. Farbe 2 färbt Hervorhebungen, Rahmen und farbige Schrift. „Automatisch“ berechnet Farbe 2 passend zu Farbe 1.")
    }

    }
    if (tab == 2) {
    Look.BGS.indices.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { i ->
                val b = Look.BGS[i]
                val a = Look.ACCENTS[Look.accentIdx.coerceIn(0, Look.ACCENTS.lastIndex)]
                ThemeCard(b.name, Color(0xFF000000.toInt() or b.bg), col(a.fill), col(a.highlight), Look.bgIdx == i, Modifier.weight(1f),
                    onFocus = { hover(it, Lang.tr(b.name)) { DesignPreview.bg = i } }) { save(bg = i) }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    }
    if (tab == 3) {
    // Round 14: choice as fields (like the colors) – highlighting shows the effect in the preview, OK adopts it
    SectionTitle("Animationen")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Look.MOTION.forEachIndexed { i, n ->
            ChoiceChip(n, Look.motionChoice == i, onFocus = { hover(it, Lang.tr(n)) { DesignPreview.motion = i } }) { save(motion = i) }
        }
    }
    // T-070: the choice is kept, but "Weak device" switches the animations off
    if (DevicePerf.reduceVisuals) Hint("Aus, solange bei „Geräteleistung“ „Schwaches Gerät“ gewählt ist (Einstellungen > Allgemein).")
    }
    if (tab == 4) {
    Look.SCALES.indices.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { i ->
                val n = Look.SCALES[i]
                ChoiceChip(n, Look.uiScale == i, onFocus = { hover(it, Lang.tr(n)) { DesignPreview.scale = i } }) { save(scale = i) }
            }
        }
    }
    val cfg = LocalConfiguration.current
    val factor = ThemeMath.uiFactor(Look.uiScale, cfg.screenWidthDp, cfg.screenHeightDp)
    Hint("Oberfläche aktuell ×" + String.format(java.util.Locale.US, "%.2f", factor) + " (Bildschirm " + cfg.screenWidthDp + " dp breit).")
    Hint("Standard ist 85 %: mehr Inhalt, Elemente bleiben gut lesbar. „Automatisch“ vergrößert die App auf sehr breiten Bildschirmen.")
    Hint("Animationen „Aus“ schaltet die Vergrößerung beim Fokus ab, „Dezent“ macht sie schwächer. Das schont schwache Geräte.")

    }
    if (tab == 5) {
    var calibrate by remember { mutableStateOf(false) }
    PillButton("Bildschirmrand einstellen", light = true, icon = AIcon.Sliders) { calibrate = true }
    Hint("Zeigt einen Rahmen mit vier Ecken am Fernseher: Stelle den Rand ein, bis alle vier Ecken sichtbar sind. Hilft, wenn dein Fernseher Menü oder Texte am Rand abschneidet.")
    if (calibrate) FitCalibration { calibrate = false }
    ToggleRow("Uhr anzeigen", null, General.showClock) { General.setShowClock(ctx, it) }
    }
    if (tab == 6) {
    General.FONTS.indices.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { i ->
                val n = General.FONTS[i]
                ChoiceChip(n, General.fontIdx == i, onFocus = { hover(it, Lang.tr(n)) { DesignPreview.font = i } }) { General.setFont(ctx, i) }
            }
        }
    }
    Hint("Outfit (Standard) und Inter sind in die App eingebaut, die übrigen Schriften stammen von deinem Gerät.")
    SectionTitle("Schriftgröße")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        General.TEXT_SCALES.forEachIndexed { i, n ->
            ChoiceChip(n, General.textScaleIdx == i, onFocus = { hover(it, Lang.tr(n)) { DesignPreview.textScale = i } }) { General.setTextScale(ctx, i) }
        }
    }
    Hint("Fünf klare Systemschriften, die auf jedem Gerät vorhanden sind. Die Schriftgröße wirkt zusätzlich zur Anzeigegröße.")
    }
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
        "Metadaten" to (if (MetaRepo.enabled()) (if (Classifier.running) "lädt ${Classifier.progress}/${Classifier.total}" else "aktiv") else "kein TMDB-Schlüssel"),
        "Speicher" to (Mem.totalMb(ctx).toString() + " MB · " + listOf("wenig", "mittel", "viel")[Mem.tier(ctx)]),
        "Letzter Fehler" to err,
        "Fehler seit Start" to Diag.errorCount.toString(),
        "Log" to Diag.history.joinToString("\n") { DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it.first)) + "  " + it.second },
        "Bildschirm wach" to (if (ScreenAwake.isOn) Lang.tr("an") + " (" + ScreenAwake.reasons + ")" else Lang.tr("aus")) +
            ScreenAwake.history.joinToString("") {
                "\n" + DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it.first)) + "  " +
                    (if (it.second == "aus") Lang.tr("aus") else Lang.tr("an") + it.second.removePrefix("an"))
            },
        "Weiterschauen" to (ResumeLog.also { it.init(ctx) }.lines.take(12).joinToString("\n") { ResumeLog.display(it) }.ifBlank { "noch nichts gemerkt" }),
        "Letzter Absturz" to (CrashLog.last(ctx)?.let { it.first + "  (" + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it.second)) + ")" } ?: "keiner")
    )
}

/** T-212b: German keys of the style names and descriptions, by style id (see [StyleLogic.STYLES]). */
private val STYLE_NAMES = listOf("IPVIO", "Minimal", "Modern dunkel")
private val STYLE_DESCRIPTIONS = listOf(
    "Der Standard: große Vorschau, Menü links, Tiefblau.",
    "Ruhig: klassische Startseite, stehendes Banner, ohne Trailer, Graphit.",
    "Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz."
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
    Hint("Der Bericht enthält keine Adressen, Benutzernamen oder Passwörter. „Bericht kopieren“ legt ihn nur in die Zwischenablage des Fernsehers. Zum Schicken am Handy nutze „Am Handy öffnen“.")
    // T-079: the whole report is one focus stop. Up and Down scroll it; at the top or the bottom the focus leaves the box.
    // Before, every line was a focus stop, so the remote needed many presses to get to the end.
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var logFocused by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth().height(380.dp)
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
    TrackSettingsSection(ctx)
    AudioLevelSettingsSection(ctx)
    // Round 14: subtitle style with live preview. Highlighting shows the effect immediately in the picture above, OK adopts it.
    // Typeset: section heading like the others (26 sp, SectionTitle), was a 20 sp text
    SectionTitle("Untertitel-Stil")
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
    SubChoiceRow("Rand", SubStyle.EDGES, AppSettings.subEdge, { i -> pEdge = i }) { setSub(edge = it) }
    Hint("Rand: „Schatten“ legt einen weichen dunklen Schatten unter die Schrift, „Kontur“ zeichnet einen schwarzen Rand rundherum (besser lesbar auf hellem Bild), „Kein“ lässt die Schrift pur.")
}

/** A row of choice fields; [onProbe] gets the highlighted entry (null = none highlighted). */
@Composable
private fun SubChoiceRow(title: String, names: List<String>, selected: Int, onProbe: (Int?) -> Unit, onPick: (Int) -> Unit) {
    Text(title, color = Muted, fontSize = 15.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        names.forEachIndexed { i, n ->
            ChoiceChip(n, selected == i, onFocus = { on -> if (on) onProbe(i) else onProbe(null) }) { onPick(i) }
        }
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
    SettingsTabs(listOf("Sprachen der Inhalte", "Gruppen ignorieren", "Kategorien ein- und ausblenden", "Automatische Genres"), "filter") { tab ->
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
            else -> GenresFilterBlock(ctx)
        }
    }
}

/** Automatic genres (TMDB), as a tab of the filter page. */
@Composable
private fun GenresFilterBlock(ctx: Context) {
    ToggleRow("Automatische Genres", "Aus = Kategorien deines Anbieters (Standard). Umschalten geht auch direkt in der Ansicht „Kategorien“.", AppSettings.ipvioFilter) { AppSettings.set(ctx, it) }
    val all = PlaylistStore.channels
    // T-108 (E19): database mode: the whole playlist, not the window in memory
    val vod = remember(all) { PlaylistStore.dbVodTotal ?: all.count { it.kind != Kind.LIVE } }
    if (!Classifier.supported(vod)) Hint("Deine Bibliothek ist für automatische Genres zu groß (über 60.000 Filme und Serien). Es werden die Kategorien deines Anbieters verwendet. Blende unter „Playlists“ > „Sprachen der Inhalte“ Sprachen aus, die du nicht brauchst – dann passt es wieder.")
    Hint("Automatische Genres sortieren Titel nach Genre (Anime = Animation aus Japan). Beim ersten Mal dauert das einige Minuten, danach ist alles gespeichert. Aus = die Kategorien deines Anbieters in der Reihenfolge deines Anbieters. In der Ansicht „Kategorien“ kannst du jederzeit zwischen beiden wechseln.")
    if (!MetaRepo.enabled()) Text("Automatische Genres brauchen einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).", color = DS.Error, fontSize = 15.sp)
    if (Classifier.running) Text("${Classifier.phase} werden geladen … ${Classifier.progress} / ${Classifier.total}", color = Accent2, fontSize = 15.sp)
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
    if (!d.pending) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Übernehmen", light = true, icon = AIcon.Check) { d.onApply() }
        PillButton("Verwerfen") { d.onDiscard() }
        Text(Lang.tr("Ignoriert") + ": " + d.keys.size, color = Muted, fontSize = 15.sp, raw = true)
    }
}

/**
 * Categories of movies, series and Live TV (Wishbox): hide single categories, or switch all off and only the wanted ones
 * back on (as in TiviMate). Uses the "ignore" store, so hidden categories disappear everywhere without reloading.
 * Each type is collapsed at first: a playlist can have hundreds of categories.
 */
@Composable
private fun CategoryFilterSection(d: IgnoreDraft) {
    // Keyed on the unfiltered list: switching categories must not start a new count over the whole playlist
    val rawAll = PlaylistStore.unfilteredChannels()
    val groups by produceState<Map<Kind, List<Pair<String, Int>>>>(emptyMap(), rawAll, PlaylistStore.langCounts) {
        value = withContext(Dispatchers.Default) {
            val raw = PlaylistStore.unfilteredChannels()
            val out = LinkedHashMap<Kind, List<Pair<String, Int>>>()
            for (k in listOf(Kind.MOVIE, Kind.SERIES, Kind.LIVE)) {
                val m = HashMap<String, Int>()
                for (i in raw) if (i.kind == k && i.group.isNotBlank()) m[i.group] = (m[i.group] ?: 0) + 1
                out[k] = m.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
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
    Field(query, { query = it }, "Kategorien suchen, z. B. EU | DE")
    val hits = remember(groups, query) {
        val m = GroupSearch.matcher(query)
        if (m == null) null else groups.mapValues { (_, l) -> l.filter { m(it.first) } }
    }
    if (hits != null) { CategorySearchHits(hits, names, d); return }
    var open by remember { mutableStateOf<Kind?>(null) }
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
        if (open == kind) for ((g, n) in list) {
            val key = IgnoredGroups.groupKey(kind, g)
            ToggleRow(g, n.toString() + " " + Lang.tr("Titel"), key !in d.keys) { on -> d.onEdit(if (on) d.keys - key else d.keys + key) }
        }
    }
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
    var shown = 0
    for ((kind, list) in hits) {
        if (list.isEmpty() || shown >= MAX_SEARCH_ROWS) continue
        SectionTitle(names.getValue(kind))
        for ((g, n) in list) {
            if (shown >= MAX_SEARCH_ROWS) break
            shown++
            val key = IgnoredGroups.groupKey(kind, g)
            ToggleRow(g, n.toString() + " " + Lang.tr("Titel"), key !in d.keys) { on -> d.onEdit(if (on) d.keys - key else d.keys + key) }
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
    // Counting over the whole (unfiltered) list in the background, keyed on that list (not on the filtered one)
    val rawAll = PlaylistStore.unfilteredChannels()
    val stats by produceState<Map<Kind, List<Pair<String, Int>>>>(emptyMap(), rawAll, PlaylistStore.langCounts) {
        value = withContext(Dispatchers.Default) {
            val raw = PlaylistStore.unfilteredChannels()
            val out = LinkedHashMap<Kind, List<Pair<String, Int>>>()
            for (k in listOf(Kind.MOVIE, Kind.SERIES, Kind.LIVE)) {
                val m = HashMap<String, Int>()
                for (i in raw) if (i.kind == k) { val t = IgnoredGroups.tagOf(i); m[t] = (m[t] ?: 0) + 1 }
                out[k] = m.entries.sortedWith(compareBy<Map.Entry<String, Int>>({ it.key.isEmpty() }, { -it.value })).take(40).map { it.key to it.value }
            }
            out
        }
    }
    Hint("Titel und Sender sind nach der Kennung deines Anbieters gebündelt (z. B. „TR |“, „[EN]“, „AR:“). Schalte Bündel aus, die du nicht brauchst: Sie verschwinden sofort überall, ohne die Playlist neu zu laden. Ausgeschaltet heißt ignoriert. Hilft dort, wo der Sprachfilter eine Kennung nicht erkennt.")
    if (stats.isEmpty() || stats.values.all { it.isEmpty() }) { Hint("Noch keine Playlist geladen."); return }
    IgnoreDraftBar(d)
    if (d.keys.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Alle wieder einschalten", icon = AIcon.Check) { d.onEdit(emptySet()) }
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
    fun apply() {
        // Never hide everything: the playlist would be empty and you could hardly get back
        if (list.isNotEmpty() && list.all { it.first in draft }) { warn = true; big = false; return }
        warn = false
        // Very large selection: allowed, but with a notice (if memory gets too tight, the old selection stays active)
        big = !PlaylistStore.fits(draft)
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
        if (changed) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillButton("Übernehmen und laden", light = true, icon = AIcon.Check) { apply() }
            PillButton("Verwerfen") { edit(hidden) }
            val n = list.count { it.first !in draft }
            Text("$n von ${list.size} Sprachen gewählt", color = Muted, fontSize = 15.sp)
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
    // Typeset: section heading like the others (26 sp, SectionTitle), was a 20 sp text
    SectionTitle("TV-Programm (EPG)")
    Text("Programm bei $xtream von ${counts.first} Sendern möglich", color = Muted, fontSize = 15.sp)
    Text("XMLTV: ${Xmltv.status}", color = Accent2, fontSize = 15.sp)
    ToggleRow("Vorschau im TV-Guide", "OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.", LiveSettings.guidePreview) { LiveSettings.setGuidePreview(ctx, it) }
    if (DevicePerf.reduceVisuals) Hint("Aus, solange bei „Geräteleistung“ „Schwaches Gerät“ gewählt ist (Einstellungen > Allgemein).")
    ToggleRow("Genre-Kategorien in Live TV", "Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.", LiveSettings.genres) { LiveSettings.setGenres(ctx, it) }
    ToggleRow("Sender-Qualitäten bündeln", "Derselbe Sender in 8K, 4K, FHD, HD und SD erscheint als eine Zeile. OK startet die beste Qualität, die anderen wählst du im Menü des Senders (OK gedrückt halten).", General.bundleLive) { General.setBundleLive(ctx, it) }
    val rowSizes = listOf("Klein", "Normal", "Groß")
    SelectRow("Senderzeilen", rowSizes[General.channelRowSize], rowSizes, General.channelRowSize) { General.setChannelRowSize(ctx, it) }
    Hint("Kleinere Zeilen zeigen mehr Sender auf einmal, das hilft auf großen Fernsehern. Größere Zeilen lassen sich aus der Ferne leichter lesen.")
    Hint("Die App sucht die Programmdaten automatisch (Xtream-Schnittstelle oder XMLTV-Adresse aus der Playlist). Wenn dein Anbieter eine eigene XMLTV-Adresse nennt, trage sie hier ein.")
    Field(url, { url = it }, "https://…/xmltv.php?username=…&password=…")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("Speichern & laden", light = true) {
            Xmltv.setCustom(ctx, url)
            Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
        }
        // T-093: a reload by hand always downloads the guide again (the stored copy is skipped)
        PillButton("Neu laden") { Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true) }
    }
    // T-153: own guide as fallback or first, guide logos, own choice per channel
    Hint("Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.")
    ToggleRow("Eigenen TV-Guide zuerst verwenden", "Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.", Xmltv.ownFirst) {
        Xmltv.setOwnFirst(ctx, it)
        Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
    }
    ToggleRow("Logos aus dem TV-Guide bevorzugen", "Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.", Xmltv.preferGuideLogos) { Xmltv.setPreferGuideLogos(ctx, it) }
    Hint("Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.")
    Spacer(Modifier.height(4.dp))
    Text("Favoriten: ${Library.favs.size} Sender · ${CatFavs.list.size} Kategorien", color = Color.White, fontSize = 17.sp)
    Hint("Sender als Favorit: auf dem Sender OK gedrückt halten > „Zu Favoriten“. Kategorie als Favorit: auf der Kategorie OK gedrückt halten.")
    ChannelListsSection(ctx)
    CatchupSection()
    LiveBufferSection(ctx)
    PlayerButtonsSection(ctx)   // T-062
    ReminderSettingsSection(ctx)
}

@Composable
private fun PlaylistPage(ctx: Context, onAdd: () -> Unit, reload: () -> Unit, onFilter: () -> Unit) {
    val scope = rememberCoroutineScope()
    // Index of the playlist in the edit window (-1 = closed)
    var editing by remember { mutableIntStateOf(-1) }
    PlaylistStore.savedUrl(ctx)
    if (Secrets.plainFallback) Hint("Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.")
    Text("Meine Playlists (${PlaylistStore.lists.size})", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    PlaylistStore.lists.forEachIndexed { i, pl ->
        val isActive = i == PlaylistStore.active
        val shown = PlaylistStore.isShown(i)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusCard)).background(if (isActive) DS.Overlay2 else DS.Overlay1).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(pl.name + if (isActive) "  ·  " + Lang.tr("Hauptliste") else if (shown) "  ·  " + Lang.tr("zusätzlich angezeigt") else "", color = if (isActive || shown) Accent2 else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true)
                // Source type and content mode, visible without opening the edit window (a "Live TV only" list has no movies)
                val srcType = when { StalkerLogic.parse(pl.url) != null -> "Stalker"; XtreamLogic.fromUrl(pl.url) != null -> "Xtream"; else -> "M3U" }
                val plMode = PlaylistMode.version.let { PlaylistMode.get(ctx, pl.url) }   // version: redraw after a change
                Text(PlaylistStore.hostOf(pl.url) + "  ·  " + srcType + (if (plMode != PlaylistMode.ALL) "  ·  " + Lang.tr(PlaylistMode.labels[plMode]) else ""),
                    color = if (plMode != PlaylistMode.ALL) Accent2 else Muted, fontSize = 15.sp, maxLines = 1, raw = true)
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
                val nb = PlaylistStore.backups(ctx, pl.url).size
                if (nb > 0) Text("Backup-Server: $nb", color = Muted, fontSize = 15.sp, maxLines = 1)
                val down = PlaylistStore.downServers(ctx, pl.url)
                if (down.isNotEmpty()) Text("Nicht erreichbar: " + down.joinToString(", "), color = DS.Error, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            // Reload and Edit; everything else is in the edit window (T-048)
            if (PlaylistStore.reloadingOther == pl.url) Text("Wird neu geladen …", color = Accent2, fontSize = 15.sp)
            // Download this playlist again (the main list is reloaded where it is; another one is refreshed in the background)
            // Content mode not "all": one press loads movies and series again (same steps as "Apply" in the edit window)
            if (PlaylistMode.version.let { PlaylistMode.get(ctx, pl.url) } != PlaylistMode.ALL) SmallPill("Alle Inhalte zeigen") {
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
    // T-082: edit the playlists (name, main server, backup servers, content) on the phone
    var phoneEdit by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton("+ Weitere Playlist hinzufügen", light = true) { onAdd() }
        PillButton("Aktive Playlist neu laden", icon = AIcon.Refresh) { reload() }
        PillButton("Mit Handy bearbeiten", light = true) { phoneEdit = true }
    }
    // T-100: live status of the reload right below the buttons (the full loading screen does not appear while a list is shown)
    PlaylistLoadInline()
    PlaylistStore.refreshError?.let { Text(Lang.tr("Aktualisierung fehlgeschlagen: {0}").replace("{0}", Lang.tr(it)), color = DS.Error, fontSize = 15.sp, raw = true) }
    // Stored list broken or incomplete (e.g. a cut-off download): forget everything stored and download it again
    if (PlaylistStore.lists.isNotEmpty()) {
        ConfirmPill("Playlist komplett neu laden") { scope.launch { PlaylistStore.reloadFromScratch(ctx) } }
        PillButton("Mit Handy bearbeiten", light = true) { phoneEdit = true }
        Hint("Verwirft alles, was für die aktive Playlist gespeichert ist, und lädt sie neu vom Anbieter. Hilft, wenn Kategorien oder Sender fehlen. Name, Backup-Server und Sprachauswahl bleiben erhalten.")
    }
    if (phoneEdit) PhoneEditDialog { phoneEdit = false }
    // The language filter lives on the filter page now (Genres & categories), together with the other filters
    SectionTitle("Sprachen der Inhalte")
    Hint("Welche Sprachen geladen werden und welche Gruppen und Kategorien ausgeblendet sind, stellst du auf der Seite Genres & Kategorien ein.")
    // T-109c: the question for languages and categories when a playlist is added (off by default)
    ToggleRow("Inhalte vor dem Laden wählen", "Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.", AppSettings.chooseContent) {
        AppSettings.setChooseContent(ctx, it)
    }
    // T-109d: Xtream only; the question comes at once and the download takes only the chosen categories (off: the whole list loads while you choose)
    if (AppSettings.chooseContent) ToggleRow("Nur gewählte Kategorien herunterladen", "Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.", AppSettings.chooseOnlyDownload) {
        AppSettings.setChooseOnlyDownload(ctx, it)
    }
    SectionTitle("Serien")
    ToggleRow("Staffeln zusammenfassen", "Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.", AppSettings.mergeSeasons) {
        AppSettings.setMergeSeasons(ctx, it)
        LangFilter.setAndApply(ctx, LangFilter.hidden)   // read the stored list again with the new option
    }
    PillButton("Sprachen der Inhalte öffnen", icon = AIcon.Globe) { onFilter() }
    SectionTitle("Automatisch aktualisieren")
    Hint("Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.")
    val modes = listOf("Bei jedem Start", "Alle paar Stunden", "Täglich", "Wöchentlich", "Nur von Hand")
    SelectRow("Playlist aktualisieren", modes[General.refreshMode], modes, General.refreshMode) { General.setPlan(ctx, mode = it) }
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
    val nowMs = System.currentTimeMillis()
    Text(
        "Zuletzt aktualisiert: " + (if (General.lastRefresh > 0) dayLabel(General.lastRefresh / 1000) + " " + hhmm(General.lastRefresh / 1000) else "noch nie"),
        color = Muted, fontSize = 15.sp
    )
    SettingsLogic.nextDue(General.plan(), General.lastRefresh, nowMs, General.zone())?.let {
        Text("Nächste Aktualisierung: " + dayLabel(it / 1000) + " " + hhmm(it / 1000), color = Accent2, fontSize = 15.sp)
    }
    Hint("„Bei jedem Start“ lädt die Playlist bei jedem Öffnen der App. Die geplanten Varianten laufen auch im Hintergrund, solange das Gerät eingeschaltet und online ist, und holen verpasste Termine beim nächsten Start nach. „Nur von Hand“ nutzt immer den gespeicherten Stand; Neu laden geht jederzeit mit dem Knopf oben. Die Uhrzeit richtet sich nach deiner Zeitzone unter „Sprache & Region“.")
    Hint("Läuft gerade ein Film oder Sender, wartet die Aktualisierung, bis du fertig bist – so ruckelt nichts.")
    Hint("Zugangsdaten werden nur auf diesem Gerät gespeichert und hier nicht angezeigt. Es ist immer eine Playlist aktiv. Mit „Zur Hauptliste machen“ wechselst du die Liste.")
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
    // T-079: PIN flow of one profile: 0 = current PIN (change only), 1 = new PIN, 2 = repeat it
    var pinFor by remember { mutableIntStateOf(-1) }
    var pinStep by remember { mutableIntStateOf(1) }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var pinMsg by remember { mutableStateOf<String?>(null) }
    // "Switch" to a profile with a PIN asks for that PIN first
    var enterFor by remember { mutableIntStateOf(-1) }
    var enterMsg by remember { mutableStateOf<String?>(null) }
    Profiles.list.toList().forEach { p ->
        val isActive = p.id == Profiles.active
        // Layout: the name on its own line, the actions underneath (scrolls sideways when they do not fit, e.g. on a phone)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusCard)).background(if (isActive) DS.Overlay2 else DS.Overlay1).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                androidx.compose.foundation.text.BasicText(
                    Profiles.displayName(p) + if (isActive) "  ·  " + Lang.tr("aktiv") else "",
                    modifier = Modifier.weight(1f),
                    style = androidx.compose.ui.text.TextStyle(color = if (isActive) Accent2 else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (Parental.hasPinFor(ctx, p.id)) AppIcon(AIcon.Lock, Accent2, size = 22.dp)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isActive) SmallPill("Wechseln") { if (Parental.hasPinFor(ctx, p.id)) { enterFor = p.id; enterMsg = null } else Profiles.switchTo(ctx, p.id) }
                SmallPill("Umbenennen") { editing = p.id; name = p.name }
                SmallPill(if (Parental.hasPinFor(ctx, p.id)) "PIN ändern" else "PIN hinzufügen") {
                    pinFor = p.id; pinStep = if (Parental.hasPinFor(ctx, p.id)) 0 else 1; firstPin = null; pinMsg = null
                }
                if (!isActive && p.id != 0) ConfirmPill("Löschen") { Profiles.remove(ctx, p.id) }
            }
        }
    }
    if (editing >= 0) {
        Field(name, { name = it }, "Name des Profils")
        PillButton("Name speichern", light = true) { Profiles.rename(ctx, editing, name); editing = -1 }
    }
    // T-079: the PIN is set per profile with its own button (not right after "Add profile")
    if (Profiles.list.size < Profiles.MAX) PillButton("Profil hinzufügen") { Profiles.add(ctx) }
    Hint("Ein Profil mit PIN lässt sich nur mit dieser PIN öffnen. Die PIN setzt du bei dem Profil mit „PIN hinzufügen“. Das Schloss zeigt, welche Profile eine PIN haben.")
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
    Hint("Beim Wechseln startet die App kurz neu.")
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
    var mdbKey by remember { mutableStateOf("") }
    var mdbStatus by remember { mutableStateOf("") }
    var mdbBusy by remember { mutableStateOf(false) }
    // Phone entry first: the button must be visible without scrolling (its QR block appears right below it)
    ApiKeysPhoneEntry(ctx) { got ->
        // Keep the keys the phone did not send, store the rest; "Speichern und prüfen" then checks them as usual
        got["tmdb"]?.let { tmdb = Config.clean(it); tmdbStatus = "" }
        got["omdb"]?.let { omdb = Config.clean(it); omdbStatus = "" }
        got["os"]?.let { osKey = it; osStatus = "" }
        got["sd"]?.let { sdKey = it; sdStatus = "" }
        Config.save(ctx, tmdb, omdb)
        Config.saveSubs(ctx, osKey, sdKey)
        tmdb = Config.ownTmdb(ctx); omdb = Config.ownOmdb(ctx); osKey = Config.OS_KEY; sdKey = Config.SD_KEY
    }
    Hint("Die App enthält keine eigenen Schlüssel. Mit deinen eigenen, kostenlosen Schlüsseln zeigt sie Poster, Beschreibungen, Besetzung, Trailer, automatische Genres sowie IMDb- und Rotten-Tomatoes-Wertungen. Ohne Schlüssel übernimmt sie Beschreibung, Cover und Bewertung von deinem Anbieter (bei Xtream-Zugängen).")

    SectionTitle("TMDB (Film-Infos)")
    Field(tmdb, { tmdb = it; tmdbStatus = "" }, "TMDB API-Schlüssel (v3)")
    Hint("Kostenlos unter themoviedb.org: Konto anlegen, anmelden, dann Einstellungen > API > API-Schlüssel anfordern und den 32-stelligen „API Key“ eintragen. Dieses Produkt verwendet die TMDB-API, wird aber nicht von TMDB unterstützt oder zertifiziert.")
    // Polish: a failed check is shown in the warning colour, a valid key in the accent (was grey for both)
    if (tmdbStatus.isNotBlank()) Text(tmdbStatus, color = if (tmdbStatus == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 16.sp)

    SectionTitle("OMDb (IMDb- und Rotten-Tomatoes-Wertung)")
    Field(omdb, { omdb = it; omdbStatus = "" }, "OMDb API-Schlüssel")
    Hint("Kostenlos unter omdbapi.com > API Key (FREE). Danach den Aktivierungslink in der E-Mail anklicken, sonst funktioniert der Schlüssel nicht. Geht auch ohne TMDB-Schlüssel.")
    if (omdbStatus.isNotBlank()) Text(omdbStatus, color = if (omdbStatus == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 16.sp)

    SectionTitle("Untertitel online suchen")
    Field(osKey, { osKey = it; osStatus = "" }, "OpenSubtitles API-Schlüssel")
    Hint("Kostenlos unter opensubtitles.com: Konto anlegen, dann unter „API consumers“ eine App anlegen und den API-Schlüssel eintragen. Ohne Anmeldung sind nur wenige Downloads pro Tag möglich.")
    if (osStatus.isNotBlank()) Text(osStatus, color = if (osStatus == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 16.sp)
    Field(sdKey, { sdKey = it; sdStatus = "" }, "SubDL API-Schlüssel")
    Hint("Kostenlos unter subdl.com > Konto > API. Im Player unter „Audio & Untertitel“ > „Untertitel online suchen“ werden beide Dienste gefragt.")
    if (sdStatus.isNotBlank()) Text(sdStatus, color = if (sdStatus == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 16.sp)

    // T-211 (B-206): MDBList key; saving or removing it does not change the TMDB or OMDb keys
    SectionTitle("MDBList (weitere Wertungen)")
    Field(mdbKey, { mdbKey = it; mdbStatus = "" }, "MDBList API-Schlüssel", password = true)
    Hint("Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.")
    if (MdbListApi.hasKey && mdbStatus.isBlank()) Text("Ein MDBList-Schlüssel ist gespeichert.", color = Accent2, fontSize = 16.sp)
    if (mdbStatus.isNotBlank()) Text(mdbStatus, color = if (mdbStatus == "Schlüssel gültig") Accent2 else DS.Warning, fontSize = 16.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Always shown (a button that disappears loses the TV focus); an empty field saves nothing
        PillButton(if (mdbBusy) "Bitte warten …" else "MDBList-Schlüssel speichern", icon = AIcon.Check) {
            val typed = MdbListLogic.cleanKey(mdbKey)
            if (mdbBusy || typed.isEmpty()) return@PillButton
            if (!MdbListApi.saveKey(ctx, typed)) { mdbStatus = "Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert."; return@PillButton }
            // The field is emptied after saving, so the key is not shown as plain text
            mdbKey = ""
            mdbBusy = true
            scope.launch { mdbStatus = MdbListApi.check(typed) ?: "Schlüssel gültig"; mdbBusy = false }
        }
        if (MdbListApi.hasKey) ConfirmPill("MDBList-Schlüssel entfernen") { MdbListApi.clearKey(ctx); mdbKey = ""; mdbStatus = "" }
    }
    // T-211 (B-208): MDBList lists as categories in Movies and Series (only with a key)
    if (MdbListApi.hasKey) MdbListListsSection(ctx)

    Hint("Die Schlüssel bleiben nur auf diesem Gerät. Nach dem Eintragen die App einmal neu starten, damit alle Bereiche die Infos laden. Intro- und Abspann-Zeiten kommen von TheIntroDB und brauchen keinen Schlüssel.")
    // Buttons last: text below the last focusable element was cut off at the bottom of the page
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(if (busy) "Bitte warten …" else "Speichern und prüfen", light = true, icon = AIcon.Check) {
            if (busy) return@PillButton
            busy = true
            Config.save(ctx, tmdb, omdb)
            Config.saveSubs(ctx, osKey, sdKey)
            tmdb = Config.ownTmdb(ctx); omdb = Config.ownOmdb(ctx); osKey = Config.OS_KEY; sdKey = Config.SD_KEY
            scope.launch {
                tmdbStatus = if (tmdb.isEmpty()) "" else KeyCheck.tmdb(tmdb) ?: "Schlüssel gültig"
                omdbStatus = if (omdb.isEmpty()) "" else KeyCheck.omdb(omdb) ?: "Schlüssel gültig"
                osStatus = if (osKey.isEmpty()) "" else KeyCheck.openSubtitles(osKey) ?: "Schlüssel gültig"
                sdStatus = if (sdKey.isEmpty()) "" else KeyCheck.subdl(sdKey) ?: "Schlüssel gültig"
                busy = false
            }
        }
        if (tmdb.isNotEmpty() || omdb.isNotEmpty() || osKey.isNotEmpty() || sdKey.isNotEmpty() || MdbListApi.hasKey) ConfirmPill("Schlüssel entfernen") {
            tmdb = ""; omdb = ""; tmdbStatus = ""; omdbStatus = ""; Config.save(ctx, "", "")
            osKey = ""; sdKey = ""; osStatus = ""; sdStatus = ""; Config.saveSubs(ctx, "", "")
            // T-211: "remove keys" also removes the MDBList key
            mdbKey = ""; mdbStatus = ""; MdbListApi.clearKey(ctx)
        }
    }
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
    Field(input, { input = it; msg = "" }, "Listenadresse oder Listen-ID")
    Hint("Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.")
    // One state per list (key), so a removal does not hand the "confirm" state to the next row
    for (r in refs) androidx.compose.runtime.key(r.key) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(raw = true, text = MdbListListsLogic.categoryTitle(r), color = Tok.TextHi, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false))
            ConfirmPill("Liste entfernen") { MdbListLists.remove(ctx, r); msg = "" }
        }
    }
    val shown = msg.ifBlank { MdbListLists.status }
    if (shown.isNotBlank()) Text(shown, color = if (shown == "Liste hinzugefügt" || shown == "Listen aktualisiert") Accent2 else DS.Warning, fontSize = 16.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Always shown (a button that disappears loses the TV focus); an empty field does nothing
        PillButton(if (adding) "Bitte warten …" else "Liste hinzufügen", icon = AIcon.Plus) {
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

/**
 * "Enter on phone" for the API keys: reuses the local phone server ([PhoneImport]) with its /keys page.
 * [onKeys] runs on the main thread with the non-blank keys ("tmdb", "omdb", "os", "sd").
 */
@Composable
private fun ApiKeysPhoneEntry(ctx: Context, onKeys: (Map<String, String>) -> Unit) {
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
    PillButton(if (serving) "Eingabe am Handy beenden" else "Am Handy eingeben", icon = AIcon.Phone) {
        if (serving) { server.stop(); serving = false } else { received = false; serving = server.start() }
    }
    if (serving) {
        Column(
            Modifier.clip(RoundedCornerShape(DS.RadiusCard)).background(DS.Overlay1).padding(16.dp),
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
private fun AboutPage(ctx: Context) {
    Text("IPVIO Stream · Version " + appVersion(ctx), color = Color.White, fontSize = 18.sp)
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
    UpdateSection(ctx)
}

private fun settingsToast(ctx: Context, message: String) {
    AppToast.show(ctx, Lang.tr(message))
}

/** "Reset all settings": its own settings tab. The reset only runs after the confirmation dialog. */
@Composable
private fun ResetAllPage(ctx: Context) {
    var ask by remember { mutableStateOf(false) }
    Hint("Setzt alle Einstellungen auf die Standardwerte zurück: Ansicht, Design, Menü, Player, Ton, Genres, Live TV und mehr. Playlists, Favoriten, Verlauf, Fortsetzen-Positionen und die PIN der Kindersicherung bleiben erhalten. Den Cache leerst du unter Speicher.")
    // Polish: the reset is a danger action, so it has the red outline at rest (as "Alles zurücksetzen" in the overview, B-126)
    PillButton("Alle Einstellungen zurücksetzen", icon = AIcon.Warning, danger = true) { ask = true }
    Hint("Nur eine Seite zurücksetzen? Jede Einstellungsseite hat unten ihren eigenen Zurücksetzen-Knopf.")
    if (ask) ResetAllDialog(onCancel = { ask = false }) {
        ask = false
        SettingsReset.all(ctx)
        settingsToast(ctx, "Alle Einstellungen wurden zurückgesetzt.")
    }
}

/** Confirmation before everything is reset. Focus starts on "Abbrechen", so a stray OK press cannot reset anything. */
@Composable
private fun ResetAllDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(100); runCatching { cancelFocus.requestFocus() } }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onCancel,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(DS.RadiusPanel)
        Column(
            Modifier.width(560.dp).clip(shape).background(Surf).border(DS.Line, DS.Hairline, shape).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Alle Einstellungen zurücksetzen?", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "Alle Einstellungen gehen auf die Standardwerte zurück. Playlists, Favoriten, Verlauf und Fortsetzen-Positionen bleiben erhalten. Das lässt sich nicht rückgängig machen.",
                color = Muted, fontSize = DS.TextHint, lineHeight = 22.sp   // Typeset: 15 sp like all hints (B-108)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Abbrechen", Modifier.focusRequester(cancelFocus), light = true) { onCancel() }
                PillButton("Zurücksetzen") { onConfirm() }
            }
        }
    }
}

/** App update from within the app: the default is the latest release on GitHub. */
@Composable
private fun UpdateSection(ctx: Context) {
    SectionTitle("App-Aktualisierung")
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(AppUpdate.auto(ctx)) }
    val info = AppUpdate.available
    val scope = rememberCoroutineScope()
    Text("Installiert: Version " + AppUpdate.currentName(ctx), color = Muted, fontSize = 16.sp)
    ToggleRow("Automatisch nach Updates suchen", "Einmal am Tag. Ein neues Update erscheint in der Glocke oben rechts.", auto) { auto = it; AppUpdate.setAuto(ctx, it) }
    // Buttons last: text below the last focusable element was cut off at the bottom of the page
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(if (busy) "Bitte warten …" else "Jetzt nach Update suchen") {
            if (busy) return@PillButton
            busy = true; status = "Suche …"
            scope.launch {
                AppUpdate.check(ctx)
                    .onSuccess { r -> status = if (r == null) "Du hast die neueste Version." else "Neu: Version ${r.name}" + (if (r.notes.isNotBlank()) " – " + r.notes else "") }
                    .onFailure { status = it.message ?: "Fehler" }
                busy = false
            }
        }
        info?.let { u ->
            PillButton("Herunterladen und installieren") {
                if (busy) return@PillButton
                busy = true
                scope.launch { AppUpdate.downloadAndInstall(ctx, u) { status = it }; busy = false }
            }
        }
    }
    StatusLine(status, color = Muted)
    Hint("Updates kommen von der Projektseite auf GitHub. Deine Playlists, Favoriten, der Verlauf und die Einstellungen bleiben bei einem Update erhalten. Android fragt vor der Installation einmal nach.")
    var url by remember { mutableStateOf(AppUpdate.url(ctx).takeIf { it != AppUpdate.DEFAULT_URL }.orEmpty()) }
    Field(url, { url = it; AppUpdate.setUrl(ctx, it) }, "Eigene Update-Adresse (leer = GitHub)")
}


/** Private categories (T-028): list with "Nicht mehr privat" and the switch for parental-flagged categories. */
@Composable
private fun PrivateCatsSection(ctx: Context) {
    PrivateCats.init(ctx)
    SectionTitle("Private Kategorien")
    Hint("Titles from a private category only show inside that category: not in history, continue watching, \"All …\", genres, search or the home pages. Make a category private in Live TV, Movies or Series with the menu key (or a long OK) on the category.")
    ToggleRow(
        "Jugendschutz-Kategorien immer privat",
        "Alles, was der Jugendschutz erkennt, wird wie eine private Kategorie behandelt.",
        PrivateCats.parental
    ) { PrivateCats.setParental(ctx, it) }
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
                if (kind != null) SmallPill("Nicht mehr privat") { privateToggle(ctx, kind, group) }
            }
        }
    }
}
