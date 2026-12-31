package com.ipvio.stream

/** T-727 (#555, point 5): when "Still watching?" is asked. Pure logic. */
object StillWatchingLogic {
    /** Episodes in a row without any input before the question. */
    const val EPISODES = 3

    /** Counts the episodes that ended without a key or a touch since they began. One per open player. */
    class Counter {
        private var seen = -1L
        private var run = 0

        /** An episode ended and the next one would start by itself. [inputs] = keys and touches so far. true = ask first. */
        fun ask(inputs: Long, enabled: Boolean): Boolean {
            val due = wouldAsk(inputs, enabled)
            run = if (due || inputs != seen) 0 else run + 1
            seen = inputs
            return due
        }

        /** What [ask] would say now, without counting. */
        fun wouldAsk(inputs: Long, enabled: Boolean): Boolean = enabled && inputs == seen && run + 1 >= EPISODES
    }
}
