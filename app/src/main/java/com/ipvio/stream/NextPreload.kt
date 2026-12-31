package com.ipvio.stream

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import java.io.IOException

/**
 * T-686 (#584): the next episode waits as the second playlist item (rules in [NextPreloadLogic]).
 *
 * The player never moves to it by itself: `pauseAtEndOfMediaItems` is on while an item waits. The screen changes the episode as
 * before (`playEpisode`), so progress, watched state and subtitles are written for the right episode. Every `setMediaItem`
 * (another title, another source, "Try again") throws the waiting item away.
 */
@OptIn(UnstableApi::class)
internal class NextPreload(private val player: ExoPlayer) : Player.Listener {
    /** Address whose preload failed: not queued again, it opens the usual way. */
    private var failed: String? = null
    private var switched = false

    fun queue(url: String, item: MediaItem) {
        if (url == failed || player.hasNextMediaItem()) return
        try {
            player.addMediaItem(streamItem(url, item))
            player.pauseAtEndOfMediaItems = true
        } catch (e: Exception) {
            failed = url   // unknown format: the usual way says so when the episode starts
        }
    }

    private fun drop() {
        val from = player.currentMediaItemIndex + 1
        if (from < player.mediaItemCount) player.removeMediaItems(from, player.mediaItemCount)
        player.pauseAtEndOfMediaItems = false
    }

    /** Moves to the waiting item if it is exactly this episode. false = the caller opens the stream as before. */
    fun play(url: String, item: MediaItem): Boolean {
        val next = player.currentMediaItemIndex + 1
        if (next >= player.mediaItemCount || player.playerError != null || player.playbackState == Player.STATE_IDLE) return false
        val waiting = player.getMediaItemAt(next).localConfiguration ?: return false
        val wanted = streamItem(url, item).localConfiguration ?: return false
        if (waiting.uri != wanted.uri || waiting.subtitleConfigurations != wanted.subtitleConfigurations) return false
        player.pauseAtEndOfMediaItems = false
        player.seekTo(next, 0L)
        player.removeMediaItems(0, next)
        player.playWhenReady = true
        switched = true
        return true
    }

    /** True once after [play] moved on. */
    fun takeSwitched(): Boolean = switched.also { switched = false }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (!player.hasNextMediaItem() && player.pauseAtEndOfMediaItems) player.pauseAtEndOfMediaItems = false
    }

    override fun onPlayerError(error: PlaybackException) = drop()

    /** A failed load of the waiting item drops it, so that the episode starts as without preloading. */
    val loads = object : AnalyticsListener {
        override fun onLoadError(eventTime: AnalyticsListener.EventTime, loadEventInfo: LoadEventInfo, mediaLoadData: MediaLoadData, error: IOException, wasCanceled: Boolean) {
            val next = player.currentMediaItemIndex + 1
            if (eventTime.windowIndex < next || next >= player.mediaItemCount) return
            failed = player.getMediaItemAt(next).localConfiguration?.uri?.toString()
            Diag.note("Next episode: preloading failed, it opens as usual")
            drop()
        }
    }
}
