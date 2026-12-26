package com.ipvio.stream

/**
 * T-265 (R4): held D-pad keys. Decides which key-down events are repeats of a held key and which of them are let through,
 * so a held Up/Down/Left/Right moves the focus at a steady rate instead of once per remote event.
 *
 * The idea is taken from VesperTV's `lib/services/held_key_swallow.dart` (GPL-3.0-only); the rules are re-implemented for the
 * Compose key handlers and no code is copied. Rules:
 * - a key-down with a repeat count above 0 is a repeat of a held key;
 * - a key-down within [REPEAT_GAP_MS] of the key-up of the same key is a repeat too: some remotes send a held key as new
 *   presses with no pause between them;
 * - a repeat is let through only if the last let-through press of that key is at least [STEP_MS] old; the others are
 *   swallowed (the caller returns "handled" and the focus does not move);
 * - a press that is not a repeat is never swallowed, so a single press always moves the focus; each key has its own timing;
 * - R-12: the first quick re-press after a let-through press always passes (a fast double tap is two steps); only the second
 *   quick re-press in a row and the later ones are throttled, so a remote that fakes a hold with a long series is still
 *   held to one step per [STEP_MS].
 *
 * Callers handle their action keys (e.g. Left = back to the category) before asking this object, so an action is never
 * lost to the throttle. Pure Kotlin, no Android imports: tested by `HeldKeyLogicTest`.
 */
object HeldKeyLogic {
    /** A key-up followed this soon by a key-down of the same key is the remote repeating it, not the viewer pressing again. */
    const val REPEAT_GAP_MS = 90L

    /** Least time between two let-through repeats of one key: at most about nine steps per second while a key is held. */
    const val STEP_MS = 110L

    /**
     * T-506: least time between two let-through repeats in the channel lists and the TV guide. A remote repeats a held key
     * about every 50 ms, so every second repeat moves the focus (about ten rows per second).
     */
    const val LIST_STEP_MS = 80L

    /** Android key codes of the D-pad arrows: up, down, left, right. */
    fun isDpad(keyCode: Int): Boolean = keyCode in 19..22

    /** One tracker per list or row: the last let-through press and the last release of each key code. */
    class Tracker(private val stepMs: Long = STEP_MS, private val throttleQuick: Boolean = true) {
        private val lastPassed = HashMap<Int, Long>()
        private val lastUp = HashMap<Int, Long>()

        /** Quick re-presses (no repeat count, within the gap of the last release) in a row since the last real press, per key. */
        private val quickRun = HashMap<Int, Int>()

        /** A key-up of [keyCode] at [nowMs]: starts the repeat gap for a new press of the same key. */
        fun release(keyCode: Int, nowMs: Long) {
            lastUp[keyCode] = nowMs
        }

        /**
         * R-13: whether a key-down of [keyCode] at [nowMs] with [repeatCount] is a repeat of a held key: a repeat count above 0, or
         * a press within [REPEAT_GAP_MS] of the release of the same key (remotes that send a held key as new presses). Changes
         * nothing, so a caller can ask before [press]. The edge wrap of a list uses it: a held key stops at the end, only a
         * single press wraps.
         */
        fun isRepeat(keyCode: Int, repeatCount: Int, nowMs: Long): Boolean {
            val upAt = lastUp[keyCode]
            return repeatCount > 0 || (upAt != null && nowMs - upAt < REPEAT_GAP_MS)
        }

        /**
         * A key-down of [keyCode] at [nowMs] with the platform's [repeatCount].
         * Returns true when the press is a throttled repeat (swallow it), false when it is let through.
         */
        fun press(keyCode: Int, repeatCount: Int, nowMs: Long): Boolean {
            val upAt = lastUp[keyCode]
            val quick = repeatCount == 0 && upAt != null && nowMs - upAt < REPEAT_GAP_MS
            // T-506: a list that does not throttle new presses lets them all through, as the TV guide does
            val isRepeat = repeatCount > 0 || (quick && throttleQuick)
            if (!isRepeat) quickRun[keyCode] = 0
            val passedAt = lastPassed[keyCode]
            if (isRepeat && passedAt != null && nowMs - passedAt < stepMs) {
                // R-12: the first quick re-press in a row is a fast double tap, not a held key
                if (!(quick && (quickRun[keyCode] ?: 0) == 0)) return true
            }
            if (quick) quickRun[keyCode] = (quickRun[keyCode] ?: 0) + 1
            lastPassed[keyCode] = nowMs
            return false
        }
    }
}
