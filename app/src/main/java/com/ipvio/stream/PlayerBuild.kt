package com.ipvio.stream

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource

/**
 * T-342b (b2): the main player with the objects that belong to it. Built by [buildMainPlayer].
 * [loadControl] is told per stream whether it is on demand, [tsSplice] whether it is a live channel (both by `PlayerScreen`).
 */
class BuiltPlayer(
    val player: ExoPlayer,
    val loadControl: OnDemandLoadControl,
    val tsSplice: TsSpliceSwitch,
    /** T-342b (b3, b4): the track selection of the fresh player, to take preview mode off and to reset a kept player. */
    val baseTrackParams: TrackSelectionParameters,
    /** T-342b (b4): what the player read when it was built ([PlayerHandoverLogic.signature]). */
    val signature: String,
    /** T-674: which video decoder the player takes. */
    val videoDecoders: VideoDecoderSwitch,
    /** T-342b: `new`, `handover` or `kept` ([PlayerHandoverLogic]); written into the timing line. */
    val path: String = PlayerHandoverLogic.PATH_NEW
) {
    fun withPath(p: String) = BuiltPlayer(player, loadControl, tsSplice, baseTrackParams, signature, videoDecoders, p)
}

/**
 * T-342b (b2): moved here from `PlayerScreen` without a change (same builder calls, same order, same settings), so that one
 * function builds the main player. A later step can then build the same player for another screen.
 */
@OptIn(UnstableApi::class)
fun buildMainPlayer(ctx: Context): BuiltPlayer {
    PlaybackPrefs.init(ctx)   // T-379f: frame rate mode
    // T-269: told per stream whether it is on demand (movie, episode, catch-up), see OnDemandLoadControl
    val loadControl = Mem.loadControl(ctx)
    // T-268: told per stream whether it is a live channel; the TS extractor keeps live sample times continuous only then
    val tsSplice = TsSpliceSwitch()
    // Own HTTP settings: follows redirects even from http to https (many IPTV servers do that)
    // and gives up after 10 s connect time or 15 s read time instead of waiting forever.
    val plainHttp = DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(10_000)
        .setReadTimeoutMs(15_000)
    // T-235 (#104, #108): each request carries its playlist's User-Agent instead of the Android default (PlayerUaHttp)
    // T-379a: the playlist's own headers for the stream of this player (set by openStream)
    val headerHolder = StreamHeaderHolder()
    val http = PlayerUaHttp.wrap(ctx, plainHttp, headerHolder)
    // W-005/W-007: renderers wrapped for the subtitle and audio delay (no change while both are 0)
    val videoDecoders = VideoDecoderSwitch()
    val player = ExoPlayer.Builder(ctx, PlayerSync.wrap(SoftAudio.factory(ctx).setMediaCodecSelector(videoDecoders)))
        .setLoadControl(loadControl)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        // "tap://" = live buffer on the device (rewind, recording), everything else as before
        .setMediaSourceFactory(backBuffered(loadControl,
            // T-152: HLS whose live channels have no IDR frames (open GOP) only starts with non-IDR keyframes allowed
            NonIdrHlsMediaSourceFactory(
                // T-719: the larger read-ahead for movies (off by default) sits behind the finished downloads and the live buffer
                TapAwareDataSource.Factory(DownloadStore.playbackFactory(ctx, ReadAhead.factory(ctx, HostFailover.DataSourceWrapper.Factory(GatedDataSource.Factory(DefaultDataSource.Factory(ctx, http)))) { loadControl.isMovie })),
                // MKV files without a Cues index stay seekable (#10, see CuelessMkvExtractor)
                // T-268: live MPEG-TS keeps its sample times continuous when the provider's clock jumps (see TsSpliceExtractor)
                { dsf -> DefaultMediaSourceFactory(ctx, TsSpliceExtractor.Factory(CuelessMkvExtractor.Factory(), tsSplice)).setDataSourceFactory(dsf) },
                // Short network hiccups are retried inside the player (several times) instead of ending in an error
                IptvLoadErrorPolicy()
            ).setDrmSessionManagerProvider(ClearKeyDrm())   // T-680
        ))
        .build()
        .also {
            // Frame rate: only switch if the TV can do it seamlessly (no flashing); can be turned off under Settings > Player
            // T-379f: in "Always" the app asks the display itself (FrameRateProbe / DisplayRate), so Media3's seamless-only switch stays off
            it.videoChangeFrameRateStrategy = if (FrameRateModeLogic.media3Seamless(FrameRateModeLogic.mode(AppSettings.autoFps, PlaybackPrefs.fpsAlways))) C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS else C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }
    StreamHeaders.bind(player, headerHolder)
    ChannelOpenPerf.watch(player)   // T-342b (b1): test builds only
    PlaybackSummary.attach(player)   // T-379d: quality line per playback and summary in the report
    PlaybackSummary.watchBuffer(player, loadControl)   // T-719: buffer line per movie in the report
    return BuiltPlayer(player, loadControl, tsSplice, player.trackSelectionParameters, PlayerHandover.signature(ctx), videoDecoders)
}

/** T-672 (#585): with a back buffer, live channels drop played video at once as before; without one nothing is wrapped. */
@OptIn(UnstableApi::class)
private fun backBuffered(lc: OnDemandLoadControl, factory: MediaSource.Factory): MediaSource.Factory =
    if (lc.backBufferUs <= 0L) factory else BackBufferSourceFactory(factory, lc.backBufferUs) { lc.isOnDemand }
