package com.ipvio.stream

/**
 * T-549: the loaded list ([raw]) and what the filters leave of it ([items]) as one value. Before, both were published one after the
 * other: whoever read in between, or in a screen pass that had begun before, got an empty list. [ver] = state of the filters
 * [items] was made with, [adult] = parental control was on for it. Without a filter [items] is [raw] itself.
 */
class ShownList<T>(val raw: List<T>, val items: List<T>, val ver: Int, val adult: Boolean)

/** T-549: work on the shown list of [PlaylistStore]. Pure logic, no Android imports, covered by JVM tests. */
object ShownListLogic {
    /**
     * [raw] becomes the loaded list. A list that equals the one before stays the same object, the loaded one and the filtered one:
     * everything keyed on it goes on, and nothing is filtered or drawn again. [ver] and [adult] are read before [filter] runs, so
     * a filter that is switched meanwhile makes the result out of date, never wrong.
     */
    fun <T> replace(old: ShownList<T>, raw: List<T>, ver: Int, adult: Boolean, filter: (List<T>) -> List<T>): ShownList<T> {
        val r = if (raw == old.raw) old.raw else raw
        return refiltered(old, r, filter(r), ver, adult)
    }

    /** The filters ran again over [raw], with the result [items]. */
    fun <T> refiltered(old: ShownList<T>, raw: List<T>, items: List<T>, ver: Int, adult: Boolean): ShownList<T> {
        val shown = if (items !== raw && items == old.items) old.items else items
        return if (raw === old.raw && shown === old.items && ver == old.ver && adult == old.adult) old else ShownList(raw, shown, ver, adult)
    }

    /**
     * [fresh] stands in front of the loaded list now, [all] = both together. Only the new titles go through [filter]; the whole
     * list does when its filtered copy belongs to an earlier state of the filters.
     */
    fun <T> added(old: ShownList<T>, fresh: List<T>, all: List<T>, ver: Int, adult: Boolean, filter: (List<T>) -> List<T>): ShownList<T> {
        if (old.ver != ver) return ShownList(all, filter(all), ver, adult)
        val shown = filter(fresh)
        // No filter took anything away: one list instead of two equal ones
        return ShownList(all, if (old.items === old.raw && shown === fresh) all else shown + old.items, ver, adult)
    }

    /**
     * The entries of [add] that are allowed and not in [base] yet, each id once. One pass over [base] and a map of the few new
     * entries. Before, the ids of the whole list were kept in a set (about 10 MB for 110,000 titles).
     */
    fun <T> fresh(base: List<T>, add: List<T>, id: (T) -> String, allowed: (T) -> Boolean): List<T> {
        val new = LinkedHashMap<String, T>()
        for (i in add) if (allowed(i)) new.putIfAbsent(id(i), i)
        for (i in base) {
            if (new.isEmpty()) break
            new.remove(id(i))
        }
        return new.values.toList()
    }

    /** The ids of [wanted] without an entry in [base]. */
    fun <T> missing(wanted: Collection<String>, base: List<T>, id: (T) -> String): List<String> {
        val left = LinkedHashSet(wanted)
        for (i in base) {
            if (left.isEmpty()) break
            left.remove(id(i))
        }
        return left.toList()
    }
}

/**
 * T-549: the titles of the active playlist and its address, always changed together. Working out a new list takes long, and
 * meanwhile the list can be replaced (another playlist, a new download) or emptied. So a change names the list it was made from
 * ([change]) and does nothing when that list is gone. The lock is held for the assignments only: the main thread takes it too.
 */
class ActiveList<T> {
    @Volatile var url: String? = null
        private set
    @Volatile var items: List<T> = emptyList()
        private set

    /** Another list, or none, takes the place. [also] = what the screens show of it, in the same step. Assignments only. */
    @Synchronized fun set(url: String?, items: List<T>, also: () -> Unit = {}) {
        this.url = url
        this.items = items
        also()
    }

    /** [next] takes the place of [from], the titles of [url]. false = they are gone meanwhile, nothing was changed. */
    @Synchronized fun change(url: String, from: List<T>, next: List<T>, also: () -> Unit = {}): Boolean {
        if (this.url != url || items !== from) return false
        items = next
        also()
        return true
    }

    /** A step that must not fall between the assignments of [set] or [change]. Assignments only. */
    @Synchronized fun step(block: () -> Unit) = block()
}
