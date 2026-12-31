package com.ipvio.stream

import kotlinx.coroutines.flow.drop
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

data class PlayReq(
    val title: String, val url: String, val itemId: String, val live: Boolean, val startMs: Long,
    val tmdbId: Int = 0, val season: Int = 0, val episode: Int = 0,
    /** Further sources of the same movie (other quality) – to fall back on errors/stutter and in the quality menu. */
    val alts: List<Variant> = emptyList(),
    /** Short notice at start (e.g. "4K does not suit this device – playing FHD"). */
    val note: String? = null,
    /** Show from the archive (catchup) of a live channel; [itemId] is then the channel. */
    val archive: ArchiveRef? = null
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerScreen(req: PlayReq, zapList: List<Item>, liveAll: List<Item>, seriesItem: Item? = null, onBack: () -> Unit) {
    val ctx = LocalContext.current
    CatFavs.init(ctx)
    // T-342b (b2): player, load control and TS switch are built in PlayerBuild.kt (moved without a change)
    // T-342b (b3, b4): the player is the Home preview that plays this channel (handover), the kept player of an earlier screen, or a new one
    val built = remember { PlayerHandover.obtain(ctx, req) }
    // T-342b (b3): a taken player already played before this screen listened: its state is read from it once, see the open effect
    var tookPending by remember { mutableStateOf(built.path == PlayerHandoverLogic.PATH_HANDOVER) }
    val player = built.player
    val loadControl = built.loadControl
    val tsSplice = built.tsSplice
    val nextPreload = remember { NextPreload(player) }   // T-686 (#584)
    val tracksAgain = remember { arrayOfNulls<() -> Unit>(1) }
    val h = remember { Handler(Looper.getMainLooper()) }
    // State for keeping the screen awake: applies while playing, buffering or paused by the user
    // (not after the sleep timer, at the end, on error or in the background).
    var pWhenReady by remember { mutableStateOf(true) }
    var sleepExpired by remember { mutableStateOf(false) }
    var pState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var pError by remember { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(true) }
    KeepScreenOn("player", AwakeLogic.playerNeedsScreen(pWhenReady, pState, pError, foreground, sleepExpired))
    var cur by remember { mutableStateOf(req) }
    // W-005: the subtitle delay applies to one title only
    LaunchedEffect(cur.itemId, cur.season, cur.episode) { PlayerSync.resetSub() }
    var zapSrc by remember { mutableStateOf(zapList) }
    var msg by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf<Pair<String, String>?>(null) }   // T-481: final error text and its help code
    var buffering by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(true) }
    // Live (round 14): open straight with the control bar showing channel and show instead of the short info box
    // T-688: never a control bar in the Kids profile (its keys open menus)
    var controls by remember { mutableStateOf(!Kids.active) }
    var focusSeek by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(Panel.NONE) }
    // Technical info and subtitle search (OpenSubtitles)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var techOn by remember { mutableStateOf(false) }
    // T-714: the same window from the key "Technical info (popup)"
    var techPopup by remember { mutableStateOf(false) }
    LaunchedEffect(techPopup) { if (techPopup) { delay(ColourKeyLogic.INFO_POPUP_MS); techPopup = false } }
    var panelParent by remember { mutableStateOf(Panel.NONE) }
    var lastPanel by remember { mutableStateOf(Panel.NONE) }
    // T-393: the menu has a second level ("More", "Extra picture"): the parent of the parent, and the last row of each level
    var panelGrand by remember { mutableStateOf(Panel.NONE) }
    var menuSel by remember { mutableIntStateOf(0) }
    var secondSel by remember { mutableIntStateOf(0) }
    var showChannels by remember { mutableStateOf(false) }
    // Second stream (round 22): live player with a second picture; splitMode 0 = picture-in-picture, 1 = split
    var second by remember { mutableStateOf<Item?>(null) }
    // T-672 (#585): another app holds the audio focus (short loss / taken over); the extra picture is silent then
    var focusPaused by remember { mutableStateOf(false) }
    var focusTaken by remember { mutableStateOf(false) }
    var pickSecond by remember { mutableStateOf(false) }
    // Quick access to the score overlay (switch off, corner, arrangement) without leaving the stream
    var scoreDlg by remember { mutableStateOf(false) }
    var arrange by remember { mutableStateOf(false) }   // T-716
    DualPrefs.init(ctx)
    val splitMode = DualPrefs.split
    val audioOnSecond = DualPrefs.audioSecond
    val dualSplit = second != null && splitMode == 1
    LaunchedEffect(second, audioOnSecond) { player.volume = if (second != null && audioOnSecond) 0f else 1f }
    LaunchedEffect(showChannels) { if (!showChannels) pickSecond = false }
    var showCats by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }
    // Started from Live TV via "TV guide": show the guide immediately
    LaunchedEffect(Unit) { if (AppNav.openGuide) { AppNav.openGuide = false; if (req.live) { controls = false; showGuide = true } } }
    var inHeader by remember { mutableStateOf(false) }
    val headerFocus = remember { FocusRequester() }
    var focusedCh by remember { mutableStateOf<Item?>(null) }
    var tracksVer by remember { mutableIntStateOf(0) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var speedIdx by remember { mutableIntStateOf(2) }
    var digitBuf by remember { mutableStateOf("") }
    // T-173 (#239): long press on OK in Live TV = last channel (decision in LongOkLogic)
    var okArmed by remember { mutableStateOf(false) }
    var okLong by remember { mutableStateOf(false) }
    var lastChId by remember { mutableStateOf<String?>(null) }
    var behindSec by remember { mutableLongStateOf(0L) }
    var sleepIdx by remember { mutableIntStateOf(0) }
    var sleepAt by remember { mutableLongStateOf(0L) }
    var aspect by remember { mutableIntStateOf(General.defaultAspect) }
    // Display aspect ratio of the current video (width × pixel ratio / height), 0 = not known yet (issue 10)
    var videoAr by remember { mutableStateOf(0f) }
    // Pixel size and pixel shape of the current video, for the aspect mode "Original size" (0 = not known yet)
    var videoPx by remember { mutableStateOf(Triple(0, 0, 1f)) }
    var interact by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var flash by remember { mutableStateOf<Flash?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var infoFor by remember { mutableStateOf("") }
    var badges by remember { mutableStateOf<List<String>>(emptyList()) }
    var retries by remember { mutableIntStateOf(0) }
    var scrubTarget by remember { mutableLongStateOf(-1L) }
    var scrubStart by remember { mutableLongStateOf(0L) }
    var scrubStamp by remember { mutableLongStateOf(0L) }
    var lastStepT by remember { mutableLongStateOf(0L) }
    var holdStartT by remember { mutableLongStateOf(0L) }
    var lastRepeatT by remember { mutableLongStateOf(0L) }
    var turbo by remember { mutableIntStateOf(0) }
    var ctrlLabel by remember { mutableStateOf("") }
    var segs by remember { mutableStateOf<List<Seg>>(emptyList()) }
    var epg by remember { mutableStateOf<List<EpgEntry>>(emptyList()) }
    var banner by remember { mutableStateOf(false) }
    var bannerTick by remember { mutableIntStateOf(0) }
    // Boomer mode: channel permanently unplayable → big friendly message, then back to the tiles
    var boomerFail by remember { mutableStateOf(false) }
    // T-489: nothing more happens by itself: the message box offers its buttons (PlayerRecoveryLogic)
    var stuck by remember { mutableStateOf(false) }
    var stuckIndex by remember { mutableIntStateOf(0) }
    val stuckFocus = remember { FocusRequester() }
    /** Counts up with "Try again": the current title is opened anew. */
    var openTick by remember { mutableIntStateOf(0) }
    /** Stall watchdog: buffering since (ms, 0 = no), reconnects so far. */
    val stallWatch = remember { longArrayOf(0L, 0L) }
    // T-543 (#504): an automatic reconnect of a portal item asks for a new address first (PortalRetryLogic)
    val renewal = remember { PortalRenewal(scope) { StalkerApi.resolve(ctx, it) } }
    /** The portal is asked for the address of the title that opens: no reconnect starts meanwhile, the player still holds the stream before. */
    val opening = remember { booleanArrayOf(false) }
    /** The connection in use: opened at (ms), 1 = it has brought a picture. */
    val link = remember { longArrayOf(0L, 0L) }
    /** Number of the last planned reconnect; an older one does nothing any more. */
    val plan = remember { intArrayOf(0) }
    var miniBar by remember { mutableStateOf(false) }
    var miniTick by remember { mutableIntStateOf(0) }
    var nextDismissed by remember { mutableStateOf(false) }
    // Guard: handle "end" only once per episode (the player's end event and the time trigger must not both fire)
    var endGuard by remember { mutableStateOf("") }
    // Live: how often the server ended the stream (reconnect, but not endlessly in circles)
    var liveEnds by remember { mutableIntStateOf(0) }
    var browserTried by remember { mutableStateOf("") }   // T-379b: the stream address that already had its one browser User-Agent retry
    // T-093: when the live picture last became ready; after a minute of clean playback the counter above starts again
    var readySince by remember { mutableLongStateOf(0L) }
    // Address actually played (generated by the portal for Stalker portals)
    var resolvedUrl by remember { mutableStateOf("") }
    var resolvedFor by remember { mutableStateOf("") }   // T-576 (S7-06): the cur.url it belongs to; after a zap the portal has to answer first
    val histNoted = remember { arrayOf("") }   // T-639: the channel recorded last by this player
    // Audio/subtitles: chosen by hand (then no automatic selection for this title any more)
    var manualTracks by remember { mutableStateOf(false) }
    // Sources that already failed for this title; rebuffering pauses (stutter); last seek
    val triedUrls = remember { HashSet<String>() }
    var limitWait by remember { mutableStateOf(false) }   // T-532: waiting for the provider after a live connection-limit refusal (T-674)
    var stalls by remember { mutableStateOf(emptyList<Long>()) }
    var readyOnce by remember { mutableStateOf(false) }
    val stillView = remember { arrayOfNulls<PlayerView>(1) }   // T-105: the player view, for stills of the picture
    // T-676 (#583): the last picture of the old channel stays until the new one draws its first frame
    val zapFrame = remember { ZapFrame(ZapFrameLogic.width(Mem.tier(ctx)), ZapFrameLogic.height(Mem.tier(ctx))) }
    LaunchedEffect(zapFrame.serial) { if (zapFrame.shown) { delay(ZapFrameLogic.MAX_MS); zapFrame.clear() } }
    // T-069e: first "ready" of this player and whether stutter raised the buffer meanwhile (clean playbacks lower it again)
    val bufSession = remember { LongArray(2) }   // [0] = time of the first ready (0 = never), [1] = 1 after stutter
    var lastSeekT by remember { mutableLongStateOf(0L) }
    // Notice at the top (source switched, device/quality) for a few seconds
    var notice by remember { mutableStateOf(req.note) }
    // Started from an own channel list/favorites: show this selection in channel switching, otherwise the channel's category
    var chanCat by remember {
        mutableStateOf(ZapContext.key?.takeIf { k -> (k == FAV_CAT || ChannelLists.byKey(k) != null) && zapList.any { it.id == req.itemId } }
            ?: liveAll.firstOrNull { it.id == req.itemId }?.group ?: LIVE_ALL)
    }
    var playCat by remember { mutableStateOf(chanCat) }
    val rootFocus = remember { FocusRequester() }
    val panelFocus = remember { FocusRequester() }
    val subsFocus = remember { FocusRequester() }
    val chanFocus = remember { FocusRequester() }
    val catsFocus = remember { FocusRequester() }
    val guideFocus = remember { FocusRequester() }
    val seekFocus = remember { FocusRequester() }
    val liveFirst = remember { FocusRequester() }
    remember { PlayerButtonPrefs.init(ctx); 0 }   // T-062: chosen buttons of the live controls
    val playBtn = remember { FocusRequester() }
    val btn = remember { Panel.entries.associateWith { FocusRequester() } }

    val curItem = remember(cur.itemId, liveAll, zapSrc) { liveAll.firstOrNull { it.id == cur.itemId } ?: zapSrc.firstOrNull { it.id == cur.itemId } }
    // T-706: what the small window may take over, asked at the moment of the Home key
    val pipItem = androidx.compose.runtime.rememberUpdatedState(curItem)
    // movies and series are in none of the channel lists: what was started says their category
    fun pipRestricted(): Boolean {
        val it = pipItem.value ?: PrivateCats.startedTitle(cur.itemId)
        return PipLogic.restricted(Kids.active, it, PrivateCats.isPrivateId(cur.itemId) || (it != null && PrivateCats.isPrivate(it)))
    }
    val curIdx = remember(cur.itemId, zapSrc) { zapSrc.indexOfFirst { it.id == cur.itemId } }
    val step = AppSettings.seekStep * 1000L
    // T-725: the archive reached by rewinding the live picture keeps the Live TV player: same bar and keys, with a timeline
    val rewound = cur.archive?.fromLive == true
    val liveLook = cur.live || rewound
    val firstFocus = if (liveLook) liveFirst else playBtn

    // Series: episode list for previous/next episode and the episode menu
    val epList = remember(seriesItem) {
        if (seriesItem != null && seriesItem.kind == Kind.SERIES) seriesItem.episodes.sortedWith(compareBy({ it.season }, { it.num }))
        else emptyList()
    }
    val epIdx = if (cur.live) -1 else epList.indexOfFirst { it.season == cur.season && it.num == cur.episode }
    val hasPrev = epIdx > 0
    val hasNext = epIdx >= 0 && epIdx < epList.lastIndex

    // These values change only rarely although pos ticks every 500 ms – hence "derived":
    // the player is only recomposed when the result really changes.
    val hasDur by remember { derivedStateOf { dur > 0 } }
    val activeSeg by remember { derivedStateOf { val p = pos; segs.firstOrNull { p >= it.start && p < it.end - 1000 } } }
    val showNextCard by remember(hasNext) {
        derivedStateOf { hasNext && !SimplePlayer.on && !cur.live && dur > 0 && dur - pos < 30_000 && !nextDismissed }
    }

    // Lambdas for timelines etc.: read only when drawing, not when composing.
    val posNow: () -> Long = { if (scrubTarget >= 0) scrubTarget else pos }
    val durNow: () -> Long = { dur }
    val bufNow: () -> Long = { buffered }
    val segsNow: () -> List<Seg> = { segs }

    fun ping() { miniBar = true; miniTick++ }

    fun openChannels() { focusedCh = curItem; showCats = false; chanCat = playCat; showChannels = true }

    fun togglePlay() { if (player.isPlaying) player.pause() else player.play() }

    // Seeking: single press = configured jump size. Holding speeds up in levels (fast seeking).
    // Several jumps are collected and executed only after a short pause.
    // fromBar = true: control bar disappears immediately, only the seek display and a thin timeline remain.
    val jumpOut = remember { arrayOfNulls<(Long) -> Boolean>(1) }
    fun stepSeek(d: Int, amount: Long = step, fromBar: Boolean = true) {
        val dd = player.duration
        val base = if (scrubTarget >= 0) scrubTarget else player.currentPosition
        if (scrubTarget < 0) scrubStart = base
        if (rewound && jumpOut[0]?.invoke(base + d * amount) == true) { ping(); return }   // T-725
        var t = (base + d * amount).coerceAtLeast(0L)
        if (dd > 0) t = t.coerceAtMost((dd - 1000).coerceAtLeast(0L))
        scrubTarget = t
        scrubStamp = System.currentTimeMillis()
        lastStepT = scrubStamp
        if (fromBar && !rewound && controls && panel == Panel.NONE) { controls = false }
        ping()
    }

    fun repeatSeek(d: Int) {
        val now = System.currentTimeMillis()
        if (now - lastRepeatT > 700) { holdStartT = now; turbo = 0 }   // new hold phase
        lastRepeatT = now
        val lvl = turboLevel(now - holdStartT)
        turbo = lvl
        val gap = if (lvl == 0) 300L else 220L
        if (now - lastStepT >= gap) stepSeek(d, turboStepMs(lvl, step, player.duration))
    }

    /** T-639: the shown channel plays now: only then it enters the history. */
    fun noteHistory() {
        if (!LiveHistoryLogic.due(cur.live, cur.archive != null, cur.itemId, cur.url, resolvedFor, histNoted[0])) return
        histNoted[0] = cur.itemId
        History.add(ctx, cur.itemId)
    }

    /** T-676: the last picture stays until the stream [next] draws its first one. */
    fun holdPicture(next: String) {
        zapFrame.hold(
            stillView[0]?.videoSurfaceView as? android.view.SurfaceView, videoAr, videoPx,
            ZapFrameLogic.mayCapture(
                PlaybackPrefs.keepFrame, liveLook, readyOnce && msg == null, cur.url == next,
                TunnelingLogic.wanted(PlaybackPrefs.tunneling, cur.live, second != null), dualSplit
            )
        )
    }

    fun switchTo(it: Item, src: List<Item>) {
        if ((cur.live || cur.archive != null) && cur.itemId != it.id) lastChId = cur.itemId
        PrivateCats.noteStarted(it); LastFocus.channel = it.id   // T-639: the history follows once it plays, see noteHistory
        holdPicture(it.url)
        cur = PlayReq(it.title, it.url, it.id, true, 0L)
        zapSrc = src
        showChannels = false
        showCats = false
        showGuide = false
        controls = false
        bannerTick++
    }

    fun zap(d: Int) {
        if (zapSrc.size < 2) return
        val i = if (curIdx < 0) 0 else curIdx
        switchTo(zapSrc[(i + d + zapSrc.size) % zapSrc.size], zapSrc)
    }

    fun lastChannel() {
        val it = zapSrc.firstOrNull { c -> c.id == lastChId } ?: return
        switchTo(it, zapSrc)
    }

    fun commitDigits() {
        val n = digitBuf.toIntOrNull() ?: 0
        digitBuf = ""
        if (n in 1..zapSrc.size) switchTo(zapSrc[n - 1], zapSrc)
        else if (n > 0) flash = Flash(null, "Kein Kanal mit dieser Nummer")
    }

    // Menus: parent = menu that "Left" returns to (NONE = close completely)
    fun openPanel(p: Panel, parent: Panel = Panel.NONE) {
        if (parent == Panel.NONE) { lastPanel = p; focusSeek = false }
        panelGrand = if (parent == Panel.NONE) Panel.NONE else panelParent
        panelParent = parent
        panel = p
    }

    fun closePanel() {
        val pp = panelParent
        panelParent = panelGrand
        panelGrand = Panel.NONE
        panel = if (pp != Panel.NONE) pp else Panel.NONE
    }

    // Live: the same channel in several qualities (4K / Full HD / HD / SD as separate playlist entries), best first.
    // Computed a moment after zapping so fast channel changes cost nothing.
    val liveSwitch = cur.live && cur.archive == null && PlaybackPrefs.autoFallback && PlaybackPrefs.liveFallback
    // T-532: liveOwn = addresses of the viewer's own fallback channels (in their order), empty with the switch off
    val liveSources by produceState(emptyList<Variant>() to emptyList<String>(), cur.itemId, cur.live, liveAll, liveSwitch, LiveFallbacks.version) {
        value = emptyList<Variant>() to emptyList()
        if (!cur.live || liveAll.isEmpty()) return@produceState
        kotlinx.coroutines.delay(800)
        val me = liveAll.firstOrNull { it.id == cur.itemId } ?: return@produceState
        val ownIds = if (liveSwitch) LiveFallbacks.of(ctx, me.id) else emptyList()
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val same = LiveBundleLogic.qualities(me, liveAll)
            val variants = same.map { v ->
                val q = when (LiveBundleLogic.rank(v.title, v.quality)) { 8 -> "8K"; 7 -> "4K"; 5 -> "Full HD"; 4 -> "HD"; 2 -> "SD"; else -> "Standard" }
                Variant(v.url, q + "  ·  " + v.title, v.quality ?: q, v.lang)
            }
            // A chosen channel that is no longer in the list is skipped
            val own = ownIds.mapNotNull { id -> liveAll.firstOrNull { it.id == id } }
            val extra = own.filter { o -> variants.none { it.url == o.url } }.map { Variant(it.url, it.title, it.quality, it.lang) }
            (variants + extra) to own.map { it.url }
        }
    }
    val liveAlts by remember { derivedStateOf { liveSources.first } }

    /** Further sources of the running title: for a movie from the playlist, for series the sources of the episode. */
    fun currentAlts(): List<Variant> = when {
        cur.live -> liveAlts
        cur.alts.isNotEmpty() -> cur.alts
        cur.season > 0 || cur.episode > 0 -> epList.firstOrNull { it.season == cur.season && it.num == cur.episode }?.variants.orEmpty()
        else -> emptyList()
    }

    /** T-489: buttons of the message box when nothing more happens by itself. */
    fun stuckChoices() = PlayerRecoveryLogic.choices(cur.live, currentAlts().size, zapSrc.any { it.id == lastChId })

    /** T-489: "Try again": opens the title anew at the same place (a portal address is fetched again). */
    fun tryAgain() {
        triedUrls.clear()
        cur = cur.copy(startMs = PlayerRecoveryLogic.retryAt(cur.live, player.currentPosition, cur.startMs), note = null)
        LiveTimeshift.stop(); player.stop(); player.clearMediaItems()
        openTick++
    }

    /** Switch to another (preferably smaller) source – after an error or on stutter. true = switched. */
    fun switchSource(reason: String, sameFirst: Boolean = false): Boolean {
        // T-222: live channels only with "Live TV: other quality on stutter" (PlaybackPrefs.liveFallback), never archive shows
        if (!PlaybackTuningLogic.mayFallback(PlaybackPrefs.autoFallback, PlaybackPrefs.liveFallback, cur.live, cur.archive != null)) return false
        // T-532: read from the state, not from the values captured when the player listeners were set up
        val alts = if (cur.live) liveSources.first else currentAlts()
        val ownUrls = if (cur.live) liveSources.second else emptyList()
        if (alts.size < 2) return false
        triedUrls.add(cur.url)
        val curI = alts.indexOfFirst { it.url == cur.url }.coerceAtLeast(0)
        val tried = alts.indices.filter { alts[it].url in triedUrls }.toSet()
        val own = LiveFallbackLogic.nextOwn(ownUrls, cur.url, triedUrls)
        val ni = alts.indexOfFirst { it.url == own }.takeIf { it >= 0 }
            ?: QualityLogic.fallback(alts.map { it.quality }, curI, tried, sameFirst) ?: return false
        // 4K had to give way because of stutter/decoder: counts for the learned device limit (a dead link does not)
        if (!cur.live && !sameFirst && QualityLogic.rank(alts[curI].quality) >= 4 && QualityLogic.rank(alts[ni].quality) < 4) PlaybackPrefs.note4kTrouble(ctx)
        val at = player.currentPosition.coerceAtLeast(0L)
        val t = alts[ni]
        stalls = emptyList()
        // Live (T-222): the other quality starts at the live picture, as when it is chosen by hand in the quality menu
        cur = cur.copy(url = t.url, startMs = if (cur.live) 0L else if (at > 0) at else cur.startMs, note = null)
        notice = reason + " – wechsle auf " + (if (t.url in ownUrls) t.label else t.quality ?: "andere Quelle")
        return true
    }

    /** #146: tunneled playback for Live TV when the user switched it on (the player falls back by itself if the device cannot). */
    fun applyTunneling() {
        val want = TunnelingLogic.wanted(PlaybackPrefs.tunneling, cur.live, second != null)
        (player.trackSelectionParameters as? androidx.media3.exoplayer.trackselection.DefaultTrackSelector.Parameters)?.let {
            if (it.tunnelingEnabled != want) player.trackSelectionParameters = it.buildUpon().setTunnelingEnabled(want).build()
        }
    }

    /** Audio and subtitles according to settings and the remembered choice for this title. */
    fun applyTrackPrefs() {
        val mem = TrackMemory.get(ctx, cur.itemId)
        // Important: with headphones (stereo output only) the player used to exclude a 5.1 audio track (often the German one)
        // automatically and took a stereo track in another language. The language counts, the decoder downmixes.
        // The option exists only on DefaultTrackSelector (ExoPlayer's default), not on the generic parameters builder.
        (player.trackSelectionParameters as? androidx.media3.exoplayer.trackselection.DefaultTrackSelector.Parameters)?.let {
            player.trackSelectionParameters = it.buildUpon().setConstrainAudioChannelCountToDeviceCapabilities(false).build()
        }
        applyTunneling()
        var p = player.trackSelectionParameters.buildUpon()
        val audios = TrackLogic.audioPrefs(AppSettings.audioLang, AppSettings.audioLang2, TrackMemory.audio(ctx, cur.itemId))
        p = p.setPreferredAudioLanguages(*audios.toTypedArray())
        val subOn = if (mem != null) mem.second != null else AppSettings.subMode == TrackLogic.SUB_ALWAYS
        val subLang = mem?.second ?: AppSettings.subLangEffective()
        p = p.setPreferredTextLanguages(subLang)
            .setPreferredTextRoleFlags(if (AppSettings.ccPref) C.ROLE_FLAG_CAPTION or C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND else 0)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subOn)
        player.trackSelectionParameters = p.build()
        manualTracks = mem != null
    }

    /**
     * Safety net for the audio language: if the selection changes on its own (headphones on/off, output device changed),
     * the preferred language is chosen again if the player can play it. Not while the audio menu is open.
     */
    var audioFixTries by remember { mutableIntStateOf(0) }
    fun ensureAudio() {
        if (cur.live || panel != Panel.NONE) return
        val prefs = TrackLogic.audioPrefs(AppSettings.audioLang, AppSettings.audioLang2, TrackMemory.audio(ctx, cur.itemId))
        if (prefs.isEmpty()) return
        val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        if (groups.size < 2) return
        for (lang in prefs) {
            val g = groups.firstOrNull { gr -> (0 until gr.length).any { TrackLogic.guess(gr.getTrackFormat(it).language, gr.getTrackFormat(it).label) == lang } } ?: continue
            val idx = (0 until g.length).first { TrackLogic.guess(g.getTrackFormat(it).language, g.getTrackFormat(it).label) == lang }
            if (g.isSelected && g.isTrackSelected(idx)) return
            if (g.isTrackSupported(idx)) {
                if (audioFixTries >= 3) return
                audioFixTries++
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setOverrideForType(androidx.media3.common.TrackSelectionOverride(g.mediaTrackGroup, idx)).build()
                return
            }
            // Wanted language exists, but cannot be played by the device with this output
            if (audioFixTries < 3) { audioFixTries++; notice = "Tonspur „" + lang.uppercase() + "“ ist mit diesem Ausgang nicht abspielbar – andere Spur im Menü wählen" }
            return
        }
    }

    /**
     * T-379c: silent playback check, also for live. The stream has audio tracks but none is selected: select another playable one
     * (at most [AudioCheckLogic.MAX_SWITCHES] times per stream), or say that this device cannot play the sound. One report line each,
     * with codec, channels and sample rate only. Not for the Home preview (its audio is off on purpose) and not when audio is off.
     */
    var audioChecks by remember { mutableIntStateOf(0) }
    val audioLines = remember { HashSet<String>() }
    var audioNoticed by remember { mutableStateOf(false) }
    fun silentAudioCheck() {
        if (PlayerHandover.isPreviewing(player)) return
        val refs = ArrayList<Pair<androidx.media3.common.Tracks.Group, Int>>()
        val list = ArrayList<AudioCheckLogic.Track>()
        for (g in player.currentTracks.groups) {
            if (g.type != C.TRACK_TYPE_AUDIO) continue
            for (i in 0 until g.length) {
                val f = g.getTrackFormat(i)
                refs.add(g to i)
                list.add(AudioCheckLogic.Track(f.sampleMimeType, f.channelCount.coerceAtLeast(0), f.sampleRate.coerceAtLeast(0), g.isTrackSupported(i), g.isTrackSelected(i)))
            }
        }
        val r = AudioCheckLogic.check(list, player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_AUDIO))
        when (r.verdict) {
            AudioCheckLogic.Verdict.OK -> {}
            AudioCheckLogic.Verdict.SWITCH -> {
                if (audioChecks >= AudioCheckLogic.MAX_SWITCHES) return
                audioChecks++
                AudioCheckLogic.line(r, list.size)?.let { Diag.note(it) }
                val ref = refs[r.index]
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setOverrideForType(androidx.media3.common.TrackSelectionOverride(ref.first.mediaTrackGroup, ref.second)).build()
            }
            AudioCheckLogic.Verdict.UNPLAYABLE -> {
                if (audioNoticed) return
                audioNoticed = true
                AudioCheckLogic.line(r, list.size)?.let { Diag.note(it) }
                notice = AudioCheckLogic.notice(AudioCheckLogic.codec(r.track?.mime))
            }
        }
    }

    /**
     * Error comes from the audio decoder: choose another playable audio track (preferably the second language, otherwise any) and
     * restart. Returns true if playback continues this way.
     */
    var audioFallbacks by remember { mutableIntStateOf(0) }
    fun audioFallback(): Boolean {
        val e0 = player.playerError as? androidx.media3.exoplayer.ExoPlaybackException ?: return false
        val rf = e0.rendererFormat
        if (rf?.sampleMimeType?.startsWith("audio/") != true) return false
        if (audioFallbacks >= 3) return false
        val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val prefs = TrackLogic.audioPrefs(AppSettings.audioLang, AppSettings.audioLang2, TrackMemory.audio(ctx, cur.itemId))
        var pick: Pair<androidx.media3.common.Tracks.Group, Int>? = null
        for (lang in prefs.drop(1) + listOf("")) {
            for (g in groups) for (i in 0 until g.length) {
                if (!g.isTrackSupported(i) || g.getTrackFormat(i).id == rf.id) continue
                if (lang.isEmpty() || TrackLogic.guess(g.getTrackFormat(i).language, g.getTrackFormat(i).label) == lang) { pick = g to i; break }
            }
            if (pick != null) break
        }
        val p = pick ?: return false
        audioFallbacks++
        val at = player.currentPosition
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(androidx.media3.common.TrackSelectionOverride(p.first.mediaTrackGroup, p.second)).build()
        player.prepare()
        player.seekTo(at)
        player.playWhenReady = true
        pError = false
        notice = "Diese Tonspur kann hier nicht abgespielt werden – andere Spur gewählt"
        return true
    }

    /** "Only for a foreign audio track": subtitles on when the audio is in a language that is not set. */
    fun autoSubs() {
        // T-379: a new stream (also after a subtitle attach) reports empty tracks first; deciding then switched an attached subtitle off
        if (!TrackLogic.autoSubsMayDecide(AppSettings.subMode, manualTracks, cur.live, !player.currentTracks.isEmpty)) return
        val audio = player.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            ?.let { g -> (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { TrackLogic.guess(g.getTrackFormat(it).language, g.getTrackFormat(it).label) } }
        val want = TrackLogic.subsWanted(AppSettings.subMode, audio, AppSettings.subLangEffective(), AppSettings.audioLang)
        val off = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        if (want == off) player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !want).build()
    }

    /** Key under which an online subtitle is remembered: the title, or the episode of a series. */
    fun subKey(s: Int = cur.season, e: Int = cur.episode) = if (s > 0 && e > 0) cur.itemId + "#S" + s + "E" + e else cur.itemId

    /** Chosen by hand in the menu: remember for this title and set as default for the next episode. */
    fun rememberTracks() {
        manualTracks = true
        fun langOf(type: Int): String? = player.currentTracks.groups.firstOrNull { it.type == type && it.isSelected }
            ?.let { g -> (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { TrackLogic.guess(g.getTrackFormat(it).language, g.getTrackFormat(it).label) } }
        val a = langOf(C.TRACK_TYPE_AUDIO)
        val off = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        val t = if (off) null else langOf(C.TRACK_TYPE_TEXT)
        if (a == null && t == null && !off) return
        TrackMemory.set(ctx, cur.itemId, a, t)
        var p = player.trackSelectionParameters.buildUpon()
        if (a != null) p = p.setPreferredAudioLanguages(*TrackLogic.audioPrefs(AppSettings.audioLang, AppSettings.audioLang2, a).toTypedArray())
        if (t != null) p = p.setPreferredTextLanguages(t)
        player.trackSelectionParameters = p.build()
    }

    // T-382: a track picked on the phone is remembered like one picked in the track menu
    val phonePickStart = remember { RemoteHub.trackPick }
    LaunchedEffect(RemoteHub.trackPick) {
        if (RemoteHub.trackPick != phonePickStart) { manualTracks = true; delay(400); tracksVer++; rememberTracks() }
    }

    // T-506: the subtitle search of the phone and the player actions of the colour keys
    LaunchedEffect(cur) {
        RemoteHub.subQuery = if (cur.live) null else SubSearchLogic.query(cur.title, cur.tmdbId, cur.season, cur.episode, AppSettings.subSearchLangs())
        RemoteHub.subKey = if (cur.live) "" else subKey()
    }
    fun subtitleAttached(s: SubSearch.Sub) {
        notice = Lang.tr("Untertitel geladen") + ": " + s.label
        // Remember the choice like a subtitle picked by hand (on again next time).
        // T-379: stored at once. Read back from the player 1.5 s later, the reloading stream often had no tracks yet
        // (nothing stored) or the subtitle had been switched off by then (stored as "off").
        manualTracks = true
        val tm = TrackLogic.afterSubAttach(TrackMemory.get(ctx, cur.itemId), s.lang, s.label)
        TrackMemory.set(ctx, cur.itemId, tm.first, tm.second)
        tracksVer++
    }
    val subPickStart = remember { RemoteHub.subPick?.tick }
    LaunchedEffect(RemoteHub.subPick) {
        val pick = RemoteHub.subPick ?: return@LaunchedEffect
        if (pick.tick != subPickStart && !cur.live && SubPickLogic.stillRunning(pick.key, subKey()) && SubSearch.attach(player, pick.sub)) subtitleAttached(pick.sub)
    }
    val actionStart = remember { RemoteNav.playerRequest?.first }
    LaunchedEffect(RemoteNav.playerRequest) {
        val req0 = RemoteNav.playerRequest ?: return@LaunchedEffect
        if (req0.first == actionStart) return@LaunchedEffect
        fun tracksChanged() { manualTracks = true; scope.launch { delay(400); tracksVer++; rememberTracks() } }
        when (req0.second) {
            // T-714: the technical window, for a few seconds or until the key is pressed again (the switch of the player menu)
            ColourKeyLogic.Action.PLAYER_INFO -> techPopup = !techPopup
            ColourKeyLogic.Action.PLAYER_INFO_STAY -> { techOn = !techOn; techPopup = false }
            ColourKeyLogic.Action.PLAYER_END_TIME -> AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, AppSettings.hideSec, !AppSettings.showEndTime, AppSettings.autoSkipIntro)
            ColourKeyLogic.Action.PLAYER_SUBS -> {
                val off = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !off).build()
                tracksChanged()
            }
            ColourKeyLogic.Action.PLAYER_AUDIO -> {
                val tracks = collectTracks(player, C.TRACK_TYPE_AUDIO)
                if (tracks.size > 1) {
                    val next = (tracks.indexOfFirst { it.selected } + 1) % tracks.size
                    if (RemoteNow.select(player, "a", next)) tracksChanged()
                }
            }
            ColourKeyLogic.Action.PLAYER_SUB_SEARCH -> if (!cur.live) openPanel(Panel.SUBSEARCH)
            ColourKeyLogic.Action.PLAYER_ASPECT -> { aspect = (aspect + 1) % ASPECTS.size; notice = Lang.tr(ASPECTS[aspect].substringBefore(" (")) }
            ColourKeyLogic.Action.PLAYER_SLEEP -> {
                sleepIdx = (sleepIdx + 1) % SLEEP_MIN.size
                sleepAt = if (sleepIdx == 0) 0L else System.currentTimeMillis() + SLEEP_MIN[sleepIdx] * 60_000L
                notice = Lang.tr("Sleep-Timer") + ": " + if (sleepIdx == 0) Lang.tr("Aus") else SLEEP_MIN[sleepIdx].toString() + " min"
            }
            ColourKeyLogic.Action.PLAYER_SCORE -> scoreDlg = true
            ColourKeyLogic.Action.PLAYER_CHANNELS -> if (liveLook) { controls = false; openChannels() }
            ColourKeyLogic.Action.PLAYER_GUIDE -> if (liveLook) { controls = false; showGuide = true }
            ColourKeyLogic.Action.PLAYER_FAV -> if (liveLook) {
                Library.toggleFav(ctx, cur.itemId)
                notice = Lang.tr(if (Library.isFav(cur.itemId)) "Zu Favoriten hinzugefügt" else "Aus Favoriten entfernt")
            }
            else -> {}
        }
    }

    // T-222: what was saved last (stream, position, duration); the 5-second tick skips a save that would change nothing
    val savedUrl = remember { arrayOf("") }
    val savedAt = remember { longArrayOf(-1L, -1L) }
    fun saveProgress(fromTick: Boolean = false) {
        if (cur.live || cur.archive != null) return
        // Duration unknown (some provider streams report none): remember the position anyway, otherwise "Continue watching" would stay on the old episode
        val d = player.duration.coerceAtLeast(0L)
        val p = player.currentPosition
        if (p <= 0) return
        if (fromTick && !ProgressSaveLogic.tickSaveNeeded(savedUrl[0], savedAt[0], savedAt[1], cur.url, p, d)) return
        savedUrl[0] = cur.url; savedAt[0] = p; savedAt[1] = d
        val now = System.currentTimeMillis()
        val si = seriesItem
        var next: Entry? = null
        if (si != null && (cur.season > 0 || cur.episode > 0)) {
            // Progress of this episode (bar/check mark in the episode list)
            EpProgress.put(ctx, cur.itemId, cur.season, cur.episode, p, d)
            // Compute freshly here: this function also runs on the 5-second tick with the state from player start
            val i = epList.indexOfFirst { it.season == cur.season && it.num == cur.episode }
            if (i >= 0 && i < epList.lastIndex) {
                val nx = epList[i + 1]
                val pref = VariantPref.get(ctx, si.id)
                next = Entry(cur.itemId, si.title + " S" + nx.season + "E" + nx.num, pickVariant(nx, pref.first, pref.second, pref.third, PlaybackPrefs.cap(ctx)).url,
                    0L, 0L, now, nx.season, nx.num, true)
            }
        }
        // Movie: remember progress so the detail page shows "Play again" after watching
        if (si == null && cur.season == 0 && cur.episode == 0) EpProgress.put(ctx, cur.itemId, 0, 0, p, d)
        WatchStore.save(ctx, Entry(cur.itemId, cur.title, cur.url, p, d, now, cur.season, cur.episode), next)
    }

    /** T-674: another title starts with the device's usual video decoder again. Stops the player, so call it before the title is opened. */
    fun leaveSoftwareDecoder() {
        if (built.videoDecoders.leave("${cur.itemId}|${cur.season}|${cur.episode}|${cur.archive}")) player.stop()
    }

    fun playEpisode(ep: Episode) {
        val si = seriesItem ?: return
        saveProgress()
        val saved = VariantPref.get(ctx, si.id)
        val v = pickVariant(ep, saved.first, saved.second, saved.third, PlaybackPrefs.cap(ctx))
        History.add(ctx, si.id)
        scrubTarget = -1L
        cur = PlayReq(si.title + " S" + ep.season + "E" + ep.num, v.url, si.id, false, 0L, cur.tmdbId, ep.season, ep.num)
        leaveSoftwareDecoder()   // here, not only in the effect below: that one would stop the episode opened next
        val item = SubSearch.item(ctx, v.url, subKey())
        if (nextPreload.play(v.url, item)) tookPending = true
        else if (!openStream(player, v.url, 0L, item)) { msg = PlayerLogic.MSG_FORMAT; buffering = false; return }
        ping()
    }

    // T-727 (#555): the next episode starts by itself, but after some episodes without any input the player asks first
    val still = remember { StillWatchingLogic.Counter() }
    var askStill by remember { mutableStateOf<Episode?>(null) }
    fun inputs() = Calm.keyCount + Calm.touchCount
    fun autoEpisode(ep: Episode) {
        if (askStill != null) return
        if (!still.ask(inputs(), AppSettings.stillWatching)) { playEpisode(ep); return }
        player.pause()
        sleepExpired = true   // nobody may be there: the screen is released, as after the sleep timer
        askStill = ep
    }

    /** T-686 (#584): queues the next episode once the running one is completely loaded and near its end. */
    fun preloadNext() {
        val si = seriesItem ?: return
        if (cur.live || cur.archive != null) return
        if (!NextPreloadLogic.due(AppSettings.preloadNext, player.playWhenReady, player.playbackState == Player.STATE_READY, player.isLoading,
                player.currentPosition, player.bufferedPosition, player.duration)) return
        val i = epList.indexOfFirst { it.season == cur.season && it.num == cur.episode }
        if (i < 0 || i >= epList.lastIndex) return
        val nx = epList[i + 1]
        val saved = VariantPref.get(ctx, si.id)
        val url = pickVariant(nx, saved.first, saved.second, saved.third, PlaybackPrefs.cap(ctx)).url
        if (NextPreloadLogic.allowed(cur.url, url)) nextPreload.queue(url, SubSearch.item(ctx, url, subKey(nx.season, nx.num)))
    }

    // ---------------------------------------------------------------- Archive (catchup)
    // Schedule of the channel whose archive show is currently playing (for "Previous/Next show" and continued playback)
    var archProg by remember { mutableStateOf<List<EpgEntry>>(emptyList()) }
    LaunchedEffect(cur.archive?.chId) {
        archProg = emptyList()
        val ch = curItem
        if (cur.archive != null && ch != null) archProg = EpgFull.get(ch)
    }
    val archNow = System.currentTimeMillis() / 1000
    val archPrev = cur.archive?.let { a -> CatchupLogic.neighbour(archProg, a.prog.start, -1)?.takeIf { Catchup.canPlay(curItem, it, archNow) } }
    val archNext = cur.archive?.let { a -> CatchupLogic.neighbour(archProg, a.prog.start, 1)?.takeIf { Catchup.canPlay(curItem, it, archNow) } }

    /** Play a show from the channel's archive [ch] (including the running one from the beginning). */
    fun playArchive(ch: Item, e: EpgEntry, startMs: Long = 0L, fromLive: Boolean = false) {
        val url = Catchup.urlFor(ch, e)
        if (url == null) { flash = Flash(null, "Nicht im Archiv verfügbar"); return }
        if (cur.live && cur.itemId != ch.id) lastChId = cur.itemId
        scrubTarget = -1L
        if (fromLive) { holdPicture(url); pos = startMs }
        cur = PlayReq(e.title, url, ch.id, false, startMs, archive = ArchiveRef(ch.id, ch.title, e, fromLive))
        showGuide = false
        showChannels = false
        showCats = false
        panel = Panel.NONE; panelParent = Panel.NONE
        if (!fromLive) { controls = false; flash = Flash(null, dayLabel(e.start) + "  " + hhmm(e.start)) }
    }

    /**
     * T-062: rewind on a live catch-up channel (no local buffer): the seek step back, through the archive. The show on air at
     * that time is played from its start and then moved to the offset (the server takes the start only to the minute).
     */
    fun rewindLive() {
        val ch = curItem ?: return
        scope.launch {
            val now = System.currentTimeMillis() / 1000
            val pick = CatchupSeekLogic.pick(EpgFull.get(ch), CatchupSeekLogic.target(now, step / 1000))
            if (pick == null || !Catchup.canPlay(ch, pick.show, now)) flash = Flash(null, "Nicht im Archiv verfügbar")
            else { playArchive(ch, pick.show, pick.offsetSec * 1000L, fromLive = true); flash = Flash(PIcon.Replay, "−" + step / 1000 + " s") }
        }
    }

    // T-178: the Archive page opened this channel for one show: play it from the archive (only if it is for this channel)
    LaunchedEffect(curItem?.id) {
        val want = AppNav.archiveShow
        val ch = curItem
        if (want != null && ch != null && want.first == ch.id) { AppNav.archiveShow = null; playArchive(ch, want.second) }
    }

    /** From the archive back to the live picture of the same channel. */
    fun backToLive() {
        val ch = curItem ?: return
        switchTo(ch, zapSrc)
        flash = Flash(PIcon.Play, "LIVE")
    }
    /** T-725: a jump of the timeline while the Live TV player shows the archive; true = it led to the live picture or an earlier show. */
    fun leavesShow(toMs: Long): Boolean {
        val a = cur.archive?.takeIf { it.fromLive } ?: return false
        val ch = curItem ?: return false
        val pv = archPrev
        when (CatchupSeekLogic.jump(a.prog.start, toMs, System.currentTimeMillis() / 1000, pv != null)) {
            CatchupSeekLogic.Jump.SEEK -> return false
            CatchupSeekLogic.Jump.LIVE -> { scrubTarget = -1L; turbo = 0; backToLive() }
            CatchupSeekLogic.Jump.PREVIOUS -> if (pv != null) playArchive(ch, pv, CatchupSeekLogic.inPrevious(pv, a.prog.start, toMs), fromLive = true)
        }
        return true
    }
    SideEffect { jumpOut[0] = ::leavesShow }

    // Called by the player when a movie/episode has ended (always with the latest state)
    val onEnded by rememberUpdatedState({
        val ch = curItem
        if (endGuard != cur.url) {
            endGuard = cur.url
            if (cur.archive != null && ch != null) {
                // Archive: continue seamlessly with the next show, otherwise back to the live picture
                val nx = archNext
                if (nx != null) playArchive(ch, nx, fromLive = rewound) else backToLive()
            } else if (!cur.live && hasNext && AppSettings.autoNext && !nextDismissed) autoEpisode(epList[epIdx + 1])
            // #224: a movie or an episode that ended with nothing to play next: back to the page it was started from (as Back does)
            else if (!cur.live) onBack()
        }
    })

    var lastBackAt by remember { mutableLongStateOf(0L) }
    fun handleBack() {
        // Duplicate back events (key + system) must not first close the menu and right after that the stream
        val now = System.currentTimeMillis()
        if (now - lastBackAt < 350) return
        lastBackAt = now
        when {
            scrubTarget >= 0 -> scrubTarget = -1L
            panel != Panel.NONE -> closePanel()
            // Guide: own back step (show → channel → category → close)
            showGuide -> GuideBack.handler?.invoke() ?: run { showGuide = false }
            showCats -> showCats = false
            showChannels -> showChannels = false
            controls -> controls = false
            showNextCard -> nextDismissed = true
            cur.archive != null && curItem != null -> backToLive()
            else -> onBack()
        }
    }

    BackHandler { handleBack() }

    // Phone search shows what is playing now (also after switching / next episode)
    LaunchedEffect(cur) { RemoteHub.nowTitle = cur.title; RemoteHub.nowLive = cur.live; RemoteHub.nowItem = cur.itemId }
    /** Opens the address directly (no live buffer), with the subtitle chosen earlier for a title. false = unknown format. */
    fun openDirect(playUrl: String, startMs: Long): Boolean {
        val item = if (cur.live) null else SubSearch.item(ctx, playUrl, subKey())
        // T-379e: only an HLS live channel whose earlier playbacks stalled repeatedly near the live edge; everything else is unchanged
        val edgeMs = if (cur.live && cur.archive == null && HlsLogic.isHls(playUrl)) LiveEdgeLogic.memory.offsetFor(PlaybackSummaryLogic.tagOf(cur.itemId)) else -1L
        if (edgeMs > 0L) Diag.note(LiveEdgeLogic.line(edgeMs))
        return openStream(player, playUrl, startMs, item, edgeMs)
    }

    /** T-543: a new connection starts now. */
    fun linkOpened() { link[0] = System.currentTimeMillis(); link[1] = 0L }

    /** T-543: goes on at the new address of the portal: live at the live picture, a title at its place; paused stays paused. */
    fun openRenewed(fresh: String) {
        resolvedUrl = fresh
        val play = player.playWhenReady
        val slept = sleepExpired
        val at = if (cur.live && cur.archive == null) C.TIME_UNSET else StallReconnectLogic.resumeAt(player.currentPosition)
        val ok = LiveTimeshift.reconnectAt(ctx, player, fresh) || openDirect(fresh, at)
        if (!play) { player.playWhenReady = false; sleepExpired = slept }   // opening a stream switches playback on
        linkOpened()
        if (!ok) { msg = PlayerLogic.MSG_FORMAT; buffering = false; stuck = true }
    }

    /** T-543 (S6-11): the reason of a planned reconnect is still there ([e] = the error it was planned for). */
    fun stillBroken(fault: LiveRecoverLogic.Fault, e: PlaybackException?) =
        LiveRecoverLogic.stillBroken(fault, player.playbackState, e != null && player.playerError === e)

    /**
     * T-222, T-543: [run] after a pause, but only on the stream and for the fault it was planned for: not after a zap, a source
     * change or "Try again", and not when the picture is back already.
     */
    fun planReconnect(delayMs: Long, fault: LiveRecoverLogic.Fault, e: PlaybackException?, run: () -> Unit) {
        val forUrl = cur.url; val forTick = openTick; val n = ++plan[0]
        h.postDelayed({ if (n == plan[0] && cur.url == forUrl && openTick == forTick && stillBroken(fault, e)) run() }, delayMs)
    }

    /**
     * T-543 (#504): one round of an automatic reconnect. [direct] reconnects to the address in use, as every stream always did. A portal
     * item asks for a new address instead and goes on there; without an address the round has failed and the next one follows,
     * with the pauses and the number of a playback error (a stall: with the next round of the watchdog).
     */
    fun reconnect(round: Int, fault: LiveRecoverLogic.Fault, e: PlaybackException? = null, restart: Boolean = false, direct: () -> Unit) {
        if (opening[0] || !BackgroundReleaseLogic.mayReconnect(LiveTimeshift.parked, foreground)) return
        if (!PortalRetryLogic.renew(StalkerLogic.isItem(cur.url), LiveTimeshift.buffer, round)) { linkOpened(); direct(); return }
        val forUrl = cur.url; val forTick = openTick
        buffering = true
        renewal.ask(forUrl, restart, { cur.url == forUrl && openTick == forTick && stillBroken(fault, e) }) { fresh ->
            val liveNow = cur.live && cur.archive == null
            val maxTries = PlaybackTuningLogic.errorRetries(PlaybackPrefs.retryLevel, liveNow)
            if (fresh != null) openRenewed(fresh)
            else if (fault == LiveRecoverLogic.Fault.STALLED) {}
            else if (retries < maxTries) {
                retries++
                if (LiveRecoverLogic.showMessage(liveNow, retries, 0)) {
                    msg = if (liveNow) "Verbindung unterbrochen – neuer Versuch ($retries)" else "Verbindung unterbrochen – neuer Versuch ($retries/$maxTries)"
                    if (PlayerRecoveryLogic.offerEarly(liveNow, readyOnce, retries, maxTries)) stuck = true
                }
                planReconnect(LiveRecoverLogic.retryDelayMs(liveNow, retries, 0), fault, e) { reconnect(retries, fault, e, direct = direct) }
            } else if (switchSource("Quelle gestört", sameFirst = true)) { pError = false; msg = null }
            else { msg = STALKER_NO_ADDRESS; buffering = false; stuck = true }
        }
    }

    DisposableEffect(Unit) {
        // If the player hangs in buffering for a long time (dead connection without an error): reconnect up to twice, then offer the choices (T-489)
        val tick = object : Runnable {
            override fun run() {
                saveProgress(fromTick = true)
                preloadNext()
                val nowT = System.currentTimeMillis()
                // T-543: a portal that does not answer a reconnect is a stall as well; the player itself is stopped then
                val asking = renewal.running
                if (player.playWhenReady && (asking || (player.playbackState == Player.STATE_BUFFERING && !pError))) {
                    // Live: reconnect without limit (like a receiver), movie/series: twice (T-222: from "Automatic retries")
                    val wdMax = PlaybackTuningLogic.watchdogTries(PlaybackPrefs.retryLevel)
                    if (stallWatch[0] == 0L) stallWatch[0] = nowT
                    else when (PlayerRecoveryLogic.onStall(cur.live, nowT - stallWatch[0], stallWatch[1].toInt(), wdMax)) {
                        PlayerRecoveryLogic.Stall.WAIT -> {}
                        PlayerRecoveryLogic.Stall.GIVE_UP -> if (!stuck) {
                            Diag.note("Playback stalled: no data after " + stallWatch[1] + " reconnects")
                            msg = PLAYER_STALLED; stuck = true
                        }
                        PlayerRecoveryLogic.Stall.RECONNECT -> {
                            stallWatch[1]++; stallWatch[0] = nowT
                            val wdTries = stallWatch[1]
                            msg = if (cur.live) "Verbindung hängt – neuer Versuch ($wdTries)" else "Verbindung hängt – neuer Versuch ($wdTries/$wdMax)"
                            val liveNow = cur.live && cur.archive == null
                            // T-543: a channel that never started, or a stall without an end, offers the buttons; the rounds go on
                            if (PlayerRecoveryLogic.offerEarly(liveNow, readyOnce, wdTries.toInt(), PlaybackTuningLogic.errorRetries(PlaybackPrefs.retryLevel, liveNow))) stuck = true
                            val step = LiveRecoverLogic.stallStep(liveNow, LiveTimeshift.buffer != PortalRetryLogic.Buffer.NONE, link[1] != 0L, nowT - link[0])
                            fun direct() {
                                if (step == LiveRecoverLogic.StallStep.RESTART) player.stop()   // S6-06: prepare() does nothing while it buffers
                                if (cur.live && cur.archive == null) LiveTimeshift.reconnect(player) else reconnectStalled(player)
                            }
                            when {
                                asking -> {}   // the running request is the reconnect
                                step == LiveRecoverLogic.StallStep.KEEP -> direct()
                                else -> reconnect(wdTries.toInt(), LiveRecoverLogic.Fault.STALLED) { direct() }
                            }
                        }
                    }
                    // T-674: with the live buffer the player only stalls; the refusal reaches the buffer's connection
                    if (cur.live && cur.archive == null && LiveTimeshift.limited) msg = LiveRecoverLogic.MSG_IN_USE
                } else {
                    stallWatch[0] = 0L
                    if (player.playbackState == Player.STATE_READY) stallWatch[1] = 0L
                }
                h.postDelayed(this, 5000)
            }
        }
        fun showInfo(w: Int, hh: Int) {
            if (w <= 0 || hh <= 0) return
            if (cur.live) {
                // Live: remember picture size and frame rate per channel (shown in the channel list)
                val lf = player.videoFormat
                // T-532: the picture of an own fallback channel says nothing about this channel
                if (cur.url !in liveSources.second) LiveQuality.put(ctx, cur.itemId, qualityName(maxOf(hh, w * 9 / 16)), if (lf != null && lf.frameRate > 0) Math.round(lf.frameRate) else 0)
                return
            }
            val q = qualityName(maxOf(hh, w * 9 / 16))
            val prev = QualityStore.get(cur.itemId)
            if (prev == null || rankQ(q) > rankQ(prev)) QualityStore.put(ctx, cur.itemId, q)
            val key = cur.url + "|" + q
            if (infoFor == key) return
            infoFor = key
            val vf = player.videoFormat
            val fps = if (vf != null && vf.frameRate > 0) " · ${Math.round(vf.frameRate)} fps" else ""
            val vc = codecName(vf?.sampleMimeType)
            val codec = if (vc.isBlank()) "" else " · $vc"
            val af = player.audioFormat
            val au = if (af != null) " · " + (codecName(af.sampleMimeType).ifBlank { "Audio" }) + (if (af.channelCount > 0) " " + channelLabel(af.channelCount) else "") else ""
            info = "${w}×${hh}  ·  $q$codec$fps$au"
            val b = ArrayList<String>()
            b.add(q)
            if (vc.isNotBlank()) b.add(vc)
            if (af != null && af.channelCount > 2) b.add(channelLabel(af.channelCount))
            badges = b
        }
        val l = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                pError = true
                zapFrame.clear()   // T-676: the message of the failed channel has to be readable
                val readyBefore = readySince   // R-05: the stable-start time, needed to count ends
                readySince = 0L
                val status = httpStatusOf(e)
                Diag.report("Playback: " + e.errorCodeName + (if (status > 0) " (HTTP $status)" else ""), DiagLogic.channelTag(cur.itemId))
                val decoder = e.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                    e.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                    e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                    e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
                // Chosen audio track cannot be decoded on this device/output: do not give up, switch the track
                // and keep playing (picture and position stay). Never discard the whole source just because the audio fails.
                if (decoder && audioFallback()) return
                val liveNow = cur.live && cur.archive == null
                // R-05: the queued copy of T-267 could not open (a panel that frees the old connection late): a live end, not a dead link
                if (LiveCopyLogic.errorIsLiveEnd(liveNow, player.hasNextMediaItem(), e.errorCode)) {
                    liveEnds = LiveRecoverLogic.nextEnds(liveEnds, readyBefore, System.currentTimeMillis())
                    if (liveEnds <= LiveRecoverLogic.MAX_ENDS) {
                        Diag.note(LiveCopyLogic.copyErrorNote())
                        if (liveEnds > LiveRecoverLogic.SILENT_TRIES) msg = "Stream beendet – verbinde neu …"
                        planReconnect(800L, LiveRecoverLogic.Fault.ERROR, e) { reconnect(liveEnds, LiveRecoverLogic.Fault.ERROR, e) { LiveTimeshift.reconnect(player) } }
                        return
                    }
                }
                // T-222: limit from Settings > Player > "Automatic retries" (normal = 50 live, 3 otherwise, as before)
                val maxTries = PlaybackTuningLogic.errorRetries(PlaybackPrefs.retryLevel, liveNow)
                // T-379b: a 403 on a third-party host (public list) is no connection limit: one retry with a browser User-Agent, no 28 s loop
                // T-543 (S4-03): a portal stream is judged by the address the portal gave and counts as the own provider
                val (cleanUrl, listHeaders) = StreamHeaderLogic.split(PortalRetryLogic.judged(cur.url, resolvedUrl))
                val streamHost = PlayerUaLogic.hostOf(cleanUrl)
                val providerHost = PortalRetryLogic.ownProvider(cur.url, PlayerUaHttp.sources(ctx))
                fun again() { if (liveNow) LiveTimeshift.reconnect(player) else player.prepare() }
                val listUa = listHeaders.containsKey("User-Agent")
                val typedUa = PlayerUaLogic.usesCustom(cleanUrl, PlayerUaHttp.sources(ctx))   // T-628: the user's own identifier counts
                if (!typedUa && StreamAccessLogic.shouldBrowserRetry(status, providerHost, listUa, streamHost, browserTried == cur.url) && streamHost != null) {
                    browserTried = cur.url
                    BrowserUa.set(streamHost, StreamAccessLogic.BROWSER_UA)
                    Diag.note("HTTP 403 on a third-party host (" + StreamAccessLogic.hostTag(streamHost) + "): one retry with a browser User-Agent")
                    planReconnect(250L, LiveRecoverLogic.Fault.ERROR, e) { linkOpened(); again() }
                    return
                }
                val limitTry = LiveRecoverLogic.limitRetry(liveNow, status, retries, providerHost)
                limitWait = limitTry
                // T-532: a channel without any picture does not use up all retries when there is another source
                if (liveNow && !limitTry && !decoder && LiveFallbackLogic.startFailed(readyOnce, retries) && DeviceCaps.online(ctx) &&
                    switchSource("Quelle gestört", sameFirst = true)) { pError = false; msg = null; return }
                if (retries < maxTries && (!isPermanentHttp(status) || limitTry) && !decoder) {
                    retries++
                    // T-093: live hiccups are first retried quietly and at once (only the loading circle shows); the message
                    // appears only when the break lasts. Falling behind the live window jumps back to the live picture at once.
                    // T-379b: "Connection lost" only for network errors; an answer with an HTTP status gets a neutral text
                    val inUse = LiveRecoverLogic.inUseHint(liveNow, status, retries, providerHost, limitTry)   // T-674
                    if (inUse || LiveRecoverLogic.showMessage(liveNow, retries, e.errorCode)) {
                        msg = if (inUse) LiveRecoverLogic.MSG_IN_USE else if (status > 0) "Serverfehler ($status) – neuer Versuch ($retries)"
                            else if (liveNow) "Verbindung unterbrochen – neuer Versuch ($retries)" else "Verbindung unterbrochen – neuer Versuch ($retries/$maxTries)"
                        // T-543 (S6-03): a channel that never started offers the buttons with the first message; the retries go on
                        if (PlayerRecoveryLogic.offerEarly(liveNow, readyOnce, retries, maxTries)) stuck = true
                    }
                    // Live: keep trying with a growing pause (at most 10 s), and back to the live picture.
                    // T-222: only for the stream that failed; after a zap or a source change in the meantime it does nothing.
                    planReconnect(LiveRecoverLogic.errorDelayMs(liveNow, retries, e.errorCode, status, providerHost, limitTry), LiveRecoverLogic.Fault.ERROR, e) {
                        reconnect(retries, LiveRecoverLogic.Fault.ERROR, e) { again() }
                    }
                } else {
                    // Finally failed: remember the link (only if the link is the cause) and try another source
                    // T-379b: one report line (no address, no header values); a browser value that did not help is forgotten
                    Diag.note(StreamAccessLogic.reportLine(status, providerHost, StreamAccessLogic.uaSource(listUa, streamHost, providerHost), StreamHeaderLogic.namesOf(listHeaders), streamHost))
                    if (status == 403 && browserTried == cur.url) BrowserUa.clear(streamHost)
                    if (cur.archive == null && DeadLinkLogic.counts(status, decoder, DeviceCaps.online(ctx))) DeadLinks.fail(ctx, cur.url, DeadLinkLogic.permanent(status))
                    if (switchSource(if (decoder) "Format nicht abspielbar" else "Quelle gestört", sameFirst = !decoder)) { pError = false; msg = null }
                    else if (cur.archive != null) { msg = "Diese Sendung ist im Archiv des Anbieters nicht abrufbar.  Zurück = Live-Sender."; stuck = true }
                    else { msg = Lang.tr(playbackErrorText(e.errorCode, status, cur.live, TlsFallback.isHostMismatch(e), thirdParty = !providerHost)) + "  " + Lang.tr("Zurück mit der Zurück-Taste."); failed = msg.orEmpty() to HelpLinkLogic.playerCode(e.errorCode, status, TlsFallback.isHostMismatch(e), thirdParty = !providerHost); if (SimplePlayer.on) boomerFail = true; stuck = true }
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                pState = state
                if (state == Player.STATE_BUFFERING || state == Player.STATE_READY) pError = false
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    msg = null; retries = 0; boomerFail = false; stuck = false; limitWait = false
                    if (readySince == 0L) readySince = System.currentTimeMillis()
                    if (player.duration > 0 && player.currentPosition < player.duration - 3000) endGuard = ""
                    if (!readyOnce) { readyOnce = true; DeadLinks.ok(ctx, cur.url) }
                    noteHistory()
                    link[1] = 1L
                    if (bufSession[0] == 0L) bufSession[0] = System.currentTimeMillis()
                }
                // Stutter: rebuffering in the middle of playback, not right after seeking
                if (state == Player.STATE_BUFFERING && readyOnce && player.playWhenReady &&
                    System.currentTimeMillis() - lastSeekT > 4000
                ) {
                    val now = System.currentTimeMillis()
                    stalls = StallLogic.add(stalls, now)
                    if (StallLogic.tooMany(stalls, now)) {
                        bufSession[1] = 1L
                        // Automatic: enlarge the buffer for the next playback (slow internet)
                        val before = AppSettings.bufferLearned
                        AppSettings.learnBuffer(ctx)
                        if (AppSettings.bufferLearned != before) notice = "Ruckelt – Puffer wird beim nächsten Start größer"
                        // T-222: a live channel switches only when the viewer turned that on; otherwise it reconnects as before
                        if (!cur.live) switchSource("Ruckelt") else if (!switchSource("Ruckelt")) stalls = emptyList()
                    }
                }
                if (state == Player.STATE_ENDED) {
                    // Live stream ended by the server (common with IPTV): reconnect immediately instead of stalling.
                    // T-093: the limit counts ends in a row only; after a minute of clean playback it starts again, so a
                    // provider that ends streams every few minutes no longer stops the channel after some hours.
                    if (cur.live && cur.archive == null) liveEnds = LiveRecoverLogic.nextEnds(liveEnds, readySince, System.currentTimeMillis())
                    readySince = 0L
                    if (cur.live && cur.archive == null && liveEnds <= LiveRecoverLogic.MAX_ENDS) {
                        // T-093: a single end is reconnected quietly (only the loading circle); the text only when it repeats
                        if (liveEnds > LiveRecoverLogic.SILENT_TRIES) {
                            msg = "Stream beendet – verbinde neu …"
                            if (PlayerRecoveryLogic.offerEarly(true, readyOnce, liveEnds, LiveRecoverLogic.MAX_ENDS)) stuck = true   // T-543
                        }
                        // T-222: not on a channel the viewer switched to in the meantime
                        planReconnect(800L, LiveRecoverLogic.Fault.ENDED, null) { reconnect(liveEnds, LiveRecoverLogic.Fault.ENDED) { LiveTimeshift.reconnect(player) } }
                    } else if (cur.live && cur.archive == null) {
                        // T-543 (S6-07): too many ends in a row: say so and offer the buttons, nothing reconnects any more
                        Diag.note("Live: the server ended the stream " + liveEnds + " times in a row, no more reconnects")
                        msg = PLAYER_STALLED; stuck = true
                    } else onEnded()
                }
            }
            override fun onRenderedFirstFrame() { zapFrame.onNewPicture() }
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) lastSeekT = System.currentTimeMillis()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                pWhenReady = playWhenReady
                focusTaken = !playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS
                if (playWhenReady) sleepExpired = false
                // T-686: with a queued episode the player pauses at the end instead of reporting STATE_ENDED
                else if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) onEnded()
            }
            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                focusPaused = playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
            }
            override fun onTracksChanged(tracks: Tracks) {
                if (ZapFrameLogic.hasNoPicture(!tracks.isEmpty, tracks.isTypeSelected(C.TRACK_TYPE_VIDEO))) zapFrame.onNewPicture()
                tracksVer++
                ensureAudio()
                silentAudioCheck()
                autoSubs()
                val vf = player.videoFormat
                if (vf != null) showInfo(vf.width, vf.height)
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAr = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                    videoPx = Triple(videoSize.width, videoSize.height, videoSize.pixelWidthHeightRatio)
                }
                showInfo(videoSize.width, videoSize.height)
            }
        }
        player.addListener(l)
        // T-379c: which audio decoder and which output path (PCM or passthrough, tunneling) this playback uses; each line once per stream
        val audioLog = object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            private fun once(line: String) { if (!PlayerHandover.isPreviewing(player) && audioLines.add(line)) Diag.note(line) }
            override fun onAudioDecoderInitialized(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                once(AudioCheckLogic.decoderLine(decoderName))
            }
            override fun onAudioTrackInitialized(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime, audioTrackConfig: androidx.media3.exoplayer.audio.AudioSink.AudioTrackConfig) {
                once(AudioCheckLogic.outputLine(AudioCheckLogic.encodingName(audioTrackConfig.encoding), audioTrackConfig.sampleRate, audioTrackConfig.tunneling, audioTrackConfig.offload))
            }
        }
        player.addAnalyticsListener(audioLog)
        // T-267: a copy of the playing live channel waits as the next item, so a server-side end continues without a gap
        val liveCopy = LiveCopy(player, h) { LiveCopyLogic.Channel(cur.live, cur.archive != null, StalkerLogic.isItem(cur.url)) }
        player.addListener(liveCopy)
        player.addListener(nextPreload)
        player.addAnalyticsListener(nextPreload.loads)
        tracksAgain[0] = { l.onTracksChanged(player.currentTracks) }
        applyTrackPrefs()
        h.postDelayed(tick, 5000)
        AppNav.playing = true
        RemoteHub.player = player
        onDispose {
            AppNav.playing = false
            // T-069e: count this playback for the automatic buffer (clean = long enough, no stutter)
            runCatching { AppSettings.bufferPlayback(ctx, BufferLogic.isClean(bufSession[0], System.currentTimeMillis(), bufSession[1] != 0L)) }
            if (RemoteHub.player === player) RemoteHub.player = null
            // Detail page remembers the last played episode (also after "Next episode")
            if (!cur.live && cur.archive == null) DetailReturn.set(cur.itemId, cur.season, cur.episode)
            saveProgress()
            h.removeCallbacksAndMessages(null)
            liveCopy.release()
            player.removeListener(liveCopy)
            player.removeListener(nextPreload)
            player.removeAnalyticsListener(nextPreload.loads)
            player.removeListener(l)
            player.removeAnalyticsListener(audioLog)
            // Stop first: the sound ends at once, even if the release takes a moment (T-051)
            runCatching { player.stop() }
            // T-342b (b4): kept for the next open when allowed (not on 1 GB boxes, not after an error, not while the app closes)
            val act = findActivity(ctx)
            DisplayRate.restore(act?.window)   // T-379f: Android 6 to 11 gets the system display mode back
            val visible = act != null && !act.isFinishing && act.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (!PlayerHandover.keep(ctx, built, player.playerError != null, visible)) player.release()
            // Release the buffer (a running recording keeps holding it)
            LiveTimeshift.stop()
        }
    }

    // Pauses when the app goes to the background (Home key, other dialog) and continues afterwards.
    val lifecycle = remember(ctx) { findActivity(ctx)?.lifecycle }
    DisposableEffect(player) {
        Pip.candidate = {
            val size = player.videoSize
            PipLogic.Candidate(player.isPlaying, size.width, size.height, pipRestricted())
        }
        onDispose { Pip.candidate = null }
    }
    LaunchedEffect(Pip.active) { if (Pip.active) { controls = false; panel = Panel.NONE; panelParent = Panel.NONE } }
    DisposableEffect(lifecycle) {
        var resumeAfter = false
        // T-157 (#209): after a while in the background the decoder is released (stop keeps playlist and position)
        var stopped = false
        var released = false
        val relH = Handler(Looper.getMainLooper())
        val releaseRun = Runnable {
            if (BackgroundReleaseLogic.shouldRelease(stopped, released, player.mediaItemCount)) {
                // T-543: a portal request of a reconnect ends as well, the return starts a new one
                runCatching { saveProgress(); renewal.cancel(); player.stop(); released = true; Diag.note(BackgroundReleaseLogic.releasedNote()) }
            }
        }
        // T-623 (S6-04): later the live buffer goes as well, it would download and write on for hours
        val bufferRun = Runnable {
            if (BackgroundReleaseLogic.shouldReleaseBuffer(stopped, released)) {
                runCatching { renewal.cancel(); if (LiveTimeshift.park(ctx)) Diag.note(BackgroundReleaseLogic.bufferReleasedNote()) }
            }
        }
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_START -> { foreground = true; stopped = false; relH.removeCallbacks(releaseRun); relH.removeCallbacks(bufferRun) }
                Lifecycle.Event.ON_STOP -> {
                    foreground = false; stopped = true
                    // T-706: closed from the small window, or the screen went off there: still playing, so pause now
                    if (player.playWhenReady) { resumeAfter = true; player.pause(); saveProgress() }
                    relH.postDelayed(releaseRun, BackgroundReleaseLogic.DELAY_MS)
                    relH.postDelayed(bufferRun, BackgroundReleaseLogic.BUFFER_DELAY_MS)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    // T-706: in the small window playback goes on
                    if (android.os.Build.VERSION.SDK_INT >= 26 && findActivity(ctx)?.isInPictureInPictureMode == true) saveProgress()
                    else {
                        resumeAfter = player.playWhenReady
                        player.pause()
                        saveProgress()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val failed = player.playerError != null
                    // T-157: the decoder was released in the background: prepare again (live: like after a network error)
                    val back = BackgroundReleaseLogic.onResume(released, cur.live, cur.archive != null)
                    if (back != BackgroundReleaseLogic.Resume.NONE) {
                        released = false; retries = 0
                        Diag.note(BackgroundReleaseLogic.resumeNote(back))
                        reconnect(1, LiveRecoverLogic.Fault.STOPPED) { if (back == BackgroundReleaseLogic.Resume.RECONNECT_LIVE) LiveTimeshift.reconnect(player) else player.prepare() }
                    }
                    // Return from standby/other app: if the player hangs after an error, reconnect
                    else if (player.playerError != null && resumeAfter) { retries = 0; reconnect(1, LiveRecoverLogic.Fault.ERROR, player.playerError) { player.prepare() } }
                    if (resumeAfter) {
                        resumeAfter = false
                        // T-576 (S7-07): in the live buffer the default position is where it was opened last
                        if (cur.live) when (LiveReturnLogic.onReturn(LiveTimeshift.active, back != BackgroundReleaseLogic.Resume.NONE || renewal.running || opening[0], failed, LiveTimeshift.behindMs(player))) {
                            LiveReturnLogic.Step.DEFAULT -> player.seekToDefaultPosition()
                            LiveReturnLogic.Step.LIVE -> LiveTimeshift.goLive(player)
                            LiveReturnLogic.Step.STAY -> {}
                        }
                        player.play()
                    }
                    ScreenAwake.apply()
                }
                else -> {}
            }
        }
        lifecycle?.addObserver(obs)
        onDispose { lifecycle?.removeObserver(obs); relH.removeCallbacks(releaseRun); relH.removeCallbacks(bufferRun) }
    }

    // T-737: the kill switch blocked the app while this plays: playback stops (nothing is loaded anyway, see NetGate)
    LaunchedEffect(player) {
        snapshotFlow { AppVpn.blocked }.drop(1).collect { if (it) player.pause() }
    }

    // Network is back (Wi-Fi drop, router restart): if the player hangs in an error, reconnect immediately
    DisposableEffect(Unit) {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                h.post {
                    if (player.playerError != null) {
                        retries = 0; stuck = false
                        msg = "Verbindung wieder da – lade neu …"
                        reconnect(1, LiveRecoverLogic.Fault.ERROR, player.playerError, restart = true) {
                            if (cur.live && LiveTimeshift.active) {   // T-576 (S7-07); opening switches playback on, paused stays paused
                                val play = player.playWhenReady; val slept = sleepExpired
                                LiveTimeshift.goLive(player)
                                if (!play) { player.playWhenReady = false; sleepExpired = slept }
                            } else {
                                if (cur.live) player.seekToDefaultPosition()
                                player.prepare()
                            }
                        }
                    }
                }
            }
        }
        val ok = cm != null && runCatching { cm.registerDefaultNetworkCallback(cb) }.isSuccess
        onDispose { if (ok) runCatching { cm?.unregisterNetworkCallback(cb) } }
    }
    // T-532: with the switch on, a channel that does not start or whose picture stands moves on. Zapping, pausing and a
    // source change restart the timers. A running retry after 401/403 (limitWait) and a lost network are waited out.
    LaunchedEffect(cur.url, openTick, readyOnce, pWhenReady, liveSwitch) {
        if (!liveSwitch || readyOnce || !pWhenReady) return@LaunchedEffect
        delay(LiveFallbackLogic.START_MS)
        if (!readyOnce && player.playWhenReady && !limitWait && DeviceCaps.online(ctx)) switchSource("Quelle gestört", sameFirst = true)
    }
    val waiting = readyOnce && pState != Player.STATE_READY
    LaunchedEffect(cur.url, openTick, waiting, pWhenReady, liveSwitch) {
        if (!liveSwitch || !waiting || !pWhenReady) return@LaunchedEffect
        delay(LiveFallbackLogic.HANG_MS)
        // a jump in the live buffer loads for a moment too
        while (System.currentTimeMillis() - lastSeekT < LiveFallbackLogic.HANG_MS) delay(1_000)
        if (player.playbackState != Player.STATE_READY && player.playWhenReady && !limitWait && DeviceCaps.online(ctx)) switchSource("Ruckelt")
    }
    // Keeping awake not possible: notice instead of silent failure
    var awakeWarn by remember { mutableStateOf(false) }
    LaunchedEffect(ScreenAwake.unavailable) {
        if (ScreenAwake.unavailable) { awakeWarn = true; delay(8000); awakeWarn = false }
    }

    // Bulgarian subtitles: when none is stored for this title and the stream brings none, search and attach one by itself
    val autoSubKey = subKey()
    LaunchedEffect(autoSubKey) {
        if (cur.live || !SubSearch.autoWanted() || SubSearch.saved(ctx, autoSubKey) != null) return@LaunchedEffect
        // Subtitles switched off by hand for this title: leave it that way
        TrackMemory.get(ctx, cur.itemId)?.let { if (it.second == null) { notice = "Bulgarian subtitles: off for this title (chosen earlier)"; return@LaunchedEffect } }
        // Wait until the stream plays, so that its own subtitle tracks are known
        var waited = 0
        while (player.playbackState != Player.STATE_READY) { delay(500); waited++; if (waited > 120) return@LaunchedEffect }
        val own = player.currentTracks.groups.any { g ->
            g.type == C.TRACK_TYPE_TEXT && (0 until g.length).any { TrackLogic.guess(g.getTrackFormat(it).language, g.getTrackFormat(it).label) in setOf("bg", "bul") }
        }
        if (own) return@LaunchedEffect
        val q = SubSearchLogic.query(cur.title, cur.tmdbId, cur.season, cur.episode, "bg", "bg")
        notice = "Bulgarian subtitles: searching \u201e${q.title}\u201c \u2026"
        val (s, why) = SubSearch.auto(ctx, autoSubKey, q)
        if (s == null) { if (why != null && subKey() == autoSubKey) notice = "Bulgarian subtitles: $why"; return@LaunchedEffect }
        if (subKey() == autoSubKey && SubSearch.attach(player, s)) notice = Lang.tr("Untertitel geladen") + ": " + s.label
        else if (subKey() == autoSubKey) notice = "Bulgarian subtitles: could not be attached to the stream"
    }

    LaunchedEffect(cur.url, openTick) {
        loadControl.setOnDemand(!cur.live || cur.archive != null)
        loadControl.isMovie = !cur.live && cur.archive == null   // T-719: movie or episode, for the larger read-ahead
        tsSplice.on = cur.live && cur.archive == null
        readyOnce = false; stalls = emptyList()
        stuck = false; stallWatch.fill(0L)
        limitWait = false
        retries = 0; msg = null; boomerFail = false; buffering = true; segs = emptyList(); pos = if (rewound) cur.startMs else 0; dur = 0; buffered = 0
        infoFor = ""; info = null; badges = emptyList(); nextDismissed = false
        if (cur.live) bannerTick++
        scrubTarget = -1L
        liveEnds = 0; readySince = 0L
        leaveSoftwareDecoder()   // T-674
        // Recording of another channel keeps running: this needs a second connection to the provider
        if (cur.live && Recorder.active.any { it.running && it.channelId != cur.itemId }) notice = "Aufnahme läuft weiter – dafür braucht dein Anbieter 2 gleichzeitige Verbindungen"
        val loaded = player.currentMediaItem?.localConfiguration?.uri?.toString()
        // Stalker portal: fetch the real address from the portal only now (it is valid only briefly)
        renewal.cancel()   // T-543: a reconnect of the stream before
        opening[0] = StalkerLogic.isItem(cur.url)
        val askedFor = cur.url
        val playUrl = if (StalkerLogic.isItem(cur.url)) StalkerApi.resolve(ctx, cur.url) else cur.url
        opening[0] = false
        if (playUrl == null) {
            // T-489: the stream before must not go on under the name of this title
            LiveTimeshift.stop(); player.stop(); player.clearMediaItems()
            msg = STALKER_NO_ADDRESS; buffering = false; stuck = true
            zapFrame.clear()
            return@LaunchedEffect
        }
        resolvedUrl = playUrl; resolvedFor = askedFor
        zapFrame.awaitCapture()   // T-676: the old picture is copied before the player lets go of it
        ChannelOpenPerf.mark(ChannelOpenPerfLogic.RESOLVED)   // T-342b (b1): test builds only
        if (cur.live && cur.archive == null && (LiveTimeshift.wanted(playUrl) || Recorder.isRecording(cur.itemId))) {
            // Live via the buffer on the device (rewind; with a running recording the same connection)
            if (!LiveTimeshift.start(ctx, player, playUrl)) {
                LiveTimeshift.stop()
                notice = "Zu wenig freier Speicher für den Live-Puffer"
                if (!openStream(player, playUrl, 0L)) { msg = PlayerLogic.MSG_FORMAT; buffering = false; stuck = true }
            }
        } else if (loaded != playUrl) {
            LiveTimeshift.stop()
            // Unknown format (e.g. without a matching module): notice instead of a crash
            if (!openDirect(playUrl, if (cur.startMs > 0) cur.startMs else 0L)) { msg = PlayerLogic.MSG_FORMAT; buffering = false; stuck = true }
        } else if (tookPending) {
            // T-342b (b3): the player already plays this address (taken from the Home preview). Its READY and first-frame events
            // happened before this screen listened, so the state is read from the player now; otherwise the spinner would stay.
            val st = PlayerHandoverLogic.afterTake(player.playbackState, player.isPlaying, player.playWhenReady)
            pState = st.playbackState; pWhenReady = st.playWhenReady; playing = st.playing; buffering = st.buffering
            if (st.readyOnce) {
                readyOnce = true
                if (readySince == 0L) readySince = System.currentTimeMillis()
                if (bufSession[0] == 0L) bufSession[0] = System.currentTimeMillis()
                DeadLinks.ok(ctx, cur.url)
                noteHistory()
            }
        }
        // T-676: nothing new was opened or it failed at once: no first frame will follow
        if (msg != null || loaded == playUrl) zapFrame.clear() else zapFrame.opened()
        tookPending = false
        // T-686: the queued episode brings no new track or size events of its own: audio, subtitles and stream info as for a new stream
        if (nextPreload.takeSwitched()) tracksAgain[0]?.invoke()
        linkOpened()
        if (readyOnce) link[1] = 1L   // taken from the Home preview: it plays already
    }
    // T-105: a small still picture of a live channel now and then (home "Live TV" cards show the last picture seen).
    // Only copies the picture on screen; playback is not touched. Not for archive (catch-up) playback.
    // T-270: display frame rate from the first frames' timestamps when the stream's format reports none
    remember(player) { FrameRateProbe.install(player) { stillView[0] } }
    // T-674 (#555): the picture stands while the sound goes on. Restart; if it happens again on this title, with the software decoder.
    val frozen = remember { FrozenPictureWatch() }
    val frozenTitle = "${cur.itemId}|${cur.season}|${cur.episode}|${cur.archive}"
    LaunchedEffect(frozenTitle, cur.url, openTick) { frozen.newStream(frozenTitle) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(FrozenPictureLogic.SAMPLE_MS)
            val surface = (stillView[0]?.videoSurfaceView as? android.view.SurfaceView)?.holder?.surface
            // Tunneled playback hands the frames to the hardware, the counter is not reliable there
            val tunneled = (player.trackSelectionParameters as? androidx.media3.exoplayer.trackselection.DefaultTrackSelector.Parameters)?.tunnelingEnabled == true
            val counters = player.videoDecoderCounters?.also { it.ensureUpdated() }
            val eligible = player.isPlaying && foreground && !tunneled && !opening[0] && !renewal.running && surface?.isValid == true &&
                player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)
            if (!frozen.sample(eligible, counters?.renderedOutputBufferCount ?: -1, player.currentPosition, System.currentTimeMillis())) continue
            val step = frozen.nextStep()
            if (step == null) continue
            val software = step == FrozenPictureLogic.Step.RESTART_SOFTWARE
            Diag.note(FrozenPictureLogic.reportLine(software))
            if (software) built.videoDecoders.software = true
            player.stop()   // releases the video decoder, the restart makes a new one
            reconnect(1, LiveRecoverLogic.Fault.STOPPED) { if (cur.live && cur.archive == null) LiveTimeshift.reconnect(player) else player.prepare() }
        }
    }
    LaunchedEffect(cur.itemId, cur.live, cur.archive) {
        if (!cur.live || cur.archive != null) return@LaunchedEffect
        delay(LiveStillLogic.CAPTURE_FIRST_MS)
        while (true) {
            val sv = stillView[0]?.videoSurfaceView as? android.view.SurfaceView
            if (sv != null && player.isPlaying) runCatching { LiveStills.captureSurface(ctx, sv, cur.itemId) }
            delay(LiveStillLogic.CAPTURE_EVERY_MS)
        }
    }
    suspend fun rest() = BackgroundRest.await { BackgroundRest.works(foreground, pState) }   // T-576 (S7-21)
    val nextNow by rememberUpdatedState(hasNext)   // T-556 (S6-13): the loop below runs for the whole player, not for one episode
    LaunchedEffect(Unit) {
        while (true) {
            if (!cur.live) {
                pos = player.currentPosition
                dur = player.duration.coerceAtLeast(0)
                buffered = player.bufferedPosition
                // Some servers never report the end: move to the next episode myself shortly before the end
                if (!cur.live && cur.archive == null && nextNow && AppSettings.autoNext && !nextDismissed && dur > 0 && dur - pos in 0..700L && player.isPlaying) onEnded()
            }
            delay(500)
            rest()
        }
    }
    LaunchedEffect(scrubStamp) {
        if (scrubTarget >= 0) {
            delay(450)
            val t = scrubTarget
            if (t >= 0) { player.seekTo(t); pos = t }
            scrubTarget = -1L
            turbo = 0
        }
    }
    LaunchedEffect(cur.url, hasDur) {
        if (!cur.live && cur.tmdbId > 0 && hasDur && AppSettings.skipIntro) segs = IntroDb.get(cur.tmdbId, cur.season, cur.episode, dur)
    }
    // Optional: skip the intro automatically
    LaunchedEffect(activeSeg) {
        val s = activeSeg
        if (s != null && AppSettings.autoSkipIntro && s.label.startsWith("Intro")) player.seekTo(s.end)
        // Credits start: go straight to the next episode (only if the credits time is known)
        if (s != null && AppSettings.autoSkipOutro && s.label.startsWith("Abspann") && hasNext && !nextDismissed && player.isPlaying) autoEpisode(epList[epIdx + 1])
    }
    // Skip button: visible for 10 s, then hidden. If the control bar is opened in that time (or afterwards while the section runs)
    // it appears again.
    var segVisible by remember { mutableStateOf(false) }
    LaunchedEffect(activeSeg) {
        segVisible = activeSeg != null
        if (activeSeg != null) { delay(10_000); segVisible = false }
    }
    // Skip: credits = straight to the next episode (hardly anyone wants to watch seconds of credits afterwards).
    // Then close the menu and restore focus, otherwise you got stuck in the menu.
    fun skipSeg(sg: Seg) {
        segVisible = false
        controls = false
        if (sg.label.startsWith("Abspann") && hasNext) playEpisode(epList[epIdx + 1]) else player.seekTo(sg.end)
        runCatching { rootFocus.requestFocus() }
    }
    // Episode title (TMDB, otherwise name from the playlist) for the overlay and control bar
    var epName by remember(cur.itemId, cur.season, cur.episode) { mutableStateOf<String?>(null) }
    var epBanner by remember { mutableStateOf(false) }
    LaunchedEffect(cur.itemId, cur.season, cur.episode) {
        if (cur.live || (cur.season <= 0 && cur.episode <= 0)) return@LaunchedEffect
        epBanner = false
        var name: String? = null
        if (cur.tmdbId > 0) name = runCatching { MetaRepo.season(cur.tmdbId, cur.season, null).firstOrNull { it.num == cur.episode }?.name }.getOrNull()
        if (name.isNullOrBlank()) {
            val t = epList.firstOrNull { it.season == cur.season && it.num == cur.episode }?.title?.trim()
            name = t?.takeIf { it.isNotBlank() && !Regex("[Ss]\\d{1,3}\\s*[Ee]\\d{1,4}").containsMatchIn(it) && !it.equals(seriesItem?.title, true) }
        }
        epName = name
        epBanner = true
        delay(5000)
        epBanner = false
    }
    LaunchedEffect(cur.url) {
        epg = emptyList()
        val it = curItem
        if (cur.live && it != null) {
            while (true) { epg = Epg.now(it); delay(60_000); rest() }
        }
    }
    // Hide the control bar after a configurable time without a key press. Every key press restarts the timer.
    LaunchedEffect(controls, panel, showChannels, showGuide, playing) {
        if (controls && panel == Panel.NONE && !showChannels && !showGuide && (playing || liveLook)) {
            snapshotFlow { interact }.collectLatest {
                delay(AppSettings.hideSec * 1000L)
                controls = false
            }
        }
    }
    LaunchedEffect(controls) { if (!controls) { lastPanel = Panel.NONE; focusSeek = false; ctrlLabel = "" } }
    val hasFocus = remember { booleanArrayOf(false) }   // T-543: the cursor is somewhere in the player
    suspend fun focusLayer() {
        delay(40)
        // Focus is tried up to 6 times: lists sometimes need a moment until the target is drawn.
        // Without focus the keys would go nowhere and the list seems "stuck".
        repeat(12) {
            val ok = runCatching {
                when {
                    panel != Panel.NONE -> panelFocus.requestFocus()
                    showGuide -> guideFocus.requestFocus()
                    showChannels && showCats -> catsFocus.requestFocus()
                    showChannels -> chanFocus.requestFocus()
                    controls -> (if (lastPanel != Panel.NONE) btn.getValue(lastPanel) else if (focusSeek && !cur.live) seekFocus else firstFocus).requestFocus()
                    stuck && !SimplePlayer.on -> stuckFocus.requestFocus()
                    else -> rootFocus.requestFocus()
                }
            }.getOrDefault(false)
            if (ok) return
            delay(70)
        }
    }
    LaunchedEffect(controls, panel, showChannels, showCats, showGuide) { focusLayer() }
    // T-543: the buttons of the message box now come and go while a channel is retried: whatever is open keeps its cursor. Only a cursor
    // that is gone with the buttons is placed again.
    LaunchedEffect(stuck) {
        delay(40)
        if (PlayerRecoveryLogic.takesFocus(panel != Panel.NONE || showChannels || showGuide || controls, hasFocus[0])) focusLayer()
    }
    // Channel list and TV guide close themselves when no key is pressed for a while.
    LaunchedEffect(showChannels) {
        if (showChannels) snapshotFlow { interact }.collectLatest { delay(15_000); showChannels = false }
    }
    LaunchedEffect(showGuide) {
        if (showGuide) snapshotFlow { interact }.collectLatest { delay(180_000); showGuide = false }
    }
    LaunchedEffect(showChannels) { if (!showChannels) inHeader = false }
    LaunchedEffect(sleepAt) {
        if (sleepAt > 0L) {
            delay((sleepAt - System.currentTimeMillis()).coerceAtLeast(0L))
            if (sleepAt > 0L) {
                sleepExpired = true   // the screen is released again (a plain pause keeps it on)
                player.pause()
                sleepAt = 0L; sleepIdx = 0
                flash = Flash(PIcon.Pause, "Sleep-Timer")
            }
        }
    }
    // Distance to the live picture: for HLS from the player, otherwise as the sum of the pause time
    LaunchedEffect(cur.url, cur.live) {
        behindSec = 0L
        while (cur.live) {
            delay(1000)
            rest()
            if (LiveTimeshift.active) { behindSec = LiveTimeshift.behindMs(player) / 1000; continue }
            val off = player.currentLiveOffset
            if (off != C.TIME_UNSET) behindSec = if (off > 3000) off / 1000 else 0L
            else if (!player.playWhenReady && player.playbackState == Player.STATE_READY) behindSec++
        }
    }
    // T-379d: a new stream for the quality line (the provider-host rule is the one of the error handling)
    LaunchedEffect(cur.itemId, cur.url) {
        PlaybackSummary.begin(cur.itemId, cur.live, PortalRetryLogic.ownProvider(cur.url, PlayerUaHttp.sources(ctx)), movie = !cur.live && cur.archive == null)
    }
    LaunchedEffect(cur.itemId, cur.url) { audioFixTries = 0; audioFallbacks = 0; audioChecks = 0; audioNoticed = false; audioLines.clear() }
    LaunchedEffect(cur.itemId) {
        triedUrls.clear()
        applyTrackPrefs()
    }
    // #146: a second picture switches tunneling off, closing it switches it on again
    LaunchedEffect(second != null, cur.live, PlaybackPrefs.tunneling) { applyTunneling() }
    LaunchedEffect(notice) { if (notice != null) { delay(5000); notice = null } }
    LaunchedEffect(digitBuf) {
        if (digitBuf.isNotEmpty()) { delay(1800); commitDigits() }
    }
    LaunchedEffect(flash) { if (flash != null) { delay(900); flash = null } }
    LaunchedEffect(info) { if (info != null) { delay(6000); info = null } }
    LaunchedEffect(bannerTick) { if (bannerTick > 0 && !controls) { banner = true; delay(4000); banner = false } }
    LaunchedEffect(miniTick) { if (miniTick > 0) { delay(1800); miniBar = false } }

    // T-715: a held OK or arrow runs its own function only while the picture is alone (MainActivity asks)
    val holdReady = remember { arrayOfNulls<() -> Boolean>(1) }
    SideEffect {
        val ready = { !stuck && !scoreDlg && LongOkLogic.armed(cur.live, cur.archive != null, controls, panel != Panel.NONE, showChannels, showGuide, digitBuf.isNotEmpty(), SimplePlayer.on) }
        holdReady[0] = ready
        RemoteNav.holdReady = ready
    }
    DisposableEffect(Unit) { onDispose { if (RemoteNav.holdReady === holdReady[0]) RemoteNav.holdReady = null } }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .onFocusChanged { hasFocus[0] = it.hasFocus }
            .focusRequester(rootFocus)
            .touchInteract { interact = System.currentTimeMillis() }   // T-224h (V4): touch keeps the bars open
            .onPreviewKeyEvent { e ->
                interact = System.currentTimeMillis()
                // Handle back ourselves: otherwise Compose first only removes the focus and the menu stays open
                if (e.key == Key.Back) {
                    if (e.type == KeyEventType.KeyUp) handleBack()
                    true
                } else false
            }
            .onKeyEvent { e ->
                // T-173 (#239): OK held in Live TV (nothing open): at the long-press time the overlay that the key down opened
                // is closed again, and the jump to the last channel runs when the key is released
                if (e.key == Key.DirectionCenter || e.key == Key.Enter) {
                    if (e.type == KeyEventType.KeyUp) {
                        val jump = LongOkLogic.jumpOnRelease(okArmed, okLong)
                        okArmed = false; okLong = false
                        if (jump) { controls = false; lastChannel(); return@onKeyEvent true }
                    } else if (e.type == KeyEventType.KeyDown) {
                        val rc = e.nativeKeyEvent.repeatCount
                        if (rc == 0) {
                            okLong = false
                            okArmed = LongOkLogic.armed(cur.live, cur.archive != null, controls, panel != Panel.NONE, showChannels, showGuide, digitBuf.isNotEmpty(), SimplePlayer.on)
                        } else if (okArmed && LongOkLogic.isLongPress(rc) && !okLong) {
                            okLong = true; controls = false
                        }
                        if (rc > 0 && okArmed) return@onKeyEvent true
                    }
                }
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                val k = e.key
                if (e.nativeKeyEvent.repeatCount > 0) {
                    if ((k == Key.DirectionLeft || k == Key.DirectionRight) && !liveLook && !controls && panel == Panel.NONE && !showChannels && !showGuide) {
                        repeatSeek(if (k == Key.DirectionRight) 1 else -1)
                    }
                    return@onKeyEvent (k == Key.DirectionLeft || k == Key.DirectionRight)
                }
                // Boomer mode (T-389): arrows and channel keys switch the channel, OK shows its name; in a movie OK pauses and Left / Right jump.
                // No menu ever opens, and keys that are not ours (volume) stay with the TV
                if (SimplePlayer.on) when (BoomerPlayerLogic.act(boomerKey(k), cur.live && cur.archive == null, LiveSettings.upIsNext)) {
                    BoomerPlayerLogic.Act.PREVIOUS -> { zap(-1); return@onKeyEvent true }
                    BoomerPlayerLogic.Act.NEXT -> { zap(1); return@onKeyEvent true }
                    BoomerPlayerLogic.Act.SHOW_NAME -> { bannerTick++; return@onKeyEvent true }
                    BoomerPlayerLogic.Act.IGNORE -> return@onKeyEvent true
                    BoomerPlayerLogic.Act.SYSTEM -> return@onKeyEvent false
                    BoomerPlayerLogic.Act.NORMAL -> {}
                }
                when {
                    k == Key.MediaPlayPause || k == Key.Spacebar -> { togglePlay(); true }
                    k == Key.MediaPlay -> { player.play(); true }
                    k == Key.MediaPause -> { player.pause(); true }
                    k == Key.MediaFastForward && !cur.live -> { stepSeek(1); true }
                    k == Key.MediaRewind && !cur.live -> { stepSeek(-1); true }
                    // Live with buffer: seek keys jump within the buffer (not beyond the live picture)
                    k == Key.MediaRewind && cur.live && LiveTimeshift.active -> { LiveTimeshift.seekBy(player, -step); flash = Flash(PIcon.Replay, "−" + step / 1000 + " s"); true }
                    k == Key.MediaFastForward && cur.live && LiveTimeshift.active -> { LiveTimeshift.seekBy(player, step); flash = Flash(PIcon.Forward, "+" + step / 1000 + " s"); true }
                    k == Key.MediaNext && liveLook -> { zap(1); true }
                    k == Key.MediaPrevious && liveLook -> { zap(-1); true }
                    // Remote channel keys P+ / P- (e.g. Sony PROG): next / previous channel. The "Up goes to the next channel"
                    // setting only affects Up / Down.
                    k == Key.ChannelUp && liveLook -> { zap(1); true }
                    k == Key.ChannelDown && liveLook -> { zap(-1); true }
                    k == Key.MediaNext && cur.archive != null -> { val ch = curItem; val nx = archNext; if (ch != null && nx != null) playArchive(ch, nx) else backToLive(); true }
                    k == Key.MediaPrevious && cur.archive != null -> { val ch = curItem; val pv = archPrev; if (ch != null && pv != null) playArchive(ch, pv); true }
                    k == Key.MediaNext && !cur.live && hasNext -> { playEpisode(epList[epIdx + 1]); true }
                    k == Key.MediaPrevious && !cur.live && hasPrev -> { playEpisode(epList[epIdx - 1]); true }
                    liveLook && panel == Panel.NONE && !showChannels && !showGuide && digitOf(k) >= 0 -> {
                        val d = digitOf(k)
                        if (digitBuf.isEmpty() && d == 0) lastChannel()
                        else if (digitBuf.length < 4) { digitBuf += d }
                        true
                    }
                    !liveLook && !controls && panel == Panel.NONE && !showChannels && !showGuide && digitOf(k) >= 0 && player.duration > 0 -> {
                        // Digit key jumps to 0–90 % of the movie
                        val n = digitOf(k)
                        player.seekTo(player.duration * n / 10)
                        flash = Flash(null, (n * 10).toString() + " %")
                        ping()
                        true
                    }
                    liveLook && digitBuf.isNotEmpty() && (k == Key.DirectionCenter || k == Key.Enter) -> { commitDigits(); true }
                    controls || panel != Panel.NONE || showChannels || showGuide -> false
                    // T-489: the buttons of the message box; at their ends Left and Right keep their meaning
                    stuck && (k == Key.DirectionLeft || k == Key.DirectionRight) && PlayerRecoveryLogic.movesFocus(k == Key.DirectionRight, stuckIndex, stuckChoices().size) -> false
                    else -> when (k) {
                        Key.DirectionLeft -> { if (liveLook) openChannels() else stepSeek(-1); true }
                        Key.DirectionRight -> { if (liveLook) { controls = false; showGuide = true } else stepSeek(1); true }
                        Key.DirectionCenter, Key.Enter -> {
                            val seg = activeSeg
                            if (showNextCard) { playEpisode(epList[epIdx + 1]); true }
                            else if (seg != null && segVisible && !SimplePlayer.on) { skipSeg(seg); true }
                            else if (liveLook) { controls = true; true }
                            // Like YouTube, Netflix & co.: during/shortly after seeking, OK confirms the target position and keeps playing
                            // instead of pausing (that happened because one wants to "confirm" the seek).
                            else if (scrubTarget >= 0) {
                                val t = scrubTarget
                                player.seekTo(t); pos = t
                                scrubTarget = -1L; turbo = 0
                                player.play()
                                true
                            }
                            else if (System.currentTimeMillis() - lastStepT < 1500L) {
                                if (!player.isPlaying) player.play()
                                true
                            }
                            else {
                                val was = player.isPlaying
                                togglePlay()
                                flash = Flash(if (was) PIcon.Pause else PIcon.Play, null)
                                if (was && !SimplePlayer.on) { focusSeek = false; controls = true }
                                true
                            }
                        }
                        Key.DirectionUp -> { if (liveLook) zap(LiveKeyLogic.zapStep(up = true, upIsNext = LiveSettings.upIsNext)) else { focusSeek = true; controls = true }; true }
                        Key.DirectionDown -> { if (liveLook) zap(LiveKeyLogic.zapStep(up = false, upIsNext = LiveSettings.upIsNext)) else { focusSeek = false; controls = true }; true }
                        Key.Menu -> { focusSeek = false; controls = true; true }
                        else -> false
                    }
                }
            }
            .focusable()
    ) {
        // ---------------------------------------------------------------- Video
        // Aspect ratio (in the shrunken guide picture always "Fit"). Zoom: picture area larger than the screen, centered;
        // 4:3: area in 4:3 aspect ratio, centered.
        val am = if (showGuide) 0 else aspect
        // T-676: also used for the still picture of the channel before, with the shape of that picture
        fun videoArea(videoAr: Float, videoPx: Triple<Int, Int, Float>): Modifier = if (showGuide) Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 24.dp).size(width = 400.dp, height = 225.dp).clip(RoundedCornerShape(DS.RadiusM))
        else when (am) {
            3, 4 -> {
                val z = if (am == 3) 1.15f else 1.33f
                Modifier.fillMaxSize().layout { m, c ->
                    val w = (c.maxWidth * z).toInt(); val hh = (c.maxHeight * z).toInt()
                    val pl = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, hh))
                    layout(c.maxWidth, c.maxHeight) { pl.place((c.maxWidth - w) / 2, (c.maxHeight - hh) / 2) }
                }
            }
            5 -> Modifier.align(Alignment.Center).fillMaxHeight().aspectRatio(4f / 3f)
            // #285: 16:9 area, and the picture at its own pixel size (never enlarged), both centered
            6, 7 -> Modifier.fillMaxSize().layout { m, c ->
                val (w, hh) = if (am == 6) AspectLogic.box169(c.maxWidth, c.maxHeight)
                    else AspectLogic.original(videoPx.first, videoPx.second, videoPx.third, c.maxWidth, c.maxHeight)
                val pl = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, hh))
                layout(c.maxWidth, c.maxHeight) { pl.place((c.maxWidth - w) / 2, (c.maxHeight - hh) / 2) }
            }
            // Issue 10: fit / crop / stretch are laid out here from the real video aspect ratio instead of relying on the resize
            // mode of the player view (which showed no difference); the view then only fills the area it gets
            in 0..2 -> if (videoAr > 0f) Modifier.fillMaxSize().layout { m, c ->
                val (w, hh) = AspectLogic.box(am, videoAr, c.maxWidth, c.maxHeight)
                val pl = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, hh))
                layout(c.maxWidth, c.maxHeight) { pl.place((c.maxWidth - w) / 2, (c.maxHeight - hh) / 2) }
            } else Modifier.fillMaxSize()
            else -> Modifier.fillMaxSize()
        }
        val videoMod = videoArea(videoAr, videoPx)
        // Area sized by the layout above: the view fills it exactly
        val sized = !showGuide && am in 0..2 && videoAr > 0f
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    this.player = player
                    stillView[0] = this   // T-105
                }
            },
            update = { v ->
                // apply only if something really changed (saves work on every redraw)
                val styleKey = "$am|$sized|${AppSettings.subSize}|${AppSettings.subColor}|${AppSettings.subBg}|${AppSettings.subEdge}"
                if (v.tag != styleKey) {
                    v.tag = styleKey
                    v.resizeMode = if (sized) AspectRatioFrameLayout.RESIZE_MODE_FILL else when (am) {
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        2, 5, 6, 7 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    applyStyle(v)
                }
            },
            modifier = if (dualSplit) Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(0.5f) else videoMod
        )
        // T-676 (#583): over the video, under everything else; the loading circle and the channel name stay on top
        zapFrame.bitmap?.takeIf { zapFrame.shown && msg == null && !dualSplit }?.let { still ->
            val picture = remember(zapFrame.serial) { still.asImageBitmap() }
            Image(picture, null, videoArea(zapFrame.ar, zapFrame.px), contentScale = ContentScale.FillBounds)
        }
        if (scoreDlg) ScoreOverlayDialog { scoreDlg = false }
        if (arrange) {
            val buf = LiveTimeshift.active
            val arch = Catchup.has(curItem)
            val canRec = cur.archive == null && TapLogic.tappable(resolvedUrl.ifEmpty { cur.url })
            PlayerButtonEditor(
                PlayerButtonsLogic.ALL.filter { PlayerButtonsLogic.offered(it, canRec, arch, liveAlts.size > 1) },
                back = buf || (arch && cur.archive == null), forward = buf
            ) { arrange = false }
        }
        second?.let { s2 ->
            SecondStream(
                s2, dualSplit, audioOnSecond,
                if (dualSplit) Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.5f)
                else pipModifier(),
                muted = !PlayerFocusBufferLogic.secondStreamAudible(audioOnSecond, focusPaused, focusTaken)
            )
        }
        // Phone/tablet (round 20): tap shows or hides the control bar, double-tap left/right seeks,
        // double-tap in the middle pauses. No effect on the TV (no touch).
        // T-224h (V3): on touch the detector restarts with the playing item and the seek step (zap() and the step were stale before)
        val touchUi = isTouch()
        Box(
            Modifier.fillMaxSize().pointerInput(cur.live, PlayerTouchLogic.gestureKey(touchUi, cur.itemId, step)) {
                detectTapGestures(
                    onTap = {
                        interact = System.currentTimeMillis()
                        when (PlayerTouchLogic.tapAction(touchUi, SimplePlayer.on, panel != Panel.NONE, showChannels, showGuide)) {
                            PlayerTouchLogic.TapAction.TOGGLE_CONTROLS -> controls = !controls
                            // T-224h (V5): a tap on the picture closes the open panel or the channel list
                            PlayerTouchLogic.TapAction.CLOSE_PANEL -> { panelParent = Panel.NONE; panel = Panel.NONE }
                            PlayerTouchLogic.TapAction.CLOSE_CHANNELS -> { showCats = false; showChannels = false }
                            PlayerTouchLogic.TapAction.NONE -> {}
                        }
                    },
                    onDoubleTap = { o ->
                        interact = System.currentTimeMillis()
                        val third = size.width / 3f
                        val dir = if (o.x < third) -1 else if (o.x > third * 2) 1 else 0
                        when {
                            SimplePlayer.on -> { if (dir != 0 && cur.live) zap(dir) }
                            dir == 0 -> togglePlay()
                            !cur.live -> stepSeek(dir)
                            LiveTimeshift.active -> { LiveTimeshift.seekBy(player, dir * step); flash = Flash(if (dir < 0) PIcon.Replay else PIcon.Forward, (if (dir < 0) "−" else "+") + step / 1000 + " s") }
                            else -> zap(dir)
                        }
                    }
                )
            }
        )

        // ---------------------------------------------------------------- Messages
        // On a phone the open bar reaches the middle of the picture: loading and errors move up
        val midAlign: Alignment = if (touchUi && controls) BiasAlignment(0f, if (liveLook) -0.2f else -0.45f) else Alignment.Center
        if (buffering && msg == null && !showGuide) {
            PlayerLoading(Modifier.align(midAlign)) { flash == null && scrubTarget < 0 }   // the short confirmation has the same place
        }
        // Hidden while the TV guide is open: the error box would sit on top of the guide (it comes back when the guide closes)
        msg?.takeIf { !SimplePlayer.on && !showGuide }?.let { m ->
            // T-481: a final error gets the QR code of the matching help page (TV) or a help button (touch); "retrying" gets neither
            val help = HelpLinkLogic.forPlayer(m, failed)
            // Stalker portal: what the portal answered (masked), so the cause can be found
            PlayerMessage(m, Modifier.align(midAlign), detail = if (m == STALKER_NO_ADDRESS) StalkerApi.lastDetail else "", big = true,
                action = if (stuck || (help != null && touchUi)) ({
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (stuck) RecoveryButtons(stuckChoices(), stuckFocus, { stuckIndex = it }) { c ->
                            when (c) {
                                PlayerRecoveryLogic.Choice.RETRY -> tryAgain()
                                PlayerRecoveryLogic.Choice.SOURCE -> openPanel(Panel.QUALITY)
                                PlayerRecoveryLogic.Choice.PREVIOUS_CHANNEL -> lastChannel()
                                PlayerRecoveryLogic.Choice.BACK -> handleBack()
                            }
                        }
                        if (help != null && touchUi) PillButton("Hilfe") { openHelp(ctx, help) }
                    }
                }) else null,
                side = if (help != null && !touchUi) ({ HelpQr(help, 180.dp) }) else null)
        }
        flash?.let { fl -> PlayerFlash(fl.icon, fl.text, Modifier.align(Alignment.Center)) }
        if (!cur.live) {
            ScrubCard({ scrubTarget }, { scrubStart }, { turbo }, Modifier.align(Alignment.Center))
        }
        if (AppSettings.showInfo && !showGuide && !cur.live && !controls) {
            info?.let {
                Text(
                    it, color = PT.T2, fontSize = DS.TextSmall, fontWeight = FontWeight.Medium, style = TNUM,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = PT.MarginX, top = PT.MarginY)
                        .playerSurface(DS.RadiusBadge).padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Episode title when an episode starts
        if (epBanner && !SimplePlayer.on && !controls && panel == Panel.NONE && !showGuide && !cur.live) {
            Column(
                Modifier.align(Alignment.TopStart).padding(start = PT.MarginX, top = PT.MarginY)
                    .widthIn(max = 640.dp).playerSurface(DS.RadiusKey).padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("Staffel " + cur.season + " · Folge " + cur.episode, color = PT.T2, fontSize = DS.TextHint, fontWeight = FontWeight.SemiBold)
                epName?.let { Text(it, color = Color.White, fontSize = DS.TextLead, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true) }
            }
        }

        // Mini timeline while seeking (when the control bar is not visible)
        if (!controls && !cur.live) {
            MiniSeekDock({ (miniBar || scrubTarget >= 0) && dur > 0 }, posNow, durNow, bufNow, segsNow)
        }

        // Below the title of an open control bar, not across it
        val msgTop = if (!controls) PT.MarginY else if (liveLook) 150.dp else if (touchUi) 176.dp else 196.dp
        notice?.takeIf { !SimplePlayer.on }?.let { n ->
            PlayerMessage(n, Modifier.align(Alignment.TopCenter).padding(top = msgTop + 48.dp), icon = AIcon.Info)
        }
        if (awakeWarn) {
            PlayerMessage("Bildschirm kann nicht wach gehalten werden – der Bildschirmschoner kann starten.", Modifier.align(Alignment.TopCenter).padding(top = msgTop))
        }

        if (digitBuf.isNotEmpty()) {
            Text(
                digitBuf, color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold, style = TNUM,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = PT.MarginY, end = PT.MarginX)
                    .playerSurface().padding(horizontal = 28.dp, vertical = 10.dp)
            )
        }

        // Short channel banner when switching
        if (banner && cur.live && !SimplePlayer.on && !controls && !showChannels && !showGuide) {
            LiveBanner(curItem, cur.title, if (curIdx >= 0) curIdx + 1 else 0, epg, Modifier.align(Alignment.BottomStart))
        }
        // The two messages without a retry never reach the error handler, so they end the simple player as well
        if (SimplePlayer.on) BoomerPlayerOverlay(
            cur.title, bannerTick, live = cur.live && cur.archive == null, paused = !pWhenReady, failed = boomerFail || stuck || msg == STALKER_NO_ADDRESS || msg == PlayerLogic.MSG_FORMAT,
            keys = BoomerPlayerKeys({ onBack() }, { togglePlay() }, { d -> if (cur.live) zap(d) else stepSeek(d) })
        )

        if (panel == Panel.SUBSTYLE) {
            val fg = Color(SubStyle.COLORS[AppSettings.subColor].second.toInt())
            val bg = Color(SubStyle.BGS[AppSettings.subBg].second.toInt())
            Text(
                "So sehen deine Untertitel aus", color = fg, fontSize = (22 * SubStyle.SIZES[AppSettings.subSize].second).sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp, end = 480.dp).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if ((AppSettings.clockOn || AppSettings.endOverlayOn) && !controls && panel == Panel.NONE) POverlays(posNow, durNow) { SPEEDS[speedIdx] }
        if (techOn || techPopup) PTechOverlay(player)

        askStill?.let { ep -> StillWatchingWindow({ askStill = null; onBack() }) { askStill = null; playEpisode(ep) } }   // T-727

        // ---------------------------------------------------------------- Skip & next episode
        val seg0 = activeSeg?.takeIf { segVisible || controls }
        if ((seg0 != null || showNextCard) && !SimplePlayer.on && panel == Panel.NONE && !showChannels && !showGuide) {
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = PT.MarginX, bottom = if (!controls) 84.dp else if (touchUi) 292.dp else 188.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Only ONE button: credits marker and "Next episode" show the same thing and are merged
                val outro = seg0 != null && seg0.label.startsWith("Abspann") && hasNext
                if (seg0 != null && !outro) PSkipPill(seg0.label + (if (!controls) "  (OK)" else "")) { skipSeg(seg0) }
                if (outro || (showNextCard && hasNext && !controls)) {
                    NextPill({ (dur - pos).coerceAtLeast(0L) }, AppSettings.autoNext && !still.wouldAsk(inputs(), AppSettings.stillWatching), !controls) { playEpisode(epList[epIdx + 1]) }
                }
            }
        }

        // ---------------------------------------------------------------- Control bar
        AnimatedVisibility(
            // No control bar under the TV guide: otherwise focus could slip from the guide into this menu
            visible = controls && !showGuide,
            modifier = Modifier.fillMaxSize(),
            // Weak device: no fade over the whole picture
            enter = if (DevicePerf.reduceVisuals) EnterTransition.None else fadeIn(tween(160)),
            exit = if (DevicePerf.reduceVisuals) ExitTransition.None else fadeOut(tween(120))
        ) {
            Box(Modifier.fillMaxSize()) {
                // Title (top left) – for live the info block at the bottom takes over
                if (!liveLook) {
                    val baseTitle = if (cur.season > 0 && cur.episode > 0) cur.title.substringBeforeLast(" S" + cur.season + "E" + cur.episode) else cur.title
                    Column(
                        Modifier.align(Alignment.TopStart).fillMaxWidth().playerHead(56.dp).padding(start = PT.MarginX, top = PT.MarginY, end = 360.dp, bottom = 64.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(baseTitle, color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = cur.archive != null)
                        cur.archive?.let { a ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PChip("Archiv", icon = AIcon.Catchup)
                                PChip(a.chTitle, raw = true)
                                PChip(dayLabel(a.prog.start) + "  " + hhmm(a.prog.start) + "–" + hhmm(a.prog.end), raw = true)
                            }
                        }
                        if (cur.season > 0 && cur.episode > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PChip("Staffel " + cur.season)
                                PChip("Folge " + cur.episode)
                            }
                            epName?.let { Text(it, color = PT.T2, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true) }
                        }
                    }
                }

                // T-420: the channel and its programme stand at the top left (before the badges, so LIVE at the top right stays on top)
                if (liveLook) {
                    Box(
                        Modifier.align(Alignment.TopStart).fillMaxWidth().playerHead(LIVE_FADE)
                            .padding(start = PT.MarginX, top = PT.MarginY, end = 220.dp, bottom = LIVE_FADE)
                    ) { LiveInfoBlock(curItem, cur.archive?.chTitle ?: cur.title, if (curIdx >= 0) curIdx + 1 else 0, epg) }
                }

                // Badges top right
                Row(
                    Modifier.align(Alignment.TopEnd).padding(end = PT.MarginX, top = PT.MarginY),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cur.live && Recorder.isRecording(cur.itemId)) PRecChip()
                    if (Incognito.on) PChip("Inkognito", icon = AIcon.EyeOff)
                    // T-222: read in its own scope; the value changes about once a second on HLS channels
                    if (cur.live) LiveChipSlot { behindSec }
                    else if (rewound) LiveChipSlot { cur.archive?.let { CatchupSeekLogic.behind(it.prog.start, posNow(), System.currentTimeMillis() / 1000) } ?: 0L }
                    else badges.forEachIndexed { i, b -> PChip(b, filled = i == 0 && b == "4K") }
                }

                val setLabel: (String) -> Unit = { ctrlLabel = it }
                // T-420: a live channel without subtitles only offers the sound
                val tracksName = if (cur.live && !hasSubtitles(player, tracksVer)) "Audio" else "Audio & Untertitel"

                // The live bar is only the keys and the recent channels: its dimming is smaller than the one of a film
                val fade = if (liveLook) LIVE_FADE else BAR_FADE
                // H11 (T-500): keys and timeline are one group, so Play / Pause is not filled while the cursor is elsewhere
                KeyGroup { keys -> Column(
                    // The dimming belongs to the bar, so the text at its top is readable on a bright picture too
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().then(keys).playerFoot(fade)
                        .padding(start = PT.MarginX, end = PT.MarginX, top = fade, bottom = if (liveLook || touchUi) PT.MarginY else PT.FilmMarginY)
                ) {
                    if (liveLook) {
                        // T-725: rewound through the archive: the timeline of the show, then the same keys as before
                        if (rewound) {
                            PSeekBar(
                                Modifier.fillMaxWidth().focusRequester(seekFocus),
                                pos = posNow, dur = durNow, buffered = bufNow, segs = segsNow, scrubbing = { scrubTarget >= 0 },
                                onFocus = {}, onDown = { runCatching { liveFirst.requestFocus() } },
                                onSeekKey = { stepSeek(it, fromBar = false) }, onRepeat = { repeatSeek(it) },
                                onTouchSeek = { x, w ->
                                    val t = TapSeekLogic.target(x, w, player.duration)
                                    if (t >= 0 && jumpOut[0]?.invoke(t) != true) { player.seekTo(t); pos = t; scrubTarget = -1L; turbo = 0; ping() }
                                }
                            )
                            PTimeRow(posNow, durNow) { cur.archive?.let { RewoundNote(it.prog, posNow) } }
                            Spacer(Modifier.height(8.dp))
                        }
                        // Recently watched channels (Up from the buttons): switch back with one press
                        else TimeshiftSection(player, curItem, { epg }, limitMs = LiveTimeshift.limitMs(), spaceLimited = { LiveTimeshift.spaceLimited }, catchup = cur.archive != null, open = { controls }) {
                            if (PlayerButtonPrefs.recent) RecentChannelsRow(liveAll, cur.itemId) { switchTo(it, zapSrc) }   // T-724
                        }
                        val fav = Library.isFav(cur.itemId)
                        LiveKeyRow(Modifier.onPreviewKeyEvent { e ->
                            if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) { controls = false; true } else false
                        }) {
                            // T-062: rewind and fast-forward first (fixed, only where they can work), then the buttons chosen in
                            // Settings > Live TV, "Settings" last. The channel list and the TV guide are on Left and Right.
                            val canBuf = LiveTimeshift.active
                            val hasCatchup = Catchup.has(curItem)
                            val seekBtn = canBuf || rewound || (hasCatchup && cur.archive == null)
                            val liveStepS = (step / 1000).toString()
                            val canRec = cur.archive == null && TapLogic.tappable(resolvedUrl.ifEmpty { cur.url })
                            val shownIds = PlayerButtonsLogic.withLive(PlayerButtonPrefs.live, rewound)
                                .filter { id -> PlayerButtonsLogic.offered(id, canRec, hasCatchup, liveAlts.size > 1) }
                            // The first button of the row takes the focus when the controls open
                            val firstBtn = if (seekBtn) "seekback" else shownIds.firstOrNull() ?: "menu"
                            fun firstMod(id: String): Modifier = if (id == firstBtn) Modifier.focusRequester(liveFirst) else Modifier
                            // T-224h (V1, V2): channel list and TV guide by button on touch (they are Left and Right on a remote)
                            if (touchUi) {
                                PDiscButton(label = "Senderliste", caption = "Senderliste", onLabel = setLabel, onClick = { controls = false; openChannels() }) {
                                    AppIcon(AIcon.Lists, it, size = 26.dp)
                                }
                                PDiscButton(label = "TV-Guide", caption = "TV-Guide", onLabel = setLabel, onClick = { controls = false; showGuide = true }) {
                                    AppIcon(AIcon.Grid, it, size = 26.dp)
                                }
                            }
                            if (seekBtn) {
                                PDiscButton(firstMod("seekback"), label = "$liveStepS Sekunden zurück", onLabel = setLabel, onClick = {
                                    if (rewound) stepSeek(-1, fromBar = false)
                                    else if (canBuf) { LiveTimeshift.seekBy(player, -step); flash = Flash(PIcon.Replay, "−$liveStepS s") } else rewindLive()
                                }) { PlayerIcon(PIcon.Replay, it) }
                            }
                            // T-224h (V15): pause and play by button on touch, where the live buffer can hold the picture
                            if (rewound || (touchUi && canBuf)) {
                                PDiscButton(label = if (playing) "Pause" else "Abspielen", onLabel = setLabel, onClick = { togglePlay() }) {
                                    PlayerIcon(if (playing) PIcon.Pause else PIcon.Play, it)
                                }
                            }
                            if (canBuf || rewound) {
                                PDiscButton(label = "$liveStepS Sekunden vor", onLabel = setLabel, onClick = {
                                    if (rewound) stepSeek(1, fromBar = false) else { LiveTimeshift.seekBy(player, step); flash = Flash(PIcon.Forward, "+$liveStepS s") }
                                }) { PlayerIcon(PIcon.Forward, it) }
                            }
                            for (id in shownIds) when (id) {
                                PlayerButtonsLogic.BACKLIVE -> PDiscButton(firstMod(id), label = "Zurück zu Live", caption = "Zurück zu Live", onLabel = setLabel, onClick = {
                                    if (rewound) { backToLive(); return@PDiscButton }
                                    if (LiveTimeshift.active) LiveTimeshift.goLive(player)
                                    else if (player.isCurrentMediaItemSeekable) player.seekToDefaultPosition()
                                    else { player.stop(); player.prepare() }
                                    player.play()
                                    behindSec = 0L
                                    controls = false
                                    flash = Flash(PIcon.Play, "LIVE")
                                }) {
                                    PlayerButtonIcon(id, it)
                                }
                                // Recording of the running show (from the buffer, without a second connection)
                                PlayerButtonsLogic.REC -> {
                                    val recOn = Recorder.isRecording(cur.itemId)
                                    PDiscButton(firstMod(id), label = if (recOn) "Aufnahme beenden" else "Aufnehmen", caption = if (recOn) "Aufnahme beenden" else "Aufnehmen", on = recOn, onLabel = setLabel, onClick = {
                                        val ch = curItem
                                        if (ch == null) flash = Flash(null, "Sender unbekannt")
                                        else if (recOn) { Recorder.stopFor(ctx, ch.id); flash = Flash(null, "Aufnahme beendet") }
                                        // T-576 (S7-06): buffer and address are still those of the channel before
                                        else if (!PlayedAddressLogic.fits(cur.url, resolvedFor)) {}
                                        else {
                                            val ok = LiveTimeshift.active || LiveTimeshift.start(ctx, player, resolvedUrl.ifEmpty { cur.url })
                                            val t = LiveTimeshift.tap
                                            val r = if (ok && t != null) Recorder.start(ctx, ch, Epg.current(epg), t) else null
                                            // T-612: a refusal and the FAT32 limit stay readable (the flash is gone after 0.9 s)
                                            if (r == null) notice = if (!ok) "Aufnahme nicht möglich: im internen Speicher sind weniger als 450 MB frei"
                                                else "Aufnahme nicht möglich: am Speicherort sind weniger als 300 MB frei"
                                            else if (Recorder.onRemovable(ctx)) notice = "Aufnahme gestartet. Auf einem Stick oder einer Karte mit FAT32 endet sie bei 4 GB."
                                            else flash = Flash(null, "Aufnahme gestartet")
                                        }
                                    }) { PlayerButtonIcon(id, it, recOn) }
                                }
                                PlayerButtonsLogic.FROMSTART -> PDiscButton(firstMod(id), label = "Von Anfang an", caption = "Von Anfang an", onLabel = setLabel, onClick = {
                                    val ch = curItem
                                    val e = Epg.current(epg)
                                    val back = cur.archive?.prog?.takeIf { rewound }   // T-725: this button stays in the Live TV player too
                                    if (ch != null && (back ?: e) != null) (back ?: e)?.let { playArchive(ch, it, fromLive = true) } else flash = Flash(null, "Kein Programm bekannt")
                                }) { PlayerButtonIcon(id, it) }
                                PlayerButtonsLogic.ARCHIVE -> PDiscButton(Modifier.focusRequester(btn.getValue(Panel.ARCHIVE)).then(firstMod(id)), label = "Archiv: verpasste Sendungen", caption = "Archiv", onLabel = setLabel, onClick = { openPanel(Panel.ARCHIVE) }) {
                                    PlayerButtonIcon(id, it)
                                }
                                // With own channel lists: choose where to (favorites or an own list); otherwise toggle favorite directly
                                PlayerButtonsLogic.FAV -> Box {
                                    var favMenu by remember { mutableStateOf(false) }
                                    PDiscButton(
                                        firstMod(id),
                                        label = if (ChannelLists.lists.isNotEmpty()) "Favoriten & Listen" else if (fav) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen", caption = "Favoriten", on = fav, onLabel = setLabel,
                                        onClick = { if (ChannelLists.lists.isNotEmpty() && curItem != null) favMenu = true else Library.toggleFav(ctx, cur.itemId) }
                                    ) { PlayerButtonIcon(id, it, fav) }
                                    val ci = curItem
                                    if (favMenu && ci != null) ChannelMenu(ci, null, null) { favMenu = false }
                                }
                                PlayerButtonsLogic.TRACKS -> PDiscButton(Modifier.focusRequester(btn.getValue(Panel.TRACKS)).then(firstMod(id)), label = tracksName, caption = tracksName, onLabel = setLabel, onClick = { openPanel(Panel.TRACKS) }) {
                                    PlayerButtonIcon(id, it)
                                }
                                // Live channel with several qualities: pick the stream (4K / Full HD / HD / SD)
                                PlayerButtonsLogic.QUALITY -> PDiscButton(Modifier.focusRequester(btn.getValue(Panel.QUALITY)).then(firstMod(id)), label = "Qualität", caption = "Qualität", onLabel = setLabel, onClick = { openPanel(Panel.QUALITY) }) {
                                    PlayerButtonIcon(id, it)
                                }
                                PlayerButtonsLogic.SCORE -> PDiscButton(firstMod(id), label = "Score-Overlay", caption = "Score-Overlay", on = SportAlerts.miniOn, onLabel = setLabel, onClick = { scoreDlg = true }) {
                                    PlayerButtonIcon(id, it)
                                }
                                // Not shown by default (they are in the player menu "Settings"), but the user can add them back
                                PlayerButtonsLogic.ASPECT -> PDiscButton(Modifier.focusRequester(btn.getValue(Panel.ASPECT)).then(firstMod(id)), label = "Bildformat", caption = "Bildformat", on = aspect != 0, onLabel = setLabel, onClick = { openPanel(Panel.ASPECT) }) {
                                    PlayerButtonIcon(id, it)
                                }
                                // Second stream (round 22): without a second picture channel selection, otherwise the menu with arrangement, audio and swap
                                PlayerButtonsLogic.SECOND -> PDiscButton(Modifier.focusRequester(btn.getValue(Panel.SECOND)).then(firstMod(id)), label = "Zusatzbild", caption = "Zusatzbild", on = second != null, onLabel = setLabel, onClick = {
                                    if (second == null) { pickSecond = true; controls = false; openChannels() } else openPanel(Panel.SECOND)
                                }) {
                                    PlayerButtonIcon(id, it)
                                }
                                PlayerButtonsLogic.EXTERNAL -> PDiscButton(firstMod(id), label = "Extern öffnen", caption = "Extern öffnen", onLabel = setLabel, onClick = { player.pause(); openExternal(ctx, PlayedAddressLogic.of(cur.url, resolvedFor, resolvedUrl), cur.title) }) {
                                    PlayerButtonIcon(id, it)
                                }
                            }
                            PDiscButton(Modifier.focusRequester(btn.getValue(Panel.MENU)).then(firstMod("menu")), label = "Einstellungen", caption = "Einstellungen", onLabel = setLabel, onClick = { openPanel(Panel.MENU) }) {
                                PlayerIcon(PIcon.Settings, it)
                            }
                        }
                        // T-495: the hints stand in the corner (below); this keeps the keys where they were
                        Spacer(Modifier.height(24.dp))
                    } else {
                        val stepS = (step / 1000).toString()
                        // T-471: Down from the timeline goes back to the key the focus came from
                        var lastKey by remember { mutableStateOf<FocusRequester?>(null) }
                        @Composable
                        fun Modifier.remembered(): Modifier {
                            val own = remember { FocusRequester() }
                            return focusRequester(own).onFocusChanged { if (it.isFocused) lastKey = own }
                        }
                        PSeekBar(
                            Modifier.fillMaxWidth().focusRequester(seekFocus),
                            pos = posNow, dur = durNow, buffered = bufNow, segs = segsNow,
                            scrubbing = { scrubTarget >= 0 },
                            onFocus = { if (it) ctrlLabel = "Zeitleiste  ·  Links/Rechts = $stepS s springen  ·  Halten = weiter springen" },
                            onDown = {
                                val back = lastKey
                                // Play / Pause first: it stays where the former key is gone or dimmed by now
                                runCatching { firstFocus.requestFocus() }
                                if (back != null) runCatching { back.requestFocus() }
                            },
                            onSeekKey = { stepSeek(it) },
                            onRepeat = { repeatSeek(it) },
                            onTouchSeek = { x, w ->
                                val t = TapSeekLogic.target(x, w, player.duration)
                                if (t >= 0) { player.seekTo(t); pos = t; scrubTarget = -1L; turbo = 0; ping() }
                            }
                        )
                        PTimeRow(posNow, durNow, if (AppSettings.showEndTime) ({ PEndsAt(posNow, durNow) { SPEEDS[speedIdx] } }) else null)
                        Spacer(Modifier.height(8.dp))
                        val arch = cur.archive != null
                        val prevLabel = if (arch) (archPrev?.let { "Vorherige Sendung: " + hhmm(it.start) + "  " + it.title } ?: "Vorherige Sendung")
                            else if (hasPrev) "Vorherige Folge: Staffel " + epList[epIdx - 1].season + ", Folge " + epList[epIdx - 1].num else "Vorherige Folge"
                        val nextLabel = if (arch) (archNext?.let { "Nächste Sendung: " + hhmm(it.start) + "  " + it.title } ?: "Nächste Sendung: Live")
                            else if (hasNext) "Nächste Folge: Staffel " + epList[epIdx + 1].season + ", Folge " + epList[epIdx + 1].num else "Nächste Folge"
                        Box(
                            Modifier.fillMaxWidth().onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { runCatching { seekFocus.requestFocus() }; true }
                                else if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown) { controls = false; true }
                                else false
                            }
                        ) {
                            // T-471: the transport keys exactly in the middle of the screen, the other keys at the right in the same line
                            val keyPad = PT.CaptionExtra / 2
                            PFilmKeys(
                                Modifier.fillMaxWidth()
                                    .then(if (touchUi) Modifier.padding(bottom = PT.CaptionLine) else Modifier)
                                    .heightIn(min = PT.FilmBtnPrimary),
                                gap = if (touchUi) keyPad / 2 else PT.FilmBtnGap,
                                sideGap = if (touchUi) PT.CaptionExtra else PT.FilmBtnGap,
                                transport = {
                                    PDiscButton(Modifier.remembered(), size = PT.FilmBtn, compact = true, enabled = if (arch) archPrev != null else hasPrev, label = prevLabel, onLabel = setLabel, onClick = {
                                        val ch = curItem
                                        val pv = archPrev
                                        if (arch) { if (ch != null && pv != null) playArchive(ch, pv) }
                                        else if (hasPrev) playEpisode(epList[epIdx - 1])
                                    }) {
                                        PlayerIcon(PIcon.PrevEp, it)
                                    }
                                    PDiscButton(Modifier.remembered(), size = PT.FilmBtn, compact = true, label = "$stepS Sekunden zurück", onLabel = setLabel, onClick = { stepSeek(-1, fromBar = false) }) { c ->
                                        Box(contentAlignment = Alignment.Center) {
                                            PlayerIcon(PIcon.Replay, c, size = 30.dp)
                                            Text(stepS, color = c, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.offset(y = 2.dp))
                                        }
                                    }
                                    PDiscButton(
                                        Modifier.focusRequester(playBtn).remembered(), size = PT.FilmBtnPrimary, compact = true, main = true,
                                        label = if (playing) "Pause" else "Abspielen", onLabel = setLabel, onClick = { togglePlay() }
                                    ) { PlayerIcon(if (playing) PIcon.Pause else PIcon.Play, it, size = 32.dp) }
                                    PDiscButton(Modifier.remembered(), size = PT.FilmBtn, compact = true, label = "$stepS Sekunden vor", onLabel = setLabel, onClick = { stepSeek(1, fromBar = false) }) { c ->
                                        Box(contentAlignment = Alignment.Center) {
                                            PlayerIcon(PIcon.Forward, c, size = 30.dp)
                                            Text(stepS, color = c, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.offset(y = 2.dp))
                                        }
                                    }
                                    PDiscButton(Modifier.remembered(), size = PT.FilmBtn, compact = true, enabled = arch || hasNext, label = nextLabel, onLabel = setLabel, onClick = {
                                        val ch = curItem
                                        val nx = archNext
                                        if (arch) { if (ch != null && nx != null) playArchive(ch, nx) else backToLive() }
                                        else if (hasNext) playEpisode(epList[epIdx + 1])
                                    }) {
                                        PlayerIcon(PIcon.NextEp, it)
                                    }
                                },
                                side = {
                                    if (arch) {
                                        PDiscButton(Modifier.remembered(), size = PT.FilmBtn, compact = true, label = "Zurück zu Live", caption = "Zurück zu Live", onLabel = setLabel, onClick = { backToLive() }) {
                                            AppIcon(AIcon.Live, it, size = 26.dp)
                                        }
                                        PDiscButton(Modifier.focusRequester(btn.getValue(Panel.ARCHIVE)).remembered(), size = PT.FilmBtn, compact = true, label = "Archiv: verpasste Sendungen", caption = "Archiv", onLabel = setLabel, onClick = { openPanel(Panel.ARCHIVE) }) {
                                            AppIcon(AIcon.History, it, size = 26.dp)
                                        }
                                    }
                                    PDiscButton(Modifier.focusRequester(btn.getValue(Panel.TRACKS)).remembered(), size = PT.FilmBtn, compact = true, label = "Audio & Untertitel", caption = "Audio & Untertitel", onLabel = setLabel, onClick = { openPanel(Panel.TRACKS) }) {
                                        PlayerIcon(PIcon.AudioSubs, it)
                                    }
                                    if (epList.size > 1) {
                                        PDiscButton(Modifier.focusRequester(btn.getValue(Panel.EPISODES)).remembered(), size = PT.FilmBtn, compact = true, label = "Folgen", caption = "Folgen", onLabel = setLabel, onClick = { openPanel(Panel.EPISODES) }) {
                                            PlayerIcon(PIcon.Episodes, it)
                                        }
                                    }
                                    PDiscButton(Modifier.focusRequester(btn.getValue(Panel.MENU)).remembered(), size = PT.FilmBtn, compact = true, label = "Einstellungen", caption = "Einstellungen", onLabel = setLabel, onClick = { openPanel(Panel.MENU) }) {
                                        PlayerIcon(PIcon.Settings, it)
                                    }
                                }
                            )
                        }
                        // The names of the keys hang into this line
                        if (!touchUi) Spacer(Modifier.height(PT.LabelLine))
                    }
                } }
                // T-495 (H6): every key hint of the player, in the bottom start corner. Keys of a remote: not on touch
                if (!touchUi) PKeyHints(
                    if (liveLook) "Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender" else ctrlLabel,
                    stacked = !liveLook, modifier = Modifier.align(Alignment.BottomStart)
                )
            }
        }

        // ---------------------------------------------------------------- Channel list & TV guide
        // T-368: the channel list follows the playlists chosen for Live TV (before: every playlist, also unticked ones).
        // T-375: the TV guide uses the same list (it listed every playlist)
        val overlaySrc = remember(AreaSource.version, PlaylistMode.version, PlaylistStore.sourceNames) { AreaSource.sources(ctx, SectionSourceLogic.SECTION_LIVE) }
        val overlayLive = remember(liveAll, overlaySrc) { PlayerOverlayLists.get(liveAll, overlaySrc) }
        // T-525: the guide's categories, ready before it opens; only once the channel plays and nothing is pressed
        if (cur.live) GuideCatsPrewarm(overlayLive.ifEmpty { liveAll.ifEmpty { zapSrc } }, channel = cur.url, plays = !buffering)
        if (showChannels) {
            ChannelOverlay(
                overlayLive, cur.itemId, curItem,
                chanCat, { chanCat = it },
                showCats, { showCats = it },
                focusedCh, { focusedCh = it },
                inHeader, { inHeader = it },
                chanFocus, catsFocus, headerFocus,
                { showChannels = false }
            ) { item, list ->
                playCat = chanCat
                if (pickSecond) { pickSecond = false; second = item; showChannels = false; showCats = false }
                else switchTo(item, list)
            }
        }

        if (showGuide) {
            Guide(
                zapSrc, cur.itemId, guideFocus, onClose = { showGuide = false }, onArchive = { ch, e -> playArchive(ch, e) },
                all = overlayLive.ifEmpty { liveAll.ifEmpty { zapSrc } }, onPickIn = { ch, src -> switchTo(ch, src) },
                onSettings = { SettingsNav.openPage = QuickPanelLogic.PAGE_LIVE; AppNav.settingsAfterPlayer = true; onBack() }
            ) { switchTo(it, zapSrc) }
        }

        // ---------------------------------------------------------------- Menus
        if (panel != Panel.NONE) {
            val back = if (panelParent != Panel.NONE) "Links = zurück" else "Zurück schließt das Menü"
            when (panel) {
                Panel.TRACKS -> TracksPanel(
                    player, tracksVer, { tracksVer++; h.postDelayed({ rememberTracks() }, 400) }, panelFocus, subsFocus,
                    { closePanel() }, { openPanel(Panel.SUBSTYLE, Panel.TRACKS) },
                    if (cur.live) null else ({ openPanel(Panel.SUBSEARCH, Panel.TRACKS) }),
                    audioOnly = cur.live && !hasSubtitles(player, tracksVer)
                )

                Panel.SUBSEARCH -> SubSearchPanel(
                    SubSearchLogic.query(cur.title, cur.tmdbId, cur.season, cur.episode, AppSettings.subSearchLangs()),   // T-238
                    subKey(), player, panelFocus, back, { closePanel() }
                ) { s ->
                    subtitleAttached(s)
                    panelParent = Panel.NONE; panel = Panel.NONE
                }

                Panel.SUBSTYLE -> SubStylePanel(ctx, back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                Panel.QUALITY -> PSimplePanel(440.dp, "Videoqualität", back, { closePanel() }, leftBack = panelParent != Panel.NONE, scroll = true, scrollTv = true) {
                    val video = remember(tracksVer) { collectTracks(player, C.TRACK_TYPE_VIDEO) }
                    val videoAuto = player.trackSelectionParameters.overrides.keys.none { it.type == C.TRACK_TYPE_VIDEO }
                    // Several sources of the same title (4K/FHD/HD as separate entries): switch by hand here
                    val alts = remember(cur.url, cur.itemId, cur.season, cur.episode, liveAlts) { currentAlts() }
                    val altsShown = alts.size > 1
                    if (altsShown) {
                        PColumnHeader("Quelle")
                        val curI = alts.indexOfFirst { it.url == cur.url }.coerceAtLeast(0)
                        alts.forEachIndexed { i, a ->
                            PPanelRow(
                                a.label.ifBlank { a.quality ?: "Quelle ${i + 1}" }, i == curI,
                                if (i == curI) Modifier.shownAtStart().focusRequester(panelFocus) else Modifier,
                                trailingIcon = if (DeadLinks.isDead(a.url)) AIcon.Warning else null
                            ) {
                                if (a.url != cur.url) {
                                    val at = player.currentPosition.coerceAtLeast(0L)
                                    stalls = emptyList()
                                    cur = cur.copy(url = a.url, startMs = if (cur.live) 0L else at, note = null)
                                }
                                closePanel()
                            }
                        }
                        if (video.size >= 2) PColumnHeader("Bildspur")
                    }
                    if (altsShown && video.size < 2) {
                        // sources only – no picture tracks to choose from
                    } else if (video.size < 2) {
                        Text(
                            "Keine Auswahl verfügbar (feste Qualität).", color = PT.T2, fontSize = DS.TextBody,
                            modifier = Modifier.focusRequester(panelFocus).focusable().padding(16.dp)
                        )
                    } else {
                        val labels = listOf("Automatisch") + video.map { it.label }
                        val sel = if (videoAuto) 0 else 1 + video.indexOfFirst { it.selected }.coerceAtLeast(0)
                        val trackFocus = remember { FocusRequester() }
                        PChoiceRows(labels, sel, if (altsShown) trackFocus else panelFocus, first = !altsShown) { i ->
                            player.trackSelectionParameters = if (i == 0) {
                                player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO).build()
                            } else {
                                val t = video[i - 1]
                                player.trackSelectionParameters.buildUpon()
                                    .setOverrideForType(TrackSelectionOverride(t.group.mediaTrackGroup, t.idx)).build()
                            }
                            tracksVer++
                        }
                    }
                }

                Panel.ARCHIVE -> {
                    // Like the channel list: channels with archive | days | shows (Back closes via the player)
                    val archChannels = remember(zapSrc, liveAll, Catchup.version) {
                        zapSrc.filter { Catchup.has(it) }.ifEmpty { liveAll.filter { Catchup.has(it) } }
                    }
                    ArchivePanel(curItem, archChannels, cur.archive?.prog?.start, panelFocus, { closePanel() }) { ch, e -> playArchive(ch, e) }
                }

                Panel.SPEED -> PSimplePanel(400.dp, "Wiedergabe-Tempo", back, { closePanel() }, leftBack = panelParent != Panel.NONE) {
                    PChoiceList(SPEEDS.map { speedLabel(it) }, speedIdx, panelFocus) { i ->
                        speedIdx = i
                        player.setPlaybackSpeed(SPEEDS[i])
                    }
                }

                Panel.SLEEP -> PSimplePanel(400.dp, "Sleep-Timer", back, { closePanel() }, leftBack = panelParent != Panel.NONE) {
                    PChoiceList(SLEEP_MIN.map { if (it == 0) "Aus" else "$it min" }, sleepIdx, panelFocus) { i ->
                        sleepIdx = i
                        sleepAt = if (i == 0) 0L else System.currentTimeMillis() + SLEEP_MIN[i] * 60_000L
                    }
                }

                Panel.ASPECT -> PSimplePanel(440.dp, "Bildformat", back, { closePanel() }, leftBack = panelParent != Panel.NONE) {
                    PChoiceList(ASPECTS, aspect, panelFocus) {
                        aspect = it
                        // Crop and stretch change nothing when the picture already has the shape of the screen: say so
                        val same = it in 1..2 && AspectLogic.sameShape(videoAr, 16f / 9f)
                        flash = Flash(null, Lang.tr(ASPECTS[it]) + if (same) " – " + Lang.tr("Das Bild hat schon das Format des Fernsehers") else "")
                    }
                }

                Panel.CLOCK -> ClockPanel(ctx, back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                Panel.ENDOV -> EndTimePanel(ctx, back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                Panel.SUBDELAY -> SubDelayPanel(back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                Panel.AVDELAY -> AvDelayPanel(ctx, back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                Panel.STEP -> SeekStepPanel(ctx, back, panelParent != Panel.NONE, panelFocus) { closePanel() }

                // The menus "Settings" and "Extra picture". What stands where: PlayerMenuLogic
                // ([key]: each level is a menu of its own, with its own scroll position and focus)
                Panel.MENU, Panel.SECOND -> key(panel) { PSimplePanel(
                    440.dp, if (panel == Panel.SECOND) "Zusatzbild" else "Einstellungen",
                    back, { closePanel() }, leftBack = panelParent != Panel.NONE
                ) {
                    val here = panel
                    val split = splitMode == 1
                    val subtitles = hasSubtitles(player, tracksVer)
                    // T-706: offered only where it works and for content that may show on the home screen
                    SportHubPrefs.init(ctx)
                    val pipOk = Pip.supported(ctx) && !pipRestricted()
                    val ids = when (here) {
                        Panel.SECOND -> PlayerMenuLogic.second(split)
                        else -> if (!cur.live) PlayerMenuLogic.film(epList.size > 1) else PlayerMenuLogic.live(
                            subtitles,
                            quality = currentAlts().size > 1 || remember(tracksVer) { collectTracks(player, C.TRACK_TYPE_VIDEO) }.size > 1,
                            lastChannel = lastChId != null,
                            seekable = LiveTimeshift.active || Catchup.has(curItem),
                            speed = LiveTimeshift.active || SPEEDS[speedIdx] != 1f
                        )
                    }
                    fun toggle(id: Int, label: String, on: Boolean) = MenuEntry(id, label, if (on) "An" else "Aus", false, on)
                    val rows = PlayerMenuLogic.withPip(ids, pipOk && here != Panel.SECOND)
                    val entries = (if (here == Panel.SECOND) rows else PlayerMenuLogic.withIncognito(rows, Kids.active)).map { id ->
                        when (id) {
                            PlayerMenuLogic.TRACKS -> MenuEntry(id, if (cur.live && !subtitles) "Audio" else "Audio & Untertitel", null, true)
                            PlayerMenuLogic.ASPECT -> MenuEntry(id, "Bildformat", ASPECTS[aspect].substringBefore(" ("), true)
                            PlayerMenuLogic.QUALITY -> MenuEntry(id, "Videoqualität", currentAlts().size.takeIf { it > 1 }?.let { "$it Quellen" }, true)
                            PlayerMenuLogic.SPEED -> MenuEntry(id, "Wiedergabe-Tempo", speedLabel(SPEEDS[speedIdx]), true)
                            PlayerMenuLogic.SLEEP -> MenuEntry(id, "Sleep-Timer", if (sleepIdx == 0) "Aus" else SLEEP_MIN[sleepIdx].toString() + " min", true)
                            PlayerMenuLogic.LAST_CHANNEL -> MenuEntry(id, "Letzter Kanal", null, false)
                            PlayerMenuLogic.SECOND -> MenuEntry(id, "Zusatzbild", second?.title ?: "Aus", true)
                            PlayerMenuLogic.SECOND_LAYOUT -> MenuEntry(id, "Anordnung", if (split) "Geteilt" else "Bild-in-Bild", false)
                            PlayerMenuLogic.SECOND_SOUND -> MenuEntry(id, "Ton von", if (audioOnSecond) "Zusatzbild" else "Hauptstream", false)
                            PlayerMenuLogic.SECOND_SIZE -> MenuEntry(id, "Fenstergröße", DualPrefs.SIZE_NAMES[DualPrefs.size], false)
                            PlayerMenuLogic.SECOND_CORNER -> MenuEntry(id, "Position", DualPrefs.CORNER_NAMES[DualPrefs.corner], false)
                            PlayerMenuLogic.SECOND_SWAP -> MenuEntry(id, "Streams tauschen", null, false)
                            PlayerMenuLogic.SECOND_OFF -> MenuEntry(id, "Zusatzbild ausschalten", null, false)
                            PlayerMenuLogic.STEP -> MenuEntry(id, "Sprungweite", "${step / 1000} s", true)
                            PlayerMenuLogic.SUB_STYLE -> MenuEntry(id, "Untertitel-Stil", null, true)
                            PlayerMenuLogic.SUB_DELAY -> MenuEntry(id, "Untertitel-Verzögerung", PlayerSync.label(PlayerSync.subMs), true)
                            PlayerMenuLogic.AV_DELAY -> MenuEntry(id, "Ton-Verzögerung", PlayerSync.label(PlayerSync.avMs), true)
                            PlayerMenuLogic.AUTO_NEXT -> toggle(id, "Nächste Folge automatisch", AppSettings.autoNext)
                            PlayerMenuLogic.SKIP_OUTRO -> toggle(id, "Abspann überspringen", AppSettings.autoSkipOutro)
                            PlayerMenuLogic.BAR_END_TIME -> toggle(id, "Endzeit anzeigen", AppSettings.showEndTime)
                            PlayerMenuLogic.CLOCK -> MenuEntry(id, "Uhrzeit im Bild", if (AppSettings.clockOn) "An" else "Aus", true)
                            PlayerMenuLogic.END_TIME -> MenuEntry(id, "Endzeit im Bild", if (AppSettings.endOverlayOn) "An" else "Aus", true)
                            PlayerMenuLogic.TECH -> toggle(id, "Technik-Info", techOn)
                            PlayerMenuLogic.FIELD -> toggle(id, "Football-Spielfeld (Sports Hub)", SportHubPrefs.showField)
                            PlayerMenuLogic.ARRANGE -> MenuEntry(id, "Tasten anordnen", null, true)
                            PlayerMenuLogic.INCOGNITO -> toggle(id, "Inkognito-Modus", Incognito.on)
                            PlayerMenuLogic.PIP -> MenuEntry(id, "Android-Bild-in-Bild", null, false)
                            else -> MenuEntry(PlayerMenuLogic.EXTERNAL, "Extern öffnen", null, false)
                        }
                    }
                    val focusAt = (if (here == Panel.SECOND) secondSel else menuSel).coerceIn(0, entries.lastIndex)
                    // Starts so that the last chosen row is drawn (otherwise focus cannot find it and keys go nowhere)
                    LazyColumn(state = rememberLazyListState(maxOf(focusAt - 3, 0)), verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
                        itemsIndexed(entries) { i, e ->
                            PPanelRow(
                                e.label, false, if (i == focusAt) Modifier.focusRequester(panelFocus) else Modifier,
                                trailing = e.trailing, chevron = e.chevron, tinted = true, switch = if (PlayerMenuLogic.isSwitch(e.id)) e.on else null
                            ) {
                                if (here == Panel.SECOND) secondSel = i else menuSel = i
                                when (e.id) {
                                    PlayerMenuLogic.TRACKS -> openPanel(Panel.TRACKS, here)
                                    PlayerMenuLogic.PIP -> {
                                        panel = Panel.NONE; panelParent = Panel.NONE; controls = false
                                        val a = findActivity(ctx)
                                        if (a == null || !Pip.enter(a)) AppToast.show(ctx, Lang.tr("Bild-in-Bild ist gerade nicht möglich"))
                                    }
                                    PlayerMenuLogic.STEP -> openPanel(Panel.STEP, here)
                                    PlayerMenuLogic.SUB_STYLE -> openPanel(Panel.SUBSTYLE, here)
                                    PlayerMenuLogic.QUALITY -> openPanel(Panel.QUALITY, here)
                                    PlayerMenuLogic.SPEED -> openPanel(Panel.SPEED, here)
                                    PlayerMenuLogic.ASPECT -> openPanel(Panel.ASPECT, here)
                                    PlayerMenuLogic.SLEEP -> openPanel(Panel.SLEEP, here)
                                    PlayerMenuLogic.CLOCK -> openPanel(Panel.CLOCK, here)
                                    PlayerMenuLogic.END_TIME -> openPanel(Panel.ENDOV, here)
                                    PlayerMenuLogic.SUB_DELAY -> openPanel(Panel.SUBDELAY, here)
                                    PlayerMenuLogic.AV_DELAY -> openPanel(Panel.AVDELAY, here)
                                    PlayerMenuLogic.TECH -> techOn = !techOn
                                    PlayerMenuLogic.ARRANGE -> { panel = Panel.NONE; panelParent = Panel.NONE; controls = false; arrange = true }
                                    PlayerMenuLogic.INCOGNITO -> Incognito.toggle(ctx)
                                    PlayerMenuLogic.FIELD -> SportHubPrefs.setShowField(ctx, !SportHubPrefs.showField)
                                    PlayerMenuLogic.SKIP_OUTRO -> AppSettings.setAutoOutro(ctx, !AppSettings.autoSkipOutro)
                                    PlayerMenuLogic.LAST_CHANNEL -> { panel = Panel.NONE; panelParent = Panel.NONE; lastChannel() }
                                    PlayerMenuLogic.SECOND -> {
                                        if (second != null) { secondSel = 0; openPanel(Panel.SECOND, here) }
                                        else { pickSecond = true; panel = Panel.NONE; panelParent = Panel.NONE; controls = false; openChannels() }
                                    }
                                    PlayerMenuLogic.SECOND_OFF -> { second = null; closePanel() }
                                    PlayerMenuLogic.SECOND_LAYOUT -> DualPrefs.set(ctx, split = 1 - DualPrefs.split)
                                    PlayerMenuLogic.SECOND_SOUND -> DualPrefs.set(ctx, audio = !DualPrefs.audioSecond)
                                    PlayerMenuLogic.SECOND_SIZE -> DualPrefs.set(ctx, size = (DualPrefs.size + 1) % DualPrefs.SIZES.size)
                                    PlayerMenuLogic.SECOND_CORNER -> DualPrefs.set(ctx, corner = (DualPrefs.corner + 1) % DualPrefs.CORNER_NAMES.size)
                                    PlayerMenuLogic.SECOND_SWAP -> {
                                        val s2 = second; val m = curItem
                                        if (s2 != null && m != null) { second = m; panel = Panel.NONE; panelParent = Panel.NONE; switchTo(s2, zapSrc) }
                                    }
                                    PlayerMenuLogic.AUTO_NEXT -> AppSettings.setPlayerExtra(ctx, !AppSettings.autoNext, AppSettings.hideSec, AppSettings.showEndTime, AppSettings.autoSkipIntro)
                                    PlayerMenuLogic.BAR_END_TIME -> AppSettings.setPlayerExtra(ctx, AppSettings.autoNext, AppSettings.hideSec, !AppSettings.showEndTime, AppSettings.autoSkipIntro)
                                    else -> {
                                        player.pause()
                                        openExternal(ctx, PlayedAddressLogic.of(cur.url, resolvedFor, resolvedUrl), cur.title)
                                        panel = Panel.NONE
                                        panelParent = Panel.NONE
                                    }
                                }
                            }
                        }
                    }
                } }

                Panel.EPISODES -> EpisodesPanel(epList, cur.season, cur.episode, panelFocus, { closePanel() }) { ep ->
                    panel = Panel.NONE
                    panelParent = Panel.NONE
                    controls = false
                    playEpisode(ep)
                }

                Panel.NONE -> {}
            }
        }
    }
}

/** True when the running stream carries subtitle tracks; [ver] = the counter of track changes. */
@Composable
private fun hasSubtitles(player: ExoPlayer, ver: Int): Boolean = remember(ver) { collectTracks(player, C.TRACK_TYPE_TEXT).isNotEmpty() }

/** Run-out of the dimming above the control bar, and the smaller one of the live player (T-420). */
private val BAR_FADE = 36.dp
internal val LIVE_FADE = 32.dp

/** Centered seek display: only direction and the time actually queued ("+0:30"), without a counter. */
@Composable
private fun ScrubCard(target: () -> Long, start: () -> Long, turbo: () -> Int, modifier: Modifier) {
    val t = target()
    if (t < 0) return
    val delta = t - start()
    Row(
        modifier.playerSurface()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        PlayerIcon(if (delta >= 0) PIcon.Forward else PIcon.Replay, Color.White, size = 32.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmtDelta(delta), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1)
            val lv = turbo()
            if (lv > 0) Text("Schnell " + "»".repeat(lv), color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/**
 * T-235 (#104, #108): reconnect a stalled movie, episode or catch-up show. prepare() does nothing unless the player is
 * IDLE, so a player stuck in buffering is stopped first and continues at the same position (StallReconnectLogic).
 */
private fun reconnectStalled(player: ExoPlayer) {
    when (StallReconnectLogic.action(idle = player.playbackState == Player.STATE_IDLE)) {
        StallReconnectLogic.Action.PREPARE -> player.prepare()
        StallReconnectLogic.Action.RESTART_AT_POSITION -> {
            val at = StallReconnectLogic.resumeAt(player.currentPosition)
            player.stop()
            player.seekTo(at)
            player.prepare()
        }
    }
}
