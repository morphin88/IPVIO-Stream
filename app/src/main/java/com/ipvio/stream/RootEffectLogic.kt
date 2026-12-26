package com.ipvio.stream

/**
 * T-555: pure helpers for the effects of the root screen that follow the channel list. No Android imports, covered by JVM tests.
 */

/**
 * The channel list as the value of a snapshot flow: equal only to the same list object with the same [run] number. The list
 * itself would be compared title by title (`Item` is a data class) on the main thread, for every effect that follows it.
 * The store publishes a new list object only when its content changed, so nothing runs more often.
 */
class ListRun<T>(val list: List<T>, private val run: Int = 0) {
    override fun equals(other: Any?): Boolean = other is ListRun<*> && other.list === list && other.run == run
    override fun hashCode(): Int = System.identityHashCode(list) * 31 + run
}

/** How long a request from outside (a tapped reminder, a title sent from the phone) waits until its entry is in the list. */
object OpenRequestLogic {
    /** With a list on screen and no load running, an entry that is still missing belongs to another playlist (as for Watch Next). */
    const val IDLE_MAX_MS = 5 * 60_000L
    /** In any case. Far longer than a slow first load of a large playlist: the loading screen gives its hint after 15 minutes. */
    const val AGE_MAX_MS = 2 * 60 * 60_000L
    const val STEP_MS = 5_000L

    /** True when a request made [ageMs] ago is dropped; [idleMs] = the part of it with a list and without a load. */
    fun expired(ageMs: Long, idleMs: Long = 0L): Boolean = idleMs >= IDLE_MAX_MS || ageMs >= AGE_MAX_MS
}
