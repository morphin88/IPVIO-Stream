package com.ipvio.stream

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import com.ipvio.stream.AddPlaylistStepLogic.Step as AddStep

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddPlaylistScreen(restore: Boolean = false, onDone: (firstPlaylistLoaded: Boolean) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // T-494: the first playlist of this device goes to the start page once it is loaded
    val firstPlaylist = remember { PlaylistStore.lists.isEmpty() }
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
    // T-738: what the portal gets for the fields left empty
    val startSendEmpty = remember { pendS?.sendEmpty ?: false }
    var sendEmpty by remember { mutableStateOf(startSendEmpty) }
    var url by remember { mutableStateOf(if (pend != null && pendX == null && pendS == null) pend.url else "") }
    var host by remember { mutableStateOf(pendX?.first ?: "") }
    var user by remember { mutableStateOf(pendX?.second ?: "") }
    var pass by remember { mutableStateOf(pendX?.third ?: "") }
    var showPass by remember { mutableStateOf(false) }
    // T-140, T-376c: the screen has the same steps on TV and touch. Step 1 offers "Add playlist", "Restore backup" and the demo
    // mode; MANUAL is the manual entry; RESTORE is the choice of the restore way. An interrupted entry goes straight to MANUAL
    // (its fields are filled in).
    val sc = currentSizeClass()
    val tv = sc == SizeClass.TV
    var step by remember { mutableStateOf(AddPlaylistStepLogic.start(pend != null, restore)) }
    // T-140 (TV): a device without a file picker opens a help window with the phone address instead of an error text.
    // null = closed, otherwise the kind of file the phone should send
    var phoneHelp by remember { mutableStateOf<PhoneHelp?>(null) }
    // T-395: a load that starts (the login came from the phone) ends the big QR window; it lay over the result or the error afterwards
    LaunchedEffect(PlaylistStore.loading) { if (PlaylistStore.loading) phoneHelp = null }
    // T-494: a finished load goes on into the app, without a page in between. Only when [url] is the saved main playlist now:
    // a load that could not start (another one holds the store) answers true with the old list, then the form stays and says so
    fun loaded(url: String) {
        if (!AddPlaylistStepLogic.goesOn(PlaylistStore.savedUrl(ctx), PlaylistLogic.normalizeUrl(url))) { PlaylistStore.error = "Es läuft gerade ein Ladevorgang."; return }
        PlaylistStore.error = null
        // A playlist that was stored before stays, only its update failed: say so instead of going on silently
        PlaylistStore.refreshError?.let { AppToast.show(ctx, Lang.tr("Aktualisierung fehlgeschlagen: {0}").replace("{0}", Lang.tr(it)), true) }
        onDone(firstPlaylist)
    }
    // Backup servers (optional): after an interrupted entry, restore the ones already saved
    val backups = remember { backupList(pend?.url?.let { PlaylistStore.backups(ctx, it) } ?: emptyList()) }
    val startBackups = remember { backups.toList() }   // S16-13: what the form began with
    // Send from the phone: local mini server as long as this screen is open
    val ip = remember { PhoneImport.localIp() }
    val receiver = remember {
        PhoneImport { inp ->
            Handler(Looper.getMainLooper()).post {
                val u = if (inp.isXtream) PlaylistStore.xtreamUrl(inp.host, inp.user, inp.pass) else inp.url
                stalker = false
                step = AddStep.MANUAL
                phoneHelp = null
                if (inp.isXtream) { xtream = true; host = inp.host; user = inp.user; pass = inp.pass } else { xtream = false; url = inp.url }
                if (u == null) PlaylistStore.error = "Angaben unvollständig: Server, Benutzername und Passwort nötig."
                else {
                    // T-648: the waiting phone page is told when this load is over without a question
                    val ticket = PlaylistLogic.normalizeUrl(u)?.let { PhoneHandover.shared.ticketFor(it) }
                    scope.launch {
                        val ok = try { PlaylistStore.load(ctx, u, true) } finally { PhoneHandover.shared.finish(ticket) }
                        if (ok) loaded(u)
                    }
                }
            }
        }
    }
    var serving by remember { mutableStateOf(false) }
    var lockedBackup by remember { mutableStateOf<String?>(null) }
    lockedBackup?.let { t -> RestorePasswordDialog(ctx, t) { lockedBackup = null } }
    DisposableEffect(Unit) {
        // Round 20: upload a playlist file from the phone, read the crash report on the phone
        receiver.uploadDir = ImportFiles.tmpDir(ctx)
        receiver.saveUpload = { name, f -> ImportFiles.save(ctx, name, f) }
        receiver.crash = { phoneDiagReport(ctx) }
        // Full transfer from another device (settings, history, playlists with logins): also possible from the phone page
        // T-668: an encrypted backup asks for its password here, not on the phone page
        receiver.restoreOnDevice = { t ->
            val ask = Backup.mustAskPassword(ctx, t)
            if (ask) Handler(Looper.getMainLooper()).post { lockedBackup = t }
            ask
        }
        receiver.restore = { t ->
            val ok = Backup.restoreWithStored(ctx, t) >= 0
            if (ok) Handler(Looper.getMainLooper()).postDelayed({ Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }, 1500)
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
        // T-648: the phone page stays and moves on to the content choice. Only where the TV asks and serves that choice
        // ([ContentPicker]): on a TV, with the switch on, for a playlist without a choice of its own
        receiver.follow = { inp ->
            val u = (if (inp.isXtream) PlaylistStore.xtreamUrl(inp.host, inp.user, inp.pass) else inp.url)?.let { PlaylistLogic.normalizeUrl(it) }
            if (u != null && tv && PlaylistStore.asksContent(ctx, u)) PhoneHandover.shared.start(u) else null
        }
        serving = receiver.start()
        onDispose { receiver.stop(); PhoneHandover.shared.clear() }
    }
    val canCancel = PlaylistStore.lists.isNotEmpty() || PlaylistStore.channels.isNotEmpty()
    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val u = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ImportFiles.fromUri(ctx, uri) }
            if (u == null) PlaylistStore.error = "Das ist keine gültige M3U-Datei."
            else {
                xtream = false; stalker = false; url = u   // "Try again" and "Add" then use this file
                if (PlaylistStore.load(ctx, u, true)) loaded(u)
            }
        }
    }
    // Backup of another device (with playlists and logins): load the file, the app restarts with everything in place
    // T-376c (F1): a cancel right after the launch means the device has no picker (Fire OS shows its own message and returns
    // "cancelled" at once, see BackupPickerLogic): then the app's own message points to Google Drive and the Wi-Fi transfer
    var pickLaunchedAt by remember { mutableStateOf(0L) }
    val pickBackup = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            if (BackupPickerLogic.looksMissing(pickLaunchedAt, android.os.SystemClock.elapsedRealtime())) PlaylistStore.error = BackupFlowLogic.NO_PICKER
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            var text: String? = null
            val code = restoreRun.run({
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { BackupCheckLogic.readLimited(it) } ?: return@runCatching -1
                    val t = String(bytes, Charsets.UTF_8)
                    text = t
                    Backup.restoreWithStored(ctx, t)
                }.getOrDefault(-1)
            }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }
            if (code == Backup.ERR_PASSPHRASE) { lockedBackup = text } else { PlaylistStore.error = "Keine gültige Sicherung gefunden." }
        }
    }
    // T-230 (audit B3): switching between step 1 and 2 replaces the focused button; the focus waits on an invisible anchor
    // of the screen meanwhile (FocusPark.kt) instead of landing on the top-left element for 120 ms
    val park = rememberFocusPark()
    // T-140, T-376c: Back in the manual or restore step returns to step 1 (TV and touch)
    val back = AddPlaylistStepLogic.back(step, canCancel)
    BackHandler(enabled = back != AddPlaylistStepLogic.Back.NONE) {
        if (back == AddPlaylistStepLogic.Back.TO_STEP_ONE) { park.park(); PlaylistStore.error = null; step = AddStep.WAYS } else { if (back == AddPlaylistStepLogic.Back.CANCEL) PlaylistStore.clearPending(ctx); onDone(false) }
    }
    // The file picker of "From a file on this device" (step RESTORE): remembers when it was started (fast-cancel check above)
    fun launchBackupPicker() {
        pickLaunchedAt = android.os.SystemClock.elapsedRealtime()
        try { pickBackup.launch(arrayOf("*/*")) } catch (e: Exception) { PlaylistStore.error = BackupFlowLogic.NO_PICKER }
    }

    // Interrupted in the middle of loading last time: continue automatically without entering anything again
    LaunchedEffect(Unit) {
        val p = pend ?: return@LaunchedEffect
        when {
            p.autoResume && !PlaylistStore.loading -> { if (PlaylistStore.load(ctx, p.url, true, resumed = true)) loaded(p.url) }
            p.interrupted -> PlaylistStore.error = "Das Laden wurde mehrmals unterbrochen. Deine Angaben sind gespeichert – drücke „Hinzufügen“, um es erneut zu versuchen."
            p.msg != null -> PlaylistStore.error = p.msg
        }
    }

    // The choices of the form stay when a load fails (they stand above the loading screen)
    // #90: some providers reject the VLC user-agent (403); this playlist can send the app's own identifier instead
    // S16-20: after an interrupted entry the form starts with the stored identifier and box model, not with the standard ones
    val startNativeUa = remember { pend?.url?.let { PlaylistStore.nativeUa(ctx, it) } ?: false }
    var nativeUa by remember { mutableStateOf(startNativeUa) }
    // #507: own identifier; the third choice of the identifier button
    val startCustomUa = remember { pend?.url?.let { PlaylistStore.customUa(ctx, it) }.orEmpty() }
    var customOn by remember { mutableStateOf(startCustomUa.isNotEmpty()) }
    var customUa by remember { mutableStateOf(startCustomUa) }
    val startModel = remember { StalkerModelLogic.clean(pendS?.model) }
    // T-371 (#440): content types of the new playlist (all on = nothing stored)
    // T-395: an interrupted playlist keeps the types chosen for it, so "Try again" after an app start loads the same
    var types by remember { mutableStateOf(pend?.let { PlaylistMode.types(ctx, it.url) } ?: PlaylistModeLogic.ALL) }
    var typesErr by remember { mutableStateOf<String?>(null) }
    // T-376c: the rarely needed fields (and the content type switches, problem 5) sit behind "Advanced", on TV and touch
    var advanced by remember { mutableStateOf(backups.any { it.isNotBlank() } || sn.isNotBlank() || devId.isNotBlank() || devId2.isNotBlank() || startNativeUa || startCustomUa.isNotEmpty() || startModel != StalkerModelLogic.DEFAULT || startSendEmpty) }
    // #75: box model for portals that accept only certain models (pressed again for the next one)
    var stbModel by remember { mutableStateOf(startModel) }
    if (PlaylistStore.loading) { PlaylistLoadingOverlay(); return }

    fun address(): String? = if (stalker) StalkerLogic.source(portal, mac, sn, devId, devId2, stbModel, sendEmpty)?.encode() else if (xtream) PlaylistStore.xtreamUrl(host, user, pass) else url

    // Same start for "Add" and "Choose languages"; the second one asks for the languages first (#73, 19 Nov feedback)
    fun startLoad(chooseLanguages: Boolean, reset: Boolean = false) {
        if (PlaylistStore.loading) return
        val finalUrl = address()
        if (finalUrl == null) PlaylistStore.error = if (stalker) "Angaben unvollständig: Portal-Adresse und MAC-Adresse (z. B. 00:1A:79:12:34:56) nötig." else "Angaben unvollständig: Server, Benutzername und Passwort nötig."
        else if (xtream && !stalker && !backupsValid(backups)) PlaylistStore.error = BACKUP_INVALID
        else {
            // S16-13: for a saved address only what the user changed here, else its backup servers and identifier were reset
            val fresh = isNew(finalUrl)
            if (xtream && !stalker && PlaylistFormLogic.writesBackups(fresh, backups, startBackups)) PlaylistStore.setBackups(ctx, finalUrl, backups.toList())
            if (PlaylistFormLogic.writesIdentifier(fresh, nativeUa, startNativeUa)) PlaylistStore.setNativeUa(ctx, finalUrl, !stalker && nativeUa)
            val own = if (!stalker && customOn) PlaylistUaLogic.clean(customUa) else ""
            if (fresh || own != startCustomUa) PlaylistStore.setCustomUa(ctx, finalUrl, own)
            // T-371: before the load reads it. T-392: a type switched on again after a failed try is stored too; a playlist that is already there keeps its own setting,
            // except after "Change selection" ([reset])
            if (ImportFlowLogic.storesTypes(types, PlaylistMode.types(ctx, finalUrl), fresh, reset)) PlaylistMode.setTypes(ctx, finalUrl, types)
            if (chooseLanguages) PlaylistStore.requestLanguageChoice()
            scope.launch { if (PlaylistStore.load(ctx, finalUrl, true)) loaded(finalUrl) }
        }
    }
    // T-392: "Change selection" after a choice that left nothing: everything on again, and the question for the content comes once more.
    // T-395: also for a portal and for a playlist that is already saved (its choice left nothing, so the same error came back)
    fun startOver() {
        types = PlaylistModeLogic.ALL
        address()?.let { ContentChoiceStore.clear(ctx, it) }
        startLoad(false, reset = true)
    }

    val phoneAddress = if (serving && ip != null) "http://" + ip + ":" + receiver.port else null
    // Without a file picker (most TV boxes) the phone page takes over: show its address instead of an error text (M3U file, step 2)
    fun needPhone(kind: PhoneHelp) {
        if (phoneAddress == null) PlaylistStore.error = NO_PHONE else phoneHelp = kind
    }

    // Phone: one column without the phone card (it is the phone); TV and tablet: the card stands on the right
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val compact = !tv && (cfg.screenWidthDp < 900 || cfg.screenHeightDp > cfg.screenWidthDp)
    val card = !compact

    // Where the cursor starts: the first way in step 1, the first mode in step 2 (not a field: that would open the keyboard at once), the first way of
    // "Restore backup". T-392: after a failed load the first button of the problem, so the way out needs no search
    val hubFocus = remember { FocusRequester() }
    val manualFocus = remember { FocusRequester() }
    val restoreFocus = remember { FocusRequester() }
    val problemFocus = remember { FocusRequester() }
    val fieldFocus = remember { FocusRequester() }
    val error = PlaylistStore.error
    val help = error?.let { ImportFlowLogic.help(it) }
    var landed by remember { mutableStateOf<AddStep?>(null) }
    LaunchedEffect(tv, step, error) {
        val toProblem = step == AddStep.MANUAL && help?.acts?.isNotEmpty() == true
        if (landed == step && !toProblem) return@LaunchedEffect   // the message went away: the cursor stays where it is
        landed = step
        // T-230: as soon as the target is laid out (before: after a fixed 120 ms)
        park.land(FocusSwapLogic.waitMs(120)) {
            (when (step) { AddStep.WAYS -> hubFocus; AddStep.RESTORE -> restoreFocus; AddStep.MANUAL -> if (toProblem) problemFocus else manualFocus }).requestFocus()
        }
    }

    // T-140, T-224c: the screen is never drawn smaller than the design (before: x0.85 to x0.92). T-392: one layout for TV, tablet and phone.
    // The screen scrolls without animation (the app-wide soft scrolling made this screen trail behind the cursor).
    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides InstantSpec) {
        Box(
            Modifier.fillMaxSize().setupPage().aboveKeyboard()
                .padding(horizontal = if (compact) 12.dp else if (tv) DS.PageX else 28.dp, vertical = if (compact) 6.dp else if (tv) DS.PageY else 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            FocusParkAnchor(park)   // T-230: size 0, stays while the steps are swapped
            Row(Modifier.fillMaxHeight().widthIn(max = if (card) 1400.dp else 820.dp), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                Column(
                    // Padding in the scroll area: the focused button is enlarged and must not be cut off
                    Modifier.weight(1.3f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step) {
                        AddStep.WAYS -> {
                            SetupTitle("Playlist hinzufügen", big = true)
                            // Many new users ask which link to enter: say at once what is needed and that the app brings no content of its own
                            Text(WHAT_YOU_NEED, color = Tok.TextMid, fontSize = DS.TextBody, lineHeight = 23.sp)
                            help?.let { ProblemBox(error, it.copy(acts = emptyList())) {} }
                            AddWaysButtons(
                                canCancel, hubFocus,
                                onPhone = if (card && phoneAddress != null) ({ phoneHelp = PhoneHelp.LOGIN }) else null,
                                onAdd = { park.park(); PlaylistStore.error = null; step = AddStep.MANUAL },
                                onRestore = { park.park(); PlaylistStore.error = null; step = AddStep.RESTORE },
                                onCancel = { PlaylistStore.clearPending(ctx); onDone(false) },
                                onDemo = { PlaylistStore.clearPending(ctx); PlaylistStore.error = null; DemoMode.enter(); onDone(false) }
                            )
                        }
                        // T-376c: step "Restore backup": Google Drive, Wi-Fi, file
                        AddStep.RESTORE -> {
                            SetupTitle("Sicherung wiederherstellen")
                            help?.let { ProblemBox(error, it.copy(acts = emptyList())) {} }
                            RestoreStep(ctx, phoneAddress, receiver.code, restoreFocus, onPickFile = { launchBackupPicker() },
                                onBack = { park.park(); PlaylistStore.error = null; step = AddStep.WAYS })
                        }
                        // Step 2: manual entry. One column of fields for the chosen mode; the rarely needed ones sit behind "Advanced"
                        AddStep.MANUAL -> {
                            SetupTitle("Was hast du von deinem Anbieter bekommen?")
                            help?.let { h ->
                                ProblemBox(error, h, problemFocus) { a ->
                                    when (a) {
                                        ImportFlowLogic.Act.RETRY -> startLoad(false)
                                        ImportFlowLogic.Act.LANGUAGES -> startLoad(true)
                                        ImportFlowLogic.Act.CHOICE -> startOver()
                                        ImportFlowLogic.Act.EDIT -> runCatching { fieldFocus.requestFocus() }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModeTab("M3U-Link", !xtream && !stalker, Modifier.weight(1f).focusRequester(manualFocus)) { xtream = false; stalker = false }
                                ModeTab("Xtream-Login", xtream && !stalker, Modifier.weight(1f)) { xtream = true; stalker = false }
                                ModeTab("Stalker-Portal", stalker, Modifier.weight(1f)) { stalker = true; xtream = false }
                            }
                            Text(if (stalker) MODE_STALKER else if (xtream) MODE_XTREAM else MODE_M3U, color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                            val field = Modifier.focusRequester(fieldFocus)
                            if (stalker) {
                                Field(portal, { portal = it }, "Portal-Adresse (z. B. http://portal.tld:8080/c/)", inner = field, height = FieldH)
                                Field(mac, { mac = it }, "MAC-Adresse", height = FieldH)
                            } else if (!xtream) {
                                Field(url, { url = it }, "http://…/playlist.m3u", inner = field, height = FieldH)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FocusButton("Aus Zwischenablage einfügen", compact = true) {
                                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.primaryClip?.getItemAt(0)?.text?.let { url = it.toString().trim() }
                                    }
                                    // Round 20: M3U file from the device (USB stick, Downloads …); without a file picker the phone page takes over
                                    FocusButton("Datei vom Gerät", compact = true) {
                                        try { pickFile.launch(arrayOf("*/*")) } catch (e: Exception) { needPhone(PhoneHelp.PLAYLIST) }
                                    }
                                }
                            } else {
                                Field(host, { host = it }, "Server (z. B. http://server.tld:8080)", inner = field, height = FieldH)
                                Field(user, { user = it }, "Benutzername", height = FieldH)
                                // The eye inside the field shows or hides the password
                                Field(pass, { pass = it }, "Passwort", password = !showPass, height = FieldH, trailing = { EyeToggle(showPass) { showPass = !showPass } })
                            }
                            // T-371 (#440), T-392: which content types the playlist keeps; in sight, not behind "Advanced" (all on = nothing stored)
                            Text("Was möchtest du sehen?", color = Tok.TextHi, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for ((bit, label) in TYPE_SWITCHES) TypeSwitch(label, types and bit != 0) {
                                    val next = PlaylistModeLogic.toggle(types, bit); typesErr = if (next == types) TYPES_LAST_HINT else null; types = next
                                }
                            }
                            if (typesErr != null || types != PlaylistModeLogic.ALL) Text(typesErr ?: TYPES_NEW_HINT, color = if (typesErr != null) DS.Error else Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                            if (advanced) {
                                // Rarely needed: serial and device IDs of a portal, the box model, the user agent and the backup servers
                                if (stalker) {
                                    Field(sn, { sn = it }, "Seriennummer (optional)", height = FieldH)
                                    Field(devId, { devId = it }, "Device ID (optional)", height = FieldH)
                                    Field(devId2, { devId2 = it }, "Device ID 2 (optional)", height = FieldH)
                                    ListButton(if (sendEmpty) "Leere Felder: Leer senden" else "Leere Felder: Automatisch", Modifier.fillMaxWidth(), chevron = false) { sendEmpty = !sendEmpty }
                                    Text(SEND_EMPTY_HINT, color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                                    // It also says what the app does with empty fields, so it only fits "Automatic"
                                    if (!sendEmpty) Text("Seriennummer und Device IDs nur eintragen, wenn dein Anbieter sie verlangt (wie bei TiviMate oder STB Emu). Leer = die App erzeugt eigene Werte.", color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                                    ListButton("STB $stbModel", Modifier.fillMaxWidth(), chevron = false) { stbModel = StalkerModelLogic.next(stbModel) }
                                } else {
                                    ListButton(Lang.tr(if (customOn) "Kennung: eigene" else if (nativeUa) "Kennung: IPVIO" else "Kennung: VLC"), Modifier.fillMaxWidth(), chevron = false) {
                                        // VLC -> IPVIO -> own -> VLC
                                        if (customOn) customOn = false else if (nativeUa) { nativeUa = false; customOn = true } else nativeUa = true
                                    }
                                    if (customOn) {
                                        Field(customUa, { customUa = it }, "Eigene Kennung (User-Agent)", height = FieldH)
                                        Text(CUSTOM_UA_HINT, color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                                    }
                                }
                                if (xtream && !stalker) {
                                    BackupFields(backups)
                                    ListButton("+ Backup-Server", Modifier.fillMaxWidth(), chevron = false) { backups.add("") }
                                    Text(BACKUP_HINT, color = Tok.TextMid, fontSize = DS.TextHint, lineHeight = 21.sp)
                                }
                            }
                            // The main action stands alone and in the accent colour; the others sit below it, side by side
                            KeyGroup { group ->
                                Column(group, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ListButton("Hinzufügen", Modifier.fillMaxWidth(), primary = true, center = true) { startLoad(false) }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        // The button says what a press does: open the expert fields, or go back to the simple ones
                                        ListButton(if (advanced) "Einfach" else "Erweitert", Modifier.weight(1f), center = true) { advanced = !advanced }
                                        ListButton("Zurück", Modifier.weight(1f), center = true) { park.park(); PlaylistStore.error = null; step = AddStep.WAYS }
                                    }
                                }
                            }
                        }
                    }
                }
                if (card) PhoneCard(Modifier.weight(0.85f).padding(vertical = 12.dp), phoneAddress, receiver.code)
            }
        }
        phoneHelp?.let { kind ->
            if (phoneAddress != null) BigQrDialog(
                phoneAddress, receiver.code,
                body = if (kind == PhoneHelp.PLAYLIST) "Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch." else BIG_QR,
                extra = if (kind == PhoneHelp.PLAYLIST) "Handy mit demselben WLAN verbinden wie dieses Gerät." else SEND_IT
            ) { phoneHelp = null }
        }
    }
}

/** A playlist address that is not one of the saved playlists. */
private fun isNew(url: String): Boolean = PlaylistLogic.normalizeUrl(url).let { u -> PlaylistStore.lists.none { it.url == u } }

private val FieldH: androidx.compose.ui.unit.Dp @Composable get() = touchHeight(54.dp)

private const val WHAT_YOU_NEED = "Du brauchst einen Link oder Zugangsdaten von deinem IPTV-Anbieter. IPVIO ist nur das Abspielgerät und bringt keine Sender, Filme oder Links mit."
private const val MODE_M3U = "Eine einzelne Adresse. Oft steht am Ende .m3u oder in der Mitte get.php."
private const val MODE_XTREAM = "Drei Angaben: Server, Benutzername und Passwort."
private const val MODE_STALKER = "Eine Portal-Adresse und eine MAC-Adresse, die mit 00:1A:79 beginnt."
private const val TYPES_NEW_HINT = "IPVIO behält nur, was hier eingeschaltet ist. Der Download wird dadurch nicht immer kürzer."
private const val CUSTOM_UA_HINT = "Nur eintragen, wenn dein Anbieter eine bestimmte Kennung verlangt. Leer = VLC."
private const val NO_PHONE = "Die Übertragung vom Handy ist gerade nicht verfügbar. Das Gerät muss mit dem WLAN verbunden sein."
private const val BIG_QR = "Handy und dieses Gerät müssen im selben WLAN sein. Halte die Kamera auf das Bild. Es klappt auch aus einiger Entfernung."
private const val SEND_IT = "Zugangsdaten eintragen oder eine M3U-Datei hochladen und senden. Die Playlist wird danach automatisch geladen."

/** Emblem and heading of a setup page. */
@Composable
private fun SetupTitle(text: String, big: Boolean = false) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    BrandMark(Modifier.size(if (big) 44.dp else 36.dp))
    Text(text, color = Tok.TextHi, fontSize = if (big) 30.sp else DS.TextSection, lineHeight = if (big) 36.sp else 32.sp, fontWeight = FontWeight.Bold)
}

/** Switch of one content type: check mark and accent text while it is on. */
@Composable
private fun TypeSwitch(label: String, on: Boolean, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val c = keyButtonColors(f, primary = false)
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            Modifier.clip(shape).background(c.bg).focusOutline(f, shape).keyEdge().border(DS.Line, if (f) c.line else if (on) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .toggleable(on, role = androidx.compose.ui.semantics.Role.Switch) { onClick() }
                .heightIn(min = touchHeight(46.dp)).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickSwitchMark(on, f)
            Text(label, color = c.text, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

/** What the phone should send: the login (first way of step 1), or a playlist file when the device has no file picker (T-140). */
private enum class PhoneHelp { LOGIN, PLAYLIST }

/** Eye inside the password field (DESIGN.md 4.1): shows or hides the password. */
@Composable
internal fun EyeToggle(shown: Boolean, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val spoken = Lang.tr(if (shown) "Passwort verbergen" else "Passwort anzeigen")
    FocusInkScope(f) {
        Box(
            Modifier.size(touchHeight(40.dp)).clip(RoundedCornerShape(DS.RadiusKey)).background(focusFill(f, Color.Transparent)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                .onFocusChanged { f = it.isFocused }.semantics { contentDescription = spoken }.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { AppIcon(if (shown) AIcon.EyeOff else AIcon.Eye, if (f) Color.White else Tok.TextMid, size = 22.dp) }
    }
}

/** The QR code at full size with the address and the code; Back or OK closes it. */
@Composable
private fun BigQrDialog(
    address: String, code: String,
    body: String = BIG_QR,
    extra: String? = null,
    onClose: () -> Unit
) {
    AppDialog(onClose) {
        val close = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(100)) { runCatching { close.requestFocus() }.getOrDefault(false) } }   // T-230 (C2)
        Box(Modifier.fillMaxSize().background(KeyWell).focusRequester(close).clickable { onClose() }, contentAlignment = Alignment.Center) {
            Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
                QrImage(address, 420.dp)
                Column(Modifier.widthIn(max = 420.dp).weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Mit der Handy-Kamera scannen", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(body, color = Muted, fontSize = 18.sp, lineHeight = 26.sp)
                    if (extra != null) Text(extra, color = Muted, fontSize = 18.sp, lineHeight = 26.sp)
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
 * T-140, T-392: the phone card of TV and tablet, next to every step. Everything needed is on it at once: the QR code to scan, the address and the
 * code for a phone that does not scan, and what to do there. The QR code is the only focus target of the card (OK shows it large).
 */
@Composable
internal fun PhoneCard(modifier: Modifier, address: String?, code: String) {
    val shape = RoundedCornerShape(DS.RadiusCapsule)
    var bigQr by remember { mutableStateOf(false) }
    Column(
        modifier.then(if (address != null) Modifier.fillMaxHeight() else Modifier).clip(shape).background(Surf).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Einfacher mit dem Handy", color = Tok.TextHi, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        if (address == null) Text(NO_PHONE, color = DS.Warning, fontSize = DS.TextLead, lineHeight = 26.sp)
        else {
            // Layout: the QR code sits on top, the steps and the address run underneath at full width, so every line can be read
            var qf by remember { mutableStateOf(false) }
            val spoken = Lang.tr("Mit der Handy-Kamera scannen")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.clip(RoundedCornerShape(DS.RadiusCard)).border(if (qf) DS.PictureFocusBorder else 0.dp, DS.FocusFill, RoundedCornerShape(DS.RadiusCard))
                        .onFocusChanged { qf = it.isFocused }.semantics { contentDescription = spoken }.clickable { bigQr = true }.padding(6.dp)
                ) { QrImage(address, 146.dp) }
                Text("OK = groß", color = if (qf) Tok.TextHi else Tok.TextLow, fontSize = DS.TextHint, modifier = Modifier.weight(1f))
            }
            Step(1, "Handy mit demselben WLAN verbinden wie dieses Gerät.")
            Step(2, "Mit der Handy-Kamera scannen oder diese Adresse im Browser öffnen:")
            Text(address, color = Accent2, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, raw = true, modifier = Modifier.padding(start = 40.dp))
            Row(Modifier.padding(start = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Code", color = Tok.TextMid, fontSize = DS.TextLead)
                Text(code, color = Tok.TextHi, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp, raw = true)
            }
            Step(3, "Zugangsdaten eintragen und senden. Hier geht es dann von selbst weiter.")
        }
    }
    if (bigQr && address != null) BigQrDialog(address, code, extra = SEND_IT) { bigQr = false }
}

/**
 * T-140: choice of the way to enter a playlist (M3U, Xtream, Stalker). Kept apart from the action buttons so a chosen mode never looks like the
 * "Add" action. T-392: key look, chosen = accent line, accent text and a dot.
 */
@Composable
internal fun ModeTab(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val c = keyButtonColors(f, primary = false)
    FocusInkScope(f) {
        Row(
            modifier.clip(shape).background(c.bg).keyEdge().border(DS.Line, if (f) c.line else if (selected) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }.selectable(selected, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
                .heightIn(min = touchHeight(DS.ButtonHeight)).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // The dot is always there (transparent when not chosen), so the text does not move when the choice changes
            Box(Modifier.padding(end = 8.dp).size(7.dp).clip(CircleShape).background(if (!selected) Color.Transparent else if (f) focusInk() else AccentMark))
            Text(text, color = if (!f && selected) Accent2 else c.text, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** One numbered step (DESIGN.md 4.3 Steps). */
@Composable
private fun Step(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Surf)
                .border(DS.Line, AccentMark, RoundedCornerShape(DS.RadiusPillPercent)),
            contentAlignment = Alignment.Center
        ) {
            Text(n.toString(), color = AccentMark, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text(text, color = Color.White, fontSize = DS.TextBody, lineHeight = 23.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Explanation under the backup fields (Add playlist and Settings > Playlists). */
/** T-371 (#440): hints of the three content type switches (add screen and edit window). */
/** The three switches: bit and German key (same keys as the dictionaries). */
internal val TYPE_SWITCHES = listOf(PlaylistModeLogic.LIVE to "Live TV", PlaylistModeLogic.MOVIES to "Filme", PlaylistModeLogic.SERIES to "Serien")
internal const val TYPES_HINT = "Abgeschaltete Inhalte werden aus dieser Playlist nicht geladen. Einzelne Kategorien wählst du weiter unter „Inhalte wählen“."
internal const val TYPES_LAST_HINT = "Mindestens ein Inhaltstyp muss eingeschaltet bleiben."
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
