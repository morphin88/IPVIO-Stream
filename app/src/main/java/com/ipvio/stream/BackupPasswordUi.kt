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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** T-668: the password of a full backup while the file picker is open. Memory only, never stored. */
internal object PendingBackupPassword {
    var value: String? = null
}

/** T-668: asks for a new backup password twice. It is typed on this device only, never on a phone page. */
@Composable
internal fun NewBackupPasswordDialog(onCancel: () -> Unit, onPassword: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AppDialog(onCancel) {
        val start = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 16.dp) {
            WindowTitle("Passwort für das Backup")
            WindowText("Die Playlists mit Zugangsdaten werden mit diesem Passwort verschlüsselt. Ohne das Passwort lassen sie sich nicht wiederherstellen. Ältere App-Versionen stellen aus so einer Datei keine Playlists wieder her.")
            Field(first, { first = it.take(64); error = null }, "Passwort (mindestens 8 Zeichen)", Modifier.widthIn(max = 520.dp), inner = Modifier.focusRequester(start), password = true)
            Field(second, { second = it.take(64); error = null }, "Passwort wiederholen", Modifier.widthIn(max = 520.dp), password = true)
            StatusLine(error, color = DS.Warning)
            WindowButtons {
                PillButton("Abbrechen") { onCancel() }
                PillButton("Weiter", light = true) {
                    when (BackupPasswordLogic.check(first, second)) {
                        BackupPasswordLogic.Check.OK -> onPassword(first)
                        BackupPasswordLogic.Check.TOO_SHORT -> error = "Das Passwort braucht mindestens 8 Zeichen."
                        BackupPasswordLogic.Check.DIFFERENT -> error = "Die beiden Passwörter sind verschieden."
                    }
                }
            }
        }
    }
}

/** T-668: restores a backup with encrypted playlists. A wrong password changes nothing and can be typed again. */
@Composable
internal fun RestorePasswordDialog(ctx: Context, text: String, onClose: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(560.dp, scroll = true, gap = 16.dp) {
            WindowTitle("Passwort für das Backup")
            WindowText("Diese Sicherung ist mit einem Passwort geschützt. Gib das Passwort ein, das beim Sichern galt.")
            Field(password, { password = it.take(64); error = null }, "Passwort (mindestens 8 Zeichen)", Modifier.widthIn(max = 520.dp), inner = Modifier.focusRequester(start), password = true)
            StatusLine(error, color = DS.Warning)
            WindowButtons {
                PillButton("Abbrechen") { onClose() }
                PillButton("Wiederherstellen", light = true) {
                    if (busy) return@PillButton
                    if (!SyncLogic.validPassphrase(password)) { error = "Das Passwort braucht mindestens 8 Zeichen."; return@PillButton }
                    busy = true
                    error = "Wiederherstellen …"
                    scope.launch {
                        val code = restoreRun.run({ Backup.restoreText(ctx, text, passphrase = password) }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }
                        busy = false
                        error = if (code == Backup.ERR_PASSPHRASE) "Falsches Passwort. Es wurde nichts geändert."
                            else "Diese Sicherung ist ungültig."
                    }
                }
            }
        }
    }
}
