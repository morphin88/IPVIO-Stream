package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.ensureActive

/**
 * Second stream in the live player (round 22): a separate, slim player next to the main picture.
 * Picture-in-picture (small window) or split screen (half width). Sound always comes from only one of the two streams.
 * The second stream preloads less and decodes at most 720p (PiP: SD) so weak devices are not overloaded.
 * Note: many providers allow only one connection per login – then the second stream drops and the app reports it.
 * T-557: in the background it pauses and is released like the main player; an ended stream is opened again ([SecondStreamState]).
 */
@Composable
internal fun SecondStream(item: Item, split: Boolean, audioOn: Boolean, modifier: Modifier, small: Boolean = false, grid: Boolean = false, startDelayMs: Long = 0L, muted: Boolean = false) {
    val ctx = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    // Hint for the user: why it failed and what to try (shown below the message)
    var tip by remember { mutableStateOf("") }
    // Few automatic tries after a break, and the app in the background (T-557)
    val state = remember { SecondStreamState() }
    var openTick by remember { mutableIntStateOf(0) }
    // small = tile of the multi view: lowest load (small picture, small buffer), because up to four players run at once
    val p = remember {
        PlayerHandover.releaseKept("second player")   // T-342b (b4): no other player while one is kept
        runCatching {
            val http = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(10_000)
                .setReadTimeoutMs(15_000)
            // T-222: PiP and split get a byte limit on low-RAM boxes (PreviewBufferLogic); the same values as before elsewhere
            val bp = PreviewBufferLogic.secondStream(Mem.tier(ctx), small)
            val lc = DefaultLoadControl.Builder()
                .setBufferDurationsMs(bp[0], bp[1], bp[2], bp[3])
                .apply { if (bp[4] > 0) setTargetBufferBytes(bp[4]) }
                // T-222: PiP/split on a low-RAM box always fills its minimum seconds first, so a high bitrate does not leave
                // a cushion of 2 s under the byte limit; above the minimum the byte limit applies
                .apply { if (PreviewBufferLogic.secondStreamTimeFirst(Mem.tier(ctx), small)) setPrioritizeTimeOverSizeThresholds(true) }
                .build()
            val headerHolder = StreamHeaderHolder()   // T-379a
            ExoPlayer.Builder(ctx, SoftAudio.factory(ctx))
                .setLoadControl(lc)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ctx).setDrmSessionManagerProvider(ClearKeyDrm()).setDataSourceFactory(HostFailover.DataSourceWrapper.Factory(GatedDataSource.Factory(DefaultDataSource.Factory(ctx, PlayerUaHttp.wrap(ctx, http, headerHolder))))))
                .build()
                .also {
                    StreamHeaders.bind(it, headerHolder)
                    it.addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            tip = secondStreamTip(error)
                            if (state.onFault(ended = false, SystemClock.elapsedRealtime())) openTick++ else failed = true
                        }
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) { failed = false; state.onReady(SystemClock.elapsedRealtime()) }
                            // T-557: ended by the server (common with IPTV): open again instead of a picture that stands still
                            if (playbackState == Player.STATE_ENDED) {
                                if (state.onFault(ended = true, SystemClock.elapsedRealtime())) openTick++ else { tip = secondStreamTip(null); failed = true }
                            }
                        }
                    })
                }
        }.getOrNull()
    }
    // Stop first: the second picture's sound ends at once when it leaves (T-051)
    DisposableEffect(Unit) {
        AppNav.smallPlayers.incrementAndGet()   // T-684: no retry of broken channels while a second picture streams
        onDispose { AppNav.smallPlayers.decrementAndGet(); runCatching { p?.stop() }; runCatching { p?.release() } }
    }
    // T-557: Home key, standby, other app: like the main player (T-157) paused at once, decoder and connection released after a while
    val lifecycle = remember(ctx) { findActivity(ctx)?.lifecycle }
    DisposableEffect(lifecycle) {
        val relH = Handler(Looper.getMainLooper())
        val releaseRun = Runnable { if (p != null && state.release(p.mediaItemCount)) runCatching { p.stop() } }
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_START -> { state.onStart(); relH.removeCallbacks(releaseRun) }
                Lifecycle.Event.ON_STOP -> { state.onStop(); relH.postDelayed(releaseRun, BackgroundReleaseLogic.DELAY_MS) }
                Lifecycle.Event.ON_PAUSE -> { state.onPause(p?.playWhenReady == true, failed); p?.pause() }
                Lifecycle.Event.ON_RESUME -> when (state.onResume(broken = p != null && (p.playerError != null || p.playbackState == Player.STATE_ENDED))) {
                    SecondStreamState.Back.OPEN -> openTick++
                    SecondStreamState.Back.PLAY -> { p?.seekToDefaultPosition(); p?.play() }
                    SecondStreamState.Back.NONE -> {}
                }
                else -> {}
            }
        }
        lifecycle?.addObserver(obs)
        onDispose { lifecycle?.removeObserver(obs); relH.removeCallbacks(releaseRun) }
    }
    // Limit resolution: SD is enough in the small window, split at most 720p
    // Multi view (small): the tile with sound gets a bit more, the muted one stays light (less load, less lag)
    // grid (T-053, four tiles): every tile stays light; the tile with sound may be a little larger
    LaunchedEffect(split, small, audioOn, grid) {
        runCatching {
            if (p != null) p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setMaxVideoSize(
                    if (grid) (if (audioOn) 854 else 640) else if (small) (if (audioOn) 960 else 640) else if (split) 1280 else 854,
                    if (grid) (if (audioOn) 480 else 360) else if (small) (if (audioOn) 540 else 360) else if (split) 720 else 480
                )
                .setMaxVideoBitrate(if (grid) (if (audioOn) 2_000_000 else 800_000) else if (small) (if (audioOn) 3_500_000 else 1_200_000) else Int.MAX_VALUE)
                .build()
        }
    }
    LaunchedEffect(item.url, openTick) {
        // Staggered start (T-053): the tiles of a grid do not all open their connections at the same moment
        if (state.begin(item.url)) { kotlinx.coroutines.delay(startDelayMs); tip = "" } else kotlinx.coroutines.delay(SecondStreamState.RETRY_MS)
        failed = false
        if (!state.mayOpen()) return@LaunchedEffect   // T-557: in the background; opened on the return
        // Stalker portal: fetch the real address from the portal only now
        val playUrl = runCatching { if (StalkerLogic.isItem(item.url)) StalkerApi.resolve(ctx, item.url) else item.url }.getOrNull()
        ensureActive()   // replaced by a newer start while the portal answered
        if (!state.mayOpen()) return@LaunchedEffect
        if (p == null || playUrl == null || !openStream(p, playUrl, C.TIME_UNSET)) failed = true
    }
    LaunchedEffect(audioOn, muted) { runCatching { p?.volume = if (audioOn && !muted) 1f else 0f } }
    val shape = RoundedCornerShape(if (split) 0.dp else DS.RadiusCard)
    Box(modifier.clip(shape).background(Color.Black).border(if (split) 0.dp else 2.dp, if (audioOn) Accent2 else DS.GlassLine, shape)) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    this.player = p
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        Row(
            Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(KeyWell).padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
        ) {
            if (audioOn) AppIcon(AIcon.Music, Accent2, size = 14.dp)
            Text(raw = true, text = item.title, color = Color.White, fontSize = DS.TextSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (failed) Box(Modifier.fillMaxSize().background(DS.Scrim), contentAlignment = Alignment.Center) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Zusatzbild nicht abspielbar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (tip.isNotEmpty()) Text(tip, color = Tok.TextMid, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 4)
            }
        }
    }
}

/** Short hint for a failed extra picture: what most likely happened and what to try. null = the server ended the stream. German key text (translated by Text). */
internal fun secondStreamTip(e: PlaybackException?): String {
    val code = e?.errorCode ?: 0
    val http = (e?.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode ?: 0
    return when {
        http == 404 || http == 410 -> "Dieser Sender ist beim Anbieter gerade nicht erreichbar. Probiere einen anderen."
        http in 400..599 -> "Dein Anbieter erlaubt vermutlich nur eine Verbindung gleichzeitig. Frage nach einem Zugang mit mehr Verbindungen."
        code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED || code == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            "Die Verbindung ist zu langsam oder wurde abgelehnt. Ein Sender in niedrigerer Qualität hilft oft."
        code in PlaybackException.ERROR_CODE_DECODER_INIT_FAILED..PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
            "Dein Gerät schafft zwei Videos gleichzeitig nicht. Wähle für beide Bilder SD-Sender."
        else -> "Probiere einen anderen Sender oder eine niedrigere Qualität."
    }
}

/** Saved settings for the second stream: arrangement, window size and corner (picture-in-picture), sound. */
object DualPrefs {
    val SIZES = listOf(220, 300, 400, 520)
    val SIZE_NAMES = listOf("Klein", "Mittel", "Groß", "Sehr groß")
    val CORNER_NAMES = listOf("Unten rechts", "Unten links", "Oben rechts", "Oben links")
    val ARRANGE_NAMES = listOf("Bild-in-Bild", "Geteilt")

    var split by mutableIntStateOf(0)
        private set
    var size by mutableIntStateOf(1)
        private set
    var corner by mutableIntStateOf(0)
        private set
    var audioSecond by mutableStateOf(false)
        private set
    private var inited = false

    fun init(c: Context) {
        if (inited) return
        inited = true
        val p = Profiles.sp(c, "ipvio_dual")
        split = p.getInt("split", 0).coerceIn(0, 1)
        size = p.getInt("size", 1).coerceIn(0, SIZES.lastIndex)
        corner = p.getInt("corner", 0).coerceIn(0, CORNER_NAMES.lastIndex)
        audioSecond = p.getBoolean("audio", false)
    }

    fun set(c: Context, split: Int = this.split, size: Int = this.size, corner: Int = this.corner, audio: Boolean = this.audioSecond) {
        this.split = split.coerceIn(0, 1)
        this.size = size.coerceIn(0, SIZES.lastIndex)
        this.corner = corner.coerceIn(0, CORNER_NAMES.lastIndex)
        this.audioSecond = audio
        Profiles.sp(c, "ipvio_dual").edit().putInt("split", this.split).putInt("size", this.size).putInt("corner", this.corner).putBoolean("audio", audio).apply()
    }
}

/** Position and size of the small window (picture-in-picture). Space remains at the bottom for the control bar. */
internal fun BoxScope.pipModifier(): Modifier {
    val align = when (DualPrefs.corner) {
        1 -> Alignment.BottomStart
        2 -> Alignment.TopEnd
        3 -> Alignment.TopStart
        else -> Alignment.BottomEnd
    }
    val bottom = DualPrefs.corner < 2
    val side = 28.dp
    return Modifier.align(align)
        .padding(start = side, end = side, top = if (bottom) 0.dp else 60.dp, bottom = if (bottom) 140.dp else 0.dp)
        .width(DualPrefs.SIZES[DualPrefs.size].dp).aspectRatio(16f / 9f)
}
