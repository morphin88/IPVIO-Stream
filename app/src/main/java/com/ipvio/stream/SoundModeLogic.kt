package com.ipvio.stream

/**
 * T-379c: the setting "Sound" (pure logic, no Android). Automatic keeps the behaviour of earlier versions. "Always decode in
 * the app" prefers the app's own (FFmpeg) audio decoder over the device's and turns compressed passthrough off, so AC-3,
 * E-AC-3 and DTS always leave the app as PCM. That helps setups that announce passthrough but stay silent.
 */
object SoundModeLogic {
    const val AUTO = 0
    const val DECODE = 1

    fun clamp(v: Int): Int = if (v == DECODE) DECODE else AUTO

    /** The renderer extension mode, mapped to `DefaultRenderersFactory.EXTENSION_RENDERER_MODE_*` by `SoftAudio`. */
    enum class Ext { OFF, ON, PREFER }

    /** Without the FFmpeg library nothing can be preferred. */
    fun extension(mode: Int, ffmpegAvailable: Boolean): Ext = when {
        !ffmpegAvailable -> Ext.OFF
        clamp(mode) == DECODE -> Ext.PREFER
        else -> Ext.ON
    }

    /** True = the audio sink reports compressed formats as not supported, so no passthrough is chosen. */
    fun blockPassthrough(mode: Int): Boolean = clamp(mode) == DECODE

    /** For [PlayerHandoverLogic.signature]: a kept player was built with one sound mode. */
    fun tag(mode: Int): String = "s" + clamp(mode)

    /** The sink must answer "unsupported" for a compressed format, but never for PCM (the FFmpeg renderer asks with PCM). */
    fun sinkSupports(blockPassthrough: Boolean, isPcm: Boolean): Boolean = isPcm || !blockPassthrough
}
