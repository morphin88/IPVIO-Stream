package com.ipvio.stream

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Connects the phone page of [PhoneImport] to the playlists of the TV. Calls come from the server thread. */
interface PhoneEditBridge {
    /** The playlists of the TV, in list order. */
    fun rows(): List<PhoneEditLogic.Row>
    /** Applies a checked save request. Returns null when it was accepted (the TV applies it on its main thread). */
    fun save(s: PhoneEditLogic.Save): String?
    /** T-619: deletes the playlist with the number [index]. Returns null when it was accepted. */
    fun delete(index: Int): String?
}

/** The bridge used on the TV: applies the phone's changes on the main thread, like the edit dialog does. */
internal fun phoneEditBridge(ctx: Context): PhoneEditBridge = object : PhoneEditBridge {
    override fun rows(): List<PhoneEditLogic.Row> =
        PlaylistStore.lists.toList().let { l -> l.zip(PlaylistNumberLogic.shared.numbers(l.map { it.url })) }.map { (pl, number) ->
            PhoneEditLogic.Row(
                number, pl.name, pl.url, PlaylistMode.get(ctx, pl.url), PlaylistStore.backups(ctx, pl.url),
                when {
                    StalkerLogic.isSource(pl.url) -> PhoneEditLogic.KIND_STALKER
                    XtreamLogic.fromUrl(pl.url) != null -> PhoneEditLogic.KIND_XTREAM
                    else -> PhoneEditLogic.KIND_M3U
                }
            )
        }

    override fun save(s: PhoneEditLogic.Save): String? {
        // T-591 (S15-01): by the address the phone was shown, not by the place in the list, which may have changed since
        val old = PlaylistNumberLogic.shared.find(s.index, PlaylistStore.lists.toList().map { it.url }) ?: return "Not available on the TV."
        Handler(Looper.getMainLooper()).post {
            val i = PlaylistStore.lists.indexOfFirst { it.url == old }
            if (i < 0) return@post
            if (s.name != PlaylistStore.lists[i].name) PlaylistStore.rename(ctx, i, s.name)
            if (s.backups != PlaylistStore.backups(ctx, old)) PlaylistStore.setBackups(ctx, old, s.backups)
            val newUrl = PlaylistLogic.normalizeUrl(s.url)
            val moves = newUrl != null && newUrl != PlaylistLogic.normalizeUrl(old)
            val typesChanged = s.mode != PlaylistMode.get(ctx, old)
            if (typesChanged) {
                PlaylistMode.set(ctx, old, s.mode)
                if (!moves && i == PlaylistStore.active) PlaylistStore.modeChanged(ctx)   // S15-05: else after the address
            }
            if (newUrl != null && moves) {
                PlaylistNumberLogic.shared.moving(old, newUrl)
                PlaylistStore.replaceAddressAsync(ctx, i, newUrl, typesChanged)
            }
        }
        return null
    }

    override fun delete(index: Int): String? {
        val url = PlaylistNumberLogic.shared.find(index, PlaylistStore.lists.toList().map { it.url }) ?: return "Not available on the TV."
        Handler(Looper.getMainLooper()).post {
            val i = PlaylistStore.lists.indexOfFirst { it.url == url }
            if (i >= 0) PlaylistStore.removeAsync(ctx, i)   // the TV's own delete: stored files and settings of the playlist go too
        }
        return null
    }
}

/**
 * "Mit Handy bearbeiten": starts the phone page while the dialog is open and shows its address and code.
 * The server stops when the dialog closes.
 */
@Composable
fun PhoneEditDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val receiver = remember { PhoneImport { } }
    var serving by remember { mutableStateOf(false) }
    val ip = remember { PhoneImport.localIp() }
    DisposableEffect(Unit) {
        receiver.playlistEdit = phoneEditBridge(ctx)
        serving = receiver.start()
        onDispose { receiver.stop() }
    }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(if (Design.narrow) 420.dp else 720.dp, scroll = true) {
            WindowTitle("Mit Handy bearbeiten")
            if (serving && ip != null) {
                // T-476: QR code like on "add playlist" (white surface, wide quiet zone), address and code next to it
                // (below it on a phone held upright). The code holds only the shown address: no access code, no logins.
                val address = "http://$ip:${receiver.port}/edit"
                val steps: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Handy mit demselben WLAN verbinden wie dieses Gerät.", color = Tok.TextMid, fontSize = 17.sp, lineHeight = 24.sp)
                        Text("Mit der Handy-Kamera scannen oder diese Adresse im Browser öffnen:", color = Tok.TextMid, fontSize = 17.sp, lineHeight = 24.sp)
                        Text(address, color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.Bold, raw = true)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Code", color = Tok.TextMid, fontSize = 17.sp)
                            Text(receiver.code, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, raw = true)
                        }
                        Text("Dann die Playlists auf dem Handy ändern und „Save“ wählen. Die Änderung wird auf dem Fernseher übernommen.", color = Tok.TextMid, fontSize = 17.sp, lineHeight = 24.sp)
                    }
                }
                if (Design.narrow) {
                    QrImage(address, 220.dp, quiet = 4)
                    steps()
                } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    QrImage(address, 240.dp, quiet = 4)
                    steps()
                }
            } else {
                IconLabel(AIcon.Warning, "Die Bearbeitung über das Handy ist gerade nicht verfügbar. Prüfe das WLAN.", DS.Error, 17.sp, maxLines = 3)
            }
            PillButton("Schließen", Modifier.focusRequester(start)) { onClose() }
        }
    }
}
