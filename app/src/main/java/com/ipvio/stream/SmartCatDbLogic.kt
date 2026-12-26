package com.ipvio.stream

/**
 * T-276b: tables and statements of `smartcat.db` (ADR 0012). Pure logic, no Android imports, covered by `SmartCatDbLogicTest`;
 * [SmartCatStore] only runs them.
 *
 * The file is a **cache** of TMDB answers, the same for all profiles and playlists: the keyword lists of [CollectionRules] and
 * the age ratings. Everything the user chose (switches, marks by hand) is in [SmartCatPrefsLogic], so this file can be deleted
 * at any time and an unknown schema version is simply built anew.
 */
object SmartCatDbLogic {
    const val FILE = "smartcat.db"
    const val SCHEMA_VERSION = 1

    /** One statement with its values (Int, Long or String). */
    data class Stmt(val sql: String, val args: List<Any> = emptyList())

    val TABLES: List<String> = listOf(
        // rank: place in the TMDB list (best known first), see [rank]
        "CREATE TABLE coll_title(coll TEXT NOT NULL, is_tv INTEGER NOT NULL, tmdb_id INTEGER NOT NULL, rank INTEGER NOT NULL," +
            " PRIMARY KEY(coll, is_tv, tmdb_id))",
        "CREATE INDEX coll_title_rank ON coll_title(coll, is_tv, rank)",
        "CREATE TABLE coll_state(coll TEXT NOT NULL, is_tv INTEGER NOT NULL, version INTEGER NOT NULL, pages INTEGER NOT NULL," +
            " total INTEGER NOT NULL, fetched_at INTEGER NOT NULL, PRIMARY KEY(coll, is_tv))",
        // age: -1 = asked, but TMDB has no usable rating
        "CREATE TABLE age(is_tv INTEGER NOT NULL, tmdb_id INTEGER NOT NULL, country TEXT NOT NULL, age INTEGER NOT NULL," +
            " fetched_at INTEGER NOT NULL, PRIMARY KEY(is_tv, tmdb_id, country))"
    )
    val DROP: List<String> = listOf("coll_title", "coll_state", "age").map { "DROP TABLE IF EXISTS $it" }
    /** "Delete the loaded lists": empties every table. */
    val CLEAR: List<String> = listOf("coll_title", "coll_state", "age").map { "DELETE FROM $it" }

    const val STATES_SQL = "SELECT coll, is_tv, version, pages, total, fetched_at FROM coll_state"
    const val EXPIRE_SQL = "UPDATE coll_state SET fetched_at = 0"
    const val IDS_SQL = "SELECT tmdb_id FROM coll_title WHERE coll = ? AND is_tv = CAST(? AS INTEGER) ORDER BY rank"
    const val AGES_SQL = "SELECT tmdb_id, age, fetched_at FROM age WHERE is_tv = CAST(? AS INTEGER) AND country = ?"

    /** Room per page in [rank]; TMDB sends 20 titles per page. */
    private const val PAGE_ROOM = 100
    private fun rank(page: Int, index: Int): Int = page * PAGE_ROOM + index

    /**
     * The statements that store one loaded page, to be run in **one** transaction. [ids]: TMDB ids of the page that fit the
     * rule, in TMDB's order. [old]: the stored state of the list, null = none.
     *
     * When a list is loaded again after a month, the old titles stay until the page in their place has arrived, so a
     * collection never shrinks while it is refreshed. After a rule change ([version]) the old titles are wrong and go at once.
     */
    fun savePage(
        coll: String, isTv: Boolean, version: Int, page: Int, totalPages: Int, ids: List<Int>, old: SmartCatLogic.ListState?, now: Long
    ): List<Stmt> {
        val tv = if (isTv) 1 else 0
        val out = ArrayList<Stmt>()
        if (old == null || old.version != version) out += Stmt("DELETE FROM coll_title WHERE coll = ? AND is_tv = ?", listOf(coll, tv))
        else out += Stmt("DELETE FROM coll_title WHERE coll = ? AND is_tv = ? AND rank >= ? AND rank < ?", listOf(coll, tv, rank(page, 0), rank(page + 1, 0)))
        ids.distinct().take(PAGE_ROOM).forEachIndexed { i, id ->
            out += Stmt("INSERT OR REPLACE INTO coll_title(coll, is_tv, tmdb_id, rank) VALUES(?,?,?,?)", listOf(coll, tv, id, rank(page, i)))
        }
        // Last page: titles of a longer older list are gone from TMDB's list
        if (page >= totalPages.coerceIn(1, SmartCatLogic.MAX_PAGES))
            out += Stmt("DELETE FROM coll_title WHERE coll = ? AND is_tv = ? AND rank >= ?", listOf(coll, tv, rank(page + 1, 0)))
        out += Stmt(
            "INSERT OR REPLACE INTO coll_state(coll, is_tv, version, pages, total, fetched_at) VALUES(?,?,?,?,?,?)",
            listOf(coll, tv, version, page, totalPages, now)
        )
        return out
    }

    /** Removes the lists of collections that no longer exist ([known] = keys of [CollectionRules.LISTS]). */
    fun prune(states: List<SmartCatLogic.ListState>, known: Set<String>): List<Stmt> =
        states.map { it.key }.distinct().filter { it !in known }.flatMap {
            listOf(Stmt("DELETE FROM coll_title WHERE coll = ?", listOf(it)), Stmt("DELETE FROM coll_state WHERE coll = ?", listOf(it)))
        }

    const val AGE_UNKNOWN = -1
    /** A stored rating is asked again after this time; a missing one earlier, new titles often get it later. */
    private const val AGE_MS = 180L * 24 * 3600 * 1000
    private const val AGE_UNKNOWN_MS = 30L * 24 * 3600 * 1000

    /** [age] null = TMDB answered, but has no usable rating. A failed request must not be stored. */
    fun saveAge(isTv: Boolean, tmdbId: Int, country: String, age: Int?, now: Long): Stmt = Stmt(
        "INSERT OR REPLACE INTO age(is_tv, tmdb_id, country, age, fetched_at) VALUES(?,?,?,?,?)",
        listOf(if (isTv) 1 else 0, tmdbId, country, age ?: AGE_UNKNOWN, now)
    )

    /** A stored rating. It is used until a newer one arrives, also when it is [due]. */
    data class Age(val age: Int?, val fetchedAt: Long) {
        fun due(now: Long): Boolean = now - fetchedAt >= if (age == null) AGE_UNKNOWN_MS else AGE_MS
    }
    fun ageOf(stored: Int, fetchedAt: Long): Age = Age(stored.takeIf { it >= 0 }, fetchedAt)
}
