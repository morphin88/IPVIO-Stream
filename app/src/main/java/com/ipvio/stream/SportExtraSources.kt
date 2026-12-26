package com.ipvio.stream

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Network and cache of the sports sources next to ESPN (T-647): TheSportsDB and the CFL feeds. A failed or limited request keeps
 * the last answer and is not repeated for a while. These sources do not set [SportData.lastOk] (that state is ESPN's).
 */
object SportExtraSources {
    private class Entry(val at: Long, val body: String?, val failed: Boolean)

    private val answers = java.util.concurrent.ConcurrentHashMap<String, Entry>()
    private val bucket = SportsDbLogic.Bucket()
    private const val RETRY_MS = 300_000L

    private fun http(url: String): String? = try {
        val req = Request.Builder().url(url).header("User-Agent", "IPVIO-Stream").build()
        Net.withTimeouts(8, 15).newCall(req).execute().use { r ->
            if (r.code == 429) bucket.block(System.currentTimeMillis(), r.header("Retry-After")?.toLongOrNull())
            if (r.isSuccessful) r.body?.string() else null
        }
    } catch (_: Exception) { null }

    /** The answer of [url], at most [ttlMs] old; the last good one (or null) when the request fails or is limited. */
    private suspend fun body(url: String, ttlMs: Long): String? {
        val hit = answers[url]
        fun fresh(e: Entry?) = e != null && System.currentTimeMillis() - e.at < (if (e.failed) minOf(RETRY_MS, ttlMs) else ttlMs)
        if (fresh(hit)) return hit?.body
        if (url.startsWith("https://www.thesportsdb.com/")) {
            while (true) {
                val wait = bucket.take(System.currentTimeMillis())
                if (wait == 0L) break
                if (wait < 0L) return hit?.body
                delay(wait)
            }
            // Another caller may have loaded it while this one waited
            val now = answers[url]
            if (fresh(now)) return now?.body
        }
        val got = http(url)
        if (answers.size > 600) answers.clear()
        answers[url] = Entry(System.currentTimeMillis(), got ?: hit?.body, got == null)
        return got ?: hit?.body
    }

    // ───────── CFL ─────────

    private val cflLock = Mutex()
    @Volatile private var cflSeason: CflLogic.Season? = null
    private var cflKey = 0

    /** One download serves every day (the feed is the whole season): 50 s around a game, else 10 minutes. */
    private suspend fun cfl(): CflLogic.Season? = cflLock.withLock {
        val now = System.currentTimeMillis() / 1000
        val near = cflSeason?.games?.any { it.state == 1 || (it.state == 0 && kotlin.math.abs(it.start - now) < 1800) } == true
        val rounds = body(CflLogic.ROUNDS_URL, if (near) 50_000 else 600_000) ?: return@withLock cflSeason
        val teams = body(CflLogic.TEAMS_URL, 86_400_000) ?: return@withLock cflSeason
        val key = rounds.hashCode() * 31 + teams.hashCode()
        if (key != cflKey || cflSeason == null) CflLogic.season(rounds, teams)?.let { cflSeason = it; cflKey = key }
        cflSeason
    }

    // ───────── Games ─────────

    /** Last games per league and day, for an immediate first paint. */
    private val dayCache = java.util.concurrent.ConcurrentHashMap<String, List<SportData.Game>>()

    fun peek(l: SportData.League, ymd: String): List<SportData.Game>? = dayCache[l.path + "|" + ymd]

    private fun parseDb(body: String, l: SportData.League) =
        SportsDbLogic.parse(body, l.sport, l.kind, System.currentTimeMillis() / 1000)

    /** The games of [l] on the local day [ymd]. */
    suspend fun day(l: SportData.League, ymd: String, maxAgeMs: Long): List<SportData.Game> = withContext(Dispatchers.IO) {
        val (from, until) = SportData.dayRange(ymd, General.zone())
        val games = if (l.source == SportSourceLogic.CFL) {
            val season = cfl()
            SportData.note(l, season != null && answers[CflLogic.ROUNDS_URL]?.failed == false)
            season?.games.orEmpty().map { convert(it, l) }
        } else {
            val now = System.currentTimeMillis() / 1000
            val today = now in from until until
            val running = peek(l, ymd).orEmpty().any { it.state == 1 || (it.state == 0 && it.start - now in -10_800..900) }
            // The free key is small: a short age only while something runs today
            val ttl = maxOf(maxAgeMs, if (today && running) 150_000L else if (today) 1_200_000L else 3_600_000L)
            val out = ArrayList<SportExtraLogic.Game>()
            var failed = false
            for (date in SportExtraLogic.utcDates(from, until)) {
                val url0 = SportsDbLogic.dayUrl(l.dbId, date)
                val b = body(url0, ttl)
                if (b == null || answers[url0]?.failed != false) failed = true
                if (b == null) continue
                val dayGames = parseDb(b, l)
                out.addAll(dayGames)
                for (url in SportsDbLogic.roundUrls(l.dbId, b)) {
                    val round = body(url, ttl) ?: continue
                    out.addAll(parseDb(round, l).filter { SportExtraLogic.utcDate(it.start) == date })
                }
            }
            SportData.note(l, !failed)
            out.map { convert(it, l) }
        }
        val onDay = games.distinctBy { it.id }.filter { SportData.onDay(it, ymd, General.zone()) }.sortedBy { it.start }
        if (dayCache.size > 600) dayCache.clear()
        dayCache[l.path + "|" + ymd] = onDay
        onDay
    }

    /**
     * The games around now without a day: last and next (TheSportsDB), the whole season (CFL). [rounds] adds the whole rounds
     * of those two games for team leagues (the free key gives only one game each); two more requests.
     */
    suspend fun around(l: SportData.League, rounds: Boolean = false): List<SportData.Game> = withContext(Dispatchers.IO) {
        val games = if (l.source == SportSourceLogic.CFL) cfl()?.games.orEmpty()
        else {
            val answers = listOf(SportsDbLogic.pastUrl(l.dbId), SportsDbLogic.nextUrl(l.dbId)).mapNotNull { body(it, 1_800_000) }
            val urls = if (rounds && l.kind == SportData.KIND_TEAM) answers.flatMap { SportsDbLogic.roundUrls(l.dbId, it, 1) } else emptyList()
            // The round first: it holds the same games with the newer state
            (urls.distinct().mapNotNull { body(it, 1_800_000) } + answers).flatMap { parseDb(it, l) }
        }
        games.map { convert(it, l) }.distinctBy { it.id }.sortedBy { it.start }
    }

    /** A team's games: the CFL season, or its last and next game (all the free key gives). */
    suspend fun teamGames(l: SportData.League, teamId: String): List<SportData.Game> = withContext(Dispatchers.IO) {
        val games = if (l.source == SportSourceLogic.CFL) {
            cfl()?.games.orEmpty().filter { it.home.id == teamId || it.away.id == teamId }
        } else SportsDbLogic.teamUrls(teamId).flatMap { url -> body(url, 1_800_000)?.let { parseDb(it, l) }.orEmpty() }
        games.map { convert(it, l) }.distinctBy { it.id }.sortedBy { it.start }
    }

    // ───────── Tables ─────────

    suspend fun table(l: SportData.League): List<SportExtraLogic.Group> = withContext(Dispatchers.IO) {
        if (l.kind != SportData.KIND_TEAM) return@withContext emptyList()
        if (l.source == SportSourceLogic.CFL) {
            val season = cfl() ?: return@withContext emptyList()
            body(CflLogic.standingsUrl(season.year), 900_000)?.let { CflLogic.standings(it, season) }.orEmpty()
        } else body(SportsDbLogic.tableUrl(l.dbId), 3_600_000)?.let { SportsDbLogic.table(it, l.name) }.orEmpty()
    }

    // ───────── To the hub's types ─────────

    fun team(t: SportExtraLogic.Team) =
        SportData.Team(t.name, t.short, t.abbr, t.logo, t.score, t.winner, t.record, t.color, t.id)

    private fun convert(g: SportExtraLogic.Game, l: SportData.League) = SportData.Game(
        g.id, l.name, l.catName, g.start, g.state, g.detail, team(g.home), team(g.away),
        statusName = g.status, venue = g.venue, note = g.note,
        group = if (g.solo || l.kind != SportData.KIND_TEAM) g.title else "",
        solo = g.solo, title = g.title,
        field = g.entrants.map { (pos, name, value) -> SportData.Entrant(pos, name, null, value, "") },
        end = g.end
    )
}
