package com.ipvio.stream

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddPlaylistScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Last entered playlist that has not finished loading (crash, power loss, abort): prefill
    val pend = remember { PlaylistStore.pending(ctx) }
    val pendX = remember { pend?.let { LoadLogic.xtreamParts(it.url) } }
    var xtream by remember { mutableStateOf(pendX != null) }
    // Round 20: Stalker portal (portal address + MAC address)
    val pendS = remember { pend?.url?.let { StalkerLogic.parse(it) } }
    var stalker by remember { mutableStateOf(pendS != null) }
    var portal by remember { mutableStateOf(pendS?.portal ?: "") }
    var mac by remember { mutableStateOf(pendS?.mac ?: "00:1A:79:") }
    // Optional: some providers also want serial number and device IDs (as in TiviMate / STB Emu)
    var sn by remember { mutableStateOf(pendS?.sn ?: "") }
    var devId by remember { mutableStateOf(pendS?.id1 ?: "") }
    var devId2 by remember { mutableStateOf(pendS?.id2 ?: "") }
    var url by remember { mutableStateOf(if (pend != null && pendX == null && pendS == null) pend.url else "") }
    var host by remember { mutableStateOf(pendX?.first ?: "") }
    var user by remember { mutableStateOf(pendX?.second ?: "") }
    var pass by remember { mutableStateOf(pendX?.third ?: "") }
    var showPass by remember { mutableStateOf(false) }
    // T-140: on TV the screen has two steps. Step 1 offers the phone (QR code) and the other ways; step 2 is the manual entry.
    // An interrupted entry goes straight to step 2 (its fields are filled in).
    val sc = currentSizeClass()
    val tv = sc == SizeClass.TV
    var manual by remember { mutableStateOf(AddPlaylistStepLogic.startsManual(pend != null)) }
    // T-140 (TV): a device without a file picker opens a help window with the phone address instead of an error text.
    // null = closed, otherwise the kind of file the phone should send
    var phoneHelp by remember { mutableStateOf<PhoneHelp?>(null) }
    // Backup servers (optional): after an interrupted entry, restore the ones already saved
    val backups = remember { backupList(pend?.url?.let { PlaylistStore.backups(ctx, it) } ?: emptyList()) }
    // Send from the phone: local mini server as long as this screen is open
    val ip = remember { PhoneImport.localIp() }
    val receiver = remember {
        PhoneImport { inp ->
            Handler(Looper.getMainLooper()).post {
                val u = if (inp.isXtream) PlaylistStore.xtreamUrl(inp.host, inp.user, inp.pass) else inp.url
                stalker = false
                manual = true
                if (inp.isXtream) { xtream = true; host = inp.host; user = inp.user; pass = inp.pass } else { xtream = false; url = inp.url }
                if (u == null) PlaylistStore.error = "Angaben unvollständig: Server, Benutzername und Passwort nötig."
                else {
                    scope.launch { if (PlaylistStore.load(ctx, u, true)) onDone() }
                }
            }
        }
    }
    var serving by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        // Round 20: upload a playlist file from the phone, read the crash report on the phone
        receiver.uploadDir = ImportFiles.tmpDir(ctx)
        receiver.saveUpload = { name, f -> ImportFiles.save(ctx, name, f) }
        receiver.crash = { phoneDiagReport(ctx) }
        // Full transfer from another device (settings, history, playlists with logins): also possible from the phone page
        receiver.restore = { t ->
            val ok = Backup.restoreText(ctx, t) >= 0
            if (ok) Handler(Looper.getMainLooper()).postDelayed({ Profiles.restart(ctx) }, 1500)
            ok
        }
        receiver.onEpg = { u ->
            Handler(Looper.getMainLooper()).post {
                Xmltv.setCustom(ctx, u)
                if (PlaylistStore.channels.isNotEmpty()) Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
            }
        }
        receiver.onList = { name, bytes ->
            Handler(Looper.getMainLooper()).post { ListImportApply.run(ctx, name, bytes) }
        }
        serving = receiver.start()
        onDispose { receiver.stop() }
    }
    val canCancel = PlaylistStore.lists.isNotEmpty() || PlaylistStore.channels.isNotEmpty()
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val u = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ImportFiles.fromUri(ctx, uri) }
            if (u == null) PlaylistStore.error = "Das ist keine gültige M3U-Datei."
            else if (PlaylistStore.load(ctx, u, true)) onDone()
        }
    }
    // Backup of another device (with playlists and logins): load the file, the app restarts with everything in place
    val pickBackup = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val n = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching -1
                    if (bytes.size > 4 * 1024 * 1024) -1 else Backup.restoreText(ctx, String(bytes, Charsets.UTF_8))
                }.getOrDefault(-1)
            }
            if (n >= 0) Profiles.restart(ctx) else PlaylistStore.error = "Keine gültige Sicherung gefunden."
        }
    }
    // T-230 (audit B3): switching between step 1 and 2 replaces the focused button; the focus waits on an invisible anchor
    // of the screen meanwhile (FocusPark.kt) instead of landing on the top-left element for 120 ms
    val park = rememberFocusPark()
    // T-140: on TV, Back in the manual step returns to step 1
    val back = AddPlaylistStepLogic.back(tv, manual, canCancel)
    BackHandler(enabled = back != AddPlaylistStepLogic.Back.NONE) {
        if (back == AddPlaylistStepLogic.Back.TO_STEP_ONE) { park.park(); manual = false } else { PlaylistStore.clearPending(ctx); onDone() }
    }

    // Interrupted in the middle of loading last time: continue automatically without entering anything again
    LaunchedEffect(Unit) {
        val p = pend ?: return@LaunchedEffect
        when {
            p.autoResume && !PlaylistStore.loading -> { if (PlaylistStore.load(ctx, p.url, true, resumed = true)) onDone() }
            p.interrupted -> PlaylistStore.error = "Das Laden wurde mehrmals unterbrochen. Deine Angaben sind gespeichert – drücke „Hinzufügen“, um es erneut zu versuchen."
            p.msg != null -> PlaylistStore.error = p.msg
        }
    }

    if (PlaylistStore.loading) { PlaylistLoadingOverlay(); return }

    // #90: some providers reject the VLC user-agent (403); this playlist can send the app's own identifier instead
    var nativeUa by remember { mutableStateOf(false) }
    // #75: box model for portals that accept only certain models (pressed again for the next one)
    var stbModel by remember { mutableStateOf(StalkerModelLogic.DEFAULT) }
    // Same start for "Hinzufügen" and "Sprachen wählen"; the second one asks for the languages first (#73, 19 Nov feedback)
    fun startLoad(chooseLanguages: Boolean) {
        if (PlaylistStore.loading) return
        val finalUrl = if (stalker) StalkerLogic.source(portal, mac, sn, devId, devId2, stbModel)?.encode() else if (xtream) PlaylistStore.xtreamUrl(host, user, pass) else url
        if (finalUrl == null) PlaylistStore.error = if (stalker) "Angaben unvollständig: Portal-Adresse und MAC-Adresse (z. B. 00:1A:79:12:34:56) nötig." else "Angaben unvollständig: Server, Benutzername und Passwort nötig."
        else if (xtream && !stalker && !backupsValid(backups)) PlaylistStore.error = BACKUP_INVALID
        else {
            if (xtream && !stalker) PlaylistStore.setBackups(ctx, finalUrl, backups.toList())
            PlaylistStore.setNativeUa(ctx, finalUrl, !stalker && nativeUa)
            if (chooseLanguages) PlaylistStore.requestLanguageChoice()
            scope.launch { if (PlaylistStore.load(ctx, finalUrl, true)) onDone() }
        }
    }
    // Playlist too big for the memory: offer the language selection right here, instead of a second "Hinzufügen"
    val tooBig = PlaylistStore.error == PlaylistStore.MSG_TOO_BIG || PlaylistStore.error == PlaylistLogic.TOO_BIG_HINT

    // Start focus on the M3U/Xtream choice (not on an input field: that would open the on-screen keyboard immediately)
    val startFocus = remember { FocusRequester() }
    // T-140 (TV): the first focus is on "Enter manually" in step 1 and on the first mode choice in step 2
    val hubFocus = remember { FocusRequester() }
    val manualFocus = remember { FocusRequester() }
    // T-230: as soon as the target is laid out (before: after a fixed 120 ms)
    LaunchedEffect(tv, manual) { park.land(FocusSwapLogic.waitMs(120)) { (if (!tv) startFocus else if (manual) manualFocus else hubFocus).requestFocus() } }

    // Phone (narrow or portrait): single column, without the phone card, smaller margins
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val compact = cfg.screenWidthDp < 900 || cfg.screenHeightDp > cfg.screenWidthDp
    // The screen scrolls without animation (the app-wide soft scrolling made this screen trail behind the cursor).
    val d0 = androidx.compose.ui.platform.LocalDensity.current
    // T-140: on TV the screen is no longer shrunk (before: x0.85, which made the texts smaller than the design sizes).
    // T-224c: nor on touch (before: x0.92 or x0.85 on top of the app factor, about 10 real sp on a phone).
    val densityScale = FirstStartTouchLogic.addPlaylistDensity(sc, compact)
    val dense = remember(d0.density, d0.fontScale, densityScale) { if (densityScale == 1f) d0 else androidx.compose.ui.unit.Density(d0.density * densityScale, d0.fontScale) }
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides dense,
        androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides InstantSpec
    ) {
    if (tv) {
        // T-140 (TV): no density override, texts at the design sizes, the phone (QR code) is the first way
        val phoneAddress = if (serving && ip != null) "http://" + ip + ":" + receiver.port else null
        // Without a file picker (most TV boxes) the phone page takes over: show its address instead of an error text
        fun needPhone(kind: PhoneHelp) {
            if (phoneAddress == null) PlaylistStore.error = "Die Übertragung vom Handy ist gerade nicht verfügbar. Das Gerät muss mit dem WLAN verbunden sein."
            else phoneHelp = kind
        }
        Box(
            Modifier.fillMaxSize()
                .background(Bg)
                // T-119 (DESIGN.md 4.6): vignette (edges slightly darker) instead of a coloured glow
                .background(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), radius = 1400f))
                .padding(horizontal = DS.PageX, vertical = DS.PageY)
        ) {
            FocusParkAnchor(park)   // T-230: size 0, stays while the steps are swapped
            // Both steps have the same two parts: the way to enter on the left, the phone card on the right
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                if (!manual) {
                    // Step 1: the other ways
                    Column(
                        // Padding in the scroll area: the focused button is enlarged and must not be cut off
                        Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BrandMark(Modifier.size(44.dp))
                            Text("IPVIO", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("Playlist hinzufügen", color = Color.White, fontSize = DS.TextSection, fontWeight = FontWeight.Bold)
                        ListButton("Manuell eingeben", Modifier.fillMaxWidth().focusRequester(hubFocus), primary = true) { park.park(); manual = true }
                        ListButton("Sicherung von anderem Gerät einspielen", Modifier.fillMaxWidth()) {
                            try { pickBackup.launch(arrayOf("*/*")) }
                            catch (e: Exception) { needPhone(PhoneHelp.BACKUP) }
                        }
                        // Nothing to add yet (first start): demo mode with sample entries and neutral placeholders, so the UI can be explored.
                        // Settings then offer "Playlist hinzufügen" to leave it.
                        if (canCancel) ListButton("Abbrechen", Modifier.fillMaxWidth()) { PlaylistStore.clearPending(ctx); onDone() }
                        else ListButton("Weiter ohne Playlist", Modifier.fillMaxWidth()) { PlaylistStore.clearPending(ctx); PlaylistStore.error = null; DemoMode.enter(); onDone() }
                        PlaylistStore.error?.let { Text(it, color = DS.Error, fontSize = DS.TextLead, lineHeight = 24.sp) }
                        // Many new users ask which link to enter: say clearly that the app brings no content of its own
                        Column(
                            // T-119 (DESIGN.md 4.3): notice = accent stripe on the left, no surface or frame
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusCard))
                                .drawBehind { drawRect(AccentMark, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }
                                .padding(start = 14.dp, top = 6.dp, end = 10.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Wichtig zu wissen", color = Accent2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold)
                            Text("IPVIO Stream ist nur ein Abspielgerät. Die App liefert selbst keine Sender, Filme, Serien und keine Playlist. Den Link oder die Zugangsdaten bekommst du von deinem IPTV-Anbieter oder aus deiner eigenen Quelle. Wir können dir keinen Link nennen.",
                                color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp)
                        }
                    }
                } else {
                    // Step 2: manual entry. One column of fields for the chosen mode; the rarely needed ones sit behind "Advanced"
                    var advanced by remember { mutableStateOf(backups.any { it.isNotBlank() } || sn.isNotBlank() || devId.isNotBlank() || devId2.isNotBlank()) }
                    Column(
                        Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BrandMark(Modifier.size(36.dp))
                            Text("Playlist hinzufügen", color = Color.White, fontSize = DS.TextSection, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModeTab("M3U-Link", !xtream && !stalker, Modifier.weight(1f).focusRequester(manualFocus)) { xtream = false; stalker = false }
                            ModeTab("Xtream-Login", xtream && !stalker, Modifier.weight(1f)) { xtream = true; stalker = false }
                            ModeTab("Stalker-Portal", stalker, Modifier.weight(1f)) { stalker = true; xtream = false }
                        }
                        if (stalker) {
                            Field(portal, { portal = it }, "Portal-Adresse (z. B. http://portal.tld:8080/c/)")
                            Field(mac, { mac = it }, "MAC-Adresse")
                        } else if (!xtream) {
                            Field(url, { url = it }, "http://…/playlist.m3u")
                            ListButton("Aus Zwischenablage einfügen", Modifier.fillMaxWidth(), chevron = false) {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.primaryClip?.getItemAt(0)?.text?.let { url = it.toString() }
                            }
                            // Round 20: M3U file from the device (USB stick, Downloads …); without a file picker the phone page takes over
                            ListButton("Datei vom Gerät", Modifier.fillMaxWidth(), chevron = false) {
                                try { pickFile.launch(arrayOf("*/*")) }
                                catch (e: Exception) { needPhone(PhoneHelp.PLAYLIST) }
                            }
                        } else {
                            Field(host, { host = it }, "Server (z. B. http://server.tld:8080)")
                            Field(user, { user = it }, "Benutzername")
                            // The eye inside the field shows or hides the password
                            Field(pass, { pass = it }, "Passwort", password = !showPass, trailing = { EyeToggle(showPass) { showPass = !showPass } })
                        }
                        if (advanced) {
                            // Rarely needed: serial and device IDs of a portal, the box model, the user agent and the backup servers
                            if (stalker) {
                                Field(sn, { sn = it }, "Seriennummer (optional)")
                                Field(devId, { devId = it }, "Device ID (optional)")
                                Field(devId2, { devId2 = it }, "Device ID 2 (optional)")
                                Text("Seriennummer und Device IDs nur eintragen, wenn dein Anbieter sie verlangt (wie bei TiviMate oder STB Emu). Leer = die App erzeugt eigene Werte.", color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp)
                                ListButton("STB $stbModel", Modifier.fillMaxWidth(), chevron = false) { stbModel = StalkerModelLogic.next(stbModel) }
                            } else {
                                ListButton(Lang.tr(if (nativeUa) "Kennung: IPVIO" else "Kennung: VLC"), Modifier.fillMaxWidth(), chevron = false) { nativeUa = !nativeUa }
                            }
                            if (xtream && !stalker) {
                                BackupFields(backups)
                                ListButton("+ Backup-Server", Modifier.fillMaxWidth(), chevron = false) { backups.add("") }
                                Text(BACKUP_HINT, color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp)
                            }
                        }
                        PlaylistStore.error?.let { Text(it, color = DS.Error, fontSize = DS.TextLead, lineHeight = 24.sp) }
                        // The main action stands alone and in the accent colour; the others sit below it, side by side
                        ListButton(if (PlaylistStore.loading) "Lade…" else "Hinzufügen", Modifier.fillMaxWidth(), primary = true, center = true) { startLoad(false) }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // The button says what a press does: open the expert fields, or go back to the simple ones
                            ListButton(if (advanced) "Einfach" else "Erweitert", Modifier.weight(1f), center = true) { advanced = !advanced }
                            ListButton("Zurück", Modifier.weight(1f), center = true) { manual = false }
                        }
                        if (tooBig && !PlaylistStore.loading) ListButton("Sprachen wählen", Modifier.fillMaxWidth(), center = true) { startLoad(true) }
                    }
                }
                PhoneCardTv(Modifier.weight(0.85f).padding(vertical = 12.dp), phoneAddress, receiver.code)
            }
        }
        phoneHelp?.let { kind ->
            if (phoneAddress != null) BigQrDialog(
                phoneAddress, receiver.code,
                body = if (kind == PhoneHelp.BACKUP) "Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein."
                    else "Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.",
                extra = "Handy mit demselben WLAN verbinden wie dieses Gerät."
            ) { phoneHelp = null }
        }
    } else
    Row(
        Modifier.fillMaxSize()
            .background(Bg)
            // T-119 (DESIGN.md 4.6): vignette (edges slightly darker) instead of a coloured glow
            .background(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), radius = 1400f))
            .padding(horizontal = if (compact) 10.dp else 28.dp, vertical = if (compact) 6.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: the form
        Column(
            // Padding in the scroll area: the focused button is enlarged and must not be cut off
            Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BrandMark(Modifier.size(36.dp))
                Text("IPVIO", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Playlist hinzufügen", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
            }
            // Many new users ask which link to enter: say clearly that the app brings no content of its own
            Column(
                // T-119 (DESIGN.md 4.3): notice = accent stripe on the left, no surface or frame
                Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusCard))
                    .drawBehind { drawRect(AccentMark, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }
                    .padding(start = 14.dp, top = 6.dp, end = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Wichtig zu wissen", color = Accent2, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("IPVIO Stream ist nur ein Abspielgerät. Die App liefert selbst keine Sender, Filme, Serien und keine Playlist. Den Link oder die Zugangsdaten bekommst du von deinem IPTV-Anbieter oder aus deiner eigenen Quelle. Wir können dir keinen Link nennen.",
                    color = Muted, fontSize = 15.sp, lineHeight = 16.sp)
            }
            // The padding sits inside the scrolling row: an enlarged (focused) button must not be cut off at its edge
            FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusButton("M3U-Link", Modifier.focusRequester(startFocus), primary = !xtream && !stalker, compact = true) { xtream = false; stalker = false }
                FocusButton("Xtream-Login", primary = xtream && !stalker, compact = true) { xtream = true; stalker = false }
                FocusButton("Stalker-Portal", primary = stalker, compact = true) { stalker = true; xtream = false }
            }
            if (stalker) {
                Field(portal, { portal = it }, "Portal-Adresse (z. B. http://portal.tld:8080/c/)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(mac, { mac = it }, "MAC-Adresse", Modifier.weight(1f))
                    Field(sn, { sn = it }, "Seriennummer (optional)", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(devId, { devId = it }, "Device ID (optional)", Modifier.weight(1f))
                    Field(devId2, { devId2 = it }, "Device ID 2 (optional)", Modifier.weight(1f))
                }
                Text("Seriennummer und Device IDs nur eintragen, wenn dein Anbieter sie verlangt (wie bei TiviMate oder STB Emu). Leer = die App erzeugt eigene Werte.", color = Muted, fontSize = 15.sp, lineHeight = 16.sp)
            } else if (!xtream) {
                Field(url, { url = it }, "http://…/playlist.m3u")
                FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusButton("Aus Zwischenablage einfügen", compact = true) {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.primaryClip?.getItemAt(0)?.text?.let { url = it.toString() }
                    }
                    // Round 20: M3U file from the device (USB stick, Downloads …); on devices without a file picker via the phone page
                    FocusButton("Datei vom Gerät", compact = true) {
                        try { pickFile.launch(arrayOf("*/*")) }
                        catch (e: Exception) { PlaylistStore.error = "Auf diesem Gerät gibt es keine Dateiauswahl. Lade die Datei über die Handy-Seite rechts hoch." }
                    }
                }
            } else {
                Field(host, { host = it }, "Server (z. B. http://server.tld:8080)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(user, { user = it }, "Benutzername", Modifier.weight(1f))
                    Field(pass, { pass = it }, "Passwort", Modifier.weight(1f), password = !showPass)
                }
                Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    FocusButton(if (showPass) "Passwort verbergen" else "Passwort anzeigen", compact = true) { showPass = !showPass }
                }
                BackupFields(backups)
                Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    FocusButton("+ Backup-Server", compact = true) { backups.add("") }
                }
                Text(BACKUP_HINT, color = Muted, fontSize = 15.sp)
            }
            PlaylistStore.error?.let { Text(it, color = DS.Error, fontSize = 15.sp, lineHeight = 18.sp) }
            FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!stalker) FocusButton(Lang.tr(if (nativeUa) "Kennung: IPVIO" else "Kennung: VLC"), compact = true) { nativeUa = !nativeUa }
                if (stalker) FocusButton("STB $stbModel", compact = true) { stbModel = StalkerModelLogic.next(stbModel) }
                FocusButton(if (PlaylistStore.loading) "Lade…" else "Hinzufügen", primary = true, compact = true) { startLoad(false) }
                if (tooBig && !PlaylistStore.loading) FocusButton("Sprachen wählen", primary = true, compact = true) { startLoad(true) }
                if (canCancel) FocusButton("Abbrechen", compact = true) { PlaylistStore.clearPending(ctx); onDone() }
                // Nothing to add yet (first start): demo mode with sample entries and neutral placeholders, so the UI can be explored.
                // Settings then offer "Playlist hinzufügen" to leave it.
                else FocusButton("Weiter ohne Playlist", compact = true) { PlaylistStore.clearPending(ctx); PlaylistStore.error = null; DemoMode.enter(); onDone() }
            }
            // Second device? Take everything over in one step
            Text("Schon ein anderes Gerät mit IPVIO Stream? Spiele die Sicherung ein: Playlists, Zugangsdaten, Verlauf, Favoriten und Einstellungen sind danach sofort da.", color = Muted, fontSize = 15.sp, lineHeight = 16.sp)
            Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                FocusButton("Sicherung von anderem Gerät einspielen", compact = true) {
                    try { pickBackup.launch(arrayOf("*/*")) }
                    catch (e: Exception) { PlaylistStore.error = "Auf diesem Gerät gibt es keine Dateiauswahl. Spiele die Sicherung über die Handy-Seite rechts ein." }
                }
            }
        }
        // Right: instructions for input on the phone
        if (!compact) PhoneCard(Modifier.weight(1f), if (serving && ip != null) "http://" + ip + ":" + receiver.port else null, receiver.code)
    }
    }
}

/** Scrolls to a focused element at once (no animation, small margin) instead of the app-wide soft scrolling. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
val InstantSpec = object : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float> = androidx.compose.animation.core.snap()
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val peek = 40f
        val leading = offset
        val trailing = offset + size
        return when {
            leading >= 0f && trailing <= containerSize -> 0f
            leading < 0f && trailing > containerSize -> 0f
            leading < 0f -> leading - peek
            else -> trailing - containerSize + peek
        }
    }
}

/** Card with instructions: enter the playlist conveniently on the phone instead of with the remote. */
@Composable
private fun PhoneCard(modifier: Modifier, address: String?, code: String) {
    val shape = RoundedCornerShape(DS.RadiusPanel)
    var bigQr by remember { mutableStateOf(false) }
    // The card scrolls (the focused QR code brings the rest into view), so nothing is cut off on small screens
    Column(
        modifier.fillMaxHeight().clip(shape).background(Surf).border(DS.Line, DS.Hairline, shape).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Einfacher mit dem Handy", color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Mit der Fernbedienung zu tippen ist mühsam. Schick die Zugangsdaten lieber vom Handy:",
            color = Muted, fontSize = 15.sp, lineHeight = 21.sp
        )
        if (address == null) {
            Text(
                "Die Übertragung vom Handy ist gerade nicht verfügbar. Das Gerät muss mit dem WLAN verbunden sein.",
                color = DS.Warning, fontSize = 17.sp, lineHeight = 24.sp
            )
        } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Layout: the QR code sits on top, the steps and the address run underneath at full width, so every line can be read.
            // The QR code is still the only focus target of the card.
            var qf by remember { mutableStateOf(false) }
            Column(
                Modifier.clip(RoundedCornerShape(DS.RadiusCard)).border(if (qf) DS.PictureFocusBorder else 0.dp, DS.FocusFill, RoundedCornerShape(DS.RadiusCard))
                    .onFocusChanged { qf = it.isFocused }.clickable { bigQr = true }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QrImage(address, 150.dp)
                Text("OK = groß", color = Muted, fontSize = 15.sp)
            }
            Column(
                // T-119 (DESIGN.md 4.3): numbers joined by a thin line; the rows between the steps are indented to the text
                Modifier.fillMaxWidth().drawBehind { drawLine(DS.GlassLine, androidx.compose.ui.geometry.Offset(14.dp.toPx(), 14.dp.toPx()), androidx.compose.ui.geometry.Offset(14.dp.toPx(), (size.height - 48.dp.toPx()).coerceAtLeast(14.dp.toPx())), 1.dp.toPx()) },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Step(1, "Handy mit demselben WLAN verbinden wie dieses Gerät.")
                Step(2, "Im Browser des Handys diese Adresse öffnen:")
                Box(
                    Modifier.padding(start = 40.dp).clip(RoundedCornerShape(DS.RadiusField)).background(Bg).padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(address, color = Accent2, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                }
                Step(3, "Den Code von hier eingeben:")
                Row(
                    Modifier.padding(start = 40.dp).clip(RoundedCornerShape(DS.RadiusField)).background(Bg).padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Code", color = Muted, fontSize = 18.sp)
                    Text(code, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                }
                Step(4, "Zugangsdaten eintragen oder eine M3U-Datei hochladen und senden. Die Playlist wird danach automatisch geladen.")
            }
        }
    }
    if (bigQr && address != null) BigQrDialog(address, code) { bigQr = false }
}

/** What the phone should send when the device has no file picker (T-140). */
private enum class PhoneHelp { BACKUP, PLAYLIST }

/** Eye inside the password field (DESIGN.md 4.1): shows or hides the password. Focus is a white round fill. */
@Composable
internal fun EyeToggle(shown: Boolean, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (f) DS.FocusFill else Color.Transparent)
            .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { AppIcon(if (shown) AIcon.EyeOff else AIcon.Eye, if (f) DS.FocusInk else Muted, size = 22.dp) }
}

/** The QR code at full size with the address and the code; Back or OK closes it. */
@Composable
private fun BigQrDialog(
    address: String, code: String,
    body: String = "Handy und dieses Gerät müssen im selben WLAN sein. Halte die Kamera auf das Bild. Es klappt auch aus einiger Entfernung.",
    extra: String? = null,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val close = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(100)) { runCatching { close.requestFocus() }.getOrDefault(false) } }   // T-230 (C2)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.9f)).clickable { onClose() }.focusRequester(close).focusable(), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
                QrImage(address, 440.dp)
                Column(Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Mit der Handy-Kamera scannen", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(body, color = Muted, fontSize = 18.sp, lineHeight = 26.sp)
                    if (extra != null) Text(extra, color = Muted, fontSize = 16.sp)
                    Text("Oder Adresse im Browser eintippen:", color = Muted, fontSize = 16.sp)
                    Text(address, color = Accent2, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    Text("Code: $code", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    Text("Zurück oder OK schließt das Bild.", color = Muted, fontSize = 15.sp)
                }
            }
        }
    }
}

/**
 * T-140 (TV, step 1): the phone is the first way. The QR code is large enough to scan from the sofa, the address and the code
 * stand under it for a phone that does not scan. The QR code is still the only focus target of the card (OK enlarges it).
 */
@Composable
private fun PhoneCardTv(modifier: Modifier, address: String?, code: String) {
    val shape = RoundedCornerShape(DS.RadiusPanel)
    var bigQr by remember { mutableStateOf(false) }
    Column(
        modifier.fillMaxHeight().clip(shape).background(Surf).border(DS.Line, DS.Hairline, shape).verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Einfacher mit dem Handy", color = Accent2, fontSize = DS.TextSection, fontWeight = FontWeight.Bold)
        if (address == null) {
            Text(
                "Die Übertragung vom Handy ist gerade nicht verfügbar. Das Gerät muss mit dem WLAN verbunden sein.",
                color = DS.Warning, fontSize = DS.TextLead, lineHeight = 26.sp
            )
        } else {
            var qf by remember { mutableStateOf(false) }
            // Layout: the QR code on top, the text underneath at full width (readable on the TV)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    Modifier.clip(RoundedCornerShape(DS.RadiusCard)).border(if (qf) DS.PictureFocusBorder else 0.dp, DS.FocusFill, RoundedCornerShape(DS.RadiusCard))
                        .onFocusChanged { qf = it.isFocused }.clickable { bigQr = true }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QrImage(address, 150.dp)
                    Text("OK = groß", color = Muted, fontSize = DS.TextHint)
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // The card cannot see when a phone connects; the loading screen takes over when the phone sends the list
                    Text("Wartet auf das Handy …", color = Color.White, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold)
                    Text("Handy mit demselben WLAN verbinden wie dieses Gerät.", color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp)
                    Text("Oder Adresse im Browser eintippen:", color = Muted, fontSize = DS.TextHint)
                    Text(address, color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, raw = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Code", color = Muted, fontSize = DS.TextLead)
                        Text(code, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                    }
                }
            }
        }
    }
    if (bigQr && address != null) BigQrDialog(address, code) { bigQr = false }
}

/**
 * T-140: choice of the way to enter a playlist (M3U, Xtream, Stalker). DESIGN.md 4.1: a pill, the active one has a dot in
 * front, focus is a white fill. Kept apart from the action buttons so a chosen mode never looks like the "Add" action.
 * T-275f: also the choice pills of the Discover picker (internal instead of private, look unchanged).
 */
@Composable
internal fun ModeTab(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "modeTab")
    val shape = RoundedCornerShape(DS.RadiusField)   // B-132: mode tabs are rectangles, the action buttons stay pills
    val ink = if (f) DS.FocusInk else Color.White
    Row(
        modifier.focusZoom { sc }
            .clip(shape).background(if (f) DS.FocusFill else DS.Overlay1)
            .onFocusChanged { f = it.isFocused }.clickable(onClick = onClick)
            .heightIn(min = DS.ButtonHeight).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // The dot is always there (transparent when not chosen), so the text does not move when the choice changes
        Box(Modifier.padding(end = 8.dp).size(7.dp).clip(CircleShape).background(if (!selected) Color.Transparent else if (f) DS.FocusInk else AccentMark))
        Text(text, color = ink, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** One numbered step (DESIGN.md 4.3 Steps). T-275f: also the rows of the Discover picker (internal instead of private). */
@Composable
internal fun Step(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Surf)
                .border(DS.Line, AccentMark, RoundedCornerShape(DS.RadiusPillPercent)),
            contentAlignment = Alignment.Center
        ) {
            Text(n.toString(), color = AccentMark, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text(text, color = Color.White, fontSize = 17.sp, lineHeight = 24.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Explanation under the backup fields (Add playlist and Settings > Playlists). */
internal const val BACKUP_HINT = "Fällt der Server aus, wechselt die App von selbst zu einem Backup-Server. Anbieter nennen sie oft als weitere Server- oder DNS-Adressen; Benutzername und Passwort bleiben gleich."
internal const val BACKUP_INVALID = "Backup-Server ungültig: Adresse wie http://server.tld:8080 eingeben."

/** Empty fields are allowed; filled ones must be a valid server address. */
internal fun backupsValid(b: List<String>): Boolean = b.all { it.isBlank() || HostFailoverLogic.normalize(it) != null }

/** Editable list of backup servers, with at least one (empty) field. */
internal fun backupList(saved: List<String>): SnapshotStateList<String> =
    mutableStateListOf<String>().apply { addAll(saved); if (isEmpty()) add("") }

/** One field per backup server; the "+" button adds more, empty fields are ignored when saving. */
@Composable
internal fun BackupFields(list: SnapshotStateList<String>) {
    for (i in list.indices) {
        Field(list[i], { list[i] = it }, "Backup-Server ${i + 1} (optional)")
        HostHealthLine(list[i])
    }
}

/** "Reachable" or "Not reachable since …" under a server address; nothing while the app has never used it. */
@Composable
internal fun HostHealthLine(addr: String) {
    HostFailover.healthVersion   // recompose when the state changes
    val h = HostFailoverLogic.normalize(addr)?.let { HostFailover.health(it) } ?: return
    // Symbols are drawn (AppIcons), the dictionary texts contain none (I18nCoreTest.noEmojisInDictionaries)
    val color = if (h.ok) DS.Success else DS.Error
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AppIcon(if (h.ok) AIcon.Check else AIcon.Close, color, size = 16.dp)
        if (h.ok) Text("Erreichbar", color = color, fontSize = 15.sp)
        else {
            val t = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT, Lang.locale()).format(java.util.Date(h.at))
            Text("Nicht erreichbar seit $t", color = color, fontSize = 15.sp)
        }
    }
}
