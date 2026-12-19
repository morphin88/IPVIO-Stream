package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.lerp
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

fun openTrailer(ctx: Context, key: String?, title: String) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse(TrailerLogic.externalUrl(key, title))).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    // From an activity the trailer app starts in the app's own task, so Back returns to the detail page;
    // a new task is only needed when the context is not an activity
    if (ctx !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        ctx.startActivity(i)
    } catch (e: Exception) {
        AppToast.show(ctx, Lang.tr("Keine App zum Öffnen des Trailers gefunden"), true)
    }
}

fun openExternal(ctx: Context, url: String, title: String) {
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url), "video/*").putExtra("title", title)
    try {
        ctx.startActivity(Intent.createChooser(i, "Externer Player").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION))
    } catch (e: Exception) {
        AppToast.show(ctx, Lang.tr("Kein externer Player installiert (z. B. VLC)"), true)
    }
}

private val QORDER = listOf("4K", "FHD", "HD")

/** Position of the first episode in the detail page list (0 = header, 1 = seasons/sections). */
/** Position of the episodes area (seasons left, episodes right) in the page list: 0 = header, 1 = episodes */
private const val EP_PANE = 1

/** Up to this length the description is always shown completely (no "Read more"). */
private const val FULL_TEXT_CHARS = 800

/**
 * Detail page. Series with a placeholder (episodes are only loaded on opening, see [LazySeries]) fetch their episodes first;
 * while that runs, the page shows a spinner, on an error "Try again".
 */
@Composable
fun DetailScreen(
    item: Item, all: List<Item>, onPlay: (String, String, Long) -> Unit,
    onPerson: (PersonRef) -> Unit, onOpenItem: (Item) -> Unit, onBack: () -> Unit,
    embedded: Boolean = false, autoFocus: Boolean = true, onTopUp: (() -> Unit)? = null,
    showActions: Boolean = true,
    // T-225: cinema view only. Coming back to a director chip asks the cinema view to open the detail (the chips exist only then)
    onRestoreOpen: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    // T-286: U2, the detail page is drawn (once per app process); counted from the moment it was opened
    val openedAt = remember { SpeedLog.now() }
    LaunchedEffect(Unit) { if (!embedded) SpeedLog.milestone("U2", t0 = openedAt) }
    // Detail page of a movie or series, also when embedded in the category list: no focus centring, the page does not
    // jump while moving (see SmoothSpec). Embedded, the list above moves only as far as needed (issue #241, T-161)
    DisposableEffect(embedded) {
        FocusScrollMode.off = true
        onDispose { FocusScrollMode.off = false }
    }
    var tryNo by remember(item.id) { mutableIntStateOf(0) }
    // Cinema preview without buttons (info only) does not need the episodes
    val need = LazySeries.isStub(item) && showActions
    var full by remember(item.id) { mutableStateOf(LazySeries.full(item).takeIf { it !== item }) }
    var failed by remember(item.id) { mutableStateOf(false) }
    if (need && full == null) {
        LaunchedEffect(item.id, tryNo) {
            failed = false
            val r = LazySeries.load(ctx, item)
            if (r != null) full = r else failed = true
        }
        BackHandler(enabled = !embedded, onBack = onBack)
        val retry = remember { FocusRequester() }
        LaunchedEffect(failed) { if (failed && !embedded) { delay(120); runCatching { retry.requestFocus() } } }
        Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!failed) {
                    Spinner(Accent2, Modifier.size(48.dp))
                    Text("Folgen werden geladen …", color = Muted, fontSize = 18.sp)
                } else {
                    Text(item.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen.", color = Muted, fontSize = 17.sp)
                    // Stalker portal: what the portal answered (masked), so the cause can be found
                    if (StalkerLogic.isLazy(item) && StalkerApi.lastSeriesDetail.isNotEmpty()) {
                        Text(StalkerApi.lastSeriesDetail, color = Muted, fontSize = 15.sp, raw = true, maxLines = 6,
                            modifier = Modifier.widthIn(max = 760.dp))
                    }
                    PillButton("Erneut versuchen", Modifier.focusRequester(retry)) { tryNo++ }
                    if (!embedded) PillButton("Zurück", light = true) { onBack() }
                }
            }
        }
        return
    }
    DetailScreenFull(
        if (need) full ?: item else item, all, onPlay, onPerson, onOpenItem, onBack,
        embedded, autoFocus, onTopUp, showActions, onRestoreOpen
    )
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun DetailScreenFull(
    item: Item, all: List<Item>, onPlay: (String, String, Long) -> Unit,
    onPerson: (PersonRef) -> Unit, onOpenItem: (Item) -> Unit, onBack: () -> Unit,
    // Cinema view: embedded below the title row (no own back button, no automatic focus, Up at the header passes on)
    embedded: Boolean = false, autoFocus: Boolean = true, onTopUp: (() -> Unit)? = null,
    // false = info only (cinema preview): no buttons, no season bar
    showActions: Boolean = true,
    onRestoreOpen: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var heroFocused by remember { mutableStateOf(false) }
    LaunchedEffect(heroFocused) {
        // embedded (inside the category list): the list above scrolls; a second scroll here made the view jitter
        if (heroFocused && !embedded) repeat(4) { delay(70); listState.scrollToItem(0) }
    }
    BackHandler(enabled = !embedded, onBack = onBack)
    var meta by remember(item.id) { mutableStateOf(MetaRepo.cached(item)) }
    var metaDone by remember(item.id) { mutableStateOf(!MetaRepo.usable(item) || item.kind == Kind.LIVE) }
    // The age rating is fetched for older stored details only on the real detail page, not in the list preview (1.4.5)
    val needAge = !embedded || showActions
    LaunchedEffect(item.id, needAge) {
        MetaRepo.extended(ctx, item, needAge = needAge)?.let { meta = it }
        metaDone = true
    }
    val credits by produceState<Credits?>(null, meta?.tmdbId) {
        val m = meta
        value = if (m != null && m.tmdbId > 0) CreditsRepo.credits(ctx, m) else null
    }
    // Match against the whole playlist in the background (an index is built the first time)
    val similar by produceState(emptyList<Item>(), credits, all) {
        val c = credits ?: return@produceState
        // T-108 (E20): database mode: matched against the whole database
        value = withContext(Dispatchers.Default) { (DbMatch.matches(c.similar, 30) ?: LibMatch.matches(all, c.similar, 30)).filter { s -> s.id != item.id } }
    }

    val seasons = remember(item) { item.episodes.map { it.season }.distinct().sorted() }
    // Resume point: the page opens at this season and the section with this episode
    val resume = WatchStore.entries.firstOrNull { it.itemId == item.id }
    val resumeSE = remember(resume) { resume?.let { r -> if (r.season > 0 || r.ep > 0) r.season to r.ep else ResumeLogic.seasonEp(r.title) } }
    // Back from the player: open at exactly the episode that played last (once), otherwise at the resume point
    // T-085: read again on every return from the player (the page stays composed under the player)
    val retVer = DetailReturn.version
    val retSE = remember(item.id, retVer) { DetailReturn.take(item.id)?.takeIf { it.first > 0 || it.second > 0 } }
    val startSE = retSE ?: resumeSE
    var season by remember(item.id) { mutableIntStateOf(startSE?.first?.takeIf { it in seasons } ?: seasons.firstOrNull() ?: 1) }
    val eps = remember(item, season) { item.episodes.filter { it.season == season } }
    // Counter: raised after marking by hand so that checkmarks and buttons redraw
    var progVer by remember(item.id) { mutableIntStateOf(0) }
    val progress = remember(item.id, progVer) { EpProgress.of(ctx, item.id).toMap() }

    val saved = remember(item.id) { VariantPref.get(ctx, item.id) }
    var prefQ by remember(item.id) { mutableStateOf(saved.first) }
    var prefLang by remember(item.id) { mutableStateOf(saved.second) }
    var prefLabel by remember(item.id) { mutableStateOf(saved.third) }
    val allVars = remember(item) { item.episodes.flatMap { it.variants } }
    val qualities = remember(item) { QORDER.filter { q -> allVars.any { it.quality == q } } }
    val langs = remember(item) { allVars.mapNotNull { it.lang }.distinct().sorted() }
    val labels = remember(item) { allVars.map { it.label }.filter { it.isNotBlank() }.distinct() }
    val multi = item.kind == Kind.SERIES && item.episodes.any { it.variants.size > 1 }
    // Movies: the same movie in other qualities (own entries of the provider)
    val movieAlts by produceState(listOf(item), item, all) {
        // T-099: also the same movie in the other languages (lists show one language version per title)
        if (item.kind == Kind.MOVIE) value = withContext(Dispatchers.Default) { Sources.withLanguages(item, all) }
    }
    val movieQs = remember(movieAlts) { QORDER.filter { q -> movieAlts.any { it.quality == q } } }
    // Round 14: choose the source of a movie explicitly (same movie several times in the playlist, e.g. HD and 4K)
    val movieVars: List<Variant> = remember(movieAlts) { Sources.asVariants(movieAlts) }
    // T-099: a series in other languages is its own entry of the provider; the language choice opens that version
    // T-108e (E17): database mode: the versions are read from the database first (background), then the same lookup
    // T-287: also read again when the database becomes readable (a page opened over the home snapshot before the list was there)
    val seriesLangs by produceState(remember(item) { if (item.kind == Kind.SERIES) LangVersions.others(item) else emptyList() }, item, PlaylistStore.dbKey) {
        if (item.kind != Kind.SERIES || PlaylistStore.dbKey == null) return@produceState
        withContext(BgWork.io) { LangVersions.loadDb(ctx, item) }
        value = LangVersions.others(item)
    }

    fun save() = VariantPref.set(ctx, item.id, prefQ, prefLang, prefLabel)
    val qCap = remember { PlaybackPrefs.cap(ctx) }
    fun pick(ep: Episode) = pickVariant(ep, prefQ, prefLang, prefLabel, qCap)
    val playUrl = if (item.kind == Kind.SERIES) eps.firstOrNull()?.let { pick(it).url }
        else DownloadStore.localUrlFor(ctx, item) ?: (movieVars.firstOrNull { it.label == prefLabel }?.url ?: item.url)

    val tmdbId = meta?.tmdbId
    val imdbId = meta?.imdbId
    val isTv = meta?.isTv == true
    // Long seasons (One Piece & co.): fetch TMDB seasons to use them as sections
    val needTmdbSeasons = remember(item) {
        item.kind == Kind.SERIES && item.episodes.groupBy { it.season }.values.any { it.size > EpisodeLogic.LONG || it.first().num > 1 }
    }
    val tmdbSeasons by produceState(emptyList<EpisodeLogic.TmdbSeason>(), tmdbId, isTv) {
        val id = tmdbId
        if (needTmdbSeasons && isTv && id != null && id > 0) value = MetaRepo.tvSeasons(ctx, id)
    }
    val groups = remember(eps, season, tmdbSeasons) { EpisodeLogic.groups(eps, season, seasons.size, tmdbSeasons) }
    // On season change to the left: land in the last section; "Go to episode" in another season: jump there
    val enterAtEnd = remember { booleanArrayOf(false) }
    val pendingNum = remember { intArrayOf(-1) }
    // Season change with Right: start at episode 1 of the new season (not at the last watched)
    val startFirst = remember { booleanArrayOf(false) }
    // Position in the season where the list stands – the shown section follows from it
    var anchor by remember(item.id, season) {
        mutableIntStateOf(
            when {
                pendingNum[0] > 0 -> EpisodeLogic.indexOfNum(eps, pendingNum[0]).also { pendingNum[0] = -1 }
                enterAtEnd[0] -> (groups.lastOrNull()?.from ?: 0).also { enterAtEnd[0] = false }
                startFirst[0] -> 0.also { startFirst[0] = false }
                startSE != null && startSE.first == season -> EpisodeLogic.indexOfNum(eps, startSE.second)
                else -> 0
            }.coerceAtLeast(0)
        )
    }
    val gi = EpisodeLogic.groupOf(groups, anchor)
    val group = groups.getOrNull(gi)
    val shown = remember(eps, group) { if (group == null) emptyList() else eps.subList(group.from, group.to + 1) }
    // Info from the matching TMDB season (with continuous numbering not season 1 of the playlist)
    val metaSeason = group?.tmdbSeason ?: season
    // New with a different TMDB match (the detail page can correct a wrongly stored match on opening)
    var epCache by remember(item.id, tmdbId) { mutableStateOf<Map<Int, List<EpMeta>>>(emptyMap()) }
    var epLoading by remember(item.id, tmdbId) { mutableStateOf(false) }
    LaunchedEffect(tmdbId, imdbId, metaSeason) {
        if (item.kind == Kind.SERIES && isTv && tmdbId != null && tmdbId > 0 && metaSeason >= 0 && epCache[metaSeason] == null) {
            epLoading = true
            // IMDb ratings per episode only with the same count (IMDb splits long anime differently)
            val sameCount = group == null || (group.offset == 0 && metaSeason == season)
            val res = MetaRepo.season(tmdbId, metaSeason, if (sameCount) imdbId else null)
            epCache = epCache + (metaSeason to res)
            epLoading = false
        }
    }
    val epMetas = epCache[metaSeason] ?: emptyList()
    fun metaOf(ep: Episode): EpMeta? {
        val g = group ?: return null
        if (g.tmdbSeason < 0) return null
        val n = EpisodeLogic.tmdbNum(g, ep.num)
        return epMetas.firstOrNull { it.num == n } ?: if (g.offset > 0) epMetas.firstOrNull { it.num == ep.num } else null
    }

    val playFocus = remember { FocusRequester() }
    // Back from a person or a similar title: go back there, not to "Resume"
    var topMoreFocused by remember { mutableStateOf(false) }
    var topRowFocused by remember { mutableStateOf(false) }
    val memKey = remember(item.id) { DetailFocus.last.remove(item.id) }
    var restored by remember(item.id) { mutableStateOf(memKey == null) }
    val restoreReq = remember { FocusRequester() }
    val castState = rememberLazyListState()
    val simState = rememberLazyListState()
    LaunchedEffect(autoFocus) { if (autoFocus && memKey == null && retSE == null) runCatching { playFocus.requestFocus() } }
    LaunchedEffect(memKey, similar, credits, showActions) {
        if (memKey == null || restored) return@LaunchedEffect
        val (target, id) = FocusReturnLogic.parseDetailKey(memKey) ?: return@LaunchedEffect
        // T-225: back from the page of a director: the chip in the header gets the focus again (before: "Play", or the title
        // row in the cinema view). Only the first three directors have a chip (see below).
        if (target == FocusReturnLogic.DetailTarget.DIRECTOR) {
            if (credits?.directors?.take(3)?.any { it.id.toString() == id } != true) return@LaunchedEffect
            if (!showActions) { onRestoreOpen?.invoke(); return@LaunchedEffect }
            listState.scrollToItem(0)
            repeat(3) { withFrameNanos { } }
            if (runCatching { restoreReq.requestFocus() }.getOrDefault(false)) restored = true
            return@LaunchedEffect
        }
        val isSim = target == FocusReturnLogic.DetailTarget.SIMILAR
        val idx = if (isSim) similar.indexOfFirst { it.id == id } else credits?.cast?.indexOfFirst { it.id.toString() == id } ?: -1
        if (idx >= 0) {
            listState.scrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
            repeat(3) { withFrameNanos { } }
            (if (isSim) simState else castState).scrollToItem(idx)
            repeat(3) { withFrameNanos { } }
            runCatching { restoreReq.requestFocus() }
            restored = true
        }
    }
    // If the target is not found (list changed), go to "Play" normally after a short time
    LaunchedEffect(memKey) {
        if (memKey == null) return@LaunchedEffect
        delay(5000)
        if (!restored) { restored = true; if (autoFocus) runCatching { playFocus.requestFocus() } }
    }

    // Description: 4 lines by default, expandable with "Read more"
    var descExpanded by remember(item.id) { mutableStateOf(false) }
    var descOverflow by remember(item.id) { mutableStateOf(false) }

    // Season, section and episode focus (index = position in the season)
    val seasonReq = remember { FocusRequester() }
    val seasonRowState = rememberLazyListState()
    val groupReq = remember { FocusRequester() }
    val groupRowState = rememberLazyListState()
    val epReqs = remember(item.id) { HashMap<Int, FocusRequester>() }
    val epFocusIdx = remember(item.id) { intArrayOf(0) }
    // Target for the next focus change (-1 = first episode of the section). Separate from epFocusIdx because on
    // season change the old row disappears and Compose briefly puts focus on some new row.
    val targetIdx = remember(item.id) { intArrayOf(-1) }
    var focusedIdx by remember(item.id) { mutableIntStateOf(-1) }
    var refocusEp by remember { mutableStateOf(false) }
    // Episode list (right in the episodes area); the area itself is as tall as the picture, the episodes scroll inside
    val epListState = rememberLazyListState()
    val paneH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 72).dp.coerceAtLeast(360.dp)
    var focusTick by remember { mutableIntStateOf(0) }
    var jumpOpen by remember(item.id) { mutableStateOf(false) }
    // Serien-Detail (B-135): playback options (source, quality, language) are folded away behind one button
    var showOptions by remember(item.id) { mutableStateOf(false) }
    var jumpText by remember(item.id) { mutableStateOf("") }
    val jumpReq = remember { FocusRequester() }

    fun epReq(i: Int): FocusRequester = epReqs.getOrPut(i) { FocusRequester() }

    fun switchSeason(delta: Int) {
        val ni = seasons.indexOf(season) + delta
        if (ni in seasons.indices) {
            enterAtEnd[0] = delta < 0
            startFirst[0] = delta > 0
            season = seasons[ni]
            // always land on the first episode (of the section), not on the old position
            targetIdx[0] = -1
            refocusEp = true
        }
    }

    /** Left/Right in the episode list: next section (at its first episode); at the end of the season on to the next season. */
    fun switchGroup(delta: Int) {
        val ni = gi + delta
        if (ni in groups.indices) {
            val g = groups[ni]
            targetIdx[0] = g.from
            anchor = g.from
            refocusEp = true
        } else switchSeason(delta)
    }

    fun focusActiveSeason() {
        scope.launch {
            seasonRowState.scrollToItem((seasons.indexOf(season) - 2).coerceAtLeast(0))
            withFrameNanos { }
            withFrameNanos { }
            runCatching { seasonReq.requestFocus() }
        }
    }

    fun focusActiveGroup() {
        scope.launch {
            groupRowState.scrollToItem((gi - 2).coerceAtLeast(0))
            withFrameNanos { }
            withFrameNanos { }
            runCatching { groupReq.requestFocus() }
        }
    }

    /** "Go to episode": switch section and focus the episode (also in another season). */
    fun doJump() {
        val n0 = jumpText.trim().toIntOrNull() ?: return
        jumpOpen = false
        jumpText = ""
        // Number in the season, in another season or as total number across all seasons (e.g. 100)
        val tgt = EpisodeLogic.locate(item.episodes, season, n0)
        if (tgt == null) {
            AppToast.show(ctx, Lang.tr("Es gibt nur ${item.episodes.size} Folgen"))
            return
        }
        val (tSeason, n) = tgt
        if (tSeason != season) {
            pendingNum[0] = n
            targetIdx[0] = item.episodes.filter { it.season == tSeason }.sortedBy { it.num }.indexOfFirst { it.num == n }.coerceAtLeast(0)
            season = tSeason
            refocusEp = true
            focusTick++
            return
        }
        val idx = EpisodeLogic.indexOfNum(eps, n)
        if (idx < 0) return
        anchor = idx
        targetIdx[0] = idx
        refocusEp = true
        focusTick++
    }

    LaunchedEffect(jumpOpen) { if (jumpOpen) { delay(80); runCatching { jumpReq.requestFocus() } } }

    // Back from the player: open the season that played last, then highlight its episode (once per return)
    var retDone by remember(retSE) { mutableStateOf(false) }
    LaunchedEffect(retSE) {
        val want = retSE?.first ?: return@LaunchedEffect
        if (want in seasons && want != season) season = want
    }
    LaunchedEffect(retSE, season, eps.size) {
        val r = retSE ?: return@LaunchedEffect
        if (retDone || season != r.first) return@LaunchedEffect
        retDone = true
        delay(120)
        val idx = EpisodeLogic.indexOfNum(eps, r.second)
        if (idx >= 0 && eps.isNotEmpty()) { targetIdx[0] = idx; refocusEp = true; focusTick++ }
        else runCatching { playFocus.requestFocus() }
    }

    LaunchedEffect(season, gi, focusTick) {
        seasonRowState.scrollToItem((seasons.indexOf(season) - 2).coerceAtLeast(0))
        epListState.scrollToItem(0)
        if (groups.size > 1) groupRowState.scrollToItem((gi - 2).coerceAtLeast(0))
        if (refocusEp) {
            refocusEp = false
            val g = group ?: return@LaunchedEffect
            val t = targetIdx[0]
            targetIdx[0] = -1
            val idx = (if (t < 0) g.from else t).coerceIn(g.from, g.to)
            epFocusIdx[0] = idx
            val row = idx - g.from
            withFrameNanos { }
            // Put the episodes area at the end of the page and make the target episode visible in the episode list
            listState.scrollToItem(EP_PANE)
            epListState.scrollToItem((row - 1).coerceAtLeast(0))
            // Try several times: the new row may only be there after a frame or two
            focusedIdx = -1
            for (k in 0 until 10) {
                withFrameNanos { }
                if (focusedIdx == idx) break
                runCatching { epReq(idx).requestFocus() }
                delay(30)
            }
        }
    }

    // T-080: while the trailer plays on the detail page it is centred and the description and file info step aside
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val headerTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    var trailerPaused by remember(item.id) { mutableStateOf(false) }
    var trailerMenu by remember { mutableStateOf(false) }
    var trailerInApp by remember { mutableStateOf(false) }
    val trailerOk = !embedded && showActions && item.kind != Kind.LIVE && !DemoMode.active && General.trailerPreview && TrailerLogic.validKey(meta?.trailerKey)
    // T-224g (D6): no automatic trailer on phone and tablet; it would cover the button rows. The "Trailer" button plays it.
    val touchDevice = isTouch()
    val trailerAuto = trailerOk && DetailTouchLogic.autoTrailer(touchDevice)
    // T-349: the trailer plays only while the cursor is still (no key for CalmLogic.QUIET_MS); a key press stops it within about 250 ms
    var cursorStill by remember { mutableStateOf(Calm.isCalm(CalmLogic.QUIET_MS)) }
    LaunchedEffect(Unit) { while (true) { delay(250); cursorStill = Calm.isCalm(CalmLogic.QUIET_MS) } }
    val previewActive = trailerAuto && !trailerPaused && cursorStill && (if (touchInput) headerTop else heroFocused)
    // T-080: the trailer is really on the screen (the WebView has reported playback)
    val trailerVisible = TrailerHole.rect != null
    // T-345: Back while the trailer plays does what "Trailer stoppen" does; the page stays. Declared after the page's own Back
    // handler, so it is called first while it is enabled.
    BackHandler(enabled = !embedded && trailerVisible && !trailerPaused) { trailerPaused = true }
    Box(Modifier.fillMaxSize().holeBackground(Bg)) {
        // Round 15: layout like the big picture of the home screen (image on the right, faded into the background at the left and bottom)
        // 17c: calm background image (the constant zoom cost too much computing time on the Fire TV)
        // While the trailer plays under the page the picture steps aside (TrailerHole)
        meta?.backdrop?.let { AsyncImage(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = if (TrailerHole.rect != null && !embedded) 0f else 1f }, contentScale = ContentScale.Crop, alignment = Alignment.TopEnd) }
        // Trailer behind the header after 2 s, like Prime Video (only on the real detail page, while the header has focus)
        if (trailerAuto) {
            // Remote (TV): while the header buttons have focus. Touch: while the header is on screen (previewActive)
            TrailerPreview(meta?.trailerKey, active = previewActive, modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.8f).aspectRatio(16f / 9f), trailerLang = meta?.trailerLang)
        }
        // T-080: no dark gradients while the trailer plays, so the picture is seen as it is
        if (!trailerVisible) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Bg, 0.3f to Bg.copy(alpha = .92f), 0.55f to Bg.copy(alpha = .5f), 0.8f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Bg.copy(alpha = .5f), 0.2f to Color.Transparent, 0.55f to Bg.copy(alpha = .78f), 0.8f to Bg)))
        }
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(horizontal = 28.dp, vertical = 36.dp)) {
            item {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = dpx(if (embedded) 400 else 560)).then(if (trailerVisible) Modifier.fillParentMaxHeight() else Modifier)
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                if (onTopUp != null) {
                                    // Topmost control in the header ("Read more", otherwise the first button row): push the title row
                                    // down again. This is decided here itself, not via the focus search (which found
                                    // invisible targets in the shifted title row).
                                    val moreShown = showActions && (descOverflow || descExpanded) && (descExpanded || (meta?.overview?.length ?: 0) > FULL_TEXT_CHARS)
                                    if (topMoreFocused || (!moreShown && topRowFocused)) { onTopUp(); return@onPreviewKeyEvent true }
                                    return@onPreviewKeyEvent false
                                }
                                scope.launch { listState.scrollToItem(0) }
                            }
                            false
                        }
                        .onFocusChanged { heroFocused = it.hasFocus }
                ) {
                    Column(Modifier.align(if (embedded && !showActions) Alignment.TopStart else Alignment.BottomStart).widthIn(max = dpx(980)).padding(bottom = dpx(18)), verticalArrangement = Arrangement.spacedBy(dpx(12))) {
                        // Round 17b: overline with glow bar, huge title (design "Cinematic Remake", picture 2)
                        if (!trailerVisible) Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
                            Kicker(kindLabel(item.kind), raw = false)
                            qualityOf(item)?.let { PreviewQualityBadge(it) }
                        }
                        if (!trailerVisible) Text(raw = true, text = item.title, color = Tok.TextHi, fontSize = spx(84), lineHeight = spx(84), fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // T-240 (issue #338): MDBList ratings join the IMDb and Rotten Tomatoes row (T-211 phase A, B-207)
                        val mdbChips = MdbListLogic.chips(rememberMdbRatings(meta, enabled = showActions && item.kind != Kind.LIVE && !trailerVisible))
                        if (!trailerVisible) HeroMetaLine(item, meta, dots = false, mdb = mdbChips)
                        // Tracks of the file read from its header (T-033, issue #24); series: first episode of the shown season
                        if (showActions && item.kind != Kind.LIVE && !DemoMode.active && !trailerVisible) playUrl?.let { ProbeLine(it) }
                        // Movie started: small progress bar with remaining time
                        if (!trailerVisible && item.kind != Kind.SERIES && resume != null && resume.dur > 0 && !ResumeLogic.finished(resume.pos, resume.dur)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                                Box(Modifier.width(dpx(180)).height(DS.ProgressHeight)) {
                                    Box(Modifier.fillMaxWidth((resume.pos.toFloat() / resume.dur).coerceIn(0f, 1f)).fillMaxHeight().background(Accent2))
                                }
                                Text("noch " + ((resume.dur - resume.pos) / 60000).coerceAtLeast(1) + " Min", color = Muted, fontSize = spx(15))
                            }
                        }
                        if (!trailerVisible) {
                        if (meta?.overview == null && !metaDone) {
                            // Loading skeleton instead of briefly "No description found."
                            val sk = shimmerColor()
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SkeletonBox(Modifier.fillMaxWidth(0.92f).height(16.dp), sk)
                                SkeletonBox(Modifier.fillMaxWidth(0.86f).height(16.dp), sk)
                                SkeletonBox(Modifier.fillMaxWidth(0.6f).height(16.dp), sk)
                            }
                        } else if (meta?.overview != null || !MetaRepo.usable(item)) Text(
                            // polish P3: without a description and with a TMDB key, nothing is shown (no "not found" line)
                            raw = meta?.overview != null,
                            text = meta?.overview ?: if (MetaRepo.usable(item)) "Keine Beschreibung gefunden." else "Tipp: Unter Einstellungen > API-Schlüssel einen eigenen TMDB-Schlüssel eintragen, dann erscheinen hier Beschreibung, Cover und Bewertungen.",
                            color = Tok.TextMid, fontSize = spx(17), lineHeight = spx(25),
                            // Short and medium descriptions (up to about 800 characters) are shown completely, without "Read more".
                            // In the cinema preview (without buttons) it is at most 6 lines.
                            maxLines = if (descExpanded || (showActions && (meta?.overview?.length ?: 0) <= FULL_TEXT_CHARS)) Int.MAX_VALUE
                                else if (!showActions) 8 else 4,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { if (!descExpanded) descOverflow = it.hasVisualOverflow }
                        )
                        if (showActions && (descOverflow || descExpanded) && (descExpanded || (meta?.overview?.length ?: 0) > FULL_TEXT_CHARS)) {
                            DetailPill(if (descExpanded) "Weniger" else "Mehr lesen", Modifier.onFocusChanged { topMoreFocused = it.isFocused }, trailing = if (descExpanded) AIcon.Up else AIcon.Down) { descExpanded = !descExpanded }
                        }
                        }
                        if (showActions) {
                        Spacer(Modifier.height(4.dp))
                        // Buttons in the style of the big picture, smaller (round 15). Padding: the enlarged button would otherwise be cut off.
                        // Two rows: Play/Resume/From start on top, below List, Favorite, Trailer, External. So nothing is
                        // cut off at the right edge any more. Padding: the enlarged button would otherwise be cropped.
                        Column(
                            Modifier.offset(x = (-8).dp).padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(dpx(12))
                        ) {
                            val bh = 44
                            ActionRow(Modifier.onFocusChanged { topRowFocused = it.hasFocus }, dpx(12)) {
                                if (trailerVisible) HeroButton(if (trailerPaused) "Trailer weiter" else "Trailer stoppen", if (trailerPaused) AIcon.Play else AIcon.Close, false, Modifier, bh) { trailerPaused = !trailerPaused }
                                if (resume != null) {
                                    val oneSeason = seasons.size <= 1
                                    val label = when {
                                        item.kind != Kind.SERIES -> "Fortsetzen · " + (resume.pos / 60000) + " Min"
                                        resumeSE == null -> "Fortsetzen"
                                        resume.next -> "Weiter mit " + (if (oneSeason) "Folge ${resumeSE.second}" else "S${resumeSE.first} · Folge ${resumeSE.second}")
                                        else -> "Fortsetzen · " + (if (oneSeason) "Folge ${resumeSE.second}" else "S${resumeSE.first} · Folge ${resumeSE.second}")
                                    }
                                    HeroButton(label, AIcon.Play, true, Modifier.focusRequester(playFocus), bh) {
                                        // current address from the playlist (the stored one can be outdated after a refresh)
                                        val t = WatchStore.target(ctx, item, resume)
                                        onPlay(t.second, t.first, resume.pos)
                                    }
                                    HeroButton("Von vorn", AIcon.Rewind, false, Modifier, bh) { playUrl?.let { onPlay(it, item.title + (if (item.kind == Kind.SERIES) " S" + season + "E" + (eps.firstOrNull()?.num ?: 1) else ""), 0L) } }
                                } else {
                                    // Watched movie: "Play again" instead of "Play"
                                    val seenMovie = item.kind == Kind.MOVIE && progress[ResumeLogic.key(0, 0)]?.done == true
                                    HeroButton(if (seenMovie) "Erneut abspielen" else "Abspielen", if (seenMovie) AIcon.Rewind else AIcon.Play, true, Modifier.focusRequester(playFocus), bh) {
                                        playUrl?.let { onPlay(it, item.title + (if (item.kind == Kind.SERIES) " S" + season + "E" + (eps.firstOrNull()?.num ?: 1) else ""), 0L) }
                                    }
                                }
                            }
                            if (!trailerVisible) ActionRow(Modifier, dpx(12)) {
                                val inList = Library.isWatch(item.id)
                                HeroButton(if (inList) "In Meiner Liste" else "Meine Liste", if (inList) AIcon.Check else AIcon.Plus, false, Modifier, bh) { Library.toggleWatch(ctx, item.id) }
                                // Round 14: movies and series as favorites (appear under "Favorites")
                                val fav = Library.isFav(item.id)
                                HeroButton(if (fav) "Favorit" else "Zu Favoriten", if (fav) AIcon.HeartFilled else AIcon.Heart, false, Modifier, bh) { Library.toggleFav(ctx, item.id) }
                                if (trailerAuto) HeroButton(if (trailerPaused) "Trailer weiter" else "Trailer stoppen", if (trailerPaused) AIcon.Play else AIcon.Close, false, Modifier, bh) { trailerPaused = !trailerPaused }
                                HeroButton("Trailer", AIcon.Play, false, Modifier, bh) {
                                    // T-244 (#339): the button always asks; the automatic trailer setting only controls the header preview
                                    if (DetailTouchLogic.trailerButtonAsks()) trailerMenu = true else openTrailer(ctx, meta?.trailerKey, item.title)
                                }
                                if (trailerMenu) OptionPopup(listOf("In der App abspielen", "Mit YouTube öffnen"), -1, { trailerMenu = false }) { i ->
                                    trailerMenu = false
                                    if (i == 0) trailerInApp = true else openTrailer(ctx, meta?.trailerKey, item.title)
                                }
                                if (trailerInApp) TrailerDialog(meta?.trailerKey, onClose = { trailerInApp = false }, onOpenExternal = { openTrailer(ctx, meta?.trailerKey, item.title) })
                                HeroButton("Extern", AIcon.External, false, Modifier, bh) { playUrl?.let { openExternal(ctx, it, item.title) } }
                            }
                            // Watched by hand: movie, season, whole series (also reachable per episode: long OK / menu key on the row)
                            if (!trailerVisible) ActionRow(Modifier, dpx(12)) {
                                // Own row for the episode picker: the top row is already full and cut off the button
                                if (item.kind == Kind.SERIES && eps.isNotEmpty()) EpisodePickButton(item, eps, { ep -> pick(ep).url }, bh)
                                // T-052a / T-055 (polish P1): season download sits with the episode picker and the watched buttons.
                                // Shown for every series, also before the first play.
                                if (item.kind == Kind.SERIES && eps.isNotEmpty()) SeasonDownloadButton(item, eps, { ep -> pick(ep).url }, bh)
                                // A finished resume point would otherwise keep offering "Continue"
                                fun dropResume(keys: Collection<Long>) {
                                    if (resume == null) return
                                    val rk = resumeSE?.let { ResumeLogic.key(it.first, it.second) }
                                    if (item.kind != Kind.SERIES) WatchStore.remove(ctx, item.id)
                                    else if (rk in keys) advanceResume(ctx, item, rk!!)
                                }
                                if (item.kind == Kind.SERIES) {
                                    val seasonKeys = eps.map { ResumeLogic.key(it.season, it.num) }
                                    val seasonSeen = seasonKeys.isNotEmpty() && seasonKeys.all { progress[it]?.done == true }
                                    val allKeys = item.episodes.map { ResumeLogic.key(it.season, it.num) }
                                    val allSeen = allKeys.isNotEmpty() && allKeys.all { progress[it]?.done == true }
                                    fun toggleSeason() {
                                        EpProgress.mark(ctx, item.id, seasonKeys, !seasonSeen)
                                        if (!seasonSeen) dropResume(seasonKeys)
                                        progVer++
                                    }
                                    fun toggleAll() {
                                        EpProgress.mark(ctx, item.id, allKeys, !allSeen)
                                        if (!allSeen) dropResume(allKeys)
                                        progVer++
                                    }
                                    // Serien-Detail (B-135): one "Gesehen" button with the choice (season or series), also for a single season
                                    if (seasons.isNotEmpty()) {
                                        // One button for both cases: it opens a small choice (this season or the whole series)
                                        var watchedOpen by remember { mutableStateOf(false) }
                                        HeroButton("Gesehen", AIcon.Check, false, Modifier, bh) { watchedOpen = true }
                                        if (watchedOpen) WatchedChoiceDialog(
                                            seasonLabel = if (seasonSeen) "Staffel zurücksetzen" else "Staffel gesehen",
                                            allLabel = if (allSeen) "Serie zurücksetzen" else "Serie gesehen",
                                            onSeason = { toggleSeason(); watchedOpen = false },
                                            onAll = { toggleAll(); watchedOpen = false },
                                            onClose = { watchedOpen = false }
                                        )
                                    } else {
                                        HeroButton(if (seasonSeen) "Staffel zurücksetzen" else "Staffel gesehen", if (seasonSeen) AIcon.Rewind else AIcon.Check, false, Modifier, bh) { toggleSeason() }
                                    }
                                } else if (item.kind == Kind.MOVIE) {
                                    val k = ResumeLogic.key(0, 0)
                                    val seen = progress[k]?.done == true
                                    HeroButton(if (seen) "Als ungesehen markieren" else "Als gesehen markieren", if (seen) AIcon.Rewind else AIcon.Check, false, Modifier, bh) {
                                        EpProgress.mark(ctx, item.id, listOf(k), !seen)
                                        if (!seen) dropResume(listOf(k))
                                        progVer++
                                    }
                                }
                                // T-052a: download of a movie file (step 1); polish P1 (film): with the watched buttons
                                playUrl?.let { VodDownloadButton(item, it, bh) }
                                if (item.id in History.ids) {
                                    // T-226 (audit A4): the button disappears with the click; move the cursor to its left neighbour (or
                                    // "Play") first, otherwise it fell into the sidebar
                                    val fm = androidx.compose.ui.platform.LocalFocusManager.current
                                    HeroButton("Aus „Zuletzt geschaut“ entfernen", AIcon.Close, false, Modifier, bh) {
                                        val moved = runCatching { fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Left) }.getOrDefault(false)
                                        if (!moved) runCatching { playFocus.requestFocus() }
                                        History.remove(ctx, item.id)
                                    }
                                }
                            }
                        }
                        // Serien-Detail (B-135): the playback options are one button, opened on demand
                        if (!trailerVisible && (item.kind == Kind.MOVIE && movieAlts.size > 1 || multi || seriesLangs.isNotEmpty()))
                            DetailPill(if (showOptions) "Optionen ausblenden" else "Wiedergabe-Optionen") { showOptions = !showOptions }
                        if (showOptions && !trailerVisible && item.kind == Kind.MOVIE && movieAlts.size > 1) ActionRow(Modifier, 10.dp, centered = true) {
                            // Choose the source explicitly (takes precedence over quality) or automatically to suit the device
                            val so = listOf("Automatisch") + movieVars.map { it.label }
                            DropdownPill("Quelle", prefLabel ?: "Automatisch", so, so.indexOf(prefLabel).coerceAtLeast(0), active = prefLabel != null) {
                                prefLabel = if (it == 0) null else so[it]; save()
                            }
                            if (movieQs.size > 1 && prefLabel == null) {
                                val qo = listOf("Automatisch (passend zum Gerät)") + movieQs
                                DropdownPill("Qualität", prefQ ?: "Automatisch", qo, qo.indexOf(prefQ).coerceAtLeast(0), active = prefQ != null) {
                                    prefQ = if (it == 0) null else qo[it]; save()
                                }
                            }
                            Text("${movieAlts.size} Quellen · bei Störung wird automatisch gewechselt", color = Muted, fontSize = 15.sp)
                        }
                        if (item.kind != Kind.SERIES && DeadLinks.isDead(item.url)) IconLabel(
                            AIcon.Warning,
                            if (movieAlts.size > 1) "Diese Quelle war zuletzt nicht erreichbar – es wird eine andere genommen."
                            else "Diese Quelle war zuletzt nicht erreichbar.",
                            DS.Warning, 14.sp, iconSize = 16.dp, maxLines = 3
                        )
                        // T-216: only with at least one dropdown, so "applies to all episodes" never stands alone
                        if (showOptions && !trailerVisible && DetailOptionsLogic.showOptionsRow(multi, qualities.size, langs.size, labels.size)) ActionRow(Modifier, 10.dp, centered = true) {
                            if (qualities.size > 1) {
                                val qo = listOf("Automatisch (passend zum Gerät)") + qualities
                                DropdownPill("Qualität", prefQ ?: "Automatisch", qo, qo.indexOf(prefQ).coerceAtLeast(0), active = prefQ != null) {
                                    prefQ = if (it == 0) null else qo[it]; save()
                                }
                            }
                            if (langs.size > 1) {
                                val lo = listOf("Automatisch") + langs
                                DropdownPill("Sprache", prefLang ?: "Automatisch", lo, lo.indexOf(prefLang).coerceAtLeast(0), active = prefLang != null) {
                                    val chosen = if (it == 0) null else lo[it]
                                    prefLang = chosen; save()
                                    // T-346 (#389): the language chosen here also replaces the audio track remembered in the player
                                    chosen?.let { c -> TrackMemory.setAudio(ctx, item.id, c) }
                                }
                            }
                            if (labels.size > 1) {
                                val vo = listOf("Automatisch") + labels
                                DropdownPill("Quelle", prefLabel ?: "Automatisch", vo, vo.indexOf(prefLabel).coerceAtLeast(0), active = prefLabel != null) {
                                    prefLabel = if (it == 0) null else vo[it]; save()
                                }
                            }
                            Text("gilt für alle Folgen", color = Muted, fontSize = 15.sp)
                        }
                        if (showOptions && !trailerVisible && seriesLangs.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val versions = listOf(item) + seriesLangs
                            val names = versions.map { LangTagLogic.name(it.lang) }
                            DropdownPill("Sprache", names[0], names, 0) { if (it > 0) onOpenItem(versions[it]) }
                        }
                        credits?.directors?.takeIf { it.isNotEmpty() }?.let { ds ->
                            if (!trailerVisible) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Regie", color = Muted, fontSize = 15.sp)
                                val dirBack = FocusReturnLogic.restoreId(memKey, FocusReturnLogic.DetailTarget.DIRECTOR)
                                ds.take(3).forEach { d ->
                                    // T-225: remember the chip, so Back from the person page lands on it again
                                    DetailPill(d.name, if (dirBack == d.id.toString()) Modifier.focusRequester(restoreReq) else Modifier) {
                                        DetailFocus.last[item.id] = FocusReturnLogic.detailKey(FocusReturnLogic.DetailTarget.DIRECTOR, d.id.toString())
                                        onPerson(PersonRef(d.id, d.name, d.photo, item.id))
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
            if (item.kind == Kind.SERIES) item(key = "eppane") {
                // Episodes area (round 16): seasons on the left with the shown season marked, episodes on the right.
                // Right in the episode list = next season, Left = to the season selection.
                Row(
                    Modifier.fillMaxWidth().height(paneH).padding(top = dpx(12))
                        // embedded (inside the category list): no own scroll to the episodes area, it competed with the list above
                        .onFocusChanged { if (it.hasFocus && !embedded) scope.launch { listState.animateScrollToItem(EP_PANE) } }
                        .focusProperties { enterTo { seasonReq } }
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(dpx(28))
                ) {
                    LazyColumn(
                        Modifier.width(dpx(96)).fillMaxHeight(),
                        state = seasonRowState,
                        verticalArrangement = Arrangement.spacedBy(dpx(6)),
                        contentPadding = PaddingValues(vertical = dpx(8))
                    ) {
                        items(seasons, key = { it }) { sn ->
                            SeasonEntry(
                                sn, sn == season, item.episodes.count { it.season == sn },
                                item.episodes.count { it.season == sn && progress[ResumeLogic.key(it.season, it.num)]?.done == true },
                                if (sn == season) Modifier.focusRequester(seasonReq) else Modifier,
                                onRight = {
                                    // Right or OK: show the season and jump to the first episode (same season: to the last position)
                                    if (sn != season) { enterAtEnd[0] = false; startFirst[0] = true; season = sn; targetIdx[0] = -1 }
                                    else targetIdx[0] = epFocusIdx[0]
                                    refocusEp = true
                                    focusTick++
                                }
                            )
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Row(
                            Modifier.padding(bottom = dpx(6)),
                            horizontalArrangement = Arrangement.spacedBy(dpx(16)), verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                // existing dictionary keys: "lade Infos …" and "Episoden" (the count is written before the translated word)
                                if (epLoading) Lang.tr("lade Infos …") else "${eps.size} " + Lang.tr("Episoden"),
                                color = Muted, fontSize = spx(15), raw = true
                            )
                            if (item.episodes.size > EpisodeLogic.LONG) DetailPill("Zu Folge springen", icon = AIcon.Down) { jumpOpen = !jumpOpen }
                        }
                        // Long season: sections (TMDB seasons or blocks of 50 episodes) instead of an endless list
                        if (groups.size > 1) {
                            LazyRow(
                                Modifier.offset(x = (-10).dp),
                                state = groupRowState,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                itemsIndexed(groups) { k, g ->
                                    DetailPill(
                                        EpisodeLogic.label(g),
                                        if (k == gi) Modifier.focusRequester(groupReq) else Modifier,
                                        light = k == gi
                                    ) { anchor = g.from; epFocusIdx[0] = g.from }
                                }
                            }
                        }
                        if (jumpOpen) Row(
                            Modifier.padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Field(
                                jumpText, { v -> jumpText = v.filter { it.isDigit() }.take(4) }, "Folgennummer",
                                Modifier.width(280.dp), inner = Modifier.focusRequester(jumpReq), number = true, onDone = { doJump() }
                            )
                            DetailPill("Springen", light = true) { doJump() }
                            DetailPill("Abbrechen") { jumpOpen = false; jumpText = "" }
                        }
                        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = epListState, contentPadding = PaddingValues(bottom = dpx(40))) {
                            itemsIndexed(shown, key = { j0, ep -> "e${ep.season}_${ep.num}_$j0" }) { j, ep ->
                                val i = (group?.from ?: 0) + j
                                val em = metaOf(ep)
                                val v = pick(ep)
                                EpisodeRow(
                                    ep, em, v, progress[ResumeLogic.key(ep.season, ep.num)],
                                    Modifier
                                        .focusRequester(epReq(i))
                                        .onPreviewKeyEvent { ev ->
                                            if (ev.type != KeyEventType.KeyDown) false
                                            else when (ev.key) {
                                                // Left: to the season selection; Right: next section, at the end of the season the next season
                                                Key.DirectionLeft -> { if (ev.nativeKeyEvent.repeatCount == 0) { if (groups.size > 1 && gi > 0) switchGroup(-1) else focusActiveSeason() }; true }
                                                Key.DirectionRight -> { if (ev.nativeKeyEvent.repeatCount == 0) switchGroup(1); true }
                                                Key.DirectionUp -> if (j == 0 && groups.size > 1) { focusActiveGroup(); true } else false
                                                else -> false
                                            }
                                        },
                                    onFocus = { epFocusIdx[0] = i; focusedIdx = i },
                                    onToggleSeen = {
                                        val k = ResumeLogic.key(ep.season, ep.num)
                                        val seen = progress[k]?.done == true
                                        EpProgress.mark(ctx, item.id, listOf(k), !seen)
                                        if (!seen && resume != null && resumeSE?.let { ResumeLogic.key(it.first, it.second) } == k) advanceResume(ctx, item, k)
                                        progVer++
                                    }
                                    , dlState = DownloadStore.progress[DownloadLogic.keyFor(episodeDownloadItem(item, ep))],
                                    onMenu = { startEpisodeDownload(ctx, item, ep, v.url) },
                                    touchMenu = if (touchDevice) DetailTouchLogic.episodeActions(true).map { DetailTouchLogic.episodeLabel(it, progress[ResumeLogic.key(ep.season, ep.num)]?.done == true) } else null,
                                    onTouchMenu = { n ->
                                        when (DetailTouchLogic.episodeActions(true)[n]) {
                                            DetailTouchLogic.EpAction.TOGGLE_SEEN -> {
                                                val k = ResumeLogic.key(ep.season, ep.num)
                                                val seen = progress[k]?.done == true
                                                EpProgress.mark(ctx, item.id, listOf(k), !seen)
                                                if (!seen && resume != null && resumeSE?.let { ResumeLogic.key(it.first, it.second) } == k) advanceResume(ctx, item, k)
                                                progVer++
                                            }
                                            DetailTouchLogic.EpAction.DOWNLOAD -> startEpisodeDownload(ctx, item, ep, v.url)
                                        }
                                    },
                                    touchHint = DetailTouchLogic.showEpisodeHint(touchDevice, j)
                                ) {
                                    // a finished download plays from the device, otherwise the stream as before
                                    val local = DownloadStore.localUrlFor(ctx, episodeDownloadItem(item, ep))
                                    onPlay(local ?: v.url, item.title + " S" + ep.season + "E" + ep.num, 0L)
                                }
                            }
                        }
                    }
                }
            }
            credits?.let { c ->
                if (c.cast.isNotEmpty()) item(key = "cast") { CastRow(c.cast, castState, if (memKey?.startsWith("c:") == true) memKey.drop(2).toIntOrNull() else null, restoreReq) { p -> DetailFocus.last[item.id] = "c:" + p.id; onPerson(PersonRef(p.id, p.name, p.photo, item.id)) } }
            }
            if (credits == null && (meta?.tmdbId ?: 0) > 0 && CreditsRepo.lastError != null) item(key = "cerr") {
                Text("Besetzung nicht verfügbar: ${CreditsRepo.lastError}", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 24.dp))
            }
            if (similar.isNotEmpty()) item(key = "similar") { SimilarRow("Ähnliche Titel in deiner Playlist", similar, simState, if (memKey?.startsWith("s:") == true) memKey.drop(2) else null, restoreReq) { i -> DetailFocus.last[item.id] = "s:" + i.id; onOpenItem(i) } }
            if (MetaRepo.enabled()) item {
                Text("Dieses Produkt verwendet die TMDB-API, wird aber nicht von TMDB unterstützt oder zertifiziert.",
                    color = Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 32.dp))
            }
        }
    }
}

/** "Watched" choice of a series with several seasons: this season or the whole series. Each toggles its own state. */
@Composable
private fun WatchedChoiceDialog(seasonLabel: String, allLabel: String, onSeason: () -> Unit, onAll: () -> Unit, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.width(560.dp).clip(RoundedCornerShape(DS.RadiusPanel)).background(Tok.GlassStrong).border(DS.Line, DS.Hairline, RoundedCornerShape(DS.RadiusPanel)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PillButton(seasonLabel, light = true) { onSeason() }
            PillButton(allLabel, light = true) { onAll() }
            PillButton("Abbrechen") { onClose() }
        }
    }
}

/**
 * T-224g (M10): a row of buttons. On phone and tablet it wraps onto the next line instead of cutting the last button off;
 * on TV it is the single `Row` it always was. [centered] aligns the items vertically (option rows with a text at the end).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionRow(modifier: Modifier, gap: Dp, centered: Boolean = false, content: @Composable () -> Unit) {
    if (DetailTouchLogic.wrapRows(isTouch())) {
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = if (centered) Alignment.CenterVertically else Alignment.Top) { content() }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, em: EpMeta?, v: Variant, prog: ResumeLogic.EpPos?, modifier: Modifier, onFocus: () -> Unit, onToggleSeen: () -> Unit, dlState: Int? = null, onMenu: (() -> Unit)? = null, touchMenu: List<String>? = null, onTouchMenu: (Int) -> Unit = {}, touchHint: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    // T-224g (M11): on touch a long press opens the menu (watched, download) that long OK and the Menu key reach on TV
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusCard)
    // T-122 (DESIGN.md 3): the focused episode picture gets the white 4 dp frame; the row itself only a faint surface, no shadow
    val sc by androidx.compose.animation.core.animateFloatAsState(if (f) focusScale(1.02f) else 1f, focusTween(), label = "ep")
    val fb = animateColorAsState(if (f) DS.FocusFill else Color.Transparent, focusTween(), label = "epFb")
    Row(
        modifier.fillMaxWidth().padding(vertical = dpx(6))
            .focusZoom(pivotX = 0f) { sc }
            .clip(shape).background(if (f) DS.Overlay1 else Color.Transparent)
            .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
            .favKeys(onToggleSeen)
            // T-052a: menu key starts the download of this episode
            .then(if (onMenu != null) Modifier.onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.Menu) { onMenu(); true } else false } else Modifier)
            .tapOrHold(if (touchMenu != null) ({ menuOpen = true }) else null, onClick)
            .padding(dpx(14)),
        horizontalArrangement = Arrangement.spacedBy(dpx(22)), verticalAlignment = Alignment.CenterVertically
    ) {
        if (menuOpen && touchMenu != null) OptionPopup(touchMenu, -1, { menuOpen = false }) { i -> menuOpen = false; onTouchMenu(i) }
        Box(
            Modifier.width(dpx(300)).height(dpx(169)).clip(RoundedCornerShape(DS.RadiusCard))
                .background(Brush.linearGradient(listOf(lerp(Surf2, Accent1, 0.22f), Surf2)))
                .drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value },
            contentAlignment = Alignment.Center
        ) {
            if (em?.still != null) AsyncImage(em.still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text("E${ep.num}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            // Selected: round play button in the middle
            if (f) Box(Modifier.align(Alignment.Center).size(dpx(58)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                AppIcon(AIcon.Play, DS.FocusInk, size = dpx(26))
            }
            // Progress: bar at the bottom, watched = check mark top right
            if (prog != null && prog.done) Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { Badge("Gesehen", DS.Scrim, Accent2, AIcon.Check) }
            else if (prog != null && prog.fraction > 0.02f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(DS.ProgressHeight)) {
                Box(Modifier.fillMaxWidth(prog.fraction).fillMaxHeight().background(Accent2))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(raw = true, text = "S${ep.season} · E${ep.num}  ${em?.name ?: ep.title}", color = if (f) Tok.TextHi else Tok.TextMid, fontSize = spx(if (f) 26 else 24), fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                v.quality?.let { QualityBadge(it) }
                // T-214 (DESIGN.md 4.2): IMDb rating as text, no yellow badge
                em?.imdb?.let { Text(raw = true, text = "IMDb $it", color = if (f) Tok.TextHi else Tok.TextMid, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                if (em?.imdb == null) em?.rating?.let { RatingBadge(it, DS.Overlay2) }
                em?.runtime?.let { Badge("$it Min") }
                // T-052a: download state of the episode
                if (dlState == DownloadStore.DONE) Badge("Heruntergeladen", DS.Scrim, Accent2)
                else if (dlState != null && dlState >= 0) Badge(Lang.tr("Lädt {0} %").replace("{0}", dlState.toString()), DS.Scrim, Accent2)
            }
            em?.air?.let { Text(raw = true, text = it, color = Muted, fontSize = spx(16)) }
            em?.overview?.let { Text(raw = true, text = it, color = if (f) Tok.TextMid else Tok.TextLow, fontSize = spx(18), lineHeight = spx(25), maxLines = 3, overflow = TextOverflow.Ellipsis) }
            if (touchHint) Text("Folge lange berühren = gesehen oder Download", color = Muted, fontSize = spx(15))
            else if (f) Text(if (prog?.done == true) "OK lange drücken = als ungesehen markieren" else "OK lange drücken = als gesehen markieren", color = Muted, fontSize = spx(15))
        }
    }
}

/**
 * Season list entry (B-135): a square tab with "Staffel N", the seen and total episode count and a thin progress line.
 * White with dark ink on focus; the shown season has the accent colour and an accent outline.
 */
@Composable
private fun SeasonEntry(season: Int, selected: Boolean, count: Int, seen: Int, modifier: Modifier, onRight: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)
    val bgC by animateColorAsState(if (f) DS.FocusFill else if (selected) AccentMark.copy(alpha = 0.18f) else DS.Overlay1, focusTween(), label = "seasonBg")
    val ink = if (f) DS.FocusInk else if (selected) Tok.TextHi else Tok.TextMid
    Column(
        modifier.fillMaxWidth().clip(shape).background(bgC)
            .border(DS.Line, if (f) DS.FocusFill else if (selected) AccentMark else DS.GlassLine, shape)
            .onFocusChanged { f = it.isFocused }
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) { if (ev.nativeKeyEvent.repeatCount == 0) onRight(); true } else false
            }
            .clickable(onClick = onRight)
            .padding(horizontal = dpx(8), vertical = dpx(8)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dpx(2))
    ) {
        Text(Lang.tr("Staffel") + " " + season, color = ink, fontSize = spx(17), fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, raw = true)
        if (count > 0) Text("$seen / $count", color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Muted, fontSize = spx(15), maxLines = 1, raw = true)
        if (count > 0) Box(Modifier.fillMaxWidth().padding(top = dpx(4)).height(dpx(3)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(DS.Overlay2)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(seen.toFloat() / count).background(if (f) DS.FocusInk else Accent2))
        }
    }
}

/**
 * T-183 (issue #250): the resume episode [rk] was marked as watched by hand. "Continue watching" moves on to the next episode
 * that is not watched yet (as when the player finishes an episode); without one, the entry is removed.
 */
private fun advanceResume(ctx: Context, item: Item, rk: Long) {
    val eps = item.episodes.sortedWith(compareBy({ it.season }, { it.num }))
    val seen = EpProgress.of(ctx, item.id).filterValues { it.done }.keys
    val nk = ManualWatchedLogic.nextUnseen(eps.map { ResumeLogic.key(it.season, it.num) }, rk, seen)
    val nx = nk?.let { k -> eps.firstOrNull { ResumeLogic.key(it.season, it.num) == k } }
    val next = nx?.let {
        val pref = VariantPref.get(ctx, item.id)
        Entry(item.id, item.title + " S" + it.season + "E" + it.num, pickVariant(it, pref.first, pref.second, pref.third, PlaybackPrefs.cap(ctx)).url,
            0L, 0L, System.currentTimeMillis(), it.season, it.num, true)
    }
    WatchStore.advance(ctx, item.id, next)
}

/**
 * T-211 (B-207), T-240: the MDBList ratings that OMDb does not show (Metacritic, Letterboxd, Trakt ...). They are drawn in the
 * IMDb and Rotten Tomatoes row. Empty without a key, without an ID, when [enabled] is false, while loading or when the call
 * fails (no spinner, no error).
 */
@Composable
private fun rememberMdbRatings(meta: Meta?, enabled: Boolean): List<MdbListLogic.Rating> {
    val ctx = LocalContext.current
    MdbListApi.init(ctx)
    if (!MdbListApi.hasKey || !enabled) return emptyList()
    val imdb = meta?.imdbId
    val tmdb = meta?.tmdbId
    val tv = meta?.isTv == true
    val ratings by produceState(emptyList<MdbListLogic.Rating>(), imdb, tmdb, tv) {
        value = if (imdb == null && (tmdb == null || tmdb <= 0)) emptyList() else MdbListApi.ratings(ctx, imdb, tmdb, tv)
    }
    return ratings
}
