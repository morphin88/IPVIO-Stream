package com.ipvio.stream

/**
 * T-270: frame rate from the presentation timestamps of the first rendered frames (pure maths, no Android imports, JVM tests).
 *
 * Why: live MPEG-TS and some other streams declare no frame rate in their format. Media3's own estimator then needs 15
 * consecutive frame durations that differ by less than 1 ms; a channel whose timestamps alternate (for example 17 ms and
 * 23 ms at 50 fps) never matches, so the TV is not told the rate and keeps its mode. This estimate tolerates that jitter.
 * Idea and tolerance rule from the open-source app VesperTV (`FrameRateProbe.java`), written again for this code base.
 */
object FrameRateProbeLogic {
    /**
     * R-09: whether the rate the probe found for the playing stream ([streamRate], 0 = none) is set on the surface again when the
     * first frame is rendered. A new surface (back from the home screen, picture in picture) gets Media3's own value, 0 for a
     * stream without a declared rate, so the TV would fall back to its default mode for the rest of the stream.
     */
    fun reapply(streamRate: Float, autoFps: Boolean, sdk: Int): Boolean = streamRate > 0f && autoFps && sdk >= 30

    /**
     * R-20: whether the probe may measure a stream: its format declares no rate ([declaredRate] <= 0) and it plays at normal speed
     * ([speed] == 1). Media3 asks the display for rate * speed; the probe knows only the content rate, so at another speed it
     * would ask for a rate the pictures are not shown at.
     */
    fun probeAllowed(declaredRate: Float, speed: Float): Boolean = declaredRate <= 0f && speed == 1f

    /** Frames used for one estimate (15 gaps). At 50 fps this is 0.3 s of video. */
    const val FRAMES = 16

    /** Estimates tried before the probe gives up for a stream (each one needs [FRAMES] new frames). */
    const val MAX_WINDOWS = 4

    /** A gap counts when it is within 0.6 to 1.6 times the median gap: leaves out a dropped frame and a repeated one. */
    private const val GAP_MIN_PERCENT = 60L
    private const val GAP_MAX_PERCENT = 160L

    /** At least this share of the gaps (in percent) must be usable, else the timestamps are too irregular to trust. */
    private const val MIN_USABLE_PERCENT = 66

    /** Rates a display can be asked for; anything else is not switched. */
    val STANDARD = floatArrayOf(23.976f, 24f, 25f, 29.97f, 30f, 50f, 59.94f, 60f)

    /** An estimate must be this close (share of the standard rate) to be snapped. */
    private const val SNAP_TOLERANCE = 0.015f

    /**
     * Frames per second from [t] (presentation times in microseconds, oldest first, strictly rising), or -1.0 when the
     * input is too short, not rising, or too irregular. It is 1 s over the average of the usable gaps: a median gap alone
     * gave 58.8 fps for a 50 fps channel with alternating 17 / 23 ms gaps in the reference app.
     */
    fun fromTimes(t: LongArray): Double {
        if (t.size < 3) return -1.0
        val gaps = LongArray(t.size - 1) { t[it + 1] - t[it] }
        if (gaps.any { it <= 0L }) return -1.0
        val median = gaps.sortedArray()[gaps.size / 2]
        var sum = 0L
        var n = 0
        for (g in gaps) {
            if (g * 100 >= median * GAP_MIN_PERCENT && g * 100 <= median * GAP_MAX_PERCENT) {
                sum += g
                n++
            }
        }
        if (n * 100 < gaps.size * MIN_USABLE_PERCENT || sum <= 0L) return -1.0
        return 1_000_000.0 * n / sum
    }

    /** The standard rate closest to [fps], or 0 when none is within 1.5 % (then no display switch is requested). */
    fun snap(fps: Double): Float {
        if (fps <= 0.0 || fps.isNaN()) return 0f
        val near = STANDARD.minByOrNull { Math.abs(it - fps) } ?: return 0f
        return if (Math.abs(near - fps) / near <= SNAP_TOLERANCE) near else 0f
    }

    /** Snapped rate of [t], or 0 when it cannot be trusted. */
    fun estimate(t: LongArray): Float = snap(fromTimes(t))

    /** "17.0 23.0 ..." in ms, for the log (numbers only). */
    fun gapsText(t: LongArray): String =
        (1 until t.size).joinToString(" ") { String.format(java.util.Locale.US, "%.1f", (t[it] - t[it - 1]) / 1000.0) }
}

/**
 * Collects timestamps for [FrameRateProbeLogic] (T-270). Not thread safe: one thread calls [onFrame] and [reset].
 * A timestamp that does not rise (seek, restart) starts the collection over. A window that gives no trustworthy rate is
 * dropped and the next one is tried, up to [FrameRateProbeLogic.MAX_WINDOWS]; then the probe gives up for this stream.
 */
class FrameRateProbeState {
    private val times = LongArray(FrameRateProbeLogic.FRAMES)
    private var count = 0
    private var windows = 0

    /** Snapped frame rate once known, else 0. */
    var fps: Float = 0f
        private set

    /** True when no trustworthy rate was found in [FrameRateProbeLogic.MAX_WINDOWS] windows. */
    var gaveUp: Boolean = false
        private set

    /** The probe has an answer (a rate or "none"); further frames are ignored. */
    val done: Boolean get() = fps > 0f || gaveUp

    /** Timestamps of the window the answer came from (for the log). */
    var lastWindow: LongArray = LongArray(0)
        private set

    /** Adds the timestamp of a frame about to be shown. Returns true when this call produced the answer. */
    fun onFrame(presentationTimeUs: Long): Boolean {
        if (done) return false
        if (count > 0 && presentationTimeUs <= times[count - 1]) count = 0
        times[count++] = presentationTimeUs
        if (count < FrameRateProbeLogic.FRAMES) return false
        lastWindow = times.copyOf()
        val f = FrameRateProbeLogic.estimate(times)
        count = 0
        if (f > 0f) {
            fps = f
            return true
        }
        windows++
        if (windows >= FrameRateProbeLogic.MAX_WINDOWS) {
            gaveUp = true
            return true
        }
        return false
    }

    /** New stream or new format: forget everything. */
    fun reset() {
        count = 0
        windows = 0
        fps = 0f
        gaveUp = false
        lastWindow = LongArray(0)
    }
}
