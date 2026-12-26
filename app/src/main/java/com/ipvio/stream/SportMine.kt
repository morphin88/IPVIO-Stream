package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Favorites (T-390, T-403): the user's teams with their next game, their running and next games in two columns, the leagues with a table,
 * then players, sports and the latest results. "Find teams" and "All leagues" lead to the tabs Teams and Leagues.
 */
@Composable
internal fun HubMine(feed: SportFeed.State, hub: HubCtx, filter: HubFilter) {
    val ctx = LocalContext.current
    SportHubFavs.init(ctx)
    val sports = filter.sports
    val favTeams = SportHubFavs.teamList()
    // Leagues that matter: favorite competitions, leagues of favorite teams and sports; old favorites without league: all team leagues
    val paths = remember(favTeams.size, SportHubFavs.leagues.size, SportHubFavs.sports.size) {
        val ls = HashSet<String>()
        ls.addAll(SportHubFavs.leagues)
        favTeams.forEach { if (it.path.isNotBlank()) ls.add(it.path) else SportLeagues.enabled().filter { l -> l.kind == SportData.KIND_TEAM }.forEach { l -> ls.add(l.path) } }
        SportData.LEAGUES.filter { SportHubFavs.sports.contains(it.sport) && (it.espn || SportLeagues.on(it)) }.forEach { ls.add(it.path) }
        ls.toList().sorted()
    }
    val around by produceState<List<SportData.Game>?>(null, paths) {
        value = null
        val ls = SportData.LEAGUES.filter { it.path in paths }
        val out = ArrayList<SportData.Game>()
        // T-647: the extra sources answer with one "last and next" request instead of nine days
        val (extra, espn) = ls.partition { !it.espn }
        for (d in listOf(0, 1, -1, 2, 3, -2, 4, 5, 6)) {
            val ymd = SportData.ymd(d, General.zone())
            out.addAll(coroutineScope { espn.map { l -> async { SportData.fetch(l, ymd, if (d == 0) 40_000 else 300_000) } }.awaitAll() }.flatten())
            value = out.filter { SportHubFavs.isFavGame(it) }.distinctBy { it.key }
        }
        for (l in extra) {
            out.addAll(SportExtraSources.around(l))
            value = out.filter { SportHubFavs.isFavGame(it) }.distinctBy { it.key }
        }
        value = out.filter { SportHubFavs.isFavGame(it) }.distinctBy { it.key }
    }
    val everything = (around.orEmpty() + feed.games.filter { SportHubFavs.isFavGame(it) }).associateBy { it.key }.values.map { SportFeed.latest[it.key] ?: it }
    filter.Counts(SportFilterLogic.counts(everything, false, { SportData.sportOf(it) }, { true }))
    val all = SportFilterLogic.filter(everything, sports, false, { SportData.sportOf(it) }, { true })
    val liveNow = all.filter { it.state == 1 }.sortedBy { it.start }
    val next = all.filter { canRemind(it) }.sortedBy { it.start }.take(30)
    val results = all.filter { it.state == 2 }.sortedByDescending { it.start }.take(20)
    val teamsShown = favTeams.filter { f -> SportFilterLogic.matchesSport(sports, SportData.LEAGUES.firstOrNull { it.path == f.path }?.sport) }
    // T-321g: the page padding sits on the items (not in the list), so a card at the edge is not cut
    val pad = Modifier.padding(horizontal = DS.PageX)
    val nowSec = System.currentTimeMillis() / 1000
    val zone = General.zone()
    fun day(g: SportData.Game): String? = if (SportLogic.startsIn(1, g.start, nowSec, zone)) null else dayNumLabel(g.start)
    val favLeagues = SportFilterLogic.yourLeagues(SportHubFavs.leagues.filter { p -> SportData.LEAGUES.any { it.path == p } }, SportData.POPULAR.mapNotNull { n -> SportData.league(n)?.path })
        .mapNotNull { p -> SportData.LEAGUES.firstOrNull { it.path == p } }.filter { SportFilterLogic.matchesSport(sports, it.sport) }
    val per = hubColumns()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)) {
        item(key = "th") { HubHead("Meine Teams", pad, count = favTeams.size.takeIf { it > 0 }, top = 2.dp, action = "Teams suchen") { hub.go(SportHubLogic.Tab.TEAMS) } }
        if (favTeams.isEmpty()) item(key = "noteams") {
            Box(pad) { HubEmpty(AIcon.StarOutline, "Noch keine Teams gemerkt", "Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.", "Teams auswählen") { hub.go(SportHubLogic.Tab.TEAMS) } }
        } else item(key = "teams") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 3.dp)) {
                items(teamsShown, key = { it.key }) { f ->
                    FavTeamCard(f, liveNow.firstOrNull { favInGame(f, it) }, next.firstOrNull { favInGame(f, it) }, Modifier.width(174.dp)) {
                        val l = SportData.LEAGUES.firstOrNull { it.path == f.path }
                        if (l != null && f.id.isNotBlank()) hub.nav.open(HubPage.Team(l, f.team()))
                    }
                }
                if (teamsShown.isEmpty()) item(key = "nohit") { Text("Keine Teams für diese Sportart", color = Tok.TextLow, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp)) }
                item(key = "add") { HubAddTile(FAV_CARD, Modifier.width(80.dp)) { hub.go(SportHubLogic.Tab.TEAMS) } }
            }
        }
        if (liveNow.isNotEmpty()) {
            item(key = "lt") { HubHead("Läuft jetzt", pad, count = liveNow.size) }
            hubCells(liveNow, per, { "l" + it.key }, pad) { g, mod -> GameCell(g, hub, mod) }
        }
        if (!SportHubFavs.isEmpty()) {
            item(key = "nt") { HubHead("Nächste Spiele deiner Teams und Ligen", pad) }
            if (around == null && next.isEmpty()) item(key = "nl") { Box(pad) { HubLoading("Lade Spiele …") } }
            else if (next.isEmpty()) item(key = "ne") { Text("In den nächsten Tagen keine Spiele deiner Favoriten.", color = Tok.TextLow, fontSize = 13.sp, modifier = pad) }
            hubCells(next.take(8), per, { "n" + it.key }, pad) { g, mod -> GameCell(g, hub, mod, day = day(g)) }
        }
        if (favLeagues.isNotEmpty()) item(key = "leagues") { MyLeagues(favLeagues.take(8), SportHubFavs.leagues.isNotEmpty(), feed, hub, pad) }
        val players = SportHubFavs.players.toList()
        if (players.isNotEmpty()) item(key = "players") {
            Column(pad) {
                HubHead("Spieler", count = players.size)
                HubGrid(players, 8) { p, m ->
                    HubTile(p.name, p.photo, p.name.take(2), true, 30.dp, 66.dp, m) { SportData.LEAGUES.firstOrNull { it.path == p.path }?.let { l -> hub.nav.open(HubPage.Player(l, p.id, p.name)) } }
                }
            }
        }
        item(key = "sports") {
            Column(pad) {
                HubHead("Sportarten", size = 15.sp)
                Chips(SportData.SPORTS) { s -> HubChip(s.label, null, SportHubFavs.sports.contains(s.key), aicon = if (SportHubFavs.sports.contains(s.key)) AIcon.Star else AIcon.StarOutline, translate = true) { SportHubFavs.toggleSport(ctx, s.key) } }
                Text("OK auf eine Sportart merkt sie oder entfernt sie wieder.", color = Tok.TextLow, fontSize = 12.5.sp, modifier = Modifier.padding(top = 7.dp))
            }
        }
        if (results.isNotEmpty()) {
            item(key = "rt") { HubHead("Letzte Ergebnisse", pad) }
            hubCells(results, per, { "r" + it.key }, pad) { g, mod -> GameCell(g, hub, mod, day = day(g)) }
        }
    }
}

/** Height of a team card and of the "Add" tile beside it. */
private val FAV_CARD = 100.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Chips(items: List<T>, chip: @Composable (T) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { items.forEach { chip(it) } }

/** The user's leagues as tiles, beside them the top of the table of the chosen one. Without favourites the popular leagues. */
@Composable
private fun MyLeagues(leagues: List<SportData.League>, own: Boolean, feed: SportFeed.State, hub: HubCtx, pad: Modifier) {
    val counts = SportFilterLogic.leagueCounts(current(feed.games), { it.league }, { it.state })
    val tiles = @Composable { m: Modifier ->
        Column(m) {
            HubGrid(leagues, 2) { l, mod ->
                val c = counts[l.name]
                val line = if (c == null) "" else Lang.tr("{0} live · {1} heute").replace("{0}", c.live.toString()).replace("{1}", c.total.toString())
                HubLeagueTile(l, line, (c?.live ?: 0) > 0, SportHubFavs.leagues.contains(l.path), mod) { hub.nav.open(HubPage.League(l)) }
            }
        }
    }
    Column(pad) {
        HubHead(if (own) "Meine Ligen" else "Beliebte Ligen", action = "Alle Ligen") { hub.go(SportHubLogic.Tab.LEAGUES) }
        if (hubNarrow()) { tiles(Modifier.fillMaxWidth()); LeagueTable(leagues, 5, hub, Modifier.fillMaxWidth()) }
        else Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { tiles(Modifier.weight(1f)); LeagueTable(leagues, 5, hub, Modifier.weight(1f)) }
    }
}

/** Table of one of [leagues] with the choice of the league in its head; [max] rows, then a link to the whole table. */
@Composable
private fun LeagueTable(leagues: List<SportData.League>, max: Int, hub: HubCtx, modifier: Modifier) {
    var chosen by remember { mutableStateOf<String?>(null) }
    val path = SportFilterLogic.chosenLeague(leagues.map { it.path }, chosen)
    val l = leagues.firstOrNull { it.path == path } ?: return
    val groups by produceState<List<SportStandings.Group>?>(null, path) { value = null; value = SportStandings.fetch(l) }
    val grp = groups.orEmpty().firstOrNull()
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tabelle", color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            HubDropdown("", l.name, leagues.map { it.name }, leagues.indexOf(l), active = false, height = 28.dp) { chosen = leagues[it].path }
        }
        when {
            groups == null -> HubLoading()
            grp == null -> Text("Keine Tabelle verfügbar.", color = Tok.TextLow, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            else -> {
                val open: ((SportData.Team) -> Unit)? = if (l.kind == SportData.KIND_TEAM) ({ t: SportData.Team -> hub.nav.open(HubPage.Team(l, t)) }) else null
                HubStandingsHead(grp)
                grp.rows.take(max).forEachIndexed { i, r -> HubStandingsRow(r, i, grp.cols.size, false, open) }
                if (grp.rows.size > max || groups.orEmpty().size > 1) HubMore("Ganze Tabelle") { hub.nav.open(HubPage.League(l, "Tabelle")) }
            }
        }
    }
}

/** T-262f: does the favourite team [f] play in [g]? (id when both are known, else the name) */
private fun favInGame(f: SportHubFavs.TeamFav, g: SportData.Game): Boolean =
    !g.solo && (SportFilterLogic.sameTeam(f.id, f.name, g.home.id, g.home.name) || SportFilterLogic.sameTeam(f.id, f.name, g.away.id, g.away.name))

/** The side of [g] that is the favourite team [f] (home first), or null when it does not play. */
private fun ownSide(f: SportHubFavs.TeamFav, g: SportData.Game): Pair<SportData.Team, SportData.Team>? = when {
    g.solo -> null
    SportFilterLogic.sameTeam(f.id, f.name, g.home.id, g.home.name) -> g.home to g.away
    SportFilterLogic.sameTeam(f.id, f.name, g.away.id, g.away.name) -> g.away to g.home
    else -> null
}

/**
 * Card of a favourite team (T-262f): crest and name, position, form of the last five games, then the running game with its score or the next one. The
 * details come from the data of the team page (cached per session, [SportTeamData.fetch]); until they are there the card shows the league only.
 */
@Composable
private fun FavTeamCard(f: SportHubFavs.TeamFav, live: SportData.Game?, next: SportData.Game?, modifier: Modifier, onClick: () -> Unit) {
    val l = remember(f.path) { SportData.LEAGUES.firstOrNull { it.path == f.path } }
    val det by produceState<SportTeamData.Detail?>(null, f.key) { value = if (l != null && f.id.isNotBlank()) SportTeamData.fetch(l, f.team()) else null }
    val form = SportFilterLogic.formStrip(det?.last.orEmpty().sortedByDescending { it.start }.map { g -> SportFilterLogic.teamResult(f.id, g.home.id, g.away.id, g.home.score, g.away.score) })
    val upcoming = next ?: det?.next?.firstOrNull { canRemind(it) }
    HubCardFrame(modifier, FAV_CARD, onClick, padH = 9.dp, padV = 6.dp, gap = 4.dp, exact = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveCrest(f.logo, f.short, 30.dp)
            Column {
                Text(raw = true, text = f.short.ifBlank { f.name }, color = hubHi(), fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(raw = true, text = det?.standing?.takeIf { it.isNotBlank() } ?: l?.name.orEmpty(), color = hubLow(), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // T-262f (D5): the form shows results, so it is left out while "Hide results" is on
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.height(18.dp)) { if (!SportHubPrefs.hideResults) form.forEach { FormBadge(it, 18.dp) } }
        val side = live?.let { ownSide(f, it) }
        if (live != null && side != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveMark(statusText(live))
            HubNum((side.first.score ?: "–") + " : " + (side.second.score ?: "–"), hubHi(), 14.sp)
            Text(raw = true, text = side.second.short, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        } else if (upcoming != null) {
            val other = ownSide(f, upcoming)?.second?.short ?: upcoming.groupName
            val today = SportLogic.startsIn(1, upcoming.start, System.currentTimeMillis() / 1000, General.zone())
            Text(raw = true, text = SportFilterLogic.favWhen(today, Lang.tr("Heute"), weekdayShort(upcoming.start), hhmm(upcoming.start), false) + " · " + other, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, style = TNUM)
        }
    }
}

/**
 * All leagues (T-262e, opened from My teams & leagues): left the top leagues of the chosen sport as tiles and the other competitions as chips,
 * right the table with a league choice. OK on a tile or chip opens the league, OK on a table row the team.
 */
@Composable
internal fun HubLeagues(hub: HubCtx, filter: HubFilter) {
    val isFav = { l: SportData.League -> SportHubFavs.leagues.contains(l.path) }
    filter.Counts(SportFilterLogic.counts(SportData.LEAGUES, filter.favOnly, { it.sport }, isFav))
    val shown = SportFilterLogic.filter(SportData.LEAGUES, filter.sports, filter.favOnly, { it.sport }, isFav)
    val (top, other) = SportFilterLogic.splitLeagues(shown, { it.name }, SportData.POPULAR)
    val ordered = top + other
    var chosen by remember { mutableStateOf<String?>(null) }
    val curPath = SportFilterLogic.chosenLeague(ordered.map { it.path }, chosen)
    val cur = ordered.firstOrNull { it.path == curPath }
    var retry by remember { mutableIntStateOf(0) }
    val groups by produceState<List<SportStandings.Group>?>(null, curPath, retry) {
        value = null
        if (cur != null) value = SportStandings.fetch(cur)
    }
    val narrow = hubNarrow()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = DS.PageX), verticalAlignment = Alignment.CenterVertically) {
            HubHead("Alle Ligen", Modifier.weight(1f), count = ordered.size, top = 2.dp)
            if (cur != null && !narrow) HubDropdown("Tabelle", cur.name, ordered.map { it.name }, ordered.indexOf(cur), active = false, height = 28.dp) { chosen = ordered[it].path }
        }
        if (ordered.isEmpty()) {
            Box(Modifier.padding(horizontal = DS.PageX)) { HubEmpty(AIcon.Info, "Keine Treffer", "Den Filter findest du oben rechts.", "Filter zurücksetzen") { filter.reset(); hub.stay(SportHubLogic.Tab.LEAGUES) } }
            return@Column
        }
        Row(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = DS.PageX, end = if (narrow) DS.PageX else 12.dp, top = 6.dp, bottom = 20.dp)) {
                if (top.isNotEmpty()) item(key = "tg") {
                    HubGrid(top) { l, m -> HubTile(l.name, SportData.leagueLogos[l.path], SportFilterLogic.leagueAbbr(l.name), isFav(l), 28.dp, 68.dp, m) { hub.nav.open(HubPage.League(l)) } }
                }
                if (other.isNotEmpty()) {
                    item(key = "ot") { HubHead("Weitere Wettbewerbe", top = if (top.isNotEmpty()) 6.dp else 0.dp, size = 14.sp) }
                    item(key = "oc") { Chips(other) { l -> HubChip(l.name, null, isFav(l), aicon = if (isFav(l)) AIcon.Star else null) { hub.nav.open(HubPage.League(l)) } } }
                }
            }
            if (!narrow) LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, end = DS.PageX, top = 2.dp, bottom = 20.dp)) {
                val onTeam: ((SportData.Team) -> Unit)? = if (cur?.kind == SportData.KIND_TEAM) ({ t: SportData.Team -> hub.nav.open(HubPage.Team(cur, t)) }) else null
                when {
                    groups == null -> item(key = "load") { HubLoading() }
                    groups.orEmpty().isEmpty() -> item(key = "err") { HubEmpty(AIcon.Info, "Keine Tabelle verfügbar.", "Die Daten konnten nicht geladen werden. Bitte versuche es erneut.", "Erneut versuchen") { retry++; hub.stay(SportHubLogic.Tab.LEAGUES) } }
                    else -> groups.orEmpty().let { gs -> gs.forEach { hubStandingsItems(it, gs.size, onTeam) } }
                }
            }
        }
    }
}

/**
 * Find teams (T-262e, opened from My teams & leagues): search field with the choice of the league, below the teams of the league as tiles,
 * favourites first. OK on a tile opens the team, where it can be followed.
 */
@Composable
internal fun HubTeams(hub: HubCtx, filter: HubFilter, onSettings: () -> Unit) {
    val all = SportLeagues.enabled().filter { it.kind == SportData.KIND_TEAM }
    // The numbers of the filter are the leagues per sport here (the games of a sport do not apply to teams)
    filter.Counts(SportFilterLogic.counts(all, false, { it.sport }, { false }))
    val leagues = SportFilterLogic.filter(all, filter.sports, false, { it.sport }, { false })
    var sel by remember(filter.sports) { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val curPath = SportFilterLogic.chosenLeague(leagues.map { it.path }, sel)
    val cur = leagues.firstOrNull { it.path == curPath }
    var retry by remember { mutableIntStateOf(0) }
    val groups by produceState<List<SportStandings.Group>?>(null, curPath, retry) {
        value = null
        if (cur != null) value = SportStandings.fetch(cur)
    }
    val teams = groups?.flatMap { it.rows.map { r -> r.team } }?.distinctBy { it.id + it.name }
        ?.let { l -> SportFilterLogic.teamsView(l.filter { !filter.favOnly || SportFavs.has(it) }, query, { it.name }, { it.abbr }, { SportFavs.has(it) }) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = DS.PageX, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (cur != null) Box(Modifier.weight(1f)) {
                Field(
                    query, { query = it }, "Team suchen …", modifier = Modifier.fillMaxWidth(), height = touchHeight(32.dp), textSize = 13.sp, padStart = 10.dp,
                    leading = { AppIcon(AIcon.Search, Tok.TextLow, size = 15.dp) }, phone = PhoneKeyboardLogic.Mode.SHARED
                )
            }
            if (cur != null) HubDropdown("Liga", cur.name, leagues.map { it.name }, leagues.indexOf(cur), active = false, height = 32.dp) { sel = leagues[it].path }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = DS.PageX, end = DS.PageX, top = 6.dp, bottom = 20.dp)) {
            when {
                cur == null -> item(key = "none") { HubEmpty(AIcon.Info, "Keine Liga aktiv.", "Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.", "Wettbewerbe auswählen") { onSettings() } }
                teams == null -> item(key = "load") { HubLoading("Lade Teams …") }
                teams.isEmpty() && groups.orEmpty().isEmpty() -> item(key = "err") { HubEmpty(AIcon.Warning, "Keine Teams gefunden.", "Die Daten konnten nicht geladen werden. Bitte versuche es erneut.", "Erneut versuchen") { retry++; hub.stay(SportHubLogic.Tab.TEAMS) } }
                teams.isEmpty() -> item(key = "nohit") { HubEmpty(AIcon.Info, "Keine Treffer", if (query.isNotBlank()) "In dieser Liga heißt kein Team so. Wähle oben eine andere Liga." else "Den Filter findest du oben rechts.") }
                else -> item(key = "grid") {
                    HubGrid(teams, 8) { t, m -> HubTile(t.name, t.logo, t.abbr, SportFavs.has(t), 30.dp, 68.dp, m) { hub.nav.open(HubPage.Team(cur, t)) } }
                }
            }
        }
    }
}
