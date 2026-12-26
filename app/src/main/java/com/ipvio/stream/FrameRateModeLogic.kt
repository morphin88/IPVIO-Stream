package com.ipvio.stream

/**
 * T-379f: the setting "Match frame rate" with three values (pure logic, no Android, covered by FrameRateModeLogicTest).
 *
 * Off and "Only seamless" are what [AppSettings.autoFps] meant before (off / on), so an existing user keeps exactly the old
 * behaviour. "Always" is a second, new switch (`PlaybackPrefs.fpsAlways`) that only counts while `autoFps` is on: the display is asked
 * for the stream's rate even when the change is not seamless (a short black picture). Most TVs cannot switch 60 to 50 Hz seamlessly,
 * so 25 and 50 fps channels judder on a 60 Hz panel without it.
 */
object FrameRateModeLogic {
    enum class Mode { OFF, SEAMLESS, ALWAYS }

    fun mode(autoFps: Boolean, always: Boolean): Mode = if (!autoFps) Mode.OFF else if (always) Mode.ALWAYS else Mode.SEAMLESS

    /** Index in the selection list (Off, Only seamless, Always). */
    fun choice(mode: Mode): Int = mode.ordinal

    /** (autoFps, always) for the selected index; an unknown index is "Only seamless", the default of earlier versions. */
    fun fromChoice(i: Int): Pair<Boolean, Boolean> = when (i) { 0 -> false to false; 2 -> true to true; else -> true to false }

    /** Media3's own switch (`videoChangeFrameRateStrategy`) only asks when the change is seamless; in "Always" the app asks itself, so Media3 stays out. */
    fun media3Seamless(mode: Mode): Boolean = mode == Mode.SEAMLESS

    /** Android 12 and newer: `Surface.setFrameRate(rate, FIXED_SOURCE, CHANGE_FRAME_RATE_ALWAYS)`. */
    fun usesSurfaceApi(sdk: Int): Boolean = sdk >= 31

    /** Android 6 to 11: the preferred display mode of the window. */
    fun usesDisplayMode(sdk: Int): Boolean = sdk in 23..30

    /** The rate to ask for: the one found for the stream by the probe, else the one its format declares, snapped to a standard rate; 0 = none. */
    fun rateFor(probed: Float, declared: Float): Float {
        if (probed > 0f) return probed
        if (declared <= 0f) return 0f
        return FrameRateProbeLogic.snap(declared.toDouble())
    }

    /** A display mode as `Display.Mode` reports it. */
    data class DMode(val id: Int, val width: Int, val height: Int, val refresh: Float)

    private const val TOLERANCE_HZ = 0.1f
    private const val MAX_MULTIPLE = 5

    /** The smallest k (1 to 5) for which [refresh] is [fps] times k within the tolerance, or 0 when none. */
    fun multiple(refresh: Float, fps: Float): Int {
        if (fps <= 0f) return 0
        for (k in 1..MAX_MULTIPLE) if (Math.abs(refresh - fps * k) <= TOLERANCE_HZ) return k
        return 0
    }

    /**
     * The display mode to ask for ([DMode.id]) or null for "leave it": [fps] <= 0, the current mode already fits, or no mode of the
     * same size fits. Only modes with the current resolution are considered (a resolution change would be visible and slow); the lowest
     * multiple wins (25 Hz before 50 Hz), then the smallest difference.
     */
    fun pickMode(current: DMode, modes: List<DMode>, fps: Float): Int? {
        if (fps <= 0f || multiple(current.refresh, fps) > 0) return null
        val best = modes.filter { it.width == current.width && it.height == current.height && multiple(it.refresh, fps) > 0 }
            .minWithOrNull(compareBy<DMode> { multiple(it.refresh, fps) }.thenBy { Math.abs(it.refresh - fps * multiple(it.refresh, fps)) })
        return best?.id
    }

    /** One report line about a switch request. [how] is "surface" or "display mode", [rate] 0 = given back. */
    fun line(rate: Float, how: String, requestedId: Int?): String =
        if (rate <= 0f) "Frame rate: request given back ($how)"
        else "Frame rate: always, " + java.util.Locale.US.let { String.format(it, "%.3f", rate).trimEnd('0').trimEnd('.') } + " fps via " + how +
            (if (how == "display mode") (if (requestedId != null) ", mode " + requestedId else ", no matching mode") else "")
}
