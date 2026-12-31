package com.ipvio.stream

import java.util.Locale

/**
 * T-379d: the playback quality line and the summary of the last playbacks (pure logic, no Android, covered by PlaybackSummaryLogicTest).
 *
 * One report line per playback of at least [MIN_PLAY_MS] (or one that failed). No address, no channel name: only numbers, decoder names,
 * whether the host belongs to a shown playlist, and the verdict. The summary counts the last [KEEP] playbacks.
 */
object PlaybackSummaryLogic {
    const val MIN_PLAY_MS = 10_000L
    const val KEEP = 20

    /** How far before a playback's start a context may begin and still belong to it (the open and the first media item are not at the same instant). */
    const val CONTEXT_SLACK_MS = 3_000L

    enum class Verdict { SMOOTH, STUTTER, FAILED }
    enum class Kind { MAIN, PREVIEW }

    /** What the app knows about a playback when it opens. The decoder names and the frame rate arrive later from the player. */
    class Ctx(val tag: String, val kind: Kind, var startedAt: Long, val live: Boolean, val providerHost: Boolean?) {
        @Volatile var videoDecoder: String? = null
        @Volatile var audioDecoder: String? = null
        @Volatile var fps: Float = 0f
        /** T-719: a movie or an episode, not live and not from the archive; only those get the buffer line. */
        @Volatile var movie = false
        val buffer = MovieBufferLog()
    }

    /** One finished playback. Unknown values: [joinMs] < 0, [bitrate] <= 0, [fps] <= 0. */
    data class Stat(
        val live: Boolean, val providerHost: Boolean?, val playMs: Long, val joinMs: Long, val rebuffers: Int, val rebufferMs: Long,
        val dropped: Int, val bitrate: Int, val fps: Float, val videoDecoder: String?, val audioDecoder: String?, val fatalErrors: Int
    )

    /** Worth a line: played long enough, or ended with a fatal error. */
    fun recordable(s: Stat): Boolean = s.playMs >= MIN_PLAY_MS || s.fatalErrors > 0

    fun droppedPerMin(s: Stat): Int = if (s.playMs <= 0L) 0 else (s.dropped * 60_000L / s.playMs).toInt()

    /** Failed = a fatal error. Stutter = two rebuffers or more, 5 % or more of the time spent buffering, or 60 dropped frames a minute or more. */
    fun verdict(s: Stat): Verdict = when {
        s.fatalErrors > 0 -> Verdict.FAILED
        s.rebuffers >= 2 || (s.playMs > 0 && s.rebufferMs * 100 >= (s.playMs + s.rebufferMs) * 5) || droppedPerMin(s) >= 60 -> Verdict.STUTTER
        else -> Verdict.SMOOTH
    }

    private fun sec1(ms: Long): String = String.format(Locale.US, "%.1f", ms / 1000.0)
    private fun short(name: String?): String = (name ?: "?").take(24)

    /** The report line (at most 160 characters, the limit of the diagnostics log). */
    fun line(s: Stat): String =
        ("Playback " + (if (s.live) "live" else "on demand") + " " + s.playMs / 1000 + " s: " +
            "join " + (if (s.joinMs >= 0) sec1(s.joinMs) + " s" else "?") +
            ", rebuffer " + s.rebuffers + "x/" + sec1(s.rebufferMs) + " s" +
            ", dropped " + droppedPerMin(s) + "/min" +
            (if (s.bitrate > 0) ", " + String.format(Locale.US, "%.1f", s.bitrate / 1_000_000.0) + " Mbit/s" else "") +
            (if (s.fps > 0f) ", " + String.format(Locale.US, "%.0f", s.fps) + " fps" else "") +
            ", v " + short(s.videoDecoder) + ", a " + short(s.audioDecoder) +
            ", list host " + (when (s.providerHost) { true -> "yes"; false -> "no"; null -> "?" }) +
            ", " + verdict(s).name.lowercase()).take(160)

    /** [list] plus [s], only the newest [KEEP]. */
    fun push(list: List<Stat>, s: Stat): List<Stat> = (list + s).takeLast(KEEP)

    /** "Last 17 playbacks: 14 smooth, 2 stutter, 1 failed" (live x, on demand y); "none yet" without data. */
    fun summary(list: List<Stat>): String {
        if (list.isEmpty()) return "none yet"
        val v = list.map { verdict(it) }
        return "Last " + list.size + " playbacks: " + v.count { it == Verdict.SMOOTH } + " smooth, " + v.count { it == Verdict.STUTTER } + " stutter, " +
            v.count { it == Verdict.FAILED } + " failed (live " + list.count { it.live } + ", on demand " + list.count { !it.live } + ")"
    }

    /** Current player settings as one report value. [frameRate] is the text of the frame rate setting ("on", "off", "always"); [ffmpeg] null = not checked yet. */
    fun settingsLine(bufferMode: Int, bufferLearned: Int, tunneling: Boolean, frameRate: String, retryLevel: Int, soundMode: Int, ffmpeg: Boolean?): String =
        "buffer " + listOf("auto", "normal", "large", "very large").getOrElse(bufferMode) { "?" } +
            (if (bufferMode == 0) " (level $bufferLearned)" else "") +
            ", tunneling " + (if (tunneling) "on" else "off") +
            ", frame rate matching " + frameRate +
            ", retries " + listOf("fewer", "normal", "more").getOrElse(retryLevel) { "?" } +
            ", sound " + (if (SoundModeLogic.clamp(soundMode) == SoundModeLogic.DECODE) "always decode" else "automatic") +
            ", FFmpeg audio " + (when (ffmpeg) { true -> "available"; false -> "not available"; null -> "not checked" })

    /** A short tag of an address for matching a context (not stored in the report). */
    fun tagOf(url: String): String = Integer.toHexString(url.hashCode())

    /** The context list plus [c]. A Home preview that the player screen takes over (same tag) becomes the main playback and keeps its start time. */
    fun begin(list: List<Ctx>, c: Ctx): List<Ctx> {
        val last = list.lastOrNull()
        val next = if (last != null && last.kind == Kind.PREVIEW && c.kind == Kind.MAIN && last.tag == c.tag) {
            val m = c.also { it.startedAt = last.startedAt; it.videoDecoder = last.videoDecoder; it.audioDecoder = last.audioDecoder; it.fps = last.fps }
            list.dropLast(1) + m
        } else list + c
        return next.takeLast(12)
    }

    /** The context a finished playback belongs to: the newest one that began no later than [sessionStartMs] + [CONTEXT_SLACK_MS]. */
    fun pick(list: List<Ctx>, sessionStartMs: Long): Ctx? = list.lastOrNull { it.startedAt <= sessionStartMs + CONTEXT_SLACK_MS }
}
