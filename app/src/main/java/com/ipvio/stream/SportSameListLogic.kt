package com.ipvio.stream

import java.lang.ref.WeakReference

/**
 * T-593: the Sports Hub, Home and the notifications each hold their own list object with the same live channels. The results of
 * [SportWatch] belong to one list object, so an alert filtered all channels again after a visit of the hub, and the other way round.
 * [of] names one list for all lists with the same entries (the same objects in the same order). Pure logic, covered by JVM tests.
 */
class SameList<T : Any> {
    private var base: List<T>? = null
    /** The last other list object with the entries of [base]: compared once, not on every call. */
    private var twin: WeakReference<List<T>>? = null

    /** The list that stands for [list]: an earlier one with the same entries, else [list] itself, which stands for the later ones. */
    @Synchronized fun of(list: List<T>): List<T> {
        val b = base
        if (b === list) return list
        if (b != null && (twin?.get() === list || same(b, list))) {
            if (twin?.get() !== list) twin = WeakReference(list)
            return b
        }
        base = list
        twin = null
        return list
    }

    private fun same(a: List<T>, b: List<T>): Boolean {
        if (a.size != b.size) return false
        val x = a.iterator()
        val y = b.iterator()
        while (x.hasNext() && y.hasNext()) if (x.next() !== y.next()) return false
        return !x.hasNext() && !y.hasNext()
    }
}

object SportSlotLogic {
    /** The objects of [live], compared as objects: an equal channel of an earlier list is not in it. */
    fun <T : Any> identities(live: List<T>): Set<T> =
        java.util.Collections.newSetFromMap(java.util.IdentityHashMap<T, Boolean>(live.size)).also { it.addAll(live) }

    /**
     * T-593: the guide shows [slots] on the channels of the new list [live]: a show moves to the new object of its channel (same id), a show
     * of a channel that is gone is dropped. The earlier channel objects are free then, and a game still finds its channel.
     */
    fun onList(slots: List<SportLogic.Slot>, live: List<Item>): List<SportLogic.Slot> {
        if (slots.isEmpty()) return slots
        val wanted = HashSet<String>()
        slots.forEach { wanted.add(it.ch.id) }
        val byId = HashMap<String, Item>()
        for (c in live) if (c.id in wanted && c.id !in byId) byId[c.id] = c
        return slots.mapNotNull { s ->
            val c = byId[s.ch.id]
            if (c == null) null else if (c === s.ch) s else SportLogic.Slot(c, s.prog, s.live).copyFolded(s)
        }
    }
}
