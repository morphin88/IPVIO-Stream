package com.ipvio.stream

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * T-481: help on the phone. The TV shows a QR code that opens the matching page of the help website; on a phone or tablet
 * a button opens the page in the browser. Links come from [HelpLinkLogic] and never carry a playlist address or a login.
 * Texts are German source texts, translated through DictT481.
 */

private fun helpUrl(ctx: Context, target: HelpLinkLogic.Target): String =
    HelpLinkLogic.url(target, Lang.code(), appVersion(ctx), Build.MODEL.orEmpty())

/** QR code with its label, next to an error message. Not focusable, so it changes nothing for the remote. TV only. */
@Composable
internal fun HelpQr(target: HelpLinkLogic.Target, size: Dp = 190.dp) {
    val ctx = LocalContext.current
    val url = remember(target, Lang.code()) { helpUrl(ctx, target) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        QrImage(url, size)
        Text("Hilfe am Handy", color = Tok.TextHi, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold)
        Text("Mit der Handy-Kamera scannen", color = Tok.TextMid, fontSize = DS.TextHint)
    }
}

/** Opens the help page in the browser (phone and tablet). */
internal fun openHelp(ctx: Context, target: HelpLinkLogic.Target) = openWebLink(ctx, helpUrl(ctx, target))

/** "Help" button of an error box (setup pages): big QR code on TV, browser on touch. */
@Composable
internal fun HelpButton(target: HelpLinkLogic.Target) {
    val ctx = LocalContext.current
    val touch = isTouch()
    var open by remember { mutableStateOf(false) }
    FocusButton("Hilfe", compact = true) { if (touch) openHelp(ctx, target) else open = true }
    if (open) HelpDialog(target) { open = false }
}

/** The QR code at full size in a window; the cursor is on "Close", Back closes it too. TV only. */
@Composable
private fun HelpDialog(target: HelpLinkLogic.Target, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val url = remember(target, Lang.code()) { helpUrl(ctx, target) }
    AppDialog(onClose) {
        val start = rememberStartFocus()
        WindowCard(780.dp, scroll = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                QrImage(url, 320.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    WindowTitle("Hilfe am Handy")
                    WindowText(HELP_SCAN)
                    WindowButtons { PillButton("Schließen", Modifier.focusRequester(start)) { onClose() } }
                }
            }
        }
    }
}

internal const val HELP_SCAN = "Scanne den Code mit der Handy-Kamera. Am Handy öffnet sich die passende Lösung. Das geht auch über mobile Daten."
internal const val HELP_ALL = "Alle Anleitungen und Lösungen, Schritt für Schritt. Scanne den Code mit der Handy-Kamera."
internal const val HELP_PRIVACY = "Im Code stehen nur Thema, Fehlercode, Sprache, App-Version und Gerätemodell. Playlist-Adressen, Zugangsdaten und Sendernamen sind nie enthalten."

/** Settings > Help: the way to all guides. */
@Composable
internal fun HelpPage(ctx: Context) {
    val touch = isTouch()
    SettingBox {
        if (touch) PillButton("Hilfe im Browser öffnen", light = true) { openHelp(ctx, HelpLinkLogic.ALL) }
        else {
            Hint(HELP_ALL)
            QrImage(remember(Lang.code()) { helpUrl(ctx, HelpLinkLogic.ALL) }, 220.dp)
            Text(HelpLinkLogic.SITE_SHORT, color = Accent2, fontSize = 20.sp, fontWeight = FontWeight.Bold, raw = true)
        }
        Hint(HELP_PRIVACY)
    }
}
