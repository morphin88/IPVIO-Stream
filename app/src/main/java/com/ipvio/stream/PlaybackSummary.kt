package com.ipvio.stream

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener

/**
 * T-379d: per playback quality data from Media3's [PlaybackStatsListener] (no new dependency). The listener reports a finished
 * playback (channel change, stop, release); [PlaybackSummaryLogic] decides whether it is worth a line, rates it and keeps the last 20.
 * Memory only: nothing is stored, nothing leaves the device except the diagnostics report the viewer copies. Rules and tests:
 * [PlaybackSummaryLogic]. The player screen calls [begin] when it opens a stream; the Home preview calls it with `preview = true`.
 */
object PlaybackSummary {
    private val lock = Any()
    private var contexts: List<PlaybackSummaryLogic.Ctx> = emptyList()
    private var stats: List<PlaybackSummaryLogic.Stat> = emptyList()

    /** T-719: the load control of the main player, for the buffer line of movies. */
    private var bufferSource = java.lang.ref.WeakReference<OnDemandLoadControl>(null)

    /** A stream opens ([key] = the item id, only turned into a tag). [providerHost] null = not known. [movie]: a movie or episode (T-719). */
    fun begin(key: String, live: Boolean, providerHost: Boolean?, preview: Boolean = false, movie: Boolean = false) {
        val c = PlaybackSummaryLogic.Ctx(
            PlaybackSummaryLogic.tagOf(key), if (preview) PlaybackSummaryLogic.Kind.PREVIEW else PlaybackSummaryLogic.Kind.MAIN,
            SystemClock.elapsedRealtime(), live, providerHost
        )
        c.movie = movie
        synchronized(lock) { contexts = PlaybackSummaryLogic.begin(contexts, c) }
    }

    /** Listens on [player] for its whole life (the main player is built once per screen; a kept player keeps the listeners). */
    fun attach(player: ExoPlayer) {
        player.addAnalyticsListener(PlaybackStatsListener(false) { _, s -> onStats(s) })
        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onVideoDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                synchronized(lock) { contexts.lastOrNull()?.videoDecoder = decoderName }
            }
            override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) {
                synchronized(lock) { contexts.lastOrNull()?.audioDecoder = decoderName }
            }
            // T-379e: a stall right at the live edge of a live channel (not after a seek) counts for that channel
            private var wasReady = false
            private var lastSeekAt = 0L
            override fun onPositionDiscontinuity(eventTime: AnalyticsListener.EventTime, oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) lastSeekAt = SystemClock.elapsedRealtime()
            }
            override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
                if (state == Player.STATE_BUFFERING && wasReady && player.playWhenReady && SystemClock.elapsedRealtime() - lastSeekAt > 5_000L) {
                    val c = synchronized(lock) { contexts.lastOrNull() }
                    val off = player.currentLiveOffset
                    val target = player.currentMediaItem?.liveConfiguration?.targetOffsetMs ?: C.TIME_UNSET
                    if (c != null && c.live && c.kind == PlaybackSummaryLogic.Kind.MAIN && off != C.TIME_UNSET && LiveEdgeLogic.nearEdge(off, target)) LiveEdgeLogic.memory.note(c.tag, off)
                }
                wasReady = state == Player.STATE_READY
            }
            override fun onVideoInputFormatChanged(eventTime: AnalyticsListener.EventTime, format: Format, decoderReuseEvaluation: DecoderReuseEvaluation?) {
                if (format.frameRate > 0f) synchronized(lock) { contexts.lastOrNull()?.fps = format.frameRate }
            }
        })
    }

    /**
     * T-719: notes for a movie when it is interrupted and when it goes on ([MovieBufferLog]); the line goes out with the
     * playback's quality line. Only listens. [control] says bitrate, byte limit and how much was buffered.
     */
    fun watchBuffer(player: ExoPlayer, control: OnDemandLoadControl) {
        bufferSource = java.lang.ref.WeakReference(control)
        player.addAnalyticsListener(object : AnalyticsListener {
            private var ready = false
            private var seeking = false
            private var open: MovieBufferLog? = null

            private fun close(resumed: Boolean) {
                open?.ended(SystemClock.elapsedRealtime(), resumed)
                open = null
            }

            override fun onPositionDiscontinuity(eventTime: AnalyticsListener.EventTime, oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (reason != Player.DISCONTINUITY_REASON_SEEK && reason != Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) return
                seeking = true
                close(resumed = false)
            }

            override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
                if (state == Player.STATE_BUFFERING && ready && !seeking && player.playWhenReady) {
                    val c = synchronized(lock) { contexts.lastOrNull() }
                    if (c != null && c.movie && c.kind == PlaybackSummaryLogic.Kind.MAIN) {
                        see(c.buffer)
                        c.buffer.began(SystemClock.elapsedRealtime(), player.totalBufferedDuration)
                        open = c.buffer
                    }
                } else if (state == Player.STATE_READY) {
                    close(resumed = true)
                    seeking = false
                } else if (state != Player.STATE_BUFFERING) close(resumed = false)
                ready = state == Player.STATE_READY
            }
        })
    }

    private fun see(log: MovieBufferLog) {
        bufferSource.get()?.let { log.see(it.reportBps, it.reportLimitBytes, it.reportMostUs) }
    }

    private fun onStats(s: PlaybackStats) {
        val elapsed = s.totalElapsedTimeMs
        val start = SystemClock.elapsedRealtime() - elapsed
        val c = synchronized(lock) { PlaybackSummaryLogic.pick(contexts, start) }
        if (c == null || c.kind == PlaybackSummaryLogic.Kind.PREVIEW) return   // the Home preview is not a playback of the viewer
        val join = s.meanJoinTimeMs
        val stat = PlaybackSummaryLogic.Stat(
            c.live, c.providerHost, s.totalPlayTimeMs, if (join < 0L) -1L else join, s.totalRebufferCount, s.totalRebufferTimeMs,
            s.totalDroppedFrames.toInt(), s.meanVideoFormatBitrate.coerceAtLeast(0), c.fps, c.videoDecoder, c.audioDecoder, s.fatalErrorCount
        )
        // T-719: a movie that was interrupted is worth its buffer line even when it hardly played
        if (!PlaybackSummaryLogic.recordable(stat) && c.buffer.interruptions == 0) { c.buffer.reset(); return }
        if (PlaybackSummaryLogic.recordable(stat)) {
            synchronized(lock) { stats = PlaybackSummaryLogic.push(stats, stat) }
            Diag.note(PlaybackSummaryLogic.line(stat))
        }
        if (c.movie) {
            see(c.buffer)
            Diag.note(c.buffer.line(SystemClock.elapsedRealtime(), ReadAhead.report(c.startedAt)))
        }
        c.buffer.reset()
    }

    /** Report value: the summary of the last 20 playbacks. */
    fun summaryText(): String = synchronized(lock) { PlaybackSummaryLogic.summary(stats) }

    /** T-577 (S7-26): the frame rate setting as the report names it. */
    internal fun frameRateText(m: FrameRateModeLogic.Mode): String = when (m) {
        FrameRateModeLogic.Mode.OFF -> "off"
        FrameRateModeLogic.Mode.SEAMLESS -> "only seamless"
        FrameRateModeLogic.Mode.ALWAYS -> "always"
    }

    /** Report value: the player settings that matter for smooth playback. */
    fun settingsText(ctx: Context): String {
        PlaybackPrefs.init(ctx)
        return PlaybackSummaryLogic.settingsLine(
            AppSettings.bufferMode, AppSettings.bufferLearned, PlaybackPrefs.tunneling,
            frameRateText(FrameRateModeLogic.mode(AppSettings.autoFps, PlaybackPrefs.fpsAlways)), PlaybackPrefs.retryLevel, PlaybackPrefs.soundMode, SoftAudio.checkedResult()
        )
    }
}
