package com.ipvio.stream

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import androidx.media3.ui.PlayerView

/**
 * T-270: tells the display the frame rate of a stream whose format declares none (typical live MPEG-TS), taken from the
 * presentation timestamps of the first 16 rendered frames (about 0.3 s at 50 fps). Maths: [FrameRateProbeLogic].
 *
 * Media3 already switches the display mode from the format's rate and, without one, from its own estimator, which needs
 * 15 durations that differ by under 1 ms. This probe adds the case of uneven timestamps and acts as soon as 16 frames
 * were seen. It does the same call Media3 makes (`Surface.setFrameRate`, only if the change is seamless, Android 11 and
 * newer), on the player's SurfaceView, and only when "Adapt frame rate" is on and the format reports no rate. It never
 * changes playback, the buffers or the decoder.
 */
@OptIn(UnstableApi::class)
class FrameRateProbe private constructor(private val player: ExoPlayer, private val view: () -> PlayerView?) : VideoFrameMetadataListener, Player.Listener {
    private val main = Handler(Looper.getMainLooper())

    // Touched only on the playback thread (onVideoFrameAboutToBeRendered).
    private val state = FrameRateProbeState()
    private var lastFormat: Format? = null
    private var skip = false

    /** Set on the main thread (player events), read and cleared on the playback thread. */
    @Volatile private var resetRequested = true

    /** R-20: playback speed, set on the main thread, read on the playback thread. */
    @Volatile private var speed = 1f

    /** Rate this probe last set on the surface; main thread only. */
    private var applied = 0f

    /** R-09: the rate found for the stream that plays now, 0 = none (cleared with every probe reset); main thread only. */
    private var streamRate = 0f

    override fun onVideoFrameAboutToBeRendered(presentationTimeUs: Long, releaseTimeNs: Long, format: Format, mediaFormat: android.media.MediaFormat?) {
        if (resetRequested || format != lastFormat) {
            resetRequested = false
            lastFormat = format
            state.reset()
            // A format that reports its rate is left to Media3 (it sets the same rate itself); R-20: so is another playback speed.
            skip = !FrameRateProbeLogic.probeAllowed(format.frameRate, speed)
        }
        if (skip || state.done) return
        if (!state.onFrame(presentationTimeUs)) return
        val fps = state.fps
        runCatching {
            android.util.Log.i(
                "IPVIO-FPS",
                if (fps > 0f) "probe: $fps fps from ${FrameRateProbeLogic.FRAMES} frames, gaps ms ${FrameRateProbeLogic.gapsText(state.lastWindow)}"
                else "probe: no trustworthy rate, gaps ms ${FrameRateProbeLogic.gapsText(state.lastWindow)}"
            )
        }
        main.post { setOnSurface(fps) }
    }

    override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) { resetRequested = true; streamRate = 0f }
    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) { resetRequested = true; streamRate = 0f }
    override fun onPlaybackStateChanged(playbackState: Int) { if (playbackState == Player.STATE_IDLE) { resetRequested = true; streamRate = 0f } }

    /** R-20: at another speed than 1x the probe stands down and takes back a rate it set; at 1x it measures again. */
    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
        if (speed == playbackParameters.speed) return
        speed = playbackParameters.speed
        resetRequested = true
        streamRate = 0f
        if (speed != 1f) setOnSurface(0f)
    }

    /** R-09: a frame was rendered for the first time on the current surface (also a new one): set the stream's rate again. */
    override fun onRenderedFirstFrame() {
        // T-379f "Always": the stream's rate (probe, else the one its format declares) is asked for even when the change is not seamless
        if (always()) {
            val rate = FrameRateModeLogic.rateFor(streamRate, player.videoFormat?.frameRate ?: 0f)
            if (rate > 0f && speed == 1f) setOnSurface(rate)
            return
        }
        if (FrameRateProbeLogic.reapply(streamRate, AppSettings.autoFps, Build.VERSION.SDK_INT)) setOnSurface(streamRate)
    }

    /**
     * [fps] > 0: ask for that rate. 0: the probe found none; take back a rate this probe set for an earlier stream, so the
     * display does not keep a wrong mode.
     */
    private fun setOnSurface(fps: Float) {
        if (always()) { applyAlways(fps); return }
        if (Build.VERSION.SDK_INT < 30) return
        if (!AppSettings.autoFps) return
        if (fps <= 0f && applied <= 0f) return
        val surface = (view()?.videoSurfaceView as? SurfaceView)?.holder?.surface ?: return
        if (!surface.isValid) return
        runCatching { surface.setFrameRate(fps, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE) }.onSuccess { applied = fps; streamRate = fps }
    }

    /** T-379f: "Match frame rate: Always" is chosen (it only counts while "Match frame rate" is on). */
    private fun always(): Boolean = AppSettings.autoFps && PlaybackPrefs.fpsAlways

    /** T-379f: [DisplayRate.apply] for [fps] (0 = give back); Android 12+ on the surface, Android 6 to 11 as the window's display mode. */
    private fun applyAlways(fps: Float) {
        if (fps <= 0f && applied <= 0f) return
        val v = view()
        val surface = (v?.videoSurfaceView as? SurfaceView)?.holder?.surface
        val window = v?.context?.let { findActivity(it) }?.window
        val line = DisplayRate.apply(window, surface, fps) ?: return
        applied = fps
        streamRate = fps
        Diag.note(line)
    }

    companion object {
        // weak values: a probe refers to its view and the view to the player, which must stay collectable
        private val installed = java.util.WeakHashMap<ExoPlayer, java.lang.ref.WeakReference<FrameRateProbe>>()

        /** Starts probing for [player]. [view] gives the player's view (null while there is none). Lives as long as the player. */
        fun install(player: ExoPlayer, view: () -> PlayerView?): FrameRateProbe {
            // T-342b (b4): a kept player gets a new probe for its next screen; the old one (of the old view) is taken off first
            installed[player]?.get()?.let { old -> runCatching { player.removeListener(old) } }
            val probe = FrameRateProbe(player, view)
            installed[player] = java.lang.ref.WeakReference(probe)
            player.setVideoFrameMetadataListener(probe)
            player.addListener(probe)
            return probe
        }
    }
}
