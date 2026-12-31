package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.widthIn

/** Targets in the header that other parts address directly (e.g. "Show all" of the first row: Up = profile). */
object HeaderFocus {
    val profile = FocusRequester()
    val firstTab = FocusRequester()
    /** Tab that is highlighted again after coming back (e.g. from "All movies"). */
    var returnTo: String?
        get() = mark.id
        set(v) { mark.id = v }
    /** T-590: knows the area the tab belongs to; the sidebar of every screen reports the area shown. */
    val mark = HeaderReturnLogic()
}

/** Tabs at the top next to the search (movies/series: All, Newly added, Top rated, Categories). */
class HeaderTab(val label: String, val icon: AIcon, val id: String,
    /** T-276f: not null = one choice of a switch: keeps its label, and the chosen one is tinted. */
    val selected: Boolean? = null,
    val onClick: () -> Unit)

/**
 * Header (round 14): search field, on movies/series the tabs, on the right bell (reminders)
 * and the profile circle, last the quick settings button of the page (T-387).
 */
@Composable
fun HeaderBar(
    modifier: Modifier,
    onSearch: () -> Unit,
    onReminder: (Reminder) -> Unit,
    onProfile: () -> Unit,
    onNewEpisode: (String) -> Unit = {},
    tabs: List<HeaderTab> = emptyList(),
    /** T-387: panel of the quick settings button at the end of the header; null = this page has none. */
    quick: (@Composable (close: () -> Unit, leave: () -> Unit) -> Unit)? = null,
    firstIsContent: Boolean = false,
    /** Area for the playlist selection: 1 movies, 2 series, otherwise the general switch. */
    areaTab: Int = -1,
    /** Left on the search pill (the first element): into the sidebar. true = handled. */
    onLeftEdge: () -> Boolean = { false },
    /** The search pill; false on the Settings tab, which has its own search for settings (T-163). */
    showSearch: Boolean = true
) {
    // T-375: with several playlists and a clock the left group (search, tabs) was squeezed and cut. The header shrinks step by step:
    // search as magnifier, narrower playlist pill, tabs as icons ([HeaderCompactLogic])
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
    val touch = isTouch()
    // T-394: held upright the tabs get a line of their own below the buttons
    val below = Design.narrow && tabs.isNotEmpty()
    val inline = if (below) emptyList() else tabs
    // The widths below are for text at its design size; on touch it is larger, so there is less room
    val room = maxWidth.value / Design.k * (if (touch) minOf(1f, 16f * Design.k / typeSize(16f)) else 1f)
    val level = HeaderCompactLogic.level(
        room, inline.map { Lang.tr(it.label).length }, showSearch,
        PlaylistStore.lists.size > 1, General.showClock, quick != null, labelled = inline.count { it.selected != null }
    )
    val quickText = HeaderCompactLogic.quickText(
        room, inline.map { Lang.tr(it.label).length }, showSearch,
        PlaylistStore.lists.size > 1, General.showClock, Lang.tr(QUICK_TITLE).length
    )
    val clock = General.showClock && !Design.narrow   // T-394: held upright the search and the buttons need the room
    val tabRow: @Composable () -> Unit = {
                // T-230 (audit B7): Up from the content into the tabs goes to the last focused tab, not to the nearest one.
                // HeaderFocus.returnTo (a direct request) keeps its own target.
                val tabChoice = remember { FocusChoice() }
                Row(
                    Modifier.enterRemembered(tabChoice),
                    horizontalArrangement = Arrangement.spacedBy(dpx(8)), verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { i, t ->
                        NavTab(t, areaTab, if (i == 0) (if (firstIsContent) ContentFocus.req else HeaderFocus.firstTab) else null, tabChoice, iconOnly = HeaderCompactLogic.tabIcons(level, touch))
                    }
                }
    }
    Column {
    Row(
        // T-224a: on touch the row grows so its buttons reach 48 real dp, plus the 2 px frame of the bell group
        // (touchMin is 0 on TV, so the row stays 52 design px there)
        Modifier.fillMaxWidth().padding(start = dpx(38), end = dpx(36), top = dpx(14)).height(maxOf(dpx(52), touchMin() + dpx(4))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left group with weight: a weighted child is measured after the fixed ones, so playlist, clock, bell and profile
        // keep their size. Before, a long playlist name squeezed the profile circle until it was almost invisible.
        // T-224d (M24): on touch the left group scrolls sideways, so the last tab is never cut off and unreachable
        Row(
            Modifier.weight(1f).clipToBounds().then(if (touch) Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val magnifier = level >= 1 || Look.style.compactSearch   // T-430: some styles keep the search as a magnifier
            if (showSearch) SearchPill(if (magnifier) HeaderCompactLogic.SEARCH_ICON else if (inline.isEmpty()) 467 else 330, onSearch, onLeftEdge, iconOnly = magnifier)
            if (inline.isNotEmpty()) {
                Spacer(Modifier.width(dpx(22)))
                tabRow()
            }
        }
        Spacer(Modifier.width(dpx(14)))
        if (PlaylistStore.lists.size > 1) {
            // At most 280 design pixels wide: a long playlist name is cut instead of pushing the icons out
            Box(Modifier.widthIn(max = dpx(if (level >= 2) HeaderCompactLogic.PLAYLIST_NARROW else 280))) {
                if (areaTab in 1..2) AreaPlaylistPill(areaTab) else PlaylistSwitchButton()
            }
            Spacer(Modifier.width(dpx(14)))
        }
        // T-720: a sign, no button: nothing is remembered at the moment
        if (Incognito.on) {
            val spoken = Lang.tr("Inkognito-Modus")
            AppIcon(AIcon.EyeOff, Accent2, Modifier.semantics { contentDescription = spoken }, size = dpx(22))
            Spacer(Modifier.width(dpx(14)))
        }
        // Time and date right next to the notification bell (the only clock on screen)
        if (clock) {
            ClockPill()
            Spacer(Modifier.width(dpx(14)))
        }
        // A6: reload, bell, profile and (T-387, always last) quick settings share one round pill. Height 52 dp = header height.
        // T-501: see-through with a fine light edge, the one exception to "no glass" (docs/DESIGN.md 3); a plain colour, no blur
        Box {
            // The surface lies behind the buttons and is not their parent: the name of the quick settings button hangs below it, unclipped
            val pill = RoundedCornerShape(DS.RadiusPillPercent)
            Box(Modifier.matchParentSize().clip(pill).background(DS.PillFill).border(DS.Line, DS.GlassLine, pill))
            Row(Modifier.padding(dpx(2)), horizontalArrangement = Arrangement.spacedBy(dpx(2)), verticalAlignment = Alignment.CenterVertically) {
                ReloadButton()   // T-171 (#232)
                BellButton(onReminder, onNewEpisode)
                ProfileCircle(onProfile)
                // On touch the name stands next to the icon only where the header has room for it
                if (quick != null) QuickSettings(text = quickText, grouped = true, panel = quick)
            }
        }
        // T-217: while the genre detection card shows at the top right (MetaBadge), keep room for it, as BrowseScreen does,
        // so the bell and profile buttons stay visible and reachable
        if (Classifier.running && Classifier.total > 0) {
            Spacer(Modifier.width(HeaderRoomLogic.reserveDp(MetaBadgeWidth.value, MetaBadgeEnd.value, dpx(36).value).dp))
        }
    }
    if (below) Box(Modifier.fillMaxWidth().padding(top = dpx(10)).horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = dpx(38))) { tabRow() }
    }
    }
}

@Composable
private fun SearchPill(w: Int, onClick: () -> Unit, onLeft: () -> Boolean, iconOnly: Boolean = false) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val spoken = Lang.tr("Suche")
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: the search is an input field, a rectangle
    FocusInkScope(f) {
        Row(
            // Left: into the sidebar. Without it Compose found nothing to the left and Android entered the screen again
            // from the right edge, so the focus jumped to the profile circle.
            Modifier.onPreviewKeyEvent { e ->
                e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft && SidebarPrefs.pos == SidebarPrefs.LEFT && onLeft()
            }.width(dpx(w)).height(touchHeight(dpx(50))).clip(shape)   // T-224a
                .background(focusFill(f, KeyWell)).focusOutline(f, shape)
                .border(1.dp, if (f) focus.line else DS.FieldEdge, shape)
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .then(if (iconOnly) Modifier.semantics { contentDescription = spoken } else Modifier)
                .clickable(onClick = onClick)
                .padding(horizontal = dpx(20)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            MenuIcon(4, if (f) focus.text else Tok.TextMid, Modifier.size(touchIcon(dpx(22))))
            if (!iconOnly) Text("Suche nach Sendern, Filmen, Serien …", color = if (f) focus.text else Tok.TextLow, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Tab: one solid key with icon and text, the focus fills it. */
@Composable
private fun NavTab(t: HeaderTab, area: Int, fixedReq: FocusRequester?, choice: FocusChoice? = null, iconOnly: Boolean = false) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    // Back from "All …", "Newly added", "Top rated" or "Categories": highlight the same tab again
    // Only ONE focusRequester per element (two on one element: the return focus did not work for the first tab)
    val own = remember { FocusRequester() }
    val back = fixedReq ?: own
    LaunchedEffect(Unit) {
        if (HeaderFocus.returnTo == t.id) {
            HeaderFocus.returnTo = null
            // T-069d: from the next frame on (before: first try after 100 ms); gives up after the same 4 s
            focusSoon(4_000) { runCatching { back.requestFocus() }.getOrDefault(false) }
        }
    }
    val spoken = Lang.tr(t.label)
    FocusInkScope(f) {
        Row(
            Modifier.height(touchHeight(dpx(44))).solidKey(shape, f)   // T-224a; the focus fills the key without growing
                // T-276f: the chosen part of a switch keeps an accent outline, accent ink and its label
                .border(DS.Line, if (f) focus.line else if (t.selected == true) Accent2 else Color.Transparent, shape)
                .then(if (t.selected != null) Modifier.semantics { selected = t.selected } else Modifier)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) choice?.target = back }   // T-230: remembered by the tab row
                .trackFocus(back)
                .then(if (iconOnly && !f) Modifier.semantics { contentDescription = spoken } else Modifier)
                .clickable { HeaderFocus.mark.mark(t.id, area); t.onClick() }
                .padding(horizontal = dpx(18)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dpx(9))
        ) {
            AppIcon(t.icon, if (f) focus.text else if (t.selected == true) Accent2 else Tok.TextMid, size = maxOf(dpx(18), touchDp(16)))
            if (!iconOnly || f || t.selected != null) Text(t.label, color = if (f) focus.text else if (t.selected == true) Accent2 else Color.White, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun RoundHeaderButton(icon: AIcon, name: String, modifier: Modifier = Modifier, picture: ProfilePicLogic.Pic? = null, onClick: () -> Unit, extra: @Composable () -> Unit = {}) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val spoken = Lang.tr(name)
    FocusInkScope(f) {
        Box(
            modifier.size(touchHeight(dpx(48))).clip(CircleShape)   // T-224a: 48 real dp on touch
                // White icon only at rest (the pill behind is the surface), a filled circle on focus
                .background(focusFill(f, Color.Transparent)).focusOutline(f, CircleShape)
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .semantics { contentDescription = spoken }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (picture != null) ProfilePicture(picture, touchIcon(dpx(36)))   // T-721
            else AppIcon(icon, if (f) focus.text else Color.White, size = touchIcon(dpx(22)))
            extra()
        }
    }
}

/** Pill-shaped header button with a text label (same height and focus look as [RoundHeaderButton]). */
@Composable
private fun TextHeaderButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    FocusInkScope(f) {
        Box(
            modifier.height(touchHeight(dpx(48))).clip(RoundedCornerShape(DS.RadiusKey))   // T-224a
                // T-113: icon only at rest (no surface, no ring), white circle on focus (docs/DESIGN.md 4.1)
                .background(focusFill(f, Surf2)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                .keyEdge()
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .clickable(onClick = onClick)
                .padding(horizontal = dpx(20)),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = if (f) focus.text else Color.White, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun BellButton(onReminder: (Reminder) -> Unit, onNewEpisode: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var upStatus by remember { mutableStateOf("") }
    val list = Reminders.list.sortedBy { it.start }
    val news = NewEpisodes.list.toList()
    val upd = AppUpdate.available
    Box {
        RoundHeaderButton(AIcon.Bell, "Benachrichtigungen", onClick = { open = true }) {
            // Dot: red for new episodes or an app update, otherwise in the design color once reminders are set
            if (list.isNotEmpty() || news.isNotEmpty() || upd != null) Box(Modifier.padding(start = dpx(22), bottom = dpx(22)).size(dpx(9)).clip(CircleShape).background(if (news.isNotEmpty() || upd != null) DS.Error else Accent1))
        }
        if (open) {
            if (list.isEmpty() && news.isEmpty() && upd == null) OptionPopup(listOf("Keine Benachrichtigungen"), -1, { open = false }, listOf(AIcon.BellOff)) { open = false }
            else {
                // First an app update, then new episodes of favorite series, then the reminders for shows
                val up = if (upd != null) listOf(Lang.tr("Update verfügbar: Version {0}").replace("{0}", upd.name) + (if (upStatus.isNotEmpty()) "  ·  " + Lang.tr(upStatus) else "")) else emptyList()
                val labels = up + news.map { it.title + "  ·  " + Lang.tr(NewEpisodeLogic.text(it)) } +
                    list.map { dayLabel(it.start) + "  " + hhmm(it.start) + "  ·  " + it.title + "  ·  " + it.chTitle }
                val icons = up.map { AIcon.Sparkle } + news.map { AIcon.Sparkle } + list.map { AIcon.Bell }
                OptionPopup(labels, -1, { open = false }, icons) { i0 ->
                    open = false
                    if (upd != null && i0 == 0) {
                        scope.launch {
                            AppUpdate.downloadAndInstall(ctx, upd) { st ->
                                upStatus = st
                                if (!st.startsWith("Lade")) AppToast.show(ctx, Lang.tr(st), true)
                            }
                        }
                        AppToast.show(ctx, Lang.tr("Update wird geladen …"))
                        return@OptionPopup
                    }
                    val i = i0 - up.size
                    if (i < news.size) onNewEpisode(news[i].id) else onReminder(list[i - news.size])
                }
            }
        }
    }
}

/** T-171 (#232): reloads the active playlist (live channels, guide data, movies, series) from the home screen; the loading overlay shows the progress. */
@Composable
private fun ReloadButton() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    RoundHeaderButton(AIcon.Refresh, "Aktive Playlist neu laden", onClick = {
        if (PlaylistStore.reloadActiveAsync(ctx)) AppToast.show(ctx, Lang.tr("Aktive Playlist neu laden"))
    })
}

/** Clock next to the profile (setting "Show clock", default on). Follows the time zone and time format from the settings. */
@Composable
private fun ClockPill() {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(60_000L - now % 60_000L + 50L)
        }
    }
    val h24 = when (General.timeFmt) { 1 -> true; 2 -> false; else -> General.sys24 }
    val fmt = java.text.SimpleDateFormat(if (h24) "HH:mm" else "h:mm a", Lang.locale())
    fmt.timeZone = General.zone()
    val dfmt = java.text.SimpleDateFormat("EEE, d. MMM", Lang.locale())
    dfmt.timeZone = General.zone()
    // No container: plain text; the shade keeps it readable on a bright banner picture
    val shade = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(DS.TextShade, androidx.compose.ui.geometry.Offset(0f, 2f), 8f))
    // T-504: with "Very large" the two lines ran into each other; smaller text sizes keep their place
    val roomy = LocalDensity.current.fontScale > 1.2f
    val timeH = if (roomy) textRoom(dpx(21)) else dpx(21)
    val dateH = if (roomy) textRoom(dpx(17)) else dpx(17)
    Column(
        Modifier.height(maxOf(dpx(52), touchMin() + dpx(4))),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.End
    ) {
        Text(fmt.format(java.util.Date(now)), color = Color.White, fontSize = spx(18), lineHeight = spx(21), fontWeight = FontWeight.SemiBold, maxLines = 1, style = shade, raw = true, modifier = Modifier.height(timeH).wrapContentHeight(unbounded = true))
        Text(dfmt.format(java.util.Date(now)), color = Color.White, fontSize = spx(14), lineHeight = spx(17), maxLines = 1, style = shade, raw = true, modifier = Modifier.height(dateH).wrapContentHeight(unbounded = true))
    }
}

/**
 * Playlist selection for movies and series (separate per area): "All playlists" or one of the shown playlists.
 * A playlist that is not shown is activated and loaded (as in Live TV).
 */
@Composable
private fun AreaPlaylistPill(tab: Int) = SectionPlaylistPill(tab)

/** Switch playlist (only with several playlists): applies to movies, series, Live TV and the home screen. */
@Composable
private fun PlaylistSwitchButton() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    val pls = PlaylistStore.lists.toList()
    Box {
        TextHeaderButton("Playlist", onClick = { open = true })
        if (open) OptionPopup(pls.map { it.name }, PlaylistStore.active, { open = false }, closeOnSide = true) { i ->
            open = false
            if (i != PlaylistStore.active) PlaylistStore.switchAsync(ctx, i)
        }
    }
}

/** Profile: only a circle with a person icon (round 14, without "Hello, name"), or the picture of the profile (T-721). */
@Composable
private fun ProfileCircle(onClick: () -> Unit) {
    RoundHeaderButton(AIcon.Person, "Profile", Modifier.focusRequester(HeaderFocus.profile), Profiles.picture(Profiles.active), onClick = onClick)
}
