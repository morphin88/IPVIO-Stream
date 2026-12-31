package com.ipvio.stream

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.HttpMediaDrmCallback
import androidx.media3.exoplayer.drm.LocalMediaDrmCallback

/**
 * T-680 (#347): the ClearKey of a playlist entry for Media3. [openStream] puts the [ClearKeyLogic.Config] as tag on the media
 * item; every other item is handled by Media3's own provider as before. Keys and license requests are never logged.
 */
@OptIn(UnstableApi::class)
class ClearKeyDrm : DrmSessionManagerProvider {
    // T-737: license requests pass the kill switch
    private val other = DefaultDrmSessionManagerProvider().apply { setDrmHttpDataSourceFactory(GatedDataSource.Factory(DefaultHttpDataSource.Factory())) }

    override fun get(mediaItem: MediaItem): DrmSessionManager {
        val config = mediaItem.localConfiguration?.tag as? ClearKeyLogic.Config ?: return other.get(mediaItem)
        val callback = if (config.keys.isNotEmpty()) {
            LocalMediaDrmCallback(ClearKeyLogic.license(config.keys).toByteArray(Charsets.UTF_8))
        } else {
            // without an address here, the one named in the manifest is used
            HttpMediaDrmCallback(config.licenseUrl, GatedDataSource.Factory(DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true))).also {
                for ((name, value) in config.headers) it.setKeyRequestProperty(name, value)
            }
        }
        return DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
            .build(callback)
    }
}
