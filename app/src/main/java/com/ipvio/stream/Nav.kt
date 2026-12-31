package com.ipvio.stream

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay

object ContentFocus {
    val req = FocusRequester()
    var tab = -1
}

/**
 * Last focused element in the content (cards, buttons). Right from the sidebar goes back there
 * instead of to the element that happens to lie next to the chosen menu entry (round 14).
 */
object ContentMemory {
    var last: FocusRequester? = null
    fun restore(): Boolean = last?.let { runCatching { it.requestFocus() }.getOrDefault(false) } ?: false
}

/** Remembers this element as last focused (see [ContentMemory]). */
@Composable
fun Modifier.trackFocus(): Modifier {
    val fr = remember { FocusRequester() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (ContentMemory.last === fr) ContentMemory.last = null } }
    return this.focusRequester(fr).onFocusChanged { if (it.isFocused) ContentMemory.last = fr }
}

/** Like [trackFocus], but uses the given requester so the element has only ONE focusRequester (two on one node break requestFocus). */
@Composable
fun Modifier.trackFocus(fr: FocusRequester): Modifier {
    androidx.compose.runtime.DisposableEffect(fr) { onDispose { if (ContentMemory.last === fr) ContentMemory.last = null } }
    return this.focusRequester(fr).onFocusChanged { if (it.isFocused) ContentMemory.last = fr }
}

/**
 * T-228 (focus audit A6): Right from the sidebar goes back to the content element the cursor came from, also when that
 * element has no [trackFocus] (settings rows, title grids, search results, downloads). See [ReturnMemory].
 */
object SidebarReturn {
    val memory = ReturnMemory<FocusRequester>()
    fun restore(): Boolean = memory.level?.let { runCatching { it.restoreFocusedChild() }.getOrDefault(false) } ?: false
}

/**
 * T-228: marks a list, row, grid or scroll column of the content as a level for [SidebarReturn]. Pass it in the modifier of a
 * `LazyColumn`, `LazyRow`, `LazyVerticalGrid` or directly before `verticalScroll` / `horizontalScroll`: the rule goes to the focus
 * target of that container. It only stores the focused child when the cursor leaves; it never moves the cursor by itself, so
 * programmatic focus requests and the existing enter rules work as before (unlike `focusRestorer`, which redirects every
 * request into the container).
 */
@Composable
fun Modifier.returnLevel(): Modifier {
    val fr = remember { FocusRequester() }
    androidx.compose.runtime.DisposableEffect(fr) { onDispose { SidebarReturn.memory.disposed(fr) } }
    return this.focusRequester(fr)
        .focusProperties { onExit = { SidebarReturn.memory.exited(fr, runCatching { fr.saveFocusedChild() }.getOrDefault(false), Calm.keyCount) } }   // focus-check: ok applies to the focus target of the scroll container this modifier is passed to
}

object LastFocus {
    /** T-639: the live channel opened last, also when it did not play: Back from the player returns to it. */
    @Volatile var channel: String? = null
    var pending: String? = null
}

/**
 * Episode of a series last played in the player. On coming back the detail page opens exactly at this season/episode and
 * highlights it so you can pick another right away (instead of landing on "Resume" again). Read once and deleted.
 */
object DetailReturn {
    private var id: String? = null
    private var season = 0
    private var ep = 0
    /** T-085: raised on every set, so a detail page that stays composed under the player reads the episode again. */
    var version by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    fun set(itemId: String, s: Int, e: Int) { if (s > 0 || e > 0) { id = itemId; season = s; ep = e; version++ } }
    fun take(itemId: String): Pair<Int, Int>? = if (id == itemId) { id = null; season to ep } else null
}

object HomeFlags {
    var heroDone = false
    /** T-285d: the start-up time of the first big picture was logged (once per app process). */
    var heroTimed = false
    /** T-285d: the start-up time of the trending titles was logged (once per app process). */
    var trendTimed = false
}

/**
 * T-285g: the viewer pressed a D-pad, OK or Back key since the start ([StartKeysLogic]). Compose state, so the sidebar opens
 * at the first such key. Set by `MainActivity.dispatchKeyEvent`; reset when the start-up profile picker closes (its OK press
 * does not count as using the home page).
 */
object StartKeys {
    var pressed by androidx.compose.runtime.mutableStateOf(false)
        private set
    fun onKey(keyCode: Int) { if (!pressed && StartKeysLogic.counts(keyCode)) pressed = true }
    fun reset() { pressed = false }
}

object NavState {
    var tab = 0
}

/**
 * App-wide navigation not bound to a screen:
 * - [homeSignal]: counts up when the app is opened again after the Home key (or app switch) → back to the home screen.
 * - [focusTab]: tab whose content should get the focus after a switch when the whole screen was replaced
 *   (e.g. Start → Search). The old screen's sidebar is already gone and can no longer do that.
 */
object AppNav {
    var homeSignal by androidx.compose.runtime.mutableIntStateOf(0)
    /** The View settings ask the movie area to open its categories screen (counts up). */
    var openCatsSignal by androidx.compose.runtime.mutableIntStateOf(0)
    /**
     * W-002: set when the movie or series area was chosen in the menu and Settings > General > "Movies and series straight
     * to the categories" is on. The area opens its categories screen as soon as its data is ready (consumed once).
     */
    var pendingVodCats by androidx.compose.runtime.mutableIntStateOf(-1)
    /** Same for the "All movies" grid (consumed by the movie area). */
    var openBrowseSignal by androidx.compose.runtime.mutableIntStateOf(0)
    /** Player open? Then the background refresh postpones reloading the playlist (no stutter in the middle of a movie). */
    @Volatile var playing = false
    /** T-684: live previews and second pictures that hold a connection to the provider now (the player sets [playing]). */
    val smallPlayers = java.util.concurrent.atomic.AtomicInteger()
    /** T-376d: `BackupFlowLogic.NOTE_*` code of the restart after a restore; shown once as a toast, then cleared. Never stored. */
    @Volatile var restoreNote: String? = null
    /** Channel to be opened (tapping a reminder notification). */
    var openChannel by androidx.compose.runtime.mutableStateOf<String?>(null)
    @Volatile var leftByUser = false
    @Volatile var focusTab = -1
    /** T-319: test builds only. Set with a homeSignal by the key test's intent extra; the effect in App puts the focus on the content. */
    @Volatile var testHome = false
    /** T-322: test builds only. Counts up when the device script asks to open the Sports Hub (`autotest_sport`); handled in App. */
    var testSportSignal by androidx.compose.runtime.mutableIntStateOf(0)
    /** T-342b: test builds only. `autotest_open=<n>`: [testOpenIndex] is the 1-based channel, [testOpenSignal] counts up; handled in App. */
    @Volatile var testOpenIndex = 0
    var testOpenSignal by androidx.compose.runtime.mutableIntStateOf(0)
    /** Open the TV guide at the next start of the player (Live TV > "TV guide"). */
    @Volatile var openGuide = false
    /** T-387: the TV guide asked for the settings page in [SettingsNav.openPage]: the player closes into the settings (read once). */
    @Volatile var settingsAfterPlayer = false
    /** T-178: show of the Archive page to play from the archive as soon as the player has opened that channel (channel id, show). */
    @Volatile var archiveShow: Pair<String, EpgEntry>? = null
    /** T-160c: Live TV category a colour key asked for (consumed by LiveTab); null = none. */
    var liveSel by androidx.compose.runtime.mutableStateOf<String?>(null)
}

object RowStates {
    private val m = HashMap<String, LazyListState>()
    fun get(k: String): LazyListState = m.getOrPut(k) { LazyListState() }
}

/**
 * T-069b: the cards with [restoreFocus] that are composed right now, by title id (newest last). A screen that stayed composed
 * under a detail page (HomeScreen) puts the focus back on the card of the opened title with [request]; a screen built again
 * does it in [restoreFocus] itself, as before. Main thread only (composition effects).
 */
object FocusReturn {
    private val byId = HashMap<String, ArrayList<FocusRequester>>()
    fun add(id: String, fr: FocusRequester) { byId.getOrPut(id) { ArrayList(1) }.add(fr) }
    fun remove(id: String, fr: FocusRequester) {
        val l = byId[id] ?: return
        l.remove(fr)
        if (l.isEmpty()) byId.remove(id)
    }
    /** Focuses the last composed card of title [id]; false if none is composed or it cannot take the focus. */
    fun request(id: String): Boolean {
        val l = byId[id] ?: return false
        for (i in l.indices.reversed()) if (runCatching { l[i].requestFocus() }.getOrDefault(false)) return true
        return false
    }
}

/** T-069d: pause between two focus attempts of [focusSoon]. */
private const val FOCUS_STEP_MS = 40L

/**
 * T-069d: asks for the focus as soon as the target can take it, instead of after a fixed wait: first after the next frame
 * (the target is laid out then), then every 40 ms, and a last time once [maxMs] (the fixed wait used before) has passed.
 * Returns true as soon as [request] succeeded. Needs a frame clock (LaunchedEffect, rememberCoroutineScope).
 */
suspend fun focusSoon(maxMs: Long, request: () -> Boolean): Boolean {
    androidx.compose.runtime.withFrameNanos { }
    var waited = 0L
    while (waited < maxMs) {
        if (request()) return true
        delay(FOCUS_STEP_MS)
        waited += FOCUS_STEP_MS
    }
    return request()
}

@Composable
fun Modifier.restoreFocus(id: String): Modifier {
    val fr = remember { FocusRequester() }
    androidx.compose.runtime.DisposableEffect(id, fr) { FocusReturn.add(id, fr); onDispose { FocusReturn.remove(id, fr) } }
    LaunchedEffect(Unit) {
        if (LastFocus.pending == id) {
            // T-069d: as soon as the card is laid out (before: always after 150 ms)
            focusSoon(150) { runCatching { fr.requestFocus() }.getOrDefault(false) }
            LastFocus.pending = null
        }
    }
    return this.focusRequester(fr)
}
