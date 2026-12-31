package com.ipvio.stream

import android.os.Handler
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer

/**
 * T-267: seamless live reconnect with a queued copy (rules and reasoning in [LiveCopyLogic]).
 *
 * Added as a listener of the main player (PlayerScreen). While a live progressive channel plays, one copy of the same media item
 * waits as the next playlist item. The copy opens its connection only after the first one has ended (ExoPlayer loads the next
 * period only when the loading one is fully buffered and its duration is known), so the account never has two connections for one
 * channel. A zap, a quality switch, a rewind or a recording starts with `setMediaItem`, which removes the copy with the rest of the
 * playlist. Without a copy the app keeps its old path: `STATE_ENDED`, 800 ms, `LiveTimeshift.reconnect`.
 *
 * Idea after VesperTV `VideoPlayer.queueLiveCopy` / `liveStallCheck`; written for IPVIO's player.
 *
 * @param channel what the screen shows right now (live, catch-up, portal address); read at the time of each decision.
 */
internal class LiveCopy(
    private val player: ExoPlayer,
    private val h: Handler,
    private val channel: () -> LiveCopyLogic.Channel,
) : Player.Listener {
    private var moves = 0
    private val moveTimes = ArrayList<Long>()
    private var released = false

    private val stallCheck = Runnable {
        if (released) return@Runnable
        if (LiveCopyLogic.skipToCopy(player.playbackState, player.isLoading, player.hasNextMediaItem())) {
            Diag.note(LiveCopyLogic.stalledNote())
            player.seekToNextMediaItem()
        }
    }

    /** The decision of [LiveCopyLogic.wanted] for the item that plays now. */
    private fun wanted(): Boolean {
        if (released) return false
        val cfg = player.currentMediaItem?.localConfiguration ?: return false
        val c = channel()
        return LiveCopyLogic.wanted(
            live = c.live,
            archive = c.archive,
            timeshiftActive = LiveTimeshift.active,
            portalAddress = c.portalAddress,
            progressive = Util.inferContentTypeForUriAndMimeType(cfg.uri, cfg.mimeType) == C.CONTENT_TYPE_OTHER,
            itemIsLive = player.isCurrentMediaItemLive,
            tooFast = LiveCopyLogic.tooFast(moveTimes, System.currentTimeMillis()),
        )
    }

    private fun queueCopy() {
        val item = player.currentMediaItem ?: return
        player.addMediaItem(item)
    }

    private fun dropCopies() {
        h.removeCallbacks(stallCheck)
        val from = LiveCopyLogic.dropFrom(player.currentMediaItemIndex, player.mediaItemCount)
        if (from >= 0) player.removeMediaItems(from, player.mediaItemCount)
    }

    override fun onPlaybackStateChanged(state: Int) {
        h.removeCallbacks(stallCheck)
        if (!channel().live) return   // T-686: a queued episode is not a copy
        when (LiveCopyLogic.onState(state, player.hasNextMediaItem(), wanted())) {
            LiveCopyLogic.Action.QUEUE -> queueCopy()
            LiveCopyLogic.Action.DROP -> dropCopies()
            LiveCopyLogic.Action.WATCH_STALL -> h.postDelayed(stallCheck, LiveCopyLogic.STALL_MS)
            LiveCopyLogic.Action.NONE -> {}
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (!channel().live || !LiveCopyLogic.movedOn(reason)) return
        h.removeCallbacks(stallCheck)
        // The finished item goes; the current one is index 0 again, as after a fresh start.
        val done = LiveCopyLogic.finishedItems(reason, player.currentMediaItemIndex)
        if (done > 0) player.removeMediaItems(0, done)
        moves++
        val now = System.currentTimeMillis()
        moveTimes.add(now)
        moveTimes.removeAll { now - it >= LiveCopyLogic.FAST_WINDOW_MS }
        Diag.note(LiveCopyLogic.movedNote(moves))
        if (LiveCopyLogic.queueAfterMove(wanted(), player.hasNextMediaItem())) queueCopy()
    }

    /** The screen closes: no pending check, no more changes of the playlist. */
    fun release() {
        released = true
        h.removeCallbacks(stallCheck)
    }
}
