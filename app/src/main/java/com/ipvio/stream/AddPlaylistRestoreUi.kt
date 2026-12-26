package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * T-376c: pieces of the Add playlist screen that are the same on TV and touch: the buttons of step 1 and the step
 * "Restore backup" (Google Drive, Wi-Fi, file). Texts are German source texts, translated through DictT376.
 */

/**
 * Step 1. T-392: the phone comes first and has the cursor where a phone can help ([onPhone], TV and tablet in a network), because typing an address
 * with the remote is slow. Then "Enter here", "Restore backup", and "Cancel" or "Continue without playlist". Every way says who needs it.
 */
@Composable
internal fun AddWaysButtons(
    canCancel: Boolean, firstFocus: FocusRequester, onPhone: (() -> Unit)?,
    onAdd: () -> Unit, onRestore: () -> Unit, onCancel: () -> Unit, onDemo: () -> Unit
) {
    KeyGroup { group ->
        Column(group, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onPhone != null) WayRow(AIcon.Phone, "Mit dem Handy eintragen", "Empfohlen: QR-Code scannen und am Handy tippen", Modifier.focusRequester(firstFocus), primary = true) { onPhone() }
            WayRow(AIcon.Edit, "Hier eintragen", "Link, Xtream-Login, Stalker-Portal oder Datei", if (onPhone == null) Modifier.focusRequester(firstFocus) else Modifier, primary = onPhone == null) { onAdd() }
            WayRow(AIcon.Restart, "Sicherung wiederherstellen", "Playlists, Favoriten und Verlauf von einem anderen Gerät") { onRestore() }
            // Nothing to add yet (first start): demo mode with sample entries and neutral placeholders, so the UI can be explored.
            // Settings then offer "Add playlist" to leave it.
            if (canCancel) ListButton("Abbrechen", Modifier.fillMaxWidth(), center = true) { onCancel() }
            else WayRow(AIcon.Eye, "Weiter ohne Playlist", "Die App mit Beispielen ansehen") { onDemo() }
        }
    }
}

/** `amazon.hardware.fire_tv`, the same check as [MobilePrefs.isMobile]: no document UI there (decision Q4). */
internal fun isFireTv(ctx: Context): Boolean = ctx.packageManager.hasSystemFeature("amazon.hardware.fire_tv")

/**
 * Step "Restore backup": the ways of [BackupFlowLogic.firstStartWays]. Google Drive and Wi-Fi open their panel under the
 * button; "From a file" starts the picker through [onPickFile] (not offered on Fire TV). Back leaves to step 1.
 * [phoneAddress] is the address of the receiver this screen already runs (null = not available).
 */
@Composable
internal fun RestoreStep(
    ctx: Context, phoneAddress: String?, code: String, firstFocus: FocusRequester,
    onPickFile: () -> Unit, onBack: () -> Unit
) {
    val driveOk = remember { DriveSync.init(ctx); DriveSync.available() }
    val ways = remember { BackupFlowLogic.firstStartWays(isFireTv(ctx)) }
    val first = BackupFlowLogic.firstWay(ways, driveOk)
    var open by remember { mutableStateOf<BackupFlowLogic.Way?>(null) }
    Text(BackupFlowLogic.RESTORE_TITLE, color = Color.White, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold)
    ways.forEachIndexed { i, w ->
        ListButton(BackupFlowLogic.wayLabel(w), Modifier.fillMaxWidth().then(if (i == first) Modifier.focusRequester(firstFocus) else Modifier)) {
            if (w == BackupFlowLogic.Way.FILE) onPickFile() else open = if (open == w) null else w
        }
        if (open == w) when (w) {
            BackupFlowLogic.Way.DRIVE -> if (driveOk) RestoreDrivePanel(ctx) else Hint(BackupFlowLogic.driveMissingText(BackupFlowLogic.Way.FILE in ways))
            BackupFlowLogic.Way.PHONE -> RestorePhonePanel(phoneAddress, code)
            BackupFlowLogic.Way.FILE -> Unit
        }
    }
    ListButton("Zurück", Modifier.fillMaxWidth(), chevron = false, center = true) { onBack() }
}

/** Google Drive: sign in inline, list the backups, restore (the same card as Settings > Backup, with its password field). */
@Composable
private fun RestoreDrivePanel(ctx: Context) {
    var status by remember { mutableStateOf("") }
    var remotes by remember { mutableStateOf<List<DriveSync.Remote>?>(null) }
    var pass by remember { mutableStateOf("") }
    // Loads the list as soon as the device is connected (also right after the sign-in finished)
    LaunchedEffect(DriveSync.connected) {
        if (!DriveSync.connected) { remotes = null; return@LaunchedEffect }
        DriveSync.list(ctx).onSuccess {
            // T-560: read once with the list and off the main thread (the keystore can be slow), not with every status text
            pass = withContext(Dispatchers.IO) { DriveSync.passphrase(ctx).orEmpty() }
            remotes = it
        }.onFailure { status = driveError(it); remotes = emptyList() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!DriveSync.connected) {
            Hint(BackupFlowLogic.DRIVE_SIGN_IN)
            DriveConnect(ctx) { status = it }
        } else {
            val r = remotes
            when {
                r == null -> Hint(BackupFlowLogic.DRIVE_SEARCHING)
                r.isEmpty() -> Hint(BackupFlowLogic.DRIVE_NONE)
                else -> DriveRestore(ctx, r, pass) { status = it }
            }
        }
        StatusLine(status)
    }
}

/** Wi-Fi: QR code, address and code of the `/restore` page of the receiver this screen runs, with the steps for the old device. */
@Composable
private fun RestorePhonePanel(address: String?, code: String) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (address == null) {
            Text(
                "Die Übertragung vom Handy ist gerade nicht verfügbar. Das Gerät muss mit dem WLAN verbunden sein.",
                color = DS.Warning, fontSize = DS.TextLead, lineHeight = 26.sp
            )
        } else {
            val url = BackupFlowLogic.restoreUrl(address)
            Hint(BackupFlowLogic.PHONE_STEPS)
            QrWithLabel(url, 150.dp)
            Text(url, color = Accent2, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, raw = true)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Code", color = Muted, fontSize = DS.TextLead)
                Text(code, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
            }
            Text("Handy mit demselben WLAN verbinden wie dieses Gerät.", color = Muted, fontSize = DS.TextHint, lineHeight = 21.sp)
        }
    }
}
