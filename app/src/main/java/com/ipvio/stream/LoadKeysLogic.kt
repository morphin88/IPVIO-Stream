package com.ipvio.stream

/** T-391: rules of the loading sign (four keys that light up one after another). Pure logic. */
object LoadKeysLogic {
    const val KEYS = 4

    /** Time one key stays lit. Only a step is drawn, never a frame in between, so the sign costs 3 frames per second at most. */
    const val STEP_MS = 320L

    /** On a device with little memory. */
    const val SLOW_STEP_MS = 900L

    /** Null = the sign stands still (motion off, weak device): the number next to it shows that something happens. */
    fun stepMs(mode: LoopAnimLogic.Mode): Long? = when (mode) {
        LoopAnimLogic.Mode.OFF -> null
        LoopAnimLogic.Mode.STEPPED -> SLOW_STEP_MS
        LoopAnimLogic.Mode.SMOOTH -> STEP_MS
    }

    /**
     * Is key [i] lit? Running: exactly the key of [step]. Standing still with a known [fraction]: the keys fill up like a bar, the first one
     * is always lit; without a fraction only the first one.
     */
    fun lit(i: Int, step: Int, moving: Boolean, fraction: Float?): Boolean =
        if (moving) i == Math.floorMod(step, KEYS)
        else i == 0 || (fraction != null && i < (fraction.coerceIn(0f, 1f) * KEYS).toInt())

    /** Percent as text, only while the size is known. 100 only when the load is really done. */
    fun percent(fraction: Float?, done: Boolean): String? =
        fraction?.let { (if (done) 100 else (it.coerceIn(0f, 1f) * 100).toInt().coerceAtMost(99)).toString() + " %" }
}
