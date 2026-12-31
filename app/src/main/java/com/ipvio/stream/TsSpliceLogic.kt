package com.ipvio.stream

/**
 * T-268: continuous sample times for live MPEG-TS whose clock jumps inside one connection (an encoder restart, a provider
 * switching its source). Pure maths without Android or Media3 imports, covered by TsSpliceLogicTest; [TsSpliceExtractor]
 * feeds it with the sample times of Media3's TS reader.
 *
 * Ported from VesperTV third_party/video_player_android/android/src/main/java/io/flutter/plugins/videoplayer/TsSplice.java
 * (GPL-3.0-only), the `Timeline` and `Track` classes. Left out: the program follower (other PIDs / codecs), the program-change
 * window with smaller limits and the Send-log statistics.
 *
 * Media3's TS reader keeps one time base for the whole stream. When the provider's timestamps jump back, the audio clock follows
 * the jump while decoded pictures wait for their old times: the picture stands still with the sound on for as long as the jump
 * (14 to 19 s in the reference's field report). A jump forward does the opposite. Here every audio and video sample is checked
 * against the last sample of its own track (backwards) and the newest sample of any track (forwards). A jump moves one shared
 * offset so that the sample continues right after the newest one; picture and sound move together, so they stay in step. Text and
 * metadata samples follow the offset.
 *
 * Media3 already unwraps the 33-bit PTS counter (26.5 h at 90 kHz) inside its time adjuster, so an ordinary wrap arrives as a
 * continuous time. A wrap that is not unwrapped shows up as a jump of [WRAP_US] and is smoothed like any other jump.
 */
object TsSpliceLogic {
    /** One 33-bit PTS cycle (2^33 ticks of 90 kHz) in microseconds. */
    const val WRAP_US = 95_443_717_688L

    /** Audio goes back at most this far from its last sample before it counts as a jump (decode order does not go back this far). */
    const val AUDIO_BACK_US = 1_000_000L

    /** Video goes back at most this far (pictures come in decode order: a few frames back are normal). */
    const val VIDEO_BACK_US = 1_500_000L

    /** A sample more than this after the newest sample of any track is a jump forward (one track's gap is no jump). */
    const val AHEAD_US = 5_000_000L

    /** Step used for the first jump of a track (about one audio frame / one picture at 25 fps) until a real step is seen. */
    const val AUDIO_STEP_US = 21_000L
    const val VIDEO_STEP_US = 40_000L

    /** A gap between two samples inside this range counts as the track's step. */
    private const val MIN_STEP_US = 5_000L
    private const val MAX_STEP_US = 100_000L

    /** A jump that was smoothed over: [deltaUs] is how far the sample was from its track's last one (negative = back). */
    class Jump(val deltaUs: Long, val audio: Boolean) {
        /** Log line (Settings > Diagnostics). */
        fun note(): String = "Live TS: timestamps jumped ${fmt(deltaUs / 1e6)} s on ${if (audio) "audio" else "video"}, continued"

        private fun fmt(s: Double): String = String.format(java.util.Locale.ROOT, "%+.1f", s)
    }

    /**
     * R-18: Diagnostics lines for the jumps of one connection. A stream with broken timestamps can jump on many samples; every
     * line is posted to the main thread and copies the log, so only the first [limit] jumps get a line and [summary] gives one line
     * with the rest (once, then the count starts again).
     */
    class JumpNotes(private val limit: Int = NOTE_LIMIT) {
        private var seen = 0

        /** The line for [jump], or null once [limit] lines were given. */
        fun onJump(jump: Jump): String? = if (++seen <= limit) jump.note() else null

        /** One line for the jumps without a line since the last call, or null when there were none. */
        fun summary(): String? {
            val more = seen - limit
            seen = 0
            return if (more > 0) "Live TS: $more more timestamp jumps smoothed over, not listed" else null
        }
    }

    /** Jumps per connection that get their own Diagnostics line. */
    const val NOTE_LIMIT = 3

    /** One track of the TS reader. */
    class Track internal constructor(val audio: Boolean, val video: Boolean, text: Boolean = false) {
        /** T-729: only for a subtitle track. */
        val textClock: TextClock? = if (text) TextClock() else null
        internal val audioOrVideo get() = audio || video
        internal var lastUs = UNSET
        internal var offsetUs = 0L
        internal var stepUs = if (audio) AUDIO_STEP_US else VIDEO_STEP_US

        internal fun reset() {
            lastUs = UNSET
            offsetUs = 0L
            textClock?.reset()
        }

        /** Whether [outUs] leaves this track's timeline: back from its last sample, or ahead of the newest sample of any track. */
        internal fun jumps(outUs: Long, newestUs: Long): Boolean {
            val back = if (audio) AUDIO_BACK_US else VIDEO_BACK_US
            return outUs < lastUs - back || (newestUs != UNSET && outUs > newestUs + AHEAD_US)
        }

        internal fun wrote(outUs: Long, timeline: Timeline): Long {
            if (lastUs != UNSET && outUs > lastUs) {
                val delta = outUs - lastUs
                if (delta in MIN_STEP_US..MAX_STEP_US) stepUs = delta
            }
            lastUs = outUs
            timeline.wroteAv(outUs)
            return outUs
        }
    }

    /** Same value as Media3's `C.TIME_UNSET` (guarded by Media3ContractTest). */
    const val UNSET = Long.MIN_VALUE + 1

    /** T-729: a subtitle further than this from picture and sound has a clock of its own (they normally arrive a second or two ahead). */
    const val TEXT_FAR_US = 10_000_000L

    /**
     * T-729 (#555, point 6): some channels send DVB subtitles with a clock far away from picture and sound, so they show too early,
     * too late or in bursts. The first such subtitle is put at the newest picture or sound; the following ones keep their distance to it.
     */
    class TextClock {
        private var offsetUs = 0L
        /** Corrections so far, for the log. */
        var corrections = 0
            private set

        fun reset() { offsetUs = 0L; corrections = 0 }

        fun map(timeUs: Long, newestUs: Long): Long {
            if (newestUs == UNSET || timeUs == UNSET) return timeUs
            if (near(timeUs, newestUs)) { offsetUs = 0L; return timeUs }   // right by itself (again)
            val moved = timeUs + offsetUs
            if (offsetUs != 0L && near(moved, newestUs)) return moved
            offsetUs = newestUs - timeUs
            corrections++
            return newestUs
        }

        private fun near(t: Long, newest: Long) = t - newest in -TEXT_FAR_US..TEXT_FAR_US
    }

    /**
     * The shared time line of one extractor (one connection of one live item). It holds no state beyond that extractor, so two
     * items of the same channel (T-267) never share it.
     */
    class Timeline {
        /** Live only; a file's times are left alone. */
        var active = false

        private val tracks = ArrayList<Track>()
        private var offsetUs = 0L
        private var newestUs = UNSET
        private var startedOver = false
        private var anySample = false

        /** Jumps smoothed over so far. */
        var jumps = 0
            private set

        /** The latest jump, for the log; null after it was read with [takeJump]. */
        private var lastJump: Jump? = null

        fun addTrack(audio: Boolean, video: Boolean, text: Boolean = false): Track = Track(audio, video, text).also { tracks.add(it) }

        /** The jump smoothed over by the latest [map] call, once. */
        fun takeJump(): Jump? = lastJump.also { lastJump = null }

        /**
         * A load restarted from the start of the stream (a new connection): the time base starts over. The first audio / video sample
         * after it is checked by [startAgain]. A restart before any sample (the first load) changes nothing.
         */
        fun reset() {
            offsetUs = 0L
            newestUs = UNSET
            startedOver = anySample
            for (t in tracks) t.reset()
        }

        /**
         * The first sample after a live reload. Media3's reader keeps the clock base of the stream's very first sample, so a provider
         * whose clock started over on a lower value gives times below 0, and the player drops those until the clock has caught up
         * (a still picture and an empty buffer for minutes in the reference's field report). Such a stream starts at 0 instead;
         * times above 0 are the usual case and stay.
         */
        private fun startAgain(outUs: Long): Long {
            startedOver = false
            if (outUs >= 0) return outUs
            offsetUs -= outUs
            return 0L
        }

        /** The time to write for a sample of [t] with the reader's time [rawUs]. */
        fun map(t: Track, rawUs: Long): Long {
            if (!active || rawUs == UNSET) return rawUs
            if (!t.audioOrVideo) return (rawUs + offsetUs).let { t.textClock?.map(it, newestUs) ?: it }
            anySample = true
            var out = rawUs + offsetUs
            if (t.lastUs != UNSET) {
                if (t.offsetUs != offsetUs) {
                    // This track has not caught up with a new offset: a sample that still continues the old one keeps it.
                    val old = rawUs + t.offsetUs
                    if (!t.jumps(old, newestUs) && t.jumps(out, newestUs)) return t.wrote(old, this)
                    t.offsetUs = offsetUs
                }
                if (t.jumps(out, newestUs)) {
                    val target = (if (newestUs == UNSET) t.lastUs else newestUs) + t.stepUs
                    offsetUs += target - out
                    t.offsetUs = offsetUs
                    jumps++
                    lastJump = Jump(out - t.lastUs, t.audio)
                    out = target
                }
            } else {
                if (startedOver) out = startAgain(out)
                t.offsetUs = offsetUs
            }
            return t.wrote(out, this)
        }

        internal fun wroteAv(outUs: Long) {
            if (newestUs == UNSET || outUs > newestUs) newestUs = outUs
        }
    }
}
