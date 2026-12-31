package com.ipvio.stream

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** Single-game data from ESPN "summary": stats, lineups, events, commentary, head to head. Missing parts stay empty; their tab then does not appear. */
object SportMatch {
    class Stat(val label: String, val home: String, val away: String)
    class Player(val name: String, val jersey: String, val pos: String, val starter: Boolean, val stats: List<String>, val sub: String = "", val id: String = "")
    /** A block of players with the same columns (NHL: forwards, defense, goalies; basketball: one block). */
    class Block(val name: String, val labels: List<String>, val players: List<Player>)
    class Side(val formation: String, val blocks: List<Block>) {
        val players: List<Player> get() = blocks.flatMap { it.players }
    }
    class Ev(val time: String, val type: String, val text: String, val goal: Boolean)
    class H2H(val date: Long, val home: String, val homeLogo: String?, val away: String, val awayLogo: String?, val score: String, val comp: String)
    class Form(val team: String, val logo: String?, val games: List<H2H>, val results: List<String>)
    class Detail(
        val stats: List<Stat>, val home: Side?, val away: Side?, val events: List<Ev>, val comments: List<Ev>,
        val venue: String, val attendance: String, val summary: String,
        val h2hTitle: String, val h2h: List<H2H>, val form: List<Form>, val soccer: Boolean
    )

    private val cache = HashMap<String, Pair<Long, Detail>>()

    private fun objs(a: JSONArray?): List<JSONObject> {
        if (a == null) return emptyList()
        val r = ArrayList<JSONObject>()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { r.add(it) }
        return r
    }

    private fun JSONArray?.strs(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { optString(it) }
    }

    private fun scoreOf(c: JSONObject): String {
        val s = c.opt("score")
        return when (s) { is JSONObject -> s.optString("displayValue"); null -> ""; else -> s.toString() }
    }

    private fun logoOf(t: JSONObject?): String? =
        t?.optString("logo")?.takeIf { it.isNotBlank() } ?: t?.optJSONArray("logos")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }

    fun parse(json: String, g: SportData.Game): Detail {
        val o = JSONObject(json)
        val bs = o.optJSONObject("boxscore")
        val statMap = LinkedHashMap<String, Array<String>>()
        for (t in objs(bs?.optJSONArray("teams"))) {
            val tid = t.optJSONObject("team")?.optString("id").orEmpty()
            val idx = if (t.optString("homeAway") == "home" || (g.home.id.isNotBlank() && tid == g.home.id)) 0 else 1
            for (s in objs(t.optJSONArray("statistics"))) {
                val lab = s.optString("label").ifBlank { s.optString("name") }
                val v = s.optString("displayValue")
                if (lab.isNotBlank() && v.isNotBlank()) statMap.getOrPut(lab) { arrayOf("–", "–") }[idx] = v
            }
        }
        // Soccer: lineups with formation, starters, bench and substitutions
        var home: Side? = null
        var away: Side? = null
        val rosters = objs(o.optJSONArray("rosters"))
        for (r in rosters) {
            val pl = objs(r.optJSONArray("roster")).map { p ->
                val a = p.optJSONObject("athlete")
                val pos = p.optJSONObject("position")?.optString("abbreviation").orEmpty().ifBlank { a?.optJSONObject("position")?.optString("abbreviation").orEmpty() }
                val sub = when { p.optBoolean("subbedIn") -> "in"; p.optBoolean("subbedOut") -> "out"; else -> "" }
                Player(a?.optString("displayName").orEmpty(), p.optString("jersey").ifBlank { a?.optString("jersey").orEmpty() }, if (pos == "SUB") "" else pos,
                    p.optBoolean("starter"), emptyList(), sub, a?.optString("id").orEmpty()) to p.optString("formationPlace").toIntOrNull()
            }.sortedBy { it.second ?: 99 }.map { it.first }.filter { it.name.isNotBlank() }
            val s = Side(r.optString("formation"), listOf(Block("", emptyList(), pl)))
            if (r.optString("homeAway") == "home") home = s else away = s
        }
        // Other team sports: player statistics from the box score (one block per group, e.g. forwards / goalies)
        if (home == null && away == null) for (t in objs(bs?.optJSONArray("players"))) {
            val isHome = t.optJSONObject("team")?.optString("id") == g.home.id
            val blocks = objs(t.optJSONArray("statistics")).map { grp ->
                val labels = grp.optJSONArray("labels").strs()
                val pl = objs(grp.optJSONArray("athletes")).map { p ->
                    val a = p.optJSONObject("athlete")
                    Player(a?.optString("displayName").orEmpty(), a?.optString("jersey").orEmpty(), a?.optJSONObject("position")?.optString("abbreviation").orEmpty(),
                        p.optBoolean("starter"), p.optJSONArray("stats").strs(), "", a?.optString("id").orEmpty())
                }.filter { it.name.isNotBlank() }
                Block(grp.optString("text").ifBlank { grp.optString("name") }, labels, pl)
            }.filter { it.players.isNotEmpty() }
            if (blocks.isNotEmpty()) { val s = Side("", blocks); if (isHome) home = s else away = s }
        }
        val events = objs(o.optJSONArray("keyEvents")).map { e ->
            val type = e.optJSONObject("type")?.optString("text").orEmpty()
            val who = objs(e.optJSONArray("participants")).mapNotNull { it.optJSONObject("athlete")?.optString("displayName")?.takeIf { n -> n.isNotBlank() } }
            val team = e.optJSONObject("team")?.optString("displayName").orEmpty()
            val txt = e.optString("text").ifBlank { listOf(type, who.joinToString(", "), if (team.isNotBlank()) "($team)" else "").filter { it.isNotBlank() }.joinToString(" ") }
            Ev(e.optJSONObject("clock")?.optString("displayValue").orEmpty(), type, txt, e.optBoolean("scoringPlay"))
        }.filter { it.text.isNotBlank() }.toMutableList()
        val plays = objs(o.optJSONArray("plays")).map { p ->
            val per = p.optJSONObject("period")?.optString("displayValue").orEmpty()
            val clk = p.optJSONObject("clock")?.optString("displayValue").orEmpty()
            Ev((shortPeriod(per) + " " + clk).trim(), p.optJSONObject("type")?.optString("text").orEmpty(), p.optString("text"), p.optBoolean("scoringPlay"))
        }.filter { it.text.isNotBlank() }
        // US sports: the scoring plays are the important events
        if (events.isEmpty()) events.addAll(plays.filter { it.goal })
        val comments = ArrayList<Ev>()
        objs(o.optJSONArray("commentary")).map { c -> Ev(c.optJSONObject("time")?.optString("displayValue").orEmpty(), "", c.optString("text"), false) }
            .filter { it.text.isNotBlank() }.asReversed().take(150).forEach { comments.add(it) }
        if (comments.isEmpty()) plays.asReversed().take(150).forEach { comments.add(it) }
        // Head to head: earlier games of both teams (soccer: last matchups, US sports: season series)
        val ss = objs(o.optJSONArray("seasonseries"))
        val h2h = ss.flatMap { s ->
            objs(s.optJSONArray("events")).mapNotNull { e ->
                val cs = objs(e.optJSONArray("competitors"))
                val h = cs.firstOrNull { it.optString("homeAway") == "home" } ?: return@mapNotNull null
                val a = cs.firstOrNull { it.optString("homeAway") == "away" } ?: return@mapNotNull null
                val ht = h.optJSONObject("team")
                val at = a.optJSONObject("team")
                val hs = scoreOf(h)
                val asc = scoreOf(a)
                H2H(SportData.parseDate(e.optString("date")), ht?.optString("displayName").orEmpty(), logoOf(ht), at?.optString("displayName").orEmpty(), logoOf(at),
                    if (hs.isNotBlank() && asc.isNotBlank() && e.optString("status") == "post") "$hs – $asc" else "", e.optString("competitionName"))
            }
        }.sortedByDescending { it.date }
        val h2hTitle = ss.firstOrNull()?.let { listOf(it.optString("title"), it.optString("summary")).filter { x -> x.isNotBlank() }.joinToString(" · ") }.orEmpty()
        // Form: last five games of each team
        val form = objs(o.optJSONArray("lastFiveGames")).map { f ->
            val t = f.optJSONObject("team")
            val evs = objs(f.optJSONArray("events"))
            Form(t?.optString("displayName").orEmpty(), logoOf(t),
                evs.map { e ->
                    val opp = e.optJSONObject("opponent")
                    val home = e.optString("atVs") != "@"
                    val me = t?.optString("displayName").orEmpty()
                    H2H(SportData.parseDate(e.optString("gameDate")), if (home) me else opp?.optString("displayName").orEmpty(), if (home) logoOf(t) else logoOf(opp),
                        if (home) opp?.optString("displayName").orEmpty() else me, if (home) logoOf(opp) else logoOf(t), e.optString("score"), e.optString("leagueAbbreviation").ifBlank { e.optString("competitionName") })
                }, evs.map { it.optString("gameResult") })
        }.filter { it.games.isNotEmpty() }
        val gi = o.optJSONObject("gameInfo")
        val art = o.optJSONObject("article")
        val summary = listOf(art?.optString("headline").orEmpty(), art?.optString("description").orEmpty()).filter { it.isNotBlank() }.joinToString("\n")
        return Detail(
            statMap.map { Stat(it.key, it.value[0], it.value[1]) }, home, away, events, comments,
            gi?.optJSONObject("venue")?.optString("fullName").orEmpty(), gi?.optString("attendance").orEmpty().takeIf { it != "0" }.orEmpty(),
            summary, h2hTitle, h2h, form, rosters.isNotEmpty() || g.league.let { SportData.league(it)?.path?.startsWith("soccer/") == true }
        )
    }

    private fun shortPeriod(p: String): String {
        val n = Regex("\\d+").find(p)?.value ?: return p.take(3)
        return when {
            p.contains("Quarter", true) -> "Q$n"
            p.contains("Period", true) -> "P$n"
            p.contains("Inning", true) -> (if (p.contains("Top", true)) "▲" else if (p.contains("Bottom", true)) "▼" else "") + n
            p.contains("Half", true) -> "H$n"
            else -> p.take(3)
        }
    }

    suspend fun fetch(l: SportData.League, g: SportData.Game): Detail? = withContext(Dispatchers.IO) {
        if (l.kind != SportData.KIND_TEAM || !l.espn) return@withContext null
        val key = l.path + "|" + g.id
        val now = System.currentTimeMillis()
        val hit = synchronized(cache) { cache[key] }
        if (hit != null && now - hit.first < 25_000) return@withContext hit.second
        try {
            val req = Request.Builder().url(EspnLogic.site(l.path, "summary?event=${g.id}"))
                .header("User-Agent", "IPVIO-Stream").build()
            Net.withTimeouts(8, 12).newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@withContext hit?.second
                val d = parse(r.body?.string().orEmpty(), g)
                synchronized(cache) { if (cache.size > 80) cache.clear(); cache[key] = now to d }
                d
            }
        } catch (_: Exception) {
            hit?.second
        }
    }

    /** One sentence about the game, built from the score (used if ESPN delivers no match report). */
    fun sentence(g: SportData.Game): String {
        if (g.solo) return ""
        val h = g.home.score?.toIntOrNull()
        val a = g.away.score?.toIntOrNull()
        val score = (g.home.score ?: "") + ":" + (g.away.score ?: "")
        return when {
            statusKind(g) >= 3 -> statusText(g)
            g.state == 0 -> Lang.tr("Beginn: {0}").replace("{0}", dayTime(g.start))
            h == null || a == null -> ""
            h == a -> if (g.state == 1) Lang.tr("Es steht {0} zwischen {1} und {2}.").replace("{0}", score).replace("{1}", g.home.name).replace("{2}", g.away.name)
                else Lang.tr("{0} und {1} trennen sich {2}.").replace("{0}", g.home.name).replace("{1}", g.away.name).replace("{2}", score)
            else -> {
                val lead = if (h > a) g.home.name else g.away.name
                val other = if (h > a) g.away.name else g.home.name
                val s = if (h > a) "$h:$a" else "$a:$h"
                Lang.tr(if (g.state == 1) "{0} führt {1} gegen {2}." else "{0} gewinnt {1} gegen {2}.").replace("{0}", lead).replace("{1}", s).replace("{2}", other)
            }
        }
    }
}

/** Columns that matter per sport for the player tables (in this order); otherwise the first five. */
private val PREFERRED = listOf("MIN", "PTS", "REB", "AST", "FG", "G", "A", "SOG", "+/-", "TOI", "SA", "SV", "SV%", "GA", "AB", "R", "H", "RBI", "HR", "IP", "ER", "K",
    "C/ATT", "YDS", "TD", "INT", "CAR", "REC")

private fun columns(b: SportMatch.Block): List<Int> {
    val pref = PREFERRED.mapNotNull { k -> b.labels.indexOf(k).takeIf { it >= 0 } }.distinct().take(6)
    return if (pref.isNotEmpty()) pref else b.labels.indices.take(5).toList()
}

/**
 * Page of a game (T-390): head with the teams (crests and league open their pages), then one main button that has the focus ("Watch live"), the channels,
 * the reminder, the score window and the alerts. Tabs appear only if the service delivers data for them and they fit the sport.
 */
@Composable
internal fun MatchCenterPage(g0: SportData.Game, hub: HubCtx) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    SportAlerts.init(ctx)
    val g = SportFeed.latest[g0.key] ?: g0
    val l = remember(g.league) { SportData.leagueOf(g) }
    val kind = l?.kind ?: SportData.KIND_TEAM
    var done by remember(g.key) { mutableStateOf(false) }
    var d by remember(g.key) { mutableStateOf<SportMatch.Detail?>(null) }
    // T-603: asked again when the game starts or ends while the page is open, every 30 s while it runs; only while the page is seen
    var asked by remember(g.key) { mutableStateOf<Int?>(null) }
    val onScreen = SportGamePageLogic.onScreen(hub.nav.stack.map { (it as? HubPage.Match)?.g?.key }, g.key)
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(g.key, g.state, onScreen, owner) {
        if (!onScreen) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (SportGamePageLogic.load(asked, g.state)) {
                val r = if (l != null) SportMatch.fetch(l, g) else null
                if (r != null) d = r
                done = true
                asked = g.state
                if (g.state == 1) delay(30_000)
            }
        }
    }
    // UFC: the other fights of the same card
    val card by produceState<List<SportData.Game>>(emptyList(), g.key) {
        if (kind == SportData.KIND_FIGHT && l != null) value = SportData.fetchCurrent(l).filter { it.group == g.group }.sortedByDescending { it.start }
    }
    val det = d
    val tabs = ArrayList<String>().apply {
        add("Übersicht")
        when (kind) {
            SportData.KIND_RACE, SportData.KIND_GOLF -> if (g.field.isNotEmpty()) add("Klassement")
            SportData.KIND_FIGHT -> if (card.size > 1) add("Kampfabend")
            SportData.KIND_TEAM -> if (det != null) {
                if (det.stats.isNotEmpty()) add("Statistik")
                if (det.home?.players?.isNotEmpty() == true || det.away?.players?.isNotEmpty() == true) add(if (det.soccer) "Aufstellung" else "Spieler")
                if (det.events.isNotEmpty()) add("Ereignisse")
                if (det.comments.isNotEmpty()) add("Kommentar")
                if (det.h2h.isNotEmpty() || det.form.isNotEmpty()) add("Direktvergleich")
            }
        }
    }
    var tab by remember(g.key) { mutableStateOf("Übersicht") }
    val cur = if (tab in tabs) tab else "Übersicht"
    val chans = hub.chansShown(g)
    val archive = SportArchiveMemory.hits[g.key].orEmpty()
    val main = SportStateLogic.main(g.state, hub.lineOf(g).state, archive.isNotEmpty())
    val first = remember { FocusRequester() }
    val hasMain = main != SportStateLogic.Main.NONE
    HubPageFrame(g.groupName, listOf(g.note, if (l != null && l.name != g.groupName) l.name else "").filter { it.isNotBlank() }.joinToString(" · "), { hub.nav.pop() }, first) {
        MatchHeader(
            g, 48.dp,
            onHome = if (kind == SportData.KIND_TEAM && l != null && g.home.id.isNotBlank()) ({ hub.nav.open(HubPage.Team(l, g.home)) }) else null,
            onAway = if (kind == SportData.KIND_TEAM && l != null && g.away.id.isNotBlank()) ({ hub.nav.open(HubPage.Team(l, g.away)) }) else null,
            onLeague = l?.let { { hub.nav.open(HubPage.League(it)) } }
        )
        // T-224k (T3): on touch the buttons scroll sideways instead of being cut off
        val actionScroll = androidx.compose.foundation.rememberScrollState()
        Row(
            (if (SportTouchLogic.actionRowScrolls(isTouch())) Modifier.fillMaxWidth().horizontalScroll(actionScroll) else Modifier),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (hasMain) HubMainButton(main, Modifier.focusRequester(first)) { if (main == SportStateLogic.Main.ARCHIVE) hub.playArchive(archive) else hub.watch(g) }
            // The channel that plays, and the way to another one
            if (g.state != 2 && chans.isNotEmpty()) HeroButton(SportFilterLogic.channelText(chans.map { it.title }), AIcon.Live, false, h = HUB_KEY, label = "Anderen Sender wählen", showText = true) { hub.nav.open(HubPage.Watch(g)) }
            if (canRemind(g)) HeroButton("Erinnern", AIcon.Bell, false, h = HUB_KEY, on = SportAlerts.hasReminder(g.key), label = if (SportAlerts.hasReminder(g.key)) "Erinnerung entfernen" else "Erinnern") { toggleGameReminder(ctx, g) }
            // Score in a small window in the corner while you watch something else (shown until the game ends)
            if (!g.solo && g.state != 2) {
                val on = SportAlerts.isPinned(g)
                HeroButton("Score-Overlay", AIcon.Layers, false, h = HUB_KEY, on = on, label = if (on) "Score-Overlay: An" else "Score-Overlay: Aus") { SportAlerts.togglePin(ctx, g) }
            }
            if (!g.solo && g.state != 2) AlertsButton(g, ctx)
        }
        HubTabs(tabs, cur, if (hasMain) null else first) { tab = it }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (cur) {
                "Statistik" -> statisticsItems(det?.stats.orEmpty())
                "Aufstellung", "Spieler" -> lineupItems(det, g, l, hub)
                "Ereignisse" -> timelineItems(det?.events.orEmpty())
                "Kommentar" -> timelineItems(det?.comments.orEmpty())
                "Direktvergleich" -> h2hItems(det)
                "Klassement" -> fieldItems(g)
                "Kampfabend" -> items(card.distinctBy { it.key }, key = { it.key }) { x -> HubGameRow(x, null, null, comp = false) { hub.nav.open(HubPage.Match(x)) } }
                else -> overviewItems(g, det, done, kind)
            }
        }
    }
}

/** Alerts for this game and for each favourite team in it (T-151, issue #130) behind one button; an entry switches its alerts on or off. */
@Composable
private fun AlertsButton(g: SportData.Game, ctx: android.content.Context) {
    var open by remember { mutableStateOf(false) }
    val gMuted = SportAlerts.isGameMuted(g.key)
    val teams = listOf(g.home, g.away).filter { SportFavs.has(it) }
    Box {
        HeroButton("Hinweise", if (SportAlerts.isMuted(g)) AIcon.BellOff else AIcon.Gear, false, h = HUB_KEY, label = "Hinweise") { open = true }
        if (open) OptionPopup(
            listOf(Lang.tr(if (gMuted) "Hinweise zu diesem Spiel: Aus" else "Hinweise zu diesem Spiel: An")) +
                teams.map { it.short + ": " + Lang.tr(if (SportAlerts.isTeamMuted(SportFavs.key(it))) "Hinweise: Aus" else "Hinweise: An") },
            -1, { open = false }, listOf(if (gMuted) AIcon.BellOff else AIcon.Bell) + teams.map { if (SportAlerts.isTeamMuted(SportFavs.key(it))) AIcon.BellOff else AIcon.Bell }
        ) { i ->
            open = false
            if (i == 0) SportAlerts.setGameMute(ctx, g.key, g.home.short + " – " + g.away.short, !gMuted)
            else teams[i - 1].let { t -> val key = SportFavs.key(t); SportAlerts.setTeamMute(ctx, key, t.name, !SportAlerts.isTeamMuted(key)) }
        }
    }
}

private fun LazyListScope.overviewItems(g: SportData.Game, det: SportMatch.Detail?, done: Boolean, kind: Int) {
    // T-711: the field of a running football game; T-713: with a switch of its own
    if (SportHubPrefs.showField && g.state == 1 && g.situation != null) item(key = "field") {
        HubFieldPanel(g, Modifier.fillMaxWidth())
    }
    item(key = "panels") {
        val report = @Composable { m: Modifier ->
            HubPanel(m) {
                Text("Spielbericht", color = Tok.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                val hide = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
                val text = if (hide) "" else det?.summary?.takeIf { it.isNotBlank() } ?: SportMatch.sentence(g)
                if (text.isNotBlank()) Text(raw = true, text = text, color = Tok.TextMid, fontSize = 13.5.sp, lineHeight = 17.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                val info = listOf(g.note, det?.venue?.takeIf { it.isNotBlank() } ?: g.venue, g.tv.takeIf { it.isNotBlank() }?.let { "TV: $it" } ?: "",
                    det?.attendance?.takeIf { it.isNotBlank() }?.let { Lang.tr("Zuschauer") + ": " + it } ?: "").filter { it.isNotBlank() }.distinct()
                info.forEach { Text(raw = true, text = it, color = Tok.TextLow, fontSize = 12.5.sp) }
                if (kind == SportData.KIND_TEAM && det == null) Text(if (done) "Keine Details verfügbar." else "Lade Details …", color = Tok.TextLow, fontSize = 13.sp)
            }
        }
        val key = det?.events.orEmpty().filter { e ->
            val t = e.type.lowercase()
            e.goal || t.contains("card") || t.contains("penalty")
        }.takeIf { !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state) }.orEmpty()
        val events = @Composable { m: Modifier ->
            HubPanel(m) {
                Text("Wichtige Ereignisse", color = Tok.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                key.take(7).forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubNum(e.time, Accent2, 13.sp, Modifier.width(54.dp))
                        EventMark(e.type)
                        Text(raw = true, text = e.text, color = Tok.TextMid, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (key.isEmpty()) report(Modifier.fillMaxWidth())
        else if (hubNarrow()) Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { report(Modifier.fillMaxWidth()); events(Modifier.fillMaxWidth()) }
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) { report(Modifier.weight(1f)); events(Modifier.weight(1f)) }
    }
    // Score per period (quarters, periods, innings) or sets in tennis
    if (!g.solo && (g.homeLines.isNotEmpty() || g.awayLines.isNotEmpty()) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)) {
        val n = maxOf(g.homeLines.size, g.awayLines.size)
        val tennis = kind == SportData.KIND_TENNIS
        val col = SportFilterLogic.periodColDp(n).dp
        item(key = "lh") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (tennis) "Satz" else "Abschnitt", color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                (1..n).forEach { i -> HubNum("$i", Tok.TextLow, 12.5.sp, Modifier.width(col), FontWeight.SemiBold, TextAlign.End) }
                Text(if (tennis) "Sätze" else "Gesamt", color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(78.dp))
            }
        }
        listOf(g.home to g.homeLines, g.away to g.awayLines).forEachIndexed { k, (t, ls) ->
            item(key = "l$k") {
                FRow {
                    LiveCrest(t.logo, t.abbr, 26.dp)
                    Text(raw = true, text = t.short, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Row {
                        (0 until n).forEach { i -> HubNum(ls.getOrElse(i) { "" }, hubHi(), 13.5.sp, Modifier.width(col), FontWeight.Medium, TextAlign.End) }
                        HubNum(t.score ?: "", hubMark(), 14.5.sp, Modifier.width(78.dp), align = TextAlign.End)
                    }
                }
            }
        }
    }
    if (g.solo && g.field.isNotEmpty()) {
        item(key = "top") { HubSectionTitle("Spitze") }
        fieldItems(g, 5)
    }
}

private fun LazyListScope.fieldItems(g: SportData.Game, max: Int = Int.MAX_VALUE) {
    val list = g.field.take(max)
    items(list.size) { i ->
        val e = list[i]
        FRow {
            HubNum(e.pos, hubMark(), 13.5.sp, Modifier.width(36.dp), align = TextAlign.End)
            LiveCrest(e.flag, "", 24.dp, disc = false)
            Text(raw = true, text = e.name, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (e.extra.isNotBlank()) HubNum(e.extra, hubLow(), 12.5.sp, weight = FontWeight.Medium)
            if (e.value.isNotBlank()) HubNum(e.value, hubHi(), 14.sp, Modifier.width(76.dp), align = TextAlign.End)
        }
    }
    if (g.field.isEmpty()) item { Text("Noch keine Ergebnisse", color = Tok.TextLow, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) }
}

private fun LazyListScope.lineupItems(det: SportMatch.Detail?, g: SportData.Game, l: SportData.League?, hub: HubCtx) {
    if (det == null) return
    listOf(g.home to det.home, g.away to det.away).forEachIndexed { k, (t, side) ->
        if (side == null) return@forEachIndexed
        item(key = "t$k") {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiveCrest(t.logo, t.abbr, 30.dp)
                Text(raw = true, text = t.name + (if (side.formation.isNotBlank()) "  ·  " + side.formation else ""), color = Tok.TextHi, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        side.blocks.forEachIndexed { bi, b ->
            val cols = columns(b)
            if (det.soccer) {
                val start = b.players.filter { it.starter }
                val bench = b.players.filter { !it.starter }
                if (start.isNotEmpty()) item(key = "s$k$bi") { HubGroupTitle(Lang.tr("Startelf")) }
                items(start.size) { i -> PlayerLine(start[i], emptyList(), l, hub) }
                if (bench.isNotEmpty()) item(key = "b$k$bi") { HubGroupTitle(Lang.tr("Ersatzbank")) }
                items(bench.size) { i -> PlayerLine(bench[i], emptyList(), l, hub) }
            } else {
                item(key = "h$k$bi") {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(raw = true, text = b.name.replaceFirstChar { it.uppercase() }, color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        cols.forEach { c -> HubNum(b.labels[c], Tok.TextLow, 12.5.sp, Modifier.width(56.dp), FontWeight.SemiBold, TextAlign.End) }
                    }
                }
                items(b.players.size) { i -> PlayerLine(b.players[i], cols, l, hub) }
            }
        }
    }
}

@Composable
private fun PlayerLine(p: SportMatch.Player, cols: List<Int>, l: SportData.League?, hub: HubCtx) {
    FRow(if (l != null && p.id.isNotBlank()) ({ hub.nav.open(HubPage.Player(l, p.id, p.name)) }) else null, minHeight = 36.dp) {
        HubNum(p.jersey, hubMark(), 13.sp, Modifier.width(30.dp), align = TextAlign.End)
        Text(raw = true, text = p.name, color = hubHi(), fontSize = 13.5.sp, fontWeight = if (p.starter) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (p.pos.isNotBlank()) Text(raw = true, text = p.pos, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, modifier = Modifier.width(44.dp))
        if (p.sub == "in") Text("eingewechselt", color = hubMark(), fontSize = 12.5.sp)
        if (p.sub == "out") Text("ausgewechselt", color = hubLow(), fontSize = 12.5.sp)
        if (cols.isNotEmpty()) Row { cols.forEach { c -> HubNum(p.stats.getOrElse(c) { "" }, hubHi(), 13.sp, Modifier.width(56.dp), FontWeight.Medium, TextAlign.End) } }
    }
}

private fun LazyListScope.h2hItems(det: SportMatch.Detail?) {
    if (det == null) return
    if (det.h2h.isNotEmpty()) {
        item(key = "h2ht") { HubSectionTitle(det.h2hTitle.ifBlank { Lang.tr("Direktvergleich") }, raw = true) }
        items(det.h2h.size) { i -> det.h2h[i].let { x -> ResultRow(x.date, x.home, x.homeLogo, x.away, x.awayLogo, x.score) } }
    }
    det.form.forEachIndexed { k, f ->
        item(key = "f$k") {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                LiveCrest(f.logo, "", 28.dp)
                Text(raw = true, text = Lang.tr("Form") + ": " + f.team, color = Tok.TextHi, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                f.results.forEach { r -> FormBadge(r.firstOrNull() ?: 'D', 26.dp) }
            }
        }
        items(f.games.size) { i -> f.games[i].let { x -> ResultRow(x.date, x.home, x.homeLogo, x.away, x.awayLogo, x.score) } }
    }
}
