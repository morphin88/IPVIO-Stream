package com.ipvio.stream

/**
 * T-285c: the home snapshot. A small file next to the stored list (`pl_<key>.home`, per profile) holds the entries the home
 * page showed last time: the big picture's candidates, the rows, the live channels of the live rows and the titles of the
 * personal rows. At a cold start it is read before the stored list, so the home page shows its rows at the first frame; the
 * full list replaces it a moment later. Only the home page (tab 0) uses it, and only until the start-up load returned.
 * Pure logic, no Android imports.
 */
object HomeSnapshotLogic {
    /** Most entries the snapshot holds (rows, hero and personal rows together stay far below this). */
    const val MAX_ITEMS = 1500

    /** Entries of the personal rows (history, My list, favorites) taken into the snapshot. */
    const val PERSONAL_ROW = 60

    /** Live channels taken into the snapshot (the live rows show at most 40). */
    const val LIVE_ROW = 40

    /** The snapshot is written this long after the home rows changed (the rows settle first: Top lists, database lists). */
    const val WRITE_DELAY_MS = 5_000L

    /** T-285g: the rows built from the snapshot wait at most this long for the stored cover index (then they are shown without it). */
    const val INDEX_WAIT_MS = 300L

    /** File name of the snapshot: profile 0 keeps the plain name, other profiles get the suffix `_p<id>` (as [Profiles]). */
    fun fileName(key: Int, profile: Int): String = "pl_" + key + (if (profile == 0) "" else "_p$profile") + ".home"

    /** True for the snapshot file of playlist [key] in any profile (not for another key that starts with the same digits). */
    fun isFileOf(name: String, key: Int): Boolean = Regex("pl_" + Regex.escape(key.toString()) + "(_p\\d+)?\\.home(\\.tmp)?").matches(name)

    /**
     * True for a snapshot file of profile [profile] (any playlist). A deleted profile's id is given to the next new profile,
     * so its files must go with it: otherwise the new profile shows the old one's personal rows at its first start.
     * Never true for the main profile (0), which cannot be deleted.
     */
    fun isProfileFile(name: String, profile: Int): Boolean =
        profile > 0 && Regex("pl_-?\\d+_p" + profile + "\\.home(\\.tmp)?").matches(name)

    /**
     * The entries to store: every [picked] entry once (first [max] ids). Entries that are not in [all] (rows read from the
     * database in the database mode) come first, the others keep the order of [all]: the rows of the home page are built
     * again from this list, and "newest" and the big picture read from its end.
     */
    fun <T> subset(all: List<T>, picked: List<T>, id: (T) -> String, max: Int = MAX_ITEMS): List<T> {
        val want = LinkedHashMap<String, T>()
        for (p in picked) {
            if (want.size >= max) break
            want.putIfAbsent(id(p), p)
        }
        val inList = HashSet<String>()
        val tail = ArrayList<T>(want.size)
        for (a in all) {
            val k = id(a)
            if (k in want && inList.add(k)) tail.add(a)
        }
        val out = ArrayList<T>(want.size)
        for ((k, v) in want) if (k !in inList) out.add(v)
        out.addAll(tail)
        return out
    }

    /** Signature of the stored ids: the file is written again only when it changes. */
    fun sig(ids: List<String>): Long {
        var s = ids.size.toLong()
        for (i in ids) s = s * 31 + i.hashCode()
        return s
    }

    /**
     * The home page shows the snapshot: on the home tab, while the start-up load of the saved playlist is pending and the
     * list is not there yet, and not while a heavy load (loading screen), a language or content question, or an error has to
     * be shown instead.
     */
    fun use(tab: Int, listEmpty: Boolean, startupPending: Boolean, hasSnap: Boolean, heavyLoading: Boolean, asking: Boolean, hasError: Boolean, reparsing: Boolean = false): Boolean =
        tab == 0 && listEmpty && startupPending && hasSnap && (!heavyLoading || reparsing) && !asking && !hasError

    /**
     * The snapshot is written only for one playlist shown on its own, without a sublist and without a playlist selection of
     * the area: the start reads it for exactly that case.
     */
    fun writeAllowed(sources: Int, sublist: Boolean, areaFiltered: Boolean): Boolean = sources <= 1 && !sublist && !areaFiltered

    /**
     * T-338: the snapshot is kept up to date whatever tab is open: the start after a playlist load must not depend on the home
     * page having been visited. Written once the full list is shown ([partial] false, list not empty) and only for the case
     * [writeAllowed] names. The tab is not a condition any more (before, tab 0 only).
     */
    fun writeWanted(listEmpty: Boolean, partial: Boolean, sources: Int, sublist: Boolean, areaFiltered: Boolean): Boolean =
        !listEmpty && !partial && writeAllowed(sources, sublist, areaFiltered)

    /**
     * T-338: the candidates of the big picture on the home page (tab 0): the newest trending titles, then the newest movies and
     * series. One function for the page and for the snapshot, so a snapshot written on another tab holds the same entries the
     * home page would show. [trend], [rowMovies] and [rowSeries] are the lists as the home page has them.
     */
    fun <T> heroCandidates(trend: List<T>, rowMovies: List<T>, rowSeries: List<T>, id: (T) -> String): List<T> {
        val out = ArrayList<T>(8 + 25 + 15)
        out.addAll(trend.take(8))
        out.addAll(rowMovies.takeLast(25).reversed())
        out.addAll(rowSeries.takeLast(15).reversed())
        val seen = HashSet<String>()
        return out.filter { seen.add(id(it)) }
    }

    /**
     * The skeleton shows while the home rows are built ([StartupLogic.homeComputing]) and on the other tabs while the rows on
     * screen still come from the snapshot (they hold only part of the playlist).
     */
    fun computing(listEmpty: Boolean, rowsEmpty: Boolean, partial: Boolean, tab: Int, liveEarly: Boolean = false): Boolean =
        StartupLogic.homeComputing(listEmpty, rowsEmpty) || (partial && tab != 0 && !(tab == LIVE_TAB && liveEarly))

    /** The Live TV tab of the menu (T-289). */
    const val LIVE_TAB = 3

    /**
     * T-289: Live TV reads its channels from the playlist database (the same list the start would read) while only the home
     * snapshot is there: only on the Live TV tab, only over the snapshot, only when the database is readable.
     */
    fun liveEarlyWanted(partial: Boolean, tab: Int, dbReady: Boolean): Boolean = partial && tab == LIVE_TAB && dbReady

    /** What the user chose on a snapshot row: it runs once the full list is there (by id; nothing when the title is gone). */
    enum class Action { OPEN, PLAY, RESUME }

    class Pending(val action: Action, val id: String)

    /** T-287: where a click on a snapshot row goes. */
    enum class Route {
        /** The full list is there: open as before. */
        NOW,
        /** Only the snapshot is there and the playlist database is readable: look the title up by id in the database. */
        DATABASE,
        /** Only the snapshot is there and no database: keep the click until the full list is there (T-285c). */
        HOLD
    }

    /** T-287: the route of a click ([partial] = the rows on screen come from the snapshot, [dbReady] = the database can be read). */
    fun route(partial: Boolean, dbReady: Boolean): Route = when {
        !partial -> Route.NOW
        dbReady -> Route.DATABASE
        else -> Route.HOLD
    }

    /** T-287: what happens after the database lookup of a held click. */
    enum class Outcome {
        /** The title was found (parental control, private categories and language choice already applied): open it. */
        OPEN,
        /** Not found, not shown, or the lookup failed: the click stays held for the full list (or ends with nothing there). */
        HOLD
    }

    fun afterLookup(found: Boolean): Outcome = if (found) Outcome.OPEN else Outcome.HOLD

    /**
     * T-287: "Show all" and the other lists open on a snapshot page only when their titles come from the database: the request
     * names a database list ([pagedFromDb]) and the database is readable. A list built from the snapshot rows would show only
     * those rows, so it stays closed until the full list is there.
     */
    fun browseAllowed(partial: Boolean, dbReady: Boolean, pagedFromDb: Boolean): Boolean = !partial || (dbReady && pagedFromDb)

    /** T-287: the categories page lists the categories of the database; with only the snapshot it needs the database. */
    fun categoriesAllowed(partial: Boolean, dbReady: Boolean): Boolean = !partial || dbReady
}
