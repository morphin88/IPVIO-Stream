package com.ipvio.stream

/**
 * T-498 (H9): when the rows that depend on the loading of the smart collections are computed again. Pure logic, no Android
 * imports, covered by `SmartCatRefreshLogicTest`.
 *
 * Before, the loader told the screens every 40 pages (about 30 times in one load), and Home, Movies, Series, the hubs and the
 * database Top lists were computed again each time, also while none of them was on the screen.
 */
object SmartCatRefreshLogic {
    /** Shortest time after the first, second, third and every later step, so the first rows come fast and later ones seldom. */
    val GAPS_MS: LongArray = longArrayOf(30_000L, 60_000L, 120_000L, 240_000L)

    /**
     * The intermediate steps of one loading pass: [item] is called for every loaded page (or age rating) and is true when the
     * screens should take the stored data over. The first step comes after [minItems]; each later one needs [minItems] again and
     * the gap of [GAPS_MS]. The end of a pass is one more step of its own (the caller).
     */
    class Steps(private val minItems: Int) {
        private var since = 0
        private var steps = 0
        private var lastMs = 0L

        fun item(nowMs: Long): Boolean {
            if (++since < minItems) return false
            if (steps > 0 && nowMs - lastMs < GAPS_MS[minOf(steps, GAPS_MS.size) - 1]) return false
            since = 0
            steps++
            lastMs = nowMs
            return true
        }
    }

    /** Do Home, Movies, Series, Anime or Kids ([tab], [MenuLogic]) lie on the screen? [hidden]: kept under a detail page. */
    fun shows(tab: Int, hidden: Boolean): Boolean =
        !hidden && (tab == MenuLogic.HOME || tab == MOVIES || tab == MenuLogic.SERIES || tab == MenuLogic.ANIME || tab == MenuLogic.KIDS)

    private const val MOVIES = 1

    /**
     * Rows that nobody sees wait, but only while there is a usable result to keep ([haveResult]): the first one is computed at
     * once, and so is one after a change of what may be shown (private categories, parental control), so it is never stale.
     */
    fun mayBuild(shown: Boolean, haveResult: Boolean): Boolean = shown || !haveResult

    /**
     * Titles of a playlist database by TMDB id, kept while the playlist and the filters are the same: only ids that were not
     * asked before are read ([load]), an id without a title is remembered as well. A list of an id is read in one go, so it is
     * in the same order as when all ids are read at once.
     */
    class ById<T> {
        private val known = HashMap<Int, List<T>>()

        fun get(ids: Set<Int>, load: (Set<Int>) -> Map<Int, List<T>>): Map<Int, List<T>> {
            val missing = ids.filterTo(HashSet()) { it !in known }
            if (missing.isNotEmpty()) {
                val found = load(missing)
                for (id in missing) known[id] = found[id].orEmpty()
            }
            val out = HashMap<Int, List<T>>()
            for (id in ids) known[id]?.takeIf { it.isNotEmpty() }?.let { out[id] = it }
            return out
        }
    }

    /** The last result of an expensive step: built again only when [inputs] changed ([build] then runs, otherwise not). */
    class Memo<V : Any> {
        private var inputs: Any? = null
        private var value: V? = null

        @Synchronized
        fun get(inputs: Any, build: () -> V): V {
            value?.let { if (inputs == this.inputs) return it }
            return build().also { this.inputs = inputs; value = it }
        }
    }
}
