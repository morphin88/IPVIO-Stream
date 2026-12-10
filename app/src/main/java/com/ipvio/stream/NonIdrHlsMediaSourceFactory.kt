package com.ipvio.stream

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.Util
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory

/**
 * T-152: media source factory that sends HLS to an [HlsMediaSource] whose TS extractor accepts non-IDR keyframes, and
 * everything else to the default factory unchanged. HLS items with side-loaded subtitles also stay on the default factory,
 * because only it merges them.
 *
 * Why: many broadcast IPTV channels are relayed as open-GOP H.264 (I-frames that are not IDR frames, no IDR at all
 * in a segment). Media3's TS reader only treats IDR frames as keyframes by default, so the video renderer never gets
 * a start frame: audio is ready, video stays in buffering, the stall watchdog reconnects in a loop and the old
 * segments eventually return 404 ("This channel no longer exists at the provider").
 */
class NonIdrHlsMediaSourceFactory(
    dataSourceFactory: DataSource.Factory,
    defaultFactory: (DataSource.Factory) -> MediaSource.Factory,
    loadErrorPolicy: LoadErrorHandlingPolicy,
) : MediaSource.Factory {
    private val other: MediaSource.Factory = defaultFactory(dataSourceFactory).setLoadErrorHandlingPolicy(loadErrorPolicy)
    private val hls: MediaSource.Factory = HlsMediaSource.Factory(dataSourceFactory)
        .setExtractorFactory(DefaultHlsExtractorFactory(DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES, true))
        .setLoadErrorHandlingPolicy(loadErrorPolicy)

    override fun setDrmSessionManagerProvider(p: DrmSessionManagerProvider): MediaSource.Factory {
        other.setDrmSessionManagerProvider(p); hls.setDrmSessionManagerProvider(p); return this
    }

    override fun setLoadErrorHandlingPolicy(p: LoadErrorHandlingPolicy): MediaSource.Factory {
        other.setLoadErrorHandlingPolicy(p); hls.setLoadErrorHandlingPolicy(p); return this
    }

    override fun getSupportedTypes(): IntArray = other.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val cfg = mediaItem.localConfiguration
        val type = if (cfg == null) C.CONTENT_TYPE_OTHER else Util.inferContentTypeForUriAndMimeType(cfg.uri, cfg.mimeType)
        // Side-loaded subtitles (subtitle search) are merged only by the default factory: keep those items there.
        val sideLoaded = cfg?.subtitleConfigurations?.isNotEmpty() == true
        return if (type == C.CONTENT_TYPE_HLS && !sideLoaded) hls.createMediaSource(mediaItem) else other.createMediaSource(mediaItem)
    }
}
