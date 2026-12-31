package com.ipvio.stream

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings > Storage: transfer to another device (round 20).
 * Wi-Fi: small page for the phone (download/upload backup, crash report). T-376b: the Phone (Wi-Fi) tab of the Backup page;
 * Google Drive has its own tab (DriveTab) and the undo row moved to the File tab.
 */
@Composable
internal fun TransferSection(ctx: Context) {
    SectionTitle("Auf ein anderes Gerät übertragen")
    Hint("Verlauf, Weiterschauen, Favoriten, Listen und Einstellungen mitnehmen – z. B. vom Fire TV auf das Handy. Auf Wunsch auch die Playlists mit Zugangsdaten.")
    var serving by remember { mutableStateOf(false) }
    val ip = remember { PhoneImport.localIp() }
    // T-668: the password is typed on this device; the server thread reads it
    val password = remember { java.util.concurrent.atomic.AtomicReference<String?>(null) }
    var released by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf<String?>(null) }
    val server = remember {
        PhoneImport { }.apply {
            backup = { pl -> Backup.exportText(ctx, pl, if (pl) password.get() else null) }
            playlistsLocked = { password.get() == null }
            restoreOnDevice = { t ->
                val ask = Backup.mustAskPassword(ctx, t)
                if (ask) Handler(Looper.getMainLooper()).post { locked = t }
                ask
            }
            restore = { t ->
                val ok = Backup.restoreWithStored(ctx, t) >= 0
                // Restart so all settings apply (after answering the phone)
                if (ok) Handler(Looper.getMainLooper()).postDelayed({ Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }, 1500)
                ok
            }
            crash = { phoneDiagReport(ctx) }
        }
    }
    DisposableEffect(Unit) { onDispose { server.stop() } }
    // Issue 11: the start button is replaced by the block below; give its stop button the focus so the focus is not lost
    // (it went to the sidebar) and the page scrolls the address and QR code into view
    val stopReq = remember { FocusRequester() }
    val startReq = remember { FocusRequester() }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(serving) {
        if (!serving && !started) return@LaunchedEffect   // page just opened: leave the focus where it is
        started = true
        kotlinx.coroutines.delay(50)
        runCatching { (if (serving) stopReq else startReq).requestFocus() }
    }
    if (!serving) PillButton("Übertragung im WLAN starten", Modifier.focusRequester(startReq), icon = AIcon.Phone) { serving = server.start() }
    else {
        Column(
            Modifier.clip(RoundedCornerShape(DS.RadiusCard)).background(DS.Overlay1).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (ip == null) Text("Das Gerät ist nicht mit einem WLAN verbunden.", color = DS.Warning, fontSize = 16.sp)
            else {
                Text("Am Handy (im selben WLAN) öffnen:", color = Muted, fontSize = 15.sp)
                val addr = "http://$ip:${server.port}/transfer"
                Text(addr, color = Accent2, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                QrWithLabel(addr)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Code", color = Muted, fontSize = 16.sp)
                    Text(server.code, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                }
                Text("Altes Gerät: Sicherung herunterladen. Neues Gerät: hier ebenfalls starten und die Datei einspielen. Danach startet die App neu.", color = Muted, fontSize = 15.sp)
            }
            if (released) Text("Playlists sind für den Download freigegeben.", color = Muted, fontSize = 15.sp)
            PillRow {
                PillButton("Übertragung beenden", Modifier.focusRequester(stopReq)) { server.stop(); serving = false; password.set(null); released = false }
                PillButton("Playlists mit Passwort freigeben") { newPassword = true }
            }
        }
    }
    if (newPassword) NewBackupPasswordDialog({ newPassword = false }) { p -> newPassword = false; password.set(p); released = true }
    locked?.let { t -> RestorePasswordDialog(ctx, t) { locked = null } }
}

/** QR code (black on white, with a border – so phone cameras also read it on a dark screen). */
@Composable
internal fun QrImage(text: String, size: Dp = 160.dp, quiet: Int = 2) {
    val m = remember(text) { QrCode.encode(text) } ?: return
    Canvas(Modifier.size(size).clip(RoundedCornerShape(DS.RadiusCard)).background(Color.White)) {
        val cell = this.size.minDimension / (m.size + quiet * 2)
        for (y in m.indices) for (x in m[y].indices) if (m[y][x])
            drawRect(Color.Black, Offset((x + quiet) * cell, (y + quiet) * cell), Size(cell * 1.02f, cell * 1.02f))
    }
}

/** QR code with a short hint next to it. */
@Composable
internal fun QrWithLabel(text: String, size: Dp = 160.dp, scanLabel: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        QrImage(text, size)
        if (scanLabel) Text("Oder mit der Handy-Kamera scannen", color = Muted, fontSize = 15.sp)
        else Text("Mit der Handy-Kamera scannen", color = Muted, fontSize = 15.sp)
    }
}
