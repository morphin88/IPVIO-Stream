package com.ipvio.stream

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipvio.stream.DiscoverLogic.Reason
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverScreenLogic.Choice
import com.ipvio.stream.DiscoverScreenLogic.Stage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.ipvio.stream.DiscoverFlowLogic as F
import com.ipvio.stream.DiscoverMenuLogic as L
import com.ipvio.stream.DiscoverScreenLogic as S
import com.ipvio.stream.DiscoverViewLogic as V

/**
 * T-275e: tells the sidebar and the Discover screen that a Discover switch changed, so they read `ipvio_discover` again.
 * Nothing else: the switches themselves live in [DiscoverStore].
 */
object DiscoverGate {
    var version by mutableIntStateOf(0)
        private set

    fun changed() { version++ }
}

/** Menu entry of Discover for the active profile ([L.entry]). Reads one small preferences file; nothing is computed. */
fun discoverEntry(ctx: android.content.Context): L.Entry {
    val s = DiscoverStore.settings(ctx)
    return L.entry(DiscoverSettingsLogic.effectiveOn(s.on, MetaRepo.enabled()), s.menuOff)
}

/** T-275f: one result card: the playlist title, its score and the explanation. */
class DiscoverCard(val item: Item, val scored: Scored, val reason: Reason)

/**
 * T-275f: what the Discover screen shows, in memory only. It survives the detail page or the player opened from a result
 * (the screen is composed again when they close) and is cleared when the user leaves the Discover area or the profile
 * changes ([clear], called from `MainActivity`). Nothing here is stored.
 */
object DiscoverSession {
    var profile = -1
    var choice by mutableStateOf<Choice?>(null)
    var stage by mutableStateOf(Stage.WELCOME)
    var step by mutableIntStateOf(0)
    /** T-377: a question slides in from the right going forward and from the left going back. */
    var forward by mutableStateOf(true)
    var cards by mutableStateOf<List<DiscoverCard>>(emptyList())
    /** T-405: trailer of a title by item id, asked once per visit. */
    val trailers = androidx.compose.runtime.mutableStateMapOf<String, V.Trailer>()
    var busy by mutableStateOf(false)
    /** The last request found no pool (no TMDB data yet). */
    var noPool by mutableStateOf(false)
    /** "More like this" found nothing. */
    var noSimilar by mutableStateOf(false)
    /** T-377: a new choice found only titles already shown in this visit, so the round started over. */
    var startedOver by mutableStateOf(false)
    /** Share of movies and series with TMDB data, from the last pool build. */
    var coverage by mutableStateOf<Int?>(null)
    /** Bumped when new results arrive: the Play pill takes the focus. */
    var focusTick by mutableIntStateOf(0)
    /** T-275i: the "My profile" info replaces the picker and the results while it is open. */
    var showProfile by mutableStateOf(false)
    var started = false
    var ranked: List<Scored> = emptyList()
    var request: DiscoverLogic.Request? = null
    var taste: DiscoverLogic.Taste = DiscoverLogic.Taste()
    /** Titles dropped on this screen ("Next", "Not interested") by item id and TMDB key. */
    val skipIds = HashSet<String>()
    val skipKeys = HashSet<String>()
    /**
     * T-377: every title shown in this visit, by item id, TMDB key and title key ([F.titleKey]). None of them is shown again
     * ("Next", "More like this", a new choice) until a new choice finds nothing else and the round starts over.
     */
    val shownIds = HashSet<String>()
    val shownKeys = HashSet<String>()
    val shownTitles = HashSet<String>()

    fun clear() {
        showProfile = false; profile = -1; choice = null; stage = Stage.WELCOME; step = 0; forward = true; cards = emptyList(); busy = false
        noPool = false; noSimilar = false; startedOver = false; coverage = null; started = false
        ranked = emptyList(); request = null; taste = DiscoverLogic.Taste(); skipIds.clear(); skipKeys.clear()
        shownIds.clear(); shownKeys.clear(); shownTitles.clear(); trailers.clear()
    }

    /** T-377: remembers [shown] as shown in this visit. */
    fun markShown(shown: List<DiscoverCard>) {
        shown.forEach { shownIds += it.item.id; shownKeys += it.scored.candidate.tmdbKey }
        shownTitles += F.shownTitleKeys(shown.map { it.scored.candidate })
    }

    fun forgetShown() { shownIds.clear(); shownKeys.clear(); shownTitles.clear() }
}

/**
 * The Discover screen (menu area [MenuLogic.DISCOVER]). T-275e: header with the name, the subtitle and a "Settings" pill
 * (Settings > Discover); states ([L.screen]) no TMDB key, Discover off, ready. T-275g: without a stored choice the ready
 * state is the first-run intro ([DiscoverIntro]) until the user answers. T-377: the ready state is a guided flow, centred:
 * a welcome screen, one question per screen ([DiscoverQuestion]) and the results with the focused title over its picture.
 * Everything is computed off the main thread ([DiscoverPool], `Dispatchers.Default`) and only while this screen is open;
 * leaving the area frees the pool.
 *
 * [onPlay]: a movie starts, a series opens its detail page (as "Play" on Home). [onOpen]: a card opens the detail page.
 */
@Composable
fun DiscoverScreen(tab: Int, onTab: (Int) -> Unit, onPlay: (Item) -> Unit, onOpen: (Item) -> Unit) {
    val ctx = LocalContext.current
    val sideFocus = remember { FocusRequester() }
    var inSidebar by remember { mutableStateOf(false) }
    SidePageBack(inSidebar, sideFocus, onTab)   // T-614: first, so the flow, "My profile" and a trailer come before
    SideEffect { ContentFocus.tab = MenuLogic.DISCOVER }
    val keyWorks = remember { MetaRepo.enabled() }
    val version = DiscoverGate.version
    val settings = remember(version, Profiles.active) { DiscoverStore.settings(ctx) }
    val on = DiscoverSettingsLogic.effectiveOn(settings.on, keyWorks)
    val state = L.screen(keyWorks, on)
    // T-275g: first open without a stored choice (existing users with a key, D3): the intro instead of the picker
    val intro = DiscoverIntroLogic.showIntro(keyWorks, settings.on)
    val openSettings: (Int) -> Unit = { page -> SettingsNav.openPage = page; onTab(MenuLogic.SETTINGS) }
    val ses = DiscoverSession
    val ready = state == L.Screen.READY && !intro
    val showResults = ready && ses.stage == Stage.RESULTS && !ses.showProfile
    // T-377: while a question is open the header keeps only the name: one question, nothing else to look at
    val inQuestion = ready && ses.stage == Stage.PICKER && !ses.showProfile
    // T-275g: after "Skip for now" the intro's pills are gone; the focus moves to "Turn on" of the off state
    var refocus by remember { mutableIntStateOf(0) }
    // T-401: the trailer asked for in the results, played under this page like on the detail page
    val trailer = remember { PageTrailer() }
    val trailerOpen = trailer.open
    LaunchedEffect(refocus) { if (refocus > 0) focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) } }
    val focused = if (showResults) ses.cards.firstOrNull() else null

    // The sidebar padding goes on the content only (as on the Downloads tab)
    Box(Modifier.fillMaxSize().trailerGuard(trailer.guard)) {
        PageTrailerPlayer(trailer)
        if (focused != null && !DevicePerf.reduceVisuals && !trailerOpen) {
            // T-377: the focused result fills the background; the text sits in the middle, so the shade is even across the
            // width (darker at the top for the header and at the bottom for the posters) instead of the Home shade from the left
            BillboardBackdrop(focused.item, Modifier.fillMaxSize(), dim = 0.2f, readShade = false)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(*F.RESULT_SHADE.map { (y, a) -> y to Bg.copy(alpha = a) }.toTypedArray())))
        }
        Column(
            Modifier.fillMaxSize().graphicsLayer { alpha = if (trailerOpen) 0f else 1f }.sidebarPad().padding(start = 48.dp, end = DS.PageX, top = 28.dp, bottom = dpx(18)).returnLevel(),
            verticalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            val touch = isTouch()
            Box(Modifier.fillMaxWidth().heightIn(min = dpx(64))) {
                // T-377: "Change choice" on the results (touch has no Back key on screen; on TV it is the same as Back twice)
                // T-405: small square keys as in the page header, so they are not taken for the profile head
                if (showResults && settings.picker) HeaderKey(F.CHANGE, AIcon.Left, true, Modifier.align(Alignment.CenterStart)) {
                    ses.forward = false; ses.step = 0; ses.stage = Stage.PICKER
                }
                // On touch the keys are wider than on TV: the title sits at the start there, so they never cover it
                Column(
                    if (touch) Modifier.align(Alignment.CenterStart).padding(start = if (showResults && settings.picker) 190.dp else 0.dp).widthIn(max = 220.dp)
                    else Modifier.align(Alignment.Center).widthIn(max = dpx(620)),
                    horizontalAlignment = if (touch) Alignment.Start else Alignment.CenterHorizontally
                ) {
                    // "Discover" is a name and is not translated (as the settings tile)
                    Text("Discover", color = Tok.TextHi, fontSize = spx(30), fontWeight = FontWeight.ExtraBold)
                    val c = ses.choice
                    if (showResults && c != null) Text(
                        raw = true, color = Tok.TextMid, fontSize = spx(17), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        text = F.summary(c).joinToString("  ·  ") { Lang.tr(it) } +
                            (ses.coverage?.takeIf { S.lowCoverage(it) }?.let { "  ·  " + Lang.tr(S.COVERAGE_LABEL) + ": $it %" } ?: "")
                    ) else if (!inQuestion) Text(DiscoverSettingsLogic.TILE_SUB, color = Tok.TextLow, fontSize = spx(17), textAlign = TextAlign.Center)
                }
                // T-536: room for the genre detection card at the top right, as the page header keeps it (T-217)
                val badge = Classifier.running && Classifier.total > 0
                if (!inQuestion) Row(
                    Modifier.align(Alignment.CenterEnd)
                        .padding(end = if (badge) HeaderRoomLogic.reserveDp(MetaBadgeWidth.value, MetaBadgeEnd.value, DS.PageX.value).dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(dpx(10)), verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ready) HeaderKey(V.PROFILE_KEY, AIcon.Star, true) { ses.showProfile = !ses.showProfile }
                    HeaderKey(V.SETTINGS_KEY, AIcon.Gear, true) { openSettings(SettingsNav.DISCOVER) }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                if (ses.showProfile && state == L.Screen.READY) DiscoverProfile(ctx, on) else when (state) {
                    L.Screen.NO_KEY -> EmptyState(
                        AIcon.Star, L.NO_KEY_TITLE, L.NO_KEY_TEXT,
                        action = L.NO_KEY_ACTION, actionModifier = Modifier.focusRequester(ContentFocus.req)
                    ) { openSettings(SettingsNav.API_KEYS) }
                    L.Screen.OFF -> EmptyState(
                        AIcon.Sparkle, L.OFF_TITLE, L.OFF_TEXT,
                        action = L.TURN_ON, actionModifier = Modifier.focusRequester(ContentFocus.req)
                    ) {
                        DiscoverStore.setFlag(ctx, DiscoverPrefsLogic.K_ON, true)
                        DiscoverGate.changed()
                    }
                    L.Screen.READY -> if (intro) DiscoverIntro(Modifier.focusRequester(ContentFocus.req)) { a ->
                        discoverAnswer(ctx, a)
                        if (DiscoverIntroLogic.opensSettings(a)) openSettings(SettingsNav.DISCOVER)
                        else if (!DiscoverIntroLogic.storedOn(a)) refocus++
                    } else DiscoverReady(settings, on, trailer, onPlay, onOpen)
                }
            }
        }
        Sidebar(tab, onTab, Modifier.align(SidebarPrefs.align()).graphicsLayer { alpha = if (trailerOpen) 0f else 1f }, sideFocus) { inSidebar = it }
        PageTrailerControls(trailer)
    }
}

/** T-275f, T-377: the guided flow (welcome, questions) and the results (ready state). */
@Composable
private fun DiscoverReady(settings: DiscoverPrefsLogic.Settings, on: Boolean, trailer: PageTrailer, onPlay: (Item) -> Unit, onOpen: (Item) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ses = DiscoverSession
    val job = remember { arrayOfNulls<Job>(1) }
    val gen = remember { IntArray(1) }

    // First open (or another profile): preselect the last choice, start on the welcome screen or, with the picker off, on the results
    if (ses.profile != Profiles.active || ses.choice == null) {
        ses.clear()
        ses.profile = Profiles.active
        ses.choice = S.initialChoice(DiscoverStore.lastChoice(ctx), if (settings.personal) DiscoverStore.profile(ctx).moods else emptyMap())
        ses.stage = S.startStage(settings.picker)
    }
    val choice = ses.choice ?: S.DEFAULT

    fun run(c: Choice, seed: Item? = null) {
        job[0]?.cancel()
        val my = ++gen[0]
        val history = if (settings.useHistory) History.ids.toList() else emptyList()
        val adultOff = Parental.adultOffHome
        val skip = HashSet(ses.skipIds) to HashSet(ses.skipKeys)
        val shown = Shown(HashSet(ses.shownIds), HashSet(ses.shownKeys), HashSet(ses.shownTitles))
        ses.busy = true
        ses.noSimilar = false
        ses.startedOver = false
        // T-377: the stage the request was started from; if the user moved on meanwhile ("Change choice"), stay there
        val from = ses.stage
        job[0] = scope.launch {
            try {
                var r = discoverCompute(ctx, on, settings, c, history, adultOff, skip.first, skip.second, shown, seed)
                // T-377: a new choice that finds only titles already shown starts the round again ("Not interested" stays out)
                if (r != null && seed == null && F.startOver(r.cards.size, shown.ids.size, moreLikeThis = false)) {
                    val again = discoverCompute(ctx, on, settings, c, history, adultOff, skip.first, skip.second, Shown.NONE, null)
                    if (again != null && again.cards.isNotEmpty()) { ses.forgetShown(); ses.startedOver = true; r = again }
                }
                if (r == null) { ses.noPool = true; ses.cards = emptyList() }
                else if (seed != null && r.cards.isEmpty()) ses.noSimilar = true
                else {
                    ses.noPool = false
                    ses.cards = r.cards; ses.ranked = r.ranked; ses.request = r.request; ses.taste = r.taste
                    ses.markShown(r.cards)
                    if (seed == null) {
                        DiscoverStore.countMood(ctx, on, c.mood.key)
                        DiscoverStore.setLastChoice(ctx, on, S.encodeChoice(c))
                    }
                    DiscoverStore.addHistory(ctx, on, r.cards.map { it.item.id })
                }
                ses.coverage = DiscoverPool.coverage?.let { (m, t) -> S.coveragePercent(m, t) }
                // T-405: on the results the cursor stays on the pressed button
                if (ses.stage == from) { ses.stage = Stage.RESULTS; if (V.movesToPlay(from)) ses.focusTick++ }
            } finally {
                // A newer request may already run: only the latest one ends the busy state
                if (gen[0] == my) ses.busy = false
            }
        }
    }

    // Opening the screen asks for the pool (built in the background while the user picks); nothing at app start
    LaunchedEffect(Unit) {
        if (!ses.started) {
            ses.started = true
            if (ses.stage == Stage.RESULTS && ses.cards.isEmpty()) run(choice)
            else launch { runCatching { DiscoverPool.get(ctx, on) } }
        }
    }
    // T-377: Back walks the flow backwards (results > last question > ... > first question > welcome); on the welcome
    // screen, and on the results with the picker off, Back leaves Discover (menu, then Home: T-614). A running request is dropped.
    val back = F.back(ses.stage, ses.step, settings.picker)
    BackHandler(enabled = back != null && !ses.showProfile) {
        back?.let { t ->
            job[0]?.cancel(); gen[0]++; ses.busy = false
            ses.forward = false; ses.stage = t.stage; ses.step = t.step; ses.focusTick++
        }
    }

    when (ses.stage) {
        Stage.WELCOME -> {
            val last = remember(ses.stage, Profiles.active) { S.decodeChoice(DiscoverStore.lastChoice(ctx)) }
            DiscoverWelcome(
                on, last,
                onStart = { ses.forward = true; ses.step = 0; ses.stage = Stage.PICKER },
                onLast = { c -> ses.choice = c; ses.cards = emptyList(); ses.stage = Stage.RESULTS; run(c) }
            )
            return
        }
        Stage.PICKER -> {
            DiscoverQuestion(choice, ses.step.coerceIn(0, S.STEPS - 1), ses.forward, ses.busy, ses.coverage) { c, done ->
                ses.choice = c
                if (done) run(c) else { ses.forward = true; ses.step = S.nextStep(ses.step) ?: ses.step }
            }
            return
        }
        Stage.RESULTS -> Unit
    }
    when {
        // T-275i: a new request keeps the cards on screen; the loading sign shows only when there is nothing yet
        ses.busy && ses.cards.isEmpty() -> LoadingCircle(dpx(46))
        ses.noPool -> EmptyState(AIcon.Sparkle, S.NO_POOL_TITLE, S.NO_POOL_TEXT)
        ses.cards.isEmpty() -> {
            val w = S.widen(choice)
            EmptyState(
                AIcon.Sparkle, S.NONE_TITLE, S.NONE_TEXT,
                // T-405: with nothing left to widen "Change choice" takes the cursor, so it does not drop into the sidebar
                action = w?.second ?: F.CHANGE.takeIf { settings.picker }, actionModifier = Modifier.focusRequester(ContentFocus.req)
            ) {
                if (w != null) { ses.choice = w.first; run(w.first) }
                else { ses.forward = false; ses.step = 0; ses.stage = Stage.PICKER }
            }
            LaunchedEffect(ses.focusTick) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) } }
        }
        else -> DiscoverResults(settings, on, trailer, onPlay, onOpen, onMore = { seed -> run(choice, seed) }, onWiden = { c -> ses.choice = c; run(c) })
    }
}

/**
 * T-377: the results, centred. The focused title over its picture (title, meta line, description, the explanation), one
 * status line, the actions Play, Trailer (in the app, when TMDB knows one), More like this, Not interested, My list, Next,
 * and the row "Passende Titel" with the other titles. The title shown large is not in the row (T-405); a chosen poster swaps
 * places with it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverResults(
    settings: DiscoverPrefsLogic.Settings, on: Boolean, trailer: PageTrailer,
    onPlay: (Item) -> Unit, onOpen: (Item) -> Unit, onMore: (Item) -> Unit, onWiden: (Choice) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ses = DiscoverSession
    val cards = ses.cards
    val card = cards.first()
    LaunchedEffect(ses.focusTick) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) } }
    // Another title is shown, or the results are left: the asked trailer ends
    LaunchedEffect(card.item.id) { trailer.keepOnly(card.item.id) }
    DisposableEffect(Unit) { onDispose { trailer.stop() } }
    val found = ses.trailers[card.item.id]
    var last by remember { mutableStateOf<V.Trailer?>(null) }
    SideEffect { if (found != null) last = found }
    var noTrailer by remember(card.item.id) { mutableStateOf(false) }
    // T-405: the titles on screen and the one "Next" would bring are asked one after the other, so the button is ready
    LaunchedEffect(cards.map { it.item.id }) {
        for (c in cards) askTrailer(ctx, c.item)
        val skip = HashSet(ses.skipIds).apply { addAll(ses.shownIds) }
        discoverNext(ses.ranked, ses.cards.map { it.scored }, 0, skip, HashSet(ses.shownTitles))?.let { askTrailer(ctx, it.first) }
    }
    val nextFocus = remember { FocusRequester() }

    /** "Next" and thumbs down: the focused card makes room for the next title of the ranking (off the main thread). */
    fun replace(drop: DiscoverCard) {
        ses.skipIds += drop.item.id
        ses.skipKeys += drop.scored.candidate.tmdbKey
        val ranked = ses.ranked
        val shown = ses.cards.map { it.scored }
        val at = ses.cards.indexOf(drop)
        // T-377: never a title shown before in this visit (by id or by title), only titles not seen yet
        val skip = HashSet(ses.skipIds).apply { addAll(ses.shownIds) }
        val titles = HashSet(ses.shownTitles)
        scope.launch {
            val next = discoverNext(ranked, shown, at, skip, titles)
            val i = ses.cards.indexOf(drop)
            if (i < 0) return@launch
            val newCard = next?.let { (item, s) ->
                DiscoverCard(item, s, ses.request?.let { r -> DiscoverLogic.reason(s, r, ses.taste) } ?: Reason.FITS_MOOD)
            }
            ses.cards = S.replaceAt(ses.cards, i, newCard)
            newCard?.let { ses.markShown(listOf(it)); DiscoverStore.addHistory(ctx, on, listOf(it.item.id)) }
        }
    }
    fun signal(c: DiscoverCard) = DiscoverPrefsLogic.Signal(c.scored.candidate.tmdbKey, c.scored.candidate.genreIds)

    // Fewer than five: show what there is plus one button that widens the choice
    val widen = ses.choice?.let { S.widen(it) }?.takeIf { cards.size < DiscoverLogic.RESULTS }
    var widenFocused by remember { mutableStateOf(false) }
    LaunchedEffect(widen != null) {
        if (V.leftWithoutCursor(widen != null, widenFocused)) {
            widenFocused = false
            focusSoon(300) { runCatching { nextFocus.requestFocus() }.getOrDefault(false) }
        }
    }

    // T-405: on a phone the keys wrap and the row no longer fits under them: the results scroll there
    val scroll = if (isTouch()) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(Modifier.fillMaxSize().then(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        // Fixed height, text at its bottom: moving along the posters never moves the buttons
        Box(Modifier.fillMaxWidth().height(dpx(F.HERO_HEIGHT)), contentAlignment = Alignment.BottomCenter) {
            DiscoverHero(card, settings.explain)
        }
        Box(Modifier.height(dpx(F.STATUS_HEIGHT)).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val line = when {
                ses.noSimilar -> S.NO_SIMILAR
                ses.startedOver -> F.STARTED_OVER
                noTrailer -> V.NO_TRAILER
                else -> null
            }
            if (line != null) Text(line, color = Tok.TextMid, fontSize = DS.TextHint, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else if (ses.busy || trailer.loading) LoadingCircle(dpx(26))
        }
        // T-739: two rows of keys. On top the rating (thumbs up, thumbs down), large and with text; below what to do with the
        // title. One group: only the key with the cursor looks filled; Play stays the one accent key
        KeyGroup { group ->
            Column(group.widthIn(max = dpx(1440)), horizontalAlignment = Alignment.CenterHorizontally) {
                @Composable
                fun keys(gap: Int, content: @Composable () -> Unit) = FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(dpx(gap), Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(dpx(12))
                ) { content() }
                keys(20) {
                    HeroButton(S.LIKE, AIcon.ThumbUp, false, Modifier.widthIn(min = dpx(F.RATE_WIDTH)), F.RATE_HEIGHT, showText = true) {
                        DiscoverStore.like(ctx, on, signal(card))
                        onMore(card.item)
                    }
                    HeroButton(S.DISLIKE, AIcon.ThumbDown, false, Modifier.widthIn(min = dpx(F.RATE_WIDTH)), F.RATE_HEIGHT, showText = true) {
                        DiscoverStore.dislike(ctx, on, signal(card))
                        replace(card)
                    }
                }
                // On TV the space for the names of the keys above already separates the rows
                if (isTouch()) Spacer(Modifier.height(dpx(12)))
                keys(14) {
                    HeroButton(S.PLAY, AIcon.Play, true, Modifier.focusRequester(ContentFocus.req), 50) { onPlay(card.item) }
                    HeroButton("Mehr Infos", AIcon.Info, false, Modifier, 50) { onOpen(card.item) }
                    // T-405: always there, muted without a trailer, so nothing moves when the title changes
                    val muted = V.dimmed(found, last)
                    HeroButton(F.TRAILER, AIcon.Film, false, Modifier.focusRequester(trailer.button).graphicsLayer { alpha = if (muted) 0.45f else 1f }, 50, title = true) {
                        val item = card.item
                        when (V.press(found)) {
                            V.Press.PLAY -> found?.key?.let { key -> trailer.ask(PageTrailer.Ask(item.id, key, item.title, found.lang) { onPlay(item) }) }
                            V.Press.TELL_NONE -> noTrailer = true
                            V.Press.WAIT -> {}
                        }
                    }
                    val inList = Library.isWatch(card.item.id)
                    HeroButton(if (inList) S.IN_LIST else S.MY_LIST, if (inList) AIcon.Check else AIcon.Plus, false, Modifier, 50, title = true, on = inList) {
                        Library.toggleWatch(ctx, card.item.id)
                        if (!inList) DiscoverStore.like(ctx, on, signal(card))
                    }
                    HeroButton(S.NEXT, AIcon.Right, false, Modifier.focusRequester(nextFocus), 50) { replace(card) }
                }
            }
        }
        Spacer(Modifier.height(dpx(if (isTouch()) 20 else 14)))   // on TV the line for the names of the keys is part of the space
        // T-405: the other titles; with only one title left the row and its heading are gone
        val row = V.row(cards)
        if (row.isNotEmpty()) Text(V.ROW_TITLE, color = Tok.TextHi, fontSize = spx(21), fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.padding(bottom = dpx(10)))
        if (row.isNotEmpty() || widen != null) Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dpx(24), Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
        ) {
            // By place, not by title: choosing a poster swaps it with the title above and the cursor stays
            row.forEachIndexed { i, c ->
                PosterCard(c.item, onClick = { ses.cards = V.pick(ses.cards, i) }, modifier = Modifier.width(dpx(F.POSTER_WIDTH)), smallKind = true)
            }
            widen?.let { w ->
                HeroButton(w.second, AIcon.Plus, false, Modifier.onFocusChanged {
                    // Losing the cursor because the button goes away does not count: it then moves to the neighbour
                    val stays = !ses.busy && ses.cards.size < DiscoverLogic.RESULTS && ses.choice?.let { c -> S.widen(c) } != null
                    if (it.isFocused) widenFocused = true else if (stays) widenFocused = false
                }, 50, showText = true) {
                    if (!ses.busy) onWiden(w.first)
                }
            }
        }
        // Nothing under the actions: the title stands in the middle instead of leaving the upper half empty
        if (row.isEmpty() && widen == null) Spacer(Modifier.weight(1f))
    }
}

/** T-405: asks TMDB once for the trailer of [item] (the answer is cached on the device like on the detail page). */
private suspend fun askTrailer(ctx: android.content.Context, item: Item) {
    val ses = DiscoverSession
    if (!V.needsLookup(ses.trailers[item.id])) return
    val m = runCatching { MetaRepo.extended(ctx, item) }.getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it else null }
    ses.trailers[item.id] = V.Trailer(m?.trailerKey?.takeIf { TrailerLogic.validKey(it) }, m?.trailerLang, m?.extended == true)
}

/**
 * T-377: the shown title, centred: title (one line, long titles smaller, as the Home banner), meta line, up to two lines
 * of description and, with "Show explanations" on, the explanation behind a small accent sparkle. Crossfades when the
 * title changes (instant with reduced motion).
 */
@Composable
private fun DiscoverHero(card: DiscoverCard, explain: Boolean) {
    Crossfade(card, animationSpec = tween(if (Look.motion == 0) 0 else 320), label = "discoverHero") { c ->
        val item = c.item
        val m = rememberFullMeta(item, rememberMeta(item))
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            val tsz = BillboardLogic.titleSp(item.title.length, false)
            Text(
                raw = true, text = item.title, color = Tok.TextHi, fontSize = spx(tsz), lineHeight = spx(BillboardLogic.titleLineSp(tsz, false)),
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = dpx(1300))
            )
            HeroMetaLine(item, m)
            m?.overview?.takeIf { it.isNotBlank() }?.let {
                Text(
                    raw = true, text = TitleText.short(it, F.DESC_CHARS), color = Tok.TextMid, fontSize = spx(20), lineHeight = spx(29),
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = dpx(960))
                )
            }
            if (explain) Row(horizontalArrangement = Arrangement.spacedBy(dpx(8)), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(AIcon.Sparkle, AccentMark, size = dpx(18))
                Text(DiscoverSettingsLogic.reasonText(c.reason), color = Accent2, fontSize = spx(18), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** T-377: titles already shown in this visit; a request leaves them out ([discoverCompute]). */
private class Shown(val ids: Set<String>, val keys: Set<String>, val titles: Set<String>) {
    companion object {
        val NONE = Shown(emptySet(), emptySet(), emptySet())
    }
}

/** One computed request: the five cards, the whole ranking (for "Next"), the request and the taste (for explanations). */
private class DiscoverResult(val cards: List<DiscoverCard>, val ranked: List<Scored>, val request: DiscoverLogic.Request, val taste: DiscoverLogic.Taste)

/**
 * T-275f: one request, off the main thread and cancellable. Null when no pool exists (Discover off, no key, no playlist,
 * memory tight). [seed] = "More like this": only the TMDB "similar" titles of [seed] that are in the playlist.
 */
private suspend fun discoverCompute(
    ctx: android.content.Context, on: Boolean, s: DiscoverPrefsLogic.Settings, choice: Choice,
    history: List<String>, adultOff: Boolean, skipIds: Set<String>, skipKeys: Set<String>, shown: Shown, seed: Item?
): DiscoverResult? {
    val pool = DiscoverPool.get(ctx, on) ?: return null
    if (pool.isEmpty()) return null
    return withContext(Dispatchers.Default) {
        val keys = PrivateCats.keys
        val par = PrivateCats.parental
        val marked = pool.map { c -> if (!c.restricted && S.restricted(c.isTv, c.group, c.title, keys, par)) c.copy(restricted = true) else c }
        val profile = if (s.personal) DiscoverStore.profile(ctx) else DiscoverPrefsLogic.Profile()
        val byId = marked.associateBy { it.itemId }
        val watched = if (s.useHistory) history.mapNotNull { byId[it]?.genreIds } else emptyList()
        var cand = marked
        val similar: Set<String>
        // T-377: titles already shown in this visit are left out like the dropped ones
        val sessionIds = HashSet(skipIds).apply { addAll(shown.ids) }
        val sessionKeys = HashSet(skipKeys).apply { addAll(shown.keys) }
        if (seed != null) {
            // T-275i: when TMDB has no "similar" titles for the seed, titles of the same kind that share a genre
            val fromTmdb = withTimeoutOrNull(SIMILAR_TIMEOUT_MS) { similarIds(ctx, seed, marked) } ?: emptySet()
            similar = fromTmdb.ifEmpty { marked.firstOrNull { it.itemId == seed.id }?.let { S.genreNeighbours(it, marked) } ?: emptySet() }
            if (similar.isEmpty()) return@withContext DiscoverResult(emptyList(), emptyList(), DiscoverLogic.Request(choice.mood, choice.time, choice.type), DiscoverLogic.Taste())
            cand = marked.filter { it.itemId in similar }
            sessionIds += seed.id
        } else {
            similar = if (!s.personal) emptySet() else withTimeoutOrNull(SIMILAR_TIMEOUT_MS) {
                val out = HashSet<String>()
                for (sig in profile.liked.take(S.SIMILAR_SOURCES)) {
                    val src = marked.firstOrNull { it.tmdbKey == sig.tmdbKey } ?: continue
                    val item = DiscoverPool.items(listOf(src.itemId)).firstOrNull() ?: continue
                    out += similarIds(ctx, item, marked)
                }
                out
            } ?: emptySet()
        }
        val taste = S.taste(s.personal, profile, watched, similar)
        val ex = S.exclusions(history, s.useHistory, profile.disliked.map { it.tmdbKey }, s.personal, sessionIds, sessionKeys, adultOff)
        // A genre filter applies to the browse request only; "More like this" keeps to the seed's neighbours
        val req = DiscoverLogic.Request(choice.mood, choice.time, choice.type, seed = System.nanoTime(), genre = if (seed == null) choice.genre else null)
        // T-377: one title per name (two language versions with different TMDB matches) and none already shown by name
        var ranked = F.distinctTitles(DiscoverLogic.rank(cand, req, taste, ex), shown.titles)
        // Runtime top-up (plan section 3.3): only when the time matters, at most 30 cached detail requests
        if (choice.time != DiscoverLogic.TimeSlot.ANY) {
            val rt = DiscoverPool.topUp(ctx, on, ranked.take(DiscoverPoolLogic.TOP_UP_MAX).map { it.candidate })
            if (rt.isNotEmpty()) ranked = F.distinctTitles(DiscoverLogic.rank(DiscoverPoolLogic.withRuntimes(cand, rt), req, taste, ex), shown.titles)
        }
        // A few spare picks: a title the playlist no longer has is skipped
        val picks = DiscoverLogic.diverse(ranked, DiscoverLogic.RESULTS * 2)
        val items = DiscoverPool.items(picks.map { it.candidate.itemId }).associateBy { it.id }
        val cards = picks.mapNotNull { p -> items[p.candidate.itemId]?.let { DiscoverCard(it, p, DiscoverLogic.reason(p, req, taste)) } }.take(DiscoverLogic.RESULTS)
        DiscoverResult(cards, ranked, req, taste)
    }
}

private const val SIMILAR_TIMEOUT_MS = 6_000L

/**
 * Item ids of the pool that are TMDB "similar" titles of [item] in the playlist: the same way as "Because you watched"
 * (`CreditsRepo.credits(...).similar` matched by [DbMatch] in the database mode, else [LibMatch]). A matched title in another
 * language version counts through its TMDB key.
 */
private suspend fun similarIds(ctx: android.content.Context, item: Item, pool: List<DiscoverLogic.Candidate>): Set<String> {
    val m = MetaRepo.cached(item) ?: MetaRepo.extended(ctx, item) ?: return emptySet()
    if (m.tmdbId <= 0) return emptySet()
    val c = CreditsRepo.credits(ctx, m) ?: return emptySet()
    val hits = withContext(BgWork.io) { DbMatch.matches(c.similar, 40) ?: LibMatch.matches(PlaylistStore.channels, c.similar, 40) }
    val ids = hits.filter { it.kind != Kind.LIVE }.mapTo(HashSet()) { it.id }
    // The pool keeps one language version per title, so a title matched in another language counts through its TMDB key
    val keys = c.similar.mapTo(HashSet()) { DiscoverLogic.tmdbKey(it.tmdbId, it.isTv) }
    val own = DiscoverLogic.tmdbKey(m.tmdbId, m.isTv)
    return pool.filter { it.itemId != item.id && it.tmdbKey != own && (it.itemId in ids || it.tmdbKey in keys) }.mapTo(HashSet()) { it.itemId }
}

/**
 * The next card for "Next" / "Not interested": the replacement from the ranking whose playlist title still exists.
 * T-377: [skip] holds the dropped titles and every title shown in this visit; [titles] their title keys, so a title is not
 * shown twice under another language version either. [ranked] is the ranking of the session, where no title is twice.
 */
private suspend fun discoverNext(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>, titles: Set<String>): Pair<Item, Scored>? =
    withContext(Dispatchers.Default) {
        val tried = HashSet(skip)
        repeat(10) {
            val s = S.replacement(ranked, cards, index, tried) { F.notShown(it, titles) } ?: return@withContext null
            DiscoverPool.items(listOf(s.candidate.itemId)).firstOrNull()?.let { return@withContext it to s }
            tried += s.candidate.itemId
        }
        null
    }

/** T-275i: "My profile": liked and disliked titles with "Undo" per title, titles watched, points by genre, moods picked. */
@Composable
private fun DiscoverProfile(ctx: android.content.Context, on: Boolean) {
    val ses = DiscoverSession
    BackHandler { ses.showProfile = false }
    val p = remember(DiscoverGate.version, Profiles.active) { DiscoverStore.profile(ctx) }
    val genres = remember(p) { S.genreRows(DiscoverLogic.genreAffinity(p.liked.map { it.genreIds }, p.disliked.map { it.genreIds })) }
    val moods = remember(p) { S.moodRows(p.moods) }
    // No title name is stored: names come from the candidate pool; a title no longer there shows its key
    val names by produceState(emptyMap<String, Pair<String, String>>(), p) {
        val keys = (p.liked + p.disliked).mapTo(HashSet()) { it.tmdbKey }
        val hits = (DiscoverPool.get(ctx, on) ?: emptyList()).filter { it.tmdbKey in keys }
        val items = withContext(BgWork.io) { DiscoverPool.items(hits.map { it.itemId }) }.associateBy { it.id }
        value = hits.mapNotNull { c -> items[c.itemId]?.let { c.tmdbKey to (c.itemId to it.title) } }.toMap()
    }
    fun undo(key: String) {
        DiscoverStore.undo(ctx, on, key)
        ses.skipKeys.remove(key)
        names[key]?.let { ses.skipIds.remove(it.first) }
        DiscoverGate.changed()
    }
    // T-377: a centred column like the rest of the screen
    LazyColumn(Modifier.fillMaxHeight().widthIn(max = dpx(1000)), verticalArrangement = Arrangement.spacedBy(dpx(8))) {
        item { Text(raw = true, text = Lang.tr(V.PROFILE_KEY), color = Tok.TextHi, fontSize = spx(26), fontWeight = FontWeight.ExtraBold) }
        item { Text(raw = true, text = Lang.tr(S.PROFILE_LIKED) + ": ${p.liked.size}", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
        if (p.liked.isEmpty()) item { Text(Lang.tr(S.PROFILE_EMPTY), color = Tok.TextLow, fontSize = DS.TextHint) }
        items(p.liked, key = { "l" + it.tmdbKey }) { sig ->
            ProfileRow(names[sig.tmdbKey]?.second ?: sig.tmdbKey) { undo(sig.tmdbKey) }
        }
        item { Text(raw = true, text = Lang.tr(S.DISLIKE) + ": ${p.disliked.size}", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
        if (p.disliked.isEmpty()) item { Text(Lang.tr(S.PROFILE_EMPTY), color = Tok.TextLow, fontSize = DS.TextHint) }
        items(p.disliked, key = { "d" + it.tmdbKey }) { sig ->
            ProfileRow(names[sig.tmdbKey]?.second ?: sig.tmdbKey) { undo(sig.tmdbKey) }
        }
        if (p.liked.size >= DiscoverPrefsLogic.SIGNALS_MAX || p.disliked.size >= DiscoverPrefsLogic.SIGNALS_MAX) item {
            Text(raw = true, text = Lang.tr(S.PROFILE_LIMIT) + " ${DiscoverPrefsLogic.SIGNALS_MAX}", color = Tok.TextLow, fontSize = DS.TextHint)
        }
        item { Text(raw = true, text = Lang.tr(S.PROFILE_HISTORY) + ": ${p.history.size}", color = Tok.TextMid, fontSize = DS.TextHint) }
        item { Spacer(Modifier.size(dpx(10))) }
        item { Text(raw = true, text = Lang.tr(S.PROFILE_GENRES), color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
        items(genres) { (name, pts) -> Text(raw = true, text = Lang.tr(name) + ":  " + (if (pts > 0) "+" else "") + "$pts", color = Tok.TextMid, fontSize = DS.TextHint) }
        item { Spacer(Modifier.size(dpx(10))) }
        item { Text(raw = true, text = Lang.tr(S.PROFILE_MOODS), color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
        items(moods) { (name, n) -> Text(raw = true, text = Lang.tr(name) + ": $n", color = Tok.TextMid, fontSize = DS.TextHint) }
    }
}

/** T-275i: one title of the profile with its "Undo" pill (focusable, so the D-pad reaches every row). */
@Composable
private fun ProfileRow(title: String, onUndo: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))) {
        Box(Modifier.weight(1f)) {
            Text(raw = true, text = title, color = Tok.TextMid, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SmallPill(S.UNDO) { onUndo() }
    }
}
