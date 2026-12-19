package com.ipvio.stream

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Watch Live: connects an ESPN event with the channels of your playlist. ESPN delivers no streams; the channel comes only from
 * your own channel list, in this order:
 *  1. chosen by hand ("Assign channel", [SportFix]),
 *  2. TV guide: a show on one of your channels around the start time whose title names both teams (or the race / tournament),
 *  3. channel name: the channel itself names both teams (event channels of some providers).
 * No URL is ever built; playing uses the normal player.
 */
object SportWatch {
    /** [why]: 0 = chosen by hand, 1 = TV guide, 2 = channel name. [show] = matching show title. */
    class Hit(val ch: Item, val why: Int, val show: String)

    /** Sports shows from the TV guide (now and the next 48 h), computed by the hub once a minute. */
    @Volatile var slots: List<SportLogic.Slot> = emptyList()
        private set
    var version by mutableIntStateOf(0)
        private set

    // T-101: the same shows sorted by start, and the running ones: a game looks only at the shows of its time window
    // (all channels are compared now, so scanning every show for every game card would cost too much)
    @Volatile private var byStart: List<SportLogic.Slot> = emptyList()
    @Volatile private var starts: LongArray = LongArray(0)
    @Volatile private var running: List<SportLogic.Slot> = emptyList()

    fun setSlots(s: List<SportLogic.Slot>) {
        // T-322 step B: an unchanged list (the hub opened again) keeps [version], so the stored hits of every game stay valid
        if (GuideScanLogic.sameList(s, slots) { a, b -> a === b || (a.ch === b.ch && a.live == b.live && a.prog == b.prog) }) return
        val sorted = s.sortedBy { it.prog.start }
        byStart = sorted
        starts = LongArray(sorted.size) { sorted[it].prog.start }
        running = s.filter { it.live }
        slots = s
        version++
    }

    /** Shows starting in [from]..[to] (from the sorted list). */
    private fun window(from: Long, to: Long): List<SportLogic.Slot> {
        val st = starts
        val list = byStart
        if (st.size != list.size || from > to) return emptyList()
        var lo = java.util.Arrays.binarySearch(st, from).let { if (it < 0) -it - 1 else it }
        while (lo > 0 && st[lo - 1] >= from) lo--
        var hi = lo
        while (hi < st.size && st[hi] <= to) hi++
        return list.subList(lo, hi)
    }

    private val RACE = Regex("""formel\s?1|formula\s?1|\bf1\b|grand\s?prix""", RegexOption.IGNORE_CASE)
    private val GOLF = Regex("""\bgolf\b|\bpga\b""", RegexOption.IGNORE_CASE)
    private val UFC = Regex("""\bufc\b""", RegexOption.IGNORE_CASE)

    /** Does a show text belong to this event? */
    /** Does a show text belong to this event? [startDiffSec] = |show start − event start| (T-101: see [SportData.matchesAt]). */
    fun showMatches(g: SportData.Game, text: String, startDiffSec: Long? = null): Boolean = when (SportData.kindOf(g)) {
        SportData.KIND_RACE -> RACE.containsMatchIn(text)
        SportData.KIND_GOLF -> GOLF.containsMatchIn(text)
        SportData.KIND_FIGHT -> UFC.containsMatchIn(text) || SportData.matchesAt(g, text, startDiffSec)
        else -> SportData.matchesAt(g, text, startDiffSec)
    }

    /**
     * T-322 step E: [showMatches] for a guide show: team matching on the show's text folded once ([SportLogic.Slot.folded]),
     * the race, golf and fight patterns on the raw text as before. Same rule, same hits.
     */
    private fun slotMatches(kind: Int, keys: SportData.GameKeys?, s: SportLogic.Slot, startDiffSec: Long?): Boolean = when (kind) {
        SportData.KIND_RACE -> RACE.containsMatchIn(s.prog.title + " " + s.prog.desc)
        SportData.KIND_GOLF -> GOLF.containsMatchIn(s.prog.title + " " + s.prog.desc)
        SportData.KIND_FIGHT -> UFC.containsMatchIn(s.prog.title + " " + s.prog.desc) || (keys != null && SportData.matchesKeys(keys, s.folded(), startDiffSec))
        // T-322 step F: kind and keys once per game ([resolve]); no keys = matchesAt was false for every show
        else -> keys != null && SportData.matchesKeys(keys, s.folded(), startDiffSec)
    }

    private val cache = HashMap<String, Pair<Int, List<Hit>>>()

    // Event channels ("DAZN 3: Arsenal – Spurs") are sports channels: matching names only there keeps big playlists fast
    // T-232 (ANR with 56,590 live channels): the filter never runs on the UI thread and nobody waits for a lock while it runs.
    // The UI thread gets null until the background job is done; [sportReady] then makes the screens compute again.
    private val sport = SigOnce<List<Item>>()
    private val sportScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + BgWork.guard)
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** Raised (on the UI thread) when the sports channels of a live list are ready. Read by [resolve]. */
    var sportReady by mutableIntStateOf(0)
        private set

    /** T-337: raised (on the UI thread) when the channel match of a live list is settled; read by [matchPending]. */
    var matchTick by mutableIntStateOf(0)
        private set

    /** T-337: signature of the live list whose index build ended (successfully or not); written in [filterSport]. */
    @Volatile private var matchTried = 0

    private fun filterSport(sig: Int, live: List<Item>): List<Item> {
        val ts = SportPerf.now()
        val r = try { SportLogic.sportChannels(live) } catch (e: Throwable) { sport.release(sig); throw e }
        SportPerf.filter(SportPerf.now() - ts, live.size, r.size)   // T-322 step 0, test builds only
        sport.publish(sig, r)
        mainHandler.post { sportReady++ }
        // T-322 step A: the word index for the channel name match, built here in the background once per list
        runCatching { SportData.prepareIndex(r) }
        // T-337: the channel match is settled for this list (index built, or the build failed and the full scan runs); the
        // screens that wait for it ([matchPending], [hitsShown]) read [matchTick] and ask again
        matchTried = sig
        mainHandler.post { matchTick++ }
        return r
    }

    /**
     * T-278: the sports channels of [live] off the UI thread: the stored result, or one filter pass at a time (many game rows
     * resolving in the background at once must not each filter every channel). The UI thread never takes [sportLock].
     */
    private fun sportOffMain(sig: Int, live: List<Item>): List<Item> =
        sport.peek(sig) ?: synchronized(sportLock) { sport.peek(sig) ?: filterSport(sig, live) }

    private val sportLock = Any()

    /** Sports channels of [live]. On the UI thread: null while they are still being filtered in the background. */
    private fun sportChannels(live: List<Item>): List<Item>? {
        val sig = SigOnce.sigOf(System.identityHashCode(live), live.size)
        sport.peek(sig)?.let { return it }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (sport.claim(sig)) sportScope.launch { sportOffMain(sig, live) }
            return null
        }
        // Other threads (phone remote, background jobs): here, one pass at a time
        return sportOffMain(sig, live)
    }

    /** T-337: starts the sports channel filter of [live] once (any thread), without waiting for it. */
    private fun startFilter(live: List<Item>) {
        val sig = SigOnce.sigOf(System.identityHashCode(live), live.size)
        if (sport.claim(sig)) sportScope.launch { sportOffMain(sig, live) }
    }

    /**
     * T-337: true while the channel name match of [live] cannot run without waiting (sports channels not filtered, index not
     * built). Reads [matchTick], so a composable that calls it is composed again when the match is settled. Screens show no
     * "no channel" text while it is true (the search is still running).
     */
    fun matchPending(live: List<Item>): Boolean {
        @Suppress("UNUSED_VARIABLE") val tick = matchTick
        return !ChannelPendingLogic.settled(channelMatchReady(live), matchTried == SigOnce.sigOf(System.identityHashCode(live), live.size))
    }

    /** Prepares the list of sports channels in the background (otherwise the first opening of the hub filters all channels on the main thread). */
    fun prewarm(live: List<Item>) {
        val sig = SigOnce.sigOf(System.identityHashCode(live), live.size)
        if (sport.claim(sig)) sportOffMain(sig, live)
    }

    // T-322 step B: one stored guide scan per live list and guide load (see GuideScanLogic)
    private val scanLock = Any()
    private var scan: List<SportLogic.Slot>? = null
    private var scanSig = 0
    private var scanAt = 0L
    /** T-322 step F: word index over the show texts of the stored scan (replaced with the scan). */
    @Volatile private var guideIndex: GuideWordIndex<EpgEntry>? = null

    /**
     * All sports shows of the guide for [live] ([SportLogic.collect]): the stored scan while it is younger than
     * [GuideScanLogic.RESCAN_MS] and belongs to this list and guide load, else a new scan. Off the main thread only.
     */
    fun guideScan(live: List<Item>, nowSec: Long): List<SportLogic.Slot> {
        val sig = GuideScanLogic.sig(System.identityHashCode(live), live.size, Xmltv.channelCount, Xmltv.logoVersion)
        synchronized(scanLock) {
            val s = scan
            if (s != null && GuideScanLogic.reuse(scanSig, scanAt, sig, System.currentTimeMillis())) return s
            val ts = SportPerf.now()
            val r = SportLogic.collect(live, { Xmltv.forItem(it) }, nowSec)
            val tf = SportPerf.now()
            r.forEach { it.folded() }   // T-322 step E: fold every show text here, in the background, once per scan
            val ti = SportPerf.now()
            guideIndex = GuideWordIndex(r.map { it.prog }, r.map { it.folded() })   // T-322 step F
            SportPerf.guideSlots(SportPerf.now() - ts, r.size, ti - tf, SportPerf.now() - ti)
            scan = r; scanSig = sig; scanAt = System.currentTimeMillis()
            return r
        }
    }

    /** Signature of a stored result: the list (identity and size), the guide version and the hand-picked channel. */
    private fun hitSig(g: SportData.Game, live: List<Item>, fixed: String?): Int =
        ((System.identityHashCode(live) * 31 + live.size) * 31 + version) * 31 + (fixed?.hashCode() ?: 0)

    /** Raised (on the UI thread) when a background [resolve] for [hitsShown] has stored its result. */
    var hitsReady by mutableIntStateOf(0)
        private set
    /** Games whose hits are being computed for [hitsShown] (key and signature); guarded by [cache]. */
    private val resolving = HashSet<String>()

    /**
     * T-279 (ANR 02, 04, 06): the hits of [g] for a screen while composing. The stored result when it belongs to this list,
     * guide version and hand-picked channel; otherwise null, and [resolve] runs once in the background (the guide shows and
     * every sports channel's name are compared with the game there). [hitsReady] makes the screen read again.
     */
    fun hitsShown(g: SportData.Game, live: List<Item>): List<Hit>? {
        @Suppress("UNUSED_VARIABLE") val tick = hitsReady
        val sig = hitSig(g, live, SportFix.map[SportFix.key(g)])
        synchronized(cache) { cache[g.key]?.let { if (it.first == sig) return it.second } }
        // T-337: while the sports channels or their word index are not ready, [resolve] would block a Default thread in the
        // filter and index locks (many rows at once held all four threads on a Fire TV stick). No job then: the filter is
        // started once, and [matchTick] makes the row ask again when the match can run without waiting.
        if (matchPending(live)) { startFilter(live); return null }
        synchronized(cache) { if (!resolving.add(g.key + "#" + sig)) return null }
        sportScope.launch {
            try { resolve(g, live) } finally {
                synchronized(cache) { resolving.remove(g.key + "#" + sig) }
                mainHandler.post { hitsReady++ }
            }
        }
        return null
    }

    fun resolve(g: SportData.Game, live: List<Item>): List<Hit> {
        val fixed = SportFix.map[SportFix.key(g)]
        val sig = hitSig(g, live, fixed)
        synchronized(cache) { cache[g.key]?.let { if (it.first == sig) return it.second } }
        val out = ArrayList<Hit>()
        if (fixed != null) live.firstOrNull { it.id == fixed }?.let { out.add(Hit(it, 0, "")) }
        val multiDay = g.end > g.start
        // Only shows that can pass the time check below: ±3 h around the start, running ones for a running game, and for an
        // event over several days the shows inside it (same check as before, without scanning every show)
        val cand = LinkedHashSet<SportLogic.Slot>()
        cand.addAll(window(g.start - 3 * 3600, g.start + 3 * 3600))
        if (g.state == 1) cand.addAll(running)
        if (multiDay && g.state != 2) cand.addAll(window(g.start, g.end))
        // T-322 step F: team games check only the shows whose text holds a word of a team key (word index of the scan);
        // race, golf and fight games keep every show of the window (their patterns read the raw text)
        val kind = SportData.kindOf(g)
        val keys = SportData.gameKeys(g)
        val gate = if (kind == SportData.KIND_RACE || kind == SportData.KIND_GOLF || kind == SportData.KIND_FIGHT || keys == null) null
            else guideIndex?.gate(keys.any)
        for (s in cand) {
            if (gate != null && !gate(s.prog)) continue
            val diff = kotlin.math.abs(s.prog.start - g.start)
            val timeOk = (s.live && g.state == 1) || diff <= 3 * 3600 ||
                (multiDay && s.prog.start in g.start..g.end && g.state != 2)
            if (timeOk && slotMatches(kind, keys, s, diff)) out.add(Hit(s.ch, 1, s.prog.title))
        }
        // T-232: without the sports channels yet (UI thread, still filtering) the channel-name hits are left out and the result
        // is not cached; reading [sportReady] makes the screen compute it again, complete, as soon as the list is ready
        val sportCh = sportChannels(live)
        if (sportCh == null) { sportReady; return out.distinctBy { it.ch.id } }
        SportData.channelsFor(g, sportCh).forEach { out.add(Hit(it, 2, "")) }
        val r = out.distinctBy { it.ch.id }
        synchronized(cache) { if (cache.size > 800) cache.clear(); cache[g.key] = sig to r }
        return r
    }

    fun channels(g: SportData.Game, live: List<Item>): List<Item> = resolve(g, live).map { it.ch }

    /**
     * T-278: the sports channels of [live] for a caller off the UI thread (a screen's background job): the stored result, or
     * filtered here and stored for every other screen. Never call it while composing; use [readySportChannels] there.
     */
    fun sportChannelsInBackground(live: List<Item>): List<Item> =
        sportOffMain(SigOnce.sigOf(System.identityHashCode(live), live.size), live)

    /** The sports channels of [live] if they are already filtered, else null (never filters). */
    fun readySportChannels(live: List<Item>): List<Item>? = sport.peek(SigOnce.sigOf(System.identityHashCode(live), live.size))

    /** T-336: true when the channel name match of [live] runs without waiting (sports channels filtered, word index built). */
    fun channelMatchReady(live: List<Item>): Boolean = readySportChannels(live)?.let { SportData.indexReady(it) } == true

    /** T-336: filters the sports channels and builds their word index if needed; blocks, so call it on an IO thread only. */
    fun prepareChannelMatch(live: List<Item>) { SportData.prepareIndex(sportChannelsInBackground(live)) }
}

/** Watch Live page: the event, all matching channels with reason and availability, play, assign by hand. */
@Composable
internal fun WatchPage(g0: SportData.Game, hub: HubCtx) {
    val ctx = LocalContext.current
    SportFix.init(ctx)
    val g = SportFeed.latest[g0.key] ?: g0
    // T-279 (ANR 02, 04, 06): resolve ran on every recomposition of this page; now once per game, list, guide version and
    // hand-picked channel in the background (SportWatch.hitsShown). Until then the hub's loading text shows.
    val hitsOrNull = SportWatch.hitsShown(g, hub.live)
    val hits = hitsOrNull.orEmpty()
    var pick by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    HubPageFrame("Live ansehen", g.groupName, { hub.nav.pop() }, first, rawTitle = false) {
        HubPanel(Modifier.fillMaxWidth()) {
            MatchHeader(g, 90)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(12))) {
                if (hits.isNotEmpty()) HeroButton("Live ansehen", AIcon.Play, true, Modifier, 46) { hub.watch(g) }
                FilterPill(if (hits.isEmpty()) "Sender zuordnen" else "Anderen Sender wählen", false, Modifier.focusRequester(first), aicon = AIcon.Edit) { pick = true }
                if (SportFix.map.containsKey(SportFix.key(g))) FilterPill("Automatisch zuordnen", false, Modifier.trackFocus(), aicon = AIcon.Refresh) { SportFix.set(ctx, g, null) }
                FilterPill("Mehr Infos", false, Modifier.trackFocus(), aicon = AIcon.Info) { hub.nav.open(HubPage.Match(g)) }
            }
        }
        if (hitsOrNull == null) HubLoading()
        else if (hits.isEmpty()) HubEmpty(
            AIcon.Live, "Kein passender Sender gefunden",
            "ESPN liefert keine Streams. Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel."
        ) else LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = dpx(30)), verticalArrangement = Arrangement.spacedBy(dpx(4))) {
            itemsIndexed(hits, key = { _, h -> h.ch.id }) { _, h ->
                FRow({ hub.play(h.ch, hits.map { it.ch }) }) {
                    TeamLogo(Xmltv.logoFor(h.ch), h.ch.title.take(2), dpx(44))
                    Column(Modifier.weight(1f)) {
                        Text(raw = true, text = h.ch.title, color = Tok.TextHi, fontSize = spx(18), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val why = when (h.why) {
                            0 -> Lang.tr("Von dir zugeordnet")
                            1 -> Lang.tr("Laut TV-Guide") + ": " + h.show
                            else -> Lang.tr("Sendername passt")
                        }
                        Text(raw = true, text = why, color = Muted, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val dead = DeadLinks.isDead(h.ch.url)
                    Box(Modifier.size(dpx(10)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(if (dead) DS.Warning else DS.Success))
                    Text(if (dead) "Gestört" else "Verfügbar", color = if (dead) DS.Warning else DS.Success, fontSize = spx(15), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (pick) ChannelPicker(g, hub.live, { pick = false }) { id -> SportFix.set(ctx, g, id); pick = false }
}

/** Choose a channel by hand (sports channels first, all channels if the playlist has none). */
@Composable
internal fun ChannelPicker(g: SportData.Game, live: List<Item>, onClose: () -> Unit, onPick: (String) -> Unit) {
    // T-232: the sports channels already filtered in the background (same filter, same order).
    // T-278 (ANR): if they are not ready, they are filtered in the background too, never while composing; until then the
    // list is empty (null) and the focus goes to the first row as soon as it is there.
    val poolFor by produceState<Pair<Any, List<Item>>?>(SportWatch.readySportChannels(live)?.let { live to it }, IdentityKey(live)) {
        value = live to kotlinx.coroutines.withContext(Dispatchers.IO) { SportWatch.sportChannelsInBackground(live) }   // T-337: waits for the filter lock, so not on the Default pool
    }
    val pool: List<Item>? = (ListWorkLogic.forInput(poolFor, live) ?: SportWatch.readySportChannels(live))?.ifEmpty { live }
    val first = remember { FocusRequester() }
    LaunchedEffect(pool != null) { runCatching { first.requestFocus() } }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.clip(RoundedCornerShape(DS.RadiusM)).background(Bg).border(1.dp, Tok.Line, RoundedCornerShape(DS.RadiusM)).padding(dpx(16)),
            verticalArrangement = Arrangement.spacedBy(dpx(8))
        ) {
            Text("Sender zuordnen", color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.Bold)
            Text(raw = true, text = if (g.solo) g.title else g.home.name + " – " + g.away.name, color = Muted, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (pool != null && pool.isEmpty()) Text("Keine Sender in der Playlist.", color = Muted, fontSize = spx(15), modifier = Modifier.focusRequester(first))
            LazyColumn(Modifier.height(dpx(420)).width(dpx(520)), verticalArrangement = Arrangement.spacedBy(dpx(4))) {
                itemsIndexed(pool.orEmpty(), key = { i, c -> c.id + "#" + i }) { i, c ->
                    FRow({ onPick(c.id) }, req = if (i == 0) first else null) {
                        TeamLogo(Xmltv.logoFor(c), c.title.take(2), dpx(30))
                        Text(raw = true, text = c.title, color = Color.White, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
