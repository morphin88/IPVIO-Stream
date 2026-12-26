package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** Small JSON helpers shared by the ESPN readers in this file. */
private object J {
    fun get(url: String): JSONObject? = try {
        val req = Request.Builder().url(url).header("User-Agent", "IPVIO-Stream").build()
        Net.withTimeouts(8, 12).newCall(req).execute().use { r -> if (r.isSuccessful) JSONObject(r.body?.string().orEmpty()) else null }
    } catch (_: Exception) { null }

    fun objs(a: JSONArray?): List<JSONObject> {
        if (a == null) return emptyList()
        val r = ArrayList<JSONObject>()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { r.add(it) }
        return r
    }

    fun logo(t: JSONObject?): String? =
        t?.optString("logo")?.takeIf { it.isNotBlank() } ?: t?.optJSONArray("logos")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }
}

/** Tables of all sports (ESPN standings). Columns per sport; columns without values are dropped. F1: drivers and constructors. */
object SportStandings {
    class Row(val team: SportData.Team, val rank: String, val cells: List<String>)
    class Group(val name: String, val cols: List<String>, val rows: List<Row>)

    private val cache = HashMap<String, Pair<Long, List<Group>>>()

    private fun wanted(path: String): List<Pair<String, String>> = when {
        path.startsWith("soccer/") || path.startsWith("rugby/") -> listOf("gamesPlayed" to "Sp", "wins" to "S", "ties" to "U", "losses" to "N", "pointDifferential" to "TD", "points" to "Pkt")
        path.startsWith("basketball/") -> listOf("wins" to "S", "losses" to "N", "winPercent" to "PCT", "gamesBehind" to "GB", "streak" to "Serie")
        path.startsWith("hockey/") -> listOf("gamesPlayed" to "Sp", "wins" to "S", "losses" to "N", "otLosses" to "OTN", "points" to "Pkt", "pointDifferential" to "TD")
        path.startsWith("baseball/") -> listOf("wins" to "S", "losses" to "N", "winPercent" to "PCT", "gamesBehind" to "GB", "streak" to "Serie")
        path.startsWith("racing/") -> listOf("championshipPts" to "Pkt")
        else -> listOf("wins" to "S", "losses" to "N", "ties" to "U", "winPercent" to "PCT", "pointDifferential" to "TD")
    }

    private fun statOf(st: JSONArray?, name: String): String? {
        if (st == null) return null
        for (i in 0 until st.length()) {
            val s = st.optJSONObject(i) ?: continue
            if (s.optString("name") == name || s.optString("type") == name) return s.optString("displayValue").ifBlank { null }
        }
        return null
    }

    fun parse(json: String, l: SportData.League): List<Group> {
        val o = JSONObject(json)
        val nodes = ArrayList<Pair<String, JSONArray>>()
        for (c in J.objs(o.optJSONArray("children"))) {
            c.optJSONObject("standings")?.optJSONArray("entries")?.let { nodes.add(c.optString("name") to it) }
            // Some leagues have one more level (conference → division)
            for (cc in J.objs(c.optJSONArray("children"))) cc.optJSONObject("standings")?.optJSONArray("entries")?.let { nodes.add(cc.optString("name") to it) }
        }
        if (nodes.isEmpty()) o.optJSONObject("standings")?.optJSONArray("entries")?.let { nodes.add("" to it) }
        val want = wanted(l.path)
        return nodes.map { (gname, es) ->
            val raw = J.objs(es)
            val cols = want.filter { w -> raw.any { statOf(it.optJSONArray("stats"), w.first) != null } }
            val rows = raw.map { e ->
                val t = e.optJSONObject("team")
                val a = e.optJSONObject("athlete")
                val team = if (t != null) {
                    val name = t.optString("displayName")
                    SportData.Team(name, t.optString("shortDisplayName").ifBlank { name }, t.optString("abbreviation"), J.logo(t), null, false,
                        null, t.optString("color").takeIf { it.isNotBlank() }, t.optString("id"))
                } else {
                    val name = a?.optString("displayName").orEmpty()
                    SportData.Team(name, name, a?.optString("abbreviation").orEmpty(), a?.optJSONObject("flag")?.optString("href")?.takeIf { it.isNotBlank() }, null, false,
                        null, null, a?.optString("id").orEmpty())
                }
                val st = e.optJSONArray("stats")
                Row(team, statOf(st, "rank") ?: statOf(st, "playoffSeed") ?: "", cols.map { statOf(st, it.first) ?: "–" })
            }.filter { it.team.name.isNotBlank() }
            val ordered = if (rows.all { it.rank.toIntOrNull() != null }) rows.sortedBy { it.rank.toInt() } else rows
            Group(gname, cols.map { it.second }, ordered.mapIndexed { i, r -> Row(r.team, if (r.rank.isBlank()) (i + 1).toString() else r.rank, r.cells) })
        }.filter { it.rows.isNotEmpty() }
    }

    /** T-647: the same columns for the tables of the extra sources. */
    private fun extra(groups: List<SportExtraLogic.Group>, l: SportData.League): List<Group> = groups.map { g ->
        val cols = wanted(l.path).filter { w -> g.rows.any { !it.stats[w.first].isNullOrBlank() } }
        Group(g.name, cols.map { it.second }, g.rows.map { r ->
            Row(SportExtraSources.team(r.team), r.rank.toString(), cols.map { r.stats[it.first]?.ifBlank { null } ?: "–" })
        })
    }

    suspend fun fetch(l: SportData.League): List<Group> = withContext(Dispatchers.IO) {
        if (!l.espn) return@withContext extra(SportExtraSources.table(l), l)
        if (l.kind == SportData.KIND_CRICKET) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val hit = synchronized(cache) { cache[l.path] }
        if (hit != null && now - hit.first < 300_000) return@withContext hit.second
        val o = try {
            val req = Request.Builder().url("https://site.api.espn.com/apis/v2/sports/${l.path}/standings").header("User-Agent", "IPVIO-Stream").build()
            Net.withTimeouts(8, 12).newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string().orEmpty() else null }
        } catch (_: Exception) { null } ?: return@withContext hit?.second ?: emptyList()
        val g = try { parse(o, l) } catch (_: Exception) { emptyList() }
        synchronized(cache) { cache[l.path] = now to g }
        g
    }
}

/** Leader lists of a league (ESPN "statistics"): top scorers, assists … One category per list. */
object SportLeaders {
    class Leader(val name: String, val id: String, val team: String, val teamLogo: String?, val value: String, val detail: String)
    class Category(val name: String, val title: String, val leaders: List<Leader>)

    private val cache = HashMap<String, Pair<Long, List<Category>>>()

    suspend fun fetch(l: SportData.League): List<Category> = withContext(Dispatchers.IO) {
        if (l.kind != SportData.KIND_TEAM || !l.espn) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val hit = synchronized(cache) { cache[l.path] }
        if (hit != null && now - hit.first < 600_000) return@withContext hit.second
        val o = J.get("https://site.api.espn.com/apis/site/v2/sports/${l.path}/statistics") ?: return@withContext hit?.second ?: emptyList()
        val r = J.objs(o.optJSONArray("stats")).map { c ->
            Category(c.optString("name"), c.optString("displayName"), J.objs(c.optJSONArray("leaders")).take(25).map { x ->
                val a = x.optJSONObject("athlete")
                val t = a?.optJSONObject("team")
                val v = x.optDouble("value", Double.NaN)
                Leader(a?.optString("displayName").orEmpty(), a?.optString("id").orEmpty(), t?.optString("displayName").orEmpty(), J.logo(t),
                    if (v.isNaN()) "" else if (v == Math.floor(v)) v.toLong().toString() else String.format(java.util.Locale.US, "%.1f", v), x.optString("displayValue"))
            }.filter { it.name.isNotBlank() })
        }.filter { it.leaders.isNotEmpty() }
        synchronized(cache) { cache[l.path] = now to r }
        r
    }
}

/** Team data: record, position, games (last and next), roster and team statistics from the ESPN team endpoints. */
object SportTeamData {
    class Person(val name: String, val jersey: String, val pos: String, val extra: String, val id: String, val photo: String?)
    class StatGroup(val title: String, val stats: List<Pair<String, String>>)
    class Detail(
        val record: String, val standing: String, val rank: String, val points: String, val wld: String,
        val last: List<SportData.Game>, val next: List<SportData.Game>, val roster: List<Person>, val coach: String,
        val stats: List<StatGroup>, val venue: String
    )

    private val cache = HashMap<String, Pair<Long, Detail>>()

    private fun scoreOf(c: JSONObject): String? {
        val s = c.opt("score")
        return when (s) { is JSONObject -> s.optString("displayValue"); null -> null; else -> s.toString() }?.takeIf { it.isNotBlank() }
    }

    /** Games of the team schedule as [SportData.Game], so a click opens the normal Match Center. */
    private fun games(o: JSONObject?, l: SportData.League): List<SportData.Game> = J.objs(o?.optJSONArray("events")).mapNotNull { e ->
        val comp = e.optJSONArray("competitions")?.optJSONObject(0) ?: return@mapNotNull null
        val cs = J.objs(comp.optJSONArray("competitors"))
        val type = comp.optJSONObject("status")?.optJSONObject("type")
        val state = when (type?.optString("state")) { "in" -> 1; "post" -> 2; else -> 0 }
        fun team(c: JSONObject?): SportData.Team {
            val t = c?.optJSONObject("team")
            val name = t?.optString("displayName").orEmpty()
            return SportData.Team(name, t?.optString("shortDisplayName").orEmpty().ifBlank { name }, t?.optString("abbreviation").orEmpty(), J.logo(t),
                if (state == 0) null else c?.let { scoreOf(it) }, c?.optBoolean("winner") == true, null, t?.optString("color")?.takeIf { it.isNotBlank() }, t?.optString("id").orEmpty())
        }
        val h = cs.firstOrNull { it.optString("homeAway") == "home" }
        val a = cs.firstOrNull { it.optString("homeAway") == "away" }
        if (h == null || a == null) return@mapNotNull null
        SportData.Game(e.optString("id"), l.name, l.catName, SportData.parseDate(e.optString("date")), state, type?.optString("shortDetail").orEmpty(), team(h), team(a),
            statusName = type?.optString("name").orEmpty(), venue = comp.optJSONObject("venue")?.optString("fullName").orEmpty())
    }

    suspend fun fetch(l: SportData.League, t: SportData.Team): Detail? = withContext(Dispatchers.IO) {
        val key = l.path + "|" + t.id
        val now = System.currentTimeMillis()
        val hit = synchronized(cache) { cache[key] }
        if (hit != null && now - hit.first < 120_000) return@withContext hit.second
        if (!l.espn) {
            // T-647: only games; record, roster and statistics are not offered by these sources
            val games = SportExtraSources.teamGames(l, t.id)
            if (games.isEmpty()) return@withContext hit?.second
            val d = Detail("", "", "", "", "", games.filter { it.state == 2 }.sortedByDescending { it.start }.take(10),
                games.filter { it.state != 2 }.take(10), emptyList(), "", emptyList(), "")
            synchronized(cache) { cache[key] = now to d }
            return@withContext d
        }
        val base = "https://site.api.espn.com/apis/site/v2/sports/${l.path}/teams/${t.id}"
        val soccer = l.path.startsWith("soccer/")
        val parts = coroutineScope {
            listOf(base, "$base/schedule", "$base/roster", "$base/statistics", if (soccer) "$base/schedule?fixture=true" else "").map { u ->
                async { if (u.isBlank()) null else J.get(u) }
            }.awaitAll()
        }
        val info = parts[0]?.optJSONObject("team")
        if (parts.all { it == null }) return@withContext hit?.second
        val rec = info?.optJSONObject("record")?.optJSONArray("items")?.optJSONObject(0)
        val recStats = HashMap<String, String>()
        for (s in J.objs(rec?.optJSONArray("stats"))) {
            val v = s.optDouble("value", Double.NaN)
            if (!v.isNaN()) recStats[s.optString("name")] = if (v == Math.floor(v)) v.toLong().toString() else v.toString()
        }
        val wld = listOfNotNull(recStats["wins"]?.let { "$it " + Lang.tr("S") }, recStats["ties"]?.takeIf { soccer }?.let { "$it " + Lang.tr("U") }, recStats["losses"]?.let { "$it " + Lang.tr("N") }).joinToString(" · ")
        val all = (games(parts[1], l) + games(parts[4], l)).distinctBy { it.id }
        val people = ArrayList<Person>()
        fun add(a: JSONObject) {
            val nm = a.optString("displayName").ifBlank { a.optString("fullName") }
            if (nm.isBlank()) return
            val extra = listOf(a.optString("displayHeight"), a.optString("displayWeight"), a.optString("age").takeIf { it.isNotBlank() && it != "0" }?.let { "$it " + Lang.tr("J.") } ?: "",
                a.optString("citizenship")).filter { it.isNotBlank() }.joinToString(" · ")
            people.add(Person(nm, a.optString("jersey"), a.optJSONObject("position")?.optString("abbreviation").orEmpty(), extra, a.optString("id"),
                a.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() }))
        }
        for (a in J.objs(parts[2]?.optJSONArray("athletes"))) {
            val items = a.optJSONArray("items")
            if (items != null) J.objs(items).forEach { add(it) } else add(a)
        }
        val coachO = parts[2]?.optJSONArray("coach")?.optJSONObject(0)
        val coach = ((coachO?.optString("firstName").orEmpty()) + " " + (coachO?.optString("lastName").orEmpty())).trim()
        val stats = J.objs(parts[3]?.optJSONObject("results")?.optJSONObject("stats")?.optJSONArray("categories")).map { c ->
            StatGroup(c.optString("displayName"), J.objs(c.optJSONArray("stats")).map { s -> s.optString("displayName") to s.optString("displayValue") }
                .filter { it.first.isNotBlank() && it.second.isNotBlank() }.take(14))
        }.filter { it.stats.isNotEmpty() }
        val d = Detail(
            rec?.optString("summary").orEmpty(), info?.optString("standingSummary").orEmpty(), recStats["rank"].orEmpty(), recStats["points"].orEmpty(), wld,
            all.filter { it.state == 2 }.sortedByDescending { it.start }.take(20), all.filter { it.state != 2 }.sortedBy { it.start }.take(20),
            people, coach, stats, info?.optJSONObject("franchise")?.optJSONObject("venue")?.optString("fullName").orEmpty()
        )
        synchronized(cache) { if (cache.size > 60) cache.clear(); cache[key] = now to d }
        d
    }
}

/** Player profile (ESPN common/v3 athletes): facts and the season summary. */
object SportPlayer {
    class Detail(val name: String, val photo: String?, val flag: String?, val team: String, val teamLogo: String?, val facts: List<Pair<String, String>>,
        val statsTitle: String, val stats: List<Pair<String, String>>)

    private val cache = HashMap<String, Pair<Long, Detail>>()

    suspend fun fetch(l: SportData.League, id: String): Detail? = withContext(Dispatchers.IO) {
        val key = l.path + "|" + id
        val now = System.currentTimeMillis()
        synchronized(cache) { cache[key]?.let { if (now - it.first < 600_000) return@withContext it.second } }
        if (!l.espn) return@withContext null
        val a = J.get("https://site.api.espn.com/apis/common/v3/sports/${l.path}/athletes/$id")?.optJSONObject("athlete") ?: return@withContext null
        val t = a.optJSONObject("team")
        val facts = listOf(
            "Position" to a.optJSONObject("position")?.optString("displayName").orEmpty(),
            "Nummer" to a.optString("displayJersey"),
            "Alter" to a.optString("age").takeIf { it != "0" }.orEmpty(),
            "Geboren" to a.optString("displayDOB"),
            "Größe" to a.optString("displayHeight"),
            "Gewicht" to a.optString("displayWeight"),
            "Nation" to a.optString("citizenship")
        ).filter { it.second.isNotBlank() }
        val ss = a.optJSONObject("statsSummary")
        val d = Detail(
            a.optString("displayName"), a.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() },
            a.optJSONObject("flag")?.optString("href")?.takeIf { it.isNotBlank() }, t?.optString("displayName").orEmpty(), J.logo(t), facts,
            ss?.optString("displayName").orEmpty(), J.objs(ss?.optJSONArray("statistics")).map { it.optString("displayName") to it.optString("displayValue") }.filter { it.first.isNotBlank() }
        )
        synchronized(cache) { if (cache.size > 100) cache.clear(); cache[key] = now to d }
        d
    }
}

/**
 * Favorites of the hub (per profile): teams with logo and league (team keys themselves stay in [SportFavs], which the score alerts use),
 * competitions, players and sports.
 */
object SportHubFavs {
    class TeamFav(val key: String, val name: String, val short: String, val logo: String?, val path: String, val id: String) {
        fun team() = SportData.Team(name, short, "", logo, null, false, null, null, id)
    }
    class PlayerFav(val id: String, val name: String, val path: String, val photo: String?)

    val leagues = androidx.compose.runtime.mutableStateListOf<String>()
    val sports = androidx.compose.runtime.mutableStateListOf<String>()
    val teams = androidx.compose.runtime.mutableStateMapOf<String, TeamFav>()
    val players = androidx.compose.runtime.mutableStateListOf<PlayerFav>()
    private var inited = false
    private fun prefs(c: android.content.Context) = Profiles.sp(c, "ipvio_sporthub")

    fun init(c: android.content.Context) {
        if (inited) return
        inited = true
        SportFavs.init(c)
        val p = prefs(c)
        leagues.addAll((p.getString("l", "") ?: "").split("|").filter { it.isNotBlank() })
        sports.addAll((p.getString("s", "") ?: "").split("|").filter { it.isNotBlank() })
        (p.getString("t", "") ?: "").split("\n").forEach { line ->
            val x = line.split("\t")
            if (x.size >= 6) teams[x[0]] = TeamFav(x[0], x[1], x[2], x[3].ifBlank { null }, x[4], x[5])
        }
        (p.getString("p", "") ?: "").split("\n").forEach { line ->
            val x = line.split("\t")
            if (x.size >= 4) players.add(PlayerFav(x[0], x[1], x[2], x[3].ifBlank { null }))
        }
    }

    private fun clean(s: String?) = (s ?: "").replace("\t", " ").replace("\n", " ")

    private fun save(c: android.content.Context) {
        prefs(c).edit()
            .putString("l", leagues.joinToString("|")).putString("s", sports.joinToString("|"))
            .putString("t", teams.values.joinToString("\n") { listOf(it.key, it.name, it.short, it.logo, it.path, it.id).joinToString("\t") { s -> clean(s) } })
            .putString("p", players.joinToString("\n") { listOf(it.id, it.name, it.path, it.photo).joinToString("\t") { s -> clean(s) } })
            .apply()
    }

    fun isTeam(t: SportData.Team) = SportFavs.has(t)

    fun toggleTeam(c: android.content.Context, l: SportData.League, t: SportData.Team) {
        init(c)
        SportFavs.toggle(c, t)
        val k = SportFavs.key(t)
        if (SportFavs.has(t)) teams[k] = TeamFav(k, t.name, t.short, t.logo, l.path, t.id) else teams.remove(k)
        save(c)
    }

    fun hasPlayer(id: String) = players.any { it.id == id }
    fun togglePlayer(c: android.content.Context, l: SportData.League, id: String, name: String, photo: String?) {
        init(c)
        val i = players.indexOfFirst { it.id == id }
        if (i >= 0) players.removeAt(i) else players.add(PlayerFav(id, name, l.path, photo))
        save(c)
    }

    fun toggleLeague(c: android.content.Context, path: String) { init(c); if (!leagues.remove(path)) leagues.add(path); save(c) }
    fun toggleSport(c: android.content.Context, key: String) { init(c); if (!sports.remove(key)) sports.add(key); save(c) }

    /** Favorite teams for display: with details if known, otherwise only the name (saved before the hub existed). */
    fun teamList(): List<TeamFav> = SportFavs.keys.map { k -> teams[k] ?: TeamFav(k, k, k, null, "", "") }

    fun isFavGame(g: SportData.Game): Boolean {
        val l = SportData.leagueOf(g)
        return SportFavs.isFavGame(g) || (l != null && (sports.contains(l.sport) || leagues.contains(l.path))) || sports.contains(g.catName)
    }

    fun isEmpty() = SportFavs.keys.isEmpty() && leagues.isEmpty() && sports.isEmpty() && players.isEmpty()
}

/** News per league (ESPN news). Only headline, short text and image; the article itself is not loaded. */
object SportNews {
    class Article(val headline: String, val text: String, val image: String?, val published: String, val league: String)
    private val cache = HashMap<String, Pair<Long, List<Article>>>()

    suspend fun fetch(l: SportData.League): List<Article> = withContext(Dispatchers.IO) {
        if (l.kind == SportData.KIND_CRICKET || !l.espn) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val hit = synchronized(cache) { cache[l.path] }
        if (hit != null && now - hit.first < 600_000) return@withContext hit.second
        val o = J.get("https://site.api.espn.com/apis/site/v2/sports/${l.path}/news") ?: return@withContext hit?.second ?: emptyList()
        val out = J.objs(o.optJSONArray("articles")).mapNotNull { a ->
            val h = a.optString("headline")
            if (h.isBlank()) return@mapNotNull null
            val img = J.objs(a.optJSONArray("images")).firstOrNull { (it.optString("type") == "header" || it.optString("type") == "Media") && it.optString("url").isNotBlank() }?.optString("url")
            Article(h, a.optString("description"), img, a.optString("published"), l.name)
        }
        synchronized(cache) { cache[l.path] = now to out }
        out
    }
}

// ───────────────────────── League ─────────────────────────

/** Page of a league: today, table, games, results, top players. [start] = tab to open first (German name). */
@Composable
internal fun LeagueCenterPage(l: SportData.League, hub: HubCtx, start: String? = null) {
    val ctx = LocalContext.current
    SportHubFavs.init(ctx)
    val team = l.kind == SportData.KIND_TEAM
    val soccer = l.path.startsWith("soccer/")
    val standings by produceState<List<SportStandings.Group>?>(null, l.path) { value = SportStandings.fetch(l) }
    val leaders by produceState<List<SportLeaders.Category>?>(null, l.path) { value = SportLeaders.fetch(l) }
    var tab by remember { mutableStateOf(start ?: "Übersicht") }
    val topTitle = if (soccer) "Torjäger" else "Topspieler"
    val tabs = ArrayList<String>().apply {
        add("Übersicht")
        if (standings?.isNotEmpty() == true) add("Tabelle")
        add("Spielplan"); add("Ergebnisse")
        if (leaders?.isNotEmpty() == true) add(topTitle)
        if ((leaders?.size ?: 0) > 1) add("Statistik")
    }
    val cur = if (tab in tabs) tab else "Übersicht"
    // Fixtures and results: team leagues day by day (7 days), event sports from the current events
    val window = when (cur) { "Spielplan" -> 0..7; "Ergebnisse" -> -7..0; "Übersicht" -> 0..0; else -> null }
    val owner = LocalLifecycleOwner.current
    val loaded by produceState<List<SportData.Game>?>(null, l.path, window) {
        value = null
        if (window == null) return@produceState
        // T-594: a running game is loaded again while the page is open (a league that is switched off is not in the feed of the hub)
        var running = emptySet<Int>()   // days with a running game: also yesterday, after midnight
        while (true) {
            fun age(d: Int) = if (d in running) 15_000L else if (d == 0) 40_000L else 300_000L
            val days = if (!l.espn && window != 0..0) {
                // T-647: TheSportsDB and the CFL answer with "last and next" instead of eight single days
                val (from, until) = SportData.dayRange(SportData.ymd(0, General.zone()), General.zone())
                val near = SportExtraSources.around(l, rounds = true)
                listOf(0 to if (window.first < 0) near.filter { it.state == 2 && it.start < until } else near.filter { it.start >= from })
            } else if (team) coroutineScope {
                window.map { d -> async { d to SportData.fetch(l, SportData.ymd(d, General.zone()), age(d)) } }.awaitAll()
            } else listOf(0 to SportData.fetchCurrent(l, age(0)))
            val got = days.flatMap { it.second }.let { all -> if (team) all.distinctBy { it.key } else all }
            SportFeed.put(got)
            value = got
            running = days.filter { (_, games) -> games.any { it.state == 1 } }.map { it.first }.toSet()
            if (running.isEmpty()) break
            delay(SportFeed.interval(l, got))
            // the next reload waits until the page is on top again and the app is seen
            combine(snapshotFlow { hub.nav.stack.map { (it as? HubPage.League)?.l?.path } }, owner.lifecycle.currentStateFlow) { pages, state ->
                SportGamePageLogic.reloadNow(pages, l.path, state.isAtLeast(Lifecycle.State.STARTED))
            }.first { it }
        }
    }
    val games = loaded?.let { current(it) }   // the newest scores of the feed
    val per = hubColumns()
    val first = remember { FocusRequester() }
    HubPageFrame(l.name, Lang.tr(SportData.sportLabel(l.sport)), { hub.nav.pop() }, first, end = {
        FavoriteButton(SportHubFavs.leagues.contains(l.path)) { SportHubFavs.toggleLeague(ctx, l.path) }
    }) {
        HubTabs(tabs, cur, first) { tab = it }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val onTeam: ((SportData.Team) -> Unit)? = if (team) ({ t: SportData.Team -> hub.nav.open(HubPage.Team(l, t)) }) else null
            when (cur) {
                "Tabelle" -> standings.orEmpty().let { gs -> gs.forEach { hubStandingsItems(it, gs.size, onTeam, wide = true) } }
                "Spielplan" -> gameList(games, hub, upcoming = true, per)
                "Ergebnisse" -> gameList(games, hub, upcoming = false, per)
                topTitle -> leaders.orEmpty().firstOrNull()?.let { leaderItems(it, l, hub, 25) }
                "Statistik" -> leaders.orEmpty().drop(1).forEach { leaderItems(it, l, hub, 10) }
                else -> {
                    val today = games.orEmpty().sortedBy { it.start }
                    item(key = "tt") { HubSectionTitle(if (team) "Heute" else "Aktuell") }
                    if (games == null) item(key = "tl") { HubLoading() }
                    else if (today.isEmpty()) item(key = "te") { Text(if (team) "Heute keine Spiele." else "Gerade keine Ereignisse.", color = Tok.TextLow, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp)) }
                    hubCells(today.take(20), per, { "o" + it.key }) { g, mod -> GameCell(g, hub, mod, comp = false) }
                    standings.orEmpty().firstOrNull()?.let { grp ->
                        item(key = "st") { HubSectionTitle("Tabelle", action = "Alle anzeigen") { tab = "Tabelle" } }
                        hubStandingsItems(SportStandings.Group(grp.name, grp.cols, grp.rows.take(5)), standings.orEmpty().size, onTeam, wide = true)
                    }
                    leaders.orEmpty().firstOrNull()?.let { c ->
                        item(key = "lt") { HubSectionTitle(topTitle, action = "Alle anzeigen") { tab = topTitle } }
                        leaderItems(c, l, hub, 3)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.gameList(games: List<SportData.Game>?, hub: HubCtx, upcoming: Boolean, per: Int) {
    if (games == null) { item(key = "load") { HubLoading("Lade Spiele …") }; return }
    val list = if (upcoming) games.filter { it.state != 2 }.sortedBy { it.start } else games.filter { it.state == 2 }.sortedByDescending { it.start }
    if (list.isEmpty()) { item(key = "e") { HubEmpty(AIcon.Info, if (upcoming) "Keine Spiele geplant" else "Keine Ergebnisse", "In diesem Zeitraum liefert ESPN keine Spiele.") }; return }
    list.groupBy { dayLabel(it.start) }.forEach { (d, day) ->
        item(key = "d$d") { HubGroupTitle(d) }
        // T-594: the day belongs to the key, the service can send the same game on two days
        hubCells(day, per, { "g" + d + "|" + it.key }) { g, mod -> GameCell(g, hub, mod, comp = false) }
    }
}

private fun LazyListScope.leaderItems(c: SportLeaders.Category, l: SportData.League, hub: HubCtx, max: Int) {
    item { HubGroupTitle(c.title) }   // T-490: no key, the service can send a category name twice
    val list = c.leaders.take(max)
    items(list.size) { i ->
        val x = list[i]
        FRow(if (x.id.isNotBlank()) ({ hub.nav.open(HubPage.Player(l, x.id, x.name)) }) else null) {
            HubNum("${i + 1}", hubLow(), 13.sp, Modifier.width(28.dp))
            Text(raw = true, text = x.name, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            LiveCrest(x.teamLogo, "", 24.dp, disc = false)
            Text(raw = true, text = x.team, color = hubLow(), fontSize = 12.5.sp, modifier = Modifier.weight(0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!hubNarrow()) Text(raw = true, text = x.detail, color = hubLow(), fontSize = 12.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            HubNum(x.value, hubMark(), 15.5.sp, Modifier.width(62.dp), align = TextAlign.End)
        }
    }
}

// ───────────────────────── Team ─────────────────────────

/** Page of a team: facts, latest results, next games, table, squad, statistics. */
@Composable
internal fun TeamCenterPage(l: SportData.League, t: SportData.Team, hub: HubCtx) {
    val ctx = LocalContext.current
    SportHubFavs.init(ctx)
    var done by remember(t.id) { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    val d by produceState<SportTeamData.Detail?>(null, t.id, retry) { value = SportTeamData.fetch(l, t); done = true }
    val standings by produceState<List<SportStandings.Group>?>(null, l.path) { value = SportStandings.fetch(l) }
    val det = d
    val myGroup = standings.orEmpty().firstOrNull { g -> g.rows.any { it.team.id == t.id } }
    val tabs = ArrayList<String>().apply {
        add("Übersicht")
        if (myGroup != null) add("Tabelle")
        if (det != null) {
            if (det.next.isNotEmpty()) add("Spielplan")
            if (det.last.isNotEmpty()) add("Ergebnisse")
            if (det.roster.isNotEmpty()) add("Kader")
            if (det.stats.isNotEmpty()) add("Statistik")
        }
    }
    var tab by remember { mutableStateOf("Übersicht") }
    val cur = if (tab in tabs) tab else "Übersicht"
    val first = remember { FocusRequester() }
    val touch = isTouch()
    val logo = t.logo ?: myGroup?.rows?.firstOrNull { it.team.id == t.id }?.team?.logo
    HubPageFrame(t.name, l.name, { hub.nav.pop() }, first, heading = false, end = {
        LiveCrest(logo, t.abbr.ifBlank { t.short }, 44.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(raw = true, text = t.name, color = Tok.TextHi, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(raw = true, text = SportFilterLogic.teamHeaderParts(l.name, det?.standing.orEmpty(), det?.venue.orEmpty()).joinToString("  ·  "), color = Tok.TextLow, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FavoriteButton(SportHubFavs.isTeam(t)) { SportHubFavs.toggleTeam(ctx, l, SportData.Team(t.name, t.short, t.abbr, logo, null, false, null, t.color, t.id)) }
    }) {
        HubTabs(tabs, cur, first) { tab = it }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            when (cur) {
                "Tabelle" -> myGroup?.let { hubStandingsItems(it, standings.orEmpty().size, { x -> if (x.id != t.id) hub.nav.open(HubPage.Team(l, x)) }, t.id, wide = true) }
                "Spielplan" -> items(det?.next.orEmpty().distinctBy { it.key }, key = { "n" + it.key }) { g -> GameCell(g, hub, Modifier.fillMaxWidth().padding(bottom = 4.dp), day = dayNumLabel(g.start)) }
                "Ergebnisse" -> items(det?.last.orEmpty().distinctBy { it.key }, key = { "r" + it.key }) { g -> TeamResultRow(g, t.id, hub) }
                "Kader" -> {
                    if (det != null && det.coach.isNotBlank()) item(key = "coach") {
                        FRow { Text("Trainer", color = hubLow(), fontSize = 13.sp, modifier = Modifier.width(92.dp)); Text(raw = true, text = det.coach, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) }
                    }
                    // T-490: a player listed twice stands once; players that only share id and name get different keys
                    val roster = det?.roster.orEmpty().distinctBy { listOf(it.id, it.name, it.jersey, it.pos) }
                    val rosterKeys = LazyKeysLogic.uniqueBy(roster) { "p" + it.id + it.name }
                    items(roster.size, key = { rosterKeys[it] }) { i ->
                        val p = roster[i]
                        FRow(if (p.id.isNotBlank()) ({ hub.nav.open(HubPage.Player(l, p.id, p.name)) }) else null) {
                            HubNum(p.jersey, hubMark(), 13.5.sp, Modifier.width(36.dp), align = TextAlign.End)
                            // The photos of a whole squad are the most pictures on one page: left out on a weak device
                            if (!DevicePerf.reduceVisuals) LiveCrest(p.photo, "", 32.dp)
                            Text(raw = true, text = p.name, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(raw = true, text = p.pos, color = hubLow(), fontSize = 12.5.sp, modifier = Modifier.width(48.dp))
                            Text(raw = true, text = p.extra, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(170.dp))
                            Box(Modifier.width(16.dp)) { if (SportHubFavs.hasPlayer(p.id)) AppIcon(AIcon.Star, hubStar(), size = 15.dp) }
                        }
                    }
                }
                "Statistik" -> det?.stats.orEmpty().forEachIndexed { i, sg ->
                    item(key = "sg$i") { HubGroupTitle(sg.title) }
                    items(sg.stats.size) { k -> sg.stats[k].let { (n, v) -> FactRow(n, v) } }
                }
                else -> {
                    if (det == null) item(key = "x") {
                        if (done) HubEmpty(AIcon.Warning, "Keine Details verfügbar.", "ESPN hat für dieses Team gerade keine Daten geliefert.", "Erneut versuchen") {
                            // T-594: the button goes, so the cursor moves to the tabs first; then the page says that it is loading
                            if (!touch) runCatching { first.requestFocus() }
                            done = false; retry++
                        }
                        else HubLoading("Lade Details …")
                    } else {
                        item(key = "panels") {
                            val rank = det.rank.ifBlank { myGroup?.rows?.firstOrNull { it.team.id == t.id }?.rank.orEmpty() }
                            val nums = SportFilterLogic.recordNumbers(det.wld)
                            val form = SportFilterLogic.formStrip(det.last.map { g -> SportFilterLogic.teamResult(t.id, g.home.id, g.away.id, g.home.score, g.away.score) })
                            TeamFacts(
                                rank, det.points, nums,
                                SportFilterLogic.recordLabel(Lang.tr("Bilanz"), listOf(Lang.tr("S"), Lang.tr("U"), Lang.tr("N")).let { if (nums.size == 2) listOf(it[0], it[2]) else it }, nums.size),
                                form, det.next.firstOrNull(), t.id
                            ) { det.next.firstOrNull()?.let { hub.open(it) } }
                        }
                        if (det.last.isNotEmpty()) {
                            item(key = "lt") { HubSectionTitle("Neueste Ergebnisse", action = "Alle anzeigen") { tab = "Ergebnisse" } }
                            items(det.last.distinctBy { it.key }.take(5), key = { "ol" + it.key }) { g -> TeamResultRow(g, t.id, hub) }
                        }
                        if (det.next.isNotEmpty()) {
                            item(key = "nt") { HubSectionTitle("Nächste Spiele", action = "Alle anzeigen") { tab = "Spielplan" } }
                            items(det.next.distinctBy { it.key }.take(3), key = { "on" + it.key }) { g -> GameCell(g, hub, Modifier.fillMaxWidth().padding(bottom = 4.dp), day = dayNumLabel(g.start)) }
                        }
                    }
                }
            }
        }
    }
}

/** Name and value of a statistic or fact, only read. Both are shown as given. */
@Composable
private fun FactRow(name: String, value: String) = FRow {
    Text(raw = true, text = name, color = if (LocalHubFocus.current) Color.White else Tok.TextMid, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
    Text(raw = true, text = value, color = hubHi(), fontSize = 14.sp, fontWeight = FontWeight.Bold, style = TNUM)
}

// ───────────────────────── Player ─────────────────────────

@Composable
internal fun SportPlayerPage(l: SportData.League, id: String, name: String, hub: HubCtx) {
    val ctx = LocalContext.current
    SportHubFavs.init(ctx)
    var done by remember(id) { mutableStateOf(false) }
    val d by produceState<SportPlayer.Detail?>(null, id) { value = SportPlayer.fetch(l, id); done = true }
    val first = remember { FocusRequester() }
    val det = d
    HubPageFrame(det?.name ?: name, listOf(det?.team.orEmpty(), l.name).filter { it.isNotBlank() }.joinToString(" · "), { hub.nav.pop() }, first, end = {
        if (det != null) FavoriteButton(SportHubFavs.hasPlayer(id)) { SportHubFavs.togglePlayer(ctx, l, id, det.name, det.photo) }
    }) {
        if (det == null) {
            if (done) HubEmpty(AIcon.Person, "Keine Spielerdaten", "ESPN liefert für diesen Spieler keine Daten.") else HubLoading("Lade Details …")
        } else Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(Modifier.width(190.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(170.dp).clip(RoundedCornerShape(DS.RadiusCapsule)).background(Surf), contentAlignment = Alignment.Center) { LiveCrest(det.photo ?: det.teamLogo, det.name.take(2), 154.dp, disc = false) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (det.flag != null) LiveCrest(det.flag, "", 22.dp, disc = false)
                    LiveCrest(det.teamLogo, "", 26.dp, disc = false)
                    Text(raw = true, text = det.team, color = Tok.TextMid, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                items(det.facts.size) { i -> det.facts[i].let { (k, v) -> FactRow(Lang.tr(k), v) } }
                if (det.stats.isNotEmpty()) {
                    item(key = "st") { HubGroupTitle(det.statsTitle.ifBlank { Lang.tr("Statistik") }) }
                    items(det.stats.size) { i -> det.stats[i].let { (k, v) -> FactRow(k, v) } }
                }
            }
        }
    }
}

// ───────────────────────── News ─────────────────────────

/** News row of Today: up to three leagues of today's games, OK shows headline and short text. A weak device shows the headlines without pictures. */
@Composable
internal fun HubNewsRow(leagues: List<SportData.League>, pad: Modifier) {
    val ls = remember(leagues.map { it.path }) { leagues.filter { it.kind != SportData.KIND_CRICKET }.take(3) }
    val news by produceState<List<SportNews.Article>>(emptyList(), ls) {
        value = SportListLogic.onceByHeadline(coroutineScope { ls.map { l -> async { SportNews.fetch(l).take(4) } }.awaitAll() }.flatten()) { it.headline }
    }
    var open by remember { mutableStateOf<SportNews.Article?>(null) }
    if (news.isEmpty()) return
    Column {
        HubHead("Nachrichten", pad)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 3.dp)) {
            items(news, key = { it.headline.trim().lowercase() }) { a ->
                HubCardFrame(Modifier.width(200.dp), 62.dp, { open = a }) {
                    if (a.image != null && !DevicePerf.reduceVisuals) AsyncImage(a.image, null, Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(DS.RadiusBadge)), contentScale = ContentScale.Crop)
                    Text(raw = true, text = a.league, color = hubMark(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(raw = true, text = a.headline, color = hubHi(), fontSize = 13.sp, lineHeight = 15.5.sp, fontWeight = FontWeight.SemiBold, minLines = 2, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    open?.let { a ->
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusSoon(400) { runCatching { first.requestFocus() }.getOrDefault(false) } }
        AppDialog({ open = null }) {
            val shape = RoundedCornerShape(DS.RadiusCapsule)
            Column(
                Modifier.padding(24.dp).widthIn(max = 620.dp).clip(shape).background(KeyWell).border(DS.Line, DS.GlassLine, shape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                val body: @Composable ColumnScope.() -> Unit = {
                    if (a.image != null && !DevicePerf.reduceVisuals) AsyncImage(a.image, null, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(DS.RadiusKey)), contentScale = ContentScale.Crop)
                    Text(raw = true, text = a.league, color = Accent2, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(raw = true, text = a.headline, color = Tok.TextHi, fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                    if (a.text.isNotBlank()) Text(raw = true, text = a.text, color = Tok.TextMid, fontSize = 13.5.sp, lineHeight = 17.sp)
                }
                // T-224k (T4): on touch the text scrolls and "Close" stays below it; TV keeps the column as it was
                if (SportTouchLogic.newsScrolls(isTouch())) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(11.dp)) { body() }
                } else body()
                PillButton("Schließen", Modifier.focusRequester(first)) { open = null }
            }
        }
    }
}
