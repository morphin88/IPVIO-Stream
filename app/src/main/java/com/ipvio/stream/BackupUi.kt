package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** T-560: every restore that a page starts runs here, so it ends with the restart also when the page is left meanwhile. */
internal val restoreRun = RestoreRunLogic(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), Dispatchers.IO) { Reminders.foreground }

/**
 * Settings > Backup (T-335, T-376b): one page with three tabs, the same three ways the first start offers:
 * Google Drive (a note instead where the build has no Google client), Phone (Wi-Fi), File. Texts are German source texts (translation keys).
 */
@Composable
internal fun BackupPage(ctx: Context) {
    val drive = DriveSync.available()
    SettingsTabs(BackupFlowLogic.TAB_NAMES, "backup", BackupFlowLogic.firstWay(BackupFlowLogic.WAYS, drive)) { i ->
        when (BackupFlowLogic.WAYS[i]) {
            BackupFlowLogic.Way.DRIVE -> if (drive) DriveTab(ctx) else SettingBox { Hint(BackupFlowLogic.driveMissingText(fileOffered = true)) }
            BackupFlowLogic.Way.PHONE -> TransferSection(ctx)
            BackupFlowLogic.Way.FILE -> BackupFileTab(ctx)
        }
    }
}

/** The File tab: what the backup contains, save to the device or a chosen place, restore from the device, undo. */
@Composable
internal fun BackupFileTab(ctx: Context) {
    val scope = rememberCoroutineScope()
    var backupMsg by remember { mutableStateOf<String?>(null) }
    // What a new backup contains; all parts by default (the same file as before the choice existed)
    var chosen by remember { mutableStateOf(BackupSelectLogic.ALL) }
    // T-370: when the picker was started; a cancel right after it means the device has no picker (see BackupPickerLogic)
    var launchedAt by remember { mutableStateOf(0L) }
    var launchedFull by remember { mutableStateOf(false) }
    var launchedLoad by remember { mutableStateOf(false) }
    // T-668: a new password before a full backup, the password of an encrypted file before its restore
    var newPassword by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf<String?>(null) }
    fun cancelled() {
        PendingBackupPassword.value = null
        if (BackupPickerLogic.looksMissing(launchedAt, android.os.SystemClock.elapsedRealtime()))
            backupMsg = if (launchedLoad) BackupPickerLogic.LOAD_MESSAGE else BackupPickerLogic.saveMessage(launchedFull)
    }

    // Save to a freely chosen place (Google Drive, Downloads, USB ...) or load from there
    val saveAs = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) cancelled()
        else scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val txt = Backup.exportText(ctx, false, chosen) ?: return@runCatching false
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(txt.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
            }
            backupMsg = if (ok) "Sicherung gespeichert." else "Sicherung fehlgeschlagen."
        }
    }
    // Same, but with playlists and logins: for the second device (contains passwords, keep the file private)
    val saveAsFull = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) cancelled()
        else scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val password = PendingBackupPassword.value ?: return@runCatching false
                    val txt = Backup.exportText(ctx, true, chosen, password) ?: return@runCatching false
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(txt.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
            }
            PendingBackupPassword.value = null
            backupMsg = if (ok) "Sicherung gespeichert." else "Sicherung fehlgeschlagen."
        }
    }
    val loadFrom = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) cancelled()
        else scope.launch {
            var text: String? = null
            val code = restoreRun.run({
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { BackupCheckLogic.readLimited(it) } ?: return@runCatching -1
                    val t = String(bytes, Charsets.UTF_8)
                    text = t
                    Backup.restoreWithStored(ctx, t)
                }.getOrDefault(-1)
            }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }
            if (code == Backup.ERR_PASSPHRASE) { locked = text } else { backupMsg = "Keine gültige Sicherung gefunden." }
        }
    }

    SectionTitle("Sicherung erstellen")
    Hint("Wähle, was die Sicherung enthält. Standardmäßig ist alles an.")
    ToggleRow("Favoriten und Listen", null, SyncLogic.Category.FAVORITES in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.FAVORITES) }
    ToggleRow("Verlauf und Weiterschauen", null, SyncLogic.Category.HISTORY in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.HISTORY) }
    ToggleRow("Einstellungen, Profile und Ausblendungen", null, SyncLogic.Category.SETTINGS in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.SETTINGS) }
    SettingBox {
        PillRow {
            PillButton("Sicherung erstellen") {
                scope.launch {
                    val f = withContext(Dispatchers.IO) { Backup.export(ctx, chosen) }
                    backupMsg = if (f != null) "Gespeichert: " + f.absolutePath else "Sicherung fehlgeschlagen."
                }
            }
            PillButton("Sicherung speichern unter …") {
                launchedAt = android.os.SystemClock.elapsedRealtime(); launchedFull = false; launchedLoad = false
                try { saveAs.launch("ipvio_backup.json") }
                catch (e: Exception) { backupMsg = BackupPickerLogic.saveMessage(false) }
            }
            PillButton("Sicherung mit Playlists speichern …") { newPassword = true }
        }
        Hint("„Speichern unter“ lässt dich den Ort wählen, zum Beispiel Google Drive, Downloads oder einen USB-Stick – so nimmst du die Sicherung auf ein anderes Gerät mit.")
        Hint("Gesichert werden Einstellungen, Favoriten, Verlauf, Weiterschauen und Profile. Playlists und Zugangsdaten sind nur in „Sicherung mit Playlists“ enthalten (die Datei enthält Passwörter, gib sie nicht weiter). Beim Wiederherstellen startet die App neu. Auf einem neuen Gerät geht das gleich beim Hinzufügen der ersten Playlist.")
    }

    SectionTitle("Sicherung wiederherstellen")
    PillRow {
        ConfirmPill("Sicherung wiederherstellen") {
            scope.launch {
                restoreRun.run({ Backup.restore(ctx) }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }
                backupMsg = "Keine gültige Sicherung gefunden."
            }
        }
        ConfirmPill("Sicherung aus Datei laden …") {
            launchedAt = android.os.SystemClock.elapsedRealtime(); launchedLoad = true
            try { loadFrom.launch(arrayOf("*/*")) }
            catch (e: Exception) { backupMsg = BackupPickerLogic.LOAD_MESSAGE }
        }
    }
    StatusLine(backupMsg, fontSize = 15.sp, modifier = Modifier.widthIn(max = 680.dp))
    UndoRestoreRow(ctx)
    if (newPassword) NewBackupPasswordDialog({ newPassword = false }) { password ->
        newPassword = false
        PendingBackupPassword.value = password
        launchedAt = android.os.SystemClock.elapsedRealtime(); launchedFull = true; launchedLoad = false
        try { saveAsFull.launch("ipvio_backup_full.json") }
        catch (e: Exception) { PendingBackupPassword.value = null; backupMsg = BackupPickerLogic.saveMessage(true) }
    }
    locked?.let { t -> RestorePasswordDialog(ctx, t) { locked = null } }
}
