package com.ipvio.stream

/** T-384, T-389: how Boomer mode ends, by the button at the end of the page or by the gesture (Back held, long press on the title). Pure logic. */
object BoomerExitLogic {
    enum class Exit { ASK_PIN, LEAVE }

    /**
     * The PIN never travels in a backup or sync, but "Boomer mode on" does. On a device without a PIN no entry could ever be
     * right, so the mode ends without asking. [lock] = "PIN when leaving" (T-389), on unless it was switched off.
     */
    fun onExit(pinSet: Boolean, lock: Boolean): Exit = if (pinSet && lock) Exit.ASK_PIN else Exit.LEAVE

    /** Steps of the exit. */
    enum class Step { CLOSED, QUESTION, PIN, FORGOTTEN, LEFT }

    /** "Yes" was chosen in the question, or the gesture was held long enough. */
    fun afterYes(pinSet: Boolean, lock: Boolean): Step = if (onExit(pinSet, lock) == Exit.ASK_PIN) Step.PIN else Step.LEFT

    /** One step back: nobody gets stuck in the PIN entry and nobody leaves by pressing Back. */
    fun back(step: Step): Step = when (step) {
        Step.FORGOTTEN -> Step.PIN
        Step.LEFT -> Step.LEFT
        else -> Step.CLOSED
    }

    /** Seconds a key has to be held: Back on the page, and the button for a forgotten PIN. */
    const val HOLD_SEC = 10

    /** Below this a held Back key is a normal press and no countdown is shown. */
    const val SHOW_AFTER_SEC = 2

    /**
     * Shown state of the switch "PIN when leaving". Without a PIN there is nothing to ask for, whatever is stored (new device, restored backup).
     */
    fun lockShown(pinSet: Boolean, lock: Boolean): Boolean = pinSet && lock
}
