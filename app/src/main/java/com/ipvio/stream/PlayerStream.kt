package com.ipvio.stream

import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes

/**
 * Open a stream. Media3 throws an IllegalStateException on setting if no source is built in for the format
 * (formerly with .mpd without the DASH module: crash on this line). false = not playable.
 * [liveOffsetMs] > 0: target live offset for this live stream (T-379e, see LiveEdgeLogic).
 */
internal fun openStream(player: androidx.media3.exoplayer.ExoPlayer, url: String, startMs: Long, item: MediaItem? = null, liveOffsetMs: Long = -1L): Boolean = try {
    // T-379a: the playlist's headers go to the player's holder; the player only ever sees the address without them
    val (clean, headers) = StreamHeaderLogic.split(url)
    StreamHeaders.apply(player, headers, PlayerUaLogic.hostOf(clean))
    val media = streamItem(clean, item, liveOffsetMs)
    // T-680: the playlist's ClearKey travels as the tag of the item, read by [ClearKeyDrm]
    val drm = ClearKeyLogic.of(url)
    player.setMediaItem(if (drm == null) media else media.buildUpon().setTag(drm).build(), startMs)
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

/** The media item for [clean] (an address without headers), built the same way for [openStream] and for a queued episode (T-686). */
internal fun streamItem(clean: String, item: MediaItem?, liveOffsetMs: Long = -1L): MediaItem {
    val itemUri = item?.localConfiguration?.uri?.toString()
    // T-657: Media3 reads the format from the path only; an HLS address that does not end in ".m3u8" has to say so
    val hlsType = if (HlsLogic.isHls(clean)) MimeTypes.APPLICATION_M3U8 else null
    return when {
        // T-379e: a live channel with repeated stalls near the live edge opens with a larger target offset (only when given, only without an item)
        item == null && liveOffsetMs > 0L -> MediaItem.Builder().setUri(clean).setMimeType(hlsType)
            .setLiveConfiguration(MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(liveOffsetMs).build()).build()
        item == null -> MediaItem.Builder().setUri(clean).setMimeType(hlsType).build()
        itemUri != null && StreamHeaderLogic.clean(itemUri).length != itemUri.length -> item.buildUpon().setUri(StreamHeaderLogic.clean(itemUri)).setMimeType(hlsType).build()
        hlsType != null -> item.buildUpon().setMimeType(hlsType).build()
        else -> item
    }
}
