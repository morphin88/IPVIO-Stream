package com.ipvio.stream

/**
 * T-379c: silent playback checks (pure logic, no Android).
 *
 * Media3 plays the picture without sound and without an error when the stream has audio tracks but none of them is selected
 * (no decoder on the device for the codec, or the track selector kept none). Live channels were not checked for that. This
 * object decides from a plain list of the audio tracks what to do, and writes the report lines. No addresses and no names
 * go into a line: only codec, channel count, sample rate and decoder names.
 */
object AudioCheckLogic {
    /** One audio track as the player reports it. [mime] is the sample MIME type, 0 or less = unknown for [channels] and [rate]. */
    data class Track(val mime: String?, val channels: Int, val rate: Int, val supported: Boolean, val selected: Boolean)

    enum class Verdict { OK, SWITCH, UNPLAYABLE }

    /** [verdict]; [index] = the track to select for [Verdict.SWITCH], otherwise -1; [track] = the track the line is about. */
    data class Result(val verdict: Verdict, val index: Int = -1, val track: Track? = null)

    /** At most this many tries to select another audio track per stream (the same limit as the decoder error fallback). */
    const val MAX_SWITCHES = 2

    /**
     * Silent check. [audioDisabled] = the audio type is switched off on purpose (Home preview): never a finding.
     * No audio track: OK (nothing to play). A selected track: OK. None selected: another supported track is chosen, and when no
     * track is supported the device cannot play this channel's sound.
     */
    fun check(tracks: List<Track>, audioDisabled: Boolean): Result {
        if (audioDisabled || tracks.isEmpty() || tracks.any { it.selected }) return Result(Verdict.OK)
        val alt = tracks.indexOfFirst { it.supported }
        if (alt >= 0) return Result(Verdict.SWITCH, alt, tracks[alt])
        return Result(Verdict.UNPLAYABLE, -1, tracks.first())
    }

    /** Short codec name for the line and the notice. */
    fun codec(mime: String?): String {
        val m = (mime ?: return "unknown").lowercase()
        return when {
            m.contains("eac3") || m.contains("e-ac-3") -> "E-AC-3"
            m.contains("ac3") || m.contains("ac-3") -> "AC-3"
            m.contains("ac4") -> "AC-4"
            m.contains("mp4a-latm") -> "AAC (LATM)"
            m.contains("mp4a") || m.contains("aac") -> "AAC"
            m.contains("mpeg-l2") -> "MP2"
            m.contains("mpeg-l1") -> "MP1"
            m.contains("mpeg") -> "MP3"
            m.contains("true-hd") || m.contains("truehd") -> "TrueHD"
            m.contains("dts") -> "DTS"
            m.contains("opus") -> "Opus"
            m.contains("vorbis") -> "Vorbis"
            m.contains("flac") -> "FLAC"
            m.contains("raw") -> "PCM"
            else -> m.substringAfter('/').take(16).ifBlank { "unknown" }
        }
    }

    private fun desc(t: Track): String =
        codec(t.mime) + (if (t.channels > 0) ", " + t.channels + " ch" else "") + (if (t.rate > 0) ", " + t.rate + " Hz" else "")

    /** The report line for a finding. */
    fun line(r: Result, tracks: Int): String? = when (r.verdict) {
        Verdict.OK -> null
        Verdict.UNPLAYABLE -> "Sound: no playable audio track (" + desc(r.track!!) + ", " + tracks + " track(s))"
        Verdict.SWITCH -> "Sound: no audio track was selected, trying another one (" + desc(r.track!!) + ")"
    }

    /** The notice on screen. German key, translated by `DictT377`; [codec] is the codec of the first track. */
    fun notice(codec: String): String = "Dieses Gerät kann den Ton dieses Senders nicht wiedergeben ($codec)"

    /** The line for the decoder that the player reports for audio (once per playback). */
    fun decoderLine(decoder: String): String = "Audio decoder: " + decoder.take(48)

    /** PCM or passthrough, from the sink's encoding name; [tunneling] and [offload] as the sink reports them. */
    fun outputLine(encoding: String, rate: Int, tunneling: Boolean, offload: Boolean): String =
        "Audio output: " + encoding + (if (rate > 0) ", $rate Hz" else "") + (if (tunneling) ", tunneling" else "") + (if (offload) ", offload" else "")

    /**
     * Android's `AudioFormat.ENCODING_*` value as text: PCM encodings are decoded in the app or by the device's decoder,
     * anything else (AC-3, E-AC-3, DTS, ...) is sent on compressed (passthrough). Values are the public Android constants.
     */
    fun encodingName(enc: Int): String = when (enc) {
        2 -> "PCM 16 bit"
        3 -> "PCM 8 bit"
        4 -> "PCM float"
        21 -> "PCM 24 bit"
        22 -> "PCM 32 bit"
        5 -> "passthrough AC-3"
        6 -> "passthrough E-AC-3"
        7 -> "passthrough DTS"
        8 -> "passthrough DTS-HD"
        14 -> "passthrough TrueHD"
        18 -> "passthrough E-AC-3 JOC"
        else -> "encoding $enc"
    }

    /** The startup line about the FFmpeg audio decoder; [reason] is only used when it is not available. */
    fun ffmpegLine(available: Boolean, reason: String?, nativeLoaded: Boolean?, version: String?): String =
        if (available) "FFmpeg audio: available" +
            (if (nativeLoaded == false) " (native library not loaded)" else "") +
            (if (!version.isNullOrBlank()) ", ffmpeg " + version.take(24) else "")
        else "FFmpeg audio: not available (" + (reason?.take(80) ?: "unknown") + ")"

    /** A Throwable as a short report reason: class name and message, without package. */
    fun reasonOf(className: String?, message: String?): String =
        (className?.substringAfterLast('.') ?: "error") + (if (!message.isNullOrBlank()) ": " + message.take(60) else "")
}
