package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** T-262f: one sports show of the TV guide with its sport (key of the sport bar) and whether it names one of the user's teams. */
private class ChShow(val s: SportLogic.Slot, val sport: String, val cat: String, val fav: Boolean)

/**
 * T-262f Channels tab: sport bar, then "Sports channels now" (tiles of the sports shows that run now: channel, show, time, progress),
 * then "Upcoming broadcasts" (rows by start time). Both follow the sport bar and "Favorites only" (a show counts as a favourite when its
 * title or description names one of your teams). Data: the sports shows of the TV guide that the hub already collects ([SportWatch.slots]).
 * "All sports channels" opens the earlier channel page ([SportTab]: sports list, channel tiles, assign a channel by hand), so nothing of it is lost.
 */
@Composable
internal fun HubChannels(
    hub: HubCtx, sport: String?, favOnly: Boolean, sportReq: FocusRequester,
    onSport: (String?) -> Unit, onFavOnly: (Boolean) -> Unit, onAll: () -> Unit
) {
    val ctx = LocalContext.current
    SportAlerts.init(ctx)
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); tick++ } }
    // The slots change about once a minute (the hub recomputes them); reading the version recomposes the tab then
    val version = SportWatch.version
    val favKey = SportHubFavs.teams.size + SportFavs.keys.size
    val shows by produceState<List<ChShow>?>(null, version, favKey) {
        val names = SportHubFavs.teamList().flatMap { listOf(it.name, it.short) }
        val slots = SportWatch.slots
        value = withContext(Dispatchers.Default) {
            slots.map { s ->
                val cat = SportLogic.catName(SportLogic.categoryOf(s.prog.title, s.ch.title + " " + s.ch.group))
                ChShow(s, SportFilterLogic.sportKeyOfCat(cat), cat, SportFilterLogic.mentionsAny(s.prog.title + " " + s.prog.desc, names))
            }
        }
    }
    val all = shows
    val nowSec = remember(tick, all) { System.currentTimeMillis() / 1000 }
    val counts = if (all == null) emptyMap() else SportFilterLogic.counts(all, favOnly, { it.sport }, { it.fav })
    val view = if (all == null) emptyList() else SportFilterLogic.filter(all, sport, favOnly, { it.sport }, { it.fav })
    val catOf = remember(view) { view.associate { System.identityHashCode(it.s) to it.cat } }
    val (nowL, soonL) = remember(view, nowSec) { SportLogic.display(SportLogic.current(view.map { it.s }, nowSec, 48 * 3600L), 600) }
    val zone = General.zone()
    Column(Modifier.fillMaxSize()) {
        HubSportBar(sport, counts, favOnly, sportReq, onSport, onFavOnly)
        // T-321g: the page padding sits on the items, so the zoomed frame of a tile at the edge is not cut (as on Leagues and Favorites)
        val pad = Modifier.padding(horizontal = DS.PageX)
        LazyColumn(contentPadding = PaddingValues(vertical = 6.dp)) {
            item(key = "nt") { HubHead("Sportsender jetzt", pad, top = 3.dp, action = "Alle Sportsender", onAction = { onAll() }) }
            when {
                all == null -> item(key = "load") { HubLoading("Lade …") }
                nowL.isEmpty() -> item(key = "none") {
                    Text(if (Xmltv.channelCount == 0) "TV-Guide wird noch geladen" else "Keine Sendungen für diese Auswahl", color = Muted, fontSize = 15.sp, modifier = pad.padding(vertical = 8.dp))
                }
                else -> item(key = "tiles") {
                    Box(pad) {
                        HubGrid(nowL.take(8), 4) { s, m ->
                            HubChannelTile(s.ch.title, s.prog.title, hhmm(s.prog.start) + " – " + hhmm(s.prog.end), SportFilterLogic.progress(s.prog.start, s.prog.end, nowSec), m) {
                                hub.play(s.ch, nowL.map { it.ch }.distinctBy { it.id })
                            }
                        }
                    }
                }
            }
            item(key = "ut") { HubHead("Kommende Sendungen", pad, top = 22.5.dp) }
            if (all != null && soonL.isEmpty()) item(key = "noup") { Text("Keine Sendungen für diese Auswahl", color = Muted, fontSize = 15.sp, modifier = pad.padding(vertical = 8.dp)) }
            items(soonL.distinctBy { it.ch.id + "|" + it.prog.start }.take(30), key = { "u" + it.ch.id + "|" + it.prog.start }) { s ->   // T-263: unique LazyColumn keys
                val today = SportLogic.startsIn(1, s.prog.start, nowSec, zone)
                val rkey = SportReminderLogic.broadcastKey(s.ch.id, s.prog.start)
                // T-262f (D5): Menu key or long OK sets a reminder for the broadcast (bell: grey = none, accent = set)
                // T-321g: rows are cards with a gap (real screenshot: no separation between the rows); the day is a small line under the time when it is not today
                Box(pad.padding(bottom = 6.dp)) {
                    HubBroadcastRow(
                        hhmm(s.prog.start), if (today) null else dayNumLabel(s.prog.start),
                        catOf[System.identityHashCode(s)]?.takeIf { it != SportLogic.catName(SportLogic.OTHER) }.orEmpty(), s.prog.title, s.ch.title,
                        SportAlerts.hasReminder(rkey),
                        onMenu = {
                            val on = SportAlerts.toggleReminder(ctx, rkey, s.prog.start, s.prog.title + " · " + s.ch.title)
                            AppToast.show(ctx, Lang.tr(if (on) "Erinnerung gesetzt" else "Erinnerung entfernt"))
                        }
                    ) { hub.play(s.ch, soonL.map { it.ch }.distinctBy { it.id }) }
                }
            }
        }
    }
}
