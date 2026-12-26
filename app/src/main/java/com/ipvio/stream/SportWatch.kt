package com.ipvio.stream

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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

    @Synchronized fun setSlots(s: List<SportLogic.Slot>) {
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

    /** Stored hits of a game: [sig] = list, hand-picked channels and guide version, [base] = the same without the guide version. */
    private class Stored(val sig: Int, val base: Int, val hits: List<Hit>)
    private val cache = HashMap<String, Stored>()

    // T-593: one result for all list objects with the same channels (hub, Home, notifications, phone)
    private val lists = SameList<Item>()
    /** Signature of a live list; equal lists have the same one. */
    private fun sigOf(live: List<Item>): Int = SigOnce.sigOf(System.identityHashCode(lists.of(live)), live.size)

    // Event channels ("DAZN 3: Arsenal – Spurs") are sports channels: matching names only there keeps big playlists fast
    // T-232 (ANR with 56,590 live channels): the filter never runs on the UI thread and nobody waits for a lock while it runs.
    // The UI thread gets null until the background job is done; [sportReady] then makes the screens compute again.
    @Volatile private var sport = SigOnce<List<Item>>()
    /** The sports channels stored in [sport], whatever list they belong to (for [listChanged]). */
    @Volatile private var sportKept: List<Item>? = null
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
        sportKept = r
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
        val sig = sigOf(live)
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
        val sig = sigOf(live)
        if (sport.claim(sig)) sportScope.launch { sportOffMain(sig, live) }
    }

    /**
     * T-337: true while the channel name match of [live] cannot run without waiting (sports channels not filtered, index not
     * built). Reads [matchTick], so a composable that calls it is composed again when the match is settled. Screens show no
     * "no channel" text while it is true (the search is still running).
     */
    fun matchPending(live: List<Item>): Boolean {
        @Suppress("UNUSED_VARIABLE") val tick = matchTick
        return !ChannelPendingLogic.settled(channelMatchReady(live), matchTried == sigOf(live))
    }

    /** Prepares the list of sports channels in the background (otherwise the first opening of the hub filters all channels on the main thread). */
    fun prewarm(live: List<Item>) {
        val sig = sigOf(live)
        if (sport.claim(sig)) sportOffMain(sig, live)
    }

    private var listJob: Job? = null

    /**
     * T-593: the app shows the live channels [live] now. A little later, when the list has settled, everything that holds channels of an
     * earlier list is freed: the sports channels with their word index, the hits and the guide scan. The guide shows move to the channels
     * of the new list. Results for a part of [live] (playlists chosen per area) stay.
     */
    fun listChanged(live: List<Item>) {
        listJob?.cancel()
        if (live.isEmpty()) return   // a list that is being loaded: the next one decides
        listJob = sportScope.launch {
            delay(5_000)
            val here = SportSlotLogic.identities(live)
            if (sportKept?.all { it in here } == false) {
                sport = SigOnce(); sportKept = null; matchTried = 0
                SportData.dropNames()
                lists.of(live)
            }
            synchronized(cache) { cache.values.removeAll { s -> s.hits.any { it.ch !in here } } }
            if (scan?.shows?.all { it.ch in here } == false) scan = null
            val old = slots
            val moved = SportSlotLogic.onList(old, live)
            // The hub may have read the guide for the new list meanwhile
            synchronized(this@SportWatch) { if (slots === old) setSlots(moved) }
        }
    }

    // T-322 step B: one stored guide scan per live list and guide load (see GuideScanLogic)
    private val scanLock = Any()
    private class Scan(val shows: List<SportLogic.Slot>, val sig: Int, val at: Long)
    @Volatile private var scan: Scan? = null
    /** T-322 step F: word index over the show texts of the stored scan (replaced with the scan). */
    @Volatile private var guideIndex: GuideWordIndex<EpgEntry>? = null

    /**
     * All sports shows of the guide for [live] ([SportLogic.collect]): the stored scan while it is younger than
     * [GuideScanLogic.RESCAN_MS] and belongs to this list and guide load, else a new scan. Off the main thread only.
     */
    fun guideScan(live: List<Item>, nowSec: Long): List<SportLogic.Slot> {
        val sig = GuideScanLogic.sig(System.identityHashCode(lists.of(live)), live.size, Xmltv.channelCount, Xmltv.logoVersion)
        synchronized(scanLock) {
            val s = scan
            if (s != null && GuideScanLogic.reuse(s.sig, s.at, sig, System.currentTimeMillis())) return s.shows
            val ts = SportPerf.now()
            val r = SportLogic.collect(live, { Xmltv.forItem(it) }, nowSec)
            val tf = SportPerf.now()
            val folds = java.util.IdentityHashMap<EpgEntry, String>()
            r.forEach { it.fold(folds) }   // T-322 step E: fold every show text here, in the background, once per scan
            val ti = SportPerf.now()
            guideIndex = GuideWordIndex(r.map { it.prog }, r.map { it.folded() })   // T-322 step F
            SportPerf.guideSlots(SportPerf.now() - ts, r.size, ti - tf, SportPerf.now() - ti)
            scan = Scan(r, sig, System.currentTimeMillis())
            return r
        }
    }

    /** Signature of a stored result: the list and the hand-picked channels ([Stored.base]) and the guide version. */
    private fun hitBase(live: Int, fixed: List<String>): Int = live * 31 + fixed.hashCode()
    private fun hitSig(base: Int): Int = base * 31 + version

    /** Raised (on the UI thread) when a background [resolve] for [hitsShown] has stored its result. */
    var hitsReady by mutableIntStateOf(0)
        private set
    /** Games whose hits are being computed for [hitsShown] (key and signature); guarded by [cache]. */
    private val resolving = HashSet<String>()

    /**
     * T-279 (ANR 02, 04, 06): the hits of [g] for a screen while composing. The stored result when it belongs to this list,
     * guide version and hand-picked channel; otherwise null, and [resolve] runs once in the background (the guide shows and
     * every sports channel's name are compared with the game there). [hitsReady] makes the screen read again.
     * T-593: when only the guide version changed (nearly every minute with a large guide), the earlier channels stay until the new
     * ones are there, so no button disappears under the cursor. An empty earlier result is not kept: its button would be replaced.
     */
    fun hitsShown(g: SportData.Game, live: List<Item>): List<Hit>? {
        @Suppress("UNUSED_VARIABLE") val tick = hitsReady
        val base = hitBase(sigOf(live), SportFix.ids(g))
        val sig = hitSig(base)
        val stored = synchronized(cache) { cache[g.key] }
        if (stored?.sig == sig) return stored.hits
        val earlier = stored?.takeIf { it.base == base }?.hits?.takeIf { it.isNotEmpty() }
        // T-337: while the sports channels or their word index are not ready, [resolve] would block a Default thread in the
        // filter and index locks (many rows at once held all four threads on a Fire TV stick). No job then: the filter is
        // started once, and [matchTick] makes the row ask again when the match can run without waiting.
        if (matchPending(live)) { startFilter(live); return earlier }
        synchronized(cache) { if (!resolving.add(g.key + "#" + sig)) return earlier }
        sportScope.launch {
            try { resolve(g, live) } finally {
                synchronized(cache) { resolving.remove(g.key + "#" + sig) }
                mainHandler.post { hitsReady++ }
            }
        }
        return earlier
    }

    fun resolve(g: SportData.Game, live: List<Item>): List<Hit> {
        val fixed = SportFix.ids(g)
        val base = hitBase(sigOf(live), fixed)
        val sig = hitSig(base)
        synchronized(cache) { cache[g.key]?.let { if (it.sig == sig) return it.hits } }
        val out = ArrayList<Hit>()
        // Chosen by hand first, in the order they were chosen (T-490)
        SportFixLogic.pick(fixed, live) { it.id }.forEach { out.add(Hit(it, 0, "")) }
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
        // T-593: the same while the word index of their names is being built; [matchTick] makes the screen compute it again
        val named = SportData.channelsFor(g, sportCh)
        if (named == null) { matchTick; return out.distinctBy { it.ch.id } }
        named.forEach { out.add(Hit(it, 2, "")) }
        val r = out.distinctBy { it.ch.id }
        synchronized(cache) { if (cache.size > 800) cache.clear(); cache[g.key] = Stored(sig, base, r) }
        return r
    }

    fun channels(g: SportData.Game, live: List<Item>): List<Item> = resolve(g, live).map { it.ch }

    /**
     * T-278: the sports channels of [live] for a caller off the UI thread (a screen's background job): the stored result, or
     * filtered here and stored for every other screen. Never call it while composing; use [readySportChannels] there.
     */
    fun sportChannelsInBackground(live: List<Item>): List<Item> =
        sportOffMain(sigOf(live), live)

    /** The sports channels of [live] if they are already filtered, else null (never filters). */
    fun readySportChannels(live: List<Item>): List<Item>? = sport.peek(sigOf(live))

    /** T-336: true when the channel name match of [live] runs without waiting (sports channels filtered, word index built). */
    fun channelMatchReady(live: List<Item>): Boolean = readySportChannels(live)?.let { SportData.indexReady(it) } == true

    /** T-336: filters the sports channels and builds their word index if needed; blocks, so call it on an IO thread only. */
    fun prepareChannelMatch(live: List<Item>) { SportData.prepareIndex(sportChannelsInBackground(live)) }
}

/** Channels of a game: all matching ones with the reason and whether they work, and the choice by hand. The first channel has the focus. */
@Composable
internal fun WatchPage(g0: SportData.Game, hub: HubCtx) {
    val ctx = LocalContext.current
    SportFix.init(ctx)
    val g = SportFeed.latest[g0.key] ?: g0
    // T-279 (ANR 02, 04, 06): resolve ran on every recomposition of this page; now once per game, list, guide version and
    // hand-picked channels in the background (SportWatch.hitsShown). Until then the hub's loading text shows.
    val hitsOrNull = SportWatch.hitsShown(g, hub.live)
    val chosen = SportFix.ids(g)
    // T-490: while a changed choice is computed again, the last rows stay (without the channels just removed), so the page does not flash
    val last = remember { mutableStateOf<List<SportWatch.Hit>?>(null) }
    if (hitsOrNull != null) last.value = hitsOrNull
    // An empty stale list is not kept: its button would vanish under the cursor when the channels arrive, and the focus would not follow
    val shown = hitsOrNull ?: last.value?.filter { it.why != 0 || it.ch.id in chosen }?.takeIf { it.isNotEmpty() }
    val hits = shown.orEmpty()
    var pick by remember { mutableStateOf(false) }
    var refocus by remember { mutableIntStateOf(0) }
    val first = remember { FocusRequester() }
    HubPageFrame("Sender für dieses Spiel", listOf(gameTitle(g), g.groupName).joinToString(" · "), { hub.nav.pop() }, first, rawTitle = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MatchStatus(g)
            Spacer(Modifier.weight(1f))
            if (chosen.isNotEmpty()) HubChip("Automatisch zuordnen", null, false, aicon = AIcon.Refresh, translate = true, height = 44.dp, maxName = 240.dp) { SportFix.clear(ctx, g); refocus++ }
            if (hits.isNotEmpty()) HubChip("Sender hinzufügen", null, false, aicon = AIcon.Plus, translate = true, height = 44.dp, maxName = 240.dp) { pick = true }
        }
        if (shown == null) HubLoading("Sender wird gesucht")
        else if (hits.isEmpty()) {
            HubEmpty(
                AIcon.Live, "Kein passender Sender in deiner Playlist",
                "Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel."
            )
            HeroButton("Sender zuordnen", AIcon.Edit, true, Modifier.focusRequester(first), HUB_KEY) { pick = true }
        } else LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(hits, key = { _, h -> h.ch.id }) { i, h ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FRow({ hub.play(h.ch, hits.map { it.ch }) }, modifier = Modifier.weight(1f), req = if (i == 0) first else null, fill = Surf, minHeight = 58.dp) {
                        LiveCrest(Xmltv.logoFor(h.ch), h.ch.title.take(2), 42.dp, disc = false)
                        Column(Modifier.weight(1f)) {
                            Text(raw = true, text = h.ch.title, color = hubHi(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val why = when (h.why) {
                                0 -> Lang.tr("Von dir zugeordnet")
                                1 -> Lang.tr("Laut TV-Guide") + ": " + h.show
                                else -> Lang.tr("Sendername passt")
                            }
                            Text(raw = true, text = why, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val dead = DeadLinks.isDead(h.ch.url)
                        AppIcon(if (dead) AIcon.Warning else AIcon.Check, if (LocalHubFocus.current) Color.White else if (dead) DS.Warning else DS.Success, size = 16.dp)
                        Text(if (dead) "Gestört" else "Verfügbar", color = if (LocalHubFocus.current) Color.White else if (dead) DS.Warning else DS.Success, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    // T-490: a channel chosen by hand is removed here, one at a time
                    if (h.why == 0) {
                        val spoken = Lang.tr("Zuordnung entfernen")
                        HubKey({ SportFix.toggle(ctx, g, h.ch.id); refocus++ }, Modifier.size(touchHeight(44.dp)).semantics { contentDescription = spoken }, fill = Surf2) {
                            AppIcon(AIcon.Close, hubHi(), size = 16.dp)
                        }
                    }
                }
            }
        }
        // The first channel arrives after the page: the focus follows once
        LaunchedEffect(shown != null) { if (shown != null) focusSoon(400) { runCatching { first.requestFocus() }.getOrDefault(false) } }
        // After the window or a removal the row under the cursor may be gone
        LaunchedEffect(refocus) { if (refocus > 0) focusSoon(600) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    }
    if (pick) ChannelPicker(g, hub.live) { pick = false; refocus++ }
}
