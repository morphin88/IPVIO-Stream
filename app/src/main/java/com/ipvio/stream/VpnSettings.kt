package com.ipvio.stream

import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState

/**
 * T-049e: Settings > General > VPN: import a WireGuard file, connect, disconnect, remove.
 * T-050a: the file can also be sent from the phone over the Wi-Fi (same small page as the playlist import).
 * Some devices have no file picker: then the picker button shows a hint instead of closing the app.
 */
@Composable
internal fun VpnSection(ctx: Context) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<String?>(null) }
    // Recomputed whenever a configuration is stored or removed (also from the phone)
    val has = remember(AppVpn.configVersion) { AppVpn.hasConfig(ctx) }
    var noPicker by remember { mutableStateOf(false) }
    // T-602: read once per stored configuration and off the main thread (it is encrypted)
    val serverName by produceState<String?>(null, AppVpn.configVersion) { value = withContext(Dispatchers.IO) { AppVpn.server(ctx) } }

    // T-737: does the stored file send everything through the tunnel? Off the main thread like the server name
    val partial by produceState(false, AppVpn.configVersion) { value = withContext(Dispatchers.IO) { AppVpn.partial(ctx) } }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) scope.launch { AppVpn.connect(ctx) } else info = "Die VPN-Berechtigung wurde nicht erteilt."
    }
    // T-735: "Connect when the app starts"
    var auto by remember(AppVpn.configVersion) { mutableStateOf(AppVpn.autoOn(ctx)) }
    fun setAuto(on: Boolean) { auto = on; AppVpn.setAuto(ctx, on) }
    val autoConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) setAuto(true) else info = "Die VPN-Berechtigung wurde nicht erteilt."
    }
    // T-737: kill switch; the same permission step
    var kill by remember(AppVpn.configVersion) { mutableStateOf(AppVpn.killOn(ctx)) }
    fun setKill(on: Boolean) { kill = on; AppVpn.setKill(ctx, on) }
    val killConsent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) setKill(true) else info = "Die VPN-Berechtigung wurde nicht erteilt."
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { r ->
                        // Read until the end, but never more than one byte over the limit (the check then refuses the file)
                        val sb = StringBuilder()
                        val buf = CharArray(4096)
                        while (sb.length <= VpnLogic.MAX_BYTES) {
                            val n = r.read(buf)
                            if (n < 0) break
                            sb.append(buf, 0, n)
                        }
                        sb.toString()
                    }
                }.getOrNull()
            }
            info = withContext(Dispatchers.IO) { AppVpn.save(ctx, text.orEmpty()) } ?: "Konfiguration gespeichert."
        }
    }

    // WLAN import: the phone sends the file, the TV stores it (callback runs on the server thread, so post to the main thread)
    var serving by remember { mutableStateOf(false) }
    val ip = remember { PhoneImport.localIp() }
    val server = remember {
        PhoneImport { }.apply {
            onVpn = { text -> scope.launch { info = withContext(Dispatchers.IO) { AppVpn.save(ctx, text) } ?: "Konfiguration gespeichert." } }
        }
    }
    DisposableEffect(Unit) { onDispose { server.stop() } }

    SectionTitle("VPN")
    Hint(VPN_HINT)
    KeyGroup { group ->
        Column(group, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!has) {
                PillButton("WireGuard-Datei auswählen", light = true) {
                    try { pick.launch(arrayOf("*/*")) } catch (e: Exception) { noPicker = true }
                }
            } else {
                serverName?.let { Text("Server: $it", color = Muted, fontSize = 15.sp, raw = true) }
                val st = AppVpn.state
                StatusLine(
                    when (st) {
                        // T-736: up, but nothing comes back
                        AppVpn.St.ON -> if (AppVpn.silent) VPN_SILENT_TITLE else "VPN verbunden"
                        AppVpn.St.CONNECTING -> "Verbinde …"
                        AppVpn.St.ERROR -> AppVpn.message ?: "Fehler"
                        AppVpn.St.OFF -> "VPN aus"
                    }
                )
                if (AppVpn.blocked) StatusLine(VPN_BLOCKED_TEXT)
                if (st == AppVpn.St.ON || st == AppVpn.St.CONNECTING) {
                    PillButton("VPN trennen") { AppVpn.disconnect(ctx) }
                } else {
                    PillButton("VPN verbinden", light = true) {
                        // T-591 (S15-02): a device without Android's VPN window must not close the app (as with the file picker)
                        try {
                            val i = AppVpn.consentIntent(ctx)
                            if (i == null) scope.launch { AppVpn.connect(ctx) } else consent.launch(i)
                        } catch (e: Exception) { info = "Die VPN-Berechtigung wurde nicht erteilt." }
                    }
                }
                ToggleRow(VPN_AUTO_TITLE, VPN_AUTO_DESC, auto) { on ->
                    if (!on) setAuto(false)
                    else try {
                        val i = AppVpn.consentIntent(ctx)
                        if (i == null) setAuto(true) else autoConsent.launch(i)
                    } catch (e: Exception) { info = "Die VPN-Berechtigung wurde nicht erteilt." }
                }
                ToggleRow(VPN_KILL_TITLE, VPN_KILL_DESC, kill) { on ->
                    if (!on) setKill(false)
                    else try {
                        val i = AppVpn.consentIntent(ctx)
                        if (i == null) setKill(true) else killConsent.launch(i)
                    } catch (e: Exception) { info = "Die VPN-Berechtigung wurde nicht erteilt." }
                }
                if (kill && partial) Text(VPN_PARTIAL, color = DS.Warning, fontSize = 15.sp)
                PillButton("Andere Datei auswählen") {
                    try { pick.launch(arrayOf("*/*")) } catch (e: Exception) { noPicker = true }
                }
                // T-227 (audit A5): the buttons above go with the configuration; move the cursor down to the WLAN import button first,
                // otherwise it fell into the sidebar
                val fm = androidx.compose.ui.platform.LocalFocusManager.current
                ConfirmPill("VPN-Konfiguration löschen") {
                    fm.moveAway(androidx.compose.ui.focus.FocusDirection.Down)
                    AppVpn.remove(ctx); info = null
                }
            }
        }
    }
    if (noPicker) Text("Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.", color = DS.Warning, fontSize = 15.sp)

    SettingBox {
        Hint("Oder die Datei vom Handy über das WLAN senden.")
        if (!serving) PillButton("Import im WLAN starten", icon = AIcon.Phone) { serving = server.start() }
        else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ip == null) Text("Das Gerät ist nicht mit einem WLAN verbunden.", color = DS.Warning, fontSize = 16.sp)
                else {
                    Text("Am Handy (im selben WLAN) öffnen:", color = Muted, fontSize = 15.sp)
                    val addr = "http://$ip:${server.port}/"
                    Text(addr, color = Accent2, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    QrWithLabel(addr)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Code", color = Muted, fontSize = 16.sp)
                        Text(server.code, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    }
                    Text("Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.", color = Muted, fontSize = 15.sp)
                }
                PillButton("Import beenden") { server.stop(); serving = false }
            }
        }
    }
    StatusLine(info)
}
