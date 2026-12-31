package com.ipvio.stream

/** T-568: small list rules of Live TV and the TV guide. No Android imports. */
object LiveListLogic {
    /**
     * Row of the channel [id] after the player: its own row, else the row that stands for it as one of its quality versions
     * ([variants]: id of the shown version to all versions). -1 when the list has neither (yet).
     */
    fun <T> rowOf(list: List<T>, variants: Map<String, List<T>>, id: String, idOf: (T) -> String): Int {
        val own = list.indexOfFirst { idOf(it) == id }
        if (own >= 0) return own
        val best = variants.entries.firstOrNull { e -> e.value.any { idOf(it) == id } }?.key ?: return -1
        return list.indexOfFirst { idOf(it) == best }
    }

    /**
     * T-718: [rowOf] for the way back from the player. [picked] = (channel, row) of a quality chosen from another category:
     * that channel has no row of its own here, so the cursor goes to the row it was chosen on.
     */
    fun <T> rowBack(list: List<T>, variants: Map<String, List<T>>, id: String, picked: Pair<String, String>?, idOf: (T) -> String): Int {
        val row = rowOf(list, variants, id, idOf)
        return if (row >= 0 || picked == null || picked.first != id) row else rowOf(list, variants, picked.second, idOf)
    }
}

/** T-568: the list seen through [f], without a copy: a search over all channels builds no list of their ids. */
internal fun <T, R> List<T>.seenAs(f: (T) -> R): List<R> {
    val src = this
    return object : AbstractList<R>() {
        override val size: Int get() = src.size
        override fun get(index: Int): R = f(src[index])
    }
}

/**
 * T-568: the channels of the user's own lists for one channel list, looked up once per own list and again after it was changed.
 * Before, every recomposition of its row and of the tab did it. [lookup] = channels by id. Used on the main thread only.
 */
internal class OwnListItems<T>(private val lookup: (Collection<String>) -> Map<String, T>) {
    private val known = HashMap<Int, Pair<ChList, List<T>>>()

    /** The same list object as long as [l] is unchanged. */
    fun of(l: ChList): List<T> {
        known[l.id]?.let { (list, items) -> if (list == l) return items }
        return ChannelListLogic.resolve(l, lookup(l.ids)).also { known[l.id] = l to it }
    }
}

/**
 * T-568: whether the cursor may still be set to the last channel after the player. [sel] = category at the start, [keys] = number
 * of key presses then. Plain fields: writing them never recomposes.
 */
internal class LiveRestore(val sel: String, private val keys: Long, private val sinceMs: Long) {
    /** The cursor is on the channel in its final list, or another category was asked for. */
    var done = false
    private var first = true

    /** Asked for every list. Always true for the first one; later only without a key press since, not on touch and not for ever. */
    fun next(touch: Boolean, keysNow: Long, nowMs: Long): Boolean {
        if (first) { first = false; return true }
        return !done && !touch && keysNow == keys && nowMs - sinceMs < MAX_MS
    }

    /** T-641: the channel has no row in the list shown ([row] < 0): where the cursor goes instead. */
    fun fallback(selNow: String, row: Int, hasCards: Boolean, touch: Boolean, keysNow: Long, nowMs: Long): Fallback = when {
        row >= 0 || selNow != sel || done || touch || keysNow != keys || nowMs - sinceMs >= MAX_MS -> Fallback.NONE
        selNow == LIVE_HOME && hasCards -> Fallback.FIRST_CARD
        else -> Fallback.CATEGORY
    }

    enum class Fallback { NONE, FIRST_CARD, CATEGORY }

    companion object {
        const val MAX_MS = 20_000L
        /** T-641: a list still coming from the background gets this long before the cursor goes elsewhere. */
        const val FALLBACK_WAIT_MS = 300L
    }
}
