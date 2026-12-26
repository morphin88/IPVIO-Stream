package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val VOD_PREFS = "ipvio_vod"

/** T-052a: the notice about the provider terms is shown once, before the first download. */
fun noticeAccepted(c: Context): Boolean =
    runCatching { c.getSharedPreferences(VOD_PREFS, Context.MODE_PRIVATE).getBoolean("notice_ok", false) }.getOrDefault(false)

fun acceptNotice(c: Context) {
    runCatching { c.getSharedPreferences(VOD_PREFS, Context.MODE_PRIVATE).edit().putBoolean("notice_ok", true).apply() }
}

/**
 * Download button of a movie on the detail page (T-052a). Single files download at once. HLS playlists first show their
 * qualities (from the master playlist) and the user picks one. Pressed again when finished or failed, it removes the download.
 */
@Composable
fun VodDownloadButton(item: Item, url: String, h: Int) {
    if (item.kind != Kind.MOVIE || !DownloadLogic.supported(url)) return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var askNotice by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var variants by remember { mutableStateOf<List<HlsLogic.Variant>>(emptyList()) }
    var picking by remember { mutableStateOf(false) }
    val st = DownloadStore.progress[DownloadLogic.keyFor(item)]

    fun start(variant: String?) {
        val why = DownloadStore.enqueue(ctx, item, url, variant)
        message = why.orEmpty()
        // T-476: a short confirmation, as for an episode
        if (why == null) AppToast.show(ctx, Lang.tr("Download gestartet: {0}").replace("{0}", item.title))
    }

    // HLS: load the master playlist and offer its qualities; a single file or a media playlist starts at once
    fun prepare() {
        if (!HlsLogic.isHls(url)) { start(null); return }
        busy = true
        scope.launch {
            val text = EpgNet.fetch(StreamHeaderLogic.clean(url))   // T-379a
            busy = false
            if (text == null) { message = "Die Playlist konnte nicht geladen werden."; return@launch }
            val v = HlsLogic.variants(text, StreamHeaderLogic.clean(url))
            if (v.isEmpty()) start(null) else { variants = v; picking = true }
        }
    }

    val label = when {
        busy -> "Qualitäten werden geladen …"
        st == null -> "Herunterladen"
        st == DownloadStore.DONE || st == DownloadStore.FAILED -> "Download entfernen"
        else -> Lang.tr("Lädt {0} %").replace("{0}", st.toString())
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HeroButton(label, AIcon.Download, false, Modifier, h, showText = busy || (st != null && st != DownloadStore.DONE && st != DownloadStore.FAILED)) {
            when {
                busy -> Unit
                st == DownloadStore.DONE || st == DownloadStore.FAILED -> DownloadStore.remove(ctx, item)
                st != null -> Unit
                noticeAccepted(ctx) -> prepare()
                else -> askNotice = true
            }
        }
        if (message.isNotEmpty()) Text(message, color = DS.Error, fontSize = 15.sp)
    }
    if (askNotice) DownloadNotice({ askNotice = false }) { acceptNotice(ctx); askNotice = false; prepare() }
    if (picking) AppDialog({ picking = false }) {
        val first = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 10.dp) {
            WindowTitle("Qualität wählen", Modifier.padding(bottom = 4.dp))
            variants.forEachIndexed { i, v ->
                PillButton(v.label, if (i == 0) Modifier.fillMaxWidth().focusRequester(first) else Modifier.fillMaxWidth(), raw = true) {
                    picking = false
                    start(v.uri)
                }
            }
            PillButton("Abbrechen", Modifier.fillMaxWidth()) { picking = false }
        }
    }
}

/** T-052a: the notice about the provider terms, shown once before the first download. */
@Composable
private fun DownloadNotice(onClose: () -> Unit, onOk: () -> Unit) = AppDialog(onClose) {
    val ok = rememberStartFocus()
    WindowCard(560.dp, scroll = true, gap = 16.dp) {
        WindowTitle("Hinweis zu Downloads")
        WindowText(DOWNLOAD_NOTICE)
        WindowButtons {
            PillButton("Verstanden", Modifier.focusRequester(ok), light = true) { onOk() }
            PillButton("Abbrechen") { onClose() }
        }
    }
}

private const val DOWNLOAD_NOTICE =
    "Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät."

/**
 * T-402: the one download button of a series. It opens a small menu: pick single episodes of the shown season, or pick a season
 * and download all of it (T-055). The one-time notice of the provider terms is asked here too, because a series never shows
 * the movie button that asks it.
 */
@Composable
fun SeriesDownloadButton(item: Item, eps: List<Episode>, urlOf: (Episode) -> String, h: Int) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var seasonsOpen by remember { mutableStateOf(false) }
    var askNotice by remember { mutableStateOf<Int?>(null) }
    fun start(season: Int) {
        val chosen = item.episodes.filter { it.season == season }
        startEpisodeDownloads(ctx, item, chosen, urlOf)
    }
    Box {
        HeroButton("Herunterladen", AIcon.Download, false, Modifier, h) { menu = true }
        if (menu) OptionPopup(listOf("Folgen wählen", "Staffel wählen"), -1, { menu = false }, icons = listOf(AIcon.Lists, AIcon.Download), rest = Surf2) { i ->
            menu = false
            if (i == 0) picking = true else seasonsOpen = true
        }
    }
    if (picking) EpisodePickDialog(ctx, item, eps, urlOf) { picking = false }
    if (seasonsOpen) SeasonPickDialog(item, { seasonsOpen = false }) { sn ->
        seasonsOpen = false
        if (noticeAccepted(ctx)) start(sn) else askNotice = sn
    }
    askNotice?.let { sn -> DownloadNotice({ askNotice = null }) { acceptNotice(ctx); askNotice = null; start(sn) } }
}

/** T-402: the seasons of a series; one press downloads the chosen one. The cursor starts on the season of the episode list. */
@Composable
private fun SeasonPickDialog(item: Item, onClose: () -> Unit, onPick: (Int) -> Unit) = AppDialog(onClose) {
    val first = rememberStartFocus()
    val seasons = item.episodes.map { it.season }.distinct().sorted()
    WindowCard(560.dp, scroll = true, gap = 10.dp) {
        WindowTitle("Staffel wählen", Modifier.padding(bottom = 4.dp))
        seasons.forEachIndexed { i, sn ->
            val n = item.episodes.count { it.season == sn }
            PillButton(
                Lang.tr("Staffel") + " " + sn + " · " + n + " " + Lang.tr("Episoden"),
                if (i == 0) Modifier.fillMaxWidth().focusRequester(first) else Modifier.fillMaxWidth(), raw = true
            ) { onPick(sn) }
        }
        PillButton("Abbrechen", Modifier.fillMaxWidth()) { onClose() }
    }
}

/**
 * Episode list with check boxes: the checked episodes are queued together (one notice, the same rules as "Season download").
 * Opened from the menu of [SeriesDownloadButton].
 */
@Composable
private fun EpisodePickDialog(ctx: Context, item: Item, eps: List<Episode>, urlOf: (Episode) -> String, onClose: () -> Unit) {
    val picked = remember { mutableStateOf(setOf<Int>()) }
    var askNotice by remember { mutableStateOf(false) }

    fun startPicked() {
        val chosen = eps.filterIndexed { i, _ -> i in picked.value }
        startEpisodeDownloads(ctx, item, chosen, urlOf)
        onClose()
    }

    if (askNotice) { DownloadNotice({ askNotice = false }) { acceptNotice(ctx); startPicked() }; return }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        // Fixed height: the list takes the space between title and buttons, so the buttons always stay visible
        WindowCard(720.dp, Modifier.fillMaxHeight(0.92f)) {
            WindowTitle("Folgen auswählen")
            // Lazy list: the focused episode is scrolled into view automatically, and the remote scrolls it item by item
            LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(eps) { i, ep ->
                    val on = i in picked.value
                    // Focus fills the row, chosen = check mark in an accent box and accent text: both at once are easy to tell apart on the TV
                    var focused by remember { mutableStateOf(false) }
                    FocusInkScope(focused) {
                        Row(
                            (if (i == 0) Modifier.focusRequester(start) else Modifier).fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey))
                                .background(keySurface(focused)).focusOutline(focused, RoundedCornerShape(DS.RadiusKey))
                                .onFocusChanged { focused = it.isFocused }
                                .toggleable(on, role = Role.Checkbox) { picked.value = if (on) picked.value - i else picked.value + i }
                                .heightIn(min = touchHeight(50.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(28.dp).clip(RoundedCornerShape(DS.RadiusBadge))
                                    .background(if (!on) focusTint(DS.KeyTrack) else if (focused && Look.focusStyle == FocusLogic.ACCENT) Color.White else Accent1),
                                contentAlignment = Alignment.Center
                            ) { FocusInkScope(false) { if (on) AppIcon(AIcon.Check, if (focused && Look.focusStyle == FocusLogic.ACCENT) DeepAccent else OnAccent, size = 19.dp) } }
                            Text(raw = true, text = "S${ep.season}E${ep.num}  ${ep.title}",
                                color = if (on && !focused) Accent2 else Tok.TextHi,
                                fontSize = 18.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            WindowButtons {
                val n = picked.value.size
                PillButton(if (n == 0) "Laden" else "Laden · $n", light = n > 0) {
                    if (n == 0) return@PillButton
                    if (noticeAccepted(ctx)) startPicked() else askNotice = true
                }
                PillButton("Abbrechen") { onClose() }
            }
        }
    }
}

/** T-052a: Settings > Downloads (a page of its own since T-492): place, automatic deletion, Wi-Fi only and the list. */
@Composable
fun DownloadsSettings(ctx: Context) {
    var wifi by remember { mutableStateOf(DownloadStore.wifiOnly(ctx)) }
    val dayChoices = listOf(0, 14, 30, 90)
    var autoIdx by remember { mutableStateOf(dayChoices.indexOf(DownloadStore.autoDeleteDays(ctx)).coerceAtLeast(0)) }
    // T-084: where the downloads are stored (internal storage or SD card / USB stick); moving them restarts the app
    val scope = rememberCoroutineScope()
    val places = remember { DownloadStore.baseDirs(ctx) }
    val labels = places.mapIndexed { i, f -> Recorder.dirLabel(ctx, i, f) }
    val current = places.indexOfFirst { it.absolutePath == DownloadStore.baseDir(ctx).absolutePath }.coerceAtLeast(0)
    var chosen by remember { mutableStateOf(current) }
    var moveMsg by remember { mutableStateOf<String?>(null) }
    SelectRow("Speicherort der Downloads", labels[chosen], labels, chosen) { i -> chosen = i; moveMsg = null }
    if (chosen != current) SettingBox {
        Text("Die Downloads werden an den neuen Ort verschoben. Danach startet die App neu.", color = Muted, fontSize = 15.sp)
        val moving = DownloadStore.moving   // T-592: also after the page was left and opened again
        ConfirmPill(if (moving) "Verschiebe …" else "Verschieben und neu starten", danger = false) {
            if (!moving) scope.launch { moveMsg = DownloadStore.moveAndRestart(ctx, places[chosen]) }
        }
    }
    moveMsg?.let { Text(it, color = DS.Error, fontSize = 15.sp) }
    SelectRow("Automatisch löschen", if (autoIdx == 0) "Aus" else Lang.tr("{0} Tage").replace("{0}", dayChoices[autoIdx].toString()),
        listOf("Aus", "14 Tage", "30 Tage", "90 Tage"), autoIdx, active = autoIdx > 0,
        help = listOf("Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.")) { i ->
        autoIdx = i
        DownloadStore.setAutoDeleteDays(ctx, dayChoices[i])
    }
    ToggleRow("Nur im WLAN laden", "Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.", wifi) {
        wifi = it
        DownloadStore.setWifiOnly(ctx, it)
    }
    DownloadList(ctx)
}

/** The list of all downloads with queue actions (used by the settings page and by the Downloads tab). */
@Composable
fun DownloadList(ctx: Context, onPlay: ((DownloadStore.Entry) -> Unit)? = null, onFind: (() -> Unit)? = null) {
    // T-085: reading the version redraws the list on every change (pause, resume, finish) – not only when the count changes
    run { DownloadStore.version }
    // Live: the list redraws every second, so the percentage moves while a download runs
    var tick by remember { mutableStateOf(0) }
    val rows = run { tick; DownloadStore.progress.size; DownloadStore.entries(ctx) }
    // only while a download runs or waits (before: every second, also with nothing to update, which read the
    // stored list of finished downloads again each time)
    val running = DownloadRefreshLogic.needsRefresh(rows.map { it.state }, DownloadState.DOWNLOADING, DownloadState.QUEUED)
    LaunchedEffect(running) { while (running) { delay(1000); tick++ } }
    if (rows.isEmpty()) {
        // The same empty page as Favorites, My list and History
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { EmptyState(AIcon.Download, "Noch keine Downloads", "Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.", action = onFind?.let { "Filme entdecken" }, actionModifier = Modifier.trackFocus(), onAction = onFind) }
        return
    }
    // T-230: the "Total" line is the focus anchor while the series rows and the episodes are swapped (FocusPark.kt), so the
    // focus no longer falls into the sidebar for a frame (replaces the T-226 "request at once")
    val park = rememberFocusPark()
    Text("Gesamt: " + SettingsLogic.fmtBytes(rows.sumOf { it.bytes }), color = Accent2, fontSize = 15.sp, modifier = Modifier.focusParkAnchor(park))
    // T-227 (audit A5): "Delete" first moves the cursor to the next row (else the previous one, else the element above), otherwise
    // it fell into the sidebar. Rows have keys, so the focused button leaves with its row and the confirm state stays with it.
    val rowFocus = rememberFocusRemove()
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    val upOrNothing: () -> Boolean = { fm.moveAway(androidx.compose.ui.focus.FocusDirection.Up) }
    if (onPlay == null) {
        val keys = rememberSame(rows.map { "e:" + it.id })
        rows.forEach { r -> androidx.compose.runtime.key(r.id) {
            DownloadRow(ctx, r, waits(ctx, r), why(r), null, deleteMod = rowFocus.target("e:" + r.id)) { rowFocus.before(keys, "e:" + r.id, upOrNothing) }
        } }
    } else {
        // T-085: one row per series (its episodes open below it) and one row per movie
        var openKey by remember { mutableStateOf<String?>(null) }
        val groups = DownloadGroupLogic.group(rows) { it.title }
        val open = openKey?.let { k -> groups.firstOrNull { it.first == k } }
        // T-226 (audit A2, B8): closing the episodes puts the cursor back on the series' button (before: nothing was focused and
        // the cursor fell into the sidebar); the Back key closes the episodes instead of leaving the Downloads tab
        var backKey by remember { mutableStateOf<String?>(null) }
        val closeEpisodes: () -> Unit = { park.park(); backKey = openKey; openKey = null }
        androidx.activity.compose.BackHandler(enabled = FocusReturnLogic.episodesBackCloses(openKey, open != null)) { closeEpisodes() }
        // T-227: the rows of the overview, in screen order: a series by its button ("s:"), a movie by its "Delete" button ("e:")
        val overviewKeys = rememberSame(groups.flatMap { (key, list) ->
            if (DownloadGroupLogic.seriesName(list.first().title) != null) listOf("s:$key") else list.map { "e:" + it.id }
        })
        // T-227: row of the overview that takes the cursor once the last episode of the open series is deleted (the series is gone)
        var afterKey by remember { mutableStateOf<String?>(null) }
        if (open == null) {
            LaunchedEffect(afterKey) {
                val k = afterKey ?: return@LaunchedEffect
                park.land(300) { rowFocus.requester(k).takeFocus() }
                afterKey = null
            }
            LaunchedEffect(backKey) {
                val k = backKey ?: return@LaunchedEffect
                park.land { rowFocus.requester("s:$k").takeFocus() }
                backKey = null
            }
            groups.forEach { (key, list) -> androidx.compose.runtime.key(key) {
                if (DownloadGroupLogic.seriesName(list.first().title) != null) {
                    DownloadCard {
                        Column(if (SettingsTouchLogic.titleFillsRow(isTouch())) Modifier.weight(1f) else Modifier.width(420.dp)) {
                            Text(raw = true, text = key, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(raw = true, text = list.size.toString() + " · " + SettingsLogic.fmtBytes(list.sumOf { it.bytes }), color = Tok.TextMid, fontSize = 15.sp)
                        }
                        // T-226/T-227/T-230: one requester for the series button (T-227's row target); closing the episodes lands on it
                        PillButton("Folgen anzeigen", rowFocus.target("s:$key"), icon = AIcon.Lists) { park.park(); openKey = key }
                    }
                } else {
                    list.forEach { r -> androidx.compose.runtime.key(r.id) {
                        DownloadRow(ctx, r, waits(ctx, r), why(r), onPlay, deleteMod = rowFocus.target("e:" + r.id)) { rowFocus.before(overviewKeys, "e:" + r.id, upOrNothing) }
                    } }
                }
            } }
        } else {
            PillButton("Zurück", icon = AIcon.Left) { closeEpisodes() }
            Text(raw = true, text = open.first, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            // The cursor lands on the first episode (not on a button): OK on its title plays it
            val firstEpisode = remember(openKey) { FocusRequester() }
            // T-226 (audit A3): at once (the series rows are already gone, a fixed 150 ms wait left the cursor in the sidebar),
            // then again as soon as the row is laid out
            LaunchedEffect(openKey) { park.land { firstEpisode.requestFocus() } }
            val episodes = open.second.sortedBy { DownloadGroupLogic.order(it.title) }
            val episodeKeys = rememberSame(episodes.map { "e:" + it.id })
            episodes.forEachIndexed { i, r -> androidx.compose.runtime.key(r.id) {
                DownloadRow(ctx, r, waits(ctx, r), why(r), onPlay, if (i == 0) firstEpisode else null, deleteMod = rowFocus.target("e:" + r.id)) {
                    if (episodeKeys.size > 1) rowFocus.before(episodeKeys, "e:" + r.id)
                    else {
                        // T-227: the last episode takes the series with it: back to the overview (like "Back", T-226), the cursor
                        // goes to the row after the series there (else the one before). T-230: the focus waits on the park anchor
                        // during the swap, so it no longer falls into the sidebar for a frame.
                        val next = FocusRemoveLogic.targetKeys(overviewKeys, "s:" + open.first, slotKeeps = false)?.firstOrNull()
                        if (next != null) park.park()
                        afterKey = next
                        openKey = null
                    }
                }
            } }
        }
    }
    Text("Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.", color = Muted, fontSize = 15.sp)
}

/** T-604: the earlier instance while the content is equal, so the rows' callbacks stay the same and unchanged rows are skipped. */
@Composable
private fun <T> rememberSame(value: T): T = remember(value) { value }

/** Row of the downloads: a solid surface that carries the title and its buttons. */
@Composable
private fun DownloadCard(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Row(
    Modifier.then(if (isTouch()) Modifier.fillMaxWidth() else Modifier).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content
)

/** T-604: what a waiting row waits for and why a failed one failed: read by the list, because an unchanged row is skipped. */
private fun waits(c: Context, r: DownloadStore.Entry): String? = if (r.state == DownloadState.QUEUED) DownloadStore.waitsFor(c) else null

private fun why(r: DownloadStore.Entry): String? = if (r.state == DownloadState.FAILED) DownloadStore.whyFailed(r.id) else null

/** One download: title, state and size, with its actions. */
@Composable
private fun DownloadRow(
    ctx: Context, r: DownloadStore.Entry, waits: String?, why: String?, onPlay: ((DownloadStore.Entry) -> Unit)?, focus: FocusRequester? = null,
    deleteMod: Modifier = Modifier, beforeDelete: () -> Unit = {}
) {
    val status = if (r.missing) "Datei fehlt" else when (r.state) {
        DownloadState.COMPLETED -> "Fertig"
        DownloadState.FAILED -> "Fehlgeschlagen"
        DownloadState.STOPPED -> "Pausiert"
        DownloadState.QUEUED -> waits ?: "Wartet"
        else -> Lang.tr("Lädt {0} %").replace("{0}", r.percent.toString())
    }
    DownloadCard {
        val playable = r.state == DownloadState.COMPLETED && onPlay != null && !r.missing
        // T-224j (P4): the title takes the free width on touch (a fixed 420 dp pushed the buttons off a phone); TV keeps 420 dp
        var titleMod = if (SettingsTouchLogic.titleFillsRow(isTouch())) Modifier.weight(1f) else Modifier.width(420.dp)
        if (focus != null) titleMod = titleMod.focusRequester(focus)
        // T-391: the title is a button of its own (OK plays); before, the cursor on it could not be seen
        var f by remember { mutableStateOf(false) }
        if (playable) titleMod = titleMod.clip(RoundedCornerShape(DS.RadiusKey)).background(focusFill(f, Color.Transparent)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
            .onFocusChanged { f = it.isFocused }.clickable { onPlay?.invoke(r) }
        val bad = r.missing || r.state == DownloadState.FAILED
        FocusInkScope(f && playable) {
            Column(titleMod.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(raw = true, text = r.title, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconLabel(if (bad) AIcon.Warning else null, Lang.tr(status) + "  ·  " + SettingsLogic.fmtBytes(r.bytes), if (f) Color.White else if (bad) DS.Warning else Tok.TextMid, 15.sp, iconSize = 15.dp, raw = true)
                why?.let {
                    Text(raw = true, text = it, color = if (f) Color.White else DS.Warning, fontSize = 15.sp, maxLines = 2)
                }
                // T-127 (DESIGN.md 4.5): fills while it loads or is paused
                if (r.state == DownloadState.DOWNLOADING || r.state == DownloadState.STOPPED) KeyProgress(r.percent / 100f, f, Modifier.padding(top = 2.dp))
            }
        }
        // Queue actions. Pause and resume are one button (same place in the row), so the focus stays on it when the label changes
        if (r.state == DownloadState.COMPLETED && onPlay != null && !r.missing) PillButton("Abspielen", icon = AIcon.Play) { onPlay(r) }
        if (r.state == DownloadState.STOPPED || r.state == DownloadState.DOWNLOADING || r.state == DownloadState.QUEUED) {
            val paused = r.state == DownloadState.STOPPED
            PillButton(if (paused) "Fortsetzen" else "Pausieren", icon = if (paused) AIcon.Play else null) { if (paused) DownloadStore.resume(ctx, r.id) else DownloadStore.pause(ctx, r.id) }
        }
        if (r.state == DownloadState.FAILED) PillButton("Wiederholen", icon = AIcon.Refresh) { DownloadStore.retry(ctx, r.id) }
        // T-227: [beforeDelete] moves the cursor to a neighbour row first (FocusRemove)
        ConfirmPill("Löschen", modifier = deleteMod) { beforeDelete(); DownloadStore.removeId(ctx, r.id) }
    }
}

/** Episode as download item (T-052a): id from the series, season and number. */
fun episodeDownloadItem(item: Item, ep: Episode): Item =
    DownloadLogic.episodeItem(item, ep.season, ep.num, item.title + " S" + ep.season + "E" + ep.num)

/** Menu key on an episode (T-052a): starts its download in the best quality, after the one-time notice. False = refused, with the reason on screen. */
fun startEpisodeDownload(c: Context, item: Item, ep: Episode, url: String, announce: Boolean = true): Boolean {
    val msg = when {
        !noticeAccepted(c) -> "Bestätige erst den Hinweis bei einem Film."
        !DownloadLogic.supported(url) -> "Dieser Stream lässt sich nicht herunterladen."
        !DownloadLogic.hasRoom(DownloadStore.freeBytes(c)) -> "Nicht genug freier Speicher für einen Download."
        else -> null
    }
    if (msg != null) {
        AppToast.show(c, Lang.tr(msg), true)
        return false
    }
    DownloadStore.startBest(c, episodeDownloadItem(item, ep), url)
    // Short confirmation for a single episode; batches show one message for all (see announceQueued)
    if (announce) {
        val title = episodeDownloadItem(item, ep).title
        AppToast.show(c, Lang.tr("Download gestartet: {0}").replace("{0}", title))
    }
    return true
}

/** T-592: several episodes at once. The message counts the queued ones; when all were refused, the reason stays on screen. */
internal fun startEpisodeDownloads(c: Context, item: Item, eps: List<Episode>, urlOf: (Episode) -> String) {
    val queued = eps.count { startEpisodeDownload(c, item, it, urlOf(it), announce = false) }
    if (queued > 0) announceQueued(c, queued)
}

/** One short message for a whole batch, so many queued episodes do not stack up as separate pop-ups. */
fun announceQueued(c: Context, count: Int) {
    AppToast.show(c, Lang.tr("{0} Folgen in der Warteschlange").replace("{0}", count.toString()))
}

/** Downloads tab in the sidebar (T-052a): the list with queue actions, with the sidebar beside it. */
@Composable
fun DownloadsTab(tab: Int, onTab: (Int) -> Unit, onPlay: (DownloadStore.Entry) -> Unit) {
    val ctx = LocalContext.current
    val sideFocus = remember { FocusRequester() }
    var inSidebar by remember { mutableStateOf(false) }
    SidePageBack(inSidebar, sideFocus, onTab)   // T-614: first, so an open series closes before
    // The sidebar padding goes on the content only; on the box it would also push the sidebar to the right.
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().sidebarPad().padding(start = 48.dp, end = DS.PageX, top = 28.dp).returnLevel().verticalScroll(rememberScrollState()),   // T-228
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // T-492: from the list to Settings > Downloads
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("Downloads", color = Color.White, fontSize = spx(38), fontWeight = FontWeight.ExtraBold)
                PillButton("Einstellungen", Modifier.trackFocus(), icon = AIcon.Gear) { SettingsNav.openPage = SettingsNav.DOWNLOADS; onTab(MenuLogic.SETTINGS) }
            }
            DownloadList(ctx, onPlay, onFind = { onTab(1) })
        }
        Sidebar(tab, onTab, Modifier.align(SidebarPrefs.align()), sideFocus) { inSidebar = it }
    }
}

/** Media3 download states (Java constants of androidx.media3.exoplayer.offline.Download). */
private object DownloadState {
    val COMPLETED = androidx.media3.exoplayer.offline.Download.STATE_COMPLETED
    val FAILED = androidx.media3.exoplayer.offline.Download.STATE_FAILED
    val STOPPED = androidx.media3.exoplayer.offline.Download.STATE_STOPPED
    val QUEUED = androidx.media3.exoplayer.offline.Download.STATE_QUEUED
    val DOWNLOADING = androidx.media3.exoplayer.offline.Download.STATE_DOWNLOADING
}
