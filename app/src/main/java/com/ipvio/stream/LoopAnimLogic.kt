package com.ipvio.stream

import java.util.concurrent.atomic.AtomicInteger

/**
 * T-310: rules for endless (looping) animations such as the loading circle, the placeholder pulse and the loading bars (pure, no Android).
 *
 * An infinite transition asks for a new frame on every vsync for as long as it is composed. On a weak device that kept the
 * screen at about 13 drawn frames per second, also while nothing changed (weak1 autotest, 16 Dec 2026). The rule:
 * - [Mode.OFF] with "Motion: off" (also forced on a weak device by `DevicePerf.reduceVisuals`): no transition at all, the picture stands still.
 * - [Mode.STEPPED] on a device with little memory: the same loop, but moved in steps of [STEP_MS] (4 frames per second instead of 60).
 * - [Mode.SMOOTH] otherwise: the continuous transition as before.
 *
 * Origin: the idea of a reduced redraw rate for loading animations follows the low-end handling of VesperTV
 * (https://github.com/NoXqc/VesperTV, GPL-3.0-only); the code here is written for this app.
 */
object LoopAnimLogic {
    enum class Mode { OFF, STEPPED, SMOOTH }

    /** Step length of a stepped loop (small loops: circle, placeholder pulse). */
    const val STEP_MS = 250L

    /** Step length of a stepped loading bar or emblem: one step per second. */
    const val BAR_STEP_MS = 1000L

    fun mode(motion: Int, lowMemory: Boolean): Mode = when {
        motion <= 0 -> Mode.OFF
        lowMemory -> Mode.STEPPED
        else -> Mode.SMOOTH
    }

    /**
     * Position in the loop, 0..1, for [elapsedMs] since the start, moved only in whole steps of [stepMs].
     * With [reverse] the loop runs there and back ([periodMs] each way): 0 -> 1 -> 0.
     */
    fun phase(elapsedMs: Long, periodMs: Int, stepMs: Long, reverse: Boolean): Float {
        if (periodMs <= 0 || stepMs <= 0) return 0f
        val t = (maxOf(elapsedMs, 0L) / stepMs) * stepMs
        if (!reverse) return (t % periodMs).toFloat() / periodMs
        val c = (t % (2L * periodMs)).toFloat() / periodMs
        return if (c <= 1f) c else 2f - c
    }

    /** Frames per second a loop asks for. */
    fun framesPerSecond(mode: Mode, stepMs: Long = STEP_MS): Int = when (mode) {
        Mode.OFF -> 0
        Mode.STEPPED -> (1000L / stepMs).toInt()
        Mode.SMOOTH -> 60
    }

    /** Alpha of a placeholder: pulses between 0.05 and 0.12, fixed 0.08 when it stands still. */
    fun shimmerAlpha(mode: Mode, phase: Float): Float =
        if (mode == Mode.OFF) 0.08f else 0.05f + 0.07f * phase.coerceIn(0f, 1f)

    /** The slideshow bar on Home moves in steps ([barFill]) on every device below memory tier 2 (weak boxes and sticks). */
    fun barStepped(memTier: Int): Boolean = memTier < 2

    /**
     * Fill 0..1 of the slideshow bar on Home after [elapsedMs] of a slide of [totalMs], moved only in whole steps of
     * [stepMs] (weak1 restart, 16 Dec: the smooth bar kept the screen at about 12 frames per second and starved the guide).
     */
    fun barFill(elapsedMs: Long, totalMs: Long, stepMs: Long): Float {
        if (totalMs <= 0 || stepMs <= 0) return 1f
        val t = (maxOf(elapsedMs, 0L) / stepMs) * stepMs
        return (t.toFloat() / totalMs).coerceIn(0f, 1f)
    }

    /** Text added to a `Frames:` line when loops run (empty otherwise). */
    fun logSuffix(active: Int): String = if (active > 0) " loops=$active" else ""
}

/** Number of looping animations that are composed right now (Diagnostics only). */
object LoopAnimCount {
    val active = AtomicInteger(0)
}
