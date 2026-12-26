package com.ipvio.stream

import androidx.media3.common.MediaItem

/**
 * Open a stream. Media3 throws an IllegalStateException on setting if no source is built in for the format
 * (formerly with .mpd without the DASH module: crash on this line). false = not playable.
 * [liveOffsetMs] > 0: target live offset for this live stream (T-379e, see LiveEdgeLogic).
 */
internal fun openStream(player: androidx.media3.exoplayer.ExoPlayer, url: String, startMs: Long, item: MediaItem? = null, liveOffsetMs: Long = -1L): Boolean = try {
    // T-379a: the playlist's headers go to the player's holder; the player only ever sees the address without them
    val (clean, headers) = StreamHeaderLogic.split(url)
    StreamHeaders.apply(player, headers, PlayerUaLogic.hostOf(clean))
    val itemUri = item?.localConfiguration?.uri?.toString()
    val media = when {
        // T-379e: a live channel with repeated stalls near the live edge opens with a larger target offset (only when given, only without an item)
        item == null && liveOffsetMs > 0L -> MediaItem.Builder().setUri(clean)
            .setLiveConfiguration(MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(liveOffsetMs).build()).build()
        item == null -> MediaItem.fromUri(clean)
        itemUri != null && StreamHeaderLogic.clean(itemUri).length != itemUri.length -> item.buildUpon().setUri(StreamHeaderLogic.clean(itemUri)).build()
        else -> item
    }
    player.setMediaItem(media, startMs)
    player.prepare()
    player.playWhenReady = true
    true
} catch (e: IllegalStateException) {
    false
} catch (e: IllegalArgumentException) {
    false
} catch (e: Exception) {
    false
}
