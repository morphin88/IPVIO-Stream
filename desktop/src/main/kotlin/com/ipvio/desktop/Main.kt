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
    var source by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(Kind.LIVE) }
    var all by remember { mutableStateOf<List<Item>>(emptyList()) }
    var status by remember { mutableStateOf("Paste an M3U address or a file path, then press Load.") }
    var busy by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<Item?>(null) }
    val shown = remember(all, kind, query) { PlaylistSource.filter(all, kind, query) }
    val vlc = player.getOrNull()

    Row(Modifier.fillMaxSize().background(BG)) {
        Column(Modifier.width(380.dp).fillMaxHeight().background(PANEL).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(source, "M3U address or file path") { source = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Chip(if (busy) "Loading…" else "Load", on = true) {
                    if (!busy && source.isNotBlank()) {
                        busy = true; status = "Loading…"
                        scope.launch {
                            status = try {
                                all = PlaylistSource.load(source)
                                "${all.size} entries"
                            } catch (e: Exception) {
                                PlaylistLogic.friendlyError(e)
                            }
                            busy = false
                        }
                    }
                }
                Kind.entries.filter { it != Kind.SERIES }.forEach { k -> Chip(k.displayName, kind == k) { kind = k } }
            }
            Field(query, "Search") { query = it }
            BasicText(status, style = DIM)
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.id + it.url }) { it ->
                    val sel = current === it
                    Box(Modifier.fillMaxWidth().background(if (sel) ACCENT else PANEL).clickable {
                        current = it
                        if (vlc != null) { vlc.play(it.url); status = it.title } else status = "No video engine: " + (player.exceptionOrNull()?.message ?: "libVLC not found")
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
