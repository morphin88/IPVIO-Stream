package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ipvio.stream.DiscoverLogic.Reason
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverScreenLogic.Choice
import com.ipvio.stream.DiscoverScreenLogic.Stage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.ipvio.stream.DiscoverMenuLogic as L
import com.ipvio.stream.DiscoverScreenLogic as S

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
    var stage by mutableStateOf(Stage.PICKER)
    var step by mutableIntStateOf(0)
    var cards by mutableStateOf<List<DiscoverCard>>(emptyList())
    var index by mutableIntStateOf(0)
    var busy by mutableStateOf(false)
    /** The last request found no pool (no TMDB data yet). */
    var noPool by mutableStateOf(false)
    /** "More like this" found nothing. */
    var noSimilar by mutableStateOf(false)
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

    fun clear() {
        showProfile = false; profile = -1; choice = null; stage = Stage.PICKER; step = 0; cards = emptyList(); index = 0; busy = false
        noPool = false; noSimilar = false; coverage = null; started = false
        ranked = emptyList(); request = null; taste = DiscoverLogic.Taste(); skipIds.clear(); skipKeys.clear()
    }
}

/**
 * The Discover screen (menu area [MenuLogic.DISCOVER]). T-275e: header with the name, the subtitle and a "Settings" pill
 * (Settings > Discover); states ([L.screen]) no TMDB key, Discover off, ready. T-275f: the ready state is the picker (mood,
 * time, type as steps 1 — 2 — 3) and the results (billboard of the focused title with its explanation, the actions Play,
 * More like this, Not interested, My list, Next, and five poster cards). T-275g: without a stored choice the ready state is
 * the first-run intro ([DiscoverIntro]) until the user answers. Everything is computed off the main thread
 * ([DiscoverPool], `Dispatchers.Default`) and only while this screen is open; leaving the area frees the pool.
 *
 * [onPlay]: a movie starts, a series opens its detail page (as "Play" on Home). [onOpen]: a card opens the detail page.
 */
@Composable
fun DiscoverScreen(tab: Int, onTab: (Int) -> Unit, onPlay: (Item) -> Unit, onOpen: (Item) -> Unit) {
    val ctx = LocalContext.current
    val sideFocus = remember { FocusRequester() }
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
    val showResults = state == L.Screen.READY && !intro && ses.stage == Stage.RESULTS
    // T-275g: after "Skip for now" the intro's pills are gone; the focus moves to "Turn on" of the off state
    var refocus by remember { mutableIntStateOf(0) }
    LaunchedEffect(refocus) { if (refocus > 0) focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.isSuccess } }
    val focused = if (showResults) ses.cards.getOrNull(ses.index) else null

    // The sidebar padding goes on the content only (as on the Downloads tab)
    Box(Modifier.fillMaxSize()) {
        // T-275f (DESIGN.md 4.6): the focused result fills the background like the Home billboard, with the reading shade
        if (focused != null) BillboardBackdrop(focused.item, Modifier.fillMaxSize(), readShade = true)
        Column(
            Modifier.fillMaxSize().sidebarPad().padding(start = 48.dp, end = DS.PageX, top = 28.dp).returnLevel(),
            verticalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    // "Discover" is a name and is not translated (as the settings tile)
                    Text("Discover", color = Tok.TextHi, fontSize = spx(36), fontWeight = FontWeight.ExtraBold)
                    val c = ses.choice
                    if (showResults && c != null) Text(
                        raw = true, color = Tok.TextLow, fontSize = spx(19), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        text = listOf(S.moodText(c.mood), S.timeText(c.time), S.typeText(c.type)).joinToString("  ·  ") { Lang.tr(it) } +
                            (ses.coverage?.takeIf { S.lowCoverage(it) }?.let { "  ·  " + Lang.tr(S.COVERAGE_LABEL) + ": $it %" } ?: "")
                    ) else Text(DiscoverSettingsLogic.TILE_SUB, color = Tok.TextLow, fontSize = spx(19))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
                    if (state == L.Screen.READY && !intro) SmallPill(S.PROFILE_BUTTON, icon = AIcon.Star) { ses.showProfile = !ses.showProfile }
                    SmallPill(L.SETTINGS, icon = AIcon.Gear) { openSettings(SettingsNav.DISCOVER) }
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
                    } else DiscoverReady(settings, on, onPlay, onOpen)
                }
            }
        }
        Sidebar(tab, onTab, Modifier.align(SidebarPrefs.align()), sideFocus) { }
    }
}

/** T-275f: picker and results (ready state). */
@Composable
private fun DiscoverReady(settings: DiscoverPrefsLogic.Settings, on: Boolean, onPlay: (Item) -> Unit, onOpen: (Item) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ses = DiscoverSession
    val job = remember { arrayOfNulls<Job>(1) }
    val gen = remember { IntArray(1) }

    // First open (or another profile): preselect the last choice, start on the picker or, with the picker off, on the results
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
        ses.busy = true
        ses.noSimilar = false
        job[0] = scope.launch {
            try {
                val r = discoverCompute(ctx, on, settings, c, history, adultOff, skip.first, skip.second, seed)
                if (r == null) { ses.noPool = true; ses.cards = emptyList() }
                else if (seed != null && r.cards.isEmpty()) ses.noSimilar = true
                else {
                    ses.noPool = false
                    ses.cards = r.cards; ses.ranked = r.ranked; ses.request = r.request; ses.taste = r.taste; ses.index = 0
                    if (seed == null) {
                        DiscoverStore.countMood(ctx, on, c.mood.key)
                        DiscoverStore.setLastChoice(ctx, on, S.encodeChoice(c))
                    }
                    DiscoverStore.addHistory(ctx, on, r.cards.map { it.item.id })
                }
                ses.coverage = DiscoverPool.coverage?.let { (m, t) -> S.coveragePercent(m, t) }
                ses.stage = Stage.RESULTS
                ses.focusTick++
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
    BackHandler(enabled = S.backToPicker(ses.stage, settings.picker) && !ses.busy) {
        ses.stage = Stage.PICKER; ses.step = 0; ses.focusTick++
    }

    if (ses.stage == Stage.PICKER) {
        DiscoverPicker(choice, ses.busy) { c, done -> ses.choice = c; if (done) run(c) }
        return
    }
    when {
        // T-275i: a new request keeps the cards on screen; the spinner shows only when there is nothing yet
        ses.busy && ses.cards.isEmpty() -> Spinner(Accent2, Modifier.size(dpx(46)))
        ses.noPool -> EmptyState(AIcon.Sparkle, S.NO_POOL_TITLE, S.NO_POOL_TEXT)
        ses.cards.isEmpty() -> {
            val w = S.widen(choice)
            EmptyState(
                AIcon.Sparkle, S.NONE_TITLE, S.NONE_TEXT,
                action = w?.second, actionModifier = Modifier.focusRequester(ContentFocus.req)
            ) { w?.let { ses.choice = it.first; run(it.first) } }
            LaunchedEffect(ses.focusTick) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.isSuccess } }
        }
        else -> DiscoverResults(settings, on, onPlay, onOpen, onMore = { seed -> run(choice, seed) }, onWiden = { c -> ses.choice = c; run(c) })
    }
}

/** Picker: three rows of pills (steps 1 — 2 — 3). OK marks a pill and moves to the next row; after the last row [onChoice] gets done = true. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverPicker(choice: Choice, busy: Boolean, onChoice: (Choice, Boolean) -> Unit) {
    val ses = DiscoverSession
    val rows = remember { List(S.STEPS) { if (it == 0) ContentFocus.req else FocusRequester() } }
    LaunchedEffect(ses.step, ses.focusTick) { focusSoon(300) { runCatching { rows[ses.step].requestFocus() }.isSuccess } }

    @Composable
    fun <T> stepRow(step: Int, values: List<T>, selected: T, label: (T) -> String, more: Boolean = false, onMore: () -> Unit = {}, pick: (T) -> Choice) {
        Column(verticalArrangement = Arrangement.spacedBy(dpx(10))) {
            Step(step + 1, S.STEP_TITLES[step])
            FlowRow(
                Modifier.padding(start = 40.dp).onFocusChanged { if (it.hasFocus && ses.step != step) ses.step = step },
                horizontalArrangement = Arrangement.spacedBy(dpx(12)), verticalArrangement = Arrangement.spacedBy(dpx(10))
            ) {
                for (v in values) {
                    val sel = v == selected
                    ModeTab(label(v), sel, (if (sel) Modifier.focusRequester(rows[step]) else Modifier).widthIn(min = dpx(150))) {
                        val next = S.nextStep(step)
                        onChoice(pick(v), next == null)
                        if (next != null) ses.step = next
                    }
                }
                if (more) ModeTab(S.MORE_SHOW, false, Modifier.widthIn(min = dpx(150))) { onMore() }
            }
        }
    }

    var lastTop by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxSize()
            // DESIGN.md 4.3 Steps: the numbers are joined by a thin line (as on "Add playlist"), from step 1 to step 3
            .drawBehind { drawLine(DS.GlassLine, androidx.compose.ui.geometry.Offset(14.dp.toPx(), 14.dp.toPx()), androidx.compose.ui.geometry.Offset(14.dp.toPx(), (lastTop + 14.dp.toPx()).coerceAtLeast(14.dp.toPx())), 1.dp.toPx()) },
        verticalArrangement = Arrangement.spacedBy(dpx(22))
    ) {
        var genresAll by remember { mutableStateOf(false) }
        val genreRow = S.genreRow(genresAll, choice.genre)
        stepRow(0, genreRow.first, choice.genre, S::genreText, more = genreRow.second, onMore = { genresAll = true; ses.focusTick++ }) { choice.copy(genre = it) }
        stepRow(1, DiscoverLogic.Mood.values().toList(), choice.mood, S::moodText) { choice.copy(mood = it) }
        stepRow(2, DiscoverLogic.TimeSlot.values().toList(), choice.time, S::timeText) { choice.copy(time = it) }
        Box(Modifier.onGloballyPositioned { lastTop = it.positionInParent().y }) {
            stepRow(3, DiscoverLogic.ContentType.values().toList(), choice.type, S::typeText) { choice.copy(type = it) }
        }
        Row(Modifier.padding(start = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(16))) {
            // DESIGN.md 4.5: loading = spinner only, in accent; the picker stays usable
            if (busy) Spinner(Accent2, Modifier.size(dpx(36)))
            ses.coverage?.takeIf { S.lowCoverage(it) }?.let { Notice(S.COVERAGE_LABEL, it, S.COVERAGE_LOW) }
        }
    }
}

/** DESIGN.md 4.3 Notice: accent stripe on the left, no surface (as on "Add playlist"). */
@Composable
private fun Notice(title: String?, percent: Int?, text: String) {
    Column(
        Modifier.widthIn(max = dpx(900)).clip(RoundedCornerShape(DS.RadiusCard))
            .drawBehind { drawRect(AccentMark, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }
            .padding(start = 14.dp, top = 6.dp, end = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (title != null) Text(raw = true, text = Lang.tr(title) + (percent?.let { ": $it %" } ?: ""), color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold)
        Text(text, color = Tok.TextMid, fontSize = DS.TextHint, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Results: billboard info of the focused card, its explanation, the five actions and the row of cards. */
@Composable
private fun DiscoverResults(
    settings: DiscoverPrefsLogic.Settings, on: Boolean,
    onPlay: (Item) -> Unit, onOpen: (Item) -> Unit, onMore: (Item) -> Unit, onWiden: (Choice) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ses = DiscoverSession
    val cards = ses.cards
    val card = cards.getOrNull(ses.index) ?: cards.first()
    LaunchedEffect(ses.focusTick) { focusSoon(300) { runCatching { ContentFocus.req.requestFocus() }.isSuccess } }

    /** "Next" and "Not interested": the focused card makes room for the next title of the ranking (off the main thread). */
    fun replace(drop: DiscoverCard) {
        ses.skipIds += drop.item.id
        ses.skipKeys += drop.scored.candidate.tmdbKey
        val ranked = ses.ranked
        val shown = ses.cards.map { it.scored }
        val at = ses.cards.indexOf(drop)
        val skip = HashSet(ses.skipIds)
        scope.launch {
            val next = discoverNext(ranked, shown, at, skip)
            val i = ses.cards.indexOf(drop)
            if (i < 0) return@launch
            val newCard = next?.let { (item, s) ->
                DiscoverCard(item, s, ses.request?.let { r -> DiscoverLogic.reason(s, r, ses.taste) } ?: Reason.FITS_MOOD)
            }
            ses.cards = S.replaceAt(ses.cards, i, newCard)
            ses.index = S.focusAfterRemove(i, ses.cards.size)
            newCard?.let { DiscoverStore.addHistory(ctx, on, listOf(it.item.id)) }
        }
    }
    fun signal(c: DiscoverCard) = DiscoverPrefsLogic.Signal(c.scored.candidate.tmdbKey, c.scored.candidate.genreIds)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(dpx(16))) {
        BillboardInfo(card.item)
        // DESIGN.md 4.3 Notice with the explanation ("Show explanations")
        if (settings.explain) Notice(null, null, DiscoverSettingsLogic.reasonText(card.reason))
        if (ses.noSimilar) Text(S.NO_SIMILAR, color = Tok.TextLow, fontSize = DS.TextHint)
        Row(horizontalArrangement = Arrangement.spacedBy(dpx(14)), verticalAlignment = Alignment.CenterVertically) {
            PillButton(S.PLAY, Modifier.focusRequester(ContentFocus.req), icon = AIcon.Play) { onPlay(card.item) }
            SmallPill(S.MORE, icon = AIcon.Sparkle) {
                DiscoverStore.like(ctx, on, signal(card))
                onMore(card.item)
            }
            SmallPill(S.NOT_INTERESTED, icon = AIcon.EyeOff) {
                DiscoverStore.dislike(ctx, on, signal(card))
                replace(card)
            }
            val inList = Library.isWatch(card.item.id)
            SmallPill(if (inList) S.IN_LIST else S.MY_LIST, icon = if (inList) AIcon.Check else AIcon.Plus) {
                Library.toggleWatch(ctx, card.item.id)
                if (!inList) DiscoverStore.like(ctx, on, signal(card))
            }
            SmallPill(S.NEXT, icon = AIcon.Right) { replace(card) }
        }
        Text(S.ACTION_HINT, color = Tok.TextMid, fontSize = DS.TextHint)
        Spacer(Modifier.weight(1f))
        Text(S.SUGGESTIONS, color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(dpx(18)), verticalAlignment = Alignment.CenterVertically) {
            cards.forEachIndexed { i, c ->
                androidx.compose.runtime.key(c.item.id) {
                    PosterCard(c.item, onClick = { onOpen(c.item) }, modifier = Modifier.width(dpx(150)), onFocus = { ses.index = i })
                }
            }
            // Fewer than five: show what there is plus one pill that widens the choice
            val c = ses.choice
            val w = c?.let { S.widen(it) }
            if (cards.size < DiscoverLogic.RESULTS && w != null && !ses.busy) {
                SmallPill(w.second, icon = AIcon.Plus) { onWiden(w.first) }
            }
        }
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
    history: List<String>, adultOff: Boolean, skipIds: Set<String>, skipKeys: Set<String>, seed: Item?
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
        val sessionIds = HashSet(skipIds)
        val sessionKeys = HashSet(skipKeys)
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
        var ranked = DiscoverLogic.rank(cand, req, taste, ex)
        // Runtime top-up (plan section 3.3): only when the time matters, at most 30 cached detail requests
        if (choice.time != DiscoverLogic.TimeSlot.ANY) {
            val rt = DiscoverPool.topUp(ctx, on, ranked.take(DiscoverPoolLogic.TOP_UP_MAX).map { it.candidate })
            if (rt.isNotEmpty()) ranked = DiscoverLogic.rank(DiscoverPoolLogic.withRuntimes(cand, rt), req, taste, ex)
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

/** The next card for "Next" / "Not interested": the replacement from the ranking whose playlist title still exists. */
private suspend fun discoverNext(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>): Pair<Item, Scored>? =
    withContext(Dispatchers.Default) {
        val tried = HashSet(skip)
        repeat(10) {
            val s = S.replacement(ranked, cards, index, tried) ?: return@withContext null
            DiscoverPool.items(listOf(s.candidate.itemId)).firstOrNull()?.let { return@withContext it to s }
            tried += s.candidate.itemId
        }
        null
    }

/** T-275i: "My profile": liked and "Not interested" titles with "Undo" per title, titles watched, points by genre, moods picked. */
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
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(dpx(8))) {
        item { Text(raw = true, text = Lang.tr(S.PROFILE_BUTTON), color = Tok.TextHi, fontSize = spx(26), fontWeight = FontWeight.ExtraBold) }
        item { Text(raw = true, text = Lang.tr(S.PROFILE_LIKED) + ": ${p.liked.size}", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
        if (p.liked.isEmpty()) item { Text(Lang.tr(S.PROFILE_EMPTY), color = Tok.TextLow, fontSize = DS.TextHint) }
        items(p.liked, key = { "l" + it.tmdbKey }) { sig ->
            ProfileRow(names[sig.tmdbKey]?.second ?: sig.tmdbKey) { undo(sig.tmdbKey) }
        }
        item { Text(raw = true, text = Lang.tr(S.NOT_INTERESTED) + ": ${p.disliked.size}", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold) }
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
