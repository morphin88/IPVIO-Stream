package com.ipvio.stream

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/**
 * T-342b (b3, b4): hands a running player from one screen to the next, so a channel open does not build and connect again.
 *
 * - b3: the muted Home preview of a live channel is built like the main player ([buildMainPlayer]) and put in preview mode
 *   ([applyPreviewMode]). When OK opens that same channel ([offer] from `MainActivity.start`) the preview is not stopped; the player
 *   screen takes it ([obtain]), takes preview mode off and plays on. One connection to the provider at any time.
 * - b4: on Back the main player is stopped and reset, not released ([keep]); the next open uses it ([obtain]) or a new Home preview
 *   uses it. It is released when the app goes to the background, on low memory, before another player starts, on a 1 GB box
 *   (never kept there), after an error, and when a setting it was built with changed ([PlayerHandoverLogic.signature]).
 *
 * Switches: [PlayerHandoverSwitch]. Rules (pure, tested): [PlayerHandoverLogic]. All calls are made on the main thread.
 */
@OptIn(UnstableApi::class)
object PlayerHandover {
    /** The Home preview: its player, the channel it shows and what is known about it. */
    class Entry(val built: BuiltPlayer, val itemId: String) {
        @Volatile var url: String? = null
        @Volatile var hasFrame = false
        @Volatile var failed = false
        @Volatile var offered = false
        @Volatile var taken = false
    }

    @Volatile private var preview: Entry? = null
    private var kept: BuiltPlayer? = null

    /** What a built player depends on (see [PlayerHandoverLogic.signature]). */
    fun signature(ctx: Context): String = PlaybackPrefs.init(ctx).let { PlayerHandoverLogic.signature(
        AppSettings.bufferMode, AppSettings.bufferLearned, Mem.tier(ctx), AppSettings.autoFps, PlayerUaHttp.sources(ctx).toString(), PlaybackPrefs.soundMode, PlaybackPrefs.fpsAlways
    ) }

    // ---- b3: preview ----

    /** A preview player for [itemId] built like the main player, in preview mode. A kept player is used if there is one. */
    fun newPreview(ctx: Context, itemId: String): Entry {
        val app = ctx.applicationContext
        val built = takeKept(app) ?: buildMainPlayer(app)
        applyPreviewMode(app, built)
        built.tsSplice.on = true
        built.loadControl.setOnDemand(false)
        val e = Entry(built, itemId)
        PlaybackSummary.begin(itemId, true, null, preview = true)   // T-379d: the preview is no playback of the viewer, unless the player screen takes it over
        preview = e
        return e
    }

    /** Preview mode: no sound, no audio track, at most 720p and 4 Mbit/s, no frame rate switching, small buffer (as the old preview). */
    private fun applyPreviewMode(ctx: Context, b: BuiltPlayer) {
        val p = b.player
        val bp = PreviewBufferLogic.homePreview(Mem.tier(ctx))
        p.volume = 0f
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .setMaxVideoSize(BillboardLogic.LIVE_PREVIEW_MAX_W, BillboardLogic.LIVE_PREVIEW_MAX_H)
            .setMaxVideoBitrate(BillboardLogic.LIVE_PREVIEW_MAX_BITRATE)
            .build()
        p.videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        b.loadControl.setPreview(true, bp[1] * 1000L, bp[4].toLong())
    }

    /** Back to the settings of a new main player: sound, all tracks, no resolution cap, frame rate by the setting, no preview cap. */
    private fun undoPreviewMode(b: BuiltPlayer) {
        val p = b.player
        p.volume = 1f
        p.trackSelectionParameters = b.baseTrackParams
        p.videoChangeFrameRateStrategy = frameRateStrategy()
        b.loadControl.setPreview(false, 0L, 0L)
    }

    private fun frameRateStrategy(): Int =
        if (FrameRateModeLogic.media3Seamless(FrameRateModeLogic.mode(AppSettings.autoFps, PlaybackPrefs.fpsAlways))) C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS else C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF   // T-379f

    /** True while [player] is the Home preview and not (yet) taken: its events must not count for a channel open. */
    fun isPreviewing(player: Player): Boolean = preview?.let { it.built.player === player && !it.taken } == true

    /** True when the player screen took [player] (the preview must then neither stop nor release it). */
    fun isTaken(player: Player): Boolean = preview?.let { it.built.player === player && it.taken } == true || takenPlayers.contains(player)

    private val takenPlayers = java.util.Collections.newSetFromMap(java.util.WeakHashMap<Player, Boolean>())

    /** The preview ended without being taken (left Home, error, changed channel). */
    fun previewEnded(e: Entry) {
        if (preview === e) preview = null
    }

    /**
     * `MainActivity.start`: true = the Home preview is kept for the player screen (do not stop it); false = the caller stops the
     * preview as before. [url] is the address the player will open.
     */
    fun offer(item: Item, url: String): Boolean {
        if (!PlayerHandoverSwitch.handover) return false
        val e = preview ?: return false
        val p = e.built.player
        val ok = PlayerHandoverLogic.canTake(
            switchOn = true, live = item.kind == Kind.LIVE, archive = false,
            portal = StalkerLogic.isItem(url) || StalkerLogic.isItem(item.url),
            liveBuffer = LiveTimeshift.wanted(url), recording = Recorder.isRecording(item.id),
            previewItemId = e.itemId, itemId = item.id, previewUrl = e.url, url = url,
            previewFailed = e.failed || p.playerError != null, previewHasFrame = e.hasFrame, previewTaken = e.taken
        )
        if (ok) e.offered = true
        return ok
    }

    // ---- the player of the player screen ----

    /** The player for [req]: the offered preview (b3), a kept player (b4) or a new one. Main thread, once per player screen. */
    fun obtain(ctx: Context, req: PlayReq): BuiltPlayer = take(ctx, req).also { audioFocus(it.player, true) }

    /**
     * T-672 (#585): only the player of the player screen asks for the audio focus; the preview and the kept player do not.
     * Media3 then pauses or ducks when another app takes the sound, and resumes after a short loss.
     */
    private fun audioFocus(p: ExoPlayer, on: Boolean) = p.setAudioAttributes(AudioAttributes.DEFAULT, on)

    private fun take(ctx: Context, req: PlayReq): BuiltPlayer {
        val e = preview
        if (e != null && e.offered && !e.taken) {
            val p = e.built.player
            if (e.url == req.url && e.itemId == req.itemId && !e.failed && p.playerError == null && p.playbackState != Player.STATE_IDLE) {
                e.taken = true
                takenPlayers.add(p)
                preview = null
                if (LivePreviewHub.player === p) LivePreviewHub.player = null
                undoPreviewMode(e.built)
                val b = e.built.withPath(PlayerHandoverLogic.PATH_HANDOVER)
                ChannelOpenPerf.path(b.path)
                ChannelOpenPerf.mark(ChannelOpenPerfLogic.BUILT)
                ChannelOpenPerf.mark(ChannelOpenPerfLogic.FRAME)   // the picture never stopped
                return b
            }
            // not the same channel any more, or the preview broke: stop it (one connection at a time) and open the usual way
            e.offered = false
            runCatching { p.stop() }
        }
        val app = if (PlayerHandoverSwitch.keep) ctx.applicationContext else ctx
        val k = takeKept(app)
        val b = if (k != null) {
            k.player.videoChangeFrameRateStrategy = frameRateStrategy()
            k.withPath(PlayerHandoverLogic.PATH_KEPT)
        } else buildMainPlayer(app)
        ChannelOpenPerf.path(b.path)
        ChannelOpenPerf.mark(ChannelOpenPerfLogic.BUILT)
        return b
    }

    // ---- b4: kept player ----

    /**
     * Player screen left: keep [b] for the next open when allowed ([PlayerHandoverLogic.keepAllowed], [appVisible]). The caller has
     * stopped it. Returns true = kept (the caller must not release it).
     */
    fun keep(ctx: Context, b: BuiltPlayer, hadError: Boolean, appVisible: Boolean): Boolean {
        if (!appVisible || !PlayerHandoverLogic.keepAllowed(PlayerHandoverSwitch.keep, Mem.tier(ctx), hadError)) return false
        val p = b.player
        val reset = runCatching {
            p.stop()
            p.clearMediaItems()
            p.clearVideoSurface()
            audioFocus(p, false)
            p.volume = 1f
            p.playbackParameters = PlaybackParameters.DEFAULT
            p.repeatMode = Player.REPEAT_MODE_OFF
            p.pauseAtEndOfMediaItems = false
            p.trackSelectionParameters = b.baseTrackParams
        }.isSuccess
        if (!reset) return false
        takenPlayers.remove(p)
        b.videoDecoders.software = false   // T-674
        releaseKept("replaced")
        kept = b.withPath(PlayerHandoverLogic.PATH_NEW)
        return true
    }

    /** The kept player when it is still valid (same build-time settings), else released. */
    private fun takeKept(ctx: Context): BuiltPlayer? {
        val k = kept ?: return null
        kept = null
        if (!PlayerHandoverLogic.keptUsable(k.signature, signature(ctx))) {
            runCatching { k.player.release() }
            return null
        }
        return k
    }

    /** Release the kept player (app in the background, low memory, another player starts, switch off). */
    fun releaseKept(@Suppress("UNUSED_PARAMETER") reason: String) {
        val k = kept ?: return
        kept = null
        runCatching { k.player.release() }
    }
}
