package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.lerp
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.layout
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
    // T-379a: the external player gets the address without the playlist header suffix
    val i = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(StreamHeaderLogic.clean(url)), "video/*").putExtra("title", title)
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

/** T-717: height of the row of episode cards with the season tabs, in design pixels. The info above fills the rest of the screen. */
private const val CARDS_H = 396
/** T-723: one more row for the sections of a long season. */
private const val SECTIONS_H = 60

/** Up to this length the description is always shown completely (no "Read more"). */
private const val FULL_TEXT_CHARS = 800

/** T-380: up to this length the description is complete in the left column of the two-column series page (3 lines). */
private const val TWO_COL_CHARS = 190

/**
 * Detail page. Series with a placeholder (episodes are only loaded on opening, see [LazySeries]) fetch their episodes first;
 * while that runs, the page shows a spinner, on an error "Try again".
 */
/**
 * T-356: the version of [opened] a detail page shows. A series opened in a language the user does not prefer shows its
 * version in a preferred language when one is known or found on the portal later ([LangVersions.foundTick]). A version
 * picked by hand stays. Callers play and record the returned item.
 */
@Composable
fun rememberShownVersion(opened: Item): Item {
    if (opened.kind != Kind.SERIES) return opened
    val tick = LangVersions.foundTick
    return remember(opened.id, opened.lang, tick) { LangVersions.preferredSeries(opened) ?: opened }
}

@Composable
fun DetailScreen(
    item: Item, all: List<Item>, onPlay: (String, String, Long) -> Unit,
    onPerson: (PersonRef) -> Unit, onOpenItem: (Item) -> Unit, onBack: () -> Unit,
    embedded: Boolean = false, autoFocus: Boolean = true, onTopUp: (() -> Unit)? = null,
    showActions: Boolean = true,
    // T-225: cinema view only. Coming back to a director chip asks the cinema view to open the detail (the chips exist only then)
    onRestoreOpen: (() -> Unit)? = null,
    // T-496: cinema view only: the height the page really has there (it is lower than the screen)
    viewHeight: Dp? = null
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
        // T-496: also in the open cinema view, where Down on the title could not reach the button
        LaunchedEffect(failed, autoFocus) { if (failed && (!embedded || autoFocus)) { delay(120); runCatching { retry.requestFocus() } } }
        Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!failed) {
                    LoadingCircle(48.dp)
                    Text("Folgen werden geladen …", color = Tok.TextMid, fontSize = 18.sp)
                } else {
                    Text(item.shownTitle, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen.", color = Muted, fontSize = 17.sp)
                    // Stalker portal: what the portal answered (masked), so the cause can be found
                    if (StalkerLogic.isLazy(item) && StalkerApi.lastSeriesDetail.isNotEmpty()) {
                        Text(StalkerApi.lastSeriesDetail, color = Muted, fontSize = 15.sp, raw = true, maxLines = 6,
                            modifier = Modifier.widthIn(max = 760.dp))
                    }
                    KeyGroup { group ->
                        Column(group, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PillButton("Erneut versuchen", Modifier.focusRequester(retry).onPreviewKeyEvent { ev ->
                                if (onTopUp != null && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) { onTopUp(); true } else false
                            }) { tryNo++ }
                            if (!embedded) PillButton("Zurück", light = true) { onBack() }
                        }
                    }
                }
            }
        }
        return
    }
    DetailScreenFull(
        if (need) full ?: item else item, all, onPlay, onPerson, onOpenItem, onBack,
        embedded, autoFocus, onTopUp, showActions, onRestoreOpen, viewHeight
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
    onRestoreOpen: (() -> Unit)? = null,
    viewHeight: Dp? = null
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var heroFocused by remember { mutableStateOf(false) }
    // T-380, T-496: series on TV: info, buttons, cast and similar titles on the left, seasons and episodes on the right
    // (DetailTouchLogic). [wide] is the look of that page, also in the closed strip of the cinema view
    // T-717: with one of the other two layouts the page has one column, as on a phone: info on top, the episodes below
    val layout = SeriesLayoutLogic.of(AppSettings.seriesPage, item.kind == Kind.SERIES, isTouch(), embedded)
    val cards = layout == SeriesLayoutLogic.CARDS
    val wide = DetailTouchLogic.wideSeries(item.kind == Kind.SERIES, isTouch()) && layout == SeriesLayoutLogic.COLUMNS
    val twoCol = DetailTouchLogic.twoColumn(item.kind == Kind.SERIES, showActions, isTouch()) && layout == SeriesLayoutLogic.COLUMNS
    LaunchedEffect(heroFocused) {
        // embedded one-column page (cinema view): a second scroll here made the view jitter
        if (heroFocused && (!embedded || twoCol)) repeat(4) { delay(70); listState.scrollToItem(0) }
    }
    // T-496: the closed strip of the cinema view always shows the top of the page
    LaunchedEffect(showActions) { if (wide && !showActions) listState.scrollToItem(0) }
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
    // T-496: in the cinema view the closed strip has no episodes yet; they choose the season when they are there
    var season by remember(item.id, seasons.isEmpty()) { mutableIntStateOf(startSE?.first?.takeIf { it in seasons } ?: seasons.firstOrNull() ?: 1) }
    val eps = remember(item, season) { item.episodes.filter { it.season == season } }
    // T-631: the episode pictures of this series are hidden (a plain black surface instead)
    var hidePics by remember(item.id) { mutableStateOf(EpisodePicturesPref.hidden(ctx, item.id)) }
    // Counter: raised after marking by hand so that checkmarks and buttons redraw
    var progVer by remember(item.id) { mutableIntStateOf(0) }
    val progress = remember(item.id, progVer) { EpProgress.of(ctx, item.id).toMap() }

    val saved = remember(item.id) { VariantPref.get(ctx, item.id) }
    var prefQ by remember(item.id) { mutableStateOf(saved.first) }
    var prefLang by remember(item.id) { mutableStateOf(saved.second) }
    var prefLabel by remember(item.id) { mutableStateOf(saved.third) }
    val allVars = remember(item) { item.episodes.flatMap { it.variants } }
    val qualities = remember(item) { QORDER.filter { q -> allVars.any { it.quality == q } } }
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
    // T-356: and when versions were found on the portal (LangVersions.foundTick)
    val langTick = LangVersions.foundTick
    val seriesLangs by produceState(remember(item, langTick) { if (item.kind == Kind.SERIES) LangVersions.others(item) else emptyList() }, langTick, item, PlaylistStore.dbKey) {
        if (item.kind != Kind.SERIES || PlaylistStore.dbKey == null) return@produceState
        withContext(BgWork.io) { LangVersions.loadDb(ctx, item) }
        value = LangVersions.others(item)
    }

    fun save() = VariantPref.set(ctx, item.id, prefQ, prefLang, prefLabel)
    val qCap = remember { PlaybackPrefs.cap(ctx) }
    fun pick(ep: Episode) = pickVariant(ep, prefQ, prefLang, prefLabel, qCap)
    // T-356: without a chosen source, Play starts a version in a preferred language (audio language first) when this one is not
    val prefLangs = LangVersions.pref()
    // T-370: with no version in an audio language, a version in a subtitle language is preferred over the first one
    val subLangs = SubLangLogic.chosen(AppSettings.subLang, AppSettings.subLangsExtra, Lang.code())
    // T-533: with the switch on, a movie starts in its original language when there is a version in it
    val origLang = if (item.kind == Kind.MOVIE) PlayLangLogic.original(AppSettings.originalFirst, meta?.lang, movieVars.mapNotNull { it.lang }) else null
    val prefVar = (origLang ?: SubtitleVersionLogic.playLang(item.lang, movieVars.mapNotNull { it.lang }, prefLangs, subLangs))
        ?.let { l -> movieVars.firstOrNull { it.lang == l } }
    // T-588: read once per title and after a change of the downloads, not with every drawing of the page
    val localUrl = if (item.kind == Kind.SERIES) null else remember(item, DownloadStore.version) { DownloadStore.localUrlFor(ctx, item) }
    val playUrl = if (item.kind == Kind.SERIES) eps.firstOrNull()?.let { pick(it).url }
        else localUrl ?: (movieVars.firstOrNull { it.label == prefLabel }?.url ?: prefVar?.url ?: item.url)
    // T-356: language of the version Play starts; shown when it is not a preferred one, so French is never a surprise
    val playLang = movieVars.firstOrNull { it.url == playUrl }?.lang ?: item.lang
    val foreignLang = playLang.takeIf { it !in prefLangs && it != LangTagLogic.UNKNOWN && it != LangTagLogic.ADULT && !LangTagLogic.isPseudo(it) }
    // T-356: the portal may have this title in a preferred language that the first load left out: look for it once, only
    // on an opened page (the Cinema preview while moving through a category has no buttons and starts no look-up)
    LaunchedEffect(item.id, showActions) {
        if (StalkerFindLogic.lookupOnDetail(item.kind == Kind.LIVE, DemoMode.active, showActions)) StalkerFind.lookup(ctx, item)
    }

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
    var anchor by remember(item.id, season, eps.isEmpty()) {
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
    // T-588: position in the season of the episode with the cursor (-1 = none) and start of its section. The TMDB seasons can arrive
    // then: the rows are drawn anew, so the episode is noted before that and gets the cursor back (below)
    val epCursor = remember(item.id) { intArrayOf(-1, 0) }
    val keepEp = remember(tmdbSeasons) { if (DetailLoadLogic.cursorMoves(epCursor[0], epCursor[1], groups, anchor)) epCursor[0] else -1 }
    val gi = EpisodeLogic.groupOf(groups, anchor)
    val group = groups.getOrNull(gi)
    val shown = remember(eps, group) { if (group == null) emptyList() else eps.subList(group.from, group.to + 1) }
    // Info from the matching TMDB season (with continuous numbering not season 1 of the playlist)
    val metaSeason = group?.tmdbSeason ?: season
    // New with a different TMDB match (the detail page can correct a wrongly stored match on opening)
    var epCache by remember(item.id, tmdbId) { mutableStateOf<Map<Int, List<EpMeta>>>(emptyMap()) }
    var epLoading by remember(item.id, tmdbId) { mutableStateOf(false) }
    LaunchedEffect(tmdbId, imdbId, metaSeason) {
        val load = DetailLoadLogic.seasonNeeded(item.kind == Kind.SERIES, isTv, tmdbId, metaSeason, epCache[metaSeason] != null)
        // T-588: also ends the "loading" of a season that was left before its info was there
        epLoading = load
        if (load && tmdbId != null) {
            // IMDb ratings per episode only with the same count (IMDb splits long anime differently)
            val sameCount = group == null || (group.offset == 0 && metaSeason == season)
            val res = MetaRepo.season(tmdbId, metaSeason, if (sameCount) imdbId else null)
            epCache = epCache + (metaSeason to res)
            epLoading = false
        }
    }
    val epMetas = epCache[metaSeason] ?: emptyList()
    fun tmdbMetaOf(ep: Episode): EpMeta? {
        val g = group ?: return null
        if (g.tmdbSeason < 0) return null
        val n = EpisodeLogic.tmdbNum(g, ep.num)
        return epMetas.firstOrNull { it.num == n } ?: if (g.offset > 0) epMetas.firstOrNull { it.num == ep.num } else null
    }
    // T-387 (#373): what TMDB does not know about an episode comes from the provider
    fun metaOf(ep: Episode): EpMeta? = XtreamEpisodeInfoLogic.fill(tmdbMetaOf(ep), ep.info, ep.num)

    val playFocus = remember { FocusRequester() }
    // The episodes area is its own item below the header, or (twoCol) a part of the header item
    val epPaneIdx = if (twoCol) 0 else EP_PANE
    // Back from a person or a similar title: go back there, not to "Resume"
    var topMoreFocused by remember { mutableStateOf(false) }
    var topRowFocused by remember { mutableStateOf(false) }
    val memKey = remember(item.id) { DetailFocus.last.remove(item.id) }
    var restored by remember(item.id) { mutableStateOf(memKey == null) }
    val restoreReq = remember { FocusRequester() }
    // T-588: the cursor is on this page; a first attempt to put it back has failed
    val pageCursor = remember { booleanArrayOf(false) }
    val restoreMissed = remember(item.id) { booleanArrayOf(false) }
    val castState = rememberLazyListState()
    val simState = rememberLazyListState()
    // T-496: tried until it works: opened from the cinema view at once, the button may not be placed yet, and the cursor
    // would stay on the covered title
    LaunchedEffect(autoFocus) { if (autoFocus && memKey == null && retSE == null) focusSoon(600) { runCatching { playFocus.requestFocus() }.getOrDefault(false) } }
    LaunchedEffect(memKey, similar, credits, showActions) {
        if (memKey == null || restored || (restoreMissed[0] && pageCursor[0])) return@LaunchedEffect
        val (target, id) = FocusReturnLogic.parseDetailKey(memKey) ?: return@LaunchedEffect
        // T-496: the closed strip of a series opens first; the page is then laid out as the one that was left
        if (wide && !showActions) { onRestoreOpen?.invoke(); return@LaunchedEffect }
        // T-225: back from the page of a director: the chip in the header gets the focus again (before: "Play", or the title
        // row in the cinema view). Only the first three directors have a chip (see below).
        if (target == FocusReturnLogic.DetailTarget.DIRECTOR) {
            if (credits?.directors?.take(3)?.any { it.id.toString() == id } != true) return@LaunchedEffect
            if (!showActions) { onRestoreOpen?.invoke(); return@LaunchedEffect }
            listState.scrollToItem(if (cards) 2 else 0)   // T-717: with the episode cards the directors stand above the cast
            repeat(3) { withFrameNanos { } }
            if (runCatching { restoreReq.requestFocus() }.getOrDefault(false)) restored = true
            return@LaunchedEffect
        }
        val isSim = target == FocusReturnLogic.DetailTarget.SIMILAR
        val idx = if (isSim) similar.indexOfFirst { it.id == id } else credits?.cast?.indexOfFirst { it.id.toString() == id } ?: -1
        if (idx >= 0) {
            // twoCol: cast and similar titles are in the header item, which is the first item of the list
            // T-402: cast and similar titles are list items of their own below the header (series: after the episodes on touch)
            val castAt = if (item.kind == Kind.SERIES && !wide) 2 else 1
            listState.scrollToItem(if (isSim && (credits?.cast?.isNotEmpty() == true || (cards && credits?.directors?.isNotEmpty() == true))) castAt + 1 else castAt)
            repeat(3) { withFrameNanos { } }
            (if (isSim) simState else castState).scrollToItem(idx)
            repeat(3) { withFrameNanos { } }
            // T-588: a failed attempt no longer counts as done, so the way out below still works
            if (focusSoon(300) { runCatching { restoreReq.requestFocus() }.getOrDefault(false) }) restored = true else restoreMissed[0] = true
        }
    }
    // If the target is not found (list changed), go to "Play" normally after a short time
    // T-496: read when the time is up: the cinema view may have been opened in the meantime
    val openNow by rememberUpdatedState(autoFocus)
    LaunchedEffect(memKey) {
        if (memKey == null) return@LaunchedEffect
        delay(5000)
        if (!restored) { restored = true; if (openNow && !pageCursor[0]) runCatching { playFocus.requestFocus() } }
    }

    // Description: 4 lines by default, expandable with "Read more". In the narrow left column (twoCol) only short texts are shown in full.
    val fullChars = if (wide || cards) TWO_COL_CHARS else FULL_TEXT_CHARS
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
    // The configuration is not scaled like the UI (LocalUiFactor): without the factor the two-column episode area ended above the
    // bottom edge at the default display size
    // T-496: in the cinema view the page is lower than the screen (the filter row stays above it) and has a smaller margin
    val inView = embedded && wide && viewHeight != null
    val pagePad = if (inView) 24.dp else 36.dp
    val screenH = if (inView) viewHeight!!.value else androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp / (if (twoCol || layout != SeriesLayoutLogic.COLUMNS) LocalUiFactor.current else 1f)
    val paneH = (screenH.dp - pagePad * 2).coerceAtLeast(if (inView) 300.dp else 360.dp)
    // T-402: two-column page: the first screen ends above cast and similar titles, whose heading already shows at the bottom edge
    val more = credits?.let { it.cast.isNotEmpty() } == true || similar.isNotEmpty() || (credits == null && (meta?.tmdbId ?: 0) > 0)
    // Cinema view: the lower view needs its height for the episodes, only the heading below peeks in
    val headerH = if (inView) paneH - (if (more) 16.dp else 0.dp)
        else if (more) (paneH - pagePad - dpx(70)).coerceAtLeast(360.dp) else paneH
    var focusTick by remember { mutableIntStateOf(0) }
    var jumpOpen by remember(item.id) { mutableStateOf(false) }
    // Serien-Detail (B-135): playback options (source, quality, language) are folded away behind one button
    // T-362: open from the start when the user chose "Always show playback options"
    var showOptions by remember(item.id) { mutableStateOf(DetailOptionsLogic.openAtStart(AppSettings.playOptsOpen)) }
    var jumpText by remember(item.id) { mutableStateOf("") }
    val jumpButton = remember { FocusRequester() }
    // T-588: asked twice: the first request into the episodes area is led to the season button (enterTo below)
    fun focusJumpButton() {
        scope.launch { focusSoon(600) { runCatching { jumpButton.requestFocus() && jumpButton.requestFocus() }.getOrDefault(false) } }
    }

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

    /** T-723: with tabs the row only moves when the season is not on it, so it does not jump under the cursor. */
    suspend fun revealSeason() {
        val i = seasons.indexOf(season)
        if (cards && seasonRowState.layoutInfo.visibleItemsInfo.any { it.index == i }) return
        seasonRowState.scrollToItem((i - 2).coerceAtLeast(0))
    }

    fun focusActiveSeason() {
        scope.launch {
            revealSeason()
            withFrameNanos { }
            withFrameNanos { }
            runCatching { seasonReq.requestFocus() }
        }
    }

    fun focusActiveGroup() {
        scope.launch {
            if (!cards || groupRowState.layoutInfo.visibleItemsInfo.none { it.index == gi }) groupRowState.scrollToItem((gi - 2).coerceAtLeast(0))
            withFrameNanos { }
            withFrameNanos { }
            runCatching { groupReq.requestFocus() }
        }
    }

    /** "Go to episode": switch section and focus the episode (also in another season). */
    fun doJump() {
        val n0 = jumpText.trim().toIntOrNull()
        if (n0 == null) { jumpOpen = false; focusJumpButton(); return }
        jumpOpen = false
        jumpText = ""
        // Number in the season, in another season or as total number across all seasons (e.g. 100)
        val tgt = EpisodeLogic.locate(item.episodes, season, n0)
        if (tgt == null) {
            AppToast.show(ctx, Lang.tr("Es gibt nur ${item.episodes.size} Folgen"))
            // T-588: the field with the cursor is gone, its button takes it (as for an empty field above)
            focusJumpButton()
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

    // Back from the player: open the season that played last, then highlight its episode (once per return)
    var retDone by remember(retSE) { mutableStateOf(false) }
    LaunchedEffect(retSE) {
        val want = retSE?.first ?: return@LaunchedEffect
        if (want in seasons && want != season) season = want
    }
    LaunchedEffect(retSE, season, eps.size, showActions) {
        val r = retSE ?: return@LaunchedEffect
        // T-496: the closed strip of the cinema view has no episode list: the episode gets the cursor once it is opened
        if (wide && !showActions) return@LaunchedEffect
        if (retDone || season != r.first) return@LaunchedEffect
        retDone = true
        delay(120)
        val idx = EpisodeLogic.indexOfNum(eps, r.second)
        if (idx >= 0 && eps.isNotEmpty()) { targetIdx[0] = idx; refocusEp = true; focusTick++ }
        else runCatching { playFocus.requestFocus() }
    }

    LaunchedEffect(season, gi, focusTick) {
        revealSeason()
        // T-717: the row of cards starts at the resume point, there is no "Watch now" card beside it
        if (cards && !refocusEp) { epFocusIdx[0] = anchor; epListState.scrollToItem((anchor - (group?.from ?: 0) - 1).coerceAtLeast(0)) }
        else epListState.scrollToItem(0)
        if (groups.size > 1 && (!cards || groupRowState.layoutInfo.visibleItemsInfo.none { it.index == gi })) groupRowState.scrollToItem((gi - 2).coerceAtLeast(0))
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
            // T-717: info and cards share the screen, so the page only moves when the cards are not on it
            if (!cards || listState.layoutInfo.visibleItemsInfo.none { it.index == epPaneIdx }) listState.scrollToItem(epPaneIdx)
            epListState.scrollToItem((row - 1).coerceAtLeast(0))
            // Try several times: the new row may only be there after a frame or two
            focusedIdx = -1
            for (k in 0 until 10) {
                withFrameNanos { }
                if (focusedIdx == idx) break
                if (cards) epFocusIdx[0] = idx   // the way into the area leads to this card
                runCatching { epReq(idx).requestFocus() }
                delay(30)
            }
        }
    }

    LaunchedEffect(tmdbSeasons) {
        if (keepEp >= 0) { anchor = keepEp; targetIdx[0] = keepEp; refocusEp = true; focusTick++ }
    }

    // T-080: while the trailer plays on the detail page it is centred and the description and file info step aside
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val headerTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    var trailerPaused by remember(item.id) { mutableStateOf(false) }
    // T-364: with "Always show playback options" on, a title with choices opens with its trailer held: the trailer hides the
    // choices while it plays. "Resume trailer" still starts it; once the user starts or stops it, the page leaves it alone.
    var trailerByUser by remember(item.id) { mutableStateOf(false) }
    // T-633: a series in other languages is no playback option any more (the "Language" button reaches it)
    val hasChoices = (item.kind == Kind.MOVIE && movieAlts.size > 1) || DetailOptionsLogic.showOptionsRow(multi, qualities.size, labels.size)
    LaunchedEffect(item.id, hasChoices) {
        if (DetailOptionsLogic.holdTrailer(AppSettings.playOptsOpen, hasChoices, trailerByUser)) trailerPaused = true
    }
    var trailerMenu by remember { mutableStateOf(false) }
    // T-400: also on the info page of the cinema view, while it is open ([showActions])
    val trailerOk = showActions && item.kind != Kind.LIVE && !DemoMode.active && General.trailerPreview && TrailerLogic.validKey(meta?.trailerKey)
    // T-224g (D6): no automatic trailer on phone and tablet; it would cover the button rows. The "Trailer" button plays it.
    val touchDevice = isTouch()
    val trailerAuto = trailerOk && !ViewLive.active && DetailTouchLogic.autoTrailer(touchDevice)
    // T-349: the trailer plays only while the cursor is still (no key for CalmLogic.QUIET_MS); a key press stops it within about 250 ms
    // T-588: only while a trailer can start by itself; without one the page was composed again for nothing
    var cursorStill by remember(trailerAuto) { mutableStateOf(Calm.isCalm(CalmLogic.QUIET_MS)) }
    if (trailerAuto) LaunchedEffect(Unit) { while (true) { delay(250); cursorStill = Calm.isCalm(CalmLogic.QUIET_MS) } }
    // T-400, T-401: "Play in app" and "Resume trailer" use the same player as the automatic trailer (under the page, so the
    // picture shows on TV), at once and until "Stop trailer", Back or its end
    var trailerAsked by remember(item.id) { mutableStateOf(false) }
    var trailerRun by remember(item.id) { mutableIntStateOf(0) }
    if (!showActions && trailerAsked) trailerAsked = false
    // T-080: the trailer is really on the screen (the WebView has reported playback). From then on only "Play" and
    // "Stop trailer" are shown ([TrailerControls]) and the cursor no longer stops it
    val trailerVisible = TrailerHole.rect != null && (trailerAsked || (trailerAuto && !trailerPaused))
    val previewActive = TrailerViewLogic.runs(trailerAsked, trailerAuto, trailerPaused, trailerVisible, cursorStill, if (touchInput) headerTop else heroFocused)
    var playFocused by remember { mutableStateOf(false) }
    var trailerSelection by remember { mutableIntStateOf(TrailerViewLogic.STOP) }
    var closedByUser by remember { mutableStateOf(false) }
    var viewWasOpen by remember { mutableStateOf(false) }
    val trailerFocus = remember { FocusRequester() }
    val trailerKeys = remember { TrailerGuard() }
    fun stopTrailer() { closedByUser = true; trailerKeys.closed(); trailerAsked = false; trailerByUser = true; trailerPaused = true }
    fun askTrailer() { closedByUser = false; trailerRun++; trailerByUser = true; trailerPaused = true; trailerAsked = true }
    // T-345: Back while the trailer plays does what "Trailer stoppen" does; the page stays. Declared after the page's own Back
    // handler, so it is called first while it is enabled.
    BackHandler(enabled = trailerAsked || trailerVisible) { stopTrailer() }
    // Back on the page: a sensible button gets the cursor, never Play after "Stop trailer" or Back
    LaunchedEffect(trailerVisible) {
        if (trailerVisible) { viewWasOpen = true; return@LaunchedEffect }
        if (!viewWasOpen) return@LaunchedEffect
        viewWasOpen = false
        val target = if (TrailerViewLogic.returnsToPlay(trailerSelection, closedByUser)) playFocus else trailerFocus
        closedByUser = false
        focusSoon(600) { runCatching { target.requestFocus() }.getOrDefault(false) }
    }
    // T-380: the target design has taller pills in its first row (about 46 design pixels)
    val bh = if (twoCol) 42 else 44
    // Icon-only buttons need clearly different icons
    // T-380: "Up next" card at the top of the episode panel: the episode Play starts (resume point), or the first one
    val nextEp: Episode? = if (!twoCol || eps.isEmpty()) null else {
        val rse = resumeSE
        if (resume != null) rse?.takeIf { it.first == season }?.let { r -> eps.firstOrNull { it.num == r.second } }
        else if (season == seasons.firstOrNull()) eps.firstOrNull() else null
    }
    fun playNext(ep: Episode) {
        val rse = resumeSE
        if (resume != null && rse != null && rse.first == ep.season && rse.second == ep.num) {
            val t = WatchStore.target(ctx, item, resume)
            onPlay(t.second, t.first, resume.pos)
        } else {
            val local = DownloadStore.localUrlFor(ctx, episodeDownloadItem(item, ep))
            onPlay(local ?: pick(ep).url, item.title + " S" + ep.season + "E" + ep.num, 0L)
        }
    }
    // Play and Resume: the same label and action on the page and over a running trailer
    val resumeLabel = resume?.let { r ->
        val oneSeason = seasons.size <= 1
        when {
            item.kind != Kind.SERIES -> ResumeTextLogic.button(r.pos)
            resumeSE == null -> "Fortsetzen"
            r.next -> "Weiter mit " + (if (oneSeason) "Folge ${resumeSE.second}" else "S${resumeSE.first} · Folge ${resumeSE.second}")
            else -> "Fortsetzen · " + (if (oneSeason) "Folge ${resumeSE.second}" else "S${resumeSE.first} · Folge ${resumeSE.second}")
        }
    }
    // Watched movie: "Play again" instead of "Play"
    val seenMovie = item.kind == Kind.MOVIE && progress[ResumeLogic.key(0, 0)]?.done == true
    val playLabel = resumeLabel ?: if (seenMovie) "Erneut abspielen" else "Abspielen"
    // T-530, T-633: the languages of the "Language" button. Lead = what Play starts: the version watched last (movie), the
    // chosen language, otherwise a preferred one
    val srcLangs = remember(item) { allVars.distinctBy { it.lang to it.label }.map { PlayLangLogic.sourceLang(it) }.distinct().takeIf { it.size > 1 } ?: listOf(item.lang) }
    val leadLang = when {
        item.kind == Kind.MOVIE -> movieVars.firstOrNull { resume != null && it.url == resume.url }?.lang ?: playLang
        srcLangs.size > 1 -> (if (prefLang == null && prefLabel == null) prefLangs.firstOrNull { it in srcLangs } else null)
            ?: eps.firstOrNull()?.let { PlayLangLogic.sourceLang(pick(it)) } ?: srcLangs.first()
        else -> item.lang
    }
    val playLangs = if (item.kind == Kind.LIVE) emptyList() else PlayLangLogic.langs(
        if (item.kind == Kind.MOVIE) movieVars.mapNotNull { it.lang } else srcLangs + seriesLangs.map { it.lang },
        leadLang, listOfNotNull(origLang) + prefLangs, subLangs
    )
    fun langName(l: String) = if (l == LangTagLogic.UNKNOWN) Lang.tr("Ohne Kennung") else LangTagLogic.name(l)
    // the languages are sources of every episode: remember the choice for all of them; a choice that already leads to [lang] stays
    fun keepLang(lang: String, at: Episode?) {
        val kept = (prefLang != null || prefLabel != null) && at != null && PlayLangLogic.sourceLang(pick(at)) == lang
        if (srcLangs.size > 1 && !kept) PlayLangLogic.seriesChoice(at?.variants.orEmpty().ifEmpty { allVars }, lang, prefQ, qCap)
            ?.let { (tag, label) -> prefLang = tag; prefLabel = label; save() }
    }
    // T-633: long OK in the list of a series: choose without playing, as the language choice of the playback options did
    fun chooseIn(lang: String) {
        val other = if (lang !in srcLangs) seriesLangs.firstOrNull { it.lang == lang } else null
        if (other != null) { LangVersions.choose(other); onOpenItem(other); return }
        if (srcLangs.size < 2) return   // the version this page already shows
        val at = resume?.let { resumeSE }?.let { r -> item.episodes.firstOrNull { it.season == r.first && it.num == r.second } } ?: eps.firstOrNull()
        keepLang(lang, at)
        // T-346 (#389): the language chosen here also replaces the audio track remembered in the player
        at?.let { pick(it).lang }?.let { TrackMemory.setAudio(ctx, item.id, it) }
    }
    fun playIn(lang: String, fromStart: Boolean = false) {
        val from = if (fromStart) null else resume
        val other = if (item.kind == Kind.SERIES && lang !in srcLangs) seriesLangs.firstOrNull { it.lang == lang } else null
        when {
            // an entry of its own: its page opens, loads its episodes and plays (see PlayLangRequest below)
            other != null -> {
                LangVersions.choose(other)
                PlayLangRequest.ask(other, resumeSE, resume?.pos ?: 0L, android.os.SystemClock.elapsedRealtime())
                TrackMemory.ask(other.id, lang)
                onOpenItem(other)
            }
            item.kind == Kind.MOVIE -> {
                val url = (if (lang == item.lang) DownloadStore.localUrlFor(ctx, item) else null)
                    ?: PlayLangLogic.best(movieVars, lang, prefQ, prefLabel, qCap, DeadLinks::isDead)?.url ?: return
                TrackMemory.ask(item.id, lang)
                onPlay(url, item.title, from?.pos ?: 0L)
            }
            else -> {
                val at = from?.let { resumeSE }?.let { r -> item.episodes.firstOrNull { it.season == r.first && it.num == r.second } } ?: eps.firstOrNull()
                keepLang(lang, at)
                TrackMemory.ask(item.id, lang)
                if (from != null) { val t = WatchStore.target(ctx, item, from); onPlay(t.second, t.first, from.pos) }
                else eps.firstOrNull()?.let { ep -> onPlay(pick(ep).url, item.title + " S" + ep.season + "E" + ep.num, 0L) }
            }
        }
    }
    fun playFromStart() { if (playLangs.isNotEmpty()) return playIn(leadLang, fromStart = true); playUrl?.let { onPlay(it, item.title + (if (item.kind == Kind.SERIES) " S" + season + "E" + (eps.firstOrNull()?.num ?: 1) else ""), 0L) } }
    fun playMain() {
        if (playLangs.isNotEmpty()) return playIn(leadLang)
        if (resume == null) return playFromStart()
        // current address from the playlist (the stored one can be outdated after a refresh)
        val t = WatchStore.target(ctx, item, resume)
        onPlay(t.second, t.first, resume.pos)
    }
    // T-530: opened by the language button of another version: play once, at the same episode when this version has it
    LaunchedEffect(item.id, item.lang, showActions) {
        if (item.kind != Kind.SERIES || !showActions || item.episodes.isEmpty()) return@LaunchedEffect
        val r = PlayLangRequest.take(item, android.os.SystemClock.elapsedRealtime()) ?: return@LaunchedEffect
        val i = PlayLangLogic.episodeIndex(item.episodes.map { it.season to it.num }, r.episode)
        if (i >= 0) item.episodes[i].let { ep -> onPlay(pick(ep).url, item.title + " S" + ep.season + "E" + ep.num, r.posMs) }
        else playMain()
    }
    val leadLabel = if (playLangs.isEmpty()) playLabel else PlayLangLogic.mainLabel(Lang.tr(playLabel), leadLang, langName(leadLang))
    val playBtns: @Composable () -> Unit = {
                                val play = Modifier.focusRequester(playFocus).onFocusChanged { playFocused = it.isFocused }
                                HeroButton(leadLabel, if (resume == null && seenMovie) AIcon.Rewind else AIcon.Play, true, play, bh, raw = playLangs.isNotEmpty()) { playMain() }
                                // T-633: one "Language" button with a list of all languages, the one Play starts is marked. It stands after
                                // "Play" in the same row, so languages that arrive late do not move the button with the cursor
                                if (playLangs.isNotEmpty()) Box {
                                    var langMenu by remember { mutableStateOf(false) }
                                    HeroButton("Sprache", AIcon.Globe, false, Modifier, bh) { langMenu = true }
                                    if (langMenu) {
                                        val auto = PlayLangLogic.offersAutomatic(item.kind == Kind.SERIES, srcLangs.size, prefLang, prefLabel)
                                        val entries: List<String?> = (if (auto) listOf(null) else emptyList<String?>()) + playLangs
                                        // "Automatic" forgets the choice and plays nothing
                                        fun act(i: Int, play: Boolean) {
                                            langMenu = false
                                            val l = entries[i]
                                            if (l == null) { prefLang = null; prefLabel = null; save() } else if (play) playIn(l) else chooseIn(l)
                                        }
                                        val series = item.kind == Kind.SERIES
                                        OptionPopup(
                                            entries.map { if (it == null) Lang.tr("Automatisch") else langName(it) }, entries.indexOf(leadLang), { langMenu = false },
                                            onHold = if (series) ({ i -> act(i, false) }) else null,
                                            hint = if (!series) null else if (isTouch()) "Lange berühren: wählen, ohne abzuspielen" else "OK halten: wählen, ohne abzuspielen"
                                        ) { i -> act(i, true) }
                                    }
                                }
    }
    val fromStartBtn: @Composable () -> Unit = {
                                if (resume != null) HeroButton("Von vorn", AIcon.Restart, false, Modifier, bh) { playFromStart() }
    }
    val listFavBtns: @Composable () -> Unit = {
                                val inList = Library.isWatch(item.id)
                                HeroButton(if (inList) "In Meiner Liste" else "Meine Liste", if (inList) AIcon.Check else AIcon.Plus, false, Modifier, bh, title = true, on = inList) { Library.toggleWatch(ctx, item.id) }
                                // Round 14: movies and series as favorites (appear under "Favorites")
                                val fav = Library.isFav(item.id)
                                HeroButton(if (fav) "Favorit" else "Zu Favoriten", if (fav) AIcon.HeartFilled else AIcon.Heart, false, Modifier, bh, title = true, on = fav, label = HomeQuickLogic.favLabel(fav)) { Library.toggleFav(ctx, item.id) }
    }
    val trailerBtns: @Composable () -> Unit = {
                                if (trailerAuto) HeroButton(if (trailerPaused) "Trailer weiter" else "Trailer stoppen", if (trailerPaused) AIcon.Play else AIcon.Stop, false, Modifier, bh, title = true) {
                                    if (trailerPaused) askTrailer() else stopTrailer()
                                }
                                HeroButton("Trailer", AIcon.Film, false, Modifier.focusRequester(trailerFocus), bh, title = true) {
                                    // T-244 (#339): the button always asks; the automatic trailer setting only controls the header preview
                                    if (DetailTouchLogic.trailerButtonAsks()) trailerMenu = true else openTrailer(ctx, meta?.trailerKey, item.title)
                                }
                                if (trailerMenu) OptionPopup(listOf("In der App abspielen", "Mit YouTube öffnen"), -1, { trailerMenu = false }, rest = Surf2) { i ->
                                    trailerMenu = false
                                    if (i == 0 && TrailerLogic.validKey(meta?.trailerKey)) askTrailer() else openTrailer(ctx, meta?.trailerKey, item.title)
                                }
    }
    // T-631: a series only; the button keeps the cursor, its label says what OK does next
    val episodePicsBtn: @Composable () -> Unit = {
                                if (item.kind == Kind.SERIES && item.episodes.isNotEmpty()) HeroButton(EpisodePicturesLogic.label(hidePics), AIcon.PictureOff, false, Modifier, bh, title = true, on = hidePics) {
                                    hidePics = !hidePics
                                    EpisodePicturesPref.set(ctx, item.id, hidePics)
                                }
    }
    // T-276h: add the title to a hub or a smart category by hand, or remove it
    val marksBtn: @Composable () -> Unit = {
        SmartCatMarks(ctx, item) { label, onClick -> HeroButton(label, AIcon.Categories, false, Modifier, bh) { onClick() } }
    }
    val externBtn: @Composable () -> Unit = {
                                HeroButton("Extern", AIcon.External, false, Modifier, bh) { playUrl?.let { openExternal(ctx, it, item.title) } }
    }
    val pickDlBtns: @Composable () -> Unit = {
                                // T-052a / T-055 (polish P1): season download sits with the episode picker and the watched buttons.
                                // Shown for every series, also before the first play. T-402: one button for both, with a small menu.
                                // T-537: as on a movie, no button when nothing can be downloaded (a Stalker portal gives no lasting address)
                                val canDownload = remember(eps) { DownloadLogic.anySupported(eps.map { pick(it).url }) }
                                if (item.kind == Kind.SERIES && canDownload) SeriesDownloadButton(item, eps, { ep -> pick(ep).url }, bh)
    }
    val watchedBtn: @Composable () -> Unit = {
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
                                        HeroButton("Gesehen", AIcon.Eye, false, Modifier, bh, title = true, on = allSeen || seasonSeen) { watchedOpen = true }
                                        if (watchedOpen) WatchedChoiceDialog(
                                            seasonLabel = if (seasonSeen) "Staffel zurücksetzen" else "Staffel gesehen",
                                            allLabel = if (allSeen) "Serie zurücksetzen" else "Serie gesehen",
                                            onSeason = { toggleSeason(); watchedOpen = false },
                                            onAll = { toggleAll(); watchedOpen = false },
                                            onClose = { watchedOpen = false }
                                        )
                                    } else {
                                        HeroButton(if (seasonSeen) "Staffel zurücksetzen" else "Staffel gesehen", AIcon.Eye, false, Modifier, bh, title = true, on = seasonSeen) { toggleSeason() }
                                    }
                                } else if (item.kind == Kind.MOVIE) {
                                    val k = ResumeLogic.key(0, 0)
                                    val seen = progress[k]?.done == true
                                    HeroButton(if (seen) "Als ungesehen markieren" else "Als gesehen markieren", AIcon.Eye, false, Modifier, bh, title = true, on = seen) {
                                        EpProgress.mark(ctx, item.id, listOf(k), !seen)
                                        if (!seen) dropResume(listOf(k))
                                        progVer++
                                    }
                                }
    }
    // T-052a: download of a movie file (step 1)
    val vodDlBtn: @Composable () -> Unit = { playUrl?.let { VodDownloadButton(item, it, bh) } }
    val historyBtn: @Composable () -> Unit = {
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
    // Right or OK on a season: show it and jump to its first episode (same season: back to the last position)
    val selectSeason: (Int) -> Unit = { sn ->
        if (sn != season) { enterAtEnd[0] = false; startFirst[0] = true; season = sn; targetIdx[0] = -1 }
        else targetIdx[0] = epFocusIdx[0]
        refocusEp = true
        focusTick++
    }
    val jumpControl: @Composable () -> Unit = {
        // the field takes exactly the size the button had (large text makes the button bigger)
        val w = maxOf(dpx(250), touchDp(180))
        val h = touchHeight(dpx(40))
        var buttonSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        fun closeJump() {
            jumpOpen = false; jumpText = ""
            focusJumpButton()
        }
        BackHandler(enabled = jumpOpen) { closeJump() }
        if (jumpOpen) {
            Field(
                jumpText, { v -> jumpText = v.filter { it.isDigit() }.take(4) }, "Folgennummer",
                Modifier.width(with(density) { maxOf(buttonSize.width.toDp(), w) }), number = true, onDone = { doJump() }, autoOpen = true, phone = PhoneKeyboardLogic.Mode.SHARED,
                height = with(density) { maxOf(buttonSize.height.toDp(), h) }, textSize = spx(17), padStart = dpx(12)
            )
        } else TextLinkButton(
            "Zu Folge springen", AIcon.Down,
            Modifier.widthIn(min = w).heightIn(min = h).onSizeChanged { buttonSize = it }.focusRequester(jumpButton)
                .onPreviewKeyEvent { ev -> if (twoCol && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp && nextEp == null) { focusActiveSeason(); true } else false },
            ink = Tok.TextMid
        ) { jumpOpen = true }
    }
    fun toggleSeen(ep: Episode) {
        val k = ResumeLogic.key(ep.season, ep.num)
        val seen = progress[k]?.done == true
        EpProgress.mark(ctx, item.id, listOf(k), !seen)
        if (!seen && resume != null && resumeSE?.let { ResumeLogic.key(it.first, it.second) } == k) advanceResume(ctx, item, k)
        progVer++
    }
    // T-723: the seasons (a long season: its sections as well) as tabs above the cards. The cards follow the highlighted tab
    // after a moment, OK and Down at once; Down goes on to the cards, Up on a card comes back.
    val seasonTabs = seasons.size > 1
    val sectionTabs = groups.size > 1
    var tabSeason by remember(item.id) { mutableIntStateOf(-1) }
    var tabSection by remember(item.id) { mutableIntStateOf(-1) }
    fun openSection(k: Int) { groups.getOrNull(k)?.let { anchor = it.from; epFocusIdx[0] = it.from } }
    if (cards) {
        LaunchedEffect(tabSeason) { if (tabSeason >= 0 && tabSeason != season) { delay(SeriesLayoutLogic.TAB_MS); enterAtEnd[0] = false; season = tabSeason } }   // not selectSeason: the cursor stays on the tab
        LaunchedEffect(tabSection) { if (tabSection >= 0 && tabSection != gi) { delay(SeriesLayoutLogic.TAB_MS); openSection(tabSection) } }
    }
    /** From the tabs to the cards: the card that had the cursor, or the first one of a newly chosen season or section. */
    fun toCards(newSeason: Int, section: Int) {
        val moved = newSeason != season || (section >= 0 && section != gi)
        if (newSeason != season) selectSeason(newSeason) else if (moved) openSection(section)
        targetIdx[0] = if (newSeason != season || moved) (if (section >= 0) groups.getOrNull(section)?.from ?: -1 else -1) else epFocusIdx[0]
        refocusEp = true; focusTick++
    }
    fun Modifier.tabDown(go: () -> Unit) = onPreviewKeyEvent { ev ->
        if (ev.key != Key.DirectionDown || ev.type != KeyEventType.KeyDown) false else { if (ev.nativeKeyEvent.repeatCount == 0) go(); true }
    }
    val cardsBody: @Composable () -> Unit = {
        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        Column(verticalArrangement = Arrangement.spacedBy(dpx(4))) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(dpx(16)), verticalAlignment = Alignment.CenterVertically) {
                if (seasonTabs) CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
                    LazyRow(
                        Modifier.weight(1f, fill = false), state = seasonRowState, horizontalArrangement = Arrangement.spacedBy(dpx(10)),
                        contentPadding = PaddingValues(horizontal = dpx(6), vertical = dpx(8))
                    ) {
                        items(seasons, key = { it }) { sn ->
                            SeasonChip(
                                sn, sn == season, item.episodes.count { it.season == sn },
                                item.episodes.count { it.season == sn && progress[ResumeLogic.key(it.season, it.num)]?.done == true },
                                (if (sn == season) Modifier.focusRequester(seasonReq) else Modifier)
                                    .onFocusChanged { if (it.isFocused) tabSeason = sn else if (tabSeason == sn) tabSeason = -1 }
                                    .tabDown { if (sectionTabs && sn == season) focusActiveGroup() else toCards(sn, -1) },
                                onSelect = { selectSeason(sn) }
                            )
                        }
                    }
                } else Text(raw = true, text = Lang.tr("Staffel") + " $season", color = Tok.TextHi, fontSize = spx(26), fontWeight = FontWeight.Bold, maxLines = 1)
                if (seasonTabs && (seasonRowState.canScrollForward || seasonRowState.canScrollBackward)) MoreArrow(seasonRowState.canScrollForward, AIcon.Right)
                jumpControl()
            }
            if (sectionTabs) CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
                LazyRow(state = groupRowState, horizontalArrangement = Arrangement.spacedBy(dpx(10)), contentPadding = PaddingValues(horizontal = dpx(6), vertical = dpx(6))) {
                    itemsIndexed(groups) { k, g ->
                        DetailPill(
                            EpisodeLogic.label(g),
                            (if (k == gi) Modifier.focusRequester(groupReq) else Modifier)
                                .onFocusChanged { if (it.hasFocus) tabSection = k else if (tabSection == k) tabSection = -1 }
                                .tabDown { toCards(season, k) },
                            light = k == gi
                        ) { openSection(k) }
                    }
                }
            }
            Text(raw = true, text = if (epLoading) Lang.tr("lade Infos …") else listOfNotNull(
                if (seasonTabs) "Hoch: Staffeln" else null, "OK halten: gesehen"
            ).joinToString("  ·  ") { Lang.tr(it) }, color = Muted, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = dpx(6)))
            CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
                LazyRow(
                    state = epListState, horizontalArrangement = Arrangement.spacedBy(dpx(20)),
                    contentPadding = PaddingValues(horizontal = dpx(6), vertical = dpx(10)),
                    modifier = Modifier.onFocusChanged { if (!it.hasFocus) epCursor[0] = -1 }
                ) {
                    itemsIndexed(shown, key = { j0, ep -> "c${ep.season}_${ep.num}_$j0" }) { j, ep ->
                        val i = (group?.from ?: 0) + j
                        val v = pick(ep)
                        EpisodeCard(
                            ep, metaOf(ep), v.quality, progress[ResumeLogic.key(ep.season, ep.num)],
                            DownloadStore.progress[DownloadLogic.keyFor(episodeDownloadItem(item, ep))], hidePics,
                            Modifier.focusRequester(epReq(i)).onPreviewKeyEvent { ev ->
                                val press = when (ev.key) {
                                    Key.DirectionUp -> SeriesLayoutLogic.Press.UP
                                    Key.DirectionDown -> SeriesLayoutLogic.Press.DOWN
                                    Key.DirectionLeft -> if (rtl) SeriesLayoutLogic.Press.FORWARD else SeriesLayoutLogic.Press.BACKWARD
                                    Key.DirectionRight -> if (rtl) SeriesLayoutLogic.Press.BACKWARD else SeriesLayoutLogic.Press.FORWARD
                                    else -> return@onPreviewKeyEvent false
                                }
                                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                val step = SeriesLayoutLogic.step(press, j, shown.size, seasonTabs || sectionTabs)
                                // a held key runs along the row, but never out of it
                                if (ev.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent step != SeriesLayoutLogic.Step.MOVE || press == SeriesLayoutLogic.Press.UP || press == SeriesLayoutLogic.Press.DOWN
                                when (step) {
                                    SeriesLayoutLogic.Step.TABS -> if (sectionTabs) focusActiveGroup() else focusActiveSeason()
                                    SeriesLayoutLogic.Step.BUTTONS -> runCatching { playFocus.requestFocus() }
                                    SeriesLayoutLogic.Step.STAY -> {}
                                    SeriesLayoutLogic.Step.MOVE -> return@onPreviewKeyEvent false
                                }
                                true
                            },
                            onFocus = { epFocusIdx[0] = i; focusedIdx = i; epCursor[0] = i; epCursor[1] = group?.from ?: 0 },
                            onToggleSeen = { toggleSeen(ep) },
                            onDownload = { startEpisodeDownload(ctx, item, ep, v.url) }
                        ) {
                            val local = DownloadStore.localUrlFor(ctx, episodeDownloadItem(item, ep))
                            onPlay(local ?: v.url, item.title + " S" + ep.season + "E" + ep.num, 0L)
                        }
                    }
                }
            }
        }
    }
    val episodesBody: @Composable ColumnScope.() -> Unit = {
                        Row(
                            Modifier.padding(bottom = dpx(if (twoCol) 12 else 6)),
                            horizontalArrangement = Arrangement.spacedBy(dpx(16)), verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                // existing dictionary keys: "lade Infos …" and "Episoden" (the count is written before or, twoCol, after the word)
                                if (epLoading) Lang.tr("lade Infos …") else if (twoCol) Lang.tr("Episoden") + " (${eps.size})" else "${eps.size} " + Lang.tr("Episoden"),
                                color = Muted, fontSize = spx(if (twoCol) 17 else 15), raw = true
                            )
                            // T-380: on the two-column page "Jump to episode" is always there (design); Up on it goes to the "Watch now" card
                            // by position, or to the shown season when there is no card. T-402: OK turns it into a field of the same size.
                            if (twoCol || item.episodes.size > EpisodeLogic.LONG) jumpControl()
                            // T-717: the classic page says beside it where Right leads
                            if (layout == SeriesLayoutLogic.CLASSIC) EpisodeNavLogic.rightHint(groups.size, seasons.size)?.let { Text(it, color = Muted, fontSize = spx(15), maxLines = 1) }
                        }
                        // Long season: sections (TMDB seasons or blocks of 50 episodes) instead of an endless list
                        if (groups.size > 1) {
                            // T-651: the sections follow the cursor at once
                            CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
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
                        }
                        // T-474: while Up or Down is held the rows stay small; they open again on release
                        var held by remember { mutableStateOf(false) }
                        // T-474: no animated scrolling in the list. Two columns: the list is placed by the focus itself (below)
                        CompositionLocalProvider(LocalBringIntoViewSpec provides if (twoCol) StillSpec else if (touchDevice) LocalBringIntoViewSpec.current else InstantSpec) {
                        LazyColumn(Modifier.fillMaxWidth().weight(1f).onFocusChanged { if (!it.hasFocus) { held = false; epCursor[0] = -1 } }.onPreviewKeyEvent { ev ->
                            if (ev.key == Key.DirectionUp || ev.key == Key.DirectionDown) held = ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.repeatCount > 0
                            false
                        }, state = epListState, contentPadding = PaddingValues(bottom = dpx(40))) {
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
                                                // T-402 (EpisodeNavLogic): Right: next section, at the end of the season the next season. Left: back
                                                Key.DirectionLeft -> {
                                                    if (ev.nativeKeyEvent.repeatCount == 0) when (EpisodeNavLogic.left(gi, j, seasons.indexOf(season))) {
                                                        EpisodeNavLogic.Left.PREVIOUS_SECTION, EpisodeNavLogic.Left.PREVIOUS_SEASON -> switchGroup(-1)
                                                        EpisodeNavLogic.Left.SEASONS -> focusActiveSeason()
                                                    }
                                                    true
                                                }
                                                Key.DirectionRight -> { if (ev.nativeKeyEvent.repeatCount == 0) switchGroup(1); true }
                                                // twoCol: Up on the first episode reaches "Jump to episode" above it by position
                                                Key.DirectionUp -> if (j == 0 && groups.size > 1) { focusActiveGroup(); true } else false
                                                else -> false
                                            }
                                        },
                                    onFocus = {
                                        epFocusIdx[0] = i; focusedIdx = i
                                        epCursor[0] = i; epCursor[1] = group?.from ?: 0
                                        if (twoCol) {
                                            // T-474: the cursor keeps its place (second row); applied in the same frame as the new row heights
                                            epListState.requestScrollToItem(EpisodeNavLogic.topRow(j))
                                            // A very low list (large display size): the big row must not be cut off at the bottom
                                            scope.launch {
                                                withFrameNanos { }; withFrameNanos { }
                                                val info = epListState.layoutInfo
                                                val me = info.visibleItemsInfo.firstOrNull { it.index == j }
                                                // only judge a layout that already has the list in its new place
                                                val placed = info.visibleItemsInfo.firstOrNull()?.index == EpisodeNavLogic.topRow(j)
                                                if (focusedIdx == i && placed && me != null && me.offset + me.size > info.viewportEndOffset) epListState.requestScrollToItem(j)
                                            }
                                        }
                                    },
                                    held = held,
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
                                    touchHint = DetailTouchLogic.showEpisodeHint(touchDevice, j),
                                    compact = twoCol, hidePicture = hidePics
                                ) {
                                    // a finished download plays from the device, otherwise the stream as before
                                    val local = DownloadStore.localUrlFor(ctx, episodeDownloadItem(item, ep))
                                    onPlay(local ?: v.url, item.title + " S" + ep.season + "E" + ep.num, 0L)
                                }
                            }
                        }
                        }
    }
    // Episodes area. Wide (twoCol): season chips in a row, the episodes in a panel below. Otherwise (round 16): seasons on the
    // left, episodes on the right. Right in the episode list = next season, Left = to the season selection.
    val epPane: @Composable (Modifier) -> Unit = { paneMod ->
        val paneMark = paneMod
            // embedded one-column page: no own scroll to the episodes area, it competed with the view around it
            // T-717: the cards share the screen with the info, nothing to scroll
            .then(if (cards) Modifier else Modifier.onFocusChanged { if (it.hasFocus && (!embedded || twoCol)) scope.launch { listState.animateScrollToItem(epPaneIdx) } })
            // T-402: coming back up from cast or similar titles lands on the episode that had the cursor, otherwise on the season
            .focusProperties {
                enterTo { dir ->
                    val row = epFocusIdx[0] - (group?.from ?: 0)
                    // T-496: the field of "Jump to episode" takes the cursor itself; in the cinema view it was sent to the season
                    // T-723: from above the season (or section) comes first, from below and by itself the card
                    if (cards && dir == androidx.compose.ui.focus.FocusDirection.Down && seasonTabs) seasonReq
                    else if (cards && dir == androidx.compose.ui.focus.FocusDirection.Down && sectionTabs) groupReq
                    else if (cards) (if (epListState.layoutInfo.visibleItemsInfo.any { it.index == row }) epReq(epFocusIdx[0]) else FocusRequester.Default)
                    else if (jumpOpen) FocusRequester.Default
                    else if (dir == androidx.compose.ui.focus.FocusDirection.Up && focusedIdx == epFocusIdx[0] &&
                        epListState.layoutInfo.visibleItemsInfo.any { it.index == row }) epReq(epFocusIdx[0]) else seasonReq
                }
            }
            .focusGroup()
        if (twoCol) {
            Column(paneMark) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                // T-651: the seasons follow the cursor at once
                CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
                    LazyRow(
                        // T-496: cinema view: the season buttons are the top edge of this column, Up closes the view (not on a held key)
                        modifier = if (onTopUp == null) Modifier.weight(1f, fill = false) else Modifier.weight(1f, fill = false).onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown || ev.key != Key.DirectionUp) false
                            else { if (ev.nativeKeyEvent.repeatCount == 0) onTopUp(); true }
                        },
                        state = seasonRowState,
                        horizontalArrangement = Arrangement.spacedBy(dpx(10)),
                        contentPadding = PaddingValues(horizontal = dpx(6), vertical = dpx(8))
                    ) {
                        items(seasons, key = { it }) { sn ->
                            SeasonChip(
                                sn, sn == season, item.episodes.count { it.season == sn },
                                item.episodes.count { it.season == sn && progress[ResumeLogic.key(it.season, it.num)]?.done == true },
                                if (sn == season) Modifier.focusRequester(seasonReq) else Modifier,
                                onSelect = { selectSeason(sn) }
                            )
                        }
                    }
                }
                // T-633: more seasons follow. Beside the row, not on it: the keys are as dark as a circle would be. The place stays while
                // the row scrolls, so nothing jumps at the last season
                if (seasonRowState.canScrollForward || seasonRowState.canScrollBackward) MoreArrow(seasonRowState.canScrollForward, AIcon.Right)
                }
                // The "Up next" card, below it the episodes as solid rows; the area runs down to the bottom edge of the screen.
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    nextEp?.let { ep ->
                        NextUpCard(
                            ep, metaOf(ep), hidePics,
                            Modifier.onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) { focusActiveSeason(); true } else false }
                        ) { playNext(ep) }
                    }
                    Column(Modifier.weight(1f).fillMaxWidth().padding(start = dpx(6), end = dpx(6), top = dpx(18)), content = episodesBody)
                }
            }
        } else if (cards) Box(paneMark) { cardsBody() }
        else Row(paneMark, horizontalArrangement = Arrangement.spacedBy(dpx(28))) {
                    LazyColumn(
                        Modifier.width(if (layout == SeriesLayoutLogic.CLASSIC) dpx(230) else maxOf(dpx(96), touchDp(72))).fillMaxHeight(),
                        state = seasonRowState,
                        verticalArrangement = Arrangement.spacedBy(dpx(6)),
                        contentPadding = PaddingValues(vertical = dpx(8))
                    ) {
                        items(seasons, key = { it }) { sn ->
                            SeasonEntry(
                                sn, sn == season, item.episodes.count { it.season == sn },
                                item.episodes.count { it.season == sn && progress[ResumeLogic.key(it.season, it.num)]?.done == true },
                                if (sn == season) Modifier.focusRequester(seasonReq) else Modifier,
                                onRight = { selectSeason(sn) }
                            )
                        }
                    }
            Column(Modifier.weight(1f).fillMaxHeight(), content = episodesBody)
        }
    }
    val directorRow: @Composable () -> Unit = {
        credits?.directors?.takeIf { it.isNotEmpty() }?.let { ds ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
    // Cast and similar titles: own list items below the header, over the whole width (movie and series page alike)
    val castBlock: @Composable () -> Unit = {
        if (cards) Box(Modifier.padding(top = dpx(18))) { directorRow() }
        credits?.let { c ->
            if (c.cast.isNotEmpty()) CastRow(c.cast, castState, if (memKey?.startsWith("c:") == true) memKey.drop(2).toIntOrNull() else null, restoreReq) { p -> DetailFocus.last[item.id] = "c:" + p.id; onPerson(PersonRef(p.id, p.name, p.photo, item.id)) }
        }
    }
    val similarBlock: @Composable () -> Unit = {
        if (similar.isNotEmpty()) SimilarRow("Ähnliche Titel in deiner Playlist", similar, simState, if (memKey?.startsWith("s:") == true) memKey.drop(2) else null, restoreReq) { i -> DetailFocus.last[item.id] = "s:" + i.id; onOpenItem(i) }
    }
    // T-496: open series page in the cinema view: the arrows stay on the page (Up is handled by hand, Left goes to the sidebar);
    // the search would otherwise find the hidden title row or the filters
    val keepInside = if (embedded && wide) Modifier.focusProperties {
        exitTo { d ->
            if (d == androidx.compose.ui.focus.FocusDirection.Up || d == androidx.compose.ui.focus.FocusDirection.Down || d == androidx.compose.ui.focus.FocusDirection.Right) FocusRequester.Cancel
            else FocusRequester.Default
        }
    }.focusGroup() else Modifier
    Box(Modifier.fillMaxSize().onFocusChanged { pageCursor[0] = it.hasFocus }.then(keepInside).holeBackground(Bg).trailerGuard(trailerKeys)) {
        // Round 15: layout like the big picture of the home screen (image on the right, faded into the background at the left and bottom)
        // 17c: calm background image (the constant zoom cost too much computing time on the Fire TV)
        // While the trailer plays under the page the picture steps aside (TrailerHole)
        // Weak device: the two-column page shows no picture at all (no full-screen bitmap, no gradients); the movie page loads the
        // picture at half the size
        val lean = DevicePerf.reduceVisuals
        // T-514: picture and shades lie in one layer while no trailer plays under the page: the list scrolling above then only copies it
        // each frame instead of filling the whole screen with every shade again. With a trailer hole the drawing is as before
        val still = !(wide && lean)
        val pageBg = Bg
        Box(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = if (still && TrailerHole.rect == null) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
                // the page colour under picture and shades inside the layer, so they blend as they did on the page itself
                .drawBehind { if (still && TrailerHole.rect == null) drawRect(pageBg) }
        ) {
            if (!(wide && lean)) meta?.backdrop?.let { AsyncImage(if (lean) remember(it) { leanImage(ctx, it) } else it, null, Modifier.fillMaxSize().graphicsLayer { alpha = if (TrailerHole.rect != null) 0f else 1f }, contentScale = ContentScale.Crop, alignment = Alignment.TopEnd) }
            // T-080: no dark gradients while the trailer plays, so the picture is seen as it is
            if (!trailerVisible && !(wide && lean)) {
            // T-402: the framed copy at the top right is gone; the picture behind stays visible, a little darker under the episode list
            if (wide) Box(Modifier.fillMaxSize().background(Bg.copy(alpha = .28f)))
            Box(Modifier.fillMaxSize().background(sideGradient(0f to Bg, 0.3f to Bg.copy(alpha = .92f), 0.55f to Bg.copy(alpha = .5f), 0.8f to Color.Transparent)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Bg.copy(alpha = .5f), 0.2f to Color.Transparent, 0.55f to Bg.copy(alpha = .78f), 0.8f to Bg)))
            }
        }
        // Trailer behind the header after 2 s, like Prime Video (only on the open detail page, while the header has focus)
        if (trailerAuto || trailerAsked) key(trailerRun) {
            // Remote (TV): while the header buttons have focus. Touch: while the header is on screen (previewActive)
            TrailerPreview(meta?.trailerKey, active = previewActive, modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.8f).aspectRatio(16f / 9f), trailerLang = meta?.trailerLang,
                delayMs = if (trailerAsked) 0L else TrailerLogic.PREVIEW_DELAY_MS,
                asked = trailerAsked,
                onEnded = { failed ->
                    // Asked for by the button and nothing played: open it outside the app
                    if (trailerAsked && failed) openTrailer(ctx, meta?.trailerKey, item.title)
                    trailerAsked = false
                })
        }
        // Under a running trailer the page stays composed (scroll and state) but is not seen
        LazyColumn(Modifier.fillMaxSize().graphicsLayer { alpha = if (trailerVisible) 0f else 1f }, state = listState, contentPadding = PaddingValues(horizontal = 28.dp, vertical = pagePad)) {
            item {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = if (twoCol) headerH else if (cards) (paneH - dpx(CARDS_H + if (sectionTabs) SECTIONS_H else 0)).coerceAtLeast(dpx(360)) else dpx(if (embedded) 400 else 560))
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                                if (onTopUp != null) {
                                    // Topmost control in the header ("Read more", otherwise the first button row): push the title row
                                    // down again. This is decided here itself, not via the focus search (which found
                                    // invisible targets in the shifted title row).
                                    val moreShown = showActions && (descOverflow || descExpanded) && (descExpanded || (meta?.overview?.length ?: 0) > fullChars)
                                    if (topMoreFocused || (!moreShown && topRowFocused)) { onTopUp(); return@onPreviewKeyEvent true }
                                    return@onPreviewKeyEvent false
                                }
                                scope.launch { listState.scrollToItem(0) }
                            }
                            false
                        }
                        // twoCol: only the left column counts as the header (the trailer must not start while an episode has the focus)
                        .then(if (twoCol) Modifier else Modifier.onFocusChanged { heroFocused = it.hasFocus })
                ) {
                    Column(
                        Modifier.align(if (wide || cards || (embedded && !showActions)) Alignment.TopStart else Alignment.BottomStart)
                            .then(if (wide) Modifier.fillMaxWidth(0.5f).padding(top = dpx(24)).onFocusChanged { heroFocused = it.hasFocus }
                                  // T-402: a series on phone and tablet: the button row uses the whole width (the texts stay narrow)
                              else Modifier.then(if (item.kind == Kind.SERIES) Modifier.fillMaxWidth() else Modifier.widthIn(max = dpx(980))).padding(bottom = dpx(18))),
                        verticalArrangement = Arrangement.spacedBy(dpx(12))
                    ) {
                        // Round 17b: overline with glow bar, huge title (design "Cinematic Remake", picture 2)
                        if (!cards) Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
                            Kicker(kindLabel(item.kind), raw = false)
                            // T-380: on the two-column page quality and language are chips in the meta row (as in the design)
                            if (!wide) qualityOf(item)?.let { PreviewQualityBadge(it) }
                            if (!wide) foreignLang?.let { PreviewQualityBadge(it) }   // "FR", "HI": the language code like "4K"
                        }
                        Text(raw = true, text = item.shownTitle, color = Tok.TextHi, fontSize = spx(if (wide || cards) 64 else 84), lineHeight = spx(if (wide || cards) 70 else 84), fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.5).sp, maxLines = if (cards) 1 else 2, overflow = TextOverflow.Ellipsis)
                        // T-240 (issue #338): MDBList ratings join the IMDb and Rotten Tomatoes row (T-211 phase A, B-207)
                        val mdbChips = MdbListLogic.chips(rememberMdbRatings(meta, metaDone, enabled = showActions && item.kind != Kind.LIVE))
                        // T-380: the two-column page reads the tracks once: quality, codec, HDR and channels go into the last chip, audio and
                        // subtitles into the line under the chips
                        val probe = rememberProbe(if (twoCol && item.kind != Kind.LIVE && !DemoMode.active) playUrl else null)
                            if (wide) MetaChips(
                                item, meta, mdbChips,
                                listOfNotNull(MediaProbeLogic.qualityChip(qualities.ifEmpty { listOfNotNull(qualityOf(item)) }, probe), foreignLang),
                                Modifier.padding(top = dpx(6))
                            ) else HeroMetaLine(item, meta, dots = false, mdb = mdbChips)
                        // Tracks of the file read from its header (T-033, issue #24); series: first episode of the shown season
                        if (twoCol) probe?.let { pr ->
                            MediaProbeLogic.tracksLine(pr, { langLabel(it) }, Lang.tr("Ton"), Lang.tr("Untertitel")).takeIf { it.isNotEmpty() }?.let {
                                Text(raw = true, text = it, color = Muted, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!wide && showActions && item.kind != Kind.LIVE && !DemoMode.active) playUrl?.let { ProbeLine(it) }
                        // Movie started: small progress bar with remaining time
                        if (item.kind != Kind.SERIES && resume != null && resume.dur > 0 && !ResumeLogic.finished(resume.pos, resume.dur)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                                Box(Modifier.width(dpx(180)).height(DS.ProgressHeight)) {
                                    Box(Modifier.fillMaxWidth((resume.pos.toFloat() / resume.dur).coerceIn(0f, 1f)).fillMaxHeight().background(Accent2))
                                }
                                Text("noch " + ((resume.dur - resume.pos) / 60000).coerceAtLeast(1) + " Min", color = Muted, fontSize = spx(15))
                            }
                        }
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
                            color = Tok.TextMid, fontSize = spx(if (wide) 18 else 17), lineHeight = spx(if (wide) 28 else 25),
                            // Short and medium descriptions (up to about 800 characters) are shown completely, without "Read more".
                            // In the cinema preview (without buttons) it is at most 6 lines.
                            maxLines = if (descExpanded || (showActions && (meta?.overview?.length ?: 0) <= fullChars)) Int.MAX_VALUE
                                else if (wide || cards) 3 else if (!showActions) 8 else 4,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { if (!descExpanded) descOverflow = it.hasVisualOverflow },
                            modifier = if (wide) Modifier.padding(top = dpx(8)) else Modifier.widthIn(max = dpx(980))
                        )
                        if (showActions && (descOverflow || descExpanded) && (descExpanded || (meta?.overview?.length ?: 0) > fullChars)) {
                            if (twoCol) TextLinkButton(if (descExpanded) "Weniger" else "Mehr lesen", if (descExpanded) AIcon.Up else AIcon.Plus, Modifier.onFocusChanged { topMoreFocused = it.isFocused }) { descExpanded = !descExpanded }
                            else DetailPill(if (descExpanded) "Weniger" else "Mehr lesen", Modifier.onFocusChanged { topMoreFocused = it.isFocused }, trailing = if (descExpanded) AIcon.Up else AIcon.Down) { descExpanded = !descExpanded }
                        }
                        if (showActions) {
                        Spacer(Modifier.height(4.dp))
                        // Buttons in the style of the big picture, smaller (round 15). Padding: the enlarged button would otherwise be cut off.
                        KeyGroup { group ->
                            Column(
                                group.offset(x = (-8).dp).padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(dpx(12))
                            ) {
                                // T-402: a series has every button in one row that scrolls sideways when it does not fit; never a second row.
                                // The movie page wraps as before (TV: icons only; phone and tablet: with text).
                                // T-474: the order is fixed in [DetailButtonLogic]: the black title buttons together, right after "Play"
                                val playSlot: @Composable () -> Unit = { playBtns(); if (trailerAsked && !trailerVisible) LoadingCircle(dpx(bh)) }
                                val buttons: @Composable () -> Unit = {
                                    for (slot in DetailButtonLogic.ORDER) when (slot) {
                                        DetailButtonLogic.Slot.PLAY -> playSlot()
                                        DetailButtonLogic.Slot.LIST_FAVORITE -> listFavBtns()
                                        DetailButtonLogic.Slot.WATCHED -> watchedBtn()
                                        DetailButtonLogic.Slot.TRAILER -> trailerBtns()
                                        DetailButtonLogic.Slot.EPISODE_PICTURES -> episodePicsBtn()
                                        DetailButtonLogic.Slot.FROM_START -> fromStartBtn()
                                        DetailButtonLogic.Slot.EXTERN -> externBtn()
                                        DetailButtonLogic.Slot.DOWNLOAD -> { pickDlBtns(); vodDlBtn() }
                                        DetailButtonLogic.Slot.REMOVE_HISTORY -> historyBtn()
                                        DetailButtonLogic.Slot.CATEGORIES -> marksBtn()
                                    }
                                }
                                val topRow = Modifier.onFocusChanged { topRowFocused = it.hasFocus }
                                if (item.kind == Kind.SERIES) KeyRow(topRow, dpx(if (twoCol) 8 else 12)) { buttons() }
                                else ActionRow(topRow, dpx(12), wrap = true) { buttons() }
                            }
                        }
                        // Serien-Detail (B-135): the playback options are one button, opened on demand
                        if (hasChoices)
                            DetailPill(if (showOptions) "Optionen ausblenden" else "Wiedergabe-Optionen") { showOptions = !showOptions }
                        if (showOptions && item.kind == Kind.MOVIE && movieAlts.size > 1) ActionRow(Modifier, 10.dp, centered = true, wrap = twoCol) {
                            // Choose the source explicitly (takes precedence over quality) or automatically to suit the device
                            // T-370: audio language versions first, then those in a subtitle language (order only)
                            val so = listOf("Automatisch") + SubtitleVersionLogic.order(movieVars, { it.lang ?: "" }, prefLangs, subLangs).map { it.label }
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
                        if (showOptions && DetailOptionsLogic.showOptionsRow(multi, qualities.size, labels.size)) ActionRow(Modifier, 10.dp, centered = true, wrap = twoCol) {
                            if (qualities.size > 1) {
                                val qo = listOf("Automatisch (passend zum Gerät)") + qualities
                                DropdownPill("Qualität", prefQ ?: "Automatisch", qo, qo.indexOf(prefQ).coerceAtLeast(0), active = prefQ != null) {
                                    prefQ = if (it == 0) null else qo[it]; save()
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
                        if (!cards) directorRow()
                        }
                    }
                    // T-380: seasons and episodes on the right, next to the info (hidden with the page while a trailer plays)
                    // The area starts at about a quarter of the screen height and runs to the bottom edge, over the page margin (36 dp)
                    // T-402: the area ends with the header, so cast and similar titles below use the whole width
                    if (twoCol) {
                        epPane(Modifier.align(Alignment.TopEnd).fillMaxWidth(0.46f).padding(top = dpx(40)).height(headerH - dpx(40)))
                        KeyHint(EpisodeNavLogic.rightHint(groups.size, seasons.size), Modifier.align(Alignment.TopEnd).offset(y = -dpx(22)))
                    }
                }
            }
            if (item.kind == Kind.SERIES && !wide) item(key = "eppane") {
                epPane(if (cards) Modifier.fillMaxWidth().padding(top = dpx(8)) else Modifier.fillMaxWidth().height(paneH).padding(top = dpx(12)))
            }
            if (credits?.cast?.isNotEmpty() == true || (cards && credits?.directors?.isNotEmpty() == true)) item(key = "cast") { castBlock() }
            if (credits == null && (meta?.tmdbId ?: 0) > 0 && CreditsRepo.lastError != null) item(key = "cerr") {
                Text("Besetzung nicht verfügbar: ${CreditsRepo.lastError}", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 24.dp))
            }
            if (similar.isNotEmpty()) item(key = "similar") { similarBlock() }
            if (MetaRepo.enabled()) item {
                Text("Dieses Produkt verwendet die TMDB-API, wird aber nicht von TMDB unterstützt oder zertifiziert.",
                    color = Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 32.dp))
            }
        }
        // T-401: over a running trailer only "Play" and "Stop trailer"; the cursor stays on Play if it was there
        if (trailerVisible) TrailerControls(
            start = remember { TrailerViewLogic.startSelection(playFocused) }, playText = leadLabel,
            padStart = dpx(56), padBottom = dpx(if (embedded) 24 else 64),
            onSelect = { trailerSelection = it }, onPlay = { stopTrailer(); playMain() }, onStop = { stopTrailer() }
        )
    }
}

/**
 * T-402: the key hint of the series page in the top right corner (TV only): what long OK does on an episode, and where Right
 * leads ([right], a dictionary key; null = nowhere). Plain small text with a shade behind the letters, not a button.
 */
@Composable
private fun KeyHint(right: String?, modifier: Modifier) {
    val text = Lang.tr("OK halten: gesehen") + (right?.let { "  ·  " + Lang.tr(it) } ?: "")
    Text(raw = true, text = text, color = Tok.TextMid, fontSize = spx(15), maxLines = 1, style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(DS.TextShade, androidx.compose.ui.geometry.Offset(0f, 2f), 8f)), modifier = modifier)
}

/** "Watched" choice of a series with several seasons: this season or the whole series. Each toggles its own state. */
@Composable
private fun WatchedChoiceDialog(seasonLabel: String, allLabel: String, onSeason: () -> Unit, onAll: () -> Unit, onClose: () -> Unit) {
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 12.dp) {
            PillButton(seasonLabel, Modifier.fillMaxWidth().focusRequester(start)) { onSeason() }
            PillButton(allLabel, Modifier.fillMaxWidth()) { onAll() }
            PillButton("Abbrechen", Modifier.fillMaxWidth()) { onClose() }
        }
    }
}

/**
 * T-224g (M10): a row of buttons. On phone and tablet it wraps onto the next line instead of cutting the last button off;
 * on TV it is the single `Row` it always was. [centered] aligns the items vertically (option rows with a text at the end).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionRow(modifier: Modifier, gap: Dp, centered: Boolean = false, wrap: Boolean = false, content: @Composable () -> Unit) = KeyGroup { group ->
    if (wrap || DetailTouchLogic.wrapRows(isTouch())) {
        FlowRow(modifier.then(group), horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)) { content() }
    } else {
        Row(modifier.then(group), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = if (centered) Alignment.CenterVertically else Alignment.Top) { content() }
    }
}

/** T-474: the scroll container never moves by itself for the focused element. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private val StillSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

@Composable
private fun EpisodeRow(ep: Episode, em: EpMeta?, v: Variant, prog: ResumeLogic.EpPos?, modifier: Modifier, onFocus: () -> Unit, onToggleSeen: () -> Unit, dlState: Int? = null, onMenu: (() -> Unit)? = null, touchMenu: List<String>? = null, onTouchMenu: (Int) -> Unit = {}, touchHint: Boolean = false, compact: Boolean = false, held: Boolean = false, hidePicture: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    // T-224g (M11): on touch a long press opens the menu (watched, download) that long OK and the Menu key reach on TV
    var menuOpen by remember { mutableStateOf(false) }
    // Key look: the row is a solid key in the focus colour, light text
    val quiet = if (f) Tok.TextHi else Muted
    val signal = if (f) Tok.TextHi else Accent2
    val shape = RoundedCornerShape(DS.RadiusKey)
    // T-380 (compact): small picture, title line, length line, chevron
    // T-474 (compact): the focused row is big at once, with date, description and progress; no zoom, no animation (EpisodeNavLogic)
    val open = EpisodeNavLogic.opens(f, compact, em?.overview, held)
    val hint = if (prog?.done == true) "OK lange drücken = als ungesehen markieren" else "OK lange drücken = als gesehen markieren"
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().padding(vertical = dpx(if (compact) 4 else 6))
                .keyClip(shape) { f }.background(focusFill(f, Tok.Card)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .favKeys(onToggleSeen)
                // T-052a: menu key starts the download of this episode
                .then(if (onMenu != null) Modifier.onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown && ev.key == Key.Menu) { onMenu(); true } else false } else Modifier)
                .tapOrHold(if (touchMenu != null) ({ menuOpen = true }) else null, onClick)
                .padding(horizontal = dpx(if (compact) 9 else 14), vertical = dpx(if (compact) 8 else 14)),
            horizontalArrangement = Arrangement.spacedBy(dpx(if (compact) 14 else 22)), verticalAlignment = if (open) Alignment.Top else Alignment.CenterVertically
        ) {
            if (menuOpen && touchMenu != null) OptionPopup(touchMenu, -1, { menuOpen = false }) { i -> menuOpen = false; onTouchMenu(i) }
            Box(
                Modifier.width(dpx(if (compact) 106 else 300)).height(dpx(if (compact) 60 else 169)).clip(RoundedCornerShape(DS.RadiusCard))
                    .background(Brush.linearGradient(listOf(lerp(Surf2, Accent1, 0.22f), Surf2))),
                contentAlignment = Alignment.Center
            ) {
                // T-631: hidden = plain black, the picture is not even loaded; the marks on top of it stay
                if (hidePicture) Box(Modifier.fillMaxSize().background(Color.Black))
                else if (em?.still != null) AsyncImage(em.still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else FocusInkScope(false) { Text("E${ep.num}", color = Color.White, fontSize = if (compact) 16.sp else 26.sp, fontWeight = FontWeight.ExtraBold) }
                // Selected: round play button in the middle
                if (f) Box(Modifier.align(Alignment.Center).size(dpx(if (compact) 30 else 58)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                    AppIcon(AIcon.Play, DS.FocusInk, size = dpx(if (compact) 15 else 26))
                }
                // Progress: bar at the bottom, watched = check mark top right (compact: the mark only, the word does not fit)
                if (prog != null && prog.done) Box(Modifier.align(Alignment.TopEnd).padding(if (compact) 3.dp else 6.dp)) {
                    if (compact) Badge("", DS.Scrim, Accent2, AIcon.Check) else Badge("Gesehen", DS.Scrim, Accent2, AIcon.Check)
                }
                else if (prog != null && prog.fraction > 0.02f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(DS.ProgressHeight)) {
                    Box(Modifier.fillMaxWidth(prog.fraction).fillMaxHeight().background(Accent2))
                }
            }
            if (compact) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dpx(4))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(raw = true, text = "E${ep.num} · ${em?.name ?: ep.title}", color = Tok.TextHi, fontSize = spx(18),
                            fontWeight = if (f) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false))
                        v.quality?.let { QualityBadge(it) }
                    }
                    // Length, rating and download state as quiet text; the long-OK hint is at the top of the page (T-402)
                    Row(horizontalArrangement = Arrangement.spacedBy(dpx(12)), verticalAlignment = Alignment.CenterVertically) {
                        em?.runtime?.let { Text(raw = true, text = "$it Min", color = quiet, fontSize = spx(15), maxLines = 1) }
                        em?.imdb?.let { Text(raw = true, text = "IMDb $it", color = quiet, fontSize = spx(15), maxLines = 1) }
                        if (dlState == DownloadStore.DONE) Text("Heruntergeladen", color = signal, fontSize = spx(15), maxLines = 1)
                        else if (dlState != null && dlState >= 0) Text(raw = true, text = Lang.tr("Lädt {0} %").replace("{0}", dlState.toString()), color = signal, fontSize = spx(15), maxLines = 1)
                        if (open) em?.air?.let { Text(raw = true, text = it, color = quiet, fontSize = spx(15), maxLines = 1) }
                    }
                    if (open) {
                        em?.overview?.let { Text(raw = true, text = it, color = if (f) Tok.TextHi else Tok.TextMid, fontSize = spx(16), lineHeight = spx(22), maxLines = 3, overflow = TextOverflow.Ellipsis) }
                        if (prog != null && !prog.done && prog.fraction > 0.02f) KeyProgress(prog.fraction, f, Modifier.padding(top = dpx(4)))
                    }
                }
                AppIcon(AIcon.Right, if (f) Tok.TextHi else Muted, size = dpx(22))
            } else Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                em?.air?.let { Text(raw = true, text = it, color = quiet, fontSize = spx(16)) }
                em?.overview?.let { Text(raw = true, text = it, color = if (f) Tok.TextMid else Tok.TextLow, fontSize = spx(18), lineHeight = spx(25), maxLines = 3, overflow = TextOverflow.Ellipsis) }
                if (touchHint) Text("Folge lange berühren = gesehen oder Download", color = Muted, fontSize = spx(15))
                else if (f) Text(hint, color = quiet, fontSize = spx(15))
            }
        }
    }
}

/**
 * T-380: season chip of the two-column series page (TV only): a key with the name; a thin line under the name shows the watched
 * part of the season (only when something was watched). Focus colour with light text; the shown season has an accent outline.
 */
@Composable
private fun SeasonChip(season: Int, selected: Boolean, count: Int, seen: Int, modifier: Modifier, onSelect: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    // T-402: black like the title buttons, with a fine edge; the shown season has the accent line and accent text
    val bgC by animateColorAsState(focusFill(f, DS.KeyBlack), focusTween(), label = "seasonChipBg")
    val ink = if (f) Color.White else if (selected) Accent2 else Tok.TextHi
    FocusInkScope(f) {
        Box(
            modifier.keyClip(shape) { f }.background(bgC).focusOutline(f, shape).keyEdge()
                .border(if (selected) DS.Border else DS.Line, if (f) Accent2 else if (selected) AccentMark else DS.KeyBlackLine, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onSelect),
            contentAlignment = Alignment.Center
        ) {
            Text(Lang.tr("Staffel") + " " + season, color = ink, fontSize = spx(17), fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, raw = true,
                modifier = Modifier.padding(horizontal = dpx(19), vertical = dpx(10)))
            if (count > 0 && seen > 0) Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = dpx(4)).fillMaxWidth(0.55f).height(dpx(3))
                    .clip(RoundedCornerShape(DS.RadiusPillPercent)).background(focusTint(DS.Overlay3))
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((seen.toFloat() / count).coerceIn(0f, 1f)).background(onFocusInk(if (f && Look.focusStyle == FocusLogic.ACCENT) Color.White else Accent2)))
            }
        }
    }
}

/** Weak device: a full-screen picture decoded at half size (a quarter of the memory). */
private fun leanImage(ctx: Context, url: String): Any = coil.request.ImageRequest.Builder(ctx).data(url).size(960, 540).build()

/** T-380: one part of the meta line of the two-column series page. Plain text: a surface would look like a button. */
@Composable
private fun MetaChip(content: @Composable () -> Unit) {
    Box { content() }
}

/**
 * T-380: the meta line as chips: year, genre, seasons and episodes, age rating, ratings (the text of [HeroMetaLine], in chips
 * that wrap), then [extra] (content texts: the quality chip "HD · 4K · 5.1" and the language code of a foreign version).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaChips(item: Item, m: Meta?, mdb: List<Pair<String, String>>, extra: List<String>, modifier: Modifier = Modifier) {
    val parts = ArrayList<Pair<String, Boolean>>()   // text, raw (do not translate)
    (m?.year ?: item.year?.toString())?.let { parts.add(it to true) }
    m?.genres?.firstOrNull()?.let { parts.add(it to true) }
    seriesCountText(item).takeIf { it.isNotEmpty() }?.let { parts.add(it to false) }
    m?.age?.let { parts.add(it to true) }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(dpx(18)), verticalArrangement = Arrangement.spacedBy(dpx(6))) {
        parts.forEach { (p, raw) -> MetaChip { Text(p, color = Tok.TextMid, fontSize = spx(16), raw = raw, maxLines = 1) } }
        if (m != null && (m.imdbRating != null || m.rtRating != null || m.rating != null || mdb.isNotEmpty())) MetaChip { ScoreRow(m, 16, mdb) }
        extra.forEach { e -> MetaChip { Text(e, color = Tok.TextMid, fontSize = spx(16), raw = true, maxLines = 1) } }
    }
}

/** T-380: a quiet text button with an icon ("+ Read more"), two-column series page (TV) only; focus colour with light text. */
@Composable
private fun TextLinkButton(text: String, icon: AIcon, modifier: Modifier, ink: Color = Accent2, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val color = if (f) Color.White else ink
    FocusInkScope(f) {
        Row(
            modifier.clip(shape).background(focusFill(f, Color.Transparent)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick).padding(horizontal = dpx(10), vertical = dpx(6)),
            horizontalArrangement = Arrangement.spacedBy(dpx(8)), verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(icon, color, size = dpx(18))
            Text(text, color = color, fontSize = spx(17), fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/**
 * T-380: the episode that Play starts, as a band at the top of the episode panel (design): a small label, the title over
 * the full width, then the picture (length at its bottom right) next to rating, length and date and two lines of text.
 * T-402: the label reads "WATCH NOW" (before: "UP NEXT" plus a button). The whole band is one focus target: OK plays it, like OK on the episode row below.
 */
@Composable
private fun NextUpCard(ep: Episode, em: EpMeta?, hidePicture: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val card = RoundedCornerShape(DS.RadiusKey)
    val quiet = if (f) Tok.TextHi else Tok.TextMid
    FocusInkScope(f) {
        Column(
            modifier.padding(horizontal = dpx(6)).fillMaxWidth().keyClip(card) { f }.background(focusFill(f, Tok.Card)).focusOutline(f, card)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .padding(start = dpx(16), end = dpx(16), top = dpx(12), bottom = dpx(12)),
            verticalArrangement = Arrangement.spacedBy(dpx(10))
        ) {
            // T-402: the mark says what OK does; the button inside the card is gone
            Row(
                Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).background(focusTint(DS.Overlay3)).padding(horizontal = dpx(8), vertical = dpx(3)),
                horizontalArrangement = Arrangement.spacedBy(dpx(6)), verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(AIcon.Play, Tok.TextHi, size = dpx(13))
                Text(raw = true, text = Lang.tr("Jetzt ansehen").uppercase(), color = Tok.TextHi, fontSize = spx(14), fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp, maxLines = 1)
            }
            Text(raw = true, text = "S${ep.season} · E${ep.num}:  ${em?.name ?: ep.title}", color = Tok.TextHi, fontSize = spx(21), fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = dpx(4)), horizontalArrangement = Arrangement.spacedBy(dpx(18))) {
                Box(
                    Modifier.width(dpx(200)).height(dpx(112)).clip(RoundedCornerShape(DS.RadiusCard))
                        .background(Brush.linearGradient(listOf(lerp(Surf2, Accent1, 0.22f), Surf2))),
                    contentAlignment = Alignment.Center
                ) {
                    if (hidePicture) Box(Modifier.fillMaxSize().background(Color.Black))   // T-631
                    else if (em?.still != null) AsyncImage(em.still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else FocusInkScope(false) { Text("E${ep.num}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
                    em?.runtime?.let { Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { Badge("$it Min", DS.Scrim, Tok.TextHi, AIcon.Play) } }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dpx(9))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
                        // T-214 (DESIGN.md 4.2): IMDb as text, no yellow logo
                        em?.imdb?.let { Text(raw = true, text = "IMDb $it", color = Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.Bold, maxLines = 1) }
                        em?.runtime?.let {
                            Text(raw = true, text = "$it Min", color = quiet, fontSize = spx(16), maxLines = 1)
                        }
                        em?.air?.let { Text(raw = true, text = it, color = quiet, fontSize = spx(16), maxLines = 1) }
                    }
                    em?.overview?.let { Text(raw = true, text = it, color = quiet, fontSize = spx(16), lineHeight = spx(23), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/**
 * Season list entry (B-135): a square tab with "Staffel N", the seen and total episode count and a thin progress line.
 * Accent fill with light text on focus; the shown season has the accent colour and an accent outline.
 */
@Composable
private fun SeasonEntry(season: Int, selected: Boolean, count: Int, seen: Int, modifier: Modifier, onRight: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val focus = focusColors()
    val bgC by animateColorAsState(focusFill(f, DS.KeyBlack), focusTween(), label = "seasonBg")   // T-394: the same key as the season chips of the TV
    val ink = if (f) focus.text else if (selected) Accent2 else Tok.TextHi
    FocusInkScope(f) {
        Column(
            modifier.fillMaxWidth().clip(shape).background(bgC).focusOutline(f, shape)
                .keyEdge().border(if (selected) DS.Border else DS.Line, if (f) focus.line else if (selected) AccentMark else DS.KeyBlackLine, shape)
                .onFocusChanged { f = it.isFocused }
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) { if (ev.nativeKeyEvent.repeatCount == 0) onRight(); true } else false
                }
                .clickable(onClick = onRight)
                .heightIn(min = touchMin())
                .padding(horizontal = dpx(8), vertical = dpx(8)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dpx(2), Alignment.CenterVertically)
        ) {
            Text(Lang.tr("Staffel") + " " + season, color = ink, fontSize = spx(17), fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, raw = true)
            if (count > 0) Text("$seen / $count", color = if (f) focus.text.copy(alpha = 0.8f) else Muted, fontSize = spx(15), maxLines = 1, raw = true)
            if (count > 0) Box(Modifier.fillMaxWidth().padding(top = dpx(4)).height(dpx(3)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(focusTint(DS.Overlay2))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(seen.toFloat() / count).background(if (f) focus.text else Accent2))
            }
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
private fun rememberMdbRatings(meta: Meta?, detailsDone: Boolean, enabled: Boolean): List<MdbListLogic.Rating> {
    val ctx = LocalContext.current
    MdbListApi.init(ctx)
    if (!MdbListApi.hasKey || !enabled) return emptyList()
    val imdb = meta?.imdbId
    val tmdb = meta?.tmdbId
    val tv = meta?.isTv == true
    // T-588: not with the TMDB ID while the details may still bring the IMDb ID: that was two requests for one title
    if (!DetailLoadLogic.askRatings(imdb, tmdb, detailsDone)) return emptyList()
    val ratings by produceState(emptyList<MdbListLogic.Rating>(), imdb, tmdb, tv) {
        value = MdbListApi.ratings(ctx, imdb, tmdb, tv)
    }
    return ratings
}
