package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.delay

/**
 * T-104: the running preview player, so the full player can stop it before it opens its own connection (many providers
 * allow one connection per login). [stopNow] is called by `MainActivity.start`; leaving the home screen releases it too.
 */
object LivePreviewHub {
    @Volatile var player: ExoPlayer? = null

    fun stopNow() {
        runCatching { player?.stop() }
    }
}

private fun activityOf(c: Context): ComponentActivity? = when (c) {
    is ComponentActivity -> c
    is ContextWrapper -> activityOf(c.baseContext)
    else -> null
}

/**
 * T-104: muted preview of a live channel in the big preview of the home screen. Starts after
 * [BillboardLogic.LIVE_PREVIEW_DELAY_MS] of rest on the channel while [active] is true; fades in with the first frame.
 *
 * Ends when [active] turns false (the focus left the live card, the preview fades out, the home screen is hidden), when
 * the channel changes, when the app goes to the background, and when the full player starts ([LivePreviewHub]).
 * No sound: the audio track is not even selected. At most 720p and a small buffer. On an error it ends silently (the
 * channel logo stays). A TextureView is used so the preview's gradients and text are drawn over the video.
 * [onVideo] (T-524) reports true while the video view is on screen (it redraws with every video frame) and false when it goes.
 */
@Composable
fun LivePreview(item: Item, active: Boolean, modifier: Modifier = Modifier, startDelayMs: Long = BillboardLogic.LIVE_PREVIEW_DELAY_MS, onVideo: ((Boolean) -> Unit)? = null) {
    val ctx = LocalContext.current
    val lifecycle = remember(ctx) { activityOf(ctx) }?.lifecycle
    var resumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_PAUSE -> resumed = false
                Lifecycle.Event.ON_RESUME -> resumed = true
                else -> {}
            }
        }
        lifecycle?.addObserver(obs)
        onDispose { lifecycle?.removeObserver(obs) }
    }
    val run = active && resumed && !DevicePerf.reduceVisuals && !DemoMode.active && item.kind == Kind.LIVE
    // T-320b (test builds): LIVE_KEYS = a key press resets the preview (it is disposed and waits again); LIVE_LATE = a longer rest first
    // T-578: the key count is read only with that bit; read always, every key press recomposed the preview
    val liveKeys = BbSwitch.off(BillboardPerfLogic.LIVE_KEYS)
    val keyEpoch = LivePreviewLogic.keyEpoch(if (liveKeys) Billboard.keyTick else 0, liveKeys)
    val delayMs = LivePreviewLogic.startDelayMs(startDelayMs, BbSwitch.off(BillboardPerfLogic.LIVE_LATE))
    var started by remember(item.id, run, keyEpoch) { mutableStateOf(false) }
    LaunchedEffect(item.id, run, keyEpoch) {
        if (!run) return@LaunchedEffect
        delay(delayMs)
        started = true
    }
    if (!started) return
    var shown by remember(item.id) { mutableStateOf(false) }
    var failed by remember(item.id) { mutableStateOf(false) }
    // T-342b (b3): with the switch on the preview is built like the main player, so the player screen can take it over on OK
    val handEntry = remember(item.id) { if (PlayerHandoverSwitch.handover) runCatching { PlayerHandover.newPreview(ctx, item.id) }.getOrNull() else null }
    val player = remember(item.id) {
        if (handEntry != null) return@remember handEntry.built.player.also { p ->
            p.addListener(object : Player.Listener {
                override fun onRenderedFirstFrame() { handEntry.hasFrame = true; shown = true; ChannelOpenPerf.previewFrame(item.id) }
                override fun onPlayerError(error: PlaybackException) {
                    handEntry.failed = true
                    // after the player screen took the player an error is its business, not the preview's
                    if (!PlayerHandover.isTaken(p)) { failed = true; runCatching { p.stop() } }
                }
            })
        }
        PlayerHandover.releaseKept("legacy preview")   // T-342b (b4): no other player while one is kept
        runCatching {
            val http = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(8_000)
                .setReadTimeoutMs(12_000)
            // T-222: a smaller byte limit on low-RAM boxes (PreviewBufferLogic), the same values as before elsewhere
            val bp = PreviewBufferLogic.homePreview(Mem.tier(ctx))
            val lc = DefaultLoadControl.Builder()
                .setBufferDurationsMs(bp[0], bp[1], bp[2], bp[3])
                .setTargetBufferBytes(bp[4])
                .build()
            val headerHolder = StreamHeaderHolder()   // T-379a
            ExoPlayer.Builder(ctx, SoftAudio.factory(ctx))
                .setLoadControl(lc)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ctx).setDrmSessionManagerProvider(ClearKeyDrm()).setDataSourceFactory(HostFailover.DataSourceWrapper.Factory(GatedDataSource.Factory(DefaultDataSource.Factory(ctx, PlayerUaHttp.wrap(ctx, http, headerHolder))))))
                .build()
                .also { p ->
                    StreamHeaders.bind(p, headerHolder)
                    p.volume = 0f
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                        .setMaxVideoSize(BillboardLogic.LIVE_PREVIEW_MAX_W, BillboardLogic.LIVE_PREVIEW_MAX_H)
                        .setMaxVideoBitrate(BillboardLogic.LIVE_PREVIEW_MAX_BITRATE)
                        .build()
                    p.addListener(object : Player.Listener {
                        override fun onRenderedFirstFrame() { shown = true; ChannelOpenPerf.previewFrame(item.id) }
                        override fun onPlayerError(error: PlaybackException) { failed = true; runCatching { p.stop() } }
                    })
                }
        }.getOrNull()
    } ?: return
    val videoNow = androidx.compose.runtime.rememberUpdatedState(onVideo)
    val video = !failed
    DisposableEffect(player, video) {
        if (video) videoNow.value?.invoke(true)
        onDispose { if (video) videoNow.value?.invoke(false) }
    }
    DisposableEffect(player) {
        LivePreviewHub.player = player
        AppNav.smallPlayers.incrementAndGet()   // T-684: no retry of broken channels while a preview streams
        onDispose {
            AppNav.smallPlayers.decrementAndGet()
            // T-342b (b3): a player the player screen took over runs on; it is not the preview's any more
            if (handEntry != null && PlayerHandover.isTaken(player)) return@onDispose
            handEntry?.let { PlayerHandover.previewEnded(it) }
            runCatching { player.stop() }
            runCatching { player.release() }
            if (LivePreviewHub.player === player) LivePreviewHub.player = null
        }
    }
    LaunchedEffect(player) {
        // Stalker portal: the real address comes from the portal only now (as in the player)
        val url = runCatching { if (StalkerLogic.isItem(item.url)) StalkerApi.resolve(ctx, item.url) else item.url }.getOrNull()
        handEntry?.url = url   // T-342b (b3): the address the preview plays; a portal channel is never taken over (see PlayerHandoverLogic.canTake)
        if (url == null || !openStream(player, url, C.TIME_UNSET)) failed = true
    }
    val a by animateFloatAsState(if (shown && !failed) 1f else 0f, tween(if (Look.motion == 0) 0 else 500), label = "livePreview")
    // T-105: a still picture of the channel for its card, a moment after the preview shows a picture
    val texture = remember(item.id) { arrayOfNulls<TextureView>(1) }
    // T-320b (test builds, LIVE_SURFACE): a SurfaceView has its own surface, the window is not redrawn for every video frame; no still then
    val useSurface = BbSwitch.off(BillboardPerfLogic.LIVE_SURFACE)
    LaunchedEffect(item.id, shown) {
        if (!shown || useSurface) return@LaunchedEffect
        delay(3_000)
        texture[0]?.let { tv -> runCatching { LiveStills.captureTexture(ctx, tv, item.id) } }
    }
    if (useSurface) {
        AndroidView(
            factory = { c -> android.view.SurfaceView(c).also { sv -> if (!PlayerHandover.isTaken(player)) player.setVideoSurfaceView(sv) } },
            modifier = modifier,
            update = { v -> v.visibility = if (a > 0.01f) android.view.View.VISIBLE else android.view.View.INVISIBLE }
        )
        return
    }
    AndroidView(
        factory = { c -> TextureView(c).also { tv -> texture[0] = tv; if (!PlayerHandover.isTaken(player)) player.setVideoTextureView(tv) } },
        modifier = modifier.graphicsLayer { alpha = a }
    )
}
