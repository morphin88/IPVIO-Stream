package com.ipvio.stream

import java.lang.ref.WeakReference

/**
 * T-569: results that belong to one list object, kept without keeping lists of earlier playlists in memory. Pure logic, no Android
 * imports, covered by JVM tests.
 */

/**
 * The last results of a pass over a big list, found again only with the same list object (`===`). The list is held weakly: when
 * nobody else has it any more, nobody can ask for its result either, so the result is dropped at the next call. A result whose
 * list is still in use stays, also when memory is trimmed. A result must not hold its list itself. Holds at most [max] results,
 * the oldest one goes first. Thread safe; the lock is held for the few entries only.
 */
class ListResults<T : Any, V : Any>(private val max: Int) {
    private class Entry<T, V>(list: List<T>, val value: V) { val list = WeakReference(list) }

    private val entries = ArrayList<Entry<T, V>>()

    /** The stored result for this list object, or null. */
    fun get(list: List<T>): V? = synchronized(this) { dropGone(); entries.firstOrNull { it.list.get() === list }?.value }

    fun put(list: List<T>, value: V) = synchronized(this) {
        dropGone()
        entries.add(0, Entry(list, value))
        while (entries.size > max) entries.removeAt(entries.size - 1)
    }

    /** Drops the results whose list is gone. */
    fun dropGone() { synchronized(this) { entries.removeAll { it.list.get() == null } } }

    /**
     * Drops the results of lists that were not made from the titles of [shown] (an earlier playlist; the first title decides, by
     * identity). One pass over [shown]: background only. [current] = is [shown] still the shown list? It is asked after the entries
     * were read, so a result that was made for a newer list meanwhile is never dropped.
     */
    fun dropOthers(shown: List<T>, current: () -> Boolean) {
        val now = synchronized(this) { dropGone(); entries.toList() }
        if (now.isEmpty() || !current()) return
        val gone = now.filter { e -> e.list.get()?.firstOrNull()?.let { first -> shown.none { it === first } } == true }
        if (gone.isNotEmpty()) synchronized(this) { entries.removeAll { e -> gone.any { it === e } } }
    }

    fun clear() = synchronized(this) { entries.clear() }

    /** Number of stored results, for tests. */
    val size: Int get() = synchronized(this) { entries.size }
}

/**
 * An index over the whole shown list with the playlist it belongs to ([owner]). Readers get the last index until the next one is
 * ready; the list itself is only remembered weakly, to see that it was already indexed. Thread safe.
 */
class ListIndex<T : Any, V : Any>(private val none: V) {
    private class Built<T, V>(list: List<T>, val owner: String?, val value: V) { val list = WeakReference(list) }

    @Volatile private var built: Built<T, V>? = null

    val value: V get() = built?.value ?: none

    /** Was the index made from this list object? */
    fun isFor(list: List<T>): Boolean = built?.list?.get() === list

    fun set(list: List<T>, owner: String?, value: V) = synchronized(this) { built = Built(list, owner, value) }

    /** Frees the index unless it was made from [list]. */
    fun dropUnlessFor(list: List<T>) = synchronized(this) { if (!isFor(list)) built = null }

    /** Frees the index of another playlist than [owner], and any index when nothing is shown ([empty]). */
    fun dropUnlessOf(owner: String?, empty: Boolean) = synchronized(this) { if (empty || built?.owner != owner) built = null }
}
