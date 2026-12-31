package com.ipvio.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import coil.Coil

class AppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)   // T-602: first, so a crash in one of the start steps is recorded
        StallPerf.start()   // T-340: test builds only (stalls over 100 ms, frame statistics of the first 30 s)
        StartPerf.begin()   // T-339: test builds only
        StartPerf.watchGates()
        // T-292: measurement mask of the billboard drawing (debug and bench builds only; a release build ignores it)
        BbSwitch.fromIntent(intent)
        PlayerHandoverSwitch.fromIntent(intent)   // T-342b: test builds only
        RefreshTestHook.fromIntent(intent)   // T-318d: test builds only
        PlayerHandoverSwitch.fromProperty(this, intent?.hasExtra(PlayerHandoverSwitch.EXTRA) == true)   // T-342b: test builds only
        BbSwitch.fromProperty(this, intent?.hasExtra(BillboardPerfLogic.EXTRA) == true, intent?.hasExtra(BillboardPerfLogic.EXTRA2) == true)
        StartPerf.step("BbSwitch+hooks")
        watchFirstFrames()   // T-296
        BbSwitch.onChange = { applyWindowBackground(); BillboardSurface.sync(this) }   // a changed measurement mask takes effect at once
        // Load settings early so colors and size are right in the very first frame.
        Profiles.init(this); StartPerf.step("Profiles.init")
        // T-690: changes of other devices are written before any store reads its file
        ExtSync.applyAtStart(this); StartPerf.step("ExtSync.applyAtStart")
        SublistStore.clearActiveOnce(this)   // T-035: the sublist tab is gone; drop active filters once
        StartPerf.step("SublistStore.clearActiveOnce")
        Profiles.prewarm(this); StartPerf.step("Profiles.prewarm")
        TlsFallback.init(this)   // #69: hosts the user agreed to (ipvio_tls)
        StartPerf.step("TlsFallback.init")
        val pick = Profiles.needsPicker(this)
        StartPerf.step("Profiles.needsPicker")
        if (!pick) AppSettings.init(this)
        StartPerf.step("AppSettings.init")
        General.init(this)
        StartPerf.step("General.init")
        AppDns.init(this)   // T-049f: before the first connection
        StartPerf.step("AppDns.init")
        AppVpn.autoConnect(this)   // T-735: connect the VPN at the start, if switched on (once per process)
        StartPerf.step("AppVpn.autoConnect")
        // T-047: read the stored playlist while the first screen is built (not with the profile picker: the profile is not chosen yet)
        // T-307f: weak device = tier 0 or a small heap (same rule as the small start window, T-302)
        val weakStart = CatalogModeLogic.weakWindow(Mem.tier(this), Runtime.getRuntime().maxMemory() / 1_000_000)
        StartGate.weak = weakStart   // T-313
        StartPerf.step("Mem.tier+weakWindow")
        StartGate.listRead = pick
        if (!pick) Thread({
            try { runCatching { PlaylistStore.preread(applicationContext) } } finally { StartGate.listRead = true }
        }, "list-preread").start()
        StartPerf.step("start-preread-thread")
        // T-285d: the stored covers, backdrops and ratings (TMDB index, the same file for every profile) are read next to the
        // list. Read later (in the first screen), the cached home rows came before them: every card then waited 250 ms and read
        // its own file, and the big picture searched title by title. The objects with screen state that the reading touches are
        // created here on the main thread first (state created on another thread during the first frame can crash it). Low
        // thread priority: the list read and the first frame come first on weak TVs.
        MetaRepo.indexReady; Classifier.version; Diag.history
        StartPerf.step("MetaRepo+Classifier+Diag")
        Thread({
            runCatching { Trending.loadStored(applicationContext) }   // T-285e: small file, at normal priority: before the first screen
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            // T-307f: on a weak device the cover index is read after the stored list (at most 6 s later), not next to it
            var waited = 0L
            while (StartupLogic.indexKeepsWaiting(weakStart, StartGate.listRead, waited)) {
                runCatching { Thread.sleep(StartupLogic.WEAK_WAIT_STEP_MS) }
                waited += StartupLogic.WEAK_WAIT_STEP_MS
            }
            runCatching { kotlinx.coroutines.runBlocking { MetaRepo.loadIndex(applicationContext) } }
        }, "meta-index").start()
        // T-047: parse the dictionary of the UI language off the main thread while the first screen is built (German: nothing to do)
        Thread({ runCatching { Lang.prewarm() } }, "lang-prewarm").start()
        StartPerf.step("start-meta-and-lang-threads")
        Boomer.init(this); StartPerf.step("Boomer.init")
        HomeLayout.init(this); BoomerLayout.init(this); StartPerf.step("HomeLayout+BoomerLayout")
        SidebarPrefs.init(this); StartPerf.step("SidebarPrefs.init")
        Config.init(this)
        Config.initSubs(this); StartPerf.step("Config.init+initSubs")
        LiveSettings.init(this); StartPerf.step("LiveSettings.init")
        Recorder.attach(this)
        MobilePrefs.apply(this); StartPerf.step("MobilePrefs.apply")
        MobilePrefs.applySystemBars(this)   // T-224b: full screen on phone and tablet (no-op on TV)
        StartPerf.step("MobilePrefs.applySystemBars")
        // Fresh start (not just a rotated/recreated screen): "Resume last watched at start" may apply again.
        // The process often lives on after quitting; the marker flag therefore stayed set from the first start and nothing was opened any more.
        if (savedInstanceState == null) General.startupHandled = false
        // WorkManager sets up its database on first use: off the main thread, so the first screen is not delayed
        val app = applicationContext
        // T-318c: one job in the start queue (after Home's first rows, a calm moment and its turn), on every device
        Thread({
            runCatching { kotlinx.coroutines.runBlocking { StartQueue.run(StartQueueLogic.RANK_UPDATER) { runCatching { Updater.apply(app); DriveAutoBackup.apply(app); PlaylistExpiry.apply(app) } } } }
        }, "updater-apply").start()
        StartPerf.step("updater-thread")
        // T-299: device memory, the last process ends and an unfinished playlist load, once per process (Diagnostics only)
        if (savedInstanceState == null) ExitInfo.noteOnce(this)
        // T-070: image cache size and decoder count follow "Device performance" (Automatic: the detected memory, as before)
        DevicePerf.init(this)
        StartPerf.step("ExitInfo+DevicePerf.init")
        Coil.setImageLoader(DevicePerf.imageLoader(this))
        StartPerf.step("Coil.setImageLoader")
        ScreenAwake.attach(this)
        // T-361: create the guide object here, on the main thread, before the first composition. Created first by a loader thread while
        // the home screen is composed, reading its state crashes ("state that was created after the snapshot was taken").
        @Suppress("UNUSED_VARIABLE") val guide = Xmltv.logoVersion
        // T-555: a tapped reminder; as for Watch Next below, not again when the system hands the old intent back
        if (KeyTestLogic.honourOnCreate(intent.flags, savedInstanceState != null)) intent.getStringExtra(Reminders.EXTRA_CH)?.let { AppNav.openChannel = it }
        intent?.removeExtra(Reminders.EXTRA_CH)
        // T-376d: note after a restore restart; taken off the intent so a recreation (rotation) does not show it again
        if (savedInstanceState == null) intent?.getStringExtra(BackupFlowLogic.EXTRA_NOTE)?.let { AppNav.restoreNote = it }
        intent?.removeExtra(BackupFlowLogic.EXTRA_NOTE)
        // T-361: a Watch Next card; not again when the system hands the old intent back (restore, Recents)
        if (KeyTestLogic.honourOnCreate(intent.flags, savedInstanceState != null)) { WatchNext.fromIntent(intent); PreviewRow.fromIntent(intent) }
        // T-224b: on phone and tablet keep content out of the camera cut-out (zero padding when there is none; TV: no padding at all)
        val touch = SystemBarsLogic.immersive(SizeClassLogic.of(MobilePrefs.isMobile(this), resources.configuration.smallestScreenWidthDp))
        // T-285a: read the saved playlists before the first frame. The list is Compose state filled by "list-preread" (above): a
        // first frame whose snapshot was taken before that thread finished saw no playlist and opened "Add playlist".
        StartPerf.step("ScreenAwake+intent+insets")
        if (!pick) PlaylistStore.savedUrl(this)   // waits for the "list-preread" thread to fill the lists (initLock)
        StartPerf.step("PlaylistStore.savedUrl (wait)")
        setContent {
            // T-339: runs in the first composition; the marks only read the clock (test builds)
            StartPerf.event("first-composition-start")
            Box(if (touch) Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout) else Modifier.fillMaxSize()) { App(pick) }
            androidx.compose.runtime.SideEffect { StartPerf.event("first-composition-applied") }
        }
        StartPerf.step("setContent")
        AutoTest.maybeStart(this, intent)   // T-110: test build only, started by the PC script (tools/device-test)
        // T-319: test build only (Home before a key test, shown tab after it). T-341: not for an intent the system hands back (restore, Recents)
        if (KeyTestLogic.honourOnCreate(intent.flags, savedInstanceState != null)) AutoTest.keyTestExtras(intent)
        if (!startTimingLogged) onCreateDoneUptime = android.os.SystemClock.uptimeMillis()   // T-318a
        StartPerf.created()   // T-339
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) Calm.onTouch()   // T-727
        return super.dispatchTouchEvent(event)
    }

    /** T-049a: OK on a sports alert (goal, kick-off) jumps to a channel that shows the game; every other key as usual. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        // T-096: background work waits while the viewer presses keys
        if (event.action == android.view.KeyEvent.ACTION_DOWN) { Calm.onKey(); StartKeys.onKey(event.keyCode) }   // T-285g: first key opens the sidebar
        if (RemoteNav.pairKey(event)) return true   // T-722
        // T-160c: colour keys run the shortcut chosen in Settings (press and hold); keys without an action pass on as before
        val colour = RemoteNav.colourOf(event.keyCode)
        // T-688: no shortcuts in the Kids profile
        if (colour >= 0 && (Kids.active || !BoomerLogic.allows(BoomerLogic.Notice.COLOUR_KEYS, Boomer.enabled))) return true
        if (colour >= 0) {
            val acts = General.colourKeys
            val press = acts[ColourKeyLogic.slot(colour, false)]
            val hold = acts[ColourKeyLogic.slot(colour, true)]
            if (!press.empty || !hold.empty) {
                val fire = when (event.action) {
                    android.view.KeyEvent.ACTION_DOWN -> RemoteNav.tracker.down(colour, event.repeatCount, event.eventTime, event.isLongPress)
                    android.view.KeyEvent.ACTION_UP -> RemoteNav.tracker.up(colour, event.eventTime)
                    else -> null
                }
                if (fire == false && !hold.empty && !RemoteNav.plainKey)
                    RemoteNav.pressOrPair(event.keyCode, event.eventTime, { RemoteNav.run(this, press) }) { RemoteNav.run(this, hold) }
                else if (fire != null) RemoteNav.run(this, if (fire) hold else press)
                return true
            }
        }
        if (!RemoteNav.plainKey && ownKey(event)) return true   // T-715
        val ok = event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == android.view.KeyEvent.KEYCODE_ENTER
        if (ok && !SimplePlayer.on && SportAlerts.current?.game != null && SportAlerts.jumpTarget(SportAlerts.current) != null) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) SportAlerts.jump()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** T-715: own functions of the other keys of the TV remote (Settings > General). True = the key is used up. */
    private fun ownKey(event: android.view.KeyEvent): Boolean {
        val down = event.action == android.view.KeyEvent.ACTION_DOWN
        if (!down && event.action != android.view.KeyEvent.ACTION_UP) return false
        if (event.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            return RemoteNav.backHold.key(down, event.repeatCount, event.eventTime, AppNav.playing && General.tvKeys.isNotEmpty()) {
                General.resetTvKeys(this)
                AppToast.show(this, Lang.tr("Die Tasten der Fernbedienung sind wieder normal."), long = true)
            }
        }
        val key = RemoteMapLogic.keyOf(event.keyCode, event.scanCode)
        val step = if (down) {
            // As for the color keys: nothing in the Kids profile and the simple mode, and nothing while a text is typed
            val off = General.tvKeys.isEmpty() || Kids.active || Boomer.enabled || SimplePlayer.on || currentFocus?.onCheckIsTextEditor() == true ||
                (key in RemoteMapLogic.HOLD_ONLY && RemoteNav.holdReady?.invoke() != true)
            RemoteNav.keyTracker.down(key, if (off) null else RemoteMapLogic.of(General.tvKeys, key), event.repeatCount, event.eventTime, event.isLongPress)
        } else RemoteNav.keyTracker.up(key, event.eventTime, event.isCanceled)
        val own = RemoteMapLogic.of(General.tvKeys, key)
        // T-722: a short press of a key with a "hold" waits for a second one; not OK and the arrows, they have to answer at once
        val pairs = !down && !own.hold.empty && key !in RemoteMapLogic.HOLD_ONLY
        when (step) {
            RemoteMapLogic.Step.PASS -> return false
            RemoteMapLogic.Step.WAIT -> {}
            RemoteMapLogic.Step.PRESS, RemoteMapLogic.Step.REPLAY -> if (pairs) {
                val up = android.view.KeyEvent(event)
                RemoteNav.pressOrPair(key, event.eventTime, {
                    if (step == RemoteMapLogic.Step.PRESS) RemoteNav.run(this, own.press) else if (!isFinishing) RemoteNav.replay(this, up)
                }) { RemoteNav.run(this, own.hold) }
            } else if (step == RemoteMapLogic.Step.PRESS) RemoteNav.run(this, own.press) else RemoteNav.replay(this, event)
            RemoteMapLogic.Step.HOLD -> RemoteNav.run(this, own.hold)
        }
        return true
    }

    /** T-548: a key, touch or mouse event: a playlist list that comes back late does not close a page the viewer works in. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        StartGate.used = true
    }

    /** Reminder tapped while the app is already running: open the channel. */
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        BbSwitch.fromIntent(intent)   // T-292
        PlayerHandoverSwitch.fromIntent(intent)   // T-342b: test builds only
        AutoTest.keyTestExtras(intent)   // T-319: test build only
        intent.getStringExtra(Reminders.EXTRA_CH)?.let { AppNav.openChannel = it }
        WatchNext.fromIntent(intent)   // T-361
        PreviewRow.fromIntent(intent)   // T-383
    }

    // T-296: the theme's window background is painted under everything on every frame; the app paints its own background over it.
    // It is taken off after the first frames (so no other colour shows at the start) and put back by the measurement bit DRAW_HIDDEN.
    private var windowBg: android.graphics.drawable.Drawable? = null
    private var windowBgTaken = false
    private var windowFrames = 0
    private var onCreateDoneUptime = 0L   // T-318a
    private var trimSeen = 0   // T-555: [Mem.trimTick] at the last start of the activity

    private companion object {
        /** T-318a: the start timing line is written once per process (a recreated activity does not repeat it). */
        @Volatile var startTimingLogged = false
    }

    private fun applyWindowBackground() {
        if (!windowBgTaken) return
        val draw = BbSwitch.off(BillboardPerfLogic.DRAW_HIDDEN)
        window.setBackgroundDrawable(if (draw) windowBg else null)
        BillboardSurface.sync(this)   // T-297: the own layer only with its bit
    }

    private fun watchFirstFrames() {
        val decor = window.decorView
        decor.viewTreeObserver.addOnDrawListener(object : android.view.ViewTreeObserver.OnDrawListener {
            override fun onDraw() {
                if (windowFrames == 0 && !startTimingLogged && onCreateDoneUptime > 0L) {
                    // T-318a: one line per process, numbers only (first draw, not the finished picture on the screen)
                    startTimingLogged = true
                    StartPerf.event("first-frame-drawn")   // T-339
                    Diag.note(StartTimingLogic.line(android.os.Process.getStartUptimeMillis(), onCreateDoneUptime, android.os.SystemClock.uptimeMillis()))
                }
                if (++windowFrames < 3) return
                decor.post {
                    runCatching { decor.viewTreeObserver.removeOnDrawListener(this) }
                    if (!windowBgTaken) { windowBg = decor.background; windowBgTaken = true }
                    applyWindowBackground()
                }
            }
        })
    }

    private val frameStats = FrameStats()
    private val frameGate = FrameLogGate()   // T-311: frame thread only
    private var frameListener: android.view.Window.OnFrameMetricsAvailableListener? = null
    private val frameThreadLazy = lazy { android.os.HandlerThread("frame-stats").apply { start() } }
    private val frameThread by frameThreadLazy

    /** T-262: one `Frames:` line per janky 10 s window in the Diagnostics log (API 24+, no new dependency). */
    private fun startFrameLog() {
        if (frameListener != null) return
        val l = android.view.Window.OnFrameMetricsAvailableListener { _, m, _ ->
            val total = m.getMetric(android.view.FrameMetrics.TOTAL_DURATION)
            BbPath.frame(total)   // T-524 (test builds): billboard way of this frame
            val w = frameStats.add(
                total,
                android.os.SystemClock.elapsedRealtime()
            )
            if (w != null) {
                // T-311: at most one line per minute, none while a playlist load runs (the log keeps 300 lines)
                val line = frameGate.offer(w, android.os.SystemClock.elapsedRealtime(), PlaylistStore.loading)
                if (line != null) Diag.note(line + LoopAnimLogic.logSuffix(LoopAnimCount.active.get()))
            }
        }
        runCatching {
            window.addOnFrameMetricsAvailableListener(l, android.os.Handler(frameThread.looper))
            frameListener = l
        }
    }

    private fun stopFrameLog() {
        val l = frameListener ?: return
        frameListener = null
        runCatching { window.removeOnFrameMetricsAvailableListener(l) }
        android.os.Handler(frameThread.looper).post { frameStats.reset() }   // stats belong to the frame thread
    }

    override fun onStart() {
        super.onStart()
        Reminders.foreground = true
        AppVpn.onStart(this)   // T-736: watch the VPN server while the app is visible
        if (Mem.trimTick != trimSeen) { trimSeen = Mem.trimTick; indexRun++ }   // T-555
        startFrameLog()
        BbSwitch.logMask()   // T-292: the mask next to the `Frames:` lines
        // W-010b: fetch changes from the other devices (only once AppContent has started the live sync)
        LiveSync.onForeground()
    }

    override fun onStop() {
        Reminders.foreground = false
        AppVpn.onStop()   // T-736
        if (Pip.active) AppNav.leftByUser = true   // T-706: the small window was closed
        PlayerHandover.releaseKept("stop")   // T-342b (b4): no kept player in the background
        stopFrameLog()
        // W-010b: upload pending changes when leaving the app
        LiveSync.onBackground()
        super.onStop()
        WatchNext.publish(this)   // T-361: after super.onStop, so the player has saved its position
        MetaRepo.saveInBackground(this)   // T-381
        PreviewRow.publish(this)   // T-383: the viewer left the app, so building the Discover pool does not disturb
    }

    /** Home key (or app switch) by the user – not on the screensaver and not on trailer/external player. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // T-706: the video goes on in the small window; coming back from it stays in the player
        PlaybackPrefs.init(this)
        if (PlaybackPrefs.pipHome && Pip.enter(this)) return
        AppNav.leftByUser = true
    }

    /** T-706: into and out of the small window. */
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        Pip.active = isInPictureInPictureMode
        // no reminder cards inside the small window
        Reminders.foreground = !isInPictureInPictureMode && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
        // closed, not opened again: the next start behaves like after the Home key
        if (!isInPictureInPictureMode && !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) AppNav.leftByUser = true
    }

    /** Back in the app after the Home key: to the home screen (see AppContent). */
    override fun onRestart() {
        super.onRestart()
        if (AppNav.leftByUser) { AppNav.leftByUser = false; AppNav.homeSignal++ }
    }

    override fun onResume() {
        super.onResume()
        RemoteNav.attach(this)   // T-160: the phone remote's keys go into this window only while it is in front
        // After standby or app switch set the window flag again in case the system dropped it
        ScreenAwake.apply()
        MobilePrefs.applySystemBars(this)   // T-224b: hide the bars again after an app switch or standby
        PlaylistStore.retryUnreadable(this)   // T-175 (#255): a stored list copy that could not be read at the start
    }

    /** T-224b: the bars can come back after a dialog, the keyboard or the shade; hide them again when the window has focus. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) MobilePrefs.applySystemBars(this)
    }

    override fun onPause() {
        RemoteNav.detach(this)
        super.onPause()
    }

    override fun onDestroy() {
        if (isFinishing) Incognito.set(false)   // T-720: ends with the app; what ran until now stays unrecorded
        // T-602: the frame thread ends with its activity (before: one more for every activity of the process)
        stopFrameLog()
        if (frameThreadLazy.isInitialized()) frameThread.quitSafely()
        PlayerHandover.releaseKept("destroy")   // T-342b (b4)
        ScreenAwake.detach(this)
        BbSwitch.onChange = null   // T-296
        BillboardSurface.detach(this)   // T-297
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        val low = TRIM_MEMORY_RUNNING_LOW
        if (level >= low) Mem.trim(this)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        Mem.trim(this)
    }
}

/** T-077: set by the settings page while it is open (read by [SmoothSpec] on every focus step). */
object FocusScrollMode {
    var edgeOnly = false
    /** Detail page of a movie or series (full page, not embedded): no centring, Compose's default scroll (before T-074). */
    var off = false
}

@OptIn(ExperimentalFoundationApi::class)
val SmoothSpec = object : BringIntoViewSpec {
    // T-070 (device performance): shorter with "Weak device"
    override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float>
        get() = if (BbSwitch.off(BillboardPerfLogic.SCROLL_CUT)) androidx.compose.animation.core.snap() else tween<Float>(ThemeMath.scrollMs(DevicePerf.reduceVisuals), easing = FastOutSlowInEasing)
    // T-074 (focus): focused item kept in the middle; at the end of a list the scroll stops and the focus moves on
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        // Detail pages of movies and series: move only as far as needed, no centring (switched off by DetailScreen)
        if (FocusScrollMode.off) FocusCenterLogic.stockDistance(offset, size, containerSize)
        // T-077: on the settings page the page moves only when a control is cut off (edge mode), no centring
        else if (FocusScrollMode.edgeOnly) FocusCenterLogic.edgeDistance(offset, size, containerSize)
        else FocusCenterLogic.scrollDistance(offset, size, containerSize)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun App(pick: Boolean = false) {
    // Display size: the design is for 960 dp width. On devices with more dp (e.g. Fire TV) it is scaled up automatically.
    val cfg = LocalConfiguration.current
    val base = LocalDensity.current
    val factor = ThemeMath.uiFactor(Look.uiScale, cfg.screenWidthDp, cfg.screenHeightDp)
    val tf = General.textFactor()
    val scaled = remember(base.density, base.fontScale, factor, tf) { Density(base.density * factor, base.fontScale * tf) }
    // T-224a: on tablet and phone Compose's own touch-target expansion (near-miss taps on small targets) uses 48 real dp;
    // the value is in app dp because the density above is scaled. TV keeps the system view configuration. (unverified, device test)
    val viewCfg = LocalViewConfiguration.current
    val touchApp = SizeClassLogic.touchMinAppDp(currentSizeClass(), factor)
    val touchCfg = remember(viewCfg, touchApp) {
        if (touchApp == 0) viewCfg else object : ViewConfiguration by viewCfg {
            override val minimumTouchTargetSize: DpSize get() = DpSize(touchApp.dp, touchApp.dp)
        }
    }
    CompositionLocalProvider(
        LocalDensity provides scaled,
        LocalUiFactor provides factor,
        LocalViewConfiguration provides touchCfg,
        LocalBringIntoViewSpec provides SmoothSpec,
        LocalOverscrollFactory provides null,
        // T-394: pressed look on phone and tablet; TV has the focus instead
        androidx.compose.foundation.LocalIndication provides (if (isTouch()) KeyPress else androidx.compose.foundation.LocalIndication.current),
        // T-029: Arabic is laid out right to left (the other languages stay left to right)
        androidx.compose.ui.platform.LocalLayoutDirection provides
            (if (Lang.code() == "ar" || Lang.code() == "he") androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr)
    ) {
        val c = LocalContext.current
        var picked by remember { mutableStateOf(!pick) }
        if (!picked) ProfilePicker(atStart = true) { id ->
            // T-526: another profile needs a restart. Memory may still hold the previous profile's lists and settings (the
            // process lives on after Back), and they would be shown and saved as the new profile's.
            if (id != Profiles.active) Profiles.switchTo(c, id)
            else { AppSettings.init(c); Parental.init(c); LangFilter.init(c); Boomer.init(c); HomeLayout.init(c); BoomerLayout.init(c); StartKeys.reset(); picked = true }
        }
        // T-688: the Kids profile has its own screen; the app (and with it every way into it from outside) is not composed
        else if (Kids.active) Box(Modifier.fillMaxSize()) { KidsRoot(); AppToastHost() }
        else {
            // after the start: the playlist and the home screen come first (T-096: and a moment without keys)
            LaunchedEffect(Unit) { delay(StartupLogic.SPORT_ALERTS_DELAY_MS); StartQueue.runSettled(StartQueueLogic.RANK_SPORT) { runCatching { SportAlerts.run(c.applicationContext) } } }   // T-318c: the loop never ends: only its start is queued
            Box(Modifier.fillMaxSize()) {
                AppContent(); if (BoomerLogic.allows(BoomerLogic.Notice.SPORT, Boomer.enabled)) SportAlertHost(); AutoStartGuideHost(); AppToastHost()
                // T-109c: "Choose content" of a playlist that is already loaded (above every screen)
                PlaylistStore.rechooseAsk?.let { ContentPicker(it) }
            }
        }
        // New version available: dialog with one button (above every screen)
        if (!Kids.active && BoomerLogic.allows(BoomerLogic.Notice.UPDATE, Boomer.enabled)) UpdatePromptHost()
        // Provider certificate does not match its address: ask once per host before an unencrypted connection (#69)
        TlsConsentDialog()
        // T-736: the VPN dropped or its server is silent (above every screen, also Boomer mode and the player)
        // T-737: also the window of the app blocked by the kill switch
        VpnWarningHost()
        // #95: keep the screen awake while the app is open, if the user switched it on (default off)
        KeepScreenOn("browse", General.keepAwakeBrowse)
        // T-140: the first-start update card (T-014) is no longer shown: it covered the phone code on the Add playlist screen.
        // The update check itself (automatic check, update dialog, Settings) is unchanged.
    }
}

/** "Adjust screen": margin all around (in percent of width/height) in case the TV cuts off edges. */
fun Modifier.fitScreenInset(on: Boolean): Modifier = if (!on || (General.fitX == 0 && General.fitY == 0)) this else this.layout { m, c ->
    val dx = (c.maxWidth * General.fitX / 100f).toInt()
    val dy = (c.maxHeight * General.fitY / 100f).toInt()
    val inner = c.copy(maxWidth = (c.maxWidth - 2 * dx).coerceAtLeast(0), maxHeight = (c.maxHeight - 2 * dy).coerceAtLeast(0), minWidth = 0, minHeight = 0)
    val pl = m.measure(inner)
    layout(c.maxWidth, c.maxHeight) { pl.place(dx, dy) }
}

/**
 * T-093: waits while a playlist load or refresh runs (at most [BgWorkLogic.LIST_WAIT_MAX_MS]). Background jobs that are
 * restarted by a new list then do their work once, after the load, instead of twice and at the same time as the load.
 */
private suspend fun awaitListIdle() {
    var waited = 0L
    while (BgWorkLogic.keepWaiting(PlaylistStore.loading, waited, PlaylistStore.leanResume)) { delay(500); waited += 500 }
}

private val SE_RE = Regex("""S(\d+)E(\d+)""")

/** T-263: live channels of a list, computed once per list object (the list is a new object after every change). */
private val liveMemo = IdentityMemo<List<Item>, List<Item>> { l -> l.filter { it.kind == Kind.LIVE } }
private fun liveOf(all: List<Item>): List<Item> = liveMemo.get(all)
/** The live channels of the list shown now. For click handlers and effect bodies, not for composition (it reads the list). */
private fun liveNow(): List<Item> = liveOf(PlaylistStore.channels)

/**
 * T-263: runs [block] with the shown channel list and again, cancelling the earlier run, whenever the list changes (or [key]
 * changes). Replaces `LaunchedEffect(list)` for the root: the list is read inside a snapshot flow, not while composing, so a
 * list change no longer recomposes the root and everything below it. T-555: lists are compared by identity ([ListRun]), not title
 * by title. [again] is read in the flow too: another number runs [block] again for the same list.
 */
@Composable
private fun LaunchedOnList(key: Any? = null, again: () -> Int = { 0 }, block: suspend CoroutineScope.(List<Item>) -> Unit) {
    val current by rememberUpdatedState(block)
    LaunchedEffect(key) {
        snapshotFlow { ListRun(PlaylistStore.channels, again()) }.collectLatest { r -> coroutineScope { current(this, r.list) } }
    }
}

/** T-555: counts up when the app is in front again after [Mem.trim] dropped the channel index and the movie source index. */
private var indexRun by mutableIntStateOf(0)

/** T-555: waits until a request that is not in the list is too old ([OpenRequestLogic]). A list change cancels it and looks again. */
private suspend fun awaitRequestExpired(since: Long) {
    var idle = 0L
    var now = android.os.SystemClock.elapsedRealtime()   // counts in standby too
    while (!OpenRequestLogic.expired(now - since, idle)) {
        val before = now
        delay(OpenRequestLogic.STEP_MS)
        now = android.os.SystemClock.elapsedRealtime()
        if (PlaylistStore.hasData && !PlaylistStore.loading) idle += now - before
    }
}

/**
 * T-263: reads the channel list in its own scope. A list change recomposes only [content], not the caller. [content] gets
 * the list and its live channels (the same object for the same list).
 */
@Composable
private fun WithChannels(content: @Composable (all: List<Item>, live: List<Item>) -> Unit) {
    val all = PlaylistStore.channels
    content(all, liveOf(all))
}

/** T-263: the screen stays awake while a playlist loads; `loading` is read here, so its changes do not recompose the root. */
@Composable
private fun PlaylistKeepAwake() = KeepScreenOn("playlist", PlaylistStore.loading)

/**
 * T-069b: like a Box around [content]; with [hidden] the content stays composed (state, rows, images) but is neither
 * measured, placed nor drawn. Not placed content gets no focus by D-pad and no touch, the same way Compose treats list
 * items that are composed ahead but not placed.
 */
@Composable
private fun KeepAliveBox(hidden: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    // One policy object per state, so recompositions do not ask for a new measure pass
    val policy = remember(hidden) {
        androidx.compose.ui.layout.MeasurePolicy { measurables, constraints ->
            if (hidden) layout(constraints.minWidth, constraints.minHeight) {}
            else {
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val placeables = measurables.map { it.measure(loose) }
                val w = maxOf(constraints.minWidth, placeables.maxOfOrNull { it.width } ?: 0)
                val h = maxOf(constraints.minHeight, placeables.maxOfOrNull { it.height } ?: 0)
                layout(w, h) { placeables.forEach { it.placeRelative(0, 0) } }
            }
        }
    }
    androidx.compose.ui.layout.Layout(content, modifier, policy)
}

@Composable
private fun AppContent() {
    val ctx = LocalContext.current
    remember {
        StartPerf.event("appcontent-inits-begin")   // T-339
        AppSettings.init(ctx); WatchStore.init(ctx); History.init(ctx); Library.init(ctx); QualityStore.init(ctx); PrivateCats.init(ctx)
        PlaybackPrefs.init(ctx); PlayerSync.init(ctx); loadWishboxTexts(); DeadLinks.init(ctx); ChannelLists.init(ctx)
        StartPerf.event("appcontent-inits-end")   // T-339
        0
    }
    // T-318f: not read by the first frame, so they run after it (still on the main thread: they create Compose state):
    // reminder alarms (AlarmManager call), audio levelling (the player calls its init again at every start) and the live sync
    // of favorites and history (W-010b; silent, only when Google Drive is connected; polls the network at once).
    // Stay in front: PlayerSync (a player started by a reminder notification reads it), DeadLinks (badges on cards and the
    // list filter), wish-box texts (translation blocks must exist before the first lookup), WatchStore, History, Library.
    LaunchedEffect(Unit) {
        val t0 = android.os.SystemClock.uptimeMillis()
        androidx.compose.runtime.withFrameNanos { }
        while (!LateInitLogic.ready(1, StartGate.homeShown, android.os.SystemClock.uptimeMillis() - t0)) delay(200)
        val t1 = android.os.SystemClock.uptimeMillis()
        runCatching { Reminders.init(ctx); Reminders.schedule(ctx) }
        runCatching { PlannedRecordings.schedule(ctx) }   // T-707: also starts one that is due already
        runCatching { AudioLevel.init(ctx) }
        runCatching { DownloadStore.hasAny(ctx) }   // T-613: waiting downloads go on also without the sidebar (Simple Mode)
        while (!LateInitLogic.liveSyncMayStart(Reminders.foreground)) delay(500)
        runCatching { LiveSync.start(ctx) }
        Diag.note(LateInitLogic.line(t1 - t0, android.os.SystemClock.uptimeMillis() - t1))
    }
    LaunchedEffect(Unit) { TrailerWarm.run(ctx) }   // T-636: the browser engine for trailers, before a trailer needs it
    // T-376d: one-time note after a restore (Home, or Add playlist when the backup had no playlist); an existing toast pill
    LaunchedEffect(Unit) {
        val code = AppNav.restoreNote ?: return@LaunchedEffect
        AppNav.restoreNote = null
        val text = BackupFlowLogic.restartNote(code, PlaylistStore.savedUrl(ctx) != null) ?: return@LaunchedEffect
        delay(800)   // let the first screen and the toast host appear
        AppToast.show(ctx, Lang.tr(text), true)
    }
    // Interrupted in the middle of adding last time (crash, power loss): the add screen automatically continues loading
    val resumeAdd = remember { PlaylistStore.pending(ctx)?.autoResume == true }
    var adding by remember { mutableStateOf(PlaylistStore.savedUrl(ctx) == null || resumeAdd) }
    var addRestore by remember { mutableStateOf(false) }   // T-633: the add screen opens with the ways to restore a backup
    var wasAdding by remember { mutableStateOf(adding) }   // for the step after the add screen closed (below)
    // T-285a: true from the first frame until the start-up load returns (cleared on every way out of the effect below)
    var startupPending by remember { mutableStateOf(StartupLogic.startupPending(PlaylistStore.savedUrl(ctx) != null, resumeAdd)) }
    // Top detail page (Item or PersonRef) plus back stack, so Back retraces Movie → Person → Movie
    var top by remember { mutableStateOf<Any?>(null) }
    val trail = remember { mutableStateListOf<Any>() }
    val detail = top as? Item
    val personTop = top as? PersonRef
    /** T-723: series page in the preview of the Appearance studio. */
    var studioSeries by remember { mutableStateOf<Item?>(null) }
    fun pushTop(x: Any) {
        (x as? Item)?.let { PlaylistStore.noteOpened(it) }   // T-108f (F4)
        if (!BoomerLogic.hasPage(Boomer.enabled, (x as? Item)?.kind)) return
        top?.let { trail.add(it) }; top = x
    }
    fun popTop() { top = trail.removeLastOrNull() }
    var browse by remember { mutableStateOf<BrowseState?>(null) }
    // Stalker portal: load the opened category on demand, stop when leaving
    LaunchedEffect(browse) { browse?.let { StalkerMore.attach(ctx, it) } ?: StalkerMore.detach() }
    var cats by remember { mutableStateOf<CatReq?>(null) }
    var playing by remember { mutableStateOf<PlayReq?>(null) }
    val starts = remember { IntArray(1) }   // T-389: counts playback starts
    val scope = rememberCoroutineScope()
    LaunchedEffect(playing != null) { AppUpdate.playbackActive = playing != null }   // T-175 (#255): no update window during playback
    var tab by remember { mutableStateOf(SettingsLogic.resolveStartTab(General.startTab, AppSettings.menuOrder.toList(), AppSettings.menuHidden.toList())) }
    // W-002: the start page is the movie or series area: open its categories as well
    LaunchedEffect(Unit) { if (General.vodCats && (tab == 1 || tab == 2)) AppNav.pendingVodCats = tab }
    val gridState = remember(browse) { LazyGridState() }
    // T-266 (TECH-DEBT 22): one list object for the whole life of the root. A new list on every composition made HomeScreen
    // (which takes it as a parameter) restart whenever the root recomposed. The states are still saved ones (they survive a
    // recreated activity) and index i still belongs to the same screen as before.
    val statesRaw = listOf(
        rememberLazyListState(), rememberLazyListState(), rememberLazyListState(),
        rememberLazyListState(), rememberLazyListState(), rememberLazyListState(), rememberLazyListState(),
        rememberLazyListState(), rememberLazyListState(), rememberLazyListState(), rememberLazyListState(),
        rememberLazyListState(), rememberLazyListState(),
        rememberLazyListState(),   // T-275e: Discover (13); its screen has no list yet, the index stays valid
        rememberLazyListState(),   // T-276f: Anime hub (14)
        rememberLazyListState()   // T-276g: Kids hub (15)
    )
    val states = remember { statesRaw }

    // W-004: "What's new" once after an update to a new version
    LaunchedEffect(Unit) { runCatching { WhatsNew.check(ctx) } }
    // T-093: the stored covers, ratings and genres of the titles (TMDB index) are read right at the start, at the same time
    // as the playlist. Before, only the genre detection read them, 8 s after the start, and the home screen took them over
    // at its next 45 s step, so top lists and genre rows filled in late.
    LaunchedEffect(Unit) { runCatching { MetaRepo.loadIndex(ctx.applicationContext) } }
    // T-056: the search index is built in the background as soon as the list is there (and again after every list change),
    // so opening the search does not wait for it. Same list object as the search screen uses, so the cache is hit.
    // T-263: the list is not read while composing (that recomposed the whole tree on every list change): the effect follows list changes.
    LaunchedOnList { searchList ->
        // T-070: "Weak device" builds the index only when the search opens (saves memory); low memory in "Automatic": later
        val perf = DevicePerf.profile
        if (perf.searchOnDemand) return@LaunchedOnList
        delay(perf.searchDelayMs)   // T-069: the home rows and the first scrolling get the CPU first
        awaitListIdle()   // T-093: a running refresh brings a new list (and a new index) anyway
        // T-318c: start queue (Home's first rows, a calm moment, its turn); T-096: not while the viewer presses keys
        StartQueue.run(StartQueueLogic.RANK_SEARCH) { withContext(BgWork.io) { runCatching { SearchCache.build(PrivateCats.visible(searchList)) } } }
    }
    // T-031: Trakt history and watchlist into the app once the playlist is there (at most every 6 hours, needs a sign-in).
    // Waits 12 s (T-096, before 8 s) and a calm moment, so the first screens and the playlist refresh get the CPU and the network first.
    // T-263: a derived flag, so the root recomposes only when it flips (not on every list change)
    val traktReady by remember { derivedStateOf { PlaylistStore.channels.isNotEmpty() && !PlaylistStore.loading } }
    val hasChannels by remember { derivedStateOf { PlaylistStore.channels.isNotEmpty() } }
    // T-290: the Search tab also opens while only the playlist database is readable (cold start, before the stored list is shown)
    val searchOpen by remember { derivedStateOf { SearchStartLogic.openAllowed(PlaylistStore.channels.isNotEmpty(), PlaylistStore.dbKey != null) } }
    LaunchedEffect(traktReady) {
        if (traktReady) {
            kotlinx.coroutines.delay(StartupLogic.TRAKT_DELAY_MS)
            // T-318c: start queue; both start their own background work and return
            StartQueue.runSettled(StartQueueLogic.RANK_TRAKT) {
                runCatching { TraktSync.autoSync(ctx) }
                // T-211: MDBList lists, at most once a day (same wait; nothing happens without lists or a key)
                runCatching { MdbListLists.autoRefresh(ctx) }
            }
        }
    }
    // T-684: once a list is there, marked Live TV channels are tried again (weekly each; waits while anything streams)
    LaunchedEffect(hasChannels) { if (hasChannels) DeadRetry.start(ctx) }
    // New app version on GitHub? Check silently once a day; a find appears in the bell at the top right.
    LaunchedEffect(Unit) {
        delay(StartupLogic.UPDATE_CHECK_DELAY_MS)   // only after the start, the playlist takes priority (T-096: 15 s, before 3 s)
        StartQueue.run(StartQueueLogic.RANK_UPDATE_CHECK) { runCatching { AppUpdate.startCheck(ctx) } }   // T-318c
    }

    // T-737: see the start load below
    var reloadAfterBlock by remember { mutableStateOf(false) }
    LaunchedEffect(reloadAfterBlock, AppVpn.blocked) {
        if (!reloadAfterBlock || AppVpn.blocked) return@LaunchedEffect
        val u = PlaylistStore.savedUrl(ctx) ?: return@LaunchedEffect
        while (PlaylistStore.loading || AppNav.playing || adding) delay(500)
        val startedAt = System.currentTimeMillis()
        val skip = !SettingsLogic.refreshDue(PlaylistRefresh.effective(ctx, u), PlaylistRefresh.lastFor(ctx, u), startedAt, General.zone())
        if (!skip || PlaylistStore.channels.isEmpty()) {
            val ok = PlaylistStore.load(ctx, u, false, skip)
            if (StartupLogic.shouldMarkRefreshed(ok, skip, PlaylistStore.refreshError)) PlaylistRefresh.markFor(ctx, u)
        }
        StartQueue.run(StartQueueLogic.RANK_OTHERS) { runCatching { PlaylistStore.refreshOthersDue(ctx, launchStartedAt = startedAt) } }
        reloadAfterBlock = false
    }

    LaunchedEffect(Unit) {
        val emptyAtStart = adding   // T-548: read before the first wait (with resumeAdd the effect ends below)
        // T-285a: every way out (no saved playlist, resumed add, early return of load, error, cancel) ends the pending start
        try { withContext(Dispatchers.IO) { General.cleanupLegacy(ctx) } } catch (e: Throwable) { startupPending = false; throw e }
        if (resumeAdd) { startupPending = false; return@LaunchedEffect }
        var saved = PlaylistStore.savedUrl(ctx)
        if (saved == null) startupPending = false
        // T-548 (S2-04, #367): no playlist in the first frame, but a stored list that could not be read (keystore late after a power
        // off): go on with the start once it was read. Before, nothing was loaded and "Add playlist" stayed open.
        if (emptyAtStart) {
            startupPending = false
            if (!PlaylistStore.hasUnreadable(ctx) && PlaylistStore.recovered == 0) return@LaunchedEffect
            snapshotFlow { PlaylistStore.recovered }.first { it > 0 }
            if (!StartupLogic.startAfterRecovery(adding, StartGate.used, PlaylistStore.loading, PlaylistStore.channels.isNotEmpty())) return@LaunchedEffect
            saved = PlaylistStore.savedUrl(ctx) ?: return@LaunchedEffect
            startupPending = true
            wasAdding = false   // nothing was added: no second load and no setup step when the page closes
            adding = false
        }
        saved?.let { u ->
            // T-048b: the plan of this playlist (its own, otherwise the general one)
            val startedAt = System.currentTimeMillis()
            val skip = !RefreshTestHook.due && !SettingsLogic.refreshDue(PlaylistRefresh.effective(ctx, u), PlaylistRefresh.lastFor(ctx, u), startedAt, General.zone())
            val blockedBefore = NetGate.blocked
            val ok = try { PlaylistStore.load(ctx, u, false, skip, startup = true) } finally { startupPending = false; PlaylistStore.dropHomeSnap() }
            // T-737: the load of the start met the kill switch: it runs again when the gate opens
            if (NetGate.blocked || (blockedBefore && (PlaylistStore.refreshError != null || PlaylistStore.channels.isEmpty()))) reloadAfterBlock = true
            // T-172 (#233): a failed download with the stored list on screen must not count as today's refresh
            if (StartupLogic.shouldMarkRefreshed(ok, skip, PlaylistStore.refreshError)) PlaylistRefresh.markFor(ctx, u)
            // Other playlists with their own plan that is due: in the background, after the first screens
            delay(StartupLogic.OTHER_PLAYLISTS_DELAY_MS)
            StartQueue.run(StartQueueLogic.RANK_OTHERS) { runCatching { PlaylistStore.refreshOthersDue(ctx, launchStartedAt = startedAt) } }   // T-318c (T-096: calm)
        }
    }

    // Back in the app after the Home key: to the home screen (a running playback and adding stay as they are)
    LaunchedEffect(AppNav.homeSignal) {
        if (AppNav.homeSignal > 0 && playing == null && !adding) {
            val changed = top != null || browse != null || cats != null || tab != 0
            val testHome = AppNav.testHome; AppNav.testHome = false   // T-319: key test of the device script (test builds only)
            top = null; trail.clear(); browse = null; cats = null
            if (changed) AppNav.focusTab = 0
            else if (testHome) runCatching { ContentFocus.req.requestFocus() }   // already on Home: only the focus goes to the content
            if (tab != 0) { tab = 0; CatMemory.reset() }
        }
    }

    // T-322 (test builds only, set by AutoTest.keyTestExtras): the device script opens the Sports Hub, like choosing it in the menu
    LaunchedEffect(AppNav.testSportSignal) {
        if (AppNav.testSportSignal > 0 && playing == null && !adding) {
            top = null; trail.clear(); browse = null; cats = null
            AppNav.focusTab = MenuLogic.SPORT
            tab = MenuLogic.SPORT
        }
    }

    // Left the add screen without anything loaded (e.g. resuming cancelled): load the saved playlist.
    // Not when a list was already shown and is only empty because of the playlist mode (see AddFlowLogic).
    // T-275g: the Discover setup step for new users, once, after the first playlist (DiscoverIntroLogic.askInSetup).
    // Only a remembered flag at start; the rest is read when the add screen closes.
    val noPlaylistAtStart = remember { PlaylistStore.savedUrl(ctx) == null }
    var discoverSetup by remember { mutableStateOf(false) }
    LaunchedEffect(adding) {
        if (AddFlowLogic.shouldReloadAfterAddClosed(wasAdding, adding, PlaylistStore.channels.isEmpty(), PlaylistStore.loading, PlaylistStore.shownUrl != null)) {
            PlaylistStore.savedUrl(ctx)?.let { PlaylistStore.load(ctx, it, false, true) }
        }
        if (wasAdding && !adding && noPlaylistAtStart) {
            val fresh = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).let { it.firstInstallTime == it.lastUpdateTime } }.getOrDefault(false)
            discoverSetup = !ViewLive.active && BoomerLogic.allows(BoomerLogic.Notice.DISCOVER, Boomer.enabled) && DiscoverIntroLogic.askInSetup(
                noPlaylistAtStart, PlaylistStore.savedUrl(ctx) != null, fresh, DiscoverStore.settings(ctx).on, MetaRepo.enabled(), autoTest = AutoTest.running
            )
        }
        wasAdding = adding
    }

    // T-263: no root-level read of the channel list. Effects below follow list changes (LaunchedOnList), click handlers read
    // the list when they run, and screens that need it as a parameter read it in their own scope (WithChannels).
    LaunchedOnList { all -> SportAlerts.liveChannels = liveOf(all) }
    // Do not fall into the screensaver while downloading and parsing the playlist
    PlaylistKeepAwake()
    // Genre detection in the background; restarts cleanly with every new list (reload, language filter, parental control)
    // T-070: 30 s instead of 8 s on weak devices and with little memory (DevicePerfLogic)
    // T-093: not while a playlist load is running (its new list would restart the detection anyway)
    // T-096: and only in a moment without keys (the detection itself also pauses while keys are pressed)
    LaunchedOnList { all -> kotlinx.coroutines.delay(DevicePerf.profile.genreDelayMs); awaitListIdle(); StartQueue.runSettled(StartQueueLogic.RANK_GENRE) { if (!DemoMode.active) { Classifier.restart(ctx, all); SmartCatFetch.restart(ctx) } } }   // T-318c: it starts its own long job; T-276c: does nothing until the user agreed
    // T-099: language versions of every title (detail page and language filter reach the versions that lists leave out)
    LaunchedOnList { all -> if (all.isNotEmpty()) { StartQueue.run(StartQueueLogic.RANK_LANG) { withContext(BgWork.io) { runCatching { LangVersions.build(all) } } } } }   // T-313, T-318c
    // Private categories (T-028): ids of their titles, so history and resume can skip them
    LaunchedOnList { all -> PrivateCats.reload(all) }   // after the first screen is up, and debounced while the list is still changing
    // T-069: lists kept for the next screen visit belong to one playlist; a new list must not keep the old titles in memory.
    // T-069c: then the movie source index for Play is built for the new list in the background.
    // T-555: every way out of the app (Home, standby) drops both indexes ([Mem.trim]); back in front they are built again.
    val indexed = remember { arrayOfNulls<List<Item>>(1) }   // the list whose indexes were built once
    LaunchedOnList(again = { indexRun }) { all ->
        val back = indexed[0] === all
        if (!back) { indexed[0] = null; ScreenCaches.clear() }
        if (all.isEmpty()) return@LaunchedOnList
        // T-519: the channel index, in the background once no load runs. T-555: after the clear above, which would drop it; the live
        // list is taken here, because liveMemo belongs to the main thread
        launch { awaitListIdle(); val live = liveOf(all); withContext(BgWork.io) { runCatching { ChannelIndexes.of(live).warm() } } }
        // Database mode: `use` would drop the sources that an open detail page has read for Play
        if (back && PlaylistStore.dbKey != null) return@LaunchedOnList
        delay(StartupLogic.SOURCES_INDEX_DELAY_MS)
        awaitListIdle()   // T-093
        // Assigned only if this list is still the current one (a list change cancels the effect, and the result is dropped)
        // T-313, T-318c: start queue (Home's first rows, a calm moment, its turn)
        val idx = StartQueue.run(StartQueueLogic.RANK_SOURCES) { withContext(BgWork.io) { runCatching { Sources.buildIndex(all) }.getOrNull() } } ?: return@LaunchedOnList
        Sources.use(idx)
        indexed[0] = all
    }

    fun start(item: Item, title: String, url: String, startMs: Long = 0L) {
        if (DemoMode.active) return   // sample entries have no stream address
        // T-622: a resume point without stored address, and the list has no address for it either
        if (url.isBlank()) {
            Diag.note("Playback not started: no address for this title in the list")
            val why = PortableResumeLogic.missing(LazySeries.loaded(item))
            AppToast.show(ctx, if (why == PortableResumeLogic.Missing.EPISODES_NOT_LOADED) Lang.tr("Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen.")
                else Lang.tr("Dieser Titel ist beim Anbieter nicht mehr vorhanden."))
            return
        }
        // #104: the placeholder of a series is no stream (the provider refuses it with 405): never start it
        if (XtreamLogic.isPlaceholderUrl(url)) {
            Diag.note("Playback not started: the series has no loaded episode")
            AppToast.show(ctx, Lang.tr("Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen."))
            return
        }
        if (item.kind == Kind.LIVE) ChannelOpenPerf.begin(NavState.tab)   // T-342b (b1): test builds only, timing of a channel open
        // T-104: end the muted live preview of the home screen first (one connection per login with many providers)
        // T-342b (b3): the muted Home preview of this very channel may become the player (switch, rules in PlayerHandoverLogic); else stopped as before
        if (!PlayerHandover.offer(item, url)) LivePreviewHub.stopNow()
        // T-639: a channel enters the history once it plays (PlayerScreen); its category is noted here (T-563)
        if (item.kind == Kind.LIVE) { PrivateCats.noteStarted(item); LastFocus.channel = item.id }
        else History.add(ctx, item)   // T-563: with its category, the title may not be in the in-memory list
        val sm = SE_RE.find(title)
        val season = sm?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val ep = sm?.groupValues?.get(2)?.toIntOrNull() ?: 0
        val tmdb = MetaRepo.cached(item)?.tmdbId?.takeIf { it > 0 } ?: 0
        var playUrl = url
        var alts = emptyList<Variant>()
        var note: String? = null
        if (item.kind == Kind.MOVIE && !item.id.startsWith("rec:")) {
            // Same movie in other qualities (own entries of the provider): choose to suit the device, the rest as fallbacks
            // T-099: the labels are built from the same list as on the detail page (with the other languages), but the
            // automatic choice and the fallbacks stay in the language of the chosen source: never another language by itself
            val variants = Sources.asVariants(Sources.withLanguages(item, PlaylistStore.channels))
            val lang = variants.firstOrNull { it.url == url }?.lang ?: item.lang
            val sameLang = variants.filter { it.lang == lang }
            if (sameLang.size > 1) {
                alts = sameLang
                val chosen = alts.indexOfFirst { it.url == url }.coerceAtLeast(0)
                val cap = PlaybackPrefs.cap(ctx)
                val best = QualityLogic.order(alts.map { it.quality }, cap).first()
                val rc = QualityLogic.rank(alts[chosen].quality)
                // Quality chosen explicitly on the detail page takes precedence over the automatic mode
                val vp = VariantPref.get(ctx, item.id)
                // Explicitly chosen source (detail page, round 14) before explicitly chosen quality before automatic
                val fixedSrc = vp.third?.let { l -> alts.indexOfFirst { it.label == l } }?.takeIf { it >= 0 }
                val fixed = vp.first?.let { q -> alts.indexOfFirst { it.quality == q } }?.takeIf { it >= 0 }
                if (fixedSrc != null && !DeadLinks.isDead(alts[fixedSrc].url)) {
                    playUrl = alts[fixedSrc].url
                } else if (fixed != null) {
                    playUrl = alts[fixed].url
                } else if (PlaybackPrefs.quality == QualityLogic.AUTO && rc > cap && QualityLogic.rank(alts[best].quality) <= cap) {
                    playUrl = alts[best].url
                    note = (alts[chosen].quality ?: "Diese Qualität") + " passt nicht zu diesem Gerät – spiele " + (alts[best].quality ?: "SD")
                } else if (DeadLinks.isDead(url)) {
                    // chosen source is known to be broken: take another one right away
                    alts.indices.firstOrNull { it != chosen && !DeadLinks.isDead(alts[it].url) }?.let { playUrl = alts[it].url; note = "Quelle gestört – spiele eine andere" }
                }
            }
        }
        starts[0]++
        playing = PlayReq(title, playUrl, item.id, item.kind == Kind.LIVE, startMs, tmdb, season, ep, alts, note)
    }

    /** "Continue watching": opens the title's page and plays from the resume point. */
    fun resume(item: Item, e: Entry) {
        if (item.kind != Kind.LIVE) pushTop(item)
        fun play() {
            // current address from the loaded playlist instead of the stored one (providers change addresses)
            val t = WatchStore.target(ctx, item, e)
            start(item, t.first, t.second, e.pos)
        }
        if (!Sources.needsResumeRead(item, e)) {   // T-530
            if (LazySeries.loaded(item)) { play(); return }
        }
        // T-389: a series that was not opened yet has only its placeholder episode S01E01, which is no stream (B-448)
        val startsBefore = starts[0]
        val page = top
        scope.launch {
            Sources.prepareResume(item, e)   // T-530
            if (!LazySeries.loaded(item)) LazySeries.load(ctx, item)   // if it fails, play() has the stored address of this device, or says so (T-622)
            if (ResumeLogic.startAfterLoad(startsBefore, starts[0], top === page)) play()
        }
    }

    /** EPG (sidebar/tile): start the last watched channel (otherwise the first) and show the TV guide right away. */
    fun openEpg() {
        val liveAll = liveNow()
        val ch = ChannelIndexes.of(liveAll).firstKnown(PrivateCats.shownIds(History.ids)) ?: liveAll.firstOrNull() ?: return
        AppNav.focusTab = -1
        ZapContext.list = liveAll; ZapContext.key = LIVE_ALL
        AppNav.openGuide = true
        start(ch, ch.title, ch.url)
    }

    // T-342b (test builds only, set by AutoTest.keyTestExtras): the device script opens the n-th live channel like OK on it
    LaunchedEffect(AppNav.testOpenSignal) {
        if (AppNav.testOpenSignal > 0 && playing == null && !adding) {
            val live = liveNow()
            val i = KeyTestLogic.openIndex(AppNav.testOpenIndex, live.size)
            if (i >= 0) { val ch = live[i]; start(ch, ch.title, ch.url) }
        }
    }

    /** Switch area; "EPG" is not a screen of its own but opens the TV guide in the player. */
    // Area switched (tile, "Show all", sidebar): put the focus into the new content.
    // Otherwise it falls back to the first element, which is the sidebar – it expands by itself (round 15).
    var jumpTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(jumpTick) {
        if (jumpTick == 0) return@LaunchedEffect
        val id = tab
        // T-069d: from the next frame on, every 40 ms (before: first try after 150 ms, then every 120 ms); same 2.4 s in total
        withFrameNanos { }
        repeat(60) {
            if (ContentFocus.tab == id && runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            delay(40)
        }
    }
    // T-388: categories screen the studio was opened from; it is there again when the studio closes
    var studioCats by remember { mutableStateOf<CatReq?>(null) }
    fun goTab(id: Int) {
        if (id == MenuLogic.EPG) { openEpg(); return }
        // T-388: a link to one of the Appearance pages opens the studio; it closes back to the area it was opened from
        if (id == MenuLogic.SETTINGS && StudioLogic.isStudio(SettingsNav.openPage)) {
            val page = SettingsNav.openPage
            SettingsNav.openPage = -1
            ViewLive.open(page, from = tab)
            return
        }
        tab = id; CatMemory.reset()
        // W-002: movies/series straight to their categories (the area opens them when its data is ready)
        AppNav.pendingVodCats = if (General.vodCats && !ViewLive.active && (id == 1 || id == 2)) id else -1
        jumpTick++
    }

    // T-275f: leaving the Discover area ends its screen state and frees the candidate pool (the detail page or the player
    // opened from Discover keep the area, so the results are still there when they close)
    LaunchedEffect(tab) { if (tab != MenuLogic.DISCOVER) { DiscoverSession.clear(); DiscoverPool.release() } }

    val open: (Item) -> Unit = { i ->
        if (i.kind == Kind.SERIES) NewEpisodes.dismiss(ctx, i.id)
        LastFocus.pending = i.id
        if (i.kind == Kind.LIVE) start(i, i.title, i.url) else pushTop(i)
    }

    // T-389: tiles of the simple mode. A movie starts at once and Back leads to the tiles, a series opens the simple series page.
    // Remembered: new function objects would rebuild its rows (and move the cursor) with every recomposition
    val retry = rememberCoroutineScope()
    var resuming by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val playSimple: (Item, List<Item>) -> Unit = remember { { ch, list -> ZapContext.list = list; ZapContext.key = null; start(ch, ch.title, ch.url) } }
    val openSimple: (Item) -> Unit = remember { { i -> if (i.kind == Kind.SERIES) pushTop(i) else { PlaylistStore.noteOpened(i); start(i, i.title, i.url) } } }
    val resumeSimple: (Entry, Item) -> Unit = remember { { e, i ->
        PlaylistStore.noteOpened(i)
        fun resume() { val t = WatchStore.target(ctx, i, e); start(i, t.first, t.second, e.pos) }
        // T-395: after an app start a series still has its placeholder episode, which has no address: load the episodes first (as for Watch Next)
        if (i.kind != Kind.SERIES || !LazySeries.isStub(i) || LazySeries.full(i) !== i) resume()
        else if (resuming?.isActive != true) resuming = retry.launch {
            val before = playing
            val ready = LazySeries.load(ctx, i) != null
            if (playing === before && top == null) { if (ready) resume() else pushTop(i) }   // the series page says why and tries again
        }
    } }

    // Reminder notification tapped: open the channel as soon as the list is loaded
    // T-555: not for ever: a channel of another playlist would start by itself when that playlist is shown hours later
    val openSince = remember(AppNav.openChannel) { android.os.SystemClock.elapsedRealtime() }
    LaunchedOnList(AppNav.openChannel) { all ->
        val id = AppNav.openChannel ?: return@LaunchedOnList
        val ch = if (OpenRequestLogic.expired(android.os.SystemClock.elapsedRealtime() - openSince)) null else ChannelIndexes.of(liveOf(all)).find(id)
        if (ch == null) { awaitRequestExpired(openSince); if (AppNav.openChannel == id) AppNav.openChannel = null; return@LaunchedOnList }
        AppNav.openChannel = null
        General.startupHandled = true
        top = null; browse = null; cats = null; adding = false
        start(ch, ch.title, ch.url)
    }
    // Phone search: title the phone wants to start (movie, episode, channel), as soon as the playlist is loaded
    val playSince = remember(RemoteHub.playReq) { android.os.SystemClock.elapsedRealtime() }   // T-555: as for the reminder
    LaunchedOnList(RemoteHub.playReq) { all ->
        val r = RemoteHub.playReq ?: return@LaunchedOnList
        // T-602: sent while the app was in the background: it is not started when the app is opened much later
        if (!r.takenUp) {
            r.takenUp = true
            if (PlayRequestLogic.tooLate(android.os.SystemClock.elapsedRealtime() - r.at)) { RemoteHub.playReq = null; return@LaunchedOnList }
        }
        val it = if (OpenRequestLogic.expired(android.os.SystemClock.elapsedRealtime() - playSince)) null else all.firstOrNull { x -> x.id == r.id }
        if (it == null) { awaitRequestExpired(playSince); if (RemoteHub.playReq === r) RemoteHub.playReq = null; return@LaunchedOnList }
        RemoteHub.playReq = null
        RemoteUi.show = false
        General.startupHandled = true
        top = null; trail.clear(); browse = null; cats = null; adding = false
        when (it.kind) {
            Kind.LIVE -> { ZapContext.list = emptyList(); ZapContext.key = null; start(it, it.title, it.url) }
            Kind.MOVIE -> {
                // Already started? Then continue where you left off (as on the TV)
                val we = WatchStore.entries.firstOrNull { w -> w.itemId == it.id && !w.next }
                start(it, it.title, it.url, we?.pos ?: 0L)
            }
            Kind.SERIES -> {
                val ep = LazySeries.full(it).episodes.firstOrNull { e -> e.season == r.season && e.num == r.ep }
                if (ep != null) {
                    // Same episode already started: continue at the remembered position
                    val we = WatchStore.entries.firstOrNull { w -> w.itemId == it.id && !w.next && w.season == ep.season && w.ep == ep.num }
                    start(it, it.title + " S" + ep.season + "E" + ep.num, pickVariant(ep, null, null, null, PlaybackPrefs.cap(ctx)).url, we?.pos ?: 0L)
                }
            }
        }
    }
    // T-160: area or shortcut from the phone remote or a colour key (RemoteNav.run)
    val navSince = remember(RemoteNav.request) { android.os.SystemClock.elapsedRealtime() }   // As for the reminder below
    LaunchedOnList(RemoteNav.request) { all ->
        val b = RemoteNav.request ?: return@LaunchedOnList
        val a = b.action
        if (!BoomerLogic.allowsShortcut(a, Boomer.enabled)) { RemoteNav.request = null; return@LaunchedOnList }
        // A shortcut pressed while the list is empty must not fire hours later
        if (all.isEmpty()) { awaitRequestExpired(navSince); if (RemoteNav.request === b) RemoteNav.request = null; return@LaunchedOnList }
        if (OpenRequestLogic.expired(android.os.SystemClock.elapsedRealtime() - navSince)) { RemoteNav.request = null; return@LaunchedOnList }
        val liveAll = liveOf(all)
        RemoteNav.request = null
        RemoteUi.show = false
        General.startupHandled = true
        fun leave() { playing = null; top = null; trail.clear(); browse = null; cats = null; adding = false }
        when (a) {
            ColourKeyLogic.Action.LAST_CHANNEL -> {
                // Outside the player (or on a movie): the last watched live channel; the one playing now is skipped
                val now = playing?.itemId
                val ch = ChannelIndexes.of(liveAll).firstKnown(PrivateCats.shownIds(History.ids).filter { it != now })
                if (ch != null) { leave(); ZapContext.list = emptyList(); ZapContext.key = null; start(ch, ch.title, ch.url) }
            }
            ColourKeyLogic.Action.CONTINUE -> {
                // Newest entry of Continue watching, started like a title sent from the phone (same resume position)
                val byId = ScreenCacheLogic.byIds(WatchStore.entries.map { it.itemId }, all) { it.id }
                val e = WatchStore.entries.firstOrNull { byId[it.itemId]?.let { i -> i.kind != Kind.LIVE && !PrivateCats.isPrivate(i) } == true }
                if (e != null) {
                    var s = e.season; var n = e.ep
                    if (byId[e.itemId]?.kind == Kind.SERIES && s == 0 && n == 0) ResumeLogic.seasonEp(e.title)?.let { p -> s = p.first; n = p.second }
                    leave(); RemoteHub.playReq = RemoteHub.Play(e.itemId, s, n)
                }
            }
            ColourKeyLogic.Action.GUIDE -> { leave(); openEpg() }
            ColourKeyLogic.Action.SURPRISE -> {
                val pick = RemoteBrowse.surprise(all)
                if (pick != null) { leave(); open(pick) }
            }
            // Quick key for one channel
            ColourKeyLogic.Action.CHANNEL -> {
                val ch = b.arg?.let { ChannelIndexes.of(liveAll).find(it) }
                if (ch != null) { leave(); ZapContext.list = emptyList(); ZapContext.key = null; start(ch, ch.title, ch.url) }
            }
            // Categories page of movies or series (the area opens it as soon as its data is ready, as with W-002)
            ColourKeyLogic.Action.CATEGORIES -> {
                val t = ColourKeyLogic.tabOfKind(b.arg)
                leave(); goTab(t); AppNav.pendingVodCats = t
            }
            // One category: Live TV selects it in the category column; movies and series open it like a pick on the categories page
            ColourKeyLogic.Action.CATEGORY -> {
                val (k, name) = ColourKeyLogic.category(b) ?: return@LaunchedOnList
                val t = ColourKeyLogic.tabOfKind(k)
                if (k == "l") { leave(); goTab(t); AppNav.liveSel = name }
                else {
                    val kind = if (k == "s") Kind.SERIES else Kind.MOVIE
                    val list = all.filter { it.kind == kind && it.group == name && RemoteBrowse.visible(it) }
                        .ifEmpty { if (PlaylistStore.dbKey != null) listOf(CatPlaceholder.of(kind, name)) else emptyList() }
                    if (list.isNotEmpty()) {
                        leave(); goTab(t); AppNav.pendingVodCats = -1
                        // T-637: the same sort as a pick on the categories page: the category's own, else the default
                        CatPrefs.initSort(ctx)
                        val sort = CatPrefs.sortOf(if (kind == Kind.SERIES) CatOrder.SERIES else CatOrder.MOVIE, name)
                        browse = BrowseState(BrowseReq(name, list, sort, null, category = name, db = BrowseDbReq(kind, name), sortFixed = true))
                    }
                }
            }
            else -> ColourKeyLogic.tabOf(a)?.let { t -> leave(); goTab(t) }
        }
    }
    // T-361: a card of the Watch Next row was selected: resume it like the card of the in-app "Continue watching" row
    LaunchedOnList(WatchNext.request) { all ->
        val r = WatchNext.request ?: return@LaunchedOnList
        if (all.isEmpty()) return@LaunchedOnList
        if (android.os.SystemClock.elapsedRealtime() - r.at > WatchNextLogic.REQUEST_TTL_MS) { WatchNext.request = null; return@LaunchedOnList }
        WatchStore.init(ctx)
        // Only a title of this profile's row: the activity is exported, so the id is not trusted
        val byId = all.firstOrNull { it.id == r.id }?.let { mapOf(it.id to it) } ?: return@LaunchedOnList
        val (e, item) = WatchNextLogic.row(WatchStore.entries, byId, Parental.adultOffHome, PrivateCats::isPrivate).firstOrNull() ?: return@LaunchedOnList
        General.startupHandled = true
        // T-361: after a start a series still has its placeholder episode, which has no address: load the episodes first (B-448).
        // The request stays set until then: clearing it cancels this effect
        val before = playing
        val ready = !LazySeries.isStub(item) || LazySeries.load(ctx, item) != null
        if (item.kind == Kind.LIVE || playing !== before) { WatchNext.request = null; return@LaunchedOnList }   // something else was started meanwhile
        RemoteUi.show = false
        top = null; trail.clear(); browse = null; cats = null; adding = false
        pushTop(item)
        if (!ready) { WatchNext.request = null; return@LaunchedOnList }   // the series page says why and tries again
        Sources.prepareResume(item, e)   // T-530
        if (playing !== before) { WatchNext.request = null; return@LaunchedOnList }
        val t = WatchStore.target(ctx, item, e)
        start(item, t.first, t.second, e.pos)
        // Clear the request only after the suspending call above, else this effect cancels itself before start()
        WatchNext.request = null
    }
    // T-383: a recommendation card opens the page of its title (nothing to resume). Only titles this app published are believed.
    LaunchedEffect(PreviewRow.request) {
        val r = PreviewRow.request ?: return@LaunchedEffect
        if (android.os.SystemClock.elapsedRealtime() - r.at > PreviewRowLogic.REQUEST_TTL_MS) { PreviewRow.request = null; return@LaunchedEffect }
        val item = withContext(BgWork.io) { runCatching { PreviewRow.resolve(ctx, r.id) }.getOrNull() }
        if (item != null) {
            General.startupHandled = true
            playing = null
            ViewLive.close()   // T-479: not under an open Appearance studio
            RemoteUi.show = false
            top = null; trail.clear(); browse = null; cats = null; adding = false
            pushTop(item)
        }
        PreviewRow.request = null
    }
    // T-361: keep the Watch Next row in step with the list, the resume points and the switch (during playback: at onStop)
    LaunchedEffect(Unit) {
        snapshotFlow {
            if (playing != null) null
            else listOf(PlaylistStore.channels.size, PlaylistStore.loading, General.watchNext, WatchStore.entries.toList())
        }.distinctUntilChanged().collectLatest { if (it != null) { delay(2_000); WatchNext.publish(ctx) } }
    }
    // T-655: "API keys" on the phone remote opens the same page on the TV (not in the simple mode, which has no settings)
    val keysReqBefore = remember { RemoteHub.openKeysReq }
    LaunchedEffect(RemoteHub.openKeysReq) {
        if (RemoteHub.openKeysReq == keysReqBefore || Boomer.enabled) return@LaunchedEffect
        RemoteUi.show = false
        // Already there: the cursor and a running "Enter on phone" stay as they are
        if (RemoteHub.keysPageShown && playing == null) return@LaunchedEffect
        General.startupHandled = true
        playing = null; top = null; trail.clear(); browse = null; cats = null; adding = false
        ViewLive.close()
        SettingsNav.openPage = SettingsNav.API_KEYS
        goTab(MenuLogic.SETTINGS)
    }
    // "Stop" on the phone: close the player
    LaunchedEffect(RemoteHub.closeTick) { if (RemoteHub.closeTick > 0 && playing != null) playing = null }
    // T-709: a title chosen in the Jellyfin window
    LaunchedEffect(Jellyfin.play) {
        Jellyfin.play?.let { (item, url, at) -> Jellyfin.play = null; start(item, item.title, url, at) }
    }
    // Reminders while the app is open: card with "Switch" (instead of a notification)
    var remindNow by remember { mutableStateOf<Reminder?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            if (remindNow == null) Reminders.pending(System.currentTimeMillis() / 1000).firstOrNull()?.let { r ->
                Reminders.markDone(ctx, r); remindNow = r
            }
            delay(15_000)
        }
    }

    // T-701: the watchlist searches the loaded guide, after a guide load, after a change of the words and every 30 minutes
    LaunchedEffect(Xmltv.channelCount, WatchList.version, Profiles.active, hasChannels) {
        if (!hasChannels || Kids.active) return@LaunchedEffect
        WatchList.init(ctx)
        delay(20_000)
        while (true) {
            runCatching { WatchList.scan(ctx, PlaylistStore.channels) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            delay(1_800_000)
        }
    }

    // Settings "Play last channel / last movie or series at start" (once per app start).
    // What counts is what ran last: a channel or a movie / series.
    LaunchedEffect(hasChannels) {
        // T-735: the last channel would connect before the tunnel is up and break when it comes up
        // T-737: with the kill switch it also waits while the app is blocked; "Reconnect" or "Continue without VPN" opens it
        if (hasChannels && !General.startupHandled && (AppVpn.connectingAtStart || AppVpn.blocked)) {
            val used = StartGate.used
            val wasBlocked = AppVpn.blocked
            AppVpn.awaitStart()
            snapshotFlow { AppVpn.blocked }.first { !it }
            // A key pressed during the wait: the viewer is already busy, nothing is opened over that
            if (StartGate.used && (!used || wasBlocked)) General.startupHandled = true
        }
        val all = PlaylistStore.channels   // T-263: read when the effect runs, not while composing
        if (all.isNotEmpty() && !General.startupHandled && WatchNext.request == null && PreviewRow.request == null) {
            General.startupHandled = true
            val lastId = History.ids.firstOrNull()
            val last = if (lastId == null || playing != null) null else all.firstOrNull { it.id == lastId }?.takeUnless(PrivateCats::isPrivate)   // T-563
            // #210: a chosen start channel always wins over what ran last (choosing one is the decision to start on it)
            val fixedId = if (playing == null) StartChannelLogic.target(General.startChannel) { id -> all.any { it.id == id && it.kind == Kind.LIVE } } else null
            val fixed = fixedId?.let { id -> all.firstOrNull { it.id == id } }
            if (fixed != null) start(fixed, fixed.title, fixed.url)
            else if (last != null && last.kind == Kind.LIVE && General.resumeLive) start(last, last.title, last.url)
            else if (last != null && last.kind != Kind.LIVE && General.resumeVod) {
                // only with a remembered position (fully watched movies do not start from the beginning; for series possibly the next episode)
                val e = WatchStore.entries.firstOrNull { it.itemId == last.id }
                if (e != null) resume(last, e)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().studioFrame().holeBackground(Bg, skipWhenCovered = true).fitScreenInset(playing == null)) {   // T-296: no fill while the billboard picture covers it
        val focusManager = LocalFocusManager.current
        val homeFocus = remember { BooleanArray(1) }
        // Scale of the design from the available width (see Design)
        val touch = isTouch()
        // T-430: from the pixels and the current density. After a change of the display size, maxWidth is still the one of the old density
        // while this is composed again, so the design scale lagged one step behind
        val screen = with(LocalDensity.current) { androidx.compose.ui.unit.DpSize(constraints.maxWidth.toDp(), constraints.maxHeight.toDp()) }
        val dk = TouchLayoutLogic.scale(screen.width.value, screen.height.value, touch)
        val slim = TouchLayoutLogic.narrow(screen.width.value, touch)
        val minSp = TouchLayoutLogic.minText(touch, LocalUiFactor.current)
        SideEffect { if (Design.k != dk) Design.k = dk; Design.narrow = slim; Design.minSp = minSp }
        val p = playing
        val d = detail ?: studioSeries?.takeIf { ViewLive.active }
        val b = browse
        val c = cats
        // T-056: name of the shown screen, for the opening time in the diagnostics log
        val shownName = when {
            p != null -> "Player"
            personTop != null -> "Person"
            d != null -> "Detail"
            b != null -> "Browse"
            c != null -> "Categories"
            adding -> "Add playlist"
            discoverSetup -> "Discover setup"
            tab == 4 && searchOpen -> "Search"
            tab == MenuLogic.DOWNLOADS -> "Downloads"
            tab == MenuLogic.DISCOVER -> "Discover"
            else -> "Tab $tab"
        }
        ScreenTimer(shownName)
        // T-069b: the home screen is drawn first and stays composed, hidden and not laid out, under a detail or person page
        // opened from it, so Back shows it at once (rows, scroll positions, images). Every other screen replaces it as before.
        // T-389: the simple mode, or its settings page, which shows the same screen as a preview
        val simple = Boomer.enabled || ViewLive.simple
        val homeBase = HomeKeepLogic.homeIsBase(p != null, b != null, c != null, adding || discoverSetup, simple, tab == 4 && searchOpen, tab == MenuLogic.DOWNLOADS,
            discover = tab == MenuLogic.DISCOVER)
        val pageOnTop = personTop != null || d != null
        // Checked when a page opens and again when Android reports low memory (then the hidden home screen is let go)
        val heapTight = remember(top, Mem.trimTick) { Mem.heapTight(HomeKeepLogic.HEAP_LIMIT) }
        // T-070: not with "Weak device" (saves the memory of the kept screen)
        val homeHidden = HomeKeepLogic.keepHidden(homeBase, pageOnTop, heapTight, HomeKeepLogic.ENABLED && DevicePerf.profile.keepHome)
        // The focus must not stay on a hidden card (keys would go there until the page takes the focus)
        LaunchedEffect(homeHidden) { if (homeHidden && homeFocus[0]) runCatching { focusManager.clearFocus(force = true) } }
        if (HomeKeepLogic.composeHome(homeBase, pageOnTop, homeHidden)) {
            KeepAliveBox(homeHidden, Modifier.fillMaxSize().onFocusChanged { homeFocus[0] = it.hasFocus }.screenEnter(tab)) { HomeScreen(
                tab = tab, onTab = { goTab(it) }, states = states,
                onOpen = open,
                onPlayNow = { i -> LastFocus.pending = i.id
                    // T-534: a started movie goes on at its kept place instead of overwriting it
                    val kept = ResumeTextLogic.startEntry(i, WatchStore.entries)
                    if (kept != null) resume(i, kept) else if (i.kind == Kind.SERIES) pushTop(i) else { if (i.kind != Kind.LIVE && !i.id.startsWith("rec:")) pushTop(i); start(i, i.title, i.url) } },
                onResume = { e, i ->
                    LastFocus.pending = i.id
                    resume(i, e)
                },
                onBrowse = { browse = BrowseState(it) },
                onCategories = { cats = it },
                onAdd = { DemoMode.exit(); addRestore = false; adding = true },
                onRestore = { DemoMode.exit(); addRestore = true; adding = true },
                hidden = homeHidden,
                startupPending = startupPending
            ) }
        }
        when {
            p != null -> WithChannels { all, liveAll ->
                // T-096: remembered. Before, every recomposition of this screen went through all channels and handed the
                // player a new list object, so the whole player screen was recomposed with it.
                val ctxList = ZapContext.list
                val zap = remember(p, liveAll, ctxList) {
                    if (p.live || p.archive != null) {
                        if (ctxList.any { it.id == p.itemId }) ctxList
                        else {
                            val index = ChannelIndexes.of(liveAll)
                            index.find(p.itemId)?.group?.let { index.group(it) } ?: emptyList()
                        }
                    } else emptyList()
                }
                val seriesBase = remember(p.itemId, all) {
                    if (p.live || p.archive != null) null else all.firstOrNull { it.id == p.itemId }?.let { LazySeries.full(it) }
                }
                // Series with a placeholder (e.g. Resume from the home screen): fetch episodes in the background, the player uses them right after
                val seriesItem by produceState(seriesBase, seriesBase, p.itemId) {
                    value = seriesBase
                    val b = seriesBase
                    if (b != null && LazySeries.isStub(b)) { LazySeries.load(ctx, b)?.let { value = it } }
                    // T-153: database mode, series not in the in-memory window: read it (with episodes) from the database, so the
                    // player can offer the next episode and "Continue watching" moves on instead of dropping the series
                    else if (SeriesLookupLogic.needsDatabaseLookup(b != null, p.live, p.archive != null, p.season, p.episode)) {
                        withContext(Dispatchers.IO) { DbMatch.byId(p.itemId) }?.takeIf { it.kind == Kind.SERIES && it.episodes.isNotEmpty() }?.let { value = it }
                    }
                }
                // New start from outside (e.g. reminder "Switch") during playback: rebuild the player
                key(p) {
                    PlayerScreen(p, zap, liveAll, seriesItem) {
                        // Live: back in Live TV on the channel opened last (also after switching in the player, and when it did not play)
                        // Live TV tab is 3 (see LiveTab: ContentFocus.tab = 3). Without this, a stream started from Home returns to Home.
                        // Exception: a stream started in the Sports Hub returns to the hub (maintainer, 23 Nov 2026); the hub restores
                        // its open pages and tab itself (HubMemory)
                        // T-387: "All Live TV settings" in the TV guide leads to the settings instead
                        val toSettings = AppNav.settingsAfterPlayer
                        AppNav.settingsAfterPlayer = false
                        if (!toSettings && (p.live || p.archive != null) && tab != MenuLogic.SPORT) {
                            LastFocus.pending = ChannelIndexes.of(liveAll).firstKnown(PrivateCats.shownIds(LiveHistoryLogic.returnTo(LastFocus.channel, History.ids)))?.id
                            tab = 3
                        }
                        playing = null
                        if (toSettings) goTab(MenuLogic.SETTINGS)
                    }
                }
            }
            // Round 17: every screen fades in softly (screenEnter); the player deliberately without an effect
            personTop != null -> key(personTop.id) { Box(Modifier.fillMaxSize().screenEnter()) { WithChannels { all, _ -> PersonScreen(personTop, all, onOpen = { pushTop(it) }, onBack = { popTop() }) } } }
            // T-389: the simple mode has a series page of its own; any other detail page does not exist there
            Boomer.enabled && d?.kind == Kind.SERIES -> key(d!!.id) {
                val shown = rememberShownVersion(d)
                key(shown.lang) { BoomerSeries(shown, onPlay = { t, url, pos -> start(shown, t, url, pos) }) { popTop() } }
            }
            d != null && !Boomer.enabled -> key(d.id) { Box(Modifier.fillMaxSize().screenEnter()) { WithChannels { all, _ ->
                // T-356: the version shown (a series may switch to its version in a preferred language) is played and recorded
                val shown = rememberShownVersion(d)
                // the page keeps its state per id, which the language versions of a series share: rebuild it per language
                // T-723: in the preview of the settings each layout starts anew
                key(shown.lang, if (ViewLive.active) AppSettings.seriesPage else 0) { DetailScreen(
                    shown, all, onPlay = { url, t, pos -> start(shown, t, url, pos) },
                    onPerson = { pushTop(it) }, onOpenItem = { pushTop(it) }, onBack = { popTop() }
                ) }
            } } }
            b != null -> Box(Modifier.fillMaxSize().screenEnter()) { WithChannels { all, _ -> BrowseScreen(
                b, gridState, tab, onOpen = open,
                onBack = { browse = null },
                onGoTab = { if (it != MenuLogic.EPG) { browse = null; cats = null }; goTab(it) },
                // Started from the cinema view: put the title's detail page underneath so "Back" lands there (not in the cinema view again)
                all = all, onPlay = { i, t, url, pos -> if (i.kind != Kind.LIVE) pushTop(i); start(i, t, url, pos) }, onPerson = { pushTop(it) }
            ) } }
            c != null -> Box(Modifier.fillMaxSize().screenEnter()) { CategoriesScreen(
                c, tab,
                onPick = { name, list, sort, genre ->
                    // #27: a provider category keeps the categories of its page, so the Category pill can switch between them
                    // T-276f/g: a category of a hub is only its list: no provider category of the same name behind it
                    val fixed = c.fixed
                    val sibs = BrowseSiblings.entries.takeIf { !fixed && genre == null && it.any { e -> e.first == name } }
                    // T-108e: a provider category can page from the database in the test build (list = exactly that category)
                    val dbReq = list.firstOrNull()?.kind?.takeIf { genre == null && it != Kind.LIVE && !fixed && !isTopEntry(name) }?.let { BrowseDbReq(it, name) }
                    browse = BrowseState(BrowseReq(name, list, sort, genre, category = if (genre == null && !fixed) name else null, siblings = sibs, db = dbReq, sortFixed = !isTopEntry(name), sortScope = BrowseSiblings.scope.takeIf { sibs != null },
                        // T-732: "New info" in the list reads the category again
                        from = c.made?.takeIf { !fixed && !isTopEntry(name) && c.area != null }?.let { BrowseFrom(if (c.area == CatOrder.MOVIE) 1 else 2, name, genre != null || c.ipvio[name] === list, it.list) }))
                },
                onOpen = open,
                onBack = { cats = null },
                onGoTab = {
                    if (it == MenuLogic.SETTINGS && StudioLogic.isStudio(SettingsNav.openPage)) studioCats = c
                    if (it != MenuLogic.EPG) cats = null; goTab(it)
                },
                onRebuilt = { cats = it }
            ) }
            adding -> Box(Modifier.fillMaxSize().screenEnter()) { AddPlaylistScreen(addRestore) { firstLoaded ->
                adding = false
                // T-494: after the first playlist the start page, also when the add screen was opened elsewhere (all lists deleted, demo)
                if (firstLoaded) tab = SettingsLogic.resolveStartTab(General.startTab, AppSettings.menuOrder.toList(), AppSettings.menuHidden.toList())
            } }
            // T-275g: setup step of Discover (new users only, see above); "Customize" opens Settings > Discover
            discoverSetup -> Box(Modifier.fillMaxSize().screenEnter()) { DiscoverSetupStep { a ->
                discoverSetup = false
                if (DiscoverIntroLogic.opensSettings(a)) { SettingsNav.openPage = SettingsNav.DISCOVER; goTab(MenuLogic.SETTINGS) }
            } }
            // Boomer mode: very simple home screen with big tiles instead of the normal UI
            simple -> WithChannels { all, _ -> BoomerHome(
                all, PlaylistStore.loading || startupPending, preview = !Boomer.enabled,
                onPlay = playSimple, onVod = openSimple, onResume = resumeSimple,
                onRetry = { retry.launch { PlaylistStore.savedUrl(ctx)?.let { PlaylistStore.load(ctx, it, false) } } }
            ) }
            tab == 4 && searchOpen -> Box(Modifier.fillMaxSize().screenEnter()) { SearchScreen(
                tab = tab, state = states[4],
                onOpen = open,
                onBrowse = { browse = BrowseState(it) },
                onTab = { goTab(it) },
                onPerson = { pushTop(it) }
            ) }
            tab == MenuLogic.DOWNLOADS -> Box(Modifier.fillMaxSize().screenEnter(tab)) { DownloadsTab(tab = tab, onTab = { goTab(it) },
                onPlay = { e -> start(Item(e.id, Kind.MOVIE, e.title, null, e.url, null, "Downloads"), e.title, e.url, 0L) }) }
            // T-275e: Discover replaces the home screen like Downloads. T-275f: "Play" as on Home (a series opens its detail
            // page, a movie starts with its detail page underneath), a card opens the detail page
            tab == MenuLogic.DISCOVER -> Box(Modifier.fillMaxSize().screenEnter(tab)) { DiscoverScreen(tab = tab, onTab = { goTab(it) },
                onPlay = { i -> LastFocus.pending = i.id; pushTop(i); if (i.kind != Kind.SERIES) start(i, i.title, i.url) },
                onOpen = open) }
            // Home screen: drawn above the screens (T-069b)
            else -> {}
        }
        // T-347 (#387): reload with the list on screen: a thin progress line above every page, not in the player or Simple mode
        if (p == null && !adding && !discoverSetup && !simple) ReloadLine(Modifier.align(Alignment.TopCenter))
        if (RemoteUi.show) RemoteOverlay(Modifier.align(Alignment.Center))
        // T-153: guide channel picker of the channel menu (Live TV and player)
        EpgPickerHost()
        EpgOffsetHost()   // T-728
        OwnLogoHost()
        PlanRecordingHost()
        if (playing == null) JellyfinHost()
        // W-004: not over the player or the add screen, and not at the same time as the update dialog
        if (p == null && !adding && !discoverSetup && BoomerLogic.allows(BoomerLogic.Notice.WHATS_NEW, Boomer.enabled) && (AppUpdate.available == null || AppUpdate.promptDismissed)) WhatsNewHost()
        // T-388: Appearance studio: settings in a rail, the real app smaller next to it (studioFrame)
        if (ViewLive.active) {
            val rows = rememberCoroutineScope()
            fun closeStudio(to: Int) {
                cats = studioCats; browse = null; studioCats = null
                if (to == MenuLogic.SETTINGS) ViewLive.tile = ViewLive.page
                if (to == MenuLogic.SETTINGS && ViewLive.page == StudioLogic.SPORT_HUB) SettingsNav.openPage = SettingsNav.SPORT   // T-404: back to the page it was opened from
                goTab(to)   // while the studio is still open: "Movies and series straight to the categories" does not apply to the way back
                ViewLive.close()
                rows.launch { states[MenuLogic.HOME].scrollToItem(0) }
            }
            AppearanceStudio(ctx, goTab = { goTab(it) }, closeLists = { cats = null; browse = null; studioSeries = null }, openSeries = {
                studioSeries = withContext(kotlinx.coroutines.Dispatchers.Default) {
                    val series = PlaylistStore.channels.toList().asSequence().filter { it.kind == Kind.SERIES && !PrivateCats.isPrivate(it) }
                    StudioLogic.sample(series) { i -> if (LazySeries.isStub(i)) 0 else i.episodes.distinctBy { it.season }.size }
                }
                studioSeries != null
            }) { closeStudio(ViewLive.returnTab) }
            // Playback from outside (a reminder) and the Home key end the studio
            val homeAt = remember { AppNav.homeSignal }
            LaunchedEffect(playing, AppNav.homeSignal) { if (playing != null || AppNav.homeSignal != homeAt) { studioCats = null; ViewLive.close() } }
        }
        // Genre detection in the background: unobtrusive at the top right, never in the player
        if (p == null && !adding && BoomerLogic.allows(BoomerLogic.Notice.GENRES, Boomer.enabled)) MetaBadge(Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = MetaBadgeEnd))
        remindNow?.let { r ->
            ReminderCard(r, Modifier.align(Alignment.TopCenter).padding(top = 24.dp), onClose = { remindNow = null }) {
                remindNow = null
                val ch = ChannelIndexes.of(liveNow()).find(r.chId)
                if (ch != null) { top = null; browse = null; cats = null; start(ch, ch.title, ch.url) }
            }
        }
    }
}
