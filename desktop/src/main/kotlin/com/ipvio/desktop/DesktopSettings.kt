package com.ipvio.desktop

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Settings of the desktop app, kept in the app's own preferences file (`ipvio_desktop`). */
object DesktopPrefs {
    private fun p() = Context().getSharedPreferences("ipvio_desktop", 0)

    /** Open the list used last when the app starts (default: on). Off = the add-playlist page shows first. */
    var openLast: Boolean
        get() = p().getBoolean("open_last", true)
        set(v) { p().edit().putBoolean("open_last", v).apply() }

    /** Channels and titles as a plain list (true) or as tiles (false, default). */
    var listView: Boolean
        get() = p().getBoolean("list_view", false)
        set(v) { p().edit().putBoolean("list_view", v).apply() }

    /** Urls of the favourite channels and titles. */
    var favs: Set<String>
        get() = runCatching { org.json.JSONArray(p().getString("favs", "[]")).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } }.getOrDefault(emptySet())
        set(v) { p().edit().putString("favs", org.json.JSONArray(v.toList()).toString()).apply() }

    /** Urls of the movies and episodes played last, newest first (at most 20). */
    var recent: List<String>
        get() = runCatching { org.json.JSONArray(p().getString("recent", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrDefault(emptyList())
        set(v) { p().edit().putString("recent", org.json.JSONArray(v.take(20)).toString()).apply() }

    /** libVLC network buffer in milliseconds: 500 fast start, 2000 balanced (default), 5000 stable, 10000 maximum stability. */
    var bufferMs: Int
        get() = p().getInt("buffer_ms2", 2000)
        set(v) { p().edit().putInt("buffer_ms2", v).apply() }

    /** Search Bulgarian subtitles when something starts (default: on). */
    /** Where Bulgarian subtitles are searched: auto (all sites), subsbg, unacs or sab. */
    var subSource: String
        get() = p().getString("sub_source", "auto") ?: "auto"
        set(v) { p().edit().putString("sub_source", v).apply() }
    var autoUpdate: Boolean
        get() = p().getBoolean("auto_update", true)
        set(v) { p().edit().putBoolean("auto_update", v).apply() }
    /** Hardware video decoding (on by default); off helps with streams that freeze on one picture. */
    var hwDecode: Boolean
        get() = p().getBoolean("hw_decode", true)
        set(v) { p().edit().putBoolean("hw_decode", v).apply() }
    /** false = the app's live settings (no clock correction); true = VLC's own clock handling, for streams with jumping time stamps. */
    var vlcClock: Boolean
        get() = p().getBoolean("vlc_clock", false)
        set(v) { p().edit().putBoolean("vlc_clock", v).apply() }
    var bgSubs: Boolean
        get() = p().getBoolean("bg_subs", true)
        set(v) { p().edit().putBoolean("bg_subs", v).apply() }
}

private val CARD = Color(0xFF141A2A)
private val FIELD = Color(0xFF1B2236)
private val GREEN = Color(0xFF4ADE80)
private val T = TextStyle(color = Color(0xFFE8EAED), fontSize = 15.sp)
private val TITLE = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
private val DIMT = TextStyle(color = Color(0xFF9AA0A6), fontSize = 13.sp)

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CARD).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(title, style = TITLE)
        content()
    }
}

@Composable
private fun Toggle(label: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onChange(!on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(label, style = T)
            BasicText(hint, style = DIMT)
        }
        Box(Modifier.clip(RoundedCornerShape(50)).background(if (on) GREEN else FIELD).padding(horizontal = 18.dp, vertical = 7.dp)) {
            BasicText(if (on) "On" else "Off", style = T.copy(color = if (on) Color(0xFF0B0F19) else Color(0xFFE8EAED), fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun Btn(label: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(FIELD).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) { BasicText(label, style = T) }
}

/**
 * The desktop app's settings page: start behaviour, subtitles, the lists kept on this computer and the picture key.
 * The TV app's own settings screen is bound to Android and is not ported (documented in T-079).
 */
@Composable
fun DesktopSettingsPage(
    openLast: Boolean, onOpenLast: (Boolean) -> Unit,
    bgSubs: Boolean, onBgSubs: (Boolean) -> Unit,
    bufferMs: Int, onBuffer: (Int) -> Unit,
    tmdb: String, onTmdb: (String) -> Unit, keySaved: Boolean, onSaveKey: () -> Unit,
    saved: List<SavedLists.Saved>, onOpenList: (SavedLists.Saved) -> Unit, onReloadList: (SavedLists.Saved) -> Unit, onEditList: (SavedLists.Saved) -> Unit, onRemoveList: (SavedLists.Saved) -> Unit, onAddList: () -> Unit,
    upd: UpdateUi, onCheckUpdate: () -> Unit, onInstallUpdate: () -> Unit, autoUpdate: Boolean, onAutoUpdate: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 38.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Group("Updates") {
            BasicText(upd.text, style = DIMT)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!upd.busy) Btn("Check for updates") { onCheckUpdate() }
                if (!upd.busy && upd.release != null) Btn("Update to " + upd.release.version + " and restart") { onInstallUpdate() }
            }
            Toggle("Check for updates at start", "On: the app asks GitHub once at start whether a newer version exists. It installs nothing by itself.", autoUpdate, onAutoUpdate)
        }
        Group("Start") {
            Toggle("Open the last list at start", "On: the app opens straight into your list. Off: it asks for a playlist first.", openLast, onOpenLast)
        }
        Group("Subtitles") {
            Toggle("Bulgarian subtitles", "Search and attach Bulgarian subtitles when a movie or episode starts.", bgSubs, onBgSubs)
        }
        Group("Playback buffer") {
            BasicText("Bigger = steadier picture on a weak line, smaller = faster start. Applies to the next thing you play.", style = DIMT)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Fast start" to 500, "Balanced" to 2000, "Stable" to 5000, "Maximum" to 10000).forEach { (name, ms) ->
                    Box(Modifier.clip(RoundedCornerShape(50)).background(if (bufferMs == ms) GREEN else FIELD).clickable { onBuffer(ms) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        BasicText(name, style = T.copy(color = if (bufferMs == ms) Color(0xFF0B0F19) else Color(0xFFE8EAED)))
                    }
                }
            }
        }
        Group("Playlists on this computer (${saved.size})") {
            if (saved.isEmpty()) BasicText("Nothing saved yet. A list you load is kept here, protected with your Windows account. Open uses the kept copy; Reload fetches it again.", style = DIMT)
            saved.forEach { s ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText(s.name, style = T, maxLines = 1, modifier = Modifier.weight(1f))
                    Btn("Open") { onOpenList(s) }
                    Btn("Reload") { onReloadList(s) }
                    Btn("Edit") { onEditList(s) }
                    Btn("Remove") { onRemoveList(s) }
                }
            }
            Btn("+ Add playlist", onAddList)
        }
        Group("Pictures and descriptions") {
            BasicText("A free TMDB key gives posters, the big picture on the home page and descriptions. Without it the big picture stays dark.", style = DIMT)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FIELD).padding(horizontal = 14.dp, vertical = 11.dp)) {
                if (tmdb.isEmpty()) BasicText("TMDB key", style = DIMT)
                BasicTextField(tmdb, onTmdb, textStyle = T, singleLine = true, cursorBrush = SolidColor(GREEN), modifier = Modifier.fillMaxWidth())
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn("Save key", onSaveKey)
                if (keySaved && tmdb.isNotBlank()) BasicText("Saved. It is kept for the next start.", style = DIMT)
                else if (tmdb.isNotBlank()) BasicText("Not saved yet: press Save key.", style = DIMT)
            }
        }
    }
}
