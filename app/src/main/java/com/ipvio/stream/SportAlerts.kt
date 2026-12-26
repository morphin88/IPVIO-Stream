package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope

/**
 * Sports notifications (1.2): a small popup when one of your favorite teams is about to play, kicks off or scores –
 * even while you watch something else. Only while the app runs; queries only if teams are remembered and the switch is on.
 * The delay holds notifications back in case you watch the game itself with a delay (IPTV often lags 20–60 s).
 */
object SportAlerts {
    /** [game] = the game of a kick-off or score alert; OK then jumps to a channel that shows it (T-049a). */
    class Alert(val title: String, val text: String, val game: SportData.Game? = null)

    /** Live channels of the playlist, set by the app scaffold (for [jumpTarget]). */
    @Volatile var liveChannels: List<Item> = emptyList()
        set(v) { field = v; SportWatch.listChanged(v) }

    /** The channel that shows the game of the alert on screen, or null (no game, switched off, no matching channel). */
    fun jumpTarget(a: Alert?): Item? {
        val g = a?.game ?: return null
        if (!SportHubPrefs.jumpOnAlert) return null
        return SportWatch.channels(g, liveChannels).firstOrNull()
    }

    /** OK pressed while an alert is on screen: open the channel. true = the key was used. */
    fun jump(): Boolean {
        val a = current ?: return false
        val ch = jumpTarget(a) ?: return false
        current = null
        AppNav.openChannel = ch.id
        return true
    }

    var current by mutableStateOf<Alert?>(null)
    var enabled by mutableStateOf(true)
    var delaySec by mutableIntStateOf(30)
    val DELAYS = listOf(0, 30, 60, 90, 120)
    // Mini score (window in the corner while one of your teams plays live)
    var miniOn by mutableStateOf(false)
    /** 0 = top left, 1 = top right, 2 = bottom left, 3 = bottom right */
    var miniPos by mutableIntStateOf(3)
    /** 0 = small, 1 = normal, 2 = large */
    var miniSize by mutableIntStateOf(1)
    var miniNames by mutableStateOf(true)
    var miniTime by mutableStateOf(true)
    /** 0 = below each other, 1 = side by side, 2 = spread over the corners (starting at the chosen corner) */
    var miniLayout by mutableIntStateOf(0)
    val LAYOUT_NAMES = listOf("Untereinander", "Nebeneinander", "In den Ecken verteilt")
    /** At most this many games are shown at once (the oldest picked game is dropped when a new one is picked). */
    const val MAX_GAMES = 4
    /** Games picked by hand in the Match Center (key "league|id"): shown in the mini window like your teams' games, until they end. */
    val pinned = androidx.compose.runtime.mutableStateListOf<String>()
    fun isPinned(g: SportData.Game) = g.key in pinned
    fun togglePin(c: Context, g: SportData.Game) {
        init(c)
        if (!pinned.remove(g.key)) {
            pinned.add(g.key)
            while (pinned.size > MAX_GAMES) pinned.removeAt(0)
            if (!miniOn) setMini(c, on = true)
        }
        savePins(c)
    }
    fun clearPins(c: Context) { pinned.clear(); savePins(c) }
    private fun savePins(c: Context) { prefs(c).edit().putString("pinned", pinned.joinToString("\n")).apply() }

    /** Games whose alerts are switched off (key "league|id" -> label). T-151. */
    val mutedGames = androidx.compose.runtime.mutableStateMapOf<String, String>()
    /** Teams whose alerts are switched off (team key -> team name). T-151. */
    val mutedTeams = androidx.compose.runtime.mutableStateMapOf<String, String>()
    /** True when the alerts for this game are switched off, for the game itself or for one of its teams. */
    fun isMuted(g: SportData.Game) = SportAlertMuteLogic.isMuted(g.key, SportFavs.key(g.home), SportFavs.key(g.away), mutedGames.keys, mutedTeams.keys)
    fun isGameMuted(key: String) = key in mutedGames
    fun isTeamMuted(key: String) = key in mutedTeams
    /** Switches the alerts of one game on or off. Stored in the same preference file as the other alert settings. */
    fun setGameMute(c: Context, key: String, label: String, muted: Boolean) {
        init(c)
        if (muted) mutedGames[key] = label.replace('\t', ' ').replace('\n', ' ') else mutedGames.remove(key)
        prefs(c).edit().putString("mutedGames", SportAlertMuteLogic.encode(mutedGames.toMap())).apply()
    }
    /** Switches the alerts of one team on or off. Blank team names are ignored. */
    fun setTeamMute(c: Context, key: String, name: String, muted: Boolean) {
        init(c)
        if (key.isBlank()) return
        if (muted) mutedTeams[key] = name.replace('\t', ' ').replace('\n', ' ') else mutedTeams.remove(key)
        prefs(c).edit().putString("mutedTeams", SportAlertMuteLogic.encode(mutedTeams.toMap())).apply()
    }

    /**
     * T-262f (D5): reminders for single games and broadcasts ("Remind me", Menu key). Stored as the new key `reminders` of the alert file,
     * see [SportReminderLogic]. A reminder shows as an alert about ten minutes before the start, also when the other alerts are off.
     */
    val reminders = androidx.compose.runtime.mutableStateMapOf<String, SportReminderLogic.Reminder>()
    /** T-262h: "Reminder for games you marked" switch (new key `remindersOn` of the alert file, on by default, see [SportQuickLogic]). */
    var remindersOn by mutableStateOf(true)
    fun setRemindersOn(c: Context, v: Boolean) { init(c); remindersOn = v; prefs(c).edit().putBoolean("remindersOn", v).apply() }
    fun hasReminder(key: String): Boolean = reminders.containsKey(key)
    private fun saveReminders(c: Context) { prefs(c).edit().putString("reminders", SportReminderLogic.encode(reminders.values)).apply() }
    /** Sets or removes the reminder of [key]; true = it is set now. */
    fun toggleReminder(c: Context, key: String, start: Long, label: String): Boolean {
        init(c)
        val list = SportReminderLogic.toggle(reminders.values.toList(), SportReminderLogic.Reminder(key, start, label))
        reminders.clear(); list.forEach { reminders[it.key] = it }
        saveReminders(c)
        return reminders.containsKey(key)
    }

    /** Running games of your teams (for the mini window). */
    var live by mutableStateOf<List<SportData.Game>>(emptyList())
    /** When setting up, the window shows an example even if nothing is running. */
    var preview by mutableStateOf(false)
    val POS_NAMES = listOf("Oben links", "Oben rechts", "Unten links", "Unten rechts")
    val SIZE_NAMES = listOf("Klein", "Normal", "Groß")
    private var inited = false
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_sportalerts")

    fun init(c: Context) {
        if (inited) return
        inited = true
        SportHubPrefs.init(c)
        SportFix.init(c)   // T-593: the channels chosen by hand count for an alert and the phone too, not only after a visit of the hub
        enabled = prefs(c).getBoolean("on", true)
        delaySec = prefs(c).getInt("delay", 30).takeIf { it in DELAYS } ?: 30
        miniOn = prefs(c).getBoolean("mini", false)
        miniPos = prefs(c).getInt("mpos", 3).coerceIn(0, 3)
        miniSize = prefs(c).getInt("msize", 1).coerceIn(0, 2)
        miniNames = prefs(c).getBoolean("mnames", true)
        miniTime = prefs(c).getBoolean("mtime", true)
        miniLayout = prefs(c).getInt("mlayout", 0).coerceIn(0, 2)
        pinned.clear(); pinned.addAll((prefs(c).getString("pinned", "") ?: "").split("\n").filter { it.isNotBlank() })
        mutedGames.clear(); mutedGames.putAll(SportAlertMuteLogic.decode(prefs(c).getString("mutedGames", "") ?: ""))
        mutedTeams.clear(); mutedTeams.putAll(SportAlertMuteLogic.decode(prefs(c).getString("mutedTeams", "") ?: ""))
        remindersOn = SportQuickLogic.remindersOn(if (prefs(c).contains("remindersOn")) prefs(c).getBoolean("remindersOn", true) else null)
        reminders.clear(); SportReminderLogic.decode(prefs(c).getString("reminders", "")).forEach { reminders[it.key] = it }
    }

    fun setMini(c: Context, on: Boolean = miniOn, pos: Int = miniPos, size: Int = miniSize, names: Boolean = miniNames, time: Boolean = miniTime, layout: Int = miniLayout) {
        miniOn = on; miniPos = pos.coerceIn(0, 3); miniSize = size.coerceIn(0, 2); miniNames = names; miniTime = time; miniLayout = layout.coerceIn(0, 2)
        prefs(c).edit().putInt("mlayout", miniLayout).putBoolean("mini", miniOn).putInt("mpos", miniPos).putInt("msize", miniSize).putBoolean("mnames", miniNames).putBoolean("mtime", miniTime).apply()
    }

    fun setEnabled(c: Context, v: Boolean) { enabled = v; prefs(c).edit().putBoolean("on", v).apply() }

    /** S14-04: "Reset all settings": switches, delay and mini window. Pinned games, mutes and reminders stay. */
    fun resetSettings(c: Context) {
        init(c)
        setEnabled(c, true)
        setRemindersOn(c, true)
        delaySec = 30
        prefs(c).edit().remove("delay").apply()
        setMini(c, on = false, pos = 3, size = 1, names = true, time = true, layout = 0)
    }
    fun cycleDelay(c: Context) {
        delaySec = DELAYS[(DELAYS.indexOf(delaySec) + 1) % DELAYS.size]
        prefs(c).edit().putInt("delay", delaySec).apply()
    }

    private class Snap(val state: Int, val h: Int?, val a: Int?)

    /** Runs for the whole app session (started from the app scaffold). */
    suspend fun run(c: Context) {
        init(c)
        SportFavs.init(c)
        SportLeagues.init(c)     // T-618: a switched-off league is not asked
        SportHubFavs.init(c)     // T-618: except the league of a favorite team
        val last = HashMap<String, Snap>()
        val soonDone = HashSet<String>()
        val plan = SportAlertPlanLogic.Planner<SportData.League>()   // T-513
        val days = SportAlertDayLogic.Memory<SportData.League>()   // T-593
        coroutineScope {
            // T-593: kick-offs show one after the other here, so several of them do not hold up the next round and the reminders
            val kickOffs = Channel<Alert>(Channel.UNLIMITED)
            launch { for (a in kickOffs) post(a, 0) }
            while (true) {
                // T-262f: reminders of single games and broadcasts, independent of the team alerts below
                val nowR = System.currentTimeMillis() / 1000
                val dueR = SportReminderLogic.dueIf(remindersOn, reminders.values, nowR)
                val gone = dueR + SportReminderLogic.stale(reminders.values, nowR)
                if (gone.isNotEmpty()) {
                    gone.forEach { reminders.remove(it.key) }
                    saveReminders(c)
                    dueR.forEachIndexed { i, r -> launch { post(Alert(Lang.tr("Erinnerung"), r.label + "  ·  " + hhmm(r.start), SportFeed.latest[r.key]), i * 10) } }
                }
                // T-618: nothing is asked while "Live results" is off
                if (SportAlertLeagueLogic.asks(General.sportLive, enabled || miniOn, SportFavs.keys.isNotEmpty(), pinned.isNotEmpty())) {
                    val ymd = SportData.ymd(0, General.zone())
                    val yesterday = SportData.ymd(-1, General.zone())
                    val favOn = SportFavs.keys.isNotEmpty()
                    // T-618: switched-on leagues, the own leagues of your teams and the leagues of the games picked by hand
                    val homes = SportHubFavs.teamList().map { it.path }.toSet()
                    val leagues = SportAlertLeagueLogic.leagues(SportData.LEAGUES.filter { it.kind == SportData.KIND_TEAM }, favOn,
                        // T-647: the extra sources have a small limit: only a favorite team's own league and picked games
                        { it.espn && SportLeagues.on(it) }, { it.path in homes }, pinned.mapNotNull { SportData.league(it.substringBefore('|')) })
                    // T-513: not every league in every round, see SportAlertPlanLogic
                    val stamp = ymd + "|" + SportFavs.keys.joinToString("|") + "|" + pinned.joinToString("|") + "|" + leagues.joinToString("|") { it.name }
                    val games = plan.next(leagues, stamp, System.currentTimeMillis()).flatMap { l ->
                        val picked = pinned.filter { it.substringBefore('|') == l.name }
                        var allOk = true
                        suspend fun ask(day: String): List<SportData.Game> {
                            val on = SportLeagues.on(l)
                            val found = SportData.fetch(l, day).filter {
                                it.key in pinned || (favOn && SportFavs.isFavGame(it) && SportAlertLeagueLogic.favCounts(on, l.path,
                                    SportHubFavs.teams[SportFavs.key(it.home)]?.path, SportHubFavs.teams[SportFavs.key(it.away)]?.path))
                            }
                            val ok = SportData.state(l).let { it.okAt >= it.failedAt }
                            days.note(l, day, ymd, yesterday, found.map { SportAlertDayLogic.Seen(it.key, it.state, it.start) }, picked, ok, System.currentTimeMillis() / 1000)
                            allOk = allOk && ok
                            return found
                        }
                        // T-593: a game that runs past midnight stays on yesterday's list
                        var mine = ask(ymd)
                        if (days.asksYesterday(l, ymd, yesterday, picked, mine.map { it.key }, allOk)) mine = (mine + ask(yesterday)).distinctBy { it.key }
                        plan.note(l, mine.map { SportAlertPlanLogic.Watched(it.state, it.start) }, ok = allOk)
                        mine
                    }.distinctBy { it.key }
                    val now = System.currentTimeMillis() / 1000
                    // Picked games first in the window; a finished picked game is removed again
                    live = games.filter { it.state == 1 }.sortedBy { if (it.key in pinned) 0 else 1 }
                    val over = games.filter { it.state == 2 && it.key in pinned }.map { it.key }
                    if (over.isNotEmpty()) { pinned.removeAll(over.toSet()); savePins(c) }
                    for (g in games) {
                        val id = g.league + "|" + g.id
                        val h = g.home.score?.toIntOrNull()
                        val a = g.away.score?.toIntOrNull()
                        val prev = last[id]
                        last[id] = Snap(g.state, h, a)
                        val line = g.home.short + " " + (h ?: 0) + " : " + (a ?: 0) + " " + g.away.short
                        if (!enabled || isMuted(g)) continue
                        if (g.state == 0 && g.start - now in 0..600 && soonDone.add(id)) {
                            kickOffs.trySend(Alert(Lang.tr("Dein Team spielt gleich"), g.home.short + " – " + g.away.short + "  ·  " + hhmm(g.start)))
                        }
                        if (prev == null) continue
                        // T-647: TheSportsDB often jumps from "not started" to the result (no live data on the free key)
                        if (g.state == 2 && prev.state == 0 && statusKind(g) == 2 && SportData.leagueOf(g)?.source == SportSourceLogic.SPORTSDB && h != null && a != null) {
                            launch { post(Alert(Lang.tr("Endstand"), line, g), delaySec) }
                            continue
                        }
                        if (prev.state == 0 && g.state == 1) {
                            kickOffs.trySend(Alert(Lang.tr("Dein Team spielt jetzt"), g.home.short + " – " + g.away.short + "  ·  " + g.league, g))
                        } else if (g.state == 1 && prev.state == 1 && (prev.h != h || prev.a != a)) {
                            launch { post(Alert(Lang.tr("Punkte!"), line, g), delaySec) }
                        }
                    }
                } else { last.clear(); live = emptyList(); plan.reset(); days.reset() }
                delay(if (live.isNotEmpty()) 30_000L else 60_000L)
            }
        }
    }

    private suspend fun post(a: Alert, delaySec: Int) {
        if (delaySec > 0) delay(delaySec * 1000L)
        current = a
        delay(9_000L)
        if (current === a) current = null
    }
}

/** Popup (top right) and mini score (freely selectable corner) above everything; they take no focus. */
@Composable
fun SportAlertHost() {
    val a = SportAlerts.current
    // T-116 (DESIGN.md 4.4), T-390: solid card at the bottom, centred, like a toast; readable on every picture
    if (a != null) Box(Modifier.fillMaxSize().padding(bottom = 48.dp), contentAlignment = Alignment.BottomCenter) {
        // T-224k (T1): on touch a tap on the card jumps to the game (no focus involved); TV keeps OK only
        val touch = isTouch()
        val canJump = androidx.compose.runtime.remember(a, SportWatch.version, SportWatch.sportReady, SportWatch.matchTick) { SportAlerts.jumpTarget(a) } != null
        Column(
            Modifier.widthIn(max = 640.dp).clip(RoundedCornerShape(DS.RadiusCapsule)).background(KeyWell)
                .border(DS.Line, DS.GlassLine, RoundedCornerShape(DS.RadiusCapsule))
                .then(
                    if (SportTouchLogic.alertTapJumps(touch, canJump)) Modifier.pointerInput(a) { detectTapGestures { SportAlerts.jump() } }
                    else Modifier
                )
                .padding(horizontal = 32.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(a.title, color = Accent2, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(raw = true, text = a.text, color = Color.White, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, style = TNUM)
            // T-049a: OK jumps to the game when a channel for it is known
            if (canJump) {
                Text(SportTouchLogic.alertHint(touch), color = Tok.TextMid, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    val games = SportAlerts.live
    if (SportAlerts.miniOn && (games.isNotEmpty() || SportAlerts.preview)) {
        val k = when (SportAlerts.miniSize) { 0 -> 0.8f; 2 -> 1.25f; else -> 1f }
        fun corner(c: Int) = when (c and 3) { 0 -> Alignment.TopStart; 1 -> Alignment.TopEnd; 2 -> Alignment.BottomStart; else -> Alignment.BottomEnd }
        val shown = games.take(SportAlerts.MAX_GAMES)
        @Composable
        fun card(content: @Composable () -> Unit) = Box(
            Modifier.clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).border(DS.Line, DS.GlassLine, RoundedCornerShape(DS.RadiusKey))
                .padding(horizontal = (22 * k).dp, vertical = (10 * k).dp)
        ) { content() }
        if (SportAlerts.miniLayout == 2 && shown.size > 1) {
            // Spread over the screen: each game in its own corner (the picture edge in the middle stays free)
            shown.forEachIndexed { i, g ->
                Box(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 28.dp), contentAlignment = corner(SportAlerts.miniPos xor i)) { card { MiniGame(g, k) } }
            }
        } else Box(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 28.dp), contentAlignment = corner(SportAlerts.miniPos)) {
            card {
                if (shown.isEmpty()) MiniGame(null, k)
                else if (SportAlerts.miniLayout == 1) androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy((18 * k).dp), verticalAlignment = Alignment.CenterVertically) {
                    shown.forEach { MiniGame(it, k) }
                }
                else Column(verticalArrangement = Arrangement.spacedBy((8 * k).dp)) { shown.forEach { MiniGame(it, k) } }
            }
        }
    }
}

/**
 * Settings of the score window (from the player and Settings > Sports Hub): on or off, corner, arrangement, size, names and playing time (the last
 * two came from the earlier channel page, T-390). While open, the window shows an example if no game is running.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreOverlayDialog(onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    SportAlerts.init(ctx)
    androidx.compose.runtime.DisposableEffect(Unit) { SportAlerts.preview = true; onDispose { SportAlerts.preview = false } }
    AppDialog(onClose, dim = 0.25f) {
        val first = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
        androidx.compose.runtime.LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(120)) { runCatching { first.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(DS.RadiusCapsule)
            Column(
                Modifier.widthIn(max = 760.dp).clip(shape).background(KeyWell).border(DS.Line, DS.GlassLine, shape)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Score-Overlay", color = Tok.TextHi, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                @Composable
                fun row(label: String, content: @Composable () -> Unit) = androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, color = Tok.TextMid, fontSize = 16.sp, maxLines = 1, modifier = Modifier.widthIn(min = 112.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
                }
                row("Fenster") {
                    FilterPill("An", SportAlerts.miniOn, Modifier.focusRequester(first)) { SportAlerts.setMini(ctx, on = true) }
                    FilterPill("Aus", !SportAlerts.miniOn) { SportAlerts.setMini(ctx, on = false) }
                }
                row("Position") { SportAlerts.POS_NAMES.forEachIndexed { i, n -> FilterPill(n, SportAlerts.miniPos == i) { SportAlerts.setMini(ctx, pos = i) } } }
                row("Anordnung") { SportAlerts.LAYOUT_NAMES.forEachIndexed { i, n -> FilterPill(n, SportAlerts.miniLayout == i) { SportAlerts.setMini(ctx, layout = i) } } }
                row("Größe") { SportAlerts.SIZE_NAMES.forEachIndexed { i, n -> FilterPill(n, SportAlerts.miniSize == i) { SportAlerts.setMini(ctx, size = i) } } }
                row("Anzeige") {
                    FilterPill("Logos und Namen", SportAlerts.miniNames) { SportAlerts.setMini(ctx, names = true) }
                    FilterPill("Nur Logos", !SportAlerts.miniNames) { SportAlerts.setMini(ctx, names = false) }
                    FilterPill("Spielzeit", SportAlerts.miniTime, aicon = if (SportAlerts.miniTime) AIcon.Check else null) { SportAlerts.setMini(ctx, time = !SportAlerts.miniTime) }
                }
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (SportAlerts.pinned.isNotEmpty()) FilterPill("Ausgewählte Spiele entfernen", false) { SportAlerts.clearPins(ctx) }
                    FilterPill("Schließen", false) { onClose() }
                }
            }
        }
    }
}

@Composable
private fun MiniGame(g: SportData.Game?, k: Float) {
    val home = g?.home ?: SportData.Team("Team A", "Team A", "TMA", null, "1", false)
    val away = g?.away ?: SportData.Team("Team B", "Team B", "TMB", null, "0", false)
    val names = SportAlerts.miniNames
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((10 * k).dp)) {
        MiniTeam(home, names, k, true)
        Text(raw = true, text = (home.score ?: "0") + " : " + (away.score ?: "0"), color = Color.White, fontSize = (24 * k).sp, fontWeight = FontWeight.Bold, style = TNUM)
        MiniTeam(away, names, k, false)
        if (SportAlerts.miniTime) Text(raw = true, text = g?.detail ?: "67'", color = Accent2, fontSize = (15 * k).sp, fontWeight = FontWeight.Bold, style = TNUM)
    }
}

@Composable
private fun MiniTeam(t: SportData.Team, names: Boolean, k: Float, left: Boolean) {
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((6 * k).dp)) {
        val logo: @Composable () -> Unit = {
            Box(Modifier.androidx_size((30 * k).dp), contentAlignment = Alignment.Center) {
                if (t.logo != null) coil.compose.AsyncImage(t.logo, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                else Text(raw = true, text = t.abbr.take(3), color = Color.White, fontSize = (11 * k).sp, fontWeight = FontWeight.Bold)
            }
        }
        val name: @Composable () -> Unit = {
            if (names) Text(raw = true, text = t.abbr.ifBlank { t.short.take(3) }, color = Color.White, fontSize = (16 * k).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        if (left) { name(); logo() } else { logo(); name() }
    }
}

private fun Modifier.androidx_size(s: androidx.compose.ui.unit.Dp): Modifier = this.then(Modifier.size(s))
