package com.ipvio.stream

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * #69: asks once per host before a provider connection is made without encryption, because its certificate does not
 * match its address. Shown while [TlsFallback.pendingAsk] is set. Cancel: nothing is sent over http.
 */
@Composable
fun TlsConsentDialog() {
    val host = TlsFallback.pendingAsk ?: return
    AppDialog({ TlsFallback.dismissPending() }) {
        val start = rememberStartFocus()
        WindowCard(680.dp, scroll = true) {
            WindowTitle("Unverschlüsselte Verbindung?")
            WindowText("Das Zertifikat dieses Servers passt nicht zu seiner Adresse. Die Verbindung kann ohne Verschlüsselung fortgesetzt werden. Zugangsdaten und Inhalte können dann im Netzwerk mitgelesen werden.")
            Text("Server: $host", color = Tok.TextHi, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, raw = true)
            // The safe answer first and with the cursor: a stray OK never sends a login in the clear
            PillButton("Abbrechen", Modifier.fillMaxWidth().focusRequester(start)) { TlsFallback.dismissPending() }
            PillButton("Ohne Verschlüsselung verbinden", Modifier.fillMaxWidth(), danger = true) { TlsFallback.agreePending() }
        }
    }
}
