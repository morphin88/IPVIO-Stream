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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings > Memory > Backup (T-335): the screen is split into "Create backup" and "Restore backup".
 * New texts are English source texts for now (not yet in the translation dictionaries), like the Live sync rows.
 */
@Composable
internal fun BackupTab(ctx: Context) {
    val scope = rememberCoroutineScope()
    var backupMsg by remember { mutableStateOf<String?>(null) }
    // What a new backup contains; all parts by default (the same file as before the choice existed)
    // Drive buttons only when the app has Drive set up and the user is connected (T-335c)
    remember { if (DriveSync.available()) DriveSync.init(ctx); 0 }
    val drive = DriveSync.available() && DriveSync.connected
    var busy by remember { mutableStateOf(false) }
    var remotes by remember { mutableStateOf<List<DriveSync.Remote>?>(null) }
    var chosen by remember { mutableStateOf(BackupSelectLogic.ALL) }
    val noPicker = "This device has no file picker. Use \"Create backup\" instead."

    // Save to a freely chosen place (Google Drive, Downloads, USB ...) or load from there
    val saveAs = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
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
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val txt = Backup.exportText(ctx, true, chosen) ?: return@runCatching false
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(txt.toByteArray(Charsets.UTF_8)) } != null
                }.getOrDefault(false)
            }
            backupMsg = if (ok) "Sicherung gespeichert." else "Sicherung fehlgeschlagen."
        }
    }
    val loadFrom = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching -1
                    if (bytes.size > 4 * 1024 * 1024) -1 else Backup.restoreText(ctx, String(bytes, Charsets.UTF_8))
                }.getOrDefault(-1)
            }
            if (n >= 0) Profiles.restart(ctx) else backupMsg = "Keine gültige Sicherung gefunden."
        }
    }

    SectionTitle("Create backup")
    Hint("Choose what the backup contains. Everything is on by default.")
    ToggleRow("Favorites and lists", null, SyncLogic.Category.FAVORITES in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.FAVORITES) }
    ToggleRow("History and continue watching", null, SyncLogic.Category.HISTORY in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.HISTORY) }
    ToggleRow("Settings, profiles and hidden items", null, SyncLogic.Category.SETTINGS in chosen) { chosen = BackupSelectLogic.toggle(chosen, SyncLogic.Category.SETTINGS) }
    PillRow {
        PillButton("Sicherung erstellen") {
            scope.launch {
                val f = withContext(Dispatchers.IO) { Backup.export(ctx, chosen) }
                backupMsg = if (f != null) "Gespeichert: " + f.absolutePath else "Sicherung fehlgeschlagen."
            }
        }
        PillButton("Sicherung speichern unter …") {
            try { saveAs.launch("ipvio_backup.json") }
            catch (e: Exception) { backupMsg = noPicker }
        }
        PillButton("Sicherung mit Playlists speichern …") {
            try { saveAsFull.launch("ipvio_backup_full.json") }
            catch (e: Exception) { backupMsg = "This device has no file picker. Use the Wi-Fi transfer below." }
        }
    }
    if (drive) PillRow {
        PillButton("Save Backup to Google Drive") {
            if (busy) return@PillButton
            busy = true
            backupMsg = "Sichern …"
            scope.launch {
                // Playlists stay out here; they go with the sync password in Settings > Memory > Google Drive
                val t = withContext(Dispatchers.IO) { Backup.exportSync(ctx, null, chosen) }
                backupMsg = if (t == null) "Sicherung fehlgeschlagen."
                else DriveSync.upload(ctx, t).fold({ "In Google Drive gesichert." }, { driveError(it) })
                busy = false
            }
        }
    }
    Hint("„Speichern unter“ lässt dich den Ort wählen, zum Beispiel Google Drive, Downloads oder einen USB-Stick – so nimmst du die Sicherung auf ein anderes Gerät mit.")
    Hint("Gesichert werden Einstellungen, Favoriten, Verlauf, Weiterschauen und Profile. Playlists und Zugangsdaten sind nur in „Sicherung mit Playlists“ enthalten (die Datei enthält Passwörter, gib sie nicht weiter). Beim Wiederherstellen startet die App neu. Auf einem neuen Gerät geht das gleich beim Hinzufügen der ersten Playlist.")

    SectionTitle("Restore backup")
    PillRow {
        ConfirmPill("Sicherung wiederherstellen") {
            scope.launch {
                val n = withContext(Dispatchers.IO) { Backup.restore(ctx) }
                if (n >= 0) Profiles.restart(ctx) else backupMsg = "Keine gültige Sicherung gefunden."
            }
        }
        ConfirmPill("Sicherung aus Datei laden …") {
            try { loadFrom.launch(arrayOf("*/*")) }
            catch (e: Exception) { backupMsg = "This device has no file picker. Use the Wi-Fi transfer below, or the Restore backup button for a backup made here." }
        }
    }
    if (drive) PillRow {
        PillButton("Import Backup from Google Drive") {
            if (busy) return@PillButton
            busy = true
            backupMsg = "Laden …"
            scope.launch {
                DriveSync.list(ctx).onSuccess {
                    remotes = it
                    backupMsg = if (it.isEmpty()) "In Google Drive gibt es noch keine Sicherung." else ""
                }.onFailure { backupMsg = driveError(it) }
                busy = false
            }
        }
    }
    if (drive) remotes?.takeIf { it.isNotEmpty() }?.let { list ->
        DriveRestore(ctx, list, DriveSync.passphrase(ctx).orEmpty()) { backupMsg = it }
    }
    StatusLine(backupMsg, fontSize = 15.sp, modifier = Modifier.widthIn(max = 680.dp))
    TransferSection(ctx)
}
