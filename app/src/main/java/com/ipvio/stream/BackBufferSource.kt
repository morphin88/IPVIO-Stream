package com.ipvio.stream

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.StreamKey
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.MediaPeriod
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.WrappingMediaSource
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

/**
 * T-672 (#585): the player keeps played video for a short rewind, and that length holds for every stream it opens. These
 * wrappers take it away again for live channels: only [MediaPeriod.discardBuffer] differs, everything else is passed on.
 */
@OptIn(UnstableApi::class)
class BackBufferSourceFactory(
    private val inner: MediaSource.Factory,
    private val backBufferUs: Long,
    private val onDemand: () -> Boolean
) : MediaSource.Factory {
    override fun setDrmSessionManagerProvider(p: DrmSessionManagerProvider): MediaSource.Factory {
        inner.setDrmSessionManagerProvider(p); return this
    }

    override fun setLoadErrorHandlingPolicy(p: LoadErrorHandlingPolicy): MediaSource.Factory {
        inner.setLoadErrorHandlingPolicy(p); return this
    }

    override fun getSupportedTypes(): IntArray = inner.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource =
        object : WrappingMediaSource(inner.createMediaSource(mediaItem)) {
            override fun createPeriod(id: MediaSource.MediaPeriodId, allocator: Allocator, startPositionUs: Long): MediaPeriod =
                TrimmedPeriod(mediaSource.createPeriod(id, allocator, startPositionUs), backBufferUs, onDemand)

            override fun releasePeriod(mediaPeriod: MediaPeriod) = mediaSource.releasePeriod((mediaPeriod as TrimmedPeriod).inner)
        }
}

// Kotlin's "by" does not forward the default methods of a Java interface, so those are passed on by hand.
@OptIn(UnstableApi::class, ExperimentalApi::class)
private class TrimmedPeriod(
    val inner: MediaPeriod,
    private val backBufferUs: Long,
    private val onDemand: () -> Boolean
) : MediaPeriod by inner {
    override fun prepare(callback: MediaPeriod.Callback, positionUs: Long) {
        inner.prepare(object : MediaPeriod.Callback {
            override fun onPrepared(mediaPeriod: MediaPeriod) = callback.onPrepared(this@TrimmedPeriod)
            override fun onContinueLoadingRequested(source: MediaPeriod) = callback.onContinueLoadingRequested(this@TrimmedPeriod)
        }, positionUs)
    }

    override fun discardBuffer(positionUs: Long, toKeyframe: Boolean) {
        val vod = onDemand()
        inner.discardBuffer(PlayerFocusBufferLogic.discardUpToUs(vod, positionUs, backBufferUs), vod && toKeyframe)
    }

    override fun getStreamKeys(trackSelections: MutableList<ExoTrackSelection>): MutableList<StreamKey> = inner.getStreamKeys(trackSelections)

    override fun setEndPositionUs(endPositionUs: Long): Long = inner.setEndPositionUs(endPositionUs)

    override fun setUsesStreamPrerollFlags() = inner.setUsesStreamPrerollFlags()
}
