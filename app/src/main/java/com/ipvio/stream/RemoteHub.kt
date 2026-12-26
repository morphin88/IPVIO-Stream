package com.ipvio.stream

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Phone search: the TV serves a small web page ([RemoteLogic.page]); on the phone you search movies, series and channels
 * and start them on the TV. This object connects the phone's requests ([handle]) with the app:
 * search in the loaded playlist, start via [playReq] (MainActivity), control of the running player.
 */
object RemoteHub {
    class Play(val id: String, val season: Int, val ep: Int) {
        /** T-602: when the phone asked, and whether MainActivity has seen it (a request is too old only before that). */
        val at = android.os.SystemClock.elapsedRealtime()
        var takenUp = false
    }

    private val searches = SearchPasses()

    /** Requested by the phone, picked up by MainActivity. */
    var playReq by mutableStateOf<Play?>(null)
    /** Counts up when the phone presses "Stop" (MainActivity then closes the player). */
    var closeTick by mutableIntStateOf(0)
        private set
    /** Is the server running? (for the display) */
    var active by mutableStateOf(false)
        private set
    var server: PhoneImport? = null
        private set

    /** The running player while the screen is open (set by PlayerScreen). */
    @Volatile var player: Player? = null
    @Volatile var nowTitle: String = ""
    @Volatile var nowLive: Boolean = false
    /** T-382: playlist id of the running title (set by PlayerScreen). */
    @Volatile var nowItem: String = ""
    /** T-382: counts up when the phone picks an audio or subtitle track; PlayerScreen then remembers the choice. */
    var trackPick by mutableIntStateOf(0)
        private set

    /** T-506: what the subtitle search of the running film or episode asks for, and its key (set by PlayerScreen). */
    @Volatile var subQuery: SubSearchLogic.Query? = null
    @Volatile var subKey: String = ""
    /** T-506: a subtitle the phone downloaded; PlayerScreen attaches it. The number makes two equal picks two requests. */
    var subPick by mutableStateOf<SubPick?>(null)
        private set
    private var subTick = 0
    /** [key] of the title the subtitle was searched for. */
    class SubPick(val tick: Int, val key: String, val sub: SubSearch.Sub)
    private class SubFound(val key: String, val query: SubSearchLogic.Query, val hits: List<SubSearchLogic.Hit>)
    @Volatile private var subFound: SubFound? = null
    private val subGetLimit = RemoteKeyLogic.Limiter(perSecond = 0.2, burst = 2.0)
    private val subLimit = RemoteKeyLogic.Limiter(perSecond = 0.5, burst = 3.0)

    /** T-655: counts up when the phone opened the API keys form; MainActivity then shows Settings > API keys. */
    var openKeysReq by mutableIntStateOf(0)
    /** T-655: the API keys page of the TV is on screen (main thread only). */
    var keysPageShown = false
    /** T-655: counts up when keys arrived through the remote's server; [keysIn] names them (memory only, never logged). */
    var keysRev by mutableIntStateOf(0)
        private set
    var keysIn: Map<String, String> = emptyMap()
        private set

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var appCtx: Context? = null

    /** T-502: the input fields on screen the phone can type into (main thread only). */
    val fields = PhoneKeyboardLogic.Registry(java.security.SecureRandom().nextInt(1_000_000) * 1000L + 1)

    /** T-502: when the phone last asked for anything (0 = never); the TV then needs no hint about the QR code. */
    var phoneSeen by mutableStateOf(0L)
        private set

    fun phoneNear(): Boolean = active && PhoneKeyboardLogic.phoneNear(phoneSeen, System.currentTimeMillis())

    fun start(ctx: Context): PhoneImport? {
        appCtx = ctx.applicationContext
        server?.let { if (active) return it }
        // Playlist sent from the phone settings (issue 18): added like "Add playlist" on the TV
        val s = PhoneImport { inp ->
            main.post {
                val c = appCtx ?: return@post
                val u = if (inp.isXtream) PlaylistStore.xtreamUrl(inp.host, inp.user, inp.pass) else inp.url
                if (u != null) PlaylistStore.addAsync(c, u)
            }
        }
        s.onList = { name, bytes -> main.post { appCtx?.let { ListImportApply.run(it, name, bytes) } } }
        // T-219: API keys from the phone remote (Setup > "API keys" opens /keys; the code is checked as on every page)
        s.onKeys = { keys -> main.post { appCtx?.let { Config.savePhoneKeys(it, keys); keysIn = keys; keysRev++ } } }
        // T-655: the TV opens the same page; not while the app is in the background (it would jump there much later)
        s.onKeysOpened = { main.post { if (RemoteNav.current() != null) openKeysReq++ } }
        // Trakt sign-in from the phone page (T-031): the TV keeps the verifier and exchanges the code
        s.traktStart = { TraktSignIn.start() }
        s.traktFinish = { code, state -> appCtx?.let { TraktSignIn.finish(it, code, state) } ?: TraktAuth.Outcome.REJECTED }
        s.api = { name, q ->
            // The phone opened the page or used it: close the QR card on the TV (it would otherwise stay in front of the player).
            // What the page asks by itself all the time must not count.
            val now = System.currentTimeMillis()
            main.post { if (now - phoneSeen > 10_000) phoneSeen = now }
            if (RemoteLogic.closesCard(name)) main.post { RemoteUi.show = false }
            runCatching { handle(name, q) }.getOrNull()
        }
        // T-591: opening the QR card then starts a new one instead of showing the address of a dead server
        s.onEnd = { main.post { if (server === s) stop() } }
        if (!s.start()) return null
        server = s
        PhoneGate.remote = s.gate   // T-655
        active = true
        return s
    }

    fun stop() {
        server?.stop()
        server = null
        PhoneGate.remote = null
        active = false
    }

    /** Run on the main thread and wait (the player may only be touched there). */
    private fun <T> onMain(def: T, f: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) return f()
        var r = def
        val l = CountDownLatch(1)
        main.post { try { r = f() } catch (_: Throwable) { } finally { l.countDown() } }
        l.await(2, TimeUnit.SECONDS)
        return r
    }

    // T-160d: with poster and rating where the TV knows them (no network per title)
    private fun itemJson(i: Item) = RemoteLogic.item(i.id, i.title, i.year, qualityOf(i), i.group, RemoteBrowse.poster(i), RemoteBrowse.rating(i),
        RemoteBrowse.genres(i), RemoteBrowse.countries(i), i.lang, RemoteBrowse.langName(i))

    /** Live channel for the phone: like [itemJson] plus favorite flag and the running show (from the loaded XMLTV, no network). */
    private fun liveJson(i: Item): String {
        val cur = Epg.current(Xmltv.forItem(i))
        return RemoteLogic.live(itemJson(i), Library.isFav(i.id), cur?.title, cur?.start ?: 0L, cur?.end ?: 0L)
    }

    private fun handle(name: String, q: Map<String, String>): String? {
        val all = PlaylistStore.channels
        return when (name) {
            "search" -> {
                if (all.isEmpty()) return "{\"loading\":true}"
                val text = q["q"].orEmpty().take(80)
                // T-602: a pass ends when the typing on the phone went on; the page drops that answer anyway
                val overtaken = searches.start(text)
                val stop = { if (overtaken()) throw CancellationException() }
                try {
                    val (m0, s0, l) = SearchCache.build(PrivateCats.visible(all)).find(text, stop)
                    // T-108 (E20): database mode: movies and series from the whole database, as the TV search (live channels in memory)
                    val db = appCtx?.let {
                        try { SearchDb.find(it, text, stop) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
                    }
                    val m = db?.first ?: m0
                    val s = db?.second ?: s0
                    "{\"nm\":${m.size},\"ns\":${s.size},\"nl\":${l.size}," +
                        "\"m\":" + RemoteLogic.arr(m.take(LIMIT).map(::itemJson)) +
                        ",\"s\":" + RemoteLogic.arr(s.take(LIMIT).map(::itemJson)) +
                        ",\"l\":" + RemoteLogic.arr(l.take(LIMIT).map(::liveJson)) + "}"
                } catch (e: CancellationException) {
                    "{\"loading\":true}"
                }
            }
            "prog" -> {
                // Programme search (T-051a): the loaded guide of the visible live channels; "t" = live or up (upcoming)
                val mode = if (q["t"] == "up") ProgSearchLogic.Mode.UPCOMING else ProgSearchLogic.Mode.LIVE
                val text = q["q"].orEmpty().take(80)
                val hits = ArrayList<ProgSearchLogic.Hit>()
                val live = PrivateCats.visible(all).filter { it.kind == Kind.LIVE }
                // Channels whose guide is in the loaded XMLTV
                for (c in live) {
                    if (!Xmltv.hasItem(c)) continue
                    for (e in Xmltv.forItem(c)) if (ProgSearchLogic.matches(e.title, text)) hits.add(ProgSearchLogic.Hit(c.id, c.title, e.title, e.start, e.end))
                }
                // Xtream channels without XMLTV guide: short guide per channel (Epg.now caches it for 2 minutes).
                // At most XTREAM_FETCH_PER_REQUEST channels are fetched per request, so the first search can be partial.
                val xt = live.filter { !Xmltv.hasItem(it) && Epg.supported(it) }
                // T-584: channels that were empty or failed a moment ago are left out, so the later ones get their turn
                val need = ProgAskLogic.next(xt, open = { Epg.peek(it) == null }, resting = EpgNet::resting)
                if (need.isNotEmpty()) runCatching {
                    runBlocking { withTimeoutOrNull(9_000) { need.map { async { Epg.now(it) } }.awaitAll() } }
                }
                for (c in xt) for (e in Epg.peek(c).orEmpty()) if (ProgSearchLogic.matches(e.title, text)) hits.add(ProgSearchLogic.Hit(c.id, c.title, e.title, e.start, e.end))
                RemoteLogic.arr(ProgSearchLogic.select(hits, System.currentTimeMillis() / 1000, mode).map { RemoteLogic.prog(it.channelId, it.channel, it.title, it.start, it.end) })
            }
            "resume" -> {
                val byId = all.associateBy { it.id }
                RemoteLogic.arr(WatchStore.entries.mapNotNull { e ->
                    val it = byId[e.itemId] ?: return@mapNotNull null
                    if (it.kind == Kind.LIVE || PrivateCats.isPrivate(it)) return@mapNotNull null   // T-563
                    var s = e.season; var n = e.ep
                    if (it.kind == Kind.SERIES && s == 0 && n == 0) ResumeLogic.seasonEp(e.title)?.let { p -> s = p.first; n = p.second }
                    val pct = if (e.dur > 0) (e.pos * 100 / e.dur).toInt() else 0
                    RemoteLogic.resume(it.id, it.title, if (it.kind == Kind.SERIES) "s" else "m", s, n, pct, RemoteBrowse.poster(it))
                }.take(LIMIT))
            }
            "cats" -> {
                val g = all.filter { it.kind == Kind.LIVE }.groupingBy { it.group }.eachCount()
                RemoteLogic.arr(g.entries.sortedBy { it.key.lowercase() }.map { "{\"g\":" + RemoteLogic.q(it.key) + ",\"n\":" + it.value + "}" })
            }
            "channels" -> {
                val g = q["g"].orEmpty()
                RemoteLogic.arr(all.filter { it.kind == Kind.LIVE && it.group == g }.take(CHANNEL_LIMIT).map(::liveJson))
            }
            // Configure: live categories with their visible/hidden state (same setting as "hide category" on the TV)
            "groups" -> {
                val c = appCtx ?: return null
                HiddenCats.init(c)
                val hidden = HiddenCats.list.toSet()
                val g = all.filter { it.kind == Kind.LIVE }.groupingBy { it.group }.eachCount()
                RemoteLogic.arr(g.entries.sortedBy { it.key.lowercase() }.map { "{\"g\":" + RemoteLogic.q(it.key) + ",\"n\":" + it.value + ",\"h\":" + (it.key in hidden) + "}" })
            }
            "hide" -> {
                val c = appCtx ?: return null
                val g = q["g"] ?: return null
                val hide = q["h"] == "1"
                main.post { if (hide) HiddenCats.hide(c, g) else HiddenCats.show(c, g) }
                "{\"ok\":true}"
            }
            // Favorite live channels (same favorites as on the TV)
            "favs" -> {
                val byId = all.associateBy { it.id }
                RemoteLogic.arr(Library.favs.toList().mapNotNull { byId[it] }.filter { it.kind == Kind.LIVE }.take(CHANNEL_LIMIT).map(::liveJson))
            }
            // Toggle a live favorite from the phone
            "fav" -> {
                val id = q["id"] ?: return null
                val c = appCtx ?: return null
                if (all.none { it.id == id && it.kind == Kind.LIVE }) return null
                // T-591 (S15-16): the answer is the state after the change; before, it depended on which thread was faster
                val on = onMain(!Library.isFav(id)) { Library.toggleFav(c, id); Library.isFav(id) }
                "{\"ok\":true,\"f\":$on}"
            }
            // The user's own channel lists (created on the TV)
            "lists" -> RemoteLogic.arr(ChannelLists.lists.map { "{\"i\":" + it.id + ",\"g\":" + RemoteLogic.q(it.name) + ",\"n\":" + it.ids.size + "}" })
            "list" -> {
                val l = ChannelLists.lists.firstOrNull { it.id == q["i"]?.toIntOrNull() } ?: return null
                val byId = all.associateBy { it.id }
                RemoteLogic.arr(l.ids.mapNotNull { byId[it] }.filter { it.kind == Kind.LIVE }.take(CHANNEL_LIMIT).map(::liveJson))
            }
            "eps" -> {
                // T-108 (E20): database mode: a series found in the database but not in memory
                val i = all.firstOrNull { it.id == q["id"] && it.kind == Kind.SERIES }
                    ?: q["id"]?.let { DbMatch.byId(it, withEpisodes = true) }?.takeIf { it.kind == Kind.SERIES } ?: return null
                var full = LazySeries.full(i)
                // Series with a placeholder: fetch episodes now (this call does not run on the main thread)
                if (LazySeries.isStub(full)) {
                    val ctx = appCtx
                    if (ctx != null) kotlinx.coroutines.runBlocking { LazySeries.load(ctx, i) }?.let { full = it }
                }
                RemoteLogic.arr(full.episodes.take(EPISODE_LIMIT).map { RemoteLogic.episode(it.season, it.num, it.title) })
            }
            "play" -> {
                val id = q["id"] ?: return null
                if (all.none { it.id == id }) {
                    // T-108 (E20): database mode: a title found on the phone that is not in memory joins the window first;
                    // the TV starts it as soon as it is there (MainActivity waits for it in the list)
                    val c = appCtx ?: return null
                    val item = DbMatch.byId(id, withEpisodes = true) ?: return null
                    main.post { PlaylistStore.noteOpened(item); PlaylistStore.adopt(c, id) }
                }
                playReq = Play(id, q["s"]?.toIntOrNull() ?: 0, q["e"]?.toIntOrNull() ?: 0)
                "{\"ok\":true}"
            }
            // T-502: the input field the phone can type into, and what it typed
            "input" -> onMain(PhoneKeyboardLogic.NONE) { if (RemoteNav.current() == null) PhoneKeyboardLogic.NONE else fields.json() }
            "type" -> type(q)
            "ctl" -> control(q["c"].orEmpty(), q["v"].orEmpty())
            // T-160b: a key of the phone's remote tab (D-pad, Play/Pause, channel, mute, colour and area keys)
            "key" -> key(q)
            // T-160c: bindings of the colour keys, for the labels and the setup on the phone
            "ckeys" -> ckeysJson()
            // T-160c: assign one colour key slot from the phone ("s" = slot 0..7, "v" = binding as in ColourKeyLogic.parseSlot)
            "ckset" -> {
                val c = appCtx ?: return null
                val slot = q["s"]?.toIntOrNull()?.takeIf { it in 0 until ColourKeyLogic.SLOTS } ?: return null
                val b = ColourKeyLogic.parseSlot(q["v"]) ?: return null
                // A channel must exist in the loaded list
                if (b.action == ColourKeyLogic.Action.CHANNEL && all.none { it.id == b.arg && it.kind == Kind.LIVE }) return null
                onMain(false) { General.setColourKey(c, slot, b); true }
                ckeysJson()
            }
            // T-160d: browse movies and series: without "g" the categories, with "g" one page ("o" = cursor)
            "browse" -> {
                val c = appCtx ?: return null
                val kind = RemoteBrowse.kindOf(q["k"]) ?: return null
                val g = q["g"]
                if (g == null) RemoteBrowse.categories(c, kind) else RemoteBrowse.page(c, kind, g, q["o"].orEmpty(), ::itemJson)
            }
            "info" -> {
                val c = appCtx ?: return null
                RemoteBrowse.info(c, q["id"] ?: return null)
            }
            // Settings and Sports Hub on the phone (issues 17, 18, 20, 21)
            "pls", "plmain", "plren", "plcred", "pldel", "vcats", "vhide", "vfav", "vmove", "adult", "adultset", "langs", "setlang",
            "sport", "sleagues", "steams", "stfav", "spin", "swatch" -> {
                val c = appCtx ?: return null
                RemoteMore.handle(name, q, c, { f -> main.post { f() } }, { f -> onMain(false, f) })
            }
            "state" -> {
                val s = onMain(RemoteLogic.state(false, "", false, 0, 0, false)) {
                    val p = player
                    if (p == null) RemoteLogic.state(false, "", false, 0, 0, false)
                    else {
                        val dur = p.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
                        RemoteLogic.state(true, nowTitle, p.playWhenReady, p.currentPosition / 1000, dur / 1000, nowLive)
                    }
                }
                // T-382: picture and guide of the running title
                if (player == null) s else RemoteNow.extras(s, nowItem, nowLive)
            }
            // T-382: quick start bar: the last watched channels, then the favorites
            "quick" -> {
                val byId = PrivateCats.visible(all).filter { it.kind == Kind.LIVE }.associateBy { it.id }
                val ids = RemoteNowLogic.quickIds(History.ids.toList(), Library.favs.toList(), byId.keys)
                RemoteLogic.arr(ids.mapNotNull { byId[it] }.map(::liveJson))
            }
            // T-382: audio and subtitle tracks of the running title, and picking one
            "tracks" -> onMain("{\"idle\":true}") { player?.let { RemoteNow.tracks(it) } ?: "{\"idle\":true}" }
            "track" -> {
                val i = q["i"]?.toIntOrNull() ?: return null
                onMain("{\"idle\":true}") {
                    val p = player
                    if (p == null || !RemoteNow.select(p, q["t"].orEmpty(), i)) "{\"idle\":true}"
                    else { trackPick++; "{\"ok\":true}" }
                }
            }
            // T-506: online subtitle search for the running film or episode; the keys stay on the TV
            "subs" -> {
                val query = subQuery ?: return "{\"idle\":true}"
                val key = subKey
                if (!subLimit.allow()) return "{\"rate\":true}"
                val r = runBlocking { SubSearch.search(query) }
                val hits = r.hits.take(SUB_LIMIT)
                subFound = SubFound(key, query, hits)
                "{\"err\":" + RemoteLogic.q(r.error.orEmpty()) + ",\"hits\":" + RemoteLogic.arr(hits.map {
                    "{\"l\":" + RemoteLogic.q(SubSearchLogic.label(it)) + ",\"m\":" + RemoteLogic.q((if (it.hi) "CC · " else "") + it.provider) + "}"
                }) + "}"
            }
            "subget" -> {
                val c = appCtx ?: return null
                val found = subFound ?: return "{\"idle\":true}"
                // The next episode may have started since the search: its hits must not be stored for another title
                if (!SubPickLogic.stillRunning(found.key, subKey)) return "{\"changed\":true}"
                val hit = found.hits.getOrNull(q["i"]?.toIntOrNull() ?: -1) ?: return null
                if (!subGetLimit.allow()) return "{\"rate\":true}"
                val (sub, err) = runBlocking { SubSearch.download(c, found.key, hit, found.query.season, found.query.episode) }
                when {
                    sub == null -> "{\"err\":" + RemoteLogic.q(err.orEmpty()) + "}"
                    !SubPickLogic.stillRunning(found.key, subKey) -> "{\"changed\":true}"
                    else -> { main.post { subPick = SubPick(++subTick, found.key, sub) }; "{\"ok\":true}" }
                }
            }
            else -> null
        }
    }

    /** Name shown for a binding with an argument: the channel's title or the category name ("" for the others). */
    private fun bindingName(b: ColourKeyLogic.Binding): String = when (b.action) {
        ColourKeyLogic.Action.CHANNEL -> PlaylistStore.channels.firstOrNull { it.id == b.arg }?.title.orEmpty()
        ColourKeyLogic.Action.CATEGORY -> ColourKeyLogic.category(b)?.second.orEmpty()
        else -> ""
    }

    private fun ckeysJson(): String = RemoteLogic.colourKeys(General.colourKeys.map { it.wire to bindingName(it) })

    private val keyLimit = RemoteKeyLogic.Limiter()

    private val typeLimit = RemoteKeyLogic.Limiter()

    /** T-502: `POST /api/type` ([PhoneKeyboardLogic.type]); limited like the keys. The text is not logged. */
    private fun type(q: Map<String, String>): String? {
        if (!typeLimit.allow()) return "{\"ok\":false,\"rate\":true}"
        val r = onMain(PhoneKeyboardLogic.Typed(PhoneKeyboardLogic.GONE)) {
            if (RemoteNav.current() == null) PhoneKeyboardLogic.Typed(PhoneKeyboardLogic.GONE) else PhoneKeyboardLogic.type(fields, q)
        } ?: return null
        // A moment later, so the screen has taken over the text before its "Done" action reads it
        r.done?.let { id -> main.postDelayed({ fields.done(id) }, DONE_DELAY_MS) }
        return r.json
    }

    /**
     * T-160b: one key from the phone. Only known names; at most about 12 per second. Arrows, OK, Back, Play/Pause and the
     * channel keys go into the app window like the real remote; the other keys run an action ([RemoteNav.run]).
     * Nothing happens while the app is not in front (answer "bg").
     */
    private fun key(q: Map<String, String>): String? {
        val k = RemoteKeyLogic.parse(q["k"]) ?: return null
        if (!keyLimit.allow()) return "{\"ok\":false,\"rate\":true}"
        val bg = "{\"idle\":true,\"bg\":true}"
        return onMain(bg) {
            val a = RemoteNav.current() ?: return@onMain bg
            when {
                k.injected -> RemoteNav.press(a, k, RemoteKeyLogic.repeat(q["r"]))
                k.colour >= 0 -> RemoteNav.run(a, General.colourKeys[ColourKeyLogic.slot(k.colour, q["hold"] == "1")])
                else -> RemoteKeyLogic.areaAction(k)?.let { RemoteNav.run(a, ColourKeyLogic.Binding(it)) }
            }
            "{\"ok\":true}"
        }
    }

    private fun control(c: String, v: String): String {
        val idle = "{\"idle\":true}"
        when (c) {
            "stop" -> { if (player == null) return idle; closeTick++ }
            "pause" -> if (!onMain(false) { player?.let { it.playWhenReady = !it.playWhenReady; true } ?: false }) return idle
            "skip" -> {
                val d = RemoteLogic.clampSkip(v.toIntOrNull() ?: 0) * 1000L
                if (!onMain(false) {
                    val p = player
                    if (p == null) false
                    else {
                        val to = (p.currentPosition + d).coerceAtLeast(0)
                        val dur = p.duration
                        p.seekTo(if (dur != C.TIME_UNSET && dur > 0) to.coerceAtMost(dur) else to)
                        true
                    }
                }) return idle
            }
            // T-382: the seek bar of the phone, "v" = position in seconds
            "seek" -> if (!onMain(false) {
                    val p = player
                    val to = if (p == null || nowLive) null else RemoteNowLogic.seekMs(v.toLongOrNull(), p.duration.takeIf { it != C.TIME_UNSET } ?: 0L)
                    if (p != null && to != null) p.seekTo(to)
                    to != null
                }) return idle
            "vol" -> {
                val am = appCtx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    if ((v.toIntOrNull() ?: 1) < 0) AudioManager.ADJUST_LOWER else AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI
                )
            }
        }
        return "{\"ok\":true}"
    }

    private const val DONE_DELAY_MS = 120L
    private const val SUB_LIMIT = 30
    private const val LIMIT = 60
    private const val CHANNEL_LIMIT = 800
    private const val EPISODE_LIMIT = 5000
}
