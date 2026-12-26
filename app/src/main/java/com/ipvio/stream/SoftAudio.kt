package com.ipvio.stream

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink

/**
 * Software audio decoder (FFmpeg): plays audio formats like AC3, E-AC3, DTS or TrueHD even when the device cannot
 * decode them itself – typical with Bluetooth headphones (AirPods), where there is no passthrough output to the receiver.
 * Stays as before if the library is missing or does not match the Media3 version: the test creates the
 * decoder once on trial before it is switched on and catches every error (no crash during playback).
 */
@OptIn(UnstableApi::class)
object SoftAudio {
    private var checked = false
    private var ok = false

    /** T-379d: the result of the FFmpeg check for the report, null while it was not made yet. */
    fun checkedResult(): Boolean? = if (checked) ok else null

    fun available(ctx: Context): Boolean {
        if (checked) return ok
        checked = true
        var reason: String? = null
        ok = try {
            val c = Class.forName("androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer")
                .getConstructor(Handler::class.java, AudioRendererEventListener::class.java, AudioSink::class.java)
            c.newInstance(null, null, DefaultAudioSink.Builder(ctx.applicationContext).build())
            true
        } catch (t: Throwable) {
            reason = AudioCheckLogic.reasonOf(t.javaClass.name, t.message)
            false
        }
        // T-379c: one report line, so the report shows whether the FFmpeg audio build loads with this Media3 version (TECH-DEBT 12).
        // The extra reads (native library, version) only go into the line; they do not change [ok].
        val native = if (ok) runCatching {
            Class.forName("androidx.media3.decoder.ffmpeg.FfmpegLibrary").getMethod("isAvailable").invoke(null) as Boolean
        }.getOrNull() else null
        val version = if (ok && native == true) runCatching {
            Class.forName("androidx.media3.decoder.ffmpeg.FfmpegLibrary").getMethod("getVersion").invoke(null) as? String
        }.getOrNull() else null
        Diag.note(AudioCheckLogic.ffmpegLine(ok, reason, native, version))
        return ok
    }

    fun factory(ctx: Context): DefaultRenderersFactory {
        AudioLevel.init(ctx)
        PlaybackPrefs.init(ctx)
        val mode = PlaybackPrefs.soundMode   // T-379c: Automatic = as before
        return LevelledRenderersFactory(ctx, SoundModeLogic.blockPassthrough(mode))
            .setExtensionRendererMode(
                when (SoundModeLogic.extension(mode, available(ctx))) {
                    SoundModeLogic.Ext.OFF -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                    SoundModeLogic.Ext.ON -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                    SoundModeLogic.Ext.PREFER -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                }
            )
            .setEnableDecoderFallback(true)
    }

    /**
     * Same audio sink as Media3's default (DefaultRenderersFactory.buildAudioSink in 1.11.1), plus sound levelling
     * (T-028). The sink is shared by the platform and the FFmpeg audio renderer, so both decoders are covered.
     */
    private class LevelledRenderersFactory(ctx: Context, private val blockPassthrough: Boolean) : DefaultRenderersFactory(ctx) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioOutputPlaybackParams: Boolean
        ): AudioSink {
            val sink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                .setAudioProcessors(arrayOf(AudioLevelProcessor()))
                .build()
            return if (blockPassthrough) NoPassthroughSink(sink) else sink
        }
    }

    /**
     * T-379c, "Always decode in the app": the sink says "unsupported" for every compressed format. The renderers then do not
     * pick the passthrough path and decode with a decoder (device or FFmpeg) instead; PCM, which the FFmpeg renderer asks for,
     * is answered by the real sink. [ForwardingAudioSink.getFormatSupport] is checked from memory of the Media3 API, not against
     * the 1.11.1 sources (not reachable from the assistant's environment): **unverified**, the build shows it.
     */
    private class NoPassthroughSink(sink: AudioSink) : ForwardingAudioSink(sink) {
        override fun getFormatSupport(format: Format): Int =
            if (SoundModeLogic.sinkSupports(true, MimeTypes.AUDIO_RAW == format.sampleMimeType)) super.getFormatSupport(format)
            else AudioSink.SINK_FORMAT_UNSUPPORTED
    }
}
