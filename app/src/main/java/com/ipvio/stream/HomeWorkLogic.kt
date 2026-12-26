package com.ipvio.stream

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * T-578: how much of the background work of the Home screen runs, and when. Pure logic, no Android imports, covered by
 * `HomeWorkLogicTest`.
 */
object HomeWorkLogic {
    /**
     * Longest wait of the first full build for the rule "Show anime / kids titles only in the hub". The rule is usually made
     * earlier; when it takes longer, the build runs without it and once more afterwards, as before.
     */
    const val HUB_RULE_WAIT_MS = 500L

    /** Filtered lists kept by [ListCache] for the playlist selections of Movies and Series. */
    const val AREA_LISTS = 4

    /** The areas with a big picture; only there its titles are looked up (metadata file, TMDB, provider). */
    fun hasBigPicture(tab: Int): Boolean = SmartCatRefreshLogic.shows(tab, hidden = false)

    /**
     * Returns when the rows are on the screen ([seen]) and no key was pressed for a while ([untilCalm]), both at the same time:
     * rows nobody sees wait, and rows somebody sees do not change under the cursor.
     */
    suspend fun seenAndCalm(seen: () -> Boolean, untilSeen: suspend () -> Unit, untilCalm: suspend () -> Unit) {
        do {
            untilSeen()
            untilCalm()
        } while (!seen())
    }

    /**
     * One long build at a time. Blocking work does not notice that its coroutine was cancelled, so before, a changed input started
     * a second build of the whole list next to the first one, whose result nobody took. Now the build calls `step` between its
     * parts and ends there when it is out of date; the next one starts after that.
     */
    class OneAtATime {
        private val lock = Mutex()
        @Volatile private var wanted: Any? = null

        /** A build whose result only the caller takes: it ends at the next step once the caller was cancelled. */
        suspend fun <T> run(build: suspend (step: suspend () -> Unit) -> T): T =
            lock.withLock { build { currentCoroutineContext().ensureActive() } }

        /**
         * A build that keeps its result itself: it goes on when the caller is gone (the next caller takes the kept result) and ends
         * at the next step only when other [inputs] were asked for since.
         */
        suspend fun <T> runKept(inputs: Any, build: suspend (step: suspend () -> Unit) -> T): T {
            wanted = inputs
            return lock.withLock { build { if (wanted != inputs) throw CancellationException("newer inputs") } }
        }
    }

    /** Results made from one list, at most [max], the one used last stays longest. Another list object drops them all. */
    class ListCache<K : Any, V : Any>(private val max: Int) {
        private var list: Any? = null
        private val kept = LinkedHashMap<K, V>(8, 0.75f, true)

        @Synchronized
        fun get(list: Any, key: K, build: () -> V): V {
            keepOnly(list)
            kept[key]?.let { return it }
            return build().also {
                kept[key] = it
                while (kept.size > max) kept.remove(kept.keys.first())
            }
        }

        /** Forgets what was made from an earlier list. */
        @Synchronized
        fun keepOnly(list: Any) {
            if (list === this.list) return
            kept.clear()
            this.list = list
        }

        @Synchronized
        fun clear() { kept.clear(); list = null }
    }
}
