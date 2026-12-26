package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Loading screen when adding a playlist – deliberately kept calm: emblem and wordmark, four keys that light up one after another ([KeyLoader])
 * and below them the number of entries read so far, large (T-391). A bar with the percentage appears only when the server names the size;
 * the bytes stand in the same line. With "Motion: off" and on a weak device the keys stand still and only the number moves. If it takes very long: a hint (from 15 min). The quotes (from 5 min) and the sayings
 * (from 10 min) are gone (T-140, maintainer decision).
 */
@Composable
fun PlaylistLoadingOverlay() {
    PlaylistStore.langAsk?.let { LangPicker(it); return }
    PlaylistStore.contentAsk?.let { ContentPicker(it); return }
    val moving = Look.motion > 0
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(if (moving) 700 else 0)) }

    val total = PlaylistStore.totalBytes
    val read = PlaylistStore.bytesRead
    val done = PlaylistStore.downloadDone
    val known = total > 0 || done
    val target = when {
        done -> 1f
        total > 0 -> (read.toFloat() / total).coerceIn(0f, 0.99f)
        else -> 0f
    }
    val barW = 480.dp

    // An accidental Back does not cancel: only the second press within 3 s
    var lastBack by remember { mutableLongStateOf(0L) }
    var hint by remember { mutableStateOf(false) }
    BackHandler {
        val now = System.currentTimeMillis()
        if (now - lastBack < 3000) PlaylistStore.cancel() else { lastBack = now; hint = true }
    }
    LaunchedEffect(lastBack) { if (lastBack > 0) { delay(3000); hint = false } }
    // Bring the focus here so the D-pad does not keep paging invisibly in the background
    val holder = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { holder.requestFocus() } }

    // Load time for quotes, sayings and hint
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val started = PlaylistStore.loadStarted
    val elapsed = if (started > 0) now - started else 0L
    var hintClosed by remember { mutableStateOf(false) }
    val showHint = LoadFun.stage(elapsed) >= 3 && !hintClosed && !PlaylistStore.askRequested

    Box(
        Modifier.fillMaxSize().background(Bg).focusRequester(holder).focusable(),
        contentAlignment = Alignment.Center
    ) {
        // T-224c (touch): the column scrolls, so the slow-load hint and its buttons cannot be pushed off a 360 dp high screen
        val loadScroll = FirstStartTouchLogic.loadingColumnScrolls(currentSizeClass())
        Column(
            Modifier.alpha(enter.value).widthIn(max = 760.dp)
                .then(if (loadScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = DS.PageX),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BrandMark(Modifier.size(56.dp))
                BrandWordmark(Modifier.height(22.dp))
            }
            Spacer(Modifier.height(44.dp))
            KeyLoader(h = 56.dp, fraction = if (known) target else null)
            Spacer(Modifier.height(22.dp))
            // T-137/T-140: one total of the entries loaded so far, from the lists the app already holds (updated every second, T-391)
            val total = remember(now / 1000L) { PlaylistStore.channels.size }
            if (total > 0) {
                Text(NumberFormat.getIntegerInstance(Lang.locale()).format(total), color = Tok.TextHi, fontSize = 46.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1, raw = true)
                Text("Einträge geladen", color = Tok.TextMid, fontSize = DS.TextLead)
            } else Text("Playlist wird geladen", color = Tok.TextHi, fontSize = DS.TextSection, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(PlaylistStore.phase, color = Tok.TextMid, fontSize = DS.TextLead, textAlign = TextAlign.Center)
            // T-392: Live TV, movies and series one by one, where the source delivers them in parts (Xtream interface, Stalker). Read from the phase text only
            var stage by remember { mutableStateOf<Int?>(null) }
            LaunchedEffect(PlaylistStore.phase) { ImportFlowLogic.stage(PlaylistStore.phase)?.let { stage = maxOf(it, stage ?: 0) } }
            val ctx = LocalContext.current
            val mask = remember { PlaylistStore.pending(ctx)?.url?.let { PlaylistMode.types(ctx, it) } ?: PlaylistModeLogic.ALL }
            stage?.let { ImportSteps(ImportFlowLogic.states(it, mask), Modifier.padding(top = 18.dp)) }
            Spacer(Modifier.height(20.dp))
            // Same height with and without the bar, so nothing jumps when the size becomes known
            Box(Modifier.width(barW).height(DS.KeyProgress)) { if (known) KeyProgress(target, focused = false) }
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull(LoadKeysLogic.percent(if (known) target else null, done), if (read > 0) mb(read) else null).joinToString("  ·  "),
                color = Tok.TextMid, fontSize = DS.TextBody, style = TNUM, maxLines = 1, raw = true
            )
            if (PlaylistStore.askRequested) {
                Spacer(Modifier.height(18.dp))
                Text("Die Sprachauswahl erscheint, sobald der Download fertig ist.", color = Accent2, fontSize = DS.TextHint)
            }
            if (showHint) {
                Spacer(Modifier.height(24.dp))
                SlowHint(onChoose = { PlaylistStore.requestLanguageChoice() }, onClose = { hintClosed = true; runCatching { holder.requestFocus() } })
            }
            Spacer(Modifier.height(30.dp))
            Text(
                if (hint) "Noch einmal Zurück drücken zum Abbrechen" else "Deine Angaben sind gespeichert – bei einer Unterbrechung geht es beim nächsten Start weiter.",
                color = if (hint) Accent2 else Muted.copy(alpha = 0.85f), fontSize = DS.TextHint, textAlign = TextAlign.Center
            )
            // T-224c (touch): a visible "Cancel" button; it does what the second Back press does (the details stay saved)
            if (FirstStartTouchLogic.showBackButton(currentSizeClass())) {
                Spacer(Modifier.height(16.dp))
                FocusButton("Abbrechen") { PlaylistStore.cancel() }
            }
        }
    }
}

/** Hint after 15 minutes: first English, below it in the app's language (if not English). */
@Composable
private fun SlowHint(onChoose: () -> Unit, onClose: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { first.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
    Column(
        Modifier.fillMaxWidth().windowSurface().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Das dauert gerade sehr lange.", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Sehr große Playlists brauchen lange. Mit der Sprachauswahl lädst du nur die Titel, die du wirklich brauchst.",
            color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, lineHeight = 21.sp
        )
        if (Lang.code() != "en") Text(
            "Das dauert ungewöhnlich lange. Mit der Sprachauswahl lädst du nur die Titel, die du wirklich brauchst.",
            color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp
        )
        // T-140: list buttons, the main action in the accent colour
        KeyGroup { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = group.padding(top = 6.dp)) {
                ListButton("Sprachen wählen", Modifier.weight(1f).focusRequester(first), primary = true, center = true) { onChoose() }
                ListButton("Weiter warten", Modifier.weight(1f), center = true) { onClose() }
            }
        }
    }
}

/**
 * Very large playlist: first explain and ask (all languages or select), then the selection.
 * "Load everything" loads the whole playlist in both steps. The device's language is preselected, otherwise English.
 */
@Composable
private fun LangPicker(ask: PlaylistStore.LangAsk) {
    var step by remember(ask) { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().setupPage(), contentAlignment = if (step == 0) Alignment.Center else Alignment.TopCenter) {
        if (step == 0) LangIntro(ask, onSelect = { step = 1 })
        else LangSelect(ask, onBack = { step = 0 })
    }
}

/** Step 1: explanation – why the app asks, and the choice between "Select languages" and "Load everything". */
@Composable
private fun LangIntro(ask: PlaylistStore.LangAsk, onSelect: () -> Unit) {
    val nf = remember { NumberFormat.getIntegerInstance(Lang.locale()) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { first.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
    // Back: first a hint, the second time cancel (details stay saved)
    var lastBack by remember { mutableLongStateOf(0L) }
    BackHandler {
        val now = System.currentTimeMillis()
        if (now - lastBack < 3000) ask.choose(null) else lastBack = now
    }
    val backHint = System.currentTimeMillis() - lastBack < 3000
    LaunchedEffect(lastBack) { if (lastBack > 0) { delay(3000); lastBack = 0L } }
    val sc = currentSizeClass()
    Column(
        Modifier.widthIn(max = 760.dp)
            .then(if (FirstStartTouchLogic.loadingColumnScrolls(sc)) Modifier.verticalScroll(rememberScrollState()) else Modifier)   // T-224c
            .padding(horizontal = DS.PageX),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BrandMark(Modifier.size(52.dp))
        Text("Welche Inhalte möchtest du sehen?", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(
            "Diese Playlist ist sehr groß: " + nf.format(ask.titles) + " Titel in " + ask.counts.size + " Sprachen.",
            color = Accent2, fontSize = 18.sp
        )
        Text(
            "Wähle die Sprachen, die du sprichst – dann zeigt dir die App nur Filme, Serien und Sender in diesen Sprachen. Das Laden geht deutlich schneller und braucht weniger Speicher. Ändern kannst du das jederzeit unter Einstellungen > Playlists > Sprachen der Inhalte.",
            color = DS.TextSoft, fontSize = 17.sp, lineHeight = 25.sp
        )
        KeyGroup { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = group.padding(top = 8.dp)) {
                FocusButton("Sprachen auswählen", Modifier.focusRequester(first), primary = true) { onSelect() }
                FocusButton("Alles laden") { ask.chooseAll() }
                if (FirstStartTouchLogic.showBackButton(sc)) FocusButton("Abbrechen") { ask.choose(null) }   // T-224c: the double Back, as a button
            }
        }
        Text(
            "„Alles laden“ lädt alle " + nf.format(ask.titles) + " Titel. Das kann einige Minuten dauern.",
            color = Muted, fontSize = 15.sp
        )
        Text(
            if (backHint) "Noch einmal Zurück drücken zum Abbrechen" else "",
            color = Accent2, fontSize = 15.sp
        )
    }
}

/** Step 2: languages as a clear grid (largest first, "No tag" last), buttons at the top. */
@Composable
private fun LangSelect(ask: PlaylistStore.LangAsk, onBack: () -> Unit) {
    val nf = remember { NumberFormat.getIntegerInstance(Lang.locale()) }
    val list = remember(ask) {
        ask.counts.entries.sortedWith(compareBy<Map.Entry<String, Int>>({ it.key == LangTagLogic.UNKNOWN }, { -it.value })).map { it.key to it.value }
    }
    var shown by remember(ask) { mutableStateOf(ask.preselect) }
    val fits = ask.fits(shown)
    val go = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(150)) { runCatching { go.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
    BackHandler { onBack() }
    Column(
        Modifier.widthIn(max = 1000.dp).fillMaxHeight().padding(horizontal = DS.PageX, vertical = DS.PageY),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Sprachen auswählen", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            "Markiere die Sprachen, deren Titel du sehen möchtest. Erkannt wird die Kennzeichnung deines Anbieters (z. B. „DE |“ oder „[TR]“) – bei IPTV ist das die Sprache der Tonspur, nicht das Herkunftsland.",
            color = Muted, fontSize = 15.sp, lineHeight = 21.sp
        )
        KeyGroup { group ->
            Row(group, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FocusButton("Laden", Modifier.focusRequester(go), primary = true) { if (shown.isNotEmpty()) ask.choose(shown) }
                FocusButton("Alles laden") { ask.chooseAll() }
                if (FirstStartTouchLogic.showBackButton(currentSizeClass())) FocusButton("Zurück") { onBack() }   // T-224c
                Column {
                    Text(
                        if (shown.isEmpty()) "Bitte mindestens eine Sprache wählen." else "Gewählt: " + nf.format(ask.titlesOf(shown)) + " Titel",
                        color = if (shown.isEmpty()) DS.Error else Color.White, fontSize = 15.sp
                    )
                    if (shown.isNotEmpty()) Text(
                        if (fits) "Passt in den Speicher dieses Geräts." else "Sehr groß für dieses Gerät – das Laden kann lange dauern.",
                        color = if (fits) Accent2 else DS.Warning, fontSize = 15.sp
                    )
                }
            }
        }
        LazyVerticalGrid(
            GridCells.Adaptive(250.dp), Modifier.weight(1f),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(list, key = { it.first }) { (code, n) ->
                LangTile(code, nf.format(n) + " Titel", code in shown) { shown = if (code in shown) shown - code else shown + code }
            }
        }
    }
}

/** One language: name in the language itself (so everyone recognizes theirs), abbreviation and number of titles. */
@Composable
internal fun LangTile(code: String, count: String, checked: Boolean, onClick: () -> Unit) {
    val unknown = code == LangTagLogic.UNKNOWN
    CheckTile(
        if (unknown) Lang.tr("Ohne Kennung") else LangTagLogic.name(code), count, if (unknown) "" else code.uppercase(),
        if (checked) ContentChoiceLogic.State.ALL else ContentChoiceLogic.State.NONE, onClick = onClick
    )
}

/**
 * T-392: the one tile of the language, country and category choice: check box (all, some, none), name, one line below, a short mark at the end and an
 * arrow for a tile that opens. Key look: solid surface, chosen = accent line, focus = accent fill with light text. No animation, so a page of tiles is
 * cheap to scroll. [title] is shown as given. [onLong] = OK held, long press on touch.
 */
@Composable
internal fun CheckTile(
    title: String, sub: String, tag: String, state: ContentChoiceLogic.State, modifier: Modifier = Modifier, opens: Boolean = false,
    onLong: (() -> Unit)? = null, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val checked = state != ContentChoiceLogic.State.NONE
    val low = if (f) Color.White else Tok.TextMid
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(62.dp)).clip(shape).background(keySurface(f)).focusOutline(f, shape)
                .border(DS.Line, if (f) Accent2 else if (checked) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .semantics { toggleableState = when (state) { ContentChoiceLogic.State.ALL -> ToggleableState.On; ContentChoiceLogic.State.SOME -> ToggleableState.Indeterminate; else -> ToggleableState.Off } }
                .tapOrHold(onLong, onClick)   // T-224c: plain clickable on TV
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(if (checked) Accent1 else focusTint(DS.KeyTrack)),
                contentAlignment = Alignment.Center
            ) {
                FocusInkScope(false) {
                    if (state == ContentChoiceLogic.State.ALL) AppIcon(AIcon.Check, OnAccent, size = 16.dp)
                    else if (state == ContentChoiceLogic.State.SOME) Box(Modifier.size(width = 12.dp, height = 3.dp).background(OnAccent))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = if (sub.isEmpty()) 2 else 1, overflow = TextOverflow.Ellipsis, raw = true)
                if (sub.isNotEmpty()) Text(sub, color = low, fontSize = DS.TextHint, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (tag.isNotEmpty()) Text(tag, color = low, fontSize = DS.TextHint, fontWeight = FontWeight.Bold, maxLines = 1, raw = true)
            if (opens) AppIcon(AIcon.Right, low, size = 18.dp)
        }
    }
}

private fun mb(b: Long): String =
    if (b < 1_048_576) String.format(Locale.getDefault(), "%d KB", b / 1024)
    else String.format(Locale.getDefault(), "%.1f MB", b / 1_048_576.0)

/**
 * T-100: live status of a playlist load inside the settings (Settings > Playlists and Settings > Diagnostics). "Reload"
 * there keeps the shown list, so the full loading screen does not appear; before, nothing showed that the load ran.
 * Shows the phase, a progress line with MB and percent while loading, and "Done" for a few seconds afterwards.
 * Errors are shown by the pages themselves (refresh error line), as before.
 */
@Composable
fun PlaylistLoadInline() {
    val loading = PlaylistStore.loading
    var wasLoading by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        val err = PlaylistStore.error ?: PlaylistStore.refreshError
        if (ReloadStatusLogic.showDone(wasLoading, loading, err)) { done = true; delay(ReloadStatusLogic.DONE_SHOWN_MS); done = false }
        wasLoading = loading
        if (loading) done = false
    }
    if (!loading && !done) return
    val shape = RoundedCornerShape(DS.RadiusKey)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Surf).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!loading) {
            IconLabel(AIcon.Check, "Fertig", Accent2, 16.sp, FontWeight.SemiBold)
            return@Column
        }
        val read = PlaylistStore.bytesRead
        val f = ReloadStatusLogic.fraction(PlaylistStore.totalBytes, read, PlaylistStore.downloadDone)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LoadingCircle(26.dp, afterMs = 0L)
            Column(Modifier.weight(1f)) {
                Text("Playlist wird geladen", color = Tok.TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (PlaylistStore.phase.isNotBlank()) Text(PlaylistStore.phase, color = Tok.TextMid, fontSize = 15.sp)
            }
            Text(
                listOfNotNull(LoadKeysLogic.percent(f, PlaylistStore.downloadDone), if (read > 0) mb(read) else null).joinToString("  ·  "),
                color = Tok.TextMid, fontSize = 15.sp, style = TNUM, maxLines = 1, raw = true
            )
        }
        if (f != null) KeyProgress(f, focused = false)
    }
}

/**
 * Thin line of a running load. With a known share it shows that share ([fraction]); without one a short piece moves through, so
 * it is not read as "30 percent done". With motion off and on a weak device the piece stands in the middle.
 */
@Composable
private fun LoadProgressLine(fraction: Float?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(3.dp).background(DS.KeyTrack)) {
        // Jumps to the new value: easing it would draw every frame of the page behind while the list loads (T-391)
        if (fraction != null) Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(AccentMark))
        else {
            val seg = maxWidth * 0.28f
            val moving = Look.motion > 0 && !DevicePerf.reduceVisuals
            val sweep = if (moving) rememberLoopPhase(2400, stepMs = LoopAnimLogic.BAR_STEP_MS) else null   // T-310
            val x = if (sweep != null) (maxWidth + seg) * (-0.3f + 1.35f * sweep.value) - seg else (maxWidth - seg) / 2
            Box(Modifier.offset(x = x).width(seg).fillMaxHeight().background(AccentMark))
        }
    }
}

/**
 * T-347 (#387): the line at the top of every page while a playlist reload runs and the list stays on screen (the full loading
 * screen shows only when there is no list). Bytes read against the size the server reports; takes no focus.
 */
@Composable
fun ReloadLine(modifier: Modifier = Modifier) {
    if (!ReloadStatusLogic.showLine(PlaylistStore.loading, PlaylistStore.heavy, PlaylistStore.channels.isNotEmpty())) return
    LoadProgressLine(ReloadStatusLogic.fraction(PlaylistStore.totalBytes, PlaylistStore.bytesRead, PlaylistStore.downloadDone), modifier)
}
