package com.ipvio.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ipvio.stream.Config
import com.ipvio.stream.dayLabel
import com.ipvio.stream.hhmm
import androidx.compose.ui.res.painterResource
import com.ipvio.stream.BrandMark
import com.ipvio.stream.R
import com.ipvio.stream.Episode
import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import com.ipvio.stream.PlaylistLogic
import com.ipvio.stream.StalkerApi
import com.ipvio.stream.PlaylistStore
import com.ipvio.stream.StalkerLogic
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.ipvio.stream.BgSubLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private val BG = Color(0xFF0B0F19)
private val PANEL = Color(0xFF141A2A)
private val FIELD = Color(0xFF1B2236)
private val ACCENT = Color(0xFF4ADE80)   // IPVIO green, as in the TV app
private val TEXT = TextStyle(color = Color(0xFFE8EAED), fontSize = 14.sp)
private val DIM = TextStyle(color = Color(0xFF9AA0A6), fontSize = 12.sp)

fun main() = application {
    VlcLocator.prepare()
    val player = remember { runCatching { VlcPlayer() } }
    val winState = rememberWindowState(width = 1280.dp, height = 760.dp)
    var pip by remember { mutableStateOf(false) }
    var beforePip by remember { mutableStateOf<DpSize?>(null) }
    // picture in picture: a small window in the bottom right corner that stays on top of other windows
    val setPip: (Boolean) -> Unit = { on ->
        if (on) {
            beforePip = winState.size
            winState.placement = androidx.compose.ui.window.WindowPlacement.Floating
            winState.size = DpSize(480.dp, 300.dp)
            val sc = java.awt.Toolkit.getDefaultToolkit().screenSize
            winState.position = WindowPosition((sc.width - 520).dp, (sc.height - 420).dp)
        } else beforePip?.let { winState.size = it }
        pip = on
    }
    Window(
        alwaysOnTop = pip,
        onCloseRequest = { quitNow { player.getOrNull()?.release() } },
        title = "IPVIO Stream Desktop",
        icon = painterResource(R.drawable.ic_brand_mark),
        state = winState,
        onKeyEvent = { KeyNav.onKey(it) }
    ) { KeyNavHost { App(player, winState, pip, setPip, window) } }
}

@Composable
private fun Field(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(FIELD).padding(horizontal = 14.dp, vertical = 11.dp)) {
        if (value.isEmpty()) BasicText(hint, style = DIM)
        BasicTextField(value, onChange, textStyle = TEXT, singleLine = true, cursorBrush = SolidColor(ACCENT), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) ACCENT else FIELD).kbFocus(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        BasicText(label, style = if (on) TEXT.copy(color = BG) else TEXT)
    }
}

@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private fun App(player: Result<VlcPlayer>, winState: androidx.compose.ui.window.WindowState, pip: Boolean, onPip: (Boolean) -> Unit, window: java.awt.Window) {
    // Full screen: a window without a frame over the whole screen (WinFullscreen); the Compose placement only as a fallback
    fun setFull(on: Boolean) {
        if (!on) {
            if (WinFullscreen.on) WinFullscreen.set(window, false)
            else if (winState.placement == androidx.compose.ui.window.WindowPlacement.Fullscreen) winState.placement = androidx.compose.ui.window.WindowPlacement.Floating
            return
        }
        if (!WinFullscreen.set(window, true)) winState.placement = androidx.compose.ui.window.WindowPlacement.Fullscreen
    }
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(0) } // 0 = M3U, 1 = Stalker, 2 = saved
    var source by remember { mutableStateOf("") }
    var portal by remember { mutableStateOf("") }
    var xServer by remember { mutableStateOf("") }
    var xUser by remember { mutableStateOf("") }
    var xPass by remember { mutableStateOf("") }
    var listName by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var sn by remember { mutableStateOf("") }
    var id1 by remember { mutableStateOf("") }
    var id2 by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(Kind.LIVE) }
    var all by remember { mutableStateOf<List<Item>>(emptyList()) }
    var saved by remember { mutableStateOf(SavedLists.read()) }
    var status by remember { mutableStateOf("Paste an M3U address or a file path, then press Load.") }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SavedLists.Saved?>(null) }
    var upd by remember { mutableStateOf(UpdateUi("Installed " + DesktopUpdate.current())) }
    var autoUpd by remember { mutableStateOf(DesktopPrefs.autoUpdate) }
    var bgSubs by remember { mutableStateOf(DesktopPrefs.bgSubs) }
    var subSource by remember { mutableStateOf(DesktopPrefs.subSource) }
    var lastSub by remember { mutableStateOf<Triple<Item, Int, Int>?>(null) }
    var lastKey by remember { mutableStateOf("") }
    val nav = remember { ShellNav() }
    var favs by remember { mutableStateOf(DesktopPrefs.favs) }
    var recent by remember { mutableStateOf(DesktopPrefs.recent) }
    var bufferMs by remember { mutableStateOf(DesktopPrefs.bufferMs) }
    var ctx by remember { mutableStateOf<List<Item>>(emptyList()) }   // the group of the playing channel: for previous / next
    var openLast by remember { mutableStateOf(DesktopPrefs.openLast) }
    var current by remember { mutableStateOf<Item?>(null) }
    var openSeries by remember { mutableStateOf<Item?>(null) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    val shown = remember(all, kind, query) { PlaylistSource.filter(all, kind, query) }
    val vlc = player.getOrNull()
    var controlsOn by remember { mutableStateOf(true) }
    var trackPanel by remember { mutableStateOf<String?>(null) }
    var trackList by remember { mutableStateOf<List<VlcPlayer.Track>>(emptyList()) }
    var trackCurrent by remember { mutableStateOf(-1) }
    var skipSec by remember { mutableStateOf(10) }
    var clock by remember { mutableStateOf("") }
    // a failure on the list screen (nothing opens): shown at the bottom for a while, and written to last-error.txt
    var toast by remember { mutableStateOf("") }
    LaunchedEffect(toast) { if (toast.isNotBlank()) { delay(20_000); toast = "" } }
    fun fail(msg: String) {
        toast = msg
        runCatching {
            val d = java.io.File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "IPVIO Stream Desktop"); d.mkdirs()
            java.io.File(d, "last-error.txt").writeText(java.time.LocalDateTime.now().toString() + "\n" + msg)
        }
    }
    LaunchedEffect(vlc) { vlc?.onClick = { controlsOn = !controlsOn } }
    var optAudio by remember { mutableStateOf<List<VlcPlayer.Track>>(emptyList()) }
    var optVideo by remember { mutableStateOf<List<VlcPlayer.Track>>(emptyList()) }
    var audioCur by remember { mutableStateOf(-1) }
    var videoCur by remember { mutableStateOf(-1) }
    fun loadTracks(kind: String) {
        if (kind == "options") {
            optAudio = runCatching { vlc?.tracks("audio").orEmpty() }.getOrDefault(emptyList())
            optVideo = runCatching { vlc?.tracks("video").orEmpty() }.getOrDefault(emptyList())
            audioCur = runCatching { vlc?.currentTrack("audio") ?: -1 }.getOrDefault(-1)
            videoCur = runCatching { vlc?.currentTrack("video") ?: -1 }.getOrDefault(-1)
            return
        }
        trackList = runCatching { vlc?.tracks(kind).orEmpty() }.getOrDefault(emptyList())
        trackCurrent = runCatching { vlc?.currentTrack(kind) ?: -1 }.getOrDefault(-1)
    }
    fun openTracks(kind: String) {
        if (trackPanel == kind) { trackPanel = null; return }
        trackPanel = kind
        loadTracks(kind)
    }
    // a live stream reports its audio and subtitle tracks late: while a list is open it is read again every 2 seconds
    LaunchedEffect(trackPanel, vlc) {
        val k = trackPanel ?: return@LaunchedEffect
        while (true) { delay(2000); loadTracks(k) }
    }
    // 0 = add a playlist, 1 = browse (TV app look), 2 = playing, 3 = episodes of a series
    // With a saved list (and "Open the last list at start" on) the app opens at once on the normal screen and the list loads
    // in the background; without one, the add-playlist page shows.
    var screen by remember { mutableStateOf(if (DesktopPrefs.openLast && saved.isNotEmpty()) 1 else 0) }
    LaunchedEffect(screen) { while (screen == 2 && vlc != null) { clock = runCatching { vlc.clock() }.getOrDefault(""); delay(1000) } }
    var searching by remember { mutableStateOf(false) }
    var tmdb by remember { Config.init(android.content.Context()); mutableStateOf(if (Config.tmdbOwn) Config.TMDB_KEY else "") }
    var keySaved by remember { mutableStateOf(Config.tmdbOwn) }
    // Bulgarian subtitles drawn by the app under the picture: the lines of the attached file and the one that is on now
    var subCues by remember { mutableStateOf<List<SrtCues.Cue>>(emptyList()) }
    var subLine by remember { mutableStateOf("") }
    var ownSubOn by remember { mutableStateOf(true) }
    // what the subtitle search is doing, shown under the player and in the subtitle menu
    var subStatus by remember { mutableStateOf("") }
    fun subSummary(out: BgSubtitles.Outcome, cues: Int): String =
        if (out.found != null) "Subtitles: found, " + out.message.removePrefix("Bulgarian subtitles: ") + " ($cues lines)"
        else "Subtitles: not found. " + out.message
    fun attachSub(v: VlcPlayer, f: java.io.File) {
        val cues = runCatching { SrtCues.parse(f.readText()) }.getOrDefault(emptyList())
        subCues = cues; ownSubOn = cues.isNotEmpty()
        v.addSubtitle(f, select = cues.isEmpty())
    }
    LaunchedEffect(subCues, ownSubOn) {
        while (subCues.isNotEmpty() && ownSubOn) {
            subLine = runCatching { vlc?.let { SrtCues.at(subCues, it.timeMs() - it.delayMs) } }.getOrNull().orEmpty()
            delay(120)
        }
        subLine = ""
    }

    fun load(first: String, login: SavedLists.Saved?, job: suspend () -> List<Item>) {
        if (busy) return
        busy = true; status = first; openSeries = null
        scope.launch {
            status = try {
                all = job()
                if (login != null) {
                    // an address that was edited replaces the old one (and its kept copy)
                    editing?.let { old -> saved = saved.filterNot { it.kind == old.kind && it.value == old.value }; ListCache.delete(old); editing = null }
                    saved = SavedLists.upsert(saved, login); SavedLists.write(saved)
                    // kept on disk: the next start opens this list at once instead of fetching it again
                    val keep = all
                    withContext(Dispatchers.IO) { ListCache.write(login, keep) }
                }
                screen = if (all.isNotEmpty()) 1 else 0
                "${all.size} entries"
            } catch (e: Exception) {
                EnglishText.of(PlaylistLogic.friendlyError(e))
            }
            busy = false
        }
    }

    /**
     * Opens a saved list. From the copy on disk when there is one (no network, nothing fetched again); [reload] fetches it
     * again from the address. A list entered the first time always comes from the network.
     */
    fun loadSaved(s: SavedLists.Saved, reload: Boolean = false) {
        if (busy) return
        if (!reload) {
            busy = true; status = "Opening …"; openSeries = null
            scope.launch {
                val cached = withContext(Dispatchers.IO) { ListCache.read(s) }
                busy = false
                if (cached != null) {
                    // a portal entry needs its login known to the shared code for the play address (no network here)
                    if (s.kind == SavedLists.STALKER) StalkerLogic.parse(s.value)?.let { PlaylistStore.register(it.encode()) }
                    all = cached; screen = 1; status = "${cached.size} entries (kept from the last visit)"
                } else loadSaved(s, reload = true)
            }
            return
        }
        if (s.kind == SavedLists.STALKER) {
            val src = StalkerLogic.parse(s.value)
            if (src == null) status = "This saved portal login cannot be read."
            else load("Connecting…", s) { StalkerSource.load(src) { status = english(it) } }
        } else load("Loading…", s) { PlaylistSource.load(s.value) }
    }

    /** [sub] = the entry to search subtitles for (null = none, e.g. live TV); [season]/[episode] for a series. */
    fun play(title: String, url: String, sub: Item?, season: Int, episode: Int, full: Boolean = true) {
        if (vlc == null) {
            status = "No video engine: " + (player.exceptionOrNull()?.message ?: "libVLC not found")
            fail(status)
            return
        }
        scope.launch {
            status = "Starting $title…"
            val addr = try { StalkerSource.address(url) } catch (e: Exception) { null }
            if (addr == null) { status = "The portal gave no play address. " + StalkerApi.lastDetail; fail("Cannot open \"$title\": " + status); return@launch }
            // an entry of the provider that only holds the place of an event ("NO EVENT", address http://HOST/) has no stream
            if (PlaylistLogicDesk.isPlaceholder(addr)) {
                status = "\"$title\" is only a placeholder of the provider: its address is just \"${addr.trim()}\", so there is no stream to play. It works only when the provider fills in a real address (an event is on)."
                if (full) screen = 2
                return@launch
            }
            // the player page opens at once, so a failure is visible there instead of nothing happening
            if (full) screen = 2
            status = title
            val ua = if (StalkerSource.isPortalAddress(url)) StalkerLogic.UA else null
            var probed = false
            vlc.onState = { s ->
                status = "$title · $s"
                if (s.startsWith("ERROR") && !probed) {
                    probed = true
                    scope.launch {
                        // two fresh addresses (portal addresses may work only once): asked plainly, and with the headers of the portal login
                        val d = withContext(Dispatchers.IO) {
                            val a1 = StalkerSource.address(url) ?: addr
                            val plain = StreamProbe.describe(a1, ua)
                            val src = StalkerSource.sourceFor(url)
                            if (src == null) plain else {
                                val a2 = StalkerSource.address(url) ?: addr
                                val full = StreamProbe.describe(a2, ua, mapOf("Cookie" to StalkerLogic.cookie(src.mac), "X-User-Agent" to com.ipvio.stream.StalkerModelLogic.xUserAgent(src.model), "Referer" to src.portal))
                                "plain: $plain · with portal headers: $full"
                            }
                        }
                        status = "$title · $s · the server answers: $d"
                        fail(status)
                    }
                }
            }
            vlc.fresh = if (StalkerSource.isPortalAddress(url)) ({ kotlinx.coroutines.runBlocking { StalkerSource.address(url) } }) else null
            // libVLC can only draw into a panel that is already on screen: wait (at most 3 s) until the player page has shown it
            var waited = 0
            while (!vlc.component.isDisplayable && waited < 60) { delay(50); waited++ }
            subCues = emptyList(); subLine = ""
            var started = false
            for (attempt in 1..3) {
                try { vlc.play(addr, bufferMs, ua); started = true; break } catch (e: Throwable) {
                    status = "Cannot play: " + (e.message ?: e.javaClass.simpleName)
                    delay(600)
                }
            }
            if (!started) return@launch
            lastSub = sub?.let { Triple(it, season, episode) }; lastKey = url
            if (sub == null) subStatus = ""   // a channel: nothing to search for
            else if (!bgSubs) subStatus = "Subtitles: search at start is off (CC, then pick a site)"
            if (bgSubs && sub != null) {
                status = "$title · searching Bulgarian subtitles…"
                subStatus = "Subtitles: searching (" + subSourceName(subSource) + ")…"
                val out = BgSubtitles.find(sub, BgSubtitles.defaultDir(), season, episode, url, subSource)
                out.found?.let { f -> delay(1500); attachSub(vlc, f.file) }
                val cues = out.found?.file?.let { f -> runCatching { "-->".toRegex().findAll(f.readText()).count() }.getOrDefault(0) } ?: 0
                status = "$title · " + out.message + if (out.found != null) " ($cues lines)" else ""
                subStatus = subSummary(out, cues)
            }
        }
    }

    /** Opens the add page filled in with a saved address; loading it replaces the saved one. */
    fun editSaved(s: SavedLists.Saved) {
        editing = s
        if (s.kind == SavedLists.STALKER) {
            val src = StalkerLogic.parse(s.value)
            if (src == null) { status = "This saved portal login cannot be read."; editing = null; return }
            portal = src.portal; mac = src.mac; sn = src.sn; id1 = src.id1; id2 = src.id2; mode = 1
        } else if (s.kind == SavedLists.XTREAM && XtreamLogic.parse(s.value) != null) {
            val x = XtreamLogic.parse(s.value)!!
            xServer = x.server; xUser = x.user; xPass = x.pass; mode = 3
        } else { source = s.value; mode = 0 }
        listName = s.name
        status = "Change the address and press " + (if (mode == 1) "Connect" else "Load") + "; the old one is replaced."
        screen = 0
    }

    /** Asks GitHub for a newer version; [silent] = the automatic check at start (only a toast when one exists). */
    fun checkUpdate(silent: Boolean) {
        if (upd.busy) return
        upd = upd.copy(busy = true, text = "Checking GitHub …")
        scope.launch {
            val r = withContext(Dispatchers.IO) { DesktopUpdate.check() }
            upd = r
            if (silent && r.release != null) toast = "New version ${r.release.version} is available: Settings → Updates."
        }
    }

    /** Downloads the newest installer from GitHub, closes the app, installs and starts it again. */
    fun installUpdate() {
        val rel = upd.release ?: return
        if (upd.busy) return
        upd = upd.copy(busy = true, text = "Downloading ${rel.version} …")
        scope.launch {
            val f = withContext(Dispatchers.IO) { DesktopUpdate.download(rel) { p -> upd = upd.copy(text = "Downloading ${rel.version} … $p %") } }
            if (f == null) { upd = upd.copy(busy = false, text = "The download failed or the file was not the expected installer. Try again."); return@launch }
            upd = upd.copy(text = "Installing ${rel.version}; the app closes and starts again …")
            val ok = withContext(Dispatchers.IO) { DesktopUpdate.installAndExit(f) }
            if (!ok) upd = upd.copy(busy = false, text = "Downloaded to ${f.absolutePath}. Automatic install works on Windows only.")
        }
    }

    LaunchedEffect(Unit) { if (autoUpd) { delay(5000); checkUpdate(true) } }

    /** Lets the user pick a subtitle file; it is converted to UTF-8 and shown on the running video. */
    fun loadSubFile() {
        val v = vlc ?: return
        scope.launch(Dispatchers.IO) {
            val dlg = java.awt.FileDialog(null as java.awt.Frame?, "Load subtitles", java.awt.FileDialog.LOAD)
            dlg.setFilenameFilter { _, n -> n.lowercase().let { it.endsWith(".srt") || it.endsWith(".ass") || it.endsWith(".ssa") || it.endsWith(".vtt") || it.endsWith(".sub") } }
            dlg.isVisible = true
            val f = dlg.file?.let { java.io.File(dlg.directory, it) } ?: return@launch
            try {
                val text = BgSubLogic.decode(f.readBytes(), true)
                val dir = BgSubtitles.defaultDir(); dir.mkdirs()
                val out = java.io.File(dir, "manual_" + Integer.toHexString(f.absolutePath.hashCode()) + "." + f.extension.lowercase().ifBlank { "srt" })
                out.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + text.removePrefix("\uFEFF").toByteArray(Charsets.UTF_8))
                attachSub(v, out)
                toast = "Subtitles loaded: " + f.name
            } catch (e: Exception) { toast = "Could not load the subtitle file: " + (e.message ?: e.javaClass.simpleName) }
        }
    }

    /** Searches the subtitles again (after changing the source) and attaches the result to the running video. */
    fun findSubs() {
        val v = vlc ?: return
        val (it0, se, ep) = lastSub ?: run { toast = "Nothing to search subtitles for here."; return }
        scope.launch {
            toast = "Searching subtitles (${subSourceName(subSource)})…"
            subStatus = "Subtitles: searching (" + subSourceName(subSource) + ")…"
            val out = BgSubtitles.find(it0, BgSubtitles.defaultDir(), se, ep, lastKey, subSource)
            out.found?.let { f -> attachSub(v, f.file) }
            val cues = out.found?.file?.let { f -> runCatching { "-->".toRegex().findAll(f.readText()).count() }.getOrDefault(0) } ?: 0
            subStatus = subSummary(out, cues)
            toast = out.message
        }
    }

    @Composable
    fun MenuBody(tp: String) {
        when (tp) {
            "sub" -> {
                BasicText("Subtitles", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                if (subStatus.isNotEmpty()) BasicText(subStatus, style = DIM)
                if (subCues.isNotEmpty()) Chip((if (ownSubOn) "✓ " else "") + "Bulgarian text under the picture", ownSubOn) { ownSubOn = !ownSubOn }
                if (trackList.none { it.id >= 0 }) BasicText("The stream has no subtitle track of its own (text in the picture is part of the video and cannot be switched off).", style = DIM)
                if (trackList.none { it.id < 0 }) Chip((if (trackCurrent < 0) "✓ " else "") + "Off", trackCurrent < 0) { vlc?.setTrack("sub", -1); trackCurrent = -1 }
                trackList.forEach { t -> Chip((if (t.id == trackCurrent) "✓ " else "") + t.name, t.id == trackCurrent) { vlc?.setTrack("sub", t.id); trackCurrent = t.id } }
                BasicText("Search online", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                listOf("auto", "subsbg", "unacs", "sab").forEach { k ->
                    Chip((if (subSource == k) "✓ " else "") + subSourceName(k), subSource == k) { subSource = k; DesktopPrefs.subSource = k; findSubs() }
                }
                Chip("Load from file…", false) { loadSubFile() }
                Chip(if (bgSubs) "Search at start: on" else "Search at start: off", bgSubs) { bgSubs = !bgSubs; DesktopPrefs.bgSubs = bgSubs }
                BasicText("Timing: ${vlc?.delayMs ?: 0} ms", style = DIM)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("−0.5 s", false) { vlc?.shiftSubtitles(-500); toast = "Subtitle delay ${vlc?.delayMs ?: 0} ms" }
                    Chip("+0.5 s", false) { vlc?.shiftSubtitles(500); toast = "Subtitle delay ${vlc?.delayMs ?: 0} ms" }
                }
            }
            "options" -> {
                BasicText("Audio track", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                if (optAudio.isEmpty()) BasicText("None reported yet.", style = DIM)
                optAudio.forEach { t -> Chip((if (t.id == audioCur) "✓ " else "") + t.name, t.id == audioCur) { vlc?.setTrack("audio", t.id); audioCur = t.id } }
                BasicText("Video track", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                if (optVideo.isEmpty()) BasicText("None reported yet.", style = DIM)
                optVideo.forEach { t -> Chip((if (t.id == videoCur) "✓ " else "") + t.name, t.id == videoCur) { vlc?.setTrack("video", t.id); videoCur = t.id } }
                BasicText("Skip step", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(5, 10, 30, 60).forEach { n -> Chip("$n s", skipSec == n) { skipSec = n } } }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Chip("5 min", skipSec == 300) { skipSec = 300 } }
                BasicText("Sound", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("🔊 −", false) { vlc?.let { it.setVolume(it.volume() - 10) } }
                    Chip("🔊 +", false) { vlc?.let { it.setVolume(it.volume() + 10) } }
                    Chip("Mute", false) { vlc?.toggleMute() }
                }
                BasicText("If a picture freezes or repeats", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                var hw by remember { mutableStateOf(DesktopPrefs.hwDecode) }
                var vc by remember { mutableStateOf(DesktopPrefs.vlcClock) }
                Chip(if (hw) "Hardware decoding: on" else "Hardware decoding: off", hw) { hw = !hw; DesktopPrefs.hwDecode = hw; vlc?.refresh() }
                Chip(if (vc) "Clock: VLC's own" else "Clock: app default", vc) { vc = !vc; DesktopPrefs.vlcClock = vc; vlc?.refresh() }
                Chip("↻ Refresh the stream", false) { vlc?.refresh() }
            }
            else -> {
                BasicText(if (tp == "audio") "Audio track" else "Video track", style = TEXT.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                if (trackList.isEmpty()) BasicText("None reported yet (the list refreshes by itself).", style = DIM)
                trackList.forEach { t -> Chip((if (t.id == trackCurrent) "✓ " else "") + t.name, t.id == trackCurrent) { vlc?.setTrack(tp, t.id); trackCurrent = t.id } }
            }
        }
    }

    // right click on the picture: the player menu (set again on every change so that it always sees the current state)
    SideEffect {
        val v = vlc ?: return@SideEffect
        v.onContext = { c, x, y ->
            PlayerMenu.show(v, c, x, y, MenuActions(
                toggleFull = { setFull(!(WinFullscreen.on || winState.placement == androidx.compose.ui.window.WindowPlacement.Fullscreen)) },
                stop = { v.stop() },
                back = { v.stop(); setFull(false); screen = if (openSeries != null) 3 else 1 },
                loadSubFile = { loadSubFile() },
                searchSubs = { k -> subSource = k; DesktopPrefs.subSource = k; findSubs() },
                say = { toast = it },
                downloader = {
                    val cur = current
                    SubtitleDialog.show(c, cur?.title.orEmpty(), cur?.year, BgSubtitles.defaultDir(), cur?.url.orEmpty()) { f, label ->
                        attachSub(v, f); subStatus = "Subtitles: found, $label"
                    }
                }
            ))
        }
    }

    fun openEpisodes(s: Item) {
        if (busy) return
        busy = true; status = "Loading episodes…"
        scope.launch {
            val l = try { SeriesSource.episodes(s) } catch (e: Exception) { null }
            busy = false
            if (l == null) status = "The portal gave no episodes."
            else { episodes = l; openSeries = s; screen = 3; status = "${s.title}: ${l.size} episodes" }
        }
    }

    // Like the TV app: the list used last opens by itself; the add-playlist page only shows when there is none
    LaunchedEffect(Unit) { if (openLast) saved.firstOrNull()?.let { loadSaved(it) } }

    fun toggleFav(i: Item) {
        favs = if (i.url in favs) favs - i.url else favs + i.url
        DesktopPrefs.favs = favs
    }

    var inlineLive by remember { mutableStateOf(false) }

    /** A channel chosen in the Live split view: plays in the preview beside the list, the page does not change. */
    fun previewPlay(it: Item) {
        current = it
        ctx = all.filter { x -> x.kind == it.kind && x.group == it.group }
        inlineLive = true
        play(it.title, it.url, null, 0, 0, full = false)
    }

    fun pick(it: Item) {
        current = it
        ctx = all.filter { x -> x.kind == it.kind && x.group == it.group }
        if (it.kind != Kind.LIVE) { recent = (listOf(it.url) + recent.filter { u -> u != it.url }).take(20); DesktopPrefs.recent = recent }
        when (it.kind) {
            Kind.SERIES -> openEpisodes(it)
            Kind.MOVIE -> play(it.title, it.url, it, 0, 0)
            else -> play(it.title, it.url, null, 0, 0)
        }
    }

    /** Previous / next channel of the same group while something plays (d = -1 or +1). */
    fun step(d: Int) {
        val i = ctx.indexOfFirst { x -> x.url == current?.url }
        if (i >= 0 && ctx.size > 1) pick(ctx[(i + d + ctx.size) % ctx.size])
    }
    val recentItems = remember(all, recent) { recent.mapNotNull { u -> all.firstOrNull { x -> x.url == u } } }
    val favItems = remember(all, favs) { all.filter { x -> x.url in favs }.take(60) }

    when (screen) {
        1 -> Column(Modifier.fillMaxSize().background(BG)) {
            TvShell(
                nav, all, recentItems, favItems, favs, ::toggleFav, query, onQuery = { query = it }, onProfile = { screen = 0 }, onPlay = ::pick, notice = if (busy) status else toast,
                live = LiveHooks(
                    current, ::previewPlay,
                    { mod -> if (vlc != null) SwingPanel(factory = { vlc.component }, modifier = mod) else BasicText("libVLC was not found.", style = DIM) },
                    {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayerPanel(vlc, skipSec, null, null, trackPanel == "sub", trackPanel == "options", { openTracks("sub") }, { openTracks("options") }, subStatus, trackPanel == "audio", { openTracks("audio") })
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Chip("■ Stop", false) { vlc?.stop() }
                                current?.let { c -> Chip(if (c.url in favs) "★ Favorite" else "☆ Favorite", c.url in favs) { toggleFav(c) } }
                                Chip("⤢ Full screen", false) { if (current != null) screen = 2 }
                                BasicText(status, style = DIM, modifier = Modifier.weight(1f), maxLines = 4)
                            }
                        }
                    },
                    { if (screen == 1 && inlineLive) { vlc?.stop(); inlineLive = false } },
                    menuOpen = trackPanel != null && screen == 1,
                    menu = { trackPanel?.let { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { MenuBody(it) } } },
                    onArchive = { ch, e, u -> inlineLive = true; play(ch.title + " · " + e.title + " " + dayLabel(e.start) + " " + hhmm(e.start), u, null, 0, 0, full = false) }
                ),
                settings = { mod ->
                    DesktopSettingsPage(
                        openLast, { openLast = it; DesktopPrefs.openLast = it },
                        bgSubs, { bgSubs = it; DesktopPrefs.bgSubs = it },
                        bufferMs, { bufferMs = it; DesktopPrefs.bufferMs = it },
                        tmdb, { tmdb = it; keySaved = false }, keySaved, { Config.save(android.content.Context(), tmdb, ""); keySaved = true },
                        saved, { loadSaved(it) }, { loadSaved(it, reload = true) }, { editSaved(it) }, { s -> saved = saved.filterNot { it === s }; SavedLists.write(saved); ListCache.delete(s) }, { editing = null; screen = 0 },
                        upd, { checkUpdate(false) }, { installUpdate() }, autoUpd, { autoUpd = it; DesktopPrefs.autoUpdate = it },
                        mod
                    )
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
        2 -> Column(Modifier.fillMaxSize().background(Color.Black)) {
            val full = WinFullscreen.on || winState.placement == androidx.compose.ui.window.WindowPlacement.Fullscreen
            // full screen: the bars hide and show again when the mouse touches the top edge
            var barShown by remember { mutableStateOf(true) }
            if (pip) Row(Modifier.fillMaxWidth().background(PANEL).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("⤢ Restore", false) { onPip(false) }
                Chip("✕ Close", false) { vlc?.stop(); onPip(false); screen = if (openSeries != null) 3 else 1 }
            } else {
                if (!full || barShown) Column(Modifier.onPointerEvent(PointerEventType.Exit) { if (full) barShown = false }) {
                    Row(Modifier.fillMaxWidth().background(PANEL).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Chip("← Back", false) {
                            vlc?.stop(); setFull(false)
                            screen = if (openSeries != null) 3 else 1
                        }
                        val cur = current
                        if (cur != null && cur.kind == Kind.LIVE && ctx.size > 1) {
                            Chip("◀ Prev", false) { step(-1) }
                            Chip("Next ▶", false) { step(1) }
                        }
                        if (cur != null) Chip(if (cur.url in favs) "★ Favorite" else "☆ Favorite", cur.url in favs) { toggleFav(cur) }
                        Chip(if (full) "⤡ Exit full screen" else "⤢ Full screen", full) {
                            setFull(!full)
                            barShown = false
                        }
                        Chip("PiP", false) { if (full) setFull(false); onPip(true) }
                        BasicText(status, style = DIM, modifier = Modifier.weight(1f), maxLines = 1)
                    }
                } else Box(Modifier.fillMaxWidth().height(8.dp).onPointerEvent(PointerEventType.Enter) { barShown = true })
            }
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (vlc != null) SwingPanel(factory = { vlc.component }, modifier = Modifier.fillMaxSize())
                    else BasicText("libVLC was not found. Put a portable VLC folder named \"vlc\" next to the app, or set IPVIO_VLC_DIR.", style = DIM)
                }
                // the track list sits beside the picture: a popup would be hidden behind the video surface
                val tp = trackPanel
                if (tp != null && !pip) Column(Modifier.width(280.dp).fillMaxHeight().background(PANEL).padding(10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MenuBody(tp)
                }
            }
            if (subCues.isNotEmpty() && ownSubOn && !pip) Box(Modifier.fillMaxWidth().height(72.dp).background(Color.Black), contentAlignment = Alignment.Center) {
                BasicText(subLine, style = TextStyle(color = Color.White, fontSize = 24.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center), maxLines = 2)
            }
            if (controlsOn && !pip && (!full || barShown)) {
                val cur2 = current
                val live2 = cur2 != null && cur2.kind == Kind.LIVE && ctx.size > 1
                PlayerPanel(vlc, skipSec, if (live2) ({ step(-1) }) else null, if (live2) ({ step(1) }) else null, trackPanel == "sub", trackPanel == "options", { openTracks("sub") }, { openTracks("options") }, subStatus, trackPanel == "audio", { openTracks("audio") })
            }
        }
        3 -> Column(Modifier.fillMaxSize().background(BG).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val series = openSeries
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Chip("← Back", false) { openSeries = null; screen = 1 }
                BasicText(series?.title ?: "", style = TEXT, maxLines = 1)
            }
            BasicText(status, style = DIM)
            if (series != null) LazyColumn(Modifier.fillMaxSize()) {
                items(episodes) { e ->
                    Box(Modifier.fillMaxWidth().background(PANEL).kbFocus().clickable { play(series.title + " " + SeriesSource.label(e), e.url, series, e.season, e.num) }
                        .padding(horizontal = 8.dp, vertical = 7.dp)) { BasicText(SeriesSource.label(e), style = TEXT, maxLines = 1) }
                }
            }
        }
        else -> Column(Modifier.fillMaxSize().background(BG), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.width(520.dp).fillMaxHeight().background(PANEL).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 14.dp)) {
                    BrandMark(Modifier.size(52.dp))
                    Column {
                        BasicText(if (editing != null) "Edit playlist" else "Add playlist", style = TEXT.copy(fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                        BasicText("M3U list, Xtream login or Stalker portal. Your lists are kept protected with your Windows account.", style = DIM)
                    }
                }
                if (all.isNotEmpty()) Chip("← Back to the list (${all.size} entries)", false) { screen = 1 }
                Field(tmdb, "TMDB key (optional: pictures and descriptions)") { tmdb = it; Config.save(android.content.Context(), it, "") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("M3U", mode == 0) { mode = 0 }
                Chip("Xtream", mode == 3) { mode = 3 }
                Chip("Stalker portal", mode == 1) { mode = 1 }
                Chip("Saved (${saved.size})", mode == 2) { mode = 2 }
            }
            if (mode != 2) Field(listName, "Name of the list (optional)") { listName = it }
            when (mode) {
                0 -> {
                    Field(source, "M3U address or file path") { source = it }
                    Chip(if (busy) "Loading…" else "Load", on = true) {
                        if (source.isNotBlank()) {
                            val s = source.trim()
                            // Only addresses are kept: a file path on this computer is not a login
                            val login = if (PlaylistSource.isUrl(s)) SavedLists.Saved(listName.trim().ifBlank { SavedLists.nameFor(SavedLists.M3U, s) }, SavedLists.M3U, s) else null
                            load("Loading…", login) { PlaylistSource.load(s) }
                        }
                    }
                }
                1 -> {
                    Field(portal, "Portal address") { portal = it }
                    Field(mac, "MAC address (00:1A:79:…)") { mac = it }
                    Field(sn, "Serial number (optional)") { sn = it }
                    Field(id1, "Device ID (optional)") { id1 = it }
                    Field(id2, "Device ID 2 (optional)") { id2 = it }
                    Chip(if (busy) "Connecting…" else "Connect", on = true) {
                        val src = StalkerSource.source(portal, mac, sn, id1, id2)
                        if (src == null) status = StalkerSource.problem(portal, mac) ?: "Portal address and MAC address are needed."
                        else {
                            val v = src.encode()
                            load("Connecting…", SavedLists.Saved(listName.trim().ifBlank { SavedLists.nameFor(SavedLists.STALKER, v) }, SavedLists.STALKER, v)) { StalkerSource.load(src) { status = english(it) } }
                        }
                    }
                }
                3 -> {
                    Field(xServer, "Server (http://host:port)") { xServer = it }
                    Field(xUser, "User name") { xUser = it }
                    Field(xPass, "Password") { xPass = it }
                    Chip(if (busy) "Loading…" else "Load", on = true) {
                        val u = XtreamLogic.m3uUrl(xServer, xUser, xPass)
                        if (u == null) status = "Server, user name and password are needed."
                        else load("Loading…", SavedLists.Saved(listName.trim().ifBlank { SavedLists.nameFor(SavedLists.XTREAM, u) }, SavedLists.XTREAM, u)) { PlaylistSource.load(u) }
                    }
                    BasicText("Live channels and movies of the server. Series are not included yet.", style = DIM)
                }
                else -> {
                    if (saved.isEmpty()) BasicText("Nothing saved yet. A list you load is kept here (protected with your Windows account).", style = DIM)
                    LazyColumn(Modifier.fillMaxWidth().height(180.dp)) {
                        items(saved, key = { it.kind + it.value }) { s ->
                            Row(Modifier.fillMaxWidth().background(PANEL), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f).kbFocus().clickable { loadSaved(s) }.padding(8.dp)) { BasicText(s.name, style = TEXT, maxLines = 1) }
                                Box(Modifier.clickable { saved = saved.filterNot { it === s }; SavedLists.write(saved) }.padding(8.dp)) { BasicText("✕", style = DIM) }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (bgSubs) "BG subtitles: on" else "BG subtitles: off", bgSubs) { bgSubs = !bgSubs }
            }
            BasicText(status, style = DIM)
            }
        }
    }
}

/** The shared portal code reports progress in German; show it in English (the repository text and the screen are English). */
private fun english(s: String): String = s
    .replace("Zugang wird geprüft", "Checking access")
    .replace("Sender werden geladen", "Loading channels")
    .replace("Kategorien werden geladen", "Loading categories")
    .replace("Kategorien werden erneut versucht", "Retrying categories")
    .replace("Portal antwortet nicht, neuer Versuch in", "Portal not answering, trying again in")

/** Name of a subtitle source choice as shown on the button. */
fun subSourceName(s: String): String = when (s) { "subsbg" -> "SubsBG"; "unacs" -> "Subsunacs"; "sab" -> "Sab.bz"; else -> "Auto (all)" }

@Composable
private fun RoundBtn(label: String, size: Int = 46, big: Boolean = false, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(if (big) Color(0xFFEDEDED) else if (on) ACCENT else Color(0x33FFFFFF)).kbFocus(CircleShape).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BasicText(label, style = TextStyle(color = if (big || on) BG else if (enabled) Color.White else Color(0x66FFFFFF), fontSize = if (big) 24.sp else 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
    }
}

/** The controls under the picture, like the TV app's player: seek bar with times, previous / back / play / forward / next, subtitles and options. */
@Composable
private fun PlayerPanel(vlc: VlcPlayer?, skip: Int, onPrev: (() -> Unit)?, onNext: (() -> Unit)?, subsOpen: Boolean, optsOpen: Boolean, onSubs: () -> Unit, onOpts: () -> Unit, subInfo: String = "", audioOpen: Boolean = false, onAudio: () -> Unit = {}) {
    var time by remember { mutableStateOf(0L) }
    var len by remember { mutableStateOf(0L) }
    var playing by remember { mutableStateOf(true) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var width by remember { mutableStateOf(1) }
    var vol by remember { mutableStateOf(100) }
    var muted by remember { mutableStateOf(false) }
    LaunchedEffect(vlc) {
        while (true) {
            if (vlc != null) {
                time = runCatching { vlc.timeMs() }.getOrDefault(0L)
                len = runCatching { vlc.lengthMs() }.getOrDefault(0L)
                playing = runCatching { vlc.isPlaying() }.getOrDefault(false)
                vol = runCatching { vlc.volume() }.getOrDefault(vol)
                muted = runCatching { vlc.isMuted() }.getOrDefault(false)
            }
            delay(400)
        }
    }
    val seekable = len > 0
    val frac = drag ?: if (seekable) (time.toFloat() / len).coerceIn(0f, 1f) else 0f
    val shown = if (seekable) (frac * len).toLong() else time
    fun t(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60) }
    val big = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
    Column(Modifier.fillMaxWidth().background(PANEL).padding(horizontal = 28.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.fillMaxWidth().height(22.dp).onSizeChanged { width = it.width.coerceAtLeast(1) }
                .pointerInput(len) { detectTapGestures { o -> if (len > 0) vlc?.seekTo((o.x / width * len).toLong()) } }
                .pointerInput(len) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> drag = (o.x / width).coerceIn(0f, 1f) },
                        onDragEnd = { drag?.let { f -> if (len > 0) vlc?.seekTo((f * len).toLong()) }; drag = null },
                        onDragCancel = { drag = null }
                    ) { change, _ -> drag = (change.position.x / width).coerceIn(0f, 1f) }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x40FFFFFF)))
            Box(Modifier.fillMaxWidth(frac).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White))
            if (seekable) Box(Modifier.offset { IntOffset((frac * width).toInt() - 8, 0) }.size(16.dp).clip(CircleShape).background(Color.White))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(t(shown), style = big)
            BasicText(if (seekable) "−" + t(len - shown) else "LIVE", style = big)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RoundBtn("⏮", enabled = onPrev != null) { onPrev?.invoke() }
            RoundBtn("−$skip", enabled = seekable) { vlc?.skip(-skip * 1000L) }
            RoundBtn(if (playing) "⏸" else "▶", size = 64, big = true) { vlc?.togglePause() }
            RoundBtn("+$skip", enabled = seekable) { vlc?.skip(skip * 1000L) }
            RoundBtn("⏭", enabled = onNext != null) { onNext?.invoke() }
            Box(Modifier.weight(1f))
            // volume: − / + and the level (click the level to mute)
            RoundBtn("−") { vlc?.let { it.setVolume(it.volume() - 10); if (it.isMuted()) it.toggleMute() } }
            Box(Modifier.width(86.dp).clip(RoundedCornerShape(50)).background(if (muted) ACCENT else FIELD).kbFocus(RoundedCornerShape(50)).clickable { vlc?.toggleMute() }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                BasicText(if (muted) "🔇 Muted" else "🔊 $vol%", style = TextStyle(color = Color.White, fontSize = 15.sp))
            }
            RoundBtn("+") { vlc?.let { it.setVolume(it.volume() + 10); if (it.isMuted()) it.toggleMute() } }
            Box(Modifier.width(14.dp))
            RoundBtn("AUD", on = audioOpen) { onAudio() }
            RoundBtn("CC", on = subsOpen) { onSubs() }
            RoundBtn("⚙", on = optsOpen) { onOpts() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(if (playing) "Playing" else "Paused", style = DIM)
            if (subInfo.isNotEmpty()) BasicText(subInfo, style = DIM.copy(color = if (subInfo.startsWith("Subtitles: found")) Color(0xFF3DDC84) else DIM.color), maxLines = 2, modifier = Modifier.weight(1f).padding(horizontal = 16.dp))
            if (seekable) BasicText("Ends at " + java.text.SimpleDateFormat("h:mm a", java.util.Locale.ENGLISH).format(java.util.Date(System.currentTimeMillis() + (len - time))), style = DIM)
        }
    }
}


/**
 * Closing the window: libVLC can block for a long time while it frees a stalled stream, and the window then freezes grey.
 * The player is freed on its own thread; the process ends when that is done, or after two seconds at the latest.
 */
fun quitNow(freePlayer: () -> Unit) {
    Thread { try { Thread.sleep(2000) } finally { Runtime.getRuntime().halt(0) } }.apply { isDaemon = true }.start()
    Thread { try { freePlayer() } catch (_: Throwable) {} finally { Runtime.getRuntime().halt(0) } }.apply { isDaemon = true }.start()
}
