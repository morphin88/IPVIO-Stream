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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import com.ipvio.stream.PlaylistLogic
import com.ipvio.stream.StalkerApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BG = Color(0xFF14161A)
private val PANEL = Color(0xFF1E2127)
private val ACCENT = Color(0xFF3D8BFF)
private val TEXT = TextStyle(color = Color(0xFFE8EAED), fontSize = 14.sp)
private val DIM = TextStyle(color = Color(0xFF9AA0A6), fontSize = 12.sp)

fun main() = application {
    VlcLocator.prepare()
    val player = remember { runCatching { VlcPlayer() } }
    Window(
        onCloseRequest = { player.getOrNull()?.release(); exitApplication() },
        title = "IPVIO Stream Desktop",
        state = rememberWindowState(width = 1280.dp, height = 760.dp)
    ) { App(player) }
}

@Composable
private fun Field(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    Box(modifier.background(BG).padding(horizontal = 10.dp, vertical = 8.dp)) {
        if (value.isEmpty()) BasicText(hint, style = DIM)
        BasicTextField(value, onChange, textStyle = TEXT, singleLine = true, cursorBrush = SolidColor(ACCENT), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.background(if (on) ACCENT else BG).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)) {
        BasicText(label, style = TEXT)
    }
}

@Composable
private fun App(player: Result<VlcPlayer>) {
    val scope = rememberCoroutineScope()
    var stalker by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf("") }
    var portal by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var sn by remember { mutableStateOf("") }
    var id1 by remember { mutableStateOf("") }
    var id2 by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(Kind.LIVE) }
    var all by remember { mutableStateOf<List<Item>>(emptyList()) }
    var status by remember { mutableStateOf("Paste an M3U address or a file path, then press Load.") }
    var busy by remember { mutableStateOf(false) }
    var bgSubs by remember { mutableStateOf(true) }
    var current by remember { mutableStateOf<Item?>(null) }
    val shown = remember(all, kind, query) { PlaylistSource.filter(all, kind, query) }
    val vlc = player.getOrNull()

    fun run(first: String, job: suspend () -> List<Item>) {
        if (busy) return
        busy = true; status = first
        scope.launch {
            status = try {
                all = job()
                "${all.size} entries"
            } catch (e: Exception) {
                PlaylistLogic.friendlyError(e)
            }
            busy = false
        }
    }

    Row(Modifier.fillMaxSize().background(BG)) {
        Column(Modifier.width(380.dp).fillMaxHeight().background(PANEL).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("M3U", !stalker) { stalker = false }
                Chip("Stalker portal", stalker) { stalker = true }
            }
            if (!stalker) {
                Field(source, "M3U address or file path") { source = it }
                Chip(if (busy) "Loading…" else "Load", on = true) {
                    if (source.isNotBlank()) run("Loading…") { PlaylistSource.load(source) }
                }
            } else {
                Field(portal, "Portal address") { portal = it }
                Field(mac, "MAC address (00:1A:79:…)") { mac = it }
                Field(sn, "Serial number (optional)") { sn = it }
                Field(id1, "Device ID (optional)") { id1 = it }
                Field(id2, "Device ID 2 (optional)") { id2 = it }
                Chip(if (busy) "Connecting…" else "Connect", on = true) {
                    val src = StalkerSource.source(portal, mac, sn, id1, id2)
                    if (src == null) status = "Portal address and MAC address are needed (e.g. 00:1A:79:12:34:56)."
                    else run("Connecting…") { StalkerSource.load(src) { status = it } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kind.entries.filter { it != Kind.SERIES }.forEach { k -> Chip(k.displayName, kind == k) { kind = k } }
                Chip(if (bgSubs) "BG subtitles: on" else "BG subtitles: off", bgSubs) { bgSubs = !bgSubs }
            }
            Field(query, "Search") { query = it }
            BasicText(status, style = DIM)
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.id + it.url }) { it ->
                    val sel = current === it
                    Box(Modifier.fillMaxWidth().background(if (sel) ACCENT else PANEL).clickable {
                        current = it
                        if (vlc == null) {
                            status = "No video engine: " + (player.exceptionOrNull()?.message ?: "libVLC not found")
                        } else scope.launch {
                            status = "Starting " + it.title + "…"
                            val addr = try { StalkerSource.address(it.url) } catch (e: Exception) { null }
                            if (addr == null) status = "The portal gave no play address. " + StalkerApi.lastDetail
                            else {
                                vlc.play(addr); status = it.title
                                if (bgSubs && it.kind == Kind.MOVIE) {
                                    val item = it
                                    status = item.title + " · searching Bulgarian subtitles…"
                                    val out = BgSubtitles.find(item, BgSubtitles.defaultDir())
                                    out.found?.let { f -> delay(1500); vlc.addSubtitle(f.file) }
                                    status = item.title + " · " + out.message
                                }
                            }
                        }
                    }.padding(horizontal = 8.dp, vertical = 7.dp)) { BasicText(it.title, style = TEXT, maxLines = 1) }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().background(Color.Black), contentAlignment = Alignment.Center) {
            if (vlc != null) SwingPanel(factory = { vlc.component }, modifier = Modifier.fillMaxSize())
            else BasicText("libVLC was not found. Put a portable VLC folder named \"vlc\" next to the app, or set IPVIO_VLC_DIR.", style = DIM)
        }
    }
}
