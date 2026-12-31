package com.ipvio.stream

/**
 * T-688: rules of the Kids profile that do not need Android: which profiles are marked, which PINs a switch or the start asks
 * for, and what a restore may do. Covered by `KidsLogicTest`.
 */
object KidsLogic {
    /** The marked profiles of the stored text ("2,3") among the existing [ids]. The main profile can never be a Kids profile. */
    fun ids(stored: String?, ids: Collection<Int>): Set<Int> =
        stored.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.filterTo(LinkedHashSet()) { it != 0 && it in ids }

    fun encode(ids: Set<Int>): String = ids.sorted().joinToString(",")

    /**
     * The profiles whose PIN a change from [from] to [to] asks for, in this order. [from] = the profile of the running app.
     * [atStart] and [strict]: the start-up question with "ask for the PIN at start", where also the profile used last asks.
     *
     * - A Kids profile opens without a PIN.
     * - A Kids profile is left only with the PIN of the main profile; without one the lock does nothing.
     * - Otherwise as before: the locked profile that is left, then the profile that is opened when it has a PIN.
     */
    fun pinsToSwitch(
        from: Int, to: Int, kids: Set<Int>, fromLocked: Boolean, hasPin: (Int) -> Boolean, atStart: Boolean, strict: Boolean
    ): List<Int> {
        if (to in kids) return if (from in kids && from != to && hasPin(0)) listOf(0) else emptyList()
        if (from in kids) {
            val out = ArrayList<Int>(2)
            if (hasPin(0)) out.add(0)
            if (to != 0 && hasPin(to)) out.add(to)
            return out
        }
        if (from == to) return if (atStart && strict && hasPin(to)) listOf(to) else emptyList()
        return ParentalLogic.pinsToSwitch(from, to, fromLocked, hasPin(to))
    }

    /**
     * Does a cold start show "Who's watching?"? [ask] = "Ask at start", [count] profiles, [strict] = "ask for the PIN at start",
     * [activeHasPin] = the profile used last has a PIN and is no Kids profile.
     */
    fun showPicker(count: Int, ask: Boolean, strict: Boolean, activeHasPin: Boolean): Boolean =
        (count > 1 && ask) || (strict && activeHasPin)

    /**
     * The "active" profile after a restore: a backup never puts this device into a Kids profile ([restoredKids] of the
     * backup), it keeps the one that was active before. Everything else is taken from the backup.
     */
    fun activeAfterRestore(before: Int, restored: Int, restoredKids: Set<Int>): Int =
        if (restored in restoredKids && before !in restoredKids) before else restored

    /** Ids of the picked live channels, one per line. */
    fun liveIds(stored: String?): List<String> = stored.orEmpty().split("\n").filter { it.isNotBlank() }.distinct()

    fun encodeLive(ids: List<String>): String = ids.filter { it.isNotBlank() }.distinct().joinToString("\n")

    /** Search in the allowed titles only; an empty text finds nothing. */
    fun <T> search(allowed: List<T>, query: String, title: (T) -> String, max: Int = 200): List<T> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return allowed.asSequence().filter { title(it).contains(q, ignoreCase = true) }.take(max).toList()
    }
}
